package dev.spiralsmp.plugin.commands.admin;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.spiralsmp.plugin.commands.base.CommandInfo;
import dev.spiralsmp.plugin.commands.base.SpiralCommand;
import dev.spiralsmp.plugin.managers.WarnManager;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "clearwarns",
        description = "Clear all warnings for a player.",
        aliases = {"unwarn"},
        permission = "spiralsmp.warn.admin"
)
public class ClearWarnsCommand implements SpiralCommand {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .requires(ctx -> ctx.getSender().hasPermission(getInfo().permission()))
                .then(Commands.argument("target", StringArgumentType.word())
                        .suggests(SpiralCommand.suggestOnlinePlayers())
                        .executes(ctx -> executeClear(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "target")
                        ))
                );
    }

    private int executeClear(CommandSourceStack source, String targetName) {
        Player onlineTarget = Bukkit.getPlayerExact(targetName);
        OfflinePlayer target = onlineTarget != null ? onlineTarget : Bukkit.getOfflinePlayerIfCached(targetName);

        if (target == null || (!target.hasPlayedBefore() && !target.isOnline())) {
            source.getSender().sendMessage(Component.text("Player not found.", NamedTextColor.RED));
            return 0;
        }

        int cleared = WarnManager.getInstance().clearWarns(target.getUniqueId());
        String displayName = target.getName() != null ? target.getName() : targetName;

        if (cleared == 0) {
            source.getSender().sendMessage(Component.text(displayName + " has no warnings to clear.", NamedTextColor.YELLOW));
        } else {
            source.getSender().sendMessage(Component.text("Cleared " + cleared + " warning(s) for " + displayName + ".", NamedTextColor.GREEN));
        }

        if (source.getSender() instanceof Player admin) {
            SoundUtil.TICK.play(admin);
        }
        return Command.SINGLE_SUCCESS;
    }
}
