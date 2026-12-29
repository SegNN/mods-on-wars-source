package dev.mcsrts.server;

import dev.mcsrts.McsRts;
import dev.mcsrts.SpeechLine;
import dev.mcsrts.SquadType;
import dev.mcsrts.Stances;
import dev.mcsrts.Tactic;
import dev.mcsrts.UnitRole;
import dev.mcsrts.fort.FortType;
import dev.mcsrts.net.RtsNetwork;
import dev.mcsrts.net.UnitView;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = McsRts.MOD_ID)
public final class Units {
    static final String NBT_KEY = "mcsrts";
    private static final double MOVE_ARRIVE_RADIUS = 1.1;
    private static final double FORT_ARRIVE_RADIUS = 0.35;
    private static final double HOLD_DRIFT_RADIUS = 2.5;
    private static final double EYE_HEIGHT_CARRY = 1.35;
    private static final double MEDIC_HEAL_RADIUS = 4.0;
    private static final double MEDIC_SEARCH_RADIUS = 18.0;
    private static final double CLIMB_SPEED = 0.15;

    private static UUID respawningEntityId;
    private static int pathBudget = 8;

    private static final Map<UUID, UnitState> STATES = new LinkedHashMap<>();
    private static final Map<Integer, Long> SQUAD_COMBAT_UNTIL = new HashMap<>();
    private static final Set<UUID> COMMANDERS = new HashSet<>();
    private static int nextSquadId = 1;

    private Units() {
    }

    static boolean isTracked(Entity entity) {
        return entity.getPersistentData().contains(NBT_KEY);
    }

    static int nextSquadId() {
        return nextSquadId++;
    }

    static void registerSpawnedUnit(Mob mob, boolean ally, int squadId, SquadType squadType) {
        UnitRole role = UnitRole.ofWeapon(mob.saveWithoutId(new CompoundTag()).getString("Weapon"));
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("ally", ally);
        tag.putString("role", role.name());
        tag.putInt("squad", squadId);
        tag.putString("type", squadType.name());
        mob.getPersistentData().put(NBT_KEY, tag);
        attachUnit(mob);
        if (ally) {
            STATES.get(mob.getUUID()).setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
        }
    }

