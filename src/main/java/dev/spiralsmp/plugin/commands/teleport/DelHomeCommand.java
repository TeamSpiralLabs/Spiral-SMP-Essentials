package dev.spiralsmp.plugin.commands.teleport;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.spiralsmp.plugin.commands.base.CommandInfo;
import dev.spiralsmp.plugin.commands.base.SpiralCommand;
import dev.spiralsmp.plugin.managers.LocationManager;
import dev.spiralsmp.plugin.utils.MessageUtil;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "delhome",
        description = "Delete your personal home location."
)
public class DelHomeCommand implements SpiralCommand {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .executes(ctx -> executeAsPlayer(ctx, player -> {
                    LocationManager locationManager = LocationManager.getInstance();
                    if (locationManager == null) {
                        player.sendMessage(Component.text("Location manager is unavailable.", NamedTextColor.RED));
                        return 0;
                    }

                    if (!locationManager.deleteHome(player.getUniqueId())) {
                        MessageUtil.sendErrorBar(player, "You don't have a saved home to delete");
                        SoundUtil.ERROR.play(player);
                        return 0;
                    }

                    MessageUtil.sendSuccessBar(player, "Saved home deleted");
                    SoundUtil.TICK.play(player);
                    return Command.SINGLE_SUCCESS;
                }));
    }
}
