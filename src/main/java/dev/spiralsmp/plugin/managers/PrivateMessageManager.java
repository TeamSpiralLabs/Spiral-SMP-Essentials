package dev.spiralsmp.plugin.managers;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PrivateMessageManager implements Listener {
    private static PrivateMessageManager instance;
    private final Map<UUID, UUID> lastPartner = new ConcurrentHashMap<>();

    PrivateMessageManager() {
    }

    public static PrivateMessageManager getInstance() {
        if (instance == null) {
            instance = new PrivateMessageManager();
        }
        return instance;
    }

    public static void shutdown() {
        if (instance != null) {
            instance.lastPartner.clear();
            instance = null;
        }
    }

    public void recordConversation(UUID sender, UUID target) {
        lastPartner.put(sender, target);
        lastPartner.put(target, sender);
    }

    public UUID getLastPartner(UUID playerId) {
        return lastPartner.get(playerId);
    }

    public void removePlayer(UUID playerId) {
        lastPartner.remove(playerId);
        lastPartner.values().removeIf(partnerId -> partnerId.equals(playerId));
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        removePlayer(event.getPlayer().getUniqueId());
    }
}
