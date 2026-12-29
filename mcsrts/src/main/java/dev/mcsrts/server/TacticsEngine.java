package dev.mcsrts.server;

import dev.mcsrts.Tactic;
import dev.mcsrts.UnitRole;
import dev.mcsrts.net.UnitView;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

final class TacticsEngine {
    private static final double AUTO_CONTACT_RANGE = 14.0;
    private static final double FLANK_OFFSET = 18.0;
    private static final double BOUND_STEP = 9.0;
    private static final int STAGE_TIMEOUT = 900;
    private static final List<ActiveTactic> ACTIVE = new ArrayList<>();

    private TacticsEngine() {
    }

    static void clear() {
        ACTIVE.clear();
    }

    static void execute(ServerLevel level, List<Mob> units, Tactic tactic, Vec3 target, Mob explicitEnemy) {
        Vec3 focusPos = explicitEnemy != null ? explicitEnemy.position() : target;
        if (tactic == Tactic.AUTO) {
            tactic = pickAutoTactic(level, units, focusPos, explicitEnemy);
        }

        if (tactic == null) {
            if (explicitEnemy == null) {
                Units.issueMoveOrder(level, units, focusPos);
            } else {
                for (Mob mob : units) {
                    Units.getState(mob).setOrder(UnitView.OrderMode.ATTACK, focusPos, explicitEnemy.getUUID());
                }
            }
            return;
        }

        UUID enemyId = explicitEnemy == null ? null : explicitEnemy.getUUID();
        ActiveTactic plan = switch (tactic) {
            case FLANK -> flankOrPincer(level, units, focusPos, enemyId, false);
            case PINCER -> flankOrPincer(level, units, focusPos, enemyId, true);
            case COVER -> coverAdvance(level, units, focusPos, enemyId);
            case BOUND -> boundingOverwatch(level, units, focusPos, enemyId);
            case BUILDING -> buildingAssault(level, units, focusPos, enemyId);
            case WITHDRAW -> withdraw(level, units, focusPos);
            default -> simpleTactic(level, units, tactic, focusPos, enemyId);
        };
        if (plan != null) {
            ACTIVE.add(plan);
        }
    }

    private static Tactic pickAutoTactic(ServerLevel level, List<Mob> units, Vec3 target, Mob explicitEnemy) {
        boolean ally = Units.getState(units.get(0)).ally;
        boolean threatNearTarget = explicitEnemy != null;
        if (!threatNearTarget) {
            for (UnitState state : Units.allStates()) {
                if (state.ally != ally && !state.incapacitated
                        && level.getEntity(state.entityId) instanceof Mob mob
                        && mob.isAlive()
                        && mob.position().distanceTo(target) < AUTO_CONTACT_RANGE) {
                    threatNearTarget = true;
                    break;
                }
            }
        }

        if (!threatNearTarget) {
            return null;
        }
        if (isIndoors(level, target)) {
            return Tactic.BUILDING;
        }
        if (Units.squadCenter(units).distanceTo(target) < 16.0) {
            return null;
        }
        if (groupBySquad(units).size() >= 2) {
            return Tactic.FLANK;
        }
        return units.size() >= 5 ? Tactic.COVER : null;
    }

    private static ActiveTactic simpleTactic(
            ServerLevel level, List<Mob> units, Tactic tactic, Vec3 target, UUID enemyId) {
        Vec3 forward = flatDir(Units.squadCenter(units), target);
        List<UUID> unitIds = extractUuids(units);
        ActiveTactic active = new ActiveTactic(level, tactic, target, enemyId) {
            @Override
            boolean advanceStage(long gameTime) {
                if (this.stage == 0 && this.targetEnemyId != null && this.stageComplete(unitIds, gameTime, STAGE_TIMEOUT)) {
                    this.attackOrAdvance(this.filterAlive(unitIds), 1.0);
                    this.nextStage(gameTime);
                }
                return this.stage == 0 && !this.filterAlive(unitIds).isEmpty();
            }
        };

        switch (tactic) {
            case LINE -> {
                Units.issueLineOrder(level, units, target, forward);
                active.configure(units, false, 1.0);
            }
            case SPREAD -> {
                Units.issueMoveOrder(level, units, target, 2.4);
                active.configure(units, false, 1.0);
            }
            case SNEAK -> active.moveAndConfigure(units, target, true, 0.6);
            case BREAKTHROUGH -> {
                Units.issueBreakthroughOrder(level, units, target, forward);
                active.configure(units, true, 1.2);
            }
            default -> active.moveAndConfigure(units, target, false, 1.1);
        }
        return enemyId == null ? null : active;
    }

