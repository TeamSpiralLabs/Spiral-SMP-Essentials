package dev.spiralsmp.plugin.commands.admin;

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
        name = "sethub",
        description = "Set the server hub teleport location.",
        permission = "spiralsmp.hub.admin"
)
public class SetHubCommand implements SpiralCommand {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .requires(ctx -> ctx.getSender().hasPermission(getInfo().permission()))
                .executes(ctx -> executeAsPlayer(ctx, player -> {
                    LocationManager locationManager = LocationManager.getInstance();
                    if (locationManager == null) {
                        player.sendMessage(Component.text("Location manager is unavailable.", NamedTextColor.RED));
                        return 0;
                    }

                    locationManager.setHub(player.getLocation());
                    MessageUtil.sendSuccessBar(player, "Server hub location updated");
                    player.sendMessage(Component.text("Server hub set to your current location.", NamedTextColor.GREEN));
                    SoundUtil.SUCCESS.play(player);
                    return Command.SINGLE_SUCCESS;
                }));
    }
}
