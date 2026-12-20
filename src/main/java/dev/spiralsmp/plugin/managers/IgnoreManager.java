package dev.spiralsmp.plugin.managers;

import dev.spiralsmp.plugin.Main;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class IgnoreManager implements Listener {
    private static IgnoreManager instance;
    private final Map<UUID, Set<UUID>> ignoredMap = new ConcurrentHashMap<>();
    private final File storageFile;
    private final Logger logger;
    private final Object saveLock = new Object();

    private IgnoreManager(Main plugin) {
        this(new File(plugin.getDataFolder(), "ignores.yml"), plugin.getLogger());
    }

    IgnoreManager(File storageFile, Logger logger) {
        this.storageFile = storageFile;
        this.logger = logger;
        loadIgnores();
    }

    public static IgnoreManager getInstance(Main plugin) {
        if (instance == null) {
            instance = new IgnoreManager(plugin);
        }
        return instance;
    }

    public static IgnoreManager getInstance() {
        return instance;
    }

    public static void shutdown() {
        if (instance != null) {
            instance.ignoredMap.clear();
            instance = null;
        }
    }

    private void loadIgnores() {
        if (!storageFile.exists()) return;

        YamlConfiguration config = YamlConfiguration.loadConfiguration(storageFile);
        ConfigurationSection section = config.getConfigurationSection("ignores");
        if (section == null) return;

        for (String ownerStr : section.getKeys(false)) {
            try {
                UUID ownerId = UUID.fromString(ownerStr);
                Set<UUID> targets = ConcurrentHashMap.newKeySet();
                for (String targetStr : section.getStringList(ownerStr)) {
                    try {
                        targets.add(UUID.fromString(targetStr));
                    } catch (IllegalArgumentException e) {
                        if (logger != null) {
                            logger.warning("Invalid ignored UUID in ignores.yml: " + targetStr);
                        }
                    }
                }
                if (!targets.isEmpty()) {
                    ignoredMap.put(ownerId, targets);
                }
            } catch (IllegalArgumentException e) {
                if (logger != null) {
                    logger.warning("Invalid owner UUID in ignores.yml: " + ownerStr);
                }
            }
        }
    }

    private void saveIgnores() {
        synchronized (saveLock) {
            File parent = storageFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            YamlConfiguration config = new YamlConfiguration();
            for (Map.Entry<UUID, Set<UUID>> entry : ignoredMap.entrySet()) {
                if (!entry.getValue().isEmpty()) {
                    List<String> list = entry.getValue().stream().map(UUID::toString).sorted().toList();
                    config.set("ignores." + entry.getKey(), list);
                }
            }

            try {
                config.save(storageFile);
            } catch (IOException e) {
                if (logger != null) {
                    logger.severe("Could not save to ignores.yml!");
                }
            }
        }
    }

    public boolean toggleIgnore(UUID owner, UUID target) {
        if (owner.equals(target)) {
            return false;
        }

        Set<UUID> targets = ignoredMap.computeIfAbsent(owner, k -> ConcurrentHashMap.newKeySet());
        boolean added;
        if (targets.contains(target)) {
            targets.remove(target);
            if (targets.isEmpty()) {
                ignoredMap.remove(owner, targets);
            }
            added = false;
        } else {
            targets.add(target);
            added = true;
        }

        saveIgnores();
        return added;
    }

    public boolean isIgnoring(UUID owner, UUID target) {
        Set<UUID> targets = ignoredMap.get(owner);
        return targets != null && targets.contains(target);
    }

    public Set<UUID> getIgnored(UUID owner) {
        Set<UUID> targets = ignoredMap.get(owner);
        if (targets == null) return Set.of();
        return Collections.unmodifiableSet(Set.copyOf(targets));
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerChat(AsyncChatEvent event) {
        Player sender = event.getPlayer();
        if (sender.hasPermission("spiralsmp.ignore.bypass")) return;

        UUID senderId = sender.getUniqueId();
        event.viewers().removeIf(audience ->
                audience instanceof Player viewer && isIgnoring(viewer.getUniqueId(), senderId));
    }
}
