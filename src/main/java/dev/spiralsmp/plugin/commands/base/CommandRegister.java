package dev.spiralsmp.plugin.commands.base;

import dev.spiralsmp.plugin.Main;
import dev.spiralsmp.plugin.commands.admin.*;
import dev.spiralsmp.plugin.commands.backup.AutoBackupCommand;
import dev.spiralsmp.plugin.commands.backup.BackupCommand;
import dev.spiralsmp.plugin.commands.general.CoreCommand;
import dev.spiralsmp.plugin.commands.general.DiscordCommand;
import dev.spiralsmp.plugin.commands.general.IgnoreCommand;
import dev.spiralsmp.plugin.commands.general.MsgCommand;
import dev.spiralsmp.plugin.commands.general.PingCommand;
import dev.spiralsmp.plugin.commands.general.PlayertimeCommand;
import dev.spiralsmp.plugin.commands.general.ReplyCommand;
import dev.spiralsmp.plugin.commands.general.RulesCommand;
import dev.spiralsmp.plugin.commands.teleport.DelHomeCommand;
import dev.spiralsmp.plugin.commands.teleport.HomeCommand;
import dev.spiralsmp.plugin.commands.teleport.HubCommand;
import dev.spiralsmp.plugin.commands.teleport.RtpCommand;
import dev.spiralsmp.plugin.commands.teleport.SetHomeCommand;
import dev.spiralsmp.plugin.commands.teleport.tpa.TpAcceptCommand;
import dev.spiralsmp.plugin.commands.teleport.tpa.TpCancelCommand;
import dev.spiralsmp.plugin.commands.teleport.tpa.TpDenyCommand;
import dev.spiralsmp.plugin.commands.teleport.tpa.TpaCommand;
import dev.spiralsmp.plugin.commands.teleport.tpa.TpaManager;
import dev.spiralsmp.plugin.managers.BackupManager;
import dev.spiralsmp.plugin.registry.HelpRegistry;
import io.papermc.paper.command.brigadier.Commands;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("UnstableApiUsage")
public class CommandRegister {
    public static void registerAll(Commands paperCommands, HelpRegistry helpRegistry, TpaManager tpaManager, BackupManager backupManager, Main plugin) {
        helpRegistry.clear();

        List<SpiralCommand> commands = new ArrayList<>();

        // Core & overridden commands
        commands.add(new CoreCommand(plugin));
        commands.add(new MuteCommand());
        commands.add(new UnmuteCommand());
        commands.add(new WarnCommand());
        commands.add(new WarnCountCommand());
        commands.add(new ClearWarnsCommand());
        commands.add(new BanCommand());
        commands.add(new TempBanCommand());
        commands.add(new UnbanCommand());
        commands.add(new KickCommand());
        commands.add(new VanishCommand());
        commands.add(new FlyCommand());
        commands.add(new InventoryCommand());
        commands.add(new MsgCommand());
        commands.add(new ReplyCommand());
        commands.add(new PingCommand());
        commands.add(new PlayertimeCommand());

        if (plugin.getConfig().getBoolean("modules.rules", true)) {
            boolean hasRules = plugin.getConfig().getStringList("rules").stream()
                    .anyMatch(line -> !line.trim().isEmpty());
            if (hasRules) {
                commands.add(new RulesCommand(plugin));
            }
        }

        if (plugin.getConfig().getBoolean("modules.discord", true)
                && !plugin.getConfig().getString("discord-link", "").trim().isEmpty()) {
            commands.add(new DiscordCommand(plugin));
        }

        if (plugin.getConfig().getBoolean("modules.ignore", true)) {
            commands.add(new IgnoreCommand());
        }

        if (plugin.getConfig().getBoolean("modules.hub", true)) {
            commands.add(new HubCommand());
            commands.add(new SetHubCommand());
        }

        if (plugin.getConfig().getBoolean("modules.home", true)) {
            commands.add(new HomeCommand());
            commands.add(new SetHomeCommand());
            commands.add(new DelHomeCommand());
        }

        if (plugin.getConfig().getBoolean("modules.rtp", true)) {
            commands.add(new RtpCommand(plugin));
        }

        if (tpaManager != null) {
            commands.add(new TpaCommand(tpaManager));
            commands.add(new TpAcceptCommand(tpaManager));
            commands.add(new TpDenyCommand(tpaManager));
            commands.add(new TpCancelCommand(tpaManager));
        }

        if (backupManager != null) {
            commands.add(new AutoBackupCommand(backupManager));
            commands.add(new BackupCommand(backupManager));
        }

        for (SpiralCommand cmd : commands) {
            CommandInfo cmdInfo = cmd.getInfo();
            String name = cmdInfo.name();
            String description = cmdInfo.description();
            String permission = cmdInfo.permission();
            List<String> aliases = List.of(cmdInfo.aliases());

            paperCommands.register(cmd.build().build(), description, aliases);

            helpRegistry.register("/" + name, description, permission);
            for (String alias : aliases) {
                helpRegistry.registerAlias("/" + alias, "Alias for /" + name + ".", permission);
            }
        }
    }
}