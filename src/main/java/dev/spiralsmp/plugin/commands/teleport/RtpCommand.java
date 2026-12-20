package dev.spiralsmp.plugin.commands.teleport;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.spiralsmp.plugin.Main;
import dev.spiralsmp.plugin.commands.base.CommandInfo;
import dev.spiralsmp.plugin.commands.base.SpiralCommand;
import dev.spiralsmp.plugin.managers.CombatManager;
import dev.spiralsmp.plugin.managers.CommandCooldownManager;
import dev.spiralsmp.plugin.managers.WarmupManager;
import dev.spiralsmp.plugin.utils.MessageUtil;
import dev.spiralsmp.plugin.utils.SoundUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

@SuppressWarnings("UnstableApiUsage")
@CommandInfo(
        name = "rtp",
        description = "Randomly teleport to a safe location.",
        aliases = {"randomtp"},
        requiresCombatCheck = true,
        requiresCooldownCheck = true
)
public class RtpCommand implements SpiralCommand {
    private final Main plugin;
    private final Set<UUID> activeSearches = ConcurrentHashMap.newKeySet();

    // unsafe materials (prevent tp here)
    private static final Set<Material> UNSAFE_MATERIALS = Set.of(
            Material.LAVA, Material.WATER, Material.MAGMA_BLOCK, Material.CACTUS, Material.FIRE, Material.POWDER_SNOW
    );

    public RtpCommand(Main plugin) {
        this.plugin = plugin;
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal(getInfo().name())
                .executes(ctx -> executeAsPlayer(ctx, this::executeRtp));
    }

    private int executeRtp(Player player) {
        if (!passesPreChecks(player)) return 0;

        if (player.getWorld().getEnvironment() != World.Environment.NORMAL) {
            MessageUtil.sendErrorBar(player, "You can only use /rtp in the Overworld.");
            SoundUtil.ERROR.play(player);
            return 0;
        }

        UUID playerId = player.getUniqueId();
        if (activeSearches.contains(playerId)) {
            MessageUtil.sendErrorBar(player, "Already searching for a safe location.");
            SoundUtil.ERROR.play(player);
            return 0;
        }

        int minRadius = Math.max(0, plugin.getConfig().getInt("rtp.min-radius", 500));
        int maxRadius = Math.max(minRadius, plugin.getConfig().getInt("rtp.max-radius", 5000));

        WarmupManager.getInstance().executeWithWarmup(player, getInfo().name(), "Searching for location", () -> {
            if (!activeSearches.add(playerId)) {
                MessageUtil.sendErrorBar(player, "Already searching for a safe location.");
                SoundUtil.ERROR.play(player);
                return;
            }

            findSafeLocation(player.getWorld(), minRadius, maxRadius).whenComplete((location, error) -> {
                if (error != null || location == null) {
                    activeSearches.remove(playerId);
                    if (player.isOnline()) {
                        player.sendMessage(Component.text("Could not find a safe location. Please try again.").color(NamedTextColor.RED));
                        SoundUtil.ERROR.play(player);
                    }
                    return;
                }

                if (!player.isOnline()) {
                    activeSearches.remove(playerId);
                    return;
                }

                CombatManager combatManager = CombatManager.getInstance();
                if (combatManager != null && combatManager.isInCombat(player)) {
                    activeSearches.remove(playerId);
                    MessageUtil.sendCombatCooldownBar(player, getInfo().name(), combatManager.getRemainingSeconds(player));
                    SoundUtil.ERROR.play(player);
                    return;
                }

                player.teleportAsync(location).whenComplete((success, tpError) -> {
                    activeSearches.remove(playerId);
                    if (!player.isOnline()) return;

                    if (tpError == null && Boolean.TRUE.equals(success)) {
                        SoundUtil.SUCCESS.play(player);
                        MessageUtil.sendSuccessBar(player, "Randomly teleported!");
                        CommandCooldownManager.getInstance().setCooldown(player, getInfo().name());
                    } else {
                        player.sendMessage(Component.text("Teleportation failed. Something went wrong.").color(NamedTextColor.RED));
                        SoundUtil.ERROR.play(player);
                    }
                });
            });
        });

        return Command.SINGLE_SUCCESS;
    }

    private CompletableFuture<Location> findSafeLocation(World world, int min, int max) {
        return attemptFindSafeLocation(world, min, max, 10);
    }

    private CompletableFuture<Location> attemptFindSafeLocation(World world, int min, int max, int attemptsLeft) {
        if (attemptsLeft <= 0) {
            return CompletableFuture.completedFuture(null); // Failed to find a spot
        }

        WorldBorder border = world.getWorldBorder();
        int[] coords = pickRingCoordinate(
                min,
                max,
                border.getCenter().getX(),
                border.getCenter().getZ(),
                border.getSize() / 2.0,
                ThreadLocalRandom.current()
        );
        int x = coords[0];
        int z = coords[1];

        // load chunk
        return world.getChunkAtAsync(x >> 4, z >> 4).thenCompose(chunk -> {
            int y = world.getHighestBlockYAt(x, z);

            Block block = world.getBlockAt(x, y, z);
            Block blockAbove = world.getBlockAt(x, y + 1, z);
            Block blockAbove2 = world.getBlockAt(x, y + 2, z);

            // check if block is solid and safe
            if (!UNSAFE_MATERIALS.contains(block.getType()) && block.getType().isSolid()
                    && blockAbove.getType().isAir() && blockAbove2.getType().isAir()) {

                // center player
                Location loc = new Location(world, x + 0.5, y + 1, z + 0.5);
                return CompletableFuture.completedFuture(loc);
            } else {
                // if unsafe
                return attemptFindSafeLocation(world, min, max, attemptsLeft - 1);
            }
        });
    }

    static int[] pickRingCoordinate(
            int minRadius,
            int maxRadius,
            double centerX,
            double centerZ,
            double borderHalfSize,
            RandomGenerator rng
    ) {
        double safeHalf = Math.max(0.0, borderHalfSize - 16.0);
        double effectiveMax = Math.min(maxRadius, safeHalf);
        double effectiveMin = Math.min(minRadius, effectiveMax);

        double theta = rng.nextDouble() * 2.0 * Math.PI;
        double minSq = effectiveMin * effectiveMin;
        double maxSq = effectiveMax * effectiveMax;
        double radius = Math.sqrt(rng.nextDouble() * (maxSq - minSq) + minSq);

        int x = (int) Math.round(centerX + radius * Math.cos(theta));
        int z = (int) Math.round(centerZ + radius * Math.sin(theta));

        if (safeHalf > 0.0) {
            int minX = (int) Math.ceil(centerX - safeHalf);
            int maxX = (int) Math.floor(centerX + safeHalf);
            int minZ = (int) Math.ceil(centerZ - safeHalf);
            int maxZ = (int) Math.floor(centerZ + safeHalf);
            x = Math.max(minX, Math.min(maxX, x));
            z = Math.max(minZ, Math.min(maxZ, z));
        }

        return new int[]{x, z};
    }
}
