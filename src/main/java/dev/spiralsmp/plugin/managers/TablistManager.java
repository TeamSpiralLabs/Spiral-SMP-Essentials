package dev.spiralsmp.plugin.managers;

import dev.spiralsmp.plugin.Main;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class TablistManager implements Listener {
    private static TablistManager instance;
    private final Main plugin;
    private ScheduledTask updateTask;

    private TablistManager(Main plugin) {
        this.plugin = plugin;
        startUpdateTask();
    }

    public static TablistManager getInstance(Main plugin) {
        if (instance == null) {
            instance = new TablistManager(plugin);
        }
        return instance;
    }

    public static TablistManager getInstance() {
        return instance;
    }

    public static void shutdown() {
        if (instance != null) {
            if (instance.updateTask != null) {
                instance.updateTask.cancel();
                instance.updateTask = null;
            }
            instance = null;
        }
    }

    private void startUpdateTask() {
        long intervalSeconds = plugin.getConfig().getLong("tablist-update-interval-seconds", 5);
        long intervalTicks = Math.max(1, intervalSeconds) * 20L;
        updateTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> refreshAll(), 1L, intervalTicks);
    }

    public void reload() {
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        startUpdateTask();
        refreshAll();
    }

    public void refreshAll() {
        var online = Bukkit.getOnlinePlayers();
        if (online.isEmpty()) return;

        VanishManager vanishManager = VanishManager.getInstance();
        int totalCount = online.size();
        int publicCount = 0;
        for (Player p : online) {
            if (vanishManager == null || !vanishManager.isVanished(p.getUniqueId())) {
                publicCount++;
            }
        }

        Component publicHeader = buildHeader(publicCount);
        Component staffHeader = (publicCount == totalCount) ? publicHeader : buildHeader(totalCount);

        for (Player player : online) {
            Component header = player.hasPermission("spiralsmp.vanish.see") ? staffHeader : publicHeader;
            player.getScheduler().run(plugin, task -> updateTablist(player, header), null);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        VanishManager vanishManager = VanishManager.getInstance();
        int count = vanishManager != null
                ? vanishManager.getVisiblePlayerCount(player)
                : Bukkit.getOnlinePlayers().size();
        Component header = buildHeader(count);
        player.getScheduler().run(plugin, task -> updateTablist(player, header), null);
    }

    private Component buildHeader(int playerCount) {
        String serverNameFormat = plugin.getConfig().getString("tablist-server-name", "Server Name");

        return Component.text("\n")
                .append(MiniMessage.miniMessage().deserialize(serverNameFormat))
                .append(Component.text("\n"))
                .append(Component.text(playerCount + " Players", NamedTextColor.WHITE))
                .append(Component.text("\n"));
    }

    private void updateTablist(Player player, Component header) {
        if (!player.isOnline()) return;

        // footer
        long playTicks = player.getStatistic(Statistic.PLAY_ONE_MINUTE);
        long totalMinutes = playTicks / 20 / 60;
        long hours = totalMinutes / 60;
        long minutes = totalMinutes % 60;
        String playtimeText = hours > 0 ? hours + "h " + minutes + "m" : minutes + "m";

        int kills = player.getStatistic(Statistic.PLAYER_KILLS);
        int deaths = player.getStatistic(Statistic.DEATHS);

        Component footer = Component.text("\n")
                .append(Component.text("Playtime: ", NamedTextColor.AQUA))
                .append(Component.text(playtimeText, NamedTextColor.WHITE))
                .append(Component.text(" | ", NamedTextColor.GRAY))
                .append(Component.text("Kills: ", NamedTextColor.GREEN))
                .append(Component.text(kills, NamedTextColor.WHITE))
                .append(Component.text(" | ", NamedTextColor.GRAY))
                .append(Component.text("Deaths: ", NamedTextColor.RED))
                .append(Component.text(deaths, NamedTextColor.WHITE))
                .append(Component.text("\n"));

        player.sendPlayerListHeaderAndFooter(header, footer);

        // ping
        int ping = player.getPing();
        NamedTextColor pingColor;
        if (ping < 80) {
            pingColor = NamedTextColor.GREEN;
        } else if (ping < 160) {
            pingColor = NamedTextColor.YELLOW;
        } else {
            pingColor = NamedTextColor.RED;
        }

        VanishManager vanishManager = VanishManager.getInstance();
        boolean isVanished = vanishManager != null && vanishManager.isVanished(player.getUniqueId());

        Component prefix = isVanished
                ? Component.text("[", NamedTextColor.DARK_GRAY)
                        .append(Component.text("V", NamedTextColor.AQUA))
                        .append(Component.text("] ", NamedTextColor.DARK_GRAY))
                : Component.empty();

        Component tabName = prefix
                .append(Component.text(player.getName(), NamedTextColor.WHITE))
                .append(Component.space())
                .append(Component.text("[", NamedTextColor.DARK_GRAY))
                .append(Component.text(ping + "ms", pingColor))
                .append(Component.text("]", NamedTextColor.DARK_GRAY));

        player.playerListName(tabName);
    }
}
