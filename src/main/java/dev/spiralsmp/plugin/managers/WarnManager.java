package dev.spiralsmp.plugin.managers;

import dev.spiralsmp.plugin.Main;
import dev.spiralsmp.plugin.utils.AsyncFileSaver;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

public class WarnManager {
    public record WarnRecord(String reason, String issuer, long timestamp) {
    }

    private static WarnManager instance;
    private final Map<UUID, List<WarnRecord>> warnHistory = new ConcurrentHashMap<>();
    private final File dataFile;
    private final Logger logger;
    private final boolean asyncSaves;

    public WarnManager(Main plugin) {
        this(new File(plugin.getDataFolder(), "data.yml"), plugin.getLogger(), true);
        instance = this;
    }

    WarnManager(File dataFile, Logger logger) {
        this(dataFile, logger, false);
    }

    private WarnManager(File dataFile, Logger logger, boolean asyncSaves) {
        this.dataFile = dataFile;
        this.logger = logger;
        this.asyncSaves = asyncSaves;
        loadWarns();
    }

    public static WarnManager getInstance() {
        return instance;
    }

    public static void shutdown() {
        instance = null;
    }

    private void loadWarns() {
        if (!dataFile.exists()) return;

        YamlConfiguration dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        boolean migrated = false;

        ConfigurationSection historySection = dataConfig.getConfigurationSection("warning-history");
        if (historySection != null) {
            for (String uuidStr : historySection.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    List<Map<?, ?>> rawList = historySection.getMapList(uuidStr);
                    List<WarnRecord> records = new CopyOnWriteArrayList<>();
                    for (Map<?, ?> map : rawList) {
                        Object rawReason = map.get("reason");
                        Object rawIssuer = map.get("issuer");
                        Object rawTs = map.get("timestamp");
                        String reason = rawReason != null ? rawReason.toString() : "No reason provided";
                        String issuer = rawIssuer != null ? rawIssuer.toString() : "Unknown";
                        long ts = rawTs instanceof Number n ? n.longValue() : 0L;
                        records.add(new WarnRecord(reason, issuer, ts));
                    }
                    if (!records.isEmpty()) {
                        warnHistory.put(uuid, records);
                    }
                } catch (IllegalArgumentException e) {
                    if (logger != null) {
                        logger.warning("Invalid UUID found in data.yml warning-history: " + uuidStr);
                    }
                }
            }
        }

        ConfigurationSection legacySection = dataConfig.getConfigurationSection("warnings");
        if (legacySection != null) {
            for (String uuidStr : legacySection.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    int legacyCount = legacySection.getInt(uuidStr);
                    List<WarnRecord> existing = warnHistory.computeIfAbsent(uuid, k -> new CopyOnWriteArrayList<>());
                    while (existing.size() < legacyCount) {
                        existing.add(new WarnRecord("Legacy warning", "Unknown", 0L));
                        migrated = true;
                    }
                } catch (IllegalArgumentException e) {
                    if (logger != null) {
                        logger.warning("Invalid UUID found in data.yml: " + uuidStr);
                    }
                }
            }
        }

        if (migrated) {
            saveWarns();
        }
    }

    public void saveWarns() {
        YamlConfiguration dataConfig = new YamlConfiguration();
        for (Map.Entry<UUID, List<WarnRecord>> entry : warnHistory.entrySet()) {
            List<WarnRecord> records = entry.getValue();
            if (records.isEmpty()) continue;

            dataConfig.set("warnings." + entry.getKey(), records.size());

            List<Map<String, Object>> serialized = new ArrayList<>(records.size());
            for (WarnRecord record : records) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("reason", record.reason());
                map.put("issuer", record.issuer());
                map.put("timestamp", record.timestamp());
                serialized.add(map);
            }
            dataConfig.set("warning-history." + entry.getKey(), serialized);
        }

        String payload = dataConfig.saveToString();
        if (asyncSaves) {
            AsyncFileSaver.writeAsync(dataFile, payload, logger);
        } else {
            AsyncFileSaver.writeSync(dataFile, payload, logger);
        }
    }

    public int addWarn(UUID uuid) {
        return addWarn(uuid, "No reason provided", "Console");
    }

    public int addWarn(UUID uuid, String reason, String issuer) {
        String safeReason = (reason == null || reason.isBlank()) ? "No reason provided" : reason;
        String safeIssuer = (issuer == null || issuer.isBlank()) ? "Console" : issuer;
        List<WarnRecord> records = warnHistory.computeIfAbsent(uuid, k -> new CopyOnWriteArrayList<>());
        records.add(new WarnRecord(safeReason, safeIssuer, System.currentTimeMillis()));
        saveWarns();
        return records.size();
    }

    public int getWarns(UUID uuid) {
        List<WarnRecord> records = warnHistory.get(uuid);
        return records == null ? 0 : records.size();
    }

    public List<WarnRecord> getWarnHistory(UUID uuid) {
        List<WarnRecord> records = warnHistory.get(uuid);
        return records == null ? List.of() : List.copyOf(records);
    }

    public int clearWarns(UUID uuid) {
        List<WarnRecord> removed = warnHistory.remove(uuid);
        if (removed != null && !removed.isEmpty()) {
            saveWarns();
            return removed.size();
        }
        return 0;
    }
}
