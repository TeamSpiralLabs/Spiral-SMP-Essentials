package dev.spiralsmp.plugin.commands.teleport;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.spiralsmp.plugin.commands.base.CommandInfo;
import dev.spiralsmp.plugin.commands.base.SpiralCommand;
import dev.spiralsmp.plugin.managers.CommandCooldownManager;
import dev.spiralsmp.plugin.managers.LocationManager;
import dev.spiralsmp.plugin.managers.WarmupManager;
import dev.spiralsmp.plugin.utils.MessageUtil;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.Location;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "home",
        description = "Teleports the player to their home or respawn point.",
        aliases = {"base"},
        requiresCombatCheck = true,
        requiresCooldownCheck = true
)
public class HomeCommand implements SpiralCommand {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .executes(ctx -> executeAsPlayer(ctx, player -> {
                    if (!passesPreChecks(player)) return 0;

                    LocationManager locationManager = LocationManager.getInstance();
                    Location savedHome = locationManager != null ? locationManager.getHome(player.getUniqueId()) : null;
                    Location target = savedHome != null ? savedHome : player.getRespawnLocation();

                    if (target == null) {
                        SoundUtil.ERROR.play(player);
                        MessageUtil.sendErrorBar(player, "You don't have a home or respawn location set");
                        return 0;
                    }

                    WarmupManager.getInstance().executeWithWarmup(player, getInfo().name(), "Teleporting", () -> {
                        player.teleportAsync(target).thenAccept(success -> {
                            if (success) {
                                SoundUtil.SUCCESS.play(player);
                                MessageUtil.sendSuccessBar(player, "Teleported to Home");
                                CommandCooldownManager.getInstance().setCooldown(player, getInfo().name());
                            } else {
                                SoundUtil.ERROR.play(player);
                            }
                        });
                    });

                    return Command.SINGLE_SUCCESS;
                }));
    }
}
