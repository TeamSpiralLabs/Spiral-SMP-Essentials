package dev.spiralsmp.plugin.commands.admin;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.spiralsmp.plugin.commands.base.CommandInfo;
import dev.spiralsmp.plugin.commands.base.SpiralCommand;
import dev.spiralsmp.plugin.managers.WarnManager;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.List;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "warncount",
        description = "Check how many warnings a player has.",
        aliases = {"warnings"},
        permission = "spiralsmp.warn.admin"
)
public class WarnCountCommand implements SpiralCommand {
    private static final int MAX_RECENT_SHOWN = 5;

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .requires(ctx -> ctx.getSender().hasPermission(getInfo().permission()))
                .then(Commands.argument("target", StringArgumentType.word())
                        .suggests(SpiralCommand.suggestOnlinePlayers())
                        .executes(ctx -> executeCheck(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "target")
                        ))
                );
    }

    private int executeCheck(CommandSourceStack source, String targetName) {
        OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(targetName);

        if (target == null || (!target.hasPlayedBefore() && !target.isOnline())) {
            source.getSender().sendMessage(Component.text("Player not found.").color(NamedTextColor.RED));
            return 0;
        }

        List<WarnManager.WarnRecord> history = WarnManager.getInstance().getWarnHistory(target.getUniqueId());
        int warnCount = history.size();
        String displayName = target.getName() != null ? target.getName() : targetName;

        source.getSender().sendMessage(
                Component.text("Total Warnings for ").color(NamedTextColor.GRAY)
                        .append(Component.text(displayName).color(NamedTextColor.GOLD))
                        .append(Component.text(": ").color(NamedTextColor.GRAY))
                        .append(Component.text(warnCount).color(warnCount > 0 ? NamedTextColor.RED : NamedTextColor.GREEN)));

        if (warnCount > 0) {
            int start = Math.max(0, warnCount - MAX_RECENT_SHOWN);
            for (int i = start; i < warnCount; i++) {
                WarnManager.WarnRecord record = history.get(i);
                source.getSender().sendMessage(
                        Component.text("  #" + (i + 1) + ": ", NamedTextColor.DARK_GRAY)
                                .append(Component.text(record.reason(), NamedTextColor.WHITE))
                                .append(Component.text(" (by " + record.issuer() + ")", NamedTextColor.GRAY))
                );
            }
        }

        if (source.getSender() instanceof Player player) SoundUtil.TICK.play(player);
        return 1;
    }
}
