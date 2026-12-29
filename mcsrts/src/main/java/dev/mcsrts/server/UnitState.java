package dev.mcsrts.server;

import dev.mcsrts.SquadType;
import dev.mcsrts.Stances;
import dev.mcsrts.Tactic;
import dev.mcsrts.UnitRole;
import dev.mcsrts.fort.FortType;
import dev.mcsrts.net.UnitView;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

final class UnitState {
    final UUID entityId;
    final boolean ally;
    final UnitRole role;
    final int squadId;
    final SquadType squadType;
    Object activeTactic;
    Tactic tactic;
    boolean ignoreSuppressPause;
    double speedFactor = 1.0;
    UnitView.OrderMode order = UnitView.OrderMode.FREE;
    Vec3 targetPos = Vec3.ZERO;
    UUID attackTargetId;
    boolean occupyingFort;
    FortType occupiedFortType;
    Vec3 facingDir;
    boolean inContact;
    Vec3 climbPos;
    Vec3 ladderExitPos;
    MoveState moveState = MoveState.OWN;
    double moveSpeed = 1.0;
    WaypointPath path;
    Vec3 pathGoal;
    int pathCooldown;
    Vec3 lastPos;
    long lastMovedTick;
    long lastGoalTick;
    long lastProneGroundTick;
    boolean wasProneOrStuck;
    boolean incapacitated;
    long lastBlastTick = -1000L;
    UUID seenEnemyId;
    long seenEnemyUntilTick;
    long suppressCycleStartTick = -1000L;
    int rounds;
    long lastShotTick = -1000L;
    Stances.Pose pose = Stances.Pose.NONE;
    long underFireUntilTick = -1000L;
    Vec3 threatPos;
    Vec3 coverPos;
    boolean coverIsHigh;
    Direction coverFace;
    long lastCoverSearchTick;
    boolean leaning;
    long signalUntilTick;
    boolean torchLit;
    long torchKeepLitUntilTick;
    long lastSpeechTick = -1000L;
    boolean announcedDown;
    Vec3 stuckCheckPos;
    long stuckSinceTick;
    Stances.StanceOrder stanceOrder = Stances.StanceOrder.AUTO;
    long lastStanceChangeTick;
    float lastHealth = -1.0F;
    long lastDamagedTick = -1000L;
    int buildPlanId;
    FortBuilder.PlanStep buildStep;
    int buildTicks;

    UnitState(UUID entityId, boolean ally, UnitRole role, int squadId, SquadType squadType) {
        this.entityId = entityId;
        this.ally = ally;
        this.role = role;
        this.squadId = squadId;
        this.squadType = squadType;
    }

    void setOrder(UnitView.OrderMode order, Vec3 targetPos, UUID attackTargetId) {
        this.order = order;
        this.targetPos = targetPos;
        this.attackTargetId = attackTargetId;
        this.occupyingFort = false;
        this.stuckCheckPos = null;
        this.occupiedFortType = null;
        this.facingDir = null;
        this.climbPos = null;
        this.moveState = MoveState.OWN;
        this.path = null;
        this.pathGoal = null;
        this.pathCooldown = 0;
        this.lastPos = null;
        this.coverPos = null;
        this.leaning = false;
        this.buildPlanId = 0;
        this.buildStep = null;
        this.buildTicks = 0;
        this.activeTactic = null;
        this.tactic = null;
        this.ignoreSuppressPause = false;
        this.speedFactor = 1.0;
    }

    enum MoveState {
        OWN,
        MARCH,
        STEP,
        PLANTED
    }
}
