package dev.spiralsmp.plugin.managers;

import dev.spiralsmp.plugin.Main;
import dev.spiralsmp.plugin.utils.AsyncFileSaver;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class LocationManager {
    public record StoredLocation(String world, double x, double y, double z, float yaw, float pitch) {
        public static StoredLocation from(Location loc) {
            return new StoredLocation(
                    loc.getWorld().getName(),
                    loc.getX(),
                    loc.getY(),
                    loc.getZ(),
                    loc.getYaw(),
                    loc.getPitch()
            );
        }

        public Location toBukkitLocation() {
            World w = Bukkit.getWorld(world);
            if (w == null) return null;
            return new Location(w, x, y, z, yaw, pitch);
        }
    }

    private static LocationManager instance;
    private final File storageFile;
    private final Logger logger;
    private final boolean asyncSaves;
    private volatile StoredLocation hub;
    private final Map<UUID, StoredLocation> homes = new ConcurrentHashMap<>();

    private LocationManager(Main plugin) {
        this(new File(plugin.getDataFolder(), "locations.yml"), plugin.getLogger(), true);
    }

    LocationManager(File storageFile, Logger logger) {
        this(storageFile, logger, false);
    }

    private LocationManager(File storageFile, Logger logger, boolean asyncSaves) {
        this.storageFile = storageFile;
        this.logger = logger;
        this.asyncSaves = asyncSaves;
        loadLocations();
    }

    public static LocationManager getInstance(Main plugin) {
        if (instance == null) {
            instance = new LocationManager(plugin);
        }
        return instance;
    }

    public static LocationManager getInstance() {
        return instance;
    }

    public static void shutdown() {
        if (instance != null) {
            instance.homes.clear();
            instance.hub = null;
            instance = null;
        }
    }

    private void loadLocations() {
        if (!storageFile.exists()) return;

        YamlConfiguration config = YamlConfiguration.loadConfiguration(storageFile);
        ConfigurationSection hubSection = config.getConfigurationSection("hub");
        if (hubSection != null) {
            hub = readLocation(hubSection);
        }

        ConfigurationSection homesSection = config.getConfigurationSection("homes");
        if (homesSection != null) {
            for (String uuidStr : homesSection.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    ConfigurationSection entry = homesSection.getConfigurationSection(uuidStr);
                    if (entry != null) {
                        StoredLocation stored = readLocation(entry);
                        if (stored != null) {
                            homes.put(uuid, stored);
                        }
                    }
                } catch (IllegalArgumentException e) {
                    if (logger != null) {
                        logger.warning("Invalid UUID in locations.yml: " + uuidStr);
                    }
                }
            }
        }
    }

    private StoredLocation readLocation(ConfigurationSection section) {
        String world = section.getString("world");
        if (world == null || world.isBlank()) return null;
        return new StoredLocation(
                world,
                section.getDouble("x"),
                section.getDouble("y"),
                section.getDouble("z"),
                (float) section.getDouble("yaw"),
                (float) section.getDouble("pitch")
        );
    }

    private void writeLocation(YamlConfiguration config, String path, StoredLocation loc) {
        config.set(path + ".world", loc.world());
        config.set(path + ".x", loc.x());
        config.set(path + ".y", loc.y());
        config.set(path + ".z", loc.z());
        config.set(path + ".yaw", (double) loc.yaw());
        config.set(path + ".pitch", (double) loc.pitch());
    }

    private void saveLocations() {
        YamlConfiguration config = new YamlConfiguration();
        StoredLocation currentHub = hub;
        if (currentHub != null) {
            writeLocation(config, "hub", currentHub);
        }
        for (Map.Entry<UUID, StoredLocation> entry : homes.entrySet()) {
            writeLocation(config, "homes." + entry.getKey(), entry.getValue());
        }
        String payload = config.saveToString();
        if (asyncSaves) {
            AsyncFileSaver.writeAsync(storageFile, payload, logger);
        } else {
            AsyncFileSaver.writeSync(storageFile, payload, logger);
        }
    }

    public void setHub(Location location) {
        setHub(StoredLocation.from(location));
    }

    void setHub(StoredLocation stored) {
        this.hub = stored;
        saveLocations();
    }

    public Location getHub() {
        StoredLocation current = hub;
        return current != null ? current.toBukkitLocation() : null;
    }

    StoredLocation getStoredHub() {
        return hub;
    }

    public void setHome(UUID playerId, Location location) {
        setHome(playerId, StoredLocation.from(location));
    }

    void setHome(UUID playerId, StoredLocation stored) {
        homes.put(playerId, stored);
        saveLocations();
    }

    public Location getHome(UUID playerId) {
        StoredLocation current = homes.get(playerId);
        return current != null ? current.toBukkitLocation() : null;
    }

    StoredLocation getStoredHome(UUID playerId) {
        return homes.get(playerId);
    }

    public boolean deleteHome(UUID playerId) {
        if (homes.remove(playerId) != null) {
            saveLocations();
            return true;
        }
        return false;
    }
}
