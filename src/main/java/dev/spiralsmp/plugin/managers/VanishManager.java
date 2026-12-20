package dev.spiralsmp.plugin.managers;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import dev.spiralsmp.plugin.Main;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VanishManager implements Listener {
    private static VanishManager instance;
    private final Main plugin;
    private final Set<UUID> vanished = ConcurrentHashMap.newKeySet();

    private VanishManager(Main plugin) {
        this.plugin = plugin;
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
            instance.vanished.clear();
            instance = null;
        }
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
        if (tablist != null) {
            tablist.refreshAll();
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
}
