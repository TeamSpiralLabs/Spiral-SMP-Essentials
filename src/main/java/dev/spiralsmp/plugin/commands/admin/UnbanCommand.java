package dev.spiralsmp.plugin.commands.admin;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.spiralsmp.plugin.commands.base.CommandInfo;
import dev.spiralsmp.plugin.commands.base.SpiralCommand;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.ban.BanListType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.BanEntry;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "unban",
        description = "Unban a player.",
        aliases = {"pardon"},
        permission = "spiralsmp.ban.admin"
)
public class UnbanCommand implements SpiralCommand {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .requires(ctx -> ctx.getSender().hasPermission(getInfo().permission()))
                .then(Commands.argument("target", StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            String remaining = builder.getRemaining().toLowerCase();
                            BanList<PlayerProfile> banList = Bukkit.getBanList(BanListType.PROFILE);
                            for (BanEntry<? super PlayerProfile> entry : banList.getEntries()) {
                                if (entry.getBanTarget() instanceof PlayerProfile profile) {
                                    String name = profile.getName();
                                    if (name != null && name.toLowerCase().startsWith(remaining)) {
                                        builder.suggest(name);
                                    }
                                }
                            }
                            return builder.buildFuture();
                        })
                        .executes(ctx -> executeUnban(
                                ctx.getSource(),
                                StringArgumentType.getString(ctx, "target")
                        ))
                );
    }

    private int executeUnban(CommandSourceStack source, String targetName) {
        BanList<PlayerProfile> banList = Bukkit.getBanList(BanListType.PROFILE);
        PlayerProfile matched = null;
        for (BanEntry<? super PlayerProfile> entry : banList.getEntries()) {
            if (entry.getBanTarget() instanceof PlayerProfile profile) {
                String name = profile.getName();
                if (name != null && name.equalsIgnoreCase(targetName)) {
                    matched = profile;
                    break;
                }
            }
        }

        if (matched == null) {
            source.getSender().sendMessage(Component.text("Player '" + targetName + "' is not currently banned.", NamedTextColor.RED));
            return 0;
        }

        banList.pardon(matched);

        String displayName = matched.getName() != null ? matched.getName() : targetName;
        source.getSender().sendMessage(Component.text("You have unbanned " + displayName + ".", NamedTextColor.GREEN));

        if (source.getSender() instanceof Player admin) {
            SoundUtil.TICK.play(admin);
        }
        return Command.SINGLE_SUCCESS;
    }
}