    private static ActiveTactic flankOrPincer(
            ServerLevel level, List<Mob> units, Vec3 target, UUID enemyId, boolean pincer) {
        Vec3 center = Units.squadCenter(units);
        Vec3 forward = flatDir(center, target);
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
        double dist = Math.hypot(target.x - center.x, target.z - center.z);
        double lateralDist = Math.max(12.0, Math.min(22.0, dist * 0.6));

        List<Mob> baseElement = new ArrayList<>();
        List<Mob> flankA = new ArrayList<>();
        List<Mob> flankB = new ArrayList<>();
        List<List<Mob>> squads = groupBySquad(units);

        if (pincer) {
            List<Mob> sorted = new ArrayList<>(units);
            if (squads.size() >= 2) {
                squads.sort(Comparator.comparingDouble(sq -> Units.squadCenter(sq).dot(right)));
                sorted.clear();
                squads.forEach(sorted::addAll);
            } else {
                sorted.sort(Comparator.comparingDouble(m -> m.position().dot(right)));
            }
            flankA.addAll(sorted.subList(sorted.size() / 2, sorted.size()));
            flankB.addAll(sorted.subList(0, sorted.size() / 2));
        } else if (squads.size() >= 2) {
            squads.sort(Comparator.comparingLong(sq -> sq.stream().filter(TacticsEngine::isSupportWeapon).count()));
            flankA.addAll(squads.remove(0));
            squads.forEach(baseElement::addAll);
        } else {
            List<Mob> roleSorted = sortSupportFirst(units);
            int flankCount = units.size() / 2;
            flankA.addAll(roleSorted.subList(roleSorted.size() - flankCount, roleSorted.size()));
            baseElement.addAll(roleSorted.subList(0, roleSorted.size() - flankCount));
        }

        double flankSide = !flankA.isEmpty() && !pincer && !(Units.squadCenter(flankA).subtract(center).dot(right) >= 0.0)
                ? -1.0
                : 1.0;
        GridPathfinder pathfinder = new GridPathfinder(level);
        Vec3 flankTargetA = snapNear(
                pathfinder, target.add(right.scale(flankSide * lateralDist)).subtract(forward.scale(5.0)), target);
        Vec3 flankTargetB = pincer
                ? snapNear(pathfinder, target.add(right.scale(-flankSide * lateralDist)).subtract(forward.scale(5.0)), target)
                : null;
        double approachDist = Math.min(dist, FLANK_OFFSET);
        Vec3 basePos = target.subtract(forward.scale(approachDist));

        List<UUID> baseIds = extractUuids(baseElement);
        List<UUID> flankAIds = extractUuids(flankA);
        List<UUID> flankBIds = extractUuids(flankB);

        ActiveTactic active = new ActiveTactic(level, pincer ? Tactic.PINCER : Tactic.FLANK, target, enemyId) {
            @Override
            boolean advanceStage(long gameTime) {
                if (this.stage == 0) {
                    this.faceDefaultThreat(this.filterAlive(baseIds));
                    if (this.stageComplete(flankAIds, gameTime, STAGE_TIMEOUT)
                            && this.stageComplete(flankBIds, gameTime, STAGE_TIMEOUT)) {
                        this.attackOrAdvance(this.filterAlive(flankAIds), 1.15);
                        this.attackOrAdvance(this.filterAlive(flankBIds), 1.15);
                        this.nextStage(gameTime);
                    }
                } else if (this.stage == 1) {
                    this.faceDefaultThreat(this.filterAlive(baseIds));
                    if (gameTime - this.stageTick >= 100L) {
                        this.attackOrAdvance(this.filterAlive(baseIds), 1.0);
                        this.nextStage(gameTime);
                    }
                }
                return this.stage < 2
                        && (!this.filterAlive(baseIds).isEmpty()
                        || !this.filterAlive(flankAIds).isEmpty()
                        || !this.filterAlive(flankBIds).isEmpty());
            }
        };

        if (!baseElement.isEmpty()) {
            if (dist <= 20.0) {
                for (Mob mob : baseElement) {
                    Units.getState(mob).setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
                }
                active.configure(baseElement, false, 1.0);
            } else {
                active.moveAndConfigure(baseElement, basePos, false, 1.0);
            }
        }
        active.moveAndConfigure(flankA, flankTargetA, true, 1.2);
        if (flankTargetB != null) {
            active.moveAndConfigure(flankB, flankTargetB, true, 1.2);
        }
        return active;
    }

