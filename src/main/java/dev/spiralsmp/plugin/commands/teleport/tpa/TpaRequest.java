package dev.spiralsmp.plugin.commands.teleport.tpa;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;

import java.util.UUID;

final class TpaRequest {
    private final UUID sender;
    private final UUID receiver;
    private final long timestamp;
    private volatile ScheduledTask expirationTask;

    TpaRequest(UUID sender, UUID receiver, long timestamp) {
        this.sender = sender;
        this.receiver = receiver;
        this.timestamp = timestamp;
    }

    UUID sender() {
        return sender;
    }

    UUID receiver() {
        return receiver;
    }

    long timestamp() {
        return timestamp;
    }

    void setExpirationTask(ScheduledTask task) {
        this.expirationTask = task;
    }

    void cancelExpiration() {
        ScheduledTask task = expirationTask;
        if (task != null) {
            task.cancel();
            expirationTask = null;
        }
    }
}
