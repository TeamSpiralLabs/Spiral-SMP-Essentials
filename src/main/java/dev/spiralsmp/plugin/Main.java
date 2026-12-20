package dev.spiralsmp.plugin;

import dev.spiralsmp.plugin.commands.base.CommandRegister;
import dev.spiralsmp.plugin.commands.teleport.tpa.TpaManager;
import dev.spiralsmp.plugin.events.DimensionBlockerListener;
import dev.spiralsmp.plugin.managers.*;
import dev.spiralsmp.plugin.registry.HelpRegistry;
import dev.spiralsmp.plugin.utils.AsyncFileSaver;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.plugin.java.JavaPlugin;

public class Main extends JavaPlugin {
    private BackupManager backupManager;

    public BackupManager getBackupManager() {
        return backupManager;
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        saveConfig();

        // Backups
        if (getConfig().getBoolean("modules.backups", true)) {
            this.backupManager = new BackupManager(this);
            this.backupManager.startAutoBackup();
        }

        // TPA System
        TpaManager tpaManager = null;
        if (getConfig().getBoolean("modules.tpa", true)) {
            tpaManager = new TpaManager(this);
            getServer().getPluginManager().registerEvents(tpaManager, this);
        }

        // Command Registry
        HelpRegistry helpRegistry = HelpRegistry.getInstance();
        TpaManager finalTpaManager = tpaManager;
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                CommandRegister.registerAll(event.registrar(), helpRegistry, finalTpaManager, this.backupManager, this));

        // Combat Log
        if (getConfig().getBoolean("modules.combat-log", true)) {
            getServer().getPluginManager().registerEvents(CombatManager.getInstance(this), this);
        }

        // AFK Kicker
        if (getConfig().getBoolean("modules.afk-kicker", true)) {
            getServer().getPluginManager().registerEvents(AfkManager.getInstance(this), this);
        }

        // Tablist
        if (getConfig().getBoolean("modules.tablist", true)) {
            getServer().getPluginManager().registerEvents(TablistManager.getInstance(this), this);
        }

        // End Blocker
        if (getConfig().getBoolean("modules.end-blocker", false)) {
            getServer().getPluginManager().registerEvents(
                    new DimensionBlockerListener(TeleportCause.END_PORTAL, "The End"), this);
        }

        // Nether Blocker
        if (getConfig().getBoolean("modules.nether-blocker", false)) {
            getServer().getPluginManager().registerEvents(
                    new DimensionBlockerListener(TeleportCause.NETHER_PORTAL, "The Nether"), this);
        }

        // Systems that are foundational and ALWAYS enabled
        getServer().getPluginManager().registerEvents(WarmupManager.getInstance(this), this);
        getServer().getPluginManager().registerEvents(CommandCooldownManager.getInstance(this), this);
        getServer().getPluginManager().registerEvents(VanishManager.getInstance(this), this);
        getServer().getPluginManager().registerEvents(PrivateMessageManager.getInstance(), this);

        if (getConfig().getBoolean("modules.ignore", true)) {
            getServer().getPluginManager().registerEvents(IgnoreManager.getInstance(this), this);
        }

        LocationManager.getInstance(this);
        new MuteManager(this);
        new WarnManager(this);

        getLogger().info("Spiral-SMP-Essentials enabled");
    }

    @Override
    public void onDisable() {
        if (this.backupManager != null) {
            this.backupManager.stopAutoBackup();
        }

        TablistManager.shutdown();
        CombatManager.shutdown();
        AfkManager.shutdown();
        WarmupManager.shutdown();
        CommandCooldownManager.shutdown();
        VanishManager.shutdown();
        PrivateMessageManager.shutdown();
        IgnoreManager.shutdown();
        LocationManager.shutdown();
        MuteManager.shutdown();
        WarnManager.shutdown();
        AsyncFileSaver.flushAndShutdown();

        getLogger().info("Spiral-SMP-Essentials disabled");
    }
}