    private static ActiveTactic coverAdvance(ServerLevel level, List<Mob> units, Vec3 target, UUID enemyId) {
        Vec3 center = Units.squadCenter(units);
        Vec3 forward = flatDir(center, target);
        double dist = Math.hypot(target.x - center.x, target.z - center.z);
        List<Mob> sorted = sortSupportFirst(units);

        int fireSupportCount = (int) units.stream().filter(TacticsEngine::isSupportWeapon).count();
        if (fireSupportCount == 0 || fireSupportCount == units.size()) {
            fireSupportCount = Math.max(1, units.size() / 3);
        }
        List<Mob> supportGroup = new ArrayList<>(sorted.subList(0, fireSupportCount));
        List<Mob> assaultGroup = new ArrayList<>(sorted.subList(fireSupportCount, sorted.size()));
        List<UUID> supportIds = extractUuids(supportGroup);
        List<UUID> assaultIds = extractUuids(assaultGroup);

        double supportAdvance = Math.max(0.0, Math.min(dist - FLANK_OFFSET, dist * 0.5));
        Vec3 supportPos = center.add(forward.scale(supportAdvance));

        ActiveTactic active = new ActiveTactic(level, Tactic.COVER, target, enemyId) {
            @Override
            boolean advanceStage(long gameTime) {
                if (this.stage == 0) {
                    this.faceDefaultThreat(this.filterAlive(supportIds));
                    if (this.stageComplete(supportIds, gameTime, 240)) {
                        this.attackOrAdvance(this.filterAlive(assaultIds), 1.15);
                        this.nextStage(gameTime);
                    }
                } else if (this.stage == 1) {
                    this.faceDefaultThreat(this.filterAlive(supportIds));
                    if (this.stageComplete(assaultIds, gameTime, STAGE_TIMEOUT)
                            && gameTime - this.stageTick >= 100L) {
                        this.moveAndConfigure(
                                this.filterAlive(supportIds),
                                this.targetPos.subtract(forward.scale(4.0)),
                                false,
                                1.0);
                        this.nextStage(gameTime);
                    }
                }
                return this.stage < 2
                        && (!this.filterAlive(supportIds).isEmpty() || !this.filterAlive(assaultIds).isEmpty());
            }
        };

        for (Mob mob : assaultGroup) {
            Units.getState(mob).setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
        }
        active.configure(assaultGroup, false, 1.15);
        if (supportAdvance > 3.0) {
            active.moveAndConfigure(supportGroup, supportPos, true, 1.0);
        } else {
            for (Mob mob : supportGroup) {
                Units.getState(mob).setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
            }
            active.configure(supportGroup, false, 1.0);
        }
        return active;
    }

