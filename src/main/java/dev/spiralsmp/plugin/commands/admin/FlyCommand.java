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
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "fly",
        description = "Toggle flight mode.",
        permission = "spiralsmp.fly.admin"
)
public class FlyCommand implements SpiralCommand {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .requires(ctx -> ctx.getSender().hasPermission(getInfo().permission()))
                .executes(ctx -> executeAsPlayer(ctx, player -> toggleFlight(player, player)))
                .then(Commands.argument("target", StringArgumentType.word())
                        .suggests(SpiralCommand.suggestOnlinePlayers())
                        .executes(ctx -> {
                            CommandSender sender = ctx.getSource().getSender();
                            Player target = Bukkit.getPlayerExact(StringArgumentType.getString(ctx, "target"));
                            if (target == null) {
                                sender.sendMessage(Component.text("Player not found or is offline.", NamedTextColor.RED));
                                return 0;
                            }
                            return toggleFlight(sender, target);
                        })
                );
    }

    private int toggleFlight(CommandSender sender, Player target) {
        boolean enable = !target.getAllowFlight();
        target.setAllowFlight(enable);
        if (!enable && target.isFlying()) {
            target.setFlying(false);
        }

        String stateText = enable ? "enabled" : "disabled";
        NamedTextColor stateColor = enable ? NamedTextColor.GREEN : NamedTextColor.YELLOW;

        target.sendMessage(Component.text("Flight " + stateText + ".", stateColor));
        if (!sender.equals(target)) {
            sender.sendMessage(Component.text("Flight " + stateText + " for " + target.getName() + ".", stateColor));
        }

        if (sender instanceof Player admin) {
            SoundUtil.TICK.play(admin);
        }
        return Command.SINGLE_SUCCESS;
    }
}
