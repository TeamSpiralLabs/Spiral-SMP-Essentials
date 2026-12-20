package dev.spiralsmp.plugin.commands.base;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.spiralsmp.plugin.managers.CombatManager;
import dev.spiralsmp.plugin.managers.CommandCooldownManager;
import dev.spiralsmp.plugin.managers.VanishManager;
import dev.spiralsmp.plugin.utils.MessageUtil;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.function.ToIntFunction;

@SuppressWarnings("UnstableApiUsage")
public interface SpiralCommand {
    LiteralArgumentBuilder<CommandSourceStack> build();

    default CommandInfo getInfo() {
        CommandInfo cmdInfo = this.getClass().getAnnotation(CommandInfo.class);
        if (cmdInfo == null) {
            throw new IllegalStateException("Command class " + this.getClass().getSimpleName() + " is missing @CommandInfo annotation");
        }
        return cmdInfo;
    }

    default boolean passesPreChecks(Player player) {
        CommandInfo cmdInfo = getInfo();
        String cmdName = cmdInfo.name();

        CombatManager combatManager = CombatManager.getInstance();
        if (cmdInfo.requiresCombatCheck() && combatManager != null && combatManager.isInCombat(player)) {
            long secondsLeft = combatManager.getRemainingSeconds(player);
            MessageUtil.sendCombatCooldownBar(player, cmdName, secondsLeft);
            SoundUtil.ERROR.play(player);
            return false;
        }

        CommandCooldownManager cooldownManager = CommandCooldownManager.getInstance();
        if (cmdInfo.requiresCooldownCheck() && cooldownManager != null && cooldownManager.isOnCooldown(player, cmdName)) {
            long secondsLeft = cooldownManager.getRemainingSeconds(player, cmdName);
            MessageUtil.sendCommandCooldownBar(player, cmdName, secondsLeft);
            SoundUtil.ERROR.play(player);
            return false;
        }

        return true;
    }

    default int executeAsPlayer(CommandContext<CommandSourceStack> ctx, ToIntFunction<Player> action) {
        if (!(ctx.getSource().getExecutor() instanceof Player player)) {
            ctx.getSource().getSender().sendMessage(Component.text("Only players can use this command.").color(NamedTextColor.RED));
            return 0;
        }
        return action.applyAsInt(player);
    }

    static SuggestionProvider<CommandSourceStack> suggestOnlinePlayers() {
        return (ctx, builder) -> {
            var viewer = ctx.getSource().getSender();
            VanishManager vanishManager = VanishManager.getInstance();
            String remaining = builder.getRemaining().toLowerCase();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (vanishManager != null && !vanishManager.canSee(viewer, p)) {
                    continue;
                }
                if (p.getName().toLowerCase().startsWith(remaining)) {
                    builder.suggest(p.getName());
                }
            }
            return builder.buildFuture();
        };
    }

    static boolean checkPunishable(CommandSender sender, UUID targetId, Player onlineTarget) {
        if (sender instanceof Player actor && actor.getUniqueId().equals(targetId)) {
            sender.sendMessage(Component.text("You cannot punish yourself.", NamedTextColor.RED));
            SoundUtil.ERROR.play(actor);
            return false;
        }
        if (onlineTarget != null && onlineTarget.hasPermission("spiralsmp.punish.exempt")
                && sender instanceof Player actor && !actor.isOp()) {
            sender.sendMessage(Component.text("You cannot punish this player.", NamedTextColor.RED));
            SoundUtil.ERROR.play(actor);
            return false;
        }
        return true;
    }
}