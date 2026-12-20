package dev.spiralsmp.plugin.managers;

import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class MuteManager implements Listener {
    private static MuteManager instance;
    private final Map<UUID, Long> mutedPlayers = new ConcurrentHashMap<>();
    private final File storageFile;
    private final Logger logger;
    private final Object saveLock = new Object();

    public MuteManager(JavaPlugin plugin) {
        this(new File(plugin.getDataFolder(), "mutes.yml"), plugin.getLogger());
        instance = this;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    MuteManager(File storageFile, Logger logger) {
        this.storageFile = storageFile;
        this.logger = logger;
        loadMutes();
    }

    public static MuteManager getInstance() {
        return instance;
    }

    public static void shutdown() {
        instance = null;
    }

    private void loadMutes() {
        if (!storageFile.exists()) return;

        YamlConfiguration config = YamlConfiguration.loadConfiguration(storageFile);
        ConfigurationSection section = config.getConfigurationSection("mutes");
        if (section == null) return;

        long now = System.currentTimeMillis();
        boolean pruned = false;

        for (String uuidStr : section.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(uuidStr);
                long expiry = section.getLong(uuidStr);
                if (expiry == -1L || expiry > now) {
                    mutedPlayers.put(uuid, expiry);
                } else {
                    pruned = true;
                }
            } catch (IllegalArgumentException e) {
                if (logger != null) {
                    logger.warning("Invalid UUID found in mutes.yml: " + uuidStr);
                }
            }
        }

        if (pruned) {
            saveMutes();
        }
    }

    private void saveMutes() {
        synchronized (saveLock) {
            File parent = storageFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            YamlConfiguration config = new YamlConfiguration();
            for (Map.Entry<UUID, Long> entry : mutedPlayers.entrySet()) {
                config.set("mutes." + entry.getKey(), entry.getValue());
            }

            try {
                config.save(storageFile);
            } catch (IOException e) {
                if (logger != null) {
                    logger.severe("Could not save to mutes.yml!");
                }
            }
        }
    }

    public void mute(UUID uuid, long durationMillis) {
        long expiry = durationMillis == -1 ? -1 : System.currentTimeMillis() + durationMillis;
        mutedPlayers.put(uuid, expiry);
        saveMutes();
    }

    public void unmute(UUID uuid) {
        if (mutedPlayers.remove(uuid) != null) {
            saveMutes();
        }
    }

    public boolean isMuted(UUID uuid) {
        Long expiry = mutedPlayers.get(uuid);
        if (expiry == null) return false;
        if (expiry == -1L) return true; // -1 permanent

        if (System.currentTimeMillis() > expiry) {
            if (mutedPlayers.remove(uuid, expiry)) {
                saveMutes();
            }
            return false;
        }
        return true;
    }

    public long getRemainingMillis(UUID uuid) {
        Long expiry = mutedPlayers.get(uuid);
        if (expiry == null) return 0;
        if (expiry == -1L) return -1;
        return Math.max(0, expiry - System.currentTimeMillis());
    }

    private static final Set<String> BLOCKED_WHISPER_COMMANDS = Set.of(
            "/minecraft:msg", "/minecraft:tell", "/minecraft:w"
    );

    public void sendMutedNotice(Player player) {
        long remaining = getRemainingMillis(player.getUniqueId());
        if (remaining == -1) {
            player.sendMessage(Component.text("You are permanently muted.").color(NamedTextColor.RED));
        } else {
            long minutes = (remaining / 1000) / 60;
            long seconds = (remaining / 1000) % 60;
            player.sendMessage(Component.text("You are muted for " + minutes + "m " + seconds + "s.").color(NamedTextColor.RED));
        }
        SoundUtil.ERROR.play(player);
    }

    @EventHandler
    public void onPlayerChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (isMuted(player.getUniqueId())) {
            event.setCancelled(true);
            sendMutedNotice(player);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent event) {
        String cmd = event.getMessage().split(" ", 2)[0].toLowerCase(Locale.ROOT);
        if (BLOCKED_WHISPER_COMMANDS.contains(cmd) && isMuted(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            sendMutedNotice(event.getPlayer());
        }
    }
}
