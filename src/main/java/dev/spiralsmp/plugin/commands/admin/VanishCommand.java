package dev.spiralsmp.plugin.commands.admin;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.spiralsmp.plugin.commands.base.CommandInfo;
import dev.spiralsmp.plugin.commands.base.SpiralCommand;
import dev.spiralsmp.plugin.managers.VanishManager;
import dev.spiralsmp.plugin.utils.MessageUtil;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "vanish",
        description = "Hide yourself from other players.",
        aliases = {"v"},
        permission = "spiralsmp.vanish.admin"
)
public class VanishCommand implements SpiralCommand {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .requires(ctx -> ctx.getSender().hasPermission(getInfo().permission()))
                .executes(ctx -> executeAsPlayer(ctx, player -> {
                    VanishManager vanishManager = VanishManager.getInstance();
                    if (vanishManager == null) {
                        player.sendMessage(Component.text("Vanish system is unavailable.", NamedTextColor.RED));
                        return 0;
                    }

                    boolean vanished = vanishManager.toggleVanish(player);
                    if (vanished) {
                        MessageUtil.sendSuccessBar(player, "You are now vanished");
                        player.sendMessage(Component.text("Vanish enabled. You are hidden from players and the tablist.", NamedTextColor.GREEN));
                    } else {
                        MessageUtil.sendActionBar(player, Component.text("You are no longer vanished", NamedTextColor.YELLOW));
                        player.sendMessage(Component.text("Vanish disabled. You are visible to everyone.", NamedTextColor.YELLOW));
                    }

                    SoundUtil.TICK.play(player);
                    return Command.SINGLE_SUCCESS;
                }));
    }
}
