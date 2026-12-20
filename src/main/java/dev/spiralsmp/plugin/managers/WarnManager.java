package dev.spiralsmp.plugin.managers;

import dev.spiralsmp.plugin.Main;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

public class WarnManager {
    private static WarnManager instance;
    private final Map<UUID, Integer> warns = new HashMap<>();

    private final File dataFile;
    private final Logger logger;
    private YamlConfiguration dataConfig;

    public WarnManager(Main plugin) {
        this(new File(plugin.getDataFolder(), "data.yml"), plugin.getLogger());
        instance = this;
    }

    WarnManager(File dataFile, Logger logger) {
        this.dataFile = dataFile;
        this.logger = logger;

        setupDataFile();
        loadWarns();
    }

    public static WarnManager getInstance() {
        return instance;
    }

    public static void shutdown() {
        instance = null;
    }

    private void setupDataFile() {
        File parent = dataFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        if (!dataFile.exists()) {
            try {
                dataFile.createNewFile();
            } catch (IOException e) {
                if (logger != null) {
                    logger.severe("Could not create data.yml!");
                }
            }
        }

        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
    }

    private void loadWarns() {
        ConfigurationSection section = dataConfig.getConfigurationSection("warnings");
        if (section == null) return;

        for (String uuidStr : section.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(uuidStr);
                int count = section.getInt(uuidStr);
                warns.put(uuid, count);
            } catch (IllegalArgumentException e) {
                if (logger != null) {
                    logger.warning("Invalid UUID found in data.yml: " + uuidStr);
                }
            }
        }
    }

    public void saveWarns() {
        dataConfig.set("warnings", null);

        for (Map.Entry<UUID, Integer> entry : warns.entrySet()) {
            dataConfig.set("warnings." + entry.getKey().toString(), entry.getValue());
        }

        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            if (logger != null) {
                logger.severe("Could not save to data.yml!");
            }
        }
    }

    public int addWarn(UUID uuid) {
        int newCount = warns.getOrDefault(uuid, 0) + 1;
        warns.put(uuid, newCount);

        saveWarns();

        return newCount;
    }

    public int getWarns(UUID uuid) {
        return warns.getOrDefault(uuid, 0);
    }
}