    private static void attachUnit(Mob mob) {
        CompoundTag tag = mob.getPersistentData().getCompound(NBT_KEY);
        UnitRole role = parseEnum(UnitRole.class, tag.getString("role"), UnitRole.ASSAULT);
        SquadType squadType = parseEnum(SquadType.class, tag.getString("type"), SquadType.RIFLE);
        int squadId = tag.getInt("squad");
        nextSquadId = Math.max(nextSquadId, squadId + 1);

        AttributeInstance followRange = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (followRange != null && followRange.getBaseValue() < 64.0) {
            followRange.setBaseValue(64.0);
        }

        UnitState state = new UnitState(mob.getUUID(), tag.getBoolean("ally"), role, squadId, squadType);
        STATES.put(mob.getUUID(), state);
        AmmoManager.initUnit(mob, state);
        RtsMoveControl.attach(mob, state);
        installGoalHeartbeat(mob, state);
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> enumClass, String name, E fallback) {
        try {
            return Enum.valueOf(enumClass, name);
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    private static void installGoalHeartbeat(Mob mob, UnitState state) {
        state.lastGoalTick = mob.level().getGameTime();
        state.lastProneGroundTick = state.lastGoalTick;
        mob.goalSelector.addGoal(0, new Goal() {
            @Override
            public boolean canUse() {
                return true;
            }

            @Override
            public boolean requiresUpdateEveryTick() {
                return true;
            }

            @Override
            public void tick() {
                state.lastGoalTick = mob.level().getGameTime();
            }
        });
    }

    private static boolean checkIncapacitated(ServerLevel level, Mob mob, UnitState state) {
        if (!level.isPositionEntityTicking(mob.blockPosition())) {
            state.lastGoalTick = level.getGameTime();
            state.lastProneGroundTick = state.lastGoalTick;
            return false;
        }
        return level.getGameTime() - state.lastGoalTick > 30L;
    }

    private static boolean hasProneHitbox(Mob mob) {
        AABB box = mob.getBoundingBox();
        return Math.max(box.getXsize(), box.getZsize()) > mob.getBbWidth() + 0.5;
    }

    private static boolean shouldRecoverUpright(ServerLevel level, Mob mob, UnitState state) {
        if (mob.isNoAi() || !level.isPositionEntityTicking(mob.blockPosition())) {
            return false;
        }
        long gameTime = level.getGameTime();
        if (!state.wasProneOrStuck && !hasProneHitbox(mob)) {
            state.lastProneGroundTick = gameTime;
        }
        boolean staleGoal = gameTime - state.lastGoalTick >= 6L;
        if (!staleGoal && gameTime - state.lastProneGroundTick < 40L) {
            return false;
        }
        long stalledAt = staleGoal ? state.lastGoalTick : state.lastProneGroundTick;
        boolean recentExplosion = stalledAt - state.lastBlastTick <= 20L && state.lastBlastTick <= gameTime;
        return !recentExplosion || gameTime - stalledAt >= 80L;
    }

    private static void respawnUpright(ServerLevel level, Mob mob, UnitState state) {
        if (!(mob.getType().create(level) instanceof Mob replacement)) {
            return;
        }
        CompoundTag savedNbt = mob.saveWithoutId(new CompoundTag());
        int id = mob.getId();
        float health = mob.getHealth();
        double maxHealth = mob.getAttributeBaseValue(Attributes.MAX_HEALTH);
        respawningEntityId = state.entityId;
        try {
            mob.discard();
            replacement.load(savedNbt);
            replacement.setId(id);
            replacement.setDeltaMovement(Vec3.ZERO);
            replacement.fallDistance = 0.0F;
            replacement.refreshDimensions();
            if (!level.noCollision(replacement)) {
                Vec3 snapped = new GridPathfinder(level).snapToGround(
                        replacement.getX(), replacement.getY(), replacement.getZ());
                if (snapped != null) {
                    replacement.setPos(snapped);
                }
            }
            if (!level.addFreshEntity(replacement)) {
                McsRts.LOGGER.warn("Could not stand {} up again", state.entityId);
                return;
            }
        } finally {
            respawningEntityId = null;
        }

        AttributeInstance maxHpAttr = replacement.getAttribute(Attributes.MAX_HEALTH);
        if (maxHpAttr != null) {
            maxHpAttr.setBaseValue(maxHealth);
        }
        replacement.setHealth(health);
        RtsMoveControl.attach(replacement, state);
        installGoalHeartbeat(replacement, state);
        state.path = null;
        state.pathCooldown = 0;
        state.incapacitated = false;
        state.torchLit = false;
        state.pose = Stances.Pose.NONE;
    }

    static int clearAll(MinecraftServer server) {
        Pve.stopMatch();
        int removed = 0;
        for (UUID id : new ArrayList<>(STATES.keySet())) {
            for (ServerLevel level : server.getAllLevels()) {
                Entity entity = level.getEntity(id);
                if (entity != null) {
                    entity.discard();
                    ++removed;
                }
            }
        }
        STATES.clear();
        SQUAD_COMBAT_UNTIL.clear();
        FortBuilder.clear();
        Behaviour.clear();
        TacticsEngine.clear();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (COMMANDERS.contains(player.getUUID())) {
                syncCommander(player, true);
            }
        }
        return removed;
    }

    public static void setCommanderActive(ServerPlayer player, boolean active) {
        if (active && player.hasPermissions(2)) {
            COMMANDERS.add(player.getUUID());
            syncCommander(player, true);
        } else {
            COMMANDERS.remove(player.getUUID());
        }
    }

    static List<Mob> resolveUnitsByIds(ServerLevel level, int[] entityIds) {
        List<Mob> result = new ArrayList<>();
        for (int entityId : entityIds) {
            if (level.getEntity(entityId) instanceof Mob mob && mob.isAlive()) {
                UnitState state = STATES.get(mob.getUUID());
                if (state != null && state.ally && !state.incapacitated && !result.contains(mob)) {
                    result.add(mob);
                }
            }
        }
        return result;
    }

    static List<Mob> findNearestIdleAllySquad(ServerLevel level, Vec3 pos) {
        int bestSquad = -1;
        double bestDistSq = Double.MAX_VALUE;
        for (UnitState state : STATES.values()) {
            if (state.ally
                    && !state.incapacitated
                    && state.order != UnitView.OrderMode.ATTACK
                    && state.order != UnitView.OrderMode.BUILD
                    && level.getEntity(state.entityId) instanceof Mob mob
                    && mob.isAlive()) {
                double distSq = mob.position().distanceToSqr(pos);
                if (state.occupyingFort || state.order == UnitView.OrderMode.MOVE) {
                    distSq += 1.0E8;
                }
                if (distSq < bestDistSq) {
                    bestSquad = state.squadId;
                    bestDistSq = distSq;
                }
            }
        }

        List<Mob> squadMobs = new ArrayList<>();
        for (UnitState state : STATES.values()) {
            if (state.ally
                    && !state.incapacitated
                    && state.squadId == bestSquad
                    && level.getEntity(state.entityId) instanceof Mob mob
                    && mob.isAlive()) {
                squadMobs.add(mob);
            }
        }
        return squadMobs;
    }

    static UnitState getState(Entity entity) {
        return STATES.get(entity.getUUID());
    }

    static Collection<UnitState> allStates() {
        return STATES.values();
    }

    public static void handleOrder(ServerPlayer player, RtsNetwork.UnitOrderPacket packet) {
        if (!player.hasPermissions(2)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        List<Mob> selected = resolveUnitsByIds(level, packet.unitIds());
        if (selected.isEmpty()) {
            return;
        }
        if (packet.kind() == RtsNetwork.OrderKind.MOVE || packet.kind() == RtsNetwork.OrderKind.ATTACK) {
            Behaviour.announceOrderAck(level, selected);
        }

        switch (packet.kind()) {
            case STOP -> selected.forEach(mob ->
                    STATES.get(mob.getUUID()).setOrder(UnitView.OrderMode.HOLD, mob.position(), null));
            case ATTACK -> {
                Entity target = level.getEntity(packet.targetId());
                UnitState targetState = target == null ? null : STATES.get(target.getUUID());
                if (targetState == null || targetState.ally || targetState.incapacitated) {
                    return;
                }
                Tactic tactic = tacticByOrdinal(packet.tacticOrdinal());
                if (tactic != null && target instanceof Mob enemyMob) {
                    TacticsEngine.execute(level, selected, tactic, target.position(), enemyMob);
                } else {
                    selected.forEach(mob -> STATES.get(mob.getUUID())
                            .setOrder(UnitView.OrderMode.ATTACK, target.position(), target.getUUID()));
                }
            }
            case MOVE -> {
                Vec3 dest = packet.targetPos();
                FortBuilder.FortPlan plan = FortBuilder.findPlanAt(level, (int) Math.floor(dest.x), (int) Math.floor(dest.z));
                if (plan == null || (plan.isDone() && plan.type == FortType.WIRE)) {
                    Tactic tactic = tacticByOrdinal(packet.tacticOrdinal());
                    if (tactic != null) {
                        TacticsEngine.execute(level, selected, tactic, dest, null);
                    } else {
                        issueMoveOrder(level, selected, dest);
                    }
                } else if (plan.isDone()) {
                    assignFortGarrison(level, selected, plan, squadCenter(selected));
                } else {
                    FortBuilder.assignBuilders(selected, plan);
                }
            }
            case STANCE -> {
                if (packet.targetId() < 0 || packet.targetId() >= Stances.StanceOrder.values().length) {
                    return;
                }
                Stances.StanceOrder order = Stances.StanceOrder.values()[packet.targetId()];
                for (Mob mob : selected) {
                    UnitState state = STATES.get(mob.getUUID());
                    state.stanceOrder = order;
                    state.lastStanceChangeTick = 0L;
                    updateStance(level, mob, state, true);
                }
            }
        }
        syncCommander(player, true);
    }

    private static Tactic tacticByOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < Tactic.values().length ? Tactic.values()[ordinal] : null;
    }

    static void assignFortGarrison(ServerLevel level, List<Mob> units, FortBuilder.FortPlan plan, Vec3 approachPos) {
        Set<Vec3> occupiedSlots = new HashSet<>();
        Set<UUID> assigningIds = new HashSet<>();
        units.forEach(mob -> assigningIds.add(mob.getUUID()));
        for (UnitState state : STATES.values()) {
            if (state.occupyingFort && !assigningIds.contains(state.entityId)) {
                occupiedSlots.add(state.targetPos);
            }
        }

        boolean prioritizeSniper = plan.type == FortType.TOWER;
        List<Mob> ordered = new ArrayList<>(units);
        ordered.sort(Comparator.comparingInt(mob -> switch (STATES.get(mob.getUUID()).role) {
            case ASSAULT -> 2;
            case GUNNER -> prioritizeSniper ? 1 : 0;
            case MEDIC -> 3;
            case SNIPER -> prioritizeSniper ? 0 : 1;
        }));

        for (FortBuilder.SlotPose slot : FortBuilder.getSlots(level, plan, approachPos)) {
            if (ordered.isEmpty()) {
                return;
            }
            if (!occupiedSlots.contains(slot.pos())) {
                UnitState state = STATES.get(ordered.remove(0).getUUID());
                state.setOrder(UnitView.OrderMode.MOVE, slot.pos(), null);
                state.occupyingFort = true;
                state.occupiedFortType = plan.type;
                state.facingDir = slot.facing();
                state.climbPos = plan.ladderEntry;
            }
        }

        if (!ordered.isEmpty()) {
            List<Vec3> overflow = new GridPathfinder(level).spreadPositions(
                    Vec3.atBottomCenterOf(plan.anchor),
                    ordered.size(),
                    1.4,
                    pos -> FortBuilder.findPlanAt(level, (int) Math.floor(pos.x), (int) Math.floor(pos.z)) == null);
            for (int i = 0; i < ordered.size(); ++i) {
                Vec3 pos = i < overflow.size() ? overflow.get(i) : Vec3.atBottomCenterOf(plan.anchor);
                STATES.get(ordered.get(i).getUUID()).setOrder(UnitView.OrderMode.MOVE, pos, null);
            }
        }
    }

    public static boolean canMedpostHeal(net.minecraft.world.entity.LivingEntity entity, BlockPos pos) {
        boolean aiFort = entity.level() instanceof ServerLevel level && FortBuilder.isAiFortAt(level, pos);
        if (entity instanceof Player) {
            return !aiFort;
        }
        UnitState state = STATES.get(entity.getUUID());
        return state != null && state.ally != aiFort && !state.incapacitated;
    }

    static void issueMoveOrder(ServerLevel level, List<Mob> units, Vec3 target) {
        issueMoveOrder(level, units, target, 1.0);
    }

    static void issueMoveOrder(ServerLevel level, List<Mob> units, Vec3 target, double spacingScale) {
        Vec3 center = squadCenter(units);
        Vec3 delta = new Vec3(target.x - center.x, 0.0, target.z - center.z);
        Vec3 forward = delta.lengthSqr() < 0.01 ? new Vec3(0.0, 0.0, 1.0) : delta.normalize();
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);

        Map<Integer, List<Mob>> bySquad = new LinkedHashMap<>();
        for (Mob mob : units) {
            bySquad.computeIfAbsent(STATES.get(mob.getUUID()).squadId, k -> new ArrayList<>()).add(mob);
        }

        List<List<Mob>> squads = new ArrayList<>(bySquad.values());
        squads.sort(Comparator.comparingDouble(sq -> squadCenter(sq).dot(right)));
        double unitSpacing = 2.2 * spacingScale;
        double squadGap = 3.0 * spacingScale;
        double totalWidth = (squads.size() - 1) * squadGap;
        for (List<Mob> sq : squads) {
            totalWidth += (formationCols(sq.size()) - 1) * unitSpacing;
        }

        double offset = -totalWidth / 2.0;
        Map<Mob, Vec3> destinations = new LinkedHashMap<>();
        for (List<Mob> sq : squads) {
            double squadWidth = (formationCols(sq.size()) - 1) * unitSpacing;
            layoutSquadGrid(sq, target.add(right.scale(offset + squadWidth / 2.0)), forward, right, unitSpacing, destinations);
            offset += squadWidth + squadGap;
        }
        applyMoveDestinations(level, target, destinations);
    }

