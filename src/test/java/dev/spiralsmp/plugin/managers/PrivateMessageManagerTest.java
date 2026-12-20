package dev.spiralsmp.plugin.managers;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PrivateMessageManagerTest {
    @Test
    void recordConversationAndCleanupOnQuit() {
        PrivateMessageManager manager = new PrivateMessageManager();
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        UUID charlie = UUID.randomUUID();

        manager.recordConversation(alice, bob);
        assertEquals(bob, manager.getLastPartner(alice));
        assertEquals(alice, manager.getLastPartner(bob));

        manager.recordConversation(charlie, bob);
        assertEquals(bob, manager.getLastPartner(charlie));
        assertEquals(charlie, manager.getLastPartner(bob));

        manager.removePlayer(bob);
        assertNull(manager.getLastPartner(bob));
        assertNull(manager.getLastPartner(alice));
        assertNull(manager.getLastPartner(charlie));
    }
}