    private static ActiveTactic boundingOverwatch(ServerLevel level, List<Mob> units, Vec3 target, UUID enemyId) {
        Vec3 start = Units.squadCenter(units);
        Vec3 forward = flatDir(start, target);
        double totalDist = Math.hypot(target.x - start.x, target.z - start.z);
        List<Mob> teamA = new ArrayList<>();
        List<Mob> teamB = new ArrayList<>();

        List<List<Mob>> squads = groupBySquad(units);
        if (squads.size() >= 2) {
            for (int i = 0; i < squads.size(); ++i) {
                (i % 2 == 0 ? teamA : teamB).addAll(squads.get(i));
            }
        } else {
            List<Mob> sorted = sortSupportFirst(units);
            for (int i = 0; i < sorted.size(); ++i) {
                (i % 2 == 0 ? teamA : teamB).add(sorted.get(i));
            }
        }

        List<List<UUID>> teams = List.of(extractUuids(teamA), extractUuids(teamB));
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);

        ActiveTactic active = new ActiveTactic(level, Tactic.BOUND, target, enemyId) {
            final double[] progress = new double[2];

            @Override
            boolean advanceStage(long gameTime) {
                if (this.filterAlive(teams.get(0)).isEmpty() && this.filterAlive(teams.get(1)).isEmpty()) {
                    return false;
                }
                int moverIdx = this.stage % 2;
                if (this.stage > 0 && !this.stageComplete(teams.get((this.stage - 1) % 2), gameTime, 240)) {
                    return true;
                }
                if (this.progress[0] >= totalDist && this.progress[1] >= totalDist) {
                    this.attackOrAdvance(this.filterAlive(teams.get(0)), 1.0);
                    this.attackOrAdvance(this.filterAlive(teams.get(1)), 1.0);
                    return false;
                }
                this.faceDefaultThreat(this.filterAlive(teams.get(1 - moverIdx)));
                this.progress[moverIdx] = Math.min(totalDist, (this.stage + 1) * BOUND_STEP);
                Vec3 waypoint = start
                        .add(forward.scale(this.progress[moverIdx]))
                        .add(right.scale(moverIdx == 0 ? -3.0 : 3.0));
                this.moveAndConfigure(
                        this.filterAlive(teams.get(moverIdx)),
                        this.progress[moverIdx] >= totalDist ? this.targetPos : waypoint,
                        true,
                        1.2);
                this.nextStage(gameTime);
                return true;
            }
        };

