package com.abyssaltech.event;

import com.abyssaltech.config.ModConfig;
import com.abyssaltech.entity.LeviathanEntity;
import com.abyssaltech.registry.ModEntities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Rare "something is out there" events for players swimming in dark, deep ocean water.
 * Conditions (all configurable): ocean biome, water column >= minWaterColumn, low light.
 */
public final class DeepOceanEvents {

    private static final Map<UUID, Long> LAST_EVENT = new HashMap<>();

    private DeepOceanEvents() {
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(DeepOceanEvents::onServerTick);
    }

    private static void onServerTick(MinecraftServer server) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.leviathanEventEnabled) return;
        long now = server.getTickCount();
        if (cfg.checkIntervalTicks <= 0 || now % cfg.checkIntervalTicks != 0) return;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || !player.isAlive()) continue;
            ServerLevel level = player.serverLevel();
            if (!level.dimension().equals(Level.OVERWORLD)) continue;
            if (!isInDeepDarkWater(level, player, cfg)) continue;

            Long last = LAST_EVENT.get(player.getUUID());
            if (last != null && now - last < cfg.cooldownTicks) continue;
            if (level.random.nextDouble() > cfg.chancePerCheck) continue;

            boolean hostile = level.random.nextDouble() < cfg.aggressiveChance;
            if (spawnLeviathanNear(level, player, hostile)) {
                LAST_EVENT.put(player.getUUID(), now);
            }
        }
    }

    public static boolean isInDeepDarkWater(ServerLevel level, ServerPlayer player, ModConfig cfg) {
        if (!player.isUnderWater()) return false;
        BlockPos pos = player.blockPosition();
        if (cfg.requireOceanBiome && !level.getBiome(pos).is(BiomeTags.IS_OCEAN)) return false;
        if (level.getMaxLocalRawBrightness(pos) > cfg.maxLightLevel) return false;
        return waterColumn(level, pos, 128) >= cfg.minWaterColumn;
    }

    /** Number of contiguous water blocks above and below the position (capped). */
    public static int waterColumn(ServerLevel level, BlockPos pos, int cap) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int count = 0;
        for (int i = 0; i < cap; i++) {
            m.set(pos.getX(), pos.getY() + i, pos.getZ());
            if (!level.getFluidState(m).is(FluidTags.WATER)) break;
            count++;
        }
        for (int i = 1; i < cap; i++) {
            m.set(pos.getX(), pos.getY() - i, pos.getZ());
            if (!level.getFluidState(m).is(FluidTags.WATER)) break;
            count++;
        }
        return count;
    }

    /** Also used by the debug command. Returns true if a Leviathan was spawned. */
    public static boolean spawnLeviathanNear(ServerLevel level, ServerPlayer player, boolean hostile) {
        ModConfig cfg = ModConfig.get();
        RandomSource random = level.random;

        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double dist = cfg.spawnDistanceMin + random.nextDouble() * Math.max(1, cfg.spawnDistanceMax - cfg.spawnDistanceMin);
            double x = player.getX() + Math.cos(angle) * dist;
            double z = player.getZ() + Math.sin(angle) * dist;
            double y = player.getY() + (random.nextDouble() - 0.5) * 12.0;

            LeviathanEntity leviathan = ModEntities.LEVIATHAN.create(level);
            if (leviathan == null) return false;
            leviathan.moveTo(x, y, z, random.nextFloat() * 360.0F, 0.0F);

            if (!isFullyInWater(level, leviathan.getBoundingBox())) continue;

            leviathan.setEvent(hostile, player.getUUID());
            level.addFreshEntity(leviathan);
            return true;
        }
        return false;
    }

    /** Samples a 3x3x3 grid of points inside the box, all must be loaded water. */
    private static boolean isFullyInWater(ServerLevel level, AABB box) {
        for (int ix = 0; ix < 3; ix++) {
            for (int iy = 0; iy < 3; iy++) {
                for (int iz = 0; iz < 3; iz++) {
                    double px = box.minX + (box.maxX - box.minX) * (ix / 2.0);
                    double py = box.minY + (box.maxY - box.minY) * (iy / 2.0);
                    double pz = box.minZ + (box.maxZ - box.minZ) * (iz / 2.0);
                    BlockPos p = BlockPos.containing(px, py, pz);
                    if (!level.isLoaded(p)) return false;
                    if (!level.getFluidState(p).is(FluidTags.WATER)) return false;
                }
            }
        }
        return true;
    }
}
