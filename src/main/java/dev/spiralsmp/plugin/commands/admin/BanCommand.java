package dev.spiralsmp.plugin.commands.admin;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.spiralsmp.plugin.commands.base.CommandInfo;
import dev.spiralsmp.plugin.commands.base.SpiralCommand;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.ban.BanListType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.time.Instant;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "ban",
        description = "Permanently ban a player.",
        permission = "spiralsmp.ban.admin"
)
public class BanCommand implements SpiralCommand {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .requires(ctx -> ctx.getSender().hasPermission(getInfo().permission()))
                .then(Commands.argument("target", StringArgumentType.word())
                        .suggests(SpiralCommand.suggestOnlinePlayers())
                        .executes(ctx -> executeBan(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "target"),
                                "No reason provided"
                        ))
                        .then(Commands.argument("reason", StringArgumentType.greedyString())
                                .executes(ctx -> executeBan(
                                        ctx.getSource(),
                                        StringArgumentType.getString(ctx, "target"),
                                        StringArgumentType.getString(ctx, "reason")
                                ))
                        )
                );
    }

    private int executeBan(CommandSourceStack source, String targetName, String reason) {
        Player onlineTarget = Bukkit.getPlayerExact(targetName);
        OfflinePlayer target = onlineTarget != null ? onlineTarget : Bukkit.getOfflinePlayerIfCached(targetName);

        if (target == null || (!target.hasPlayedBefore() && !target.isOnline())) {
            source.getSender().sendMessage(Component.text("Player not found.", NamedTextColor.RED));
            return 0;
        }

        if (!SpiralCommand.checkPunishable(source.getSender(), target.getUniqueId(), onlineTarget)) {
            return 0;
        }

        String displayName = target.getName() != null ? target.getName() : targetName;
        Bukkit.getBanList(BanListType.PROFILE).addBan(
                target.getPlayerProfile(),
                reason,
                (Instant) null,
                source.getSender().getName()
        );

        if (onlineTarget != null) {
            Component kickMessage = Component.text("You have been permanently banned.\n\nReason: ", NamedTextColor.RED)
                    .append(Component.text(reason, NamedTextColor.WHITE));
            onlineTarget.kick(kickMessage);
        }

        source.getSender().sendMessage(
                Component.text("You have banned " + displayName + " for: " + reason, NamedTextColor.GREEN)
        );

        if (source.getSender() instanceof Player admin) {
            SoundUtil.TICK.play(admin);
        }
        return Command.SINGLE_SUCCESS;
    }
}