    static void issueLineOrder(ServerLevel level, List<Mob> units, Vec3 target, Vec3 forward) {
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
        List<Mob> sorted = new ArrayList<>(units);
        sorted.sort(Comparator.comparingDouble(mob -> mob.position().dot(right)));
        int ranks = sorted.size() > 12 ? 2 : 1;
        int cols = (sorted.size() + ranks - 1) / ranks;
        Map<Mob, Vec3> destinations = new LinkedHashMap<>();
        for (int i = 0; i < sorted.size(); ++i) {
            double lat = (i / ranks - (cols - 1) / 2.0) * 2.2;
            destinations.put(sorted.get(i), target.add(right.scale(lat)).subtract(forward.scale((i % ranks) * 2.2)));
        }
        applyMoveDestinations(level, target, destinations);
    }

    static void issueBreakthroughOrder(ServerLevel level, List<Mob> units, Vec3 target, Vec3 forward) {
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
        List<Mob> sorted = new ArrayList<>(units);
        sorted.sort(Comparator.comparingInt(mob -> switch (STATES.get(mob.getUUID()).role) {
            case ASSAULT -> 0;
            case GUNNER -> 1;
            case MEDIC -> 2;
            case SNIPER -> 3;
        }));
        Map<Mob, Vec3> destinations = new LinkedHashMap<>();
        for (int i = 0; i < sorted.size(); ++i) {
            double lat = ((i % 2) - 0.5) * 1.4;
            double fwd = 2.0 - (i / 2) * 1.6;
            destinations.put(sorted.get(i), target.add(right.scale(lat)).add(forward.scale(fwd)));
        }
        applyMoveDestinations(level, target, destinations);
    }

    private static void applyMoveDestinations(ServerLevel level, Vec3 centerHint, Map<Mob, Vec3> destinations) {
        GridPathfinder pathfinder = new GridPathfinder(level);
        Vec3 snappedCenter = pathfinder.snapToGround(centerHint.x, centerHint.y, centerHint.z);
        if (snappedCenter == null) {
            snappedCenter = centerHint;
        }
        List<Mob> fallbackMobs = new ArrayList<>();
        List<Vec3> validSlots = new ArrayList<>();
        for (Map.Entry<Mob, Vec3> entry : destinations.entrySet()) {
            Vec3 desired = entry.getValue();
            Vec3 snapped = pathfinder.snapToGround(desired.x, snappedCenter.y, desired.z);
            if (snapped != null && pathfinder.hasClearLine(snappedCenter, snapped)) {
                validSlots.add(snapped);
                entry.setValue(snapped);
            } else {
                fallbackMobs.add(entry.getKey());
            }
        }
        if (!fallbackMobs.isEmpty()) {
            List<Vec3> extras = pathfinder.spreadPositions(
                    snappedCenter,
                    fallbackMobs.size(),
                    1.0,
                    pos -> validSlots.stream().allMatch(existing -> existing.distanceToSqr(pos) >= 1.0));
            for (int i = 0; i < fallbackMobs.size(); ++i) {
                destinations.put(fallbackMobs.get(i), i < extras.size() ? extras.get(i) : snappedCenter);
            }
        }
        destinations.forEach((mob, dest) ->
                STATES.get(mob.getUUID()).setOrder(UnitView.OrderMode.MOVE, dest, null));
    }

