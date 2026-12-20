package dev.spiralsmp.plugin.managers;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class MuteManagerTest {
    private static final Logger LOGGER = Logger.getLogger("MuteManagerTest");

    @Test
    void permanentMutePersistsAcrossReload(@TempDir Path tempDir) {
        File storage = tempDir.resolve("mutes.yml").toFile();
        UUID playerId = UUID.randomUUID();

        MuteManager first = new MuteManager(storage, LOGGER);
        first.mute(playerId, -1L);
        assertTrue(first.isMuted(playerId));
        assertEquals(-1L, first.getRemainingMillis(playerId));

        MuteManager reloaded = new MuteManager(storage, LOGGER);
        assertTrue(reloaded.isMuted(playerId));
        assertEquals(-1L, reloaded.getRemainingMillis(playerId));

        reloaded.unmute(playerId);
        assertFalse(reloaded.isMuted(playerId));

        MuteManager afterUnmute = new MuteManager(storage, LOGGER);
        assertFalse(afterUnmute.isMuted(playerId));
    }

    @Test
    void expiredMuteIsPrunedOnCheckAndLoad(@TempDir Path tempDir) throws Exception {
        File storage = tempDir.resolve("mutes.yml").toFile();
        UUID expiredId = UUID.randomUUID();
        UUID activeId = UUID.randomUUID();

        YamlConfiguration seed = new YamlConfiguration();
        seed.set("mutes." + expiredId, System.currentTimeMillis() - 5_000L);
        seed.set("mutes." + activeId, System.currentTimeMillis() + 60_000L);
        seed.save(storage);

        MuteManager manager = new MuteManager(storage, LOGGER);
        assertFalse(manager.isMuted(expiredId));
        assertTrue(manager.isMuted(activeId));
        assertTrue(manager.getRemainingMillis(activeId) > 0);

        YamlConfiguration reloadedYaml = YamlConfiguration.loadConfiguration(storage);
        assertFalse(reloadedYaml.contains("mutes." + expiredId));
        assertTrue(reloadedYaml.contains("mutes." + activeId));
    }

    @Test
    void concurrentReadsAndWritesDoNotThrow(@TempDir Path tempDir) throws Exception {
        File storage = tempDir.resolve("mutes.yml").toFile();
        MuteManager manager = new MuteManager(storage, LOGGER);
        UUID target = UUID.randomUUID();

        int threads = 6;
        CountDownLatch start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(threads)) {
            var futures = new java.util.ArrayList<java.util.concurrent.Future<?>>();
            for (int t = 0; t < threads; t++) {
                final int worker = t;
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < 40; i++) {
                        if (worker % 2 == 0) {
                            manager.mute(target, 60_000L);
                            manager.unmute(target);
                        } else {
                            manager.isMuted(target);
                            manager.getRemainingMillis(target);
                        }
                    }
                    return null;
                }));
            }
            start.countDown();
            for (var future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }
            pool.shutdown();
        }
    }
}