        for (Mob mob : units) {
            Units.getState(mob).setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
        }
        active.configure(units, false, 1.0);
        return active;
    }

    private static ActiveTactic buildingAssault(ServerLevel level, List<Mob> units, Vec3 target, UUID enemyId) {
        Vec3 center = Units.squadCenter(units);
        Vec3 staging = findBuildingEntry(level, center, target);
        List<UUID> unitIds = extractUuids(units);
        ActiveTactic active = new ActiveTactic(level, Tactic.BUILDING, target, enemyId) {
            @Override
            boolean advanceStage(long gameTime) {
                if (this.filterAlive(unitIds).isEmpty()) {
                    return false;
                }
                if (this.stage == 0 && this.stageComplete(unitIds, gameTime, STAGE_TIMEOUT)) {
                    enterBuilding(this, this.filterAlive(unitIds), this.targetPos);
                    this.nextStage(gameTime);
                }
                return this.stage < 1;
            }
        };

        if (staging == null) {
            enterBuilding(active, units, target);
            return null;
        }
        active.moveAndConfigure(units, staging, false, 1.1);
        return active;
    }

    private static Vec3 findBuildingEntry(ServerLevel level, Vec3 start, Vec3 target) {
        List<Vec3> path = new ArrayList<>();
        path.add(start);
        path.addAll(new GridPathfinder(level).findPath(start, target, 0.6, 7000));
        List<Vec3> samples = new ArrayList<>();
        for (int i = 1; i < path.size(); ++i) {
            Vec3 prev = path.get(i - 1);
            Vec3 delta = path.get(i).subtract(prev);
            int subSteps = Math.max(1, (int) Math.ceil(delta.length() / 0.5));
            for (int s = 1; s <= subSteps; ++s) {
                Vec3 pt = prev.add(delta.scale((double) s / subSteps));
                if (isIndoors(level, pt)) {
                    return samples.isEmpty() ? null : samples.get(Math.max(0, samples.size() - 6));
                }
                samples.add(pt);
            }
        }
        return null;
    }

    private static void enterBuilding(ActiveTactic active, List<Mob> units, Vec3 target) {
        GridPathfinder pathfinder = new GridPathfinder(active.level);
        Vec3 snapped = pathfinder.snapToGround(target.x, target.y, target.z);
        Vec3 seed = snapped != null ? snapped : target;
        List<Vec3> spots = new ArrayList<>(pathfinder.spreadPositions(
                seed,
                units.size(),
                1.5,
                pos -> isIndoors(active.level, pos) && Math.abs(pos.y - seed.y) < 1.5 && pos.distanceToSqr(seed) < 144.0));
        if (spots.size() < units.size()) {
            spots.addAll(pathfinder.spreadPositions(
                    seed,
                    units.size() - spots.size(),
                    1.2,
                    pos -> spots.stream().allMatch(existing -> existing.distanceToSqr(pos) >= 1.4)));
        }

        List<Mob> ordered = sortSupportFirst(units);
        Vec3 center = Units.squadCenter(units);
        spots.sort(Comparator.comparingDouble(pt -> -pt.distanceToSqr(center)));
        for (int i = 0; i < ordered.size(); ++i) {
            Mob mob = ordered.get(ordered.size() - 1 - i);
            Units.getState(mob).setOrder(UnitView.OrderMode.MOVE, i < spots.size() ? spots.get(i) : seed, null);
        }
        active.configure(units, false, 1.2);
    }

    private static ActiveTactic withdraw(ServerLevel level, List<Mob> units, Vec3 target) {
        List<Mob> rearGuard = new ArrayList<>(units.stream().filter(TacticsEngine::isSupportWeapon).toList());
        List<Mob> mainBody = new ArrayList<>(units.stream().filter(m -> !isSupportWeapon(m)).toList());
        if (mainBody.isEmpty()) {
            mainBody = rearGuard;
            rearGuard = List.of();
        }
        List<UUID> rearGuardIds = extractUuids(rearGuard);
        ActiveTactic active = new ActiveTactic(level, Tactic.WITHDRAW, target, null) {
            @Override
            boolean advanceStage(long gameTime) {
                if (gameTime - this.stageTick < 80L) {
                    return true;
                }
                this.moveAndConfigure(this.filterAlive(rearGuardIds), this.targetPos, true, 1.2);
                return false;
            }
        };

        for (Mob mob : rearGuard) {
            Units.getState(mob).setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
        }
        active.configure(rearGuard, false, 1.0);
        active.moveAndConfigure(mainBody, target, true, 1.25);
        return rearGuard.isEmpty() ? null : active;
    }

    static void tick(ServerLevel level) {
        long gameTime = level.getGameTime();
        if (gameTime % 5L != 0L) {
            return;
        }
        for (ActiveTactic active : List.copyOf(ACTIVE)) {
            if (active.level == level && !active.advanceStage(gameTime)) {
                ACTIVE.remove(active);
            }
        }
    }

    private static boolean isSupportWeapon(Mob mob) {
        UnitRole role = Units.getState(mob).role;
        return role == UnitRole.GUNNER || role == UnitRole.SNIPER;
    }

    private static List<Mob> sortSupportFirst(List<Mob> units) {
        List<Mob> sorted = new ArrayList<>(units);
        sorted.sort(Comparator.comparingInt(mob -> switch (Units.getState(mob).role) {
            case GUNNER -> 0;
            case SNIPER -> 1;
            case MEDIC -> 2;
            case ASSAULT -> 3;
        }));
        return sorted;
    }

    private static List<List<Mob>> groupBySquad(List<Mob> units) {
        Map<Integer, List<Mob>> bySquad = new LinkedHashMap<>();
        for (Mob mob : units) {
            bySquad.computeIfAbsent(Units.getState(mob).squadId, k -> new ArrayList<>()).add(mob);
        }
        return new ArrayList<>(bySquad.values());
    }

    private static List<UUID> extractUuids(List<Mob> units) {
        return units.stream().map(Mob::getUUID).toList();
    }

    private static Vec3 flatDir(Vec3 from, Vec3 to) {
        Vec3 delta = new Vec3(to.x - from.x, 0.0, to.z - from.z);
        return delta.lengthSqr() < 0.01 ? new Vec3(0.0, 0.0, 1.0) : delta.normalize();
    }

    private static Vec3 snapNear(GridPathfinder pathfinder, Vec3 desired, Vec3 fallback) {
        for (double t = 0.0; t < 0.8; t += 0.2) {
            Vec3 lerped = desired.add(fallback.subtract(desired).scale(t));
            Vec3 snapped = pathfinder.snapToGround(lerped.x, fallback.y, lerped.z);
            if (snapped != null) {
                return snapped;
            }
        }
        return fallback;
    }

    private static boolean isIndoors(ServerLevel level, Vec3 pos) {
        return !level.canSeeSky(BlockPos.containing(pos.x, pos.y + 1.2, pos.z));
    }

    abstract static class ActiveTactic {
        final ServerLevel level;
        final Tactic tactic;
        final Vec3 targetPos;
        final UUID targetEnemyId;
        int stage;
        long stageTick;

        ActiveTactic(ServerLevel level, Tactic tactic, Vec3 targetPos, UUID targetEnemyId) {
            this.level = level;
            this.tactic = tactic;
            this.targetPos = targetPos;
            this.targetEnemyId = targetEnemyId;
            this.stageTick = level.getGameTime();
        }

        abstract boolean advanceStage(long gameTime);

        void nextStage(long gameTime) {
            ++this.stage;
            this.stageTick = gameTime;
        }

        List<Mob> filterAlive(List<UUID> unitIds) {
            List<Mob> alive = new ArrayList<>();
            for (UUID id : unitIds) {
                if (this.level.getEntity(id) instanceof Mob mob && mob.isAlive()) {
                    UnitState state = Units.getState(mob);
                    if (state != null && !state.incapacitated && state.activeTactic == this) {
                        alive.add(mob);
                    }
                }
            }
            return alive;
        }

        boolean stageComplete(List<UUID> unitIds, long gameTime, int timeout) {
            List<Mob> alive = this.filterAlive(unitIds);
            long arrivedCount = alive.stream()
                    .filter(mob -> Units.getState(mob).order != UnitView.OrderMode.MOVE)
                    .count();
            return arrivedCount * 10L >= alive.size() * 7L || gameTime - this.stageTick >= timeout;
        }

        void moveAndConfigure(List<Mob> units, Vec3 dest, boolean ignoreSuppressPause, double speed) {
            if (!units.isEmpty()) {
                Units.issueMoveOrder(this.level, units, dest);
                this.configure(units, ignoreSuppressPause, speed);
            }
        }

        void configure(List<Mob> units, boolean ignoreSuppressPause, double speed) {
            for (Mob mob : units) {
                UnitState state = Units.getState(mob);
                state.activeTactic = this;
                state.tactic = this.tactic;
                state.ignoreSuppressPause = ignoreSuppressPause;
                state.speedFactor = speed;
            }
        }

        void attackOrAdvance(List<Mob> units, double speed) {
            if (units.isEmpty()) {
                return;
            }
            Mob target = this.resolveTarget();
            if (target == null) {
                this.moveAndConfigure(units, this.targetPos, false, speed);
            } else {
                for (Mob mob : units) {
                    Units.getState(mob).setOrder(UnitView.OrderMode.ATTACK, target.position(), this.targetEnemyId);
                }
                this.configure(units, false, speed);
            }
        }

        Mob resolveTarget() {
            if (this.targetEnemyId != null && this.level.getEntity(this.targetEnemyId) instanceof Mob mob && mob.isAlive()) {
                UnitState state = Units.getState(mob);
                return state != null && !state.incapacitated ? mob : null;
            }
            return null;
        }

        void faceDefaultThreat(List<Mob> units) {
            for (Mob mob : units) {
                UnitState state = Units.getState(mob);
                Vec3 delta = this.targetPos.subtract(mob.position());
                if (state.order == UnitView.OrderMode.HOLD && state.facingDir == null) {
                    state.facingDir = new Vec3(delta.x, 0.0, delta.z);
                }
            }
        }
    }
}