    private static int formationCols(int count) {
        return Math.min(count, (int) Math.ceil(Math.sqrt(count * 1.6)));
    }

    static Vec3 squadCenter(List<Mob> units) {
        Vec3 sum = Vec3.ZERO;
        for (Mob mob : units) {
            sum = sum.add(mob.position());
        }
        return sum.scale(1.0 / units.size());
    }

    private static void layoutSquadGrid(
            List<Mob> sq, Vec3 center, Vec3 forward, Vec3 right, double spacing, Map<Mob, Vec3> out) {
        sq.sort(Comparator.comparingInt(mob -> switch (STATES.get(mob.getUUID()).role) {
            case ASSAULT -> 0;
            case GUNNER -> 1;
            case MEDIC -> 2;
            case SNIPER -> 3;
        }));
        int cols = formationCols(sq.size());
        int rows = (sq.size() + cols - 1) / cols;
        int idx = 0;
        for (int r = 0; r < rows; ++r) {
            int rowCount = Math.min(cols, sq.size() - idx);
            List<Mob> row = new ArrayList<>(sq.subList(idx, idx + rowCount));
            row.sort(Comparator.comparingDouble(m -> m.position().dot(right)));
            for (int c = 0; c < rowCount; ++c) {
                Vec3 pos = center
                        .add(right.scale((c - (rowCount - 1) / 2.0) * spacing))
                        .add(forward.scale(((rows - 1) / 2.0 - r) * spacing));
                out.put(row.get(c), pos);
            }
            idx += rowCount;
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (!(event.level instanceof ServerLevel level)) {
            return;
        }
        if (event.phase == TickEvent.Phase.START) {
            for (UnitState state : STATES.values()) {
                if (level.getEntity(state.entityId) instanceof Mob mob) {
                    state.wasProneOrStuck = hasProneHitbox(mob);
                }
            }
            return;
        }

        pathBudget = 8;
        Behaviour.tickBullets(level);
        TacticsEngine.tick(level);

        for (UnitState state : new ArrayList<>(STATES.values())) {
            if (level.getEntity(state.entityId) instanceof Mob mob && mob.isAlive()
                    && shouldRecoverUpright(level, mob, state)) {
                respawnUpright(level, mob, state);
            }
        }

        for (UnitState state : STATES.values()) {
            if (!(level.getEntity(state.entityId) instanceof Mob mob) || !mob.isAlive()) {
                continue;
            }
            state.incapacitated = checkIncapacitated(level, mob, state);
            if (state.incapacitated && !state.announcedDown) {
                announceManDown(level, mob, state);
            }
            state.announcedDown = state.incapacitated;
            if (!state.incapacitated && (level.getGameTime() + mob.getId()) % 10L == 0L) {
                updateAwareness(level, mob, state);
            }

            if (state.incapacitated) {
                if (state.order != UnitView.OrderMode.FREE) {
                    state.setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
                }
                mob.getNavigation().stop();
                state.coverPos = null;
                state.leaning = false;
                updateStance(level, mob, state, false);
                updatePose(level, mob, state);
                updateTorch(level, mob, state);
            } else {
                AmmoManager.tickUnit(level, mob, state);
                tickOrder(level, mob, state);
                scanWhilePlanted(level, mob, state);
                updateStance(level, mob, state, false);
                updatePose(level, mob, state);
                updateTorch(level, mob, state);
                if (state.role == UnitRole.MEDIC && state.order != UnitView.OrderMode.BUILD) {
                    tickMedicHeal(level, mob, state);
                }
            }
        }

        FortBuilder.tickCompletion(level);
        if (level.getGameTime() % 4L == 0L) {
            boolean syncPlans = level.getGameTime() % 12L == 0L;
            for (ServerPlayer player : level.players()) {
                if (COMMANDERS.contains(player.getUUID())) {
                    syncCommander(player, syncPlans);
                }
            }
        }
    }

    private static void scanWhilePlanted(ServerLevel level, Mob mob, UnitState state) {
        if (state.moveState != UnitState.MoveState.PLANTED
                || state.leaning
                || level.getGameTime() >= state.seenEnemyUntilTick
                || state.seenEnemyId == null
                || level.getGameTime() - state.lastShotTick < 60L) {
            return;
        }
        if (level.getEntity(state.seenEnemyId) instanceof Mob enemy && enemy.isAlive()) {
            float targetYaw = (float) (Mth.atan2(enemy.getZ() - mob.getZ(), enemy.getX() - mob.getX())
                    * (180.0 / Math.PI)) - 90.0F;
            if (Math.abs(Mth.wrapDegrees(targetYaw - mob.yHeadRot)) < 35.0F) {
                return;
            }
            float yaw = Mth.approachDegrees(mob.yHeadRot, targetYaw, 20.0F);
            mob.setYRot(yaw);
            mob.yBodyRot = yaw;
            mob.yHeadRot = yaw;
            mob.getLookControl().setLookAt(enemy, 30.0F, 30.0F);
        }
    }

    private static void tickOrder(ServerLevel level, Mob mob, UnitState state) {
        if (state.pathCooldown > 0) {
            --state.pathCooldown;
        }
        if (handleTowerClimb(level, mob, state)) {
            return;
        }
        switch (state.order) {
            case FREE -> state.moveState = UnitState.MoveState.OWN;
            case MOVE -> {
                double distTol = state.occupyingFort ? FORT_ARRIVE_RADIUS : MOVE_ARRIVE_RADIUS;
                double yTol = state.occupyingFort ? 0.3 : 2.0;
                if (horizDist(mob.position(), state.targetPos) <= distTol
                        && Math.abs(mob.getY() - state.targetPos.y) < yTol) {
                    boolean keepFort = state.occupyingFort;
                    FortType fortType = state.occupiedFortType;
                    Vec3 facing = state.facingDir;
                    Vec3 climb = state.climbPos;
                    Object activeTactic = state.activeTactic;
                    Tactic tactic = state.tactic;
                    state.setOrder(UnitView.OrderMode.HOLD, state.targetPos, null);
                    state.activeTactic = activeTactic;
                    state.tactic = tactic;
                    state.occupyingFort = keepFort;
                    state.occupiedFortType = fortType;
                    state.facingDir = facing;
                    state.climbPos = climb;
                    plantUnit(mob, state);
                } else if (state.occupyingFort && checkFortSlipThrough(level, mob, state)) {
                    mob.teleportTo(state.targetPos.x, state.targetPos.y, state.targetPos.z);
                } else if (state.occupyingFort
                        || horizDist(mob.position(), state.targetPos) <= 3.0
                        || !pauseForSuppressFire(level, mob, state, state.targetPos)) {
                    stepTowards(mob, state, state.targetPos, 1.15 * state.speedFactor);
                }
            }
            case HOLD -> {
                if (Behaviour.tickCoverBehavior(level, mob, state)) {
                    return;
                }
                double tol = state.occupyingFort ? 0.6 : HOLD_DRIFT_RADIUS;
                if (horizDist(mob.position(), state.targetPos) > tol
                        || (state.occupyingFort && Math.abs(mob.getY() - state.targetPos.y) > 0.3)) {
                    stepTowards(mob, state, state.targetPos, 1.0);
                } else {
                    plantUnit(mob, state);
                    if (state.facingDir != null && !state.inContact && mob.getTarget() == null) {
                        Vec3 lookTarget = mob.getEyePosition().add(state.facingDir.normalize().scale(8.0));
                        mob.getLookControl().setLookAt(lookTarget.x, lookTarget.y, lookTarget.z);
                    }
                }
            }
            case ATTACK -> {
                Entity targetEntity = state.attackTargetId == null ? null : level.getEntity(state.attackTargetId);
                UnitState targetState = state.attackTargetId == null ? null : STATES.get(state.attackTargetId);
                if (targetEntity instanceof Mob enemy && enemy.isAlive()
                        && (targetState == null || !targetState.incapacitated)) {
                    if (AmmoManager.isDry(mob, state)) {
                        state.setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
                        plantUnit(mob, state);
                        return;
                    }
                    state.targetPos = enemy.position();
                    mob.setTarget(enemy);
                    if (mob.distanceTo(enemy) <= state.role.engageRange
                            && hasLineOfSight(level, mob, EYE_HEIGHT_CARRY, enemy)) {
                        plantUnit(mob, state);
                        mob.getLookControl().setLookAt(enemy, 60.0F, 60.0F);
                    } else if (!pauseForSuppressFire(level, mob, state, enemy.position())) {
                        moveUnitAlongPath(mob, state, enemy.position(), 1.15 * state.speedFactor);
                    }
                } else {
                    mob.setTarget(null);
                    state.setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
                    plantUnit(mob, state);
                }
            }
            case BUILD -> FortBuilder.tickUnitBuild(level, mob, state);
        }
    }

    private static boolean pauseForSuppressFire(ServerLevel level, Mob mob, UnitState state, Vec3 goal) {
        long gameTime = level.getGameTime();
        if (!state.ignoreSuppressPause
                && !AmmoManager.isDry(mob, state)
                && gameTime < state.seenEnemyUntilTick
                && state.seenEnemyId != null
                && level.getEntity(state.seenEnemyId) instanceof Mob enemy
                && enemy.isAlive()) {
            Vec3 toGoal = goal.subtract(mob.position());
            Vec3 toEnemy = enemy.position().subtract(mob.position());
            if (toGoal.x * toEnemy.x + toGoal.z * toEnemy.z <= 0.0) {
                return false;
            }
            int fireWindow = state.tactic == Tactic.FRONTAL ? 60 : 160;
            int boundWindow = state.tactic == Tactic.FRONTAL ? 60 : 40;
            if (gameTime - state.suppressCycleStartTick >= fireWindow + boundWindow) {
                state.suppressCycleStartTick = gameTime;
            }
            if (gameTime - state.suppressCycleStartTick >= fireWindow) {
                return false;
            }
            plantUnit(mob, state);
            return true;
        }
        state.suppressCycleStartTick = -1000L;
        return false;
    }

    private static boolean checkFortSlipThrough(ServerLevel level, Mob mob, UnitState state) {
        long gameTime = level.getGameTime();
        if (state.stuckCheckPos != null && state.stuckCheckPos.distanceToSqr(mob.position()) <= 1.0) {
            return gameTime - state.stuckSinceTick > 100L
                    && mob.position().distanceTo(state.targetPos) < 8.0
                    && level.getEntities(
                            mob,
                            mob.getBoundingBox().move(state.targetPos.subtract(mob.position())),
                            Stances::isSquadMember).isEmpty();
        }
        state.stuckCheckPos = mob.position();
        state.stuckSinceTick = gameTime;
        return false;
    }

    private static boolean handleTowerClimb(ServerLevel level, Mob mob, UnitState state) {
        boolean climbingUp = state.occupyingFort
                && state.climbPos != null
                && (state.order == UnitView.OrderMode.MOVE || state.order == UnitView.OrderMode.HOLD);
        if (climbingUp) {
            if (mob.getY() >= state.targetPos.y - 0.6 && horizDist(mob.position(), state.climbPos) > 0.7) {
                state.ladderExitPos = state.climbPos;
                return false;
            }
            if (state.ladderExitPos == null || state.ladderExitPos.equals(state.climbPos)) {
                if (state.ladderExitPos == null
                        && (horizDist(mob.position(), state.climbPos) > 0.9
                        || Math.abs(mob.getY() - state.climbPos.y) > 1.2)) {
                    moveUnitAlongPath(mob, state, state.climbPos, 1.15);
                } else {
                    state.ladderExitPos = state.climbPos;
                    double nextY = Math.min(mob.getY() + CLIMB_SPEED, state.targetPos.y);
                    climbStep(mob, state, nextY);
                    if (nextY >= state.targetPos.y - 0.01) {
                        mob.teleportTo(state.targetPos.x, state.targetPos.y, state.targetPos.z);
                    }
                }
                return true;
            }
        }

        if (state.ladderExitPos == null) {
            return false;
        }
        if (mob.getY() <= state.ladderExitPos.y + 0.5 || state.order == UnitView.OrderMode.HOLD) {
            if (mob.getY() <= state.ladderExitPos.y + 0.5) {
                state.ladderExitPos = null;
            }
            return false;
        }

        if (state.order == UnitView.OrderMode.ATTACK
                && state.attackTargetId != null
                && level.getEntity(state.attackTargetId) instanceof Mob enemy
                && enemy.isAlive()
                && mob.distanceTo(enemy) <= state.role.engageRange
                && mob.hasLineOfSight(enemy)) {
            plantUnit(mob, state);
            mob.setTarget(enemy);
            mob.getLookControl().setLookAt(enemy, 60.0F, 60.0F);
            return true;
        }

        if (climbStep(mob, state, Math.max(mob.getY() - CLIMB_SPEED, state.ladderExitPos.y))
                <= state.ladderExitPos.y + 0.01) {
            state.ladderExitPos = null;
        }
        return true;
    }

    private static double climbStep(Mob mob, UnitState state, double targetY) {
        plantUnit(mob, state);
        mob.setPos(state.ladderExitPos.x, targetY, state.ladderExitPos.z);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.fallDistance = 0.0F;
        return targetY;
    }

    static void stepTowards(Mob mob, UnitState state, Vec3 goal, double speed) {
        if (state.occupyingFort
                && horizDist(mob.position(), state.targetPos) < 1.3
                && Math.abs(mob.getY() - state.targetPos.y) < 1.1
                && new GridPathfinder((ServerLevel) mob.level()).hasClearLine(mob.position(), state.targetPos)) {
            mob.getNavigation().stop();
            state.path = null;
            state.moveState = UnitState.MoveState.STEP;
        } else {
            moveUnitAlongPath(mob, state, goal, speed);
        }
    }

    static void plantUnit(Mob mob, UnitState state) {
        state.moveState = UnitState.MoveState.PLANTED;
        state.path = null;
        mob.getNavigation().stop();
    }

    static void moveUnitAlongPath(Mob mob, UnitState state, Vec3 target, double speed) {
        moveUnitAlongPath(mob, state, target, speed, 0.3);
    }

    static void moveUnitAlongPath(Mob mob, UnitState state, Vec3 target, double speed, double tolerance) {
        ServerLevel level = (ServerLevel) mob.level();
        long gameTime = level.getGameTime();
        state.moveState = UnitState.MoveState.MARCH;
        state.moveSpeed = speed;
        if (state.lastPos == null || state.lastPos.distanceToSqr(mob.position()) > 0.09) {
            state.lastPos = mob.position();
            state.lastMovedTick = gameTime;
        }

        boolean needsRepath = state.path == null
                || state.path.isFinished()
                || state.pathGoal.distanceToSqr(target) > 4.0
                || gameTime - state.lastMovedTick > 25L
                || (mob.onGround() && state.path.current().y - mob.getY() > 1.15);
        if (needsRepath && state.pathCooldown == 0 && pathBudget > 0) {
            --pathBudget;
            state.path = new WaypointPath(new GridPathfinder(level).findPath(mob.position(), target, tolerance, 7000));
            state.pathGoal = target;
            state.pathCooldown = 15;
            state.lastMovedTick = gameTime;
        }

        if (mob.getNavigation().isInProgress()) {
            mob.getNavigation().stop();
        }
        if (state.path != null && !state.path.isFinished()) {
            openDoorsAhead(level, mob, state.path.current());
        }
    }

    private static void openDoorsAhead(ServerLevel level, Mob mob, Vec3 nextWaypoint) {
        Vec3 delta = nextWaypoint.subtract(mob.position());
        double lookDist = Math.min(1.4, delta.horizontalDistance());
        Vec3 dir = delta.horizontalDistanceSqr() < 1.0E-4
                ? Vec3.ZERO
                : new Vec3(delta.x, 0.0, delta.z).normalize();
        for (double step = 0.0; step <= lookDist; step += 0.35) {
            BlockPos pos = BlockPos.containing(
                    mob.getX() + dir.x * step, mob.getY() + 0.5, mob.getZ() + dir.z * step);
            BlockState blockState = level.getBlockState(pos);
            if (GridPathfinder.isPassableDoorOrGate(blockState)) {
                if (blockState.getBlock() instanceof DoorBlock door) {
                    if (!blockState.getValue(DoorBlock.OPEN)) {
                        door.setOpen(mob, level, blockState, pos, true);
                    }
                } else if (!blockState.getValue(FenceGateBlock.OPEN)) {
                    level.setBlock(pos, blockState.setValue(FenceGateBlock.OPEN, true), 10);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        UnitState state = STATES.get(event.getEntity().getUUID());
        if (state == null) {
            return;
        }
        String msgId = event.getSource().getMsgId();
        String lower = msgId.toLowerCase(Locale.ROOT);
        if (event.getSource().is(DamageTypeTags.IS_EXPLOSION)
                || lower.contains("explosion")
                || lower.contains("blast")
                || lower.contains("fragment")) {
            state.lastBlastTick = event.getEntity().level().getGameTime();
        }
        if (msgId.equals("ragdollquista.torn")
                || msgId.equals("flyIntoWall")
                || (msgId.equals("inWall") && state.incapacitated)) {
            event.setCanceled(true);
        }
    }

    private static void updateStance(ServerLevel level, Mob mob, UnitState state, boolean force) {
        long gameTime = level.getGameTime();
        float health = mob.getHealth();
        if (state.lastHealth >= 0.0F && health < state.lastHealth - 0.01F) {
            state.lastDamagedTick = gameTime;
            SQUAD_COMBAT_UNTIL.put(state.squadId, gameTime + 160L);
        }
        state.lastHealth = health;

        if (force || state.incapacitated || (gameTime + mob.getId()) % 8L == 0L) {
            Stances.Stance targetStance = desiredStance(level, mob, state, gameTime);
            Stances.Stance currentStance = Stances.getStance(mob);
            if (targetStance != currentStance
                    && (force || targetStance == Stances.Stance.STAND || gameTime - state.lastStanceChangeTick >= 30L)) {
                Stances.setStance(mob, targetStance);
                state.lastStanceChangeTick = gameTime;
                RtsNetwork.sendToTracking(mob, new RtsNetwork.StanceSyncPacket(mob.getId(), targetStance));
            }
        }
    }

    private static void updatePose(ServerLevel level, Mob mob, UnitState state) {
        Stances.Pose pose = Behaviour.computePose(mob, state, level.getGameTime());
        if (pose != state.pose) {
            state.pose = pose;
            RtsNetwork.sendToTracking(mob, new RtsNetwork.PoseSyncPacket(mob.getId(), pose));
        }
    }

    private static void updateTorch(ServerLevel level, Mob mob, UnitState state) {
        long gameTime = level.getGameTime();
        if (!state.incapacitated && (gameTime + mob.getId()) % 10L == 0L) {
            BlockPos eyeBlock = BlockPos.containing(mob.getEyePosition());
            if (!level.canSeeSky(eyeBlock) && level.getMaxLocalRawBrightness(eyeBlock) <= 7) {
                state.torchKeepLitUntilTick = gameTime + 60L;
            }
        }
        boolean lit = !state.incapacitated && gameTime < state.torchKeepLitUntilTick;
        if (lit != state.torchLit) {
            state.torchLit = lit;
            RtsNetwork.sendToTracking(mob, new RtsNetwork.TorchSyncPacket(mob.getId(), lit));
        }
    }

    private static void updateAwareness(ServerLevel level, Mob mob, UnitState state) {
        Mob visible = findVisibleEnemy(level, mob, state);
        boolean contact = visible != null;
        if (contact && !state.inContact) {
            Behaviour.speak(mob, state, SpeechLine.CONTACT);
        }
        state.inContact = contact;
        Mob targetInRange = contact ? findTargetInRange(level, mob, state) : null;
        if (targetInRange != null) {
            state.seenEnemyId = targetInRange.getUUID();
            state.seenEnemyUntilTick = level.getGameTime() + 25L;
        }
    }

    private static void announceManDown(ServerLevel level, Mob fallen, UnitState fallenState) {
        Mob nearestMate = null;
        for (UnitState other : STATES.values()) {
            if (other != fallenState
                    && other.squadId == fallenState.squadId
                    && !other.incapacitated
                    && level.getEntity(other.entityId) instanceof Mob mate
                    && mate.isAlive()
                    && (nearestMate == null || mate.distanceToSqr(fallen) < nearestMate.distanceToSqr(fallen))) {
                nearestMate = mate;
            }
        }
        if (nearestMate != null) {
            Behaviour.speak(nearestMate, STATES.get(nearestMate.getUUID()), SpeechLine.MAN_DOWN);
        }
    }

    private static Stances.Stance desiredStance(ServerLevel level, Mob mob, UnitState state, long gameTime) {
        if (state.incapacitated) {
            return Stances.Stance.STAND;
        }
        boolean moving = state.moveState == UnitState.MoveState.MARCH
                || state.moveState == UnitState.MoveState.STEP
                || (state.moveState == UnitState.MoveState.OWN && mob.getDeltaMovement().horizontalDistanceSqr() > 0.003);
        if (moving) {
            return Stances.Stance.STAND;
        }
        return switch (state.stanceOrder) {
            case STAND -> Stances.Stance.STAND;
            case KNEEL -> Stances.Stance.KNEEL;
            case PRONE -> Stances.Stance.PRONE;
            case AUTO -> {
                if (state.tactic == Tactic.SNEAK) {
                    yield Stances.Stance.KNEEL;
                }
                if (state.leaning) {
                    yield Stances.Stance.STAND;
                }
                if (state.coverPos != null && !state.coverIsHigh && state.coverPos.distanceToSqr(mob.position()) < 0.3) {
                    boolean ducking = gameTime - state.lastDamagedTick < 30L
                            || Math.floorMod(gameTime + mob.getId() * 17L, 100L) < 30L;
                    yield ducking ? Stances.Stance.KNEEL : Stances.Stance.STAND;
                }
                boolean squadInCombat = SQUAD_COMBAT_UNTIL.getOrDefault(state.squadId, 0L) > gameTime;
                if (state.occupyingFort
                        && (state.occupiedFortType == FortType.SANDBAGS || state.occupiedFortType == FortType.NEST)) {
                    yield Stances.Stance.KNEEL;
                }
                FortType coverFort = FortBuilder.getCoverAt(level, mob);
                if (coverFort == FortType.TOWER) {
                    yield squadInCombat ? Stances.Stance.KNEEL : Stances.Stance.STAND;
                }
                if (coverFort == FortType.TRENCH) {
                    yield gameTime - state.lastDamagedTick < 60L ? Stances.Stance.KNEEL : Stances.Stance.STAND;
                }
                if (coverFort == FortType.DUGOUT
                        || coverFort == FortType.DZOT
                        || coverFort == FortType.COMM
                        || (state.order == UnitView.OrderMode.BUILD && !squadInCombat)) {
                    yield Stances.Stance.STAND;
                }
                Mob visible = findVisibleEnemy(level, mob, state);
                if (!squadInCombat && visible == null) {
                    yield Stances.Stance.STAND;
                }
                if (visible != null
                        && gameTime - state.lastDamagedTick > 60L
                        && gameTime - state.lastShotTick > 80L
                        && (gameTime + mob.getId() * 31L) % 160L < 70L) {
                    yield Stances.Stance.STAND;
                }
                boolean preferProne = squadInCombat
                        && (gameTime - state.lastDamagedTick < 100L
                        || state.role == UnitRole.GUNNER
                        || state.role == UnitRole.SNIPER);
                Stances.Stance result = preferProne && state.order != UnitView.OrderMode.BUILD
                        ? Stances.Stance.PRONE
                        : Stances.Stance.KNEEL;
                if (visible != null) {
                    if (result == Stances.Stance.PRONE && !hasLineOfSight(level, mob, 0.4, visible)) {
                        result = Stances.Stance.KNEEL;
                    }
                    if (result == Stances.Stance.KNEEL && !hasLineOfSight(level, mob, 0.9, visible)) {
                        result = Stances.Stance.STAND;
                    }
                }
                yield result;
            }
        };
    }

    static Mob findVisibleEnemy(ServerLevel level, Mob observer, UnitState observerState) {
        Mob closest = null;
        double closestDistSq = 4096.0;
        for (UnitState other : STATES.values()) {
            if (other.ally == observerState.ally || other.incapacitated) {
                continue;
            }
            if (level.getEntity(other.entityId) instanceof Mob enemy && enemy.isAlive()) {
                double distSq = observer.distanceToSqr(enemy);
                if (distSq < closestDistSq && hasEyeLineOfSight(level, observer, 1.62, enemy)) {
                    closest = enemy;
                    closestDistSq = distSq;
                }
            }
        }
        return closest;
    }

    private static Mob findTargetInRange(ServerLevel level, Mob observer, UnitState state) {
        double maxRange = Math.min(state.role.engageRange, 32.0);
        Mob closest = null;
        double bestDistSq = maxRange * maxRange;
        for (UnitState other : STATES.values()) {
            if (other.ally == state.ally || other.incapacitated) {
                continue;
            }
            if (level.getEntity(other.entityId) instanceof Mob enemy && enemy.isAlive()) {
                double distSq = observer.distanceToSqr(enemy);
                if (distSq <= bestDistSq) {
                    boolean canSee = state.occupyingFort
                            ? hasEyeLineOfSight(level, observer, 1.62, enemy)
                            : hasLineOfSight(level, observer, EYE_HEIGHT_CARRY, enemy);
                    if (canSee) {
                        closest = enemy;
                        bestDistSq = distSq;
                    }
                }
            }
        }
        return closest;
    }

    private static boolean hasLineOfSight(ServerLevel level, Mob observer, double eyeOffset, Mob target) {
        return level.clip(new ClipContext(
                observer.position().add(0.0, eyeOffset, 0.0),
                target.position().add(0.0, target.getBbHeight() * 0.6, 0.0),
                ClipContext.Block.COLLIDER,
                Fluid.NONE,
                observer)).getType() == Type.MISS;
    }

    private static boolean hasEyeLineOfSight(ServerLevel level, Mob observer, double eyeOffset, Mob target) {
        return level.clip(new ClipContext(
                observer.position().add(0.0, eyeOffset, 0.0),
                target.getEyePosition(),
                ClipContext.Block.COLLIDER,
                Fluid.NONE,
                observer)).getType() == Type.MISS;
    }

    private static void tickMedicHeal(ServerLevel level, Mob medic, UnitState medicState) {
        Mob patient = null;
        double lowestRatio = 1.0;
        double patientDist = Double.MAX_VALUE;

        for (UnitState other : STATES.values()) {
            if (other.ally != medicState.ally || other.incapacitated) {
                continue;
            }
            if (!(level.getEntity(other.entityId) instanceof Mob candidate) || !candidate.isAlive()) {
                continue;
            }
            double ratio = candidate.getHealth() / candidate.getMaxHealth();
            double dist = medic.distanceTo(candidate);
            if (ratio >= 0.999 || dist > MEDIC_SEARCH_RADIUS) {
                continue;
            }
            boolean inHealRange = dist <= MEDIC_HEAL_RADIUS;
            boolean bestInHealRange = patientDist <= MEDIC_HEAL_RADIUS;
            if (patient == null
                    || (inHealRange && !bestInHealRange)
                    || (inHealRange == bestInHealRange && ratio < lowestRatio)) {
                patient = candidate;
                lowestRatio = ratio;
                patientDist = dist;
            }
        }

        if (patient == null) {
            return;
        }
        if (patientDist <= MEDIC_HEAL_RADIUS) {
            if (patient != medic) {
                Behaviour.speak(medic, medicState, SpeechLine.HEALING);
            }
            if ((level.getGameTime() + medic.getId()) % 20L == 0L) {
                patient.heal(2.0F);
                level.sendParticles(
                        ParticleTypes.HAPPY_VILLAGER,
                        patient.getX(),
                        patient.getY() + 1.2,
                        patient.getZ(),
                        6,
                        0.35,
                        0.5,
                        0.35,
                        0.0);
            }
        } else if (medicState.order == UnitView.OrderMode.FREE
                && lowestRatio < 0.7
                && medic.getNavigation().isDone()) {
            medic.getNavigation().moveTo(patient, 1.1);
        }
    }

    private static double horizDist(Vec3 a, Vec3 b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    private static void syncCommander(ServerPlayer player, boolean includePlans) {
        ServerLevel level = player.serverLevel();
        List<UnitView> views = new ArrayList<>();
        for (UnitState state : STATES.values()) {
            if (!(level.getEntity(state.entityId) instanceof Mob mob) || !mob.isAlive()) {
                continue;
            }
            int targetId = -1;
            if (state.attackTargetId != null) {
                Entity targetEntity = level.getEntity(state.attackTargetId);
                if (targetEntity != null) {
                    targetId = targetEntity.getId();
                }
            }
            List<Vec3> pathPreview = new ArrayList<>();
            if (state.ally && state.path != null && state.moveState == UnitState.MoveState.MARCH) {
                List<Vec3> remaining = state.path.remaining();
                pathPreview.addAll(remaining.subList(0, Math.min(24, remaining.size())));
            }
            views.add(new UnitView(
                    mob.getId(),
                    state.ally,
                    state.role,
                    state.squadId,
                    state.squadType,
                    mob.getHealth(),
                    mob.getMaxHealth(),
                    mob.position(),
                    state.order,
                    state.targetPos,
                    targetId,
                    pathPreview,
                    state.incapacitated,
                    Stances.getStance(mob),
                    state.stanceOrder,
                    AmmoManager.isAmmoLimited(level) ? AmmoManager.ammoPercent(state) : 100));
        }

        RtsNetwork.sendToPlayer(player, new RtsNetwork.UnitsSyncPacket(views));
        if (includePlans) {
            RtsNetwork.sendToPlayer(player, new RtsNetwork.PlansSyncPacket(FortBuilder.getClientPlans(level)));
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide()
                && Stances.isSquadMember(event.getEntity())
                && isTracked(event.getEntity())
                && !STATES.containsKey(event.getEntity().getUUID())
                && event.getEntity() instanceof Mob mob) {
            attachUnit(mob);
        }
    }

    @SubscribeEvent
    public static void onTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player && Stances.isSquadMember(event.getTarget())) {
            Entity target = event.getTarget();
            RtsNetwork.sendToPlayer(player, new RtsNetwork.StanceSyncPacket(target.getId(), Stances.getStance(target)));
            UnitState state = STATES.get(target.getUUID());
            RtsNetwork.sendToPlayer(
                    player,
                    new RtsNetwork.PoseSyncPacket(target.getId(), state == null ? Stances.Pose.NONE : state.pose));
            RtsNetwork.sendToPlayer(
                    player,
                    new RtsNetwork.TorchSyncPacket(target.getId(), state != null && state.torchLit));
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        Entity.RemovalReason reason = event.getEntity().getRemovalReason();
        if (!event.getLevel().isClientSide()
                && reason != null
                && reason.shouldDestroy()
                && !event.getEntity().getUUID().equals(respawningEntityId)) {
            STATES.remove(event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        COMMANDERS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        STATES.clear();
        SQUAD_COMBAT_UNTIL.clear();
        COMMANDERS.clear();
        FortBuilder.clear();
        Behaviour.clear();
        TacticsEngine.clear();
        nextSquadId = 1;
    }
}
