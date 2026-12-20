package dev.spiralsmp.plugin.managers;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CommandCooldownManagerTest {
    @Test
    void activeCooldownPersistsAcrossQuitPrune() {
        CommandCooldownManager manager = new CommandCooldownManager();
        UUID playerId = UUID.randomUUID();

        manager.setCooldown(playerId, "rtp", 60_000L);
        assertTrue(manager.isOnCooldown(playerId, "rtp", 60_000L));

        // Simulates disconnect cleanup: active cooldowns must survive
        manager.pruneExpired(playerId);
        assertTrue(manager.isOnCooldown(playerId, "rtp", 60_000L));
    }

    @Test
    void expiredOrDisabledCooldownDoesNotBlock() throws Exception {
        CommandCooldownManager manager = new CommandCooldownManager();
        UUID playerId = UUID.randomUUID();

        manager.setCooldown(playerId, "home", 0L);
        assertFalse(manager.isOnCooldown(playerId, "home", 0L));

        manager.setCooldown(playerId, "hub", 20L);
        Thread.sleep(40L);
        manager.pruneExpired(playerId);
        assertFalse(manager.isOnCooldown(playerId, "hub", 20L));
    }
}
