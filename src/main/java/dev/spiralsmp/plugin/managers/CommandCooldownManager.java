package dev.spiralsmp.plugin.managers;

import dev.spiralsmp.plugin.Main;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CommandCooldownManager implements Listener {
    private static CommandCooldownManager instance;
    private final Main plugin;
    private final Map<UUID, Map<String, Long>> cooldowns = new ConcurrentHashMap<>();

    private CommandCooldownManager(Main plugin) {
        this.plugin = plugin;
    }

    CommandCooldownManager() {
        this.plugin = null;
    }

    public static CommandCooldownManager getInstance(Main plugin) {
        if (instance == null) {
            instance = new CommandCooldownManager(plugin);
        }
        return instance;
    }

    public static CommandCooldownManager getInstance() {
        return instance;
    }

    public static void shutdown() {
        if (instance != null) {
            instance.cooldowns.clear();
            instance = null;
        }
    }

    private long getCooldownMs(String commandName) {
        return plugin.getConfig().getLong("command-cooldowns." + commandName, 0) * 1000;
    }

    public boolean isOnCooldown(Player player, String commandName) {
        return isOnCooldown(player.getUniqueId(), commandName, getCooldownMs(commandName));
    }

    boolean isOnCooldown(UUID playerId, String commandName, long cooldownMs) {
        if (cooldownMs <= 0) return false;
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns == null) return false;

        Long expiration = playerCooldowns.get(commandName);
        if (expiration == null) return false;

        if (System.currentTimeMillis() >= expiration) {
            playerCooldowns.remove(commandName, expiration);
            if (playerCooldowns.isEmpty()) {
                cooldowns.remove(playerId, playerCooldowns);
            }
            return false;
        }
        return true;
    }

    public long getRemainingSeconds(Player player, String commandName) {
        if (!isOnCooldown(player, commandName)) return 0;

        long expirationTime = cooldowns.get(player.getUniqueId()).get(commandName);
        long timeLeft = expirationTime - System.currentTimeMillis();
        return (timeLeft / 1000) + 1;
    }

    public void setCooldown(Player player, String commandName) {
        setCooldown(player.getUniqueId(), commandName, getCooldownMs(commandName));
    }

    void setCooldown(UUID playerId, String commandName, long cooldownMs) {
        if (cooldownMs <= 0) return;

        cooldowns.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>())
                .put(commandName, System.currentTimeMillis() + cooldownMs);
    }

    void pruneExpired(UUID playerId) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns == null) return;

        long now = System.currentTimeMillis();
        playerCooldowns.entrySet().removeIf(entry -> now >= entry.getValue());
        if (playerCooldowns.isEmpty()) {
            cooldowns.remove(playerId, playerCooldowns);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pruneExpired(event.getPlayer().getUniqueId());
    }
}
