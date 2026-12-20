package dev.spiralsmp.plugin.commands.admin;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.spiralsmp.plugin.commands.base.CommandInfo;
import dev.spiralsmp.plugin.commands.base.SpiralCommand;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "kick",
        description = "Kick a player from the server.",
        permission = "spiralsmp.kick.admin"
)
public class KickCommand implements SpiralCommand {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .requires(ctx -> ctx.getSender().hasPermission(getInfo().permission()))
                .then(Commands.argument("target", StringArgumentType.word())
                        .suggests(SpiralCommand.suggestOnlinePlayers())
                        .executes(ctx -> executeKick(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "target"),
                                "No reason provided"
                        ))
                        .then(Commands.argument("reason", StringArgumentType.greedyString())
                                .executes(ctx -> executeKick(
                                        ctx.getSource(),
                                        StringArgumentType.getString(ctx, "target"),
                                        StringArgumentType.getString(ctx, "reason")
                                ))
                        )
                );
    }

    private int executeKick(CommandSourceStack source, String targetName, String reason) {
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            source.getSender().sendMessage(Component.text("Player not found or is offline.", NamedTextColor.RED));
            return 0;
        }

        if (!SpiralCommand.checkPunishable(source.getSender(), target.getUniqueId(), target)) {
            return 0;
        }

        Component kickMessage = Component.text("You have been kicked from the server.\n\nReason: ", NamedTextColor.RED)
                .append(Component.text(reason, NamedTextColor.WHITE));
        target.kick(kickMessage);

        source.getSender().sendMessage(
                Component.text("You kicked " + target.getName() + " for: " + reason, NamedTextColor.GREEN)
        );

        if (source.getSender() instanceof Player admin) {
            SoundUtil.TICK.play(admin);
        }
        return Command.SINGLE_SUCCESS;
    }
}
