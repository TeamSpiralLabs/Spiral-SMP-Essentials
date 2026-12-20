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
        name = "inventory",
        description = "View and edit a player's inventory.",
        aliases = {"invsee", "inv"},
        permission = "spiralsmp.inventory.admin"
)
public class InventoryCommand implements SpiralCommand {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .requires(ctx -> ctx.getSender().hasPermission(getInfo().permission()))
                .then(Commands.argument("target", StringArgumentType.word())
                        .suggests(SpiralCommand.suggestOnlinePlayers())
                        .executes(ctx -> executeAsPlayer(ctx, admin -> {
                            String targetName = StringArgumentType.getString(ctx, "target");
                            Player target = Bukkit.getPlayerExact(targetName);
                            if (target == null) {
                                admin.sendMessage(Component.text("Player not found or is offline.", NamedTextColor.RED));
                                SoundUtil.ERROR.play(admin);
                                return 0;
                            }

                            if (target.equals(admin)) {
                                admin.sendMessage(Component.text("You cannot open your own inventory with this command.", NamedTextColor.RED));
                                SoundUtil.ERROR.play(admin);
                                return 0;
                            }

                            admin.openInventory(target.getInventory());
                            SoundUtil.TICK.play(admin);
                            return Command.SINGLE_SUCCESS;
                        }))
                );
    }
}
