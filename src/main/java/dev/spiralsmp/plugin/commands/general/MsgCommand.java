package dev.spiralsmp.plugin.commands.general;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.spiralsmp.plugin.commands.base.CommandInfo;
import dev.spiralsmp.plugin.commands.base.SpiralCommand;
import dev.spiralsmp.plugin.managers.IgnoreManager;
import dev.spiralsmp.plugin.managers.MuteManager;
import dev.spiralsmp.plugin.managers.PrivateMessageManager;
import dev.spiralsmp.plugin.managers.VanishManager;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "msg",
        description = "Send a private message to a player.",
        aliases = {"tell", "w", "whisper"}
)
public class MsgCommand implements SpiralCommand {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .then(Commands.argument("target", StringArgumentType.word())
                        .suggests(SpiralCommand.suggestOnlinePlayers())
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    CommandSender sender = ctx.getSource().getSender();
                                    String targetName = StringArgumentType.getString(ctx, "target");
                                    String message = StringArgumentType.getString(ctx, "message");
                                    Player target = Bukkit.getPlayerExact(targetName);
                                    return deliverMessage(sender, target, message);
                                })
                        )
                );
    }

    public static int deliverMessage(CommandSender sender, Player target, String message) {
        if (sender instanceof Player playerSender) {
            MuteManager muteManager = MuteManager.getInstance();
            if (muteManager != null && muteManager.isMuted(playerSender.getUniqueId())) {
                muteManager.sendMutedNotice(playerSender);
                return 0;
            }
        }

        VanishManager vanishManager = VanishManager.getInstance();
        if (target == null || !target.isOnline() || (vanishManager != null && !vanishManager.canSee(sender, target))) {
            sender.sendMessage(Component.text("Player not found or is offline.", NamedTextColor.RED));
            if (sender instanceof Player playerSender) {
                SoundUtil.ERROR.play(playerSender);
            }
            return 0;
        }

        if (sender instanceof Player playerSender && playerSender.equals(target)) {
            sender.sendMessage(Component.text("You cannot message yourself.", NamedTextColor.RED));
            SoundUtil.ERROR.play(playerSender);
            return 0;
        }

        if (sender instanceof Player playerSender && !playerSender.hasPermission("spiralsmp.ignore.bypass")) {
            IgnoreManager ignoreManager = IgnoreManager.getInstance();
            if (ignoreManager != null && ignoreManager.isIgnoring(target.getUniqueId(), playerSender.getUniqueId())) {
                sender.sendMessage(Component.text("You cannot message this player.", NamedTextColor.RED));
                SoundUtil.ERROR.play(playerSender);
                return 0;
            }
        }

        String senderName = sender.getName();
        Component toSender = Component.text("[", NamedTextColor.DARK_GRAY)
                .append(Component.text("You", NamedTextColor.GOLD))
                .append(Component.text(" -> ", NamedTextColor.GRAY))
                .append(Component.text(target.getName(), NamedTextColor.YELLOW))
                .append(Component.text("] ", NamedTextColor.DARK_GRAY))
                .append(Component.text(message, NamedTextColor.WHITE));

        Component toTarget = Component.text("[", NamedTextColor.DARK_GRAY)
                .append(Component.text(senderName, NamedTextColor.YELLOW))
                .append(Component.text(" -> ", NamedTextColor.GRAY))
                .append(Component.text("You", NamedTextColor.GOLD))
                .append(Component.text("] ", NamedTextColor.DARK_GRAY))
                .append(Component.text(message, NamedTextColor.WHITE));

        sender.sendMessage(toSender);
        target.sendMessage(toTarget);
        SoundUtil.TICK.play(target);

        if (sender instanceof Player playerSender) {
            PrivateMessageManager.getInstance().recordConversation(playerSender.getUniqueId(), target.getUniqueId());
        }
        return Command.SINGLE_SUCCESS;
    }
}
