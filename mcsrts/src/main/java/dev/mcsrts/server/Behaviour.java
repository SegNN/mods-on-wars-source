package dev.mcsrts.server;

import dev.mcsrts.McsRts;
import dev.mcsrts.SpeechLine;
import dev.mcsrts.Stances;
import dev.mcsrts.Tactic;
import dev.mcsrts.net.RtsNetwork;
import dev.mcsrts.net.UnitView;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = McsRts.MOD_ID)
public final class Behaviour {
    private static final int BULLET_SUPPRESS_TICKS = 70;
    private static final int HIT_SUPPRESS_TICKS = 110;
    private static final int LINGER_TICKS = 40;
    private static final double SHOOTER_MATCH_RADIUS = 2.5;

    private static final Map<UUID, TrackedShot> ACTIVE_SHOTS = new HashMap<>();
    private static final Map<Integer, Long> SQUAD_SPEECH_COOLDOWN = new HashMap<>();

    private Behaviour() {
    }

    static void clear() {
        ACTIVE_SHOTS.clear();
        SQUAD_SPEECH_COOLDOWN.clear();
    }

    @SubscribeEvent
    public static void onShot(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Entity entity = event.getEntity();
        ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (!typeId.getNamespace().equals("mcs") || !typeId.getPath().equals("dropped_bomb")) {
            return;
        }

        Boolean shooterAlly = null;
        UnitState shooterState = null;
        double bestDistSq = Double.MAX_VALUE;
        Entity owner = entity instanceof TraceableEntity traceable ? traceable.getOwner() : null;
        if (owner != null && (Units.getState(owner) != null || owner instanceof Player)) {
            shooterState = Units.getState(owner);
            shooterAlly = shooterState == null || shooterState.ally;
        }

        if (shooterAlly == null) {
            for (Entity nearby : level.getEntities(entity, entity.getBoundingBox().inflate(SHOOTER_MATCH_RADIUS), e -> true)) {
                UnitState candidate = Units.getState(nearby);
                if (candidate != null || nearby instanceof Player) {
                    double distSq = nearby.distanceToSqr(entity);
                    if (distSq < bestDistSq) {
                        bestDistSq = distSq;
                        shooterAlly = candidate == null || candidate.ally;
                        shooterState = candidate;
                    }
                }
            }
        }

        if (shooterState != null) {
            shooterState.lastShotTick = level.getGameTime();
            if (level.getEntity(shooterState.entityId) instanceof Mob shooterMob) {
                AmmoManager.consumeRound(shooterMob, shooterState);
            }
        }

        if (shooterAlly != null && ACTIVE_SHOTS.size() <= 256) {
            ACTIVE_SHOTS.put(entity.getUUID(), new TrackedShot(entity, shooterAlly));
        }
    }

