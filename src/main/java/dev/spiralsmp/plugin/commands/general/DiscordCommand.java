package dev.spiralsmp.plugin.commands.general;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.spiralsmp.plugin.Main;
import dev.spiralsmp.plugin.commands.base.CommandInfo;
import dev.spiralsmp.plugin.commands.base.SpiralCommand;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "discord",
        description = "Get the server Discord invite link."
)
public class DiscordCommand implements SpiralCommand {
    private final Main plugin;

    public DiscordCommand(Main plugin) {
        this.plugin = plugin;
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .executes(ctx -> sendDiscordLink(ctx.getSource()));
    }

    private int sendDiscordLink(CommandSourceStack source) {
        String link = plugin.getConfig().getString("discord-link", "").trim();
        if (link.isEmpty()) {
            source.getSender().sendMessage(Component.text("Discord link has not been configured.", NamedTextColor.RED));
            return 0;
        }

        Component linkComponent = Component.text(link, NamedTextColor.AQUA)
                .decorate(TextDecoration.UNDERLINED);

        if (link.startsWith("https://") || link.startsWith("http://")) {
            linkComponent = linkComponent
                    .clickEvent(ClickEvent.openUrl(link))
                    .hoverEvent(HoverEvent.showText(Component.text("Click to open Discord", NamedTextColor.GRAY)));
        }

        source.getSender().sendMessage(
                Component.text("Join our Discord: ", NamedTextColor.GOLD)
                        .append(linkComponent)
        );

        if (source.getSender() instanceof Player player) {
            SoundUtil.TICK.play(player);
        }
        return Command.SINGLE_SUCCESS;
    }
}
