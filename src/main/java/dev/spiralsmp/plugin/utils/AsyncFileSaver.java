package dev.spiralsmp.plugin.utils;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public final class AsyncFileSaver {
    private static final Object EXECUTOR_LOCK = new Object();
    private static ExecutorService executor;

    private AsyncFileSaver() {
    }

    private static ExecutorService getExecutor() {
        synchronized (EXECUTOR_LOCK) {
            if (executor == null || executor.isShutdown()) {
                executor = Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "SpiralSMP-FileSaver");
                    t.setDaemon(true);
                    return t;
                });
            }
            return executor;
        }
    }

    public static void writeAsync(File file, String content, Logger logger) {
        getExecutor().execute(() -> writeSync(file, content, logger));
    }

    public static void writeSync(File file, String content, Logger logger) {
        Path target = file.toPath();
        Path parent = target.getParent();
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temp = target.resolveSibling(file.getName() + ".tmp");
            Files.writeString(temp, content, StandardCharsets.UTF_8);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicUnsupported) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            if (logger != null) {
                logger.severe("Could not save " + file.getName() + ": " + e.getMessage());
            }
        }
    }

    public static void flushAndShutdown() {
        ExecutorService current;
        synchronized (EXECUTOR_LOCK) {
            current = executor;
            executor = null;
        }
        if (current != null) {
            current.shutdown();
            try {
                if (!current.awaitTermination(5, TimeUnit.SECONDS)) {
                    current.shutdownNow();
                }
            } catch (InterruptedException e) {
                current.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}
