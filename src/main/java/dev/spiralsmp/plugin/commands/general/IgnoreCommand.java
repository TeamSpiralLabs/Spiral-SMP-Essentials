package dev.spiralsmp.plugin.commands.general;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.spiralsmp.plugin.commands.base.CommandInfo;
import dev.spiralsmp.plugin.commands.base.SpiralCommand;
import dev.spiralsmp.plugin.managers.IgnoreManager;
import dev.spiralsmp.plugin.managers.VanishManager;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "ignore",
        description = "Ignore or unignore a player's messages and TPA requests.",
        aliases = {"block"}
)
public class IgnoreCommand implements SpiralCommand {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .executes(ctx -> executeAsPlayer(ctx, this::listIgnored))
                .then(Commands.literal("list")
                        .executes(ctx -> executeAsPlayer(ctx, this::listIgnored))
                )
                .then(Commands.argument("target", StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            String remaining = builder.getRemaining().toLowerCase();
                            var viewer = ctx.getSource().getSender();
                            VanishManager vanishManager = VanishManager.getInstance();
                            Set<String> suggested = new LinkedHashSet<>();

                            for (Player p : Bukkit.getOnlinePlayers()) {
                                if (p.equals(viewer)) continue;
                                if (vanishManager != null && !vanishManager.canSee(viewer, p)) continue;
                                if (p.getName().toLowerCase().startsWith(remaining)) {
                                    suggested.add(p.getName());
                                }
                            }

                            if (viewer instanceof Player player) {
                                IgnoreManager ignoreManager = IgnoreManager.getInstance();
                                if (ignoreManager != null) {
                                    for (UUID ignoredId : ignoreManager.getIgnored(player.getUniqueId())) {
                                        String name = Bukkit.getOfflinePlayer(ignoredId).getName();
                                        if (name != null && name.toLowerCase().startsWith(remaining)) {
                                            suggested.add(name);
                                        }
                                    }
                                }
                            }

                            for (String name : suggested) {
                                builder.suggest(name);
                            }
                            return builder.buildFuture();
                        })
                        .executes(ctx -> executeAsPlayer(ctx, player ->
                                toggleIgnore(player, StringArgumentType.getString(ctx, "target"))))
                );
    }

    private int listIgnored(Player player) {
        IgnoreManager ignoreManager = IgnoreManager.getInstance();
        Set<UUID> ignored = ignoreManager != null ? ignoreManager.getIgnored(player.getUniqueId()) : Set.of();

        if (ignored.isEmpty()) {
            player.sendMessage(Component.text("You are not ignoring anyone.", NamedTextColor.GRAY));
            return Command.SINGLE_SUCCESS;
        }

        List<String> names = ignored.stream()
                .map(uuid -> {
                    OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
                    return offline.getName() != null ? offline.getName() : uuid.toString();
                })
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();

        player.sendMessage(
                Component.text("Ignored players (" + names.size() + "): ", NamedTextColor.GOLD)
                        .append(Component.text(String.join(", ", names), NamedTextColor.WHITE))
        );
        return Command.SINGLE_SUCCESS;
    }

    private int toggleIgnore(Player player, String targetName) {
        IgnoreManager ignoreManager = IgnoreManager.getInstance();
        if (ignoreManager == null) {
            player.sendMessage(Component.text("Ignore system is currently unavailable.", NamedTextColor.RED));
            return 0;
        }

        UUID targetId = null;
        String resolvedName = targetName;

        Player online = Bukkit.getPlayerExact(targetName);
        if (online != null) {
            VanishManager vanishManager = VanishManager.getInstance();
            if (vanishManager == null || vanishManager.canSee(player, online) || ignoreManager.isIgnoring(player.getUniqueId(), online.getUniqueId())) {
                targetId = online.getUniqueId();
                resolvedName = online.getName();
            }
        } else {
            OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(targetName);
            if (cached != null && (cached.hasPlayedBefore() || ignoreManager.isIgnoring(player.getUniqueId(), cached.getUniqueId()))) {
                targetId = cached.getUniqueId();
                if (cached.getName() != null) {
                    resolvedName = cached.getName();
                }
            }
        }

        if (targetId == null) {
            player.sendMessage(Component.text("Player not found.", NamedTextColor.RED));
            SoundUtil.ERROR.play(player);
            return 0;
        }

        if (targetId.equals(player.getUniqueId())) {
            player.sendMessage(Component.text("You cannot ignore yourself.", NamedTextColor.RED));
            SoundUtil.ERROR.play(player);
            return 0;
        }

        boolean nowIgnored = ignoreManager.toggleIgnore(player.getUniqueId(), targetId);
        if (nowIgnored) {
            player.sendMessage(Component.text("You are now ignoring " + resolvedName + ".", NamedTextColor.YELLOW));
        } else {
            player.sendMessage(Component.text("You are no longer ignoring " + resolvedName + ".", NamedTextColor.GREEN));
        }

        SoundUtil.TICK.play(player);
        return Command.SINGLE_SUCCESS;
    }
}
