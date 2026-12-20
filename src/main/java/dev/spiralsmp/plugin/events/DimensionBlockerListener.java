package dev.spiralsmp.plugin.events;

import dev.spiralsmp.plugin.utils.MessageUtil;
import dev.spiralsmp.plugin.utils.SoundUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DimensionBlockerListener implements Listener {
    private static final long MESSAGE_COOLDOWN_MS = 3000;

    private final PlayerTeleportEvent.TeleportCause blockedCause;
    private final String dimensionName;
    private final Map<UUID, Long> messageCooldowns = new ConcurrentHashMap<>();

    public DimensionBlockerListener(PlayerTeleportEvent.TeleportCause blockedCause, String dimensionName) {
        this.blockedCause = blockedCause;
        this.dimensionName = dimensionName;
    }

    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        if (event.getCause() != blockedCause) return;

        event.setCancelled(true);

        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();

        Long lastSent = messageCooldowns.get(playerId);
        if (lastSent == null || (currentTime - lastSent) > MESSAGE_COOLDOWN_MS) {
            messageCooldowns.put(playerId, currentTime);
            MessageUtil.sendErrorBar(player, dimensionName + " dimension is currently locked!");
            SoundUtil.ERROR.play(player);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        messageCooldowns.remove(event.getPlayer().getUniqueId());
    }
}
