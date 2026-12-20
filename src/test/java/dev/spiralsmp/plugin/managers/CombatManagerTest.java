package dev.spiralsmp.plugin.managers;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CombatManagerTest {
    @Test
    void combatTagExpiresAfterCooldownWindow() {
        CombatManager manager = new CombatManager();
        UUID playerId = UUID.randomUUID();
        long taggedAt = 1_000_000L;
        long cooldownMs = 10_000L;

        manager.tag(playerId, taggedAt);

        assertTrue(manager.isInCombat(playerId, taggedAt + 4_500L, cooldownMs));
        assertEquals(6L, manager.getRemainingSeconds(playerId, taggedAt + 4_500L, cooldownMs));

        assertFalse(manager.isInCombat(playerId, taggedAt + 10_000L, cooldownMs));
        assertEquals(0L, manager.getRemainingSeconds(playerId, taggedAt + 10_000L, cooldownMs));
    }
}
