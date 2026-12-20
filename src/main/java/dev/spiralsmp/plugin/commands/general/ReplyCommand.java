package dev.spiralsmp.plugin.commands.general;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.spiralsmp.plugin.commands.base.CommandInfo;
import dev.spiralsmp.plugin.commands.base.SpiralCommand;
import dev.spiralsmp.plugin.managers.PrivateMessageManager;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "reply",
        description = "Reply to the last player who messaged you.",
        aliases = {"r"}
)
public class ReplyCommand implements SpiralCommand {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .then(Commands.argument("message", StringArgumentType.greedyString())
                        .executes(ctx -> executeAsPlayer(ctx, player -> {
                            UUID partnerId = PrivateMessageManager.getInstance().getLastPartner(player.getUniqueId());
                            if (partnerId == null) {
                                player.sendMessage(Component.text("You have nobody to reply to.", NamedTextColor.RED));
                                SoundUtil.ERROR.play(player);
                                return 0;
                            }

                            Player target = Bukkit.getPlayer(partnerId);
                            return MsgCommand.deliverMessage(player, target, StringArgumentType.getString(ctx, "message"));
                        }))
                );
    }
}
