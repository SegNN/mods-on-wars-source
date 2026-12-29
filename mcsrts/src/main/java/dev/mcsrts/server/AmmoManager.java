package dev.mcsrts.server;

import dev.mcsrts.McsRts;
import dev.mcsrts.TeamColor;
import dev.mcsrts.UnitRole;
import dev.mcsrts.block.AmmoCrateBlock;
import dev.mcsrts.block.CapturePointBlock;
import dev.mcsrts.block.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class AmmoManager {
    static final double RESUPPLY_RADIUS = 8.0;
    private static final int RESUPPLY_INTERVAL_TICKS = 30;
    private static final int DRY_CHECK_INTERVAL_TICKS = 2;
    private static final int COMBAT_RESUPPLY_COOLDOWN = 60;
    private static final String ROUNDS_KEY = "rounds";

    private AmmoManager() {
    }

    private static int magSize(UnitRole role) {
        return switch (role) {
            case ASSAULT, MEDIC -> 30;
            case GUNNER -> 100;
            case SNIPER -> 10;
        };
    }

    static int maxRounds(UnitRole role) {
        int mags = switch (role) {
            case ASSAULT -> 7;
            case MEDIC, SNIPER -> 5;
            case GUNNER -> 3;
        };
        return magSize(role) * mags;
    }

    static boolean isAmmoLimited(ServerLevel level) {
        return PveWorldData.get(level.getServer().overworld()).isAmmoLimited();
    }

    static void initUnit(Mob mob, UnitState state) {
        CompoundTag tag = mob.getPersistentData().getCompound(Units.NBT_KEY);
        state.rounds = tag.contains(ROUNDS_KEY) ? tag.getInt(ROUNDS_KEY) : maxRounds(state.role);
    }

    private static void saveRounds(Mob mob, UnitState state) {
        mob.getPersistentData().getCompound(Units.NBT_KEY).putInt(ROUNDS_KEY, state.rounds);
    }

    static void consumeRound(Mob mob, UnitState state) {
        if (state.rounds > 0 && isAmmoLimited((ServerLevel) mob.level())) {
            --state.rounds;
            saveRounds(mob, state);
        }
    }

    static boolean isDry(Mob mob, UnitState state) {
        return state.rounds <= 0 && isAmmoLimited((ServerLevel) mob.level());
    }

    static int ammoPercent(UnitState state) {
        int max = maxRounds(state.role);
        return Math.max(0, Math.min(100, (state.rounds * 100 + max - 1) / max));
    }

    static void tickUnit(ServerLevel level, Mob mob, UnitState state) {
        long checkTick = level.getGameTime() + mob.getId();
        if (checkTick % RESUPPLY_INTERVAL_TICKS == 0L
                && state.rounds < maxRounds(state.role)
                && level.getGameTime() - state.lastDamagedTick >= COMBAT_RESUPPLY_COOLDOWN
                && findNearestSupply(level, state.ally, mob.position(), RESUPPLY_RADIUS) != null) {
            state.rounds = Math.min(maxRounds(state.role), Math.max(0, state.rounds) + magSize(state.role));
            saveRounds(mob, state);
            level.playSound(
                    null,
                    mob.getX(),
                    mob.getY(),
                    mob.getZ(),
                    SoundEvents.ARMOR_EQUIP_CHAIN,
                    SoundSource.NEUTRAL,
                    0.5F,
                    1.4F);
        }

        if (checkTick % DRY_CHECK_INTERVAL_TICKS == 0L && isDry(mob, state)) {
            emptyRack(mob);
        }
    }

    private static void emptyRack(Mob mob) {
        CompoundTag entityNbt = mob.saveWithoutId(new CompoundTag());
        CompoundTag squadTag = entityNbt.getCompound("McsSquadMember");
        if (squadTag.getLong("Rack") != 0L) {
            squadTag.putLong("Rack", 0L);
            try {
                mob.load(entityNbt);
            } catch (RuntimeException ex) {
                McsRts.LOGGER.warn("Could not empty the weapon of {}", mob.getUUID(), ex);
            }
        }
    }

    static Vec3 findNearestSupply(ServerLevel level, boolean ally, Vec3 fromPos, double maxDistance) {
        Vec3 best = null;
        double bestDistSq = maxDistance * maxDistance;
        for (Vec3 candidate : listTeamSupplyPositions(level, ally)) {
            double distSq = candidate.distanceToSqr(fromPos);
            if (distSq <= bestDistSq) {
                best = candidate;
                bestDistSq = distSq;
            }
        }
        return best;
    }

    private static List<Vec3> listTeamSupplyPositions(ServerLevel level, boolean ally) {
        TeamColor team = ally ? TeamColor.BLUE : TeamColor.RED;
        PveWorldData data = PveWorldData.get(level);
        List<Vec3> positions = new ArrayList<>();
        PveWorldData.MarkerType[] markerTypes = {
                PveWorldData.MarkerType.SUPPLY,
                PveWorldData.MarkerType.POINT,
                ally ? PveWorldData.MarkerType.BLUE : PveWorldData.MarkerType.RED
        };
        for (PveWorldData.MarkerType markerType : markerTypes) {
            for (BlockPos pos : data.getMarkers(markerType)) {
                if (!level.hasChunkAt(pos)) {
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                boolean valid = switch (markerType) {
                    case SUPPLY -> state.is(ModBlocks.AMMO_CRATE.get()) && state.getValue(AmmoCrateBlock.TEAM) == team;
                    case POINT -> state.is(ModBlocks.CAPTURE_POINT.get()) && state.getValue(CapturePointBlock.TEAM) == team;
                    default -> true;
                };
                if (valid) {
                    positions.add(Vec3.atBottomCenterOf(pos));
                }
            }
        }
        return positions;
    }
}
