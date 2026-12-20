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
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;

import java.util.List;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "rules",
        description = "View the server rules."
)
public class RulesCommand implements SpiralCommand {
    private final Main plugin;

    public RulesCommand(Main plugin) {
        this.plugin = plugin;
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .executes(ctx -> showRules(ctx.getSource()));
    }

    private int showRules(CommandSourceStack source) {
        List<String> rules = plugin.getConfig().getStringList("rules").stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .toList();

        if (rules.isEmpty()) {
            source.getSender().sendMessage(Component.text("No rules have been configured.", NamedTextColor.RED));
            return 0;
        }

        source.getSender().sendMessage(
                Component.text("━━━ ", NamedTextColor.DARK_GRAY)
                        .append(Component.text("Server Rules", NamedTextColor.GOLD).decorate(TextDecoration.BOLD))
                        .append(Component.text(" ━━━", NamedTextColor.DARK_GRAY))
        );

        MiniMessage mm = MiniMessage.miniMessage();
        for (int i = 0; i < rules.size(); i++) {
            source.getSender().sendMessage(
                    Component.text((i + 1) + ". ", NamedTextColor.YELLOW)
                            .append(mm.deserialize(rules.get(i)))
            );
        }

        if (source.getSender() instanceof Player player) {
            SoundUtil.TICK.play(player);
        }
        return Command.SINGLE_SUCCESS;
    }
}
