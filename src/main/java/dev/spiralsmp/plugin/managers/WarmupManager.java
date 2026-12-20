package dev.spiralsmp.plugin.managers;

import dev.spiralsmp.plugin.Main;
import dev.spiralsmp.plugin.utils.MessageUtil;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class WarmupManager implements Listener {
    private static WarmupManager instance;
    private final Main plugin;
    private final Map<UUID, ScheduledTask> activeTasks = new ConcurrentHashMap<>();
    private final Map<UUID, Location> startLocations = new ConcurrentHashMap<>();

    private WarmupManager(Main plugin) {
        this.plugin = plugin;
    }

    public static WarmupManager getInstance(Main plugin) {
        if (instance == null) {
            instance = new WarmupManager(plugin);
        }
        return instance;
    }

    public static WarmupManager getInstance() {
        return instance;
    }

    public static void shutdown() {
        if (instance != null) {
            for (ScheduledTask task : instance.activeTasks.values()) {
                task.cancel();
            }
            instance.activeTasks.clear();
            instance.startLocations.clear();
            instance = null;
        }
    }

    private long getWarmupSeconds(String commandName) {
        return plugin.getConfig().getLong("command-warmups." + commandName, 0);
    }

    public boolean hasActiveWarmup(UUID playerId) {
        return activeTasks.containsKey(playerId);
    }

    public void executeWithWarmup(Player player, String commandName, String actionVerb, Runnable action) {
        long warmupSeconds = getWarmupSeconds(commandName);

        if (warmupSeconds <= 0) {
            action.run();
            return;
        }

        cancelWarmup(player, false);
        UUID playerId = player.getUniqueId();
        startLocations.put(playerId, player.getLocation());
        AtomicLong timeLeft = new AtomicLong(warmupSeconds);

        ScheduledTask task = player.getScheduler().runAtFixedRate(plugin, scheduledTask -> {
            if (!player.isOnline()) {
                activeTasks.remove(playerId, scheduledTask);
                startLocations.remove(playerId);
                scheduledTask.cancel();
                return;
            }

            long remaining = timeLeft.getAndDecrement();
            if (remaining <= 0) {
                player.sendActionBar(Component.empty());
                activeTasks.remove(playerId, scheduledTask);
                startLocations.remove(playerId);
                scheduledTask.cancel();
                action.run();
            } else {
                MessageUtil.sendWarmupTickBar(player, actionVerb, remaining);
                SoundUtil.TICK.play(player);
            }
        }, () -> {
            activeTasks.remove(playerId);
            startLocations.remove(playerId);
        }, 1L, 20L);

        if (task != null) {
            activeTasks.put(playerId, task);
        } else {
            startLocations.remove(playerId);
        }
    }

    public void cancelWarmup(Player player, boolean notify) {
        ScheduledTask task = activeTasks.remove(player.getUniqueId());
        startLocations.remove(player.getUniqueId());

        if (task != null) {
            task.cancel();
            player.sendActionBar(Component.empty());

            if (notify) {
                SoundUtil.CANCELLED.play(player);
            }
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!event.hasChangedPosition()) return;

        Player player = event.getPlayer();
        if (!activeTasks.containsKey(player.getUniqueId())) return;

        Location start = startLocations.get(player.getUniqueId());
        if (start == null) return;

        if (start.getWorld() != event.getTo().getWorld() || start.distanceSquared(event.getTo()) > 0.1) {
            cancelWarmup(player, true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (activeTasks.containsKey(player.getUniqueId())) {
                cancelWarmup(player, true);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cancelWarmup(event.getPlayer(), false);
    }
}
