package dev.spiralsmp.plugin.managers;

import dev.spiralsmp.plugin.Main;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CombatManager implements Listener {
    private static CombatManager instance;
    private final Main plugin;
    private final Map<UUID, Long> combatLog = new ConcurrentHashMap<>();
    private ScheduledTask actionBarTask;

    private CombatManager(Main plugin) {
        this.plugin = plugin;
        startActionBarTask();
    }

    CombatManager() {
        this.plugin = null;
    }

    public static CombatManager getInstance(Main plugin) {
        if (instance == null) {
            instance = new CombatManager(plugin);
        }
        return instance;
    }

    public static CombatManager getInstance() {
        return instance;
    }

    public static void shutdown() {
        if (instance != null) {
            if (instance.actionBarTask != null) {
                instance.actionBarTask.cancel();
                instance.actionBarTask = null;
            }
            instance.combatLog.clear();
            instance = null;
        }
    }

    private long getCooldownMs() {
        return plugin.getConfig().getLong("combat-cooldown-seconds", 10) * 1000;
    }

    private void startActionBarTask() {
        actionBarTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
            long currentMs = System.currentTimeMillis();
            long cooldownMs = getCooldownMs();

            combatLog.entrySet().removeIf(entry -> {
                Player player = plugin.getServer().getPlayer(entry.getKey());
                if (player == null) return true;

                long elapsed = currentMs - entry.getValue();
                if (elapsed >= cooldownMs) {
                    player.getScheduler().run(plugin, t ->
                            player.sendActionBar(Component.text("You are no longer in combat", NamedTextColor.GREEN)), null);
                    return true;
                } else {
                    long secondsLeft = ((cooldownMs - elapsed) / 1000) + 1;
                    player.getScheduler().run(plugin, t ->
                            player.sendActionBar(
                                    Component.text("In Combat ", NamedTextColor.RED)
                                            .append(Component.text(secondsLeft + "s", NamedTextColor.GOLD))
                            ), null);
                    return false;
                }
            });
        }, 1L, 20L);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;

        Player attacker = null;

        if (event.getDamager() instanceof Player damager) {
            attacker = damager;
        } else if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            attacker = shooter;
        }

        // prevent self inflicted
        if (attacker != null && !attacker.equals(victim)) {
            tag(victim);
            tag(attacker);

            updateActionBarInstantly(victim);
            updateActionBarInstantly(attacker);
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        clearCombat(event.getEntity());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // check if in combat before quit
        if (isInCombat(player)) {
            player.setHealth(0.0);
        }
        combatLog.remove(player.getUniqueId());
    }

    private void tag(Player player) {
        tag(player.getUniqueId(), System.currentTimeMillis());
        WarmupManager warmupManager = WarmupManager.getInstance();
        if (warmupManager != null) {
            warmupManager.cancelWarmup(player, true);
        }
    }

    void tag(UUID playerId, long nowMs) {
        combatLog.put(playerId, nowMs);
    }

    private void updateActionBarInstantly(Player player) {
        long secondsLeft = getRemainingSeconds(player);
        player.sendActionBar(
                Component.text("⚔ In Combat ", NamedTextColor.RED)
                        .append(Component.text(secondsLeft + "s", NamedTextColor.GOLD))
        );
    }

    public boolean isInCombat(Player player) {
        return isInCombat(player.getUniqueId(), System.currentTimeMillis(), getCooldownMs());
    }

    boolean isInCombat(UUID playerId, long nowMs, long cooldownMs) {
        if (cooldownMs <= 0) return false;
        Long taggedAt = combatLog.get(playerId);
        if (taggedAt == null) return false;
        return (nowMs - taggedAt) < cooldownMs;
    }

    public void clearCombat(Player player) {
        combatLog.remove(player.getUniqueId());
        player.sendActionBar(Component.empty());
    }

    public long getRemainingSeconds(Player player) {
        return getRemainingSeconds(player.getUniqueId(), System.currentTimeMillis(), getCooldownMs());
    }

    long getRemainingSeconds(UUID playerId, long nowMs, long cooldownMs) {
        if (!isInCombat(playerId, nowMs, cooldownMs)) return 0;
        long timeLeft = cooldownMs - (nowMs - combatLog.get(playerId));
        return (timeLeft / 1000) + 1;
    }
}