    @SubscribeEvent
    public static void onShotGone(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            TrackedShot shot = ACTIVE_SHOTS.remove(event.getEntity().getUUID());
            if (shot != null) {
                sweepSegment(level, shot, event.getEntity().position());
            }
        }
    }

    static void tickBullets(ServerLevel level) {
        Iterator<TrackedShot> iterator = ACTIVE_SHOTS.values().iterator();
        while (iterator.hasNext()) {
            TrackedShot shot = iterator.next();
            if (shot.entity.level() != level) {
                continue;
            }
            if (shot.entity.isRemoved()) {
                iterator.remove();
            } else {
                sweepSegment(level, shot, shot.entity.position());
                shot.prevPos = shot.entity.position();
            }
        }
    }

    private static void sweepSegment(ServerLevel level, TrackedShot shot, Vec3 endPos) {
        Vec3 segment = endPos.subtract(shot.prevPos);
        double lenSq = segment.lengthSqr();
        for (UnitState state : Units.allStates()) {
            if (state.ally == shot.shooterAlly || state.incapacitated) {
                continue;
            }
            if (!(level.getEntity(state.entityId) instanceof Mob mob)) {
                continue;
            }
            Vec3 chest = mob.position().add(0.0, 1.0, 0.0);
            double t = lenSq < 1.0E-4 ? 0.0 : Mth.clamp(chest.subtract(shot.prevPos).dot(segment) / lenSq, 0.0, 1.0);
            Vec3 closest = shot.prevPos.add(segment.scale(t));
            if (closest.distanceToSqr(chest) < 6.25) {
                suppress(mob, state, shot.originPos.add(0.0, -1.3, 0.0), BULLET_SUPPRESS_TICKS, SpeechLine.UNDER_FIRE);
            }
        }
    }

    private static void suppress(Mob mob, UnitState state, Vec3 threatPos, int durationTicks, SpeechLine line) {
        long gameTime = mob.level().getGameTime();
        if (gameTime >= state.underFireUntilTick + LINGER_TICKS) {
            speak(mob, state, line);
        }
        state.underFireUntilTick = Math.max(state.underFireUntilTick, gameTime + durationTicks);
        if (threatPos != null) {
            state.threatPos = threatPos;
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) {
            return;
        }
        UnitState state = Units.getState(mob);
        if (state == null) {
            return;
        }
        Entity attacker = event.getSource().getEntity();
        Vec3 sourcePos = attacker != null ? attacker.position() : event.getSource().getSourcePosition();
        if (sourcePos == null) {
            return;
        }
        suppress(mob, state, sourcePos, HIT_SUPPRESS_TICKS, SpeechLine.HIT);
        if (mob.getRandom().nextInt(3) == 0) {
            speak(mob, state, SpeechLine.HIT);
        }
    }

    static boolean tickCoverBehavior(ServerLevel level, Mob mob, UnitState state) {
        long gameTime = level.getGameTime();
        boolean shouldTakeCover = !state.occupyingFort
                && state.stanceOrder == Stances.StanceOrder.AUTO
                && state.threatPos != null
                && gameTime < state.underFireUntilTick + LINGER_TICKS;
        if (!shouldTakeCover) {
            state.coverPos = null;
            state.leaning = false;
            return false;
        }

        if (state.coverPos != null
                && !state.inContact
                && (gameTime + mob.getId()) % LINGER_TICKS == 0L
                && !hasClearShotFromCover(level, mob, state.coverPos, state.threatPos)) {
            state.coverPos = null;
            state.leaning = false;
        }

        if (state.coverPos == null) {
            if (gameTime < state.lastCoverSearchTick + LINGER_TICKS) {
                return false;
            }
            state.lastCoverSearchTick = gameTime;
            if (!findCoverSpot(level, mob, state)) {
                return false;
            }
            speak(mob, state, SpeechLine.COVER);
        }

        state.targetPos = state.coverPos;
        Vec3 delta = state.coverPos.subtract(mob.position());
        if (delta.horizontalDistance() > 0.35 || Math.abs(delta.y) > 0.8) {
            state.leaning = false;
            Units.moveUnitAlongPath(mob, state, state.coverPos, 1.2);
            return true;
        }

        Units.plantUnit(mob, state);
        state.leaning = state.coverIsHigh && !state.inContact && gameTime - state.lastDamagedTick < 25L;
        if (state.leaning) {
            float yaw = (float) (Mth.atan2(-state.coverFace.getStepZ(), -state.coverFace.getStepX())
                    * (180.0 / Math.PI)) - 90.0F;
            mob.setYRot(yaw);
            mob.yBodyRot = yaw;
            mob.yHeadRot = yaw + (mob.getId() % 2 == 0 ? 35.0F : -35.0F);
        }
        return true;
    }

    private static boolean findCoverSpot(ServerLevel level, Mob mob, UnitState state) {
        List<Vec3> candidates = new GridPathfinder(level).spreadPositions(
                mob.position(), 700, 0.45, pos -> pos.distanceToSqr(mob.position()) < 50.0);
        double bestScore = Double.MAX_VALUE;
        for (int i = 0; i < candidates.size(); ++i) {
            Vec3 candidate = candidates.get(i);
            Vec3 toThreat = state.threatPos.subtract(candidate);
            Direction[] faces = {
                    toThreat.x > 0.0 ? Direction.EAST : Direction.WEST,
                    toThreat.z > 0.0 ? Direction.SOUTH : Direction.NORTH
            };
            for (Direction dir : faces) {
                double alignment = (toThreat.x * dir.getStepX() + toThreat.z * dir.getStepZ())
                        / Math.max(0.1, toThreat.horizontalDistance());
                if (alignment < 0.45) {
                    continue;
                }
                Vec3 wallCheck = candidate.add(dir.getStepX() * 0.6, 0.0, dir.getStepZ() * 0.6);
                if (!hasCoverBlock(level, wallCheck.add(0.0, 0.4, 0.0))) {
                    continue;
                }
                boolean highCover = hasCoverBlock(level, wallCheck.add(0.0, 1.4, 0.0));
                double score = Math.sqrt(i) * 0.45 + (highCover ? 0.5 : 0.0);
                if (score < bestScore
                        && !isCoverTaken(state, candidate)
                        && hasClearShotFromCover(level, mob, candidate, state.threatPos)) {
                    bestScore = score;
                    state.coverPos = candidate;
                    state.coverIsHigh = highCover;
                    state.coverFace = dir;
                }
            }
        }
        return state.coverPos != null;
    }

    private static boolean hasClearShotFromCover(ServerLevel level, Mob mob, Vec3 coverPos, Vec3 threatPos) {
        return level.clip(new ClipContext(
                coverPos.add(0.0, 1.45, 0.0),
                threatPos.add(0.0, 1.2, 0.0),
                Block.COLLIDER,
                Fluid.NONE,
                mob)).getType() == Type.MISS;
    }

    private static boolean hasCoverBlock(ServerLevel level, Vec3 pos) {
        BlockPos blockPos = BlockPos.containing(pos);
        return !level.getBlockState(blockPos).getCollisionShape(level, blockPos).isEmpty()
                && !GridPathfinder.isPassableDoorOrGate(level.getBlockState(blockPos));
    }

    private static boolean isCoverTaken(UnitState self, Vec3 candidate) {
        for (UnitState other : Units.allStates()) {
            if (other != self && other.coverPos != null && other.coverPos.distanceToSqr(candidate) < 0.8) {
                return true;
            }
        }
        return false;
    }

    static Stances.Pose computePose(Mob mob, UnitState state, long gameTime) {
        if (state.incapacitated) {
            return Stances.Pose.NONE;
        }
        if (state.order == UnitView.OrderMode.BUILD && mob.getTarget() == null) {
            return state.buildTicks > 0 ? Stances.Pose.DIG : Stances.Pose.CARRY;
        }
        if (state.tactic == Tactic.SNEAK
                && (state.moveState == UnitState.MoveState.MARCH || state.moveState == UnitState.MoveState.STEP)) {
            return Stances.Pose.SNEAK;
        }
        if (state.leaning) {
            return Stances.Pose.LEAN;
        }
        if (gameTime < state.signalUntilTick) {
            return Stances.Pose.SIGNAL;
        }
        boolean stationary = state.moveState != UnitState.MoveState.MARCH && state.moveState != UnitState.MoveState.STEP;
        return stationary
                && gameTime < state.underFireUntilTick
                && !state.inContact
                && Stances.getStance(mob) != Stances.Stance.PRONE
                ? Stances.Pose.DUCK
                : Stances.Pose.NONE;
    }

    static void announceOrderAck(ServerLevel level, List<Mob> units) {
        if (!units.isEmpty()) {
            Mob speaker = units.get(level.getRandom().nextInt(units.size()));
            UnitState state = Units.getState(speaker);
            state.signalUntilTick = level.getGameTime() + 24L;
            speak(speaker, state, SpeechLine.ROGER);
        }
    }

    static void speak(Mob mob, UnitState state, SpeechLine line) {
        long gameTime = mob.level().getGameTime();
        int cooldownKey = state.squadId * SpeechLine.values().length + line.ordinal();
        if (gameTime - state.lastSpeechTick >= 60L
                && gameTime - SQUAD_SPEECH_COOLDOWN.getOrDefault(cooldownKey, -1000L) >= 160L) {
            state.lastSpeechTick = gameTime;
            SQUAD_SPEECH_COOLDOWN.put(cooldownKey, gameTime);
            RtsNetwork.sendToTracking(
                    mob,
                    new RtsNetwork.SpeechPacket(mob.getId(), line, mob.getRandom().nextInt(line.variants)));
        }
    }

    private static final class TrackedShot {
        final Entity entity;
        final Vec3 originPos;
        final boolean shooterAlly;
        Vec3 prevPos;

        TrackedShot(Entity entity, boolean shooterAlly) {
            this.entity = entity;
            this.originPos = entity.position();
            this.prevPos = this.originPos;
            this.shooterAlly = shooterAlly;
        }
    }
}
