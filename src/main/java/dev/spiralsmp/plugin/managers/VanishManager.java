package dev.spiralsmp.plugin.managers;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import dev.spiralsmp.plugin.Main;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VanishManager implements Listener {
    private static VanishManager instance;
    private final Main plugin;
    private final Set<UUID> vanished = ConcurrentHashMap.newKeySet();
    private ScheduledTask actionBarTask;

    private VanishManager(Main plugin) {
        this.plugin = plugin;
        startActionBarTask();
    }

    VanishManager() {
        this.plugin = null;
    }

    public static VanishManager getInstance(Main plugin) {
        if (instance == null) {
            instance = new VanishManager(plugin);
        }
        return instance;
    }

    public static VanishManager getInstance() {
        return instance;
    }

    public static void shutdown() {
        if (instance != null) {
            if (instance.actionBarTask != null) {
                instance.actionBarTask.cancel();
                instance.actionBarTask = null;
            }
            instance.vanished.clear();
            instance = null;
        }
    }

    private void startActionBarTask() {
        if (plugin == null) return;
        actionBarTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
            if (vanished.isEmpty()) return;

            CombatManager combatManager = CombatManager.getInstance();
            WarmupManager warmupManager = WarmupManager.getInstance();
            Component vanishedBar = Component.text("You are currently vanished", NamedTextColor.AQUA);

            for (UUID playerId : vanished) {
                Player player = Bukkit.getPlayer(playerId);
                if (player == null || !player.isOnline()) continue;
                if (combatManager != null && combatManager.isInCombat(player)) continue;
                if (warmupManager != null && warmupManager.hasActiveWarmup(playerId)) continue;

                player.getScheduler().run(plugin, t -> player.sendActionBar(vanishedBar), null);
            }
        }, 1L, 40L);
    }

    public boolean toggleVanish(Player player) {
        boolean nowVanished = toggleVanish(player.getUniqueId());
        if (plugin != null) {
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (viewer.equals(player) || viewer.hasPermission("spiralsmp.vanish.see")) {
                    continue;
                }
                if (nowVanished) {
                    viewer.hidePlayer(plugin, player);
                } else {
                    viewer.showPlayer(plugin, player);
                }
            }
        }

        TablistManager tablist = TablistManager.getInstance();
        if (tablist != null) {
            tablist.refreshAll();
        }
        return nowVanished;
    }

    boolean toggleVanish(UUID playerId) {
        if (vanished.remove(playerId)) {
            return false;
        }
        vanished.add(playerId);
        return true;
    }

    void clearVanish(UUID playerId) {
        vanished.remove(playerId);
    }

    public boolean isVanished(UUID playerId) {
        return vanished.contains(playerId);
    }

    public boolean canSee(CommandSender viewer, Player target) {
        if (!isVanished(target.getUniqueId())) return true;
        if (!(viewer instanceof Player)) return true;
        return viewer.equals(target) || viewer.hasPermission("spiralsmp.vanish.see");
    }

    public int getVisiblePlayerCount(Player viewer) {
        if (viewer.hasPermission("spiralsmp.vanish.see")) {
            return Bukkit.getOnlinePlayers().size();
        }
        int visible = 0;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (canSee(viewer, online)) {
                visible++;
            }
        }
        return visible;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (plugin == null) return;
        Player joining = event.getPlayer();
        if (joining.hasPermission("spiralsmp.vanish.see")) return;

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.equals(joining) && isVanished(online.getUniqueId())) {
                joining.hidePlayer(plugin, online);
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player quitter = event.getPlayer();
        boolean wasVanished = vanished.remove(quitter.getUniqueId());
        if (wasVanished) {
            event.quitMessage(null);
        }

        TablistManager tablist = TablistManager.getInstance();
        if (tablist != null && plugin != null && plugin.isEnabled()) {
            Bukkit.getGlobalRegionScheduler().runDelayed(plugin, task -> tablist.refreshAll(), 1L);
        }
    }

    @EventHandler
    public void onServerListPing(PaperServerListPingEvent event) {
        if (vanished.isEmpty()) return;

        int removed = 0;
        var iterator = event.getListedPlayers().iterator();
        while (iterator.hasNext()) {
            if (isVanished(iterator.next().id())) {
                iterator.remove();
                removed++;
            }
        }

        if (removed > 0) {
            event.setNumPlayers(Math.max(0, event.getNumPlayers() - removed));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityTarget(EntityTargetLivingEntityEvent event) {
        if (event.getTarget() instanceof Player target && isVanished(target.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onItemPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player && isVanished(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPhysicalInteract(PlayerInteractEvent event) {
        if (event.getAction() == Action.PHYSICAL && isVanished(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (isVanished(event.getEntity().getUniqueId())) {
            event.deathMessage(null);
        }
    }
}
