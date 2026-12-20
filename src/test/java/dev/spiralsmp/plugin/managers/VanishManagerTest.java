package dev.spiralsmp.plugin.managers;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class VanishManagerTest {
    @Test
    void toggleVanishAndClearOnDisconnect() {
        VanishManager manager = new VanishManager();
        UUID playerId = UUID.randomUUID();

        assertFalse(manager.isVanished(playerId));
        assertTrue(manager.toggleVanish(playerId));
        assertTrue(manager.isVanished(playerId));

        manager.clearVanish(playerId);
        assertFalse(manager.isVanished(playerId));

        assertTrue(manager.toggleVanish(playerId));
        assertFalse(manager.toggleVanish(playerId));
        assertFalse(manager.isVanished(playerId));
    }
}
