package dev.mcsrts.server;

import dev.mcsrts.UnitRole;
import dev.mcsrts.fort.FortType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

final class AiFortifier {
    private static final int STAGE_PERIMETER = 0;
    private static final int STAGE_NEST = 1;
    private static final int STAGE_WIRE_1 = 2;
    private static final int STAGE_WIRE_2 = 3;
    private static final int STAGE_MEDPOST = 4;
    private static final int STAGE_COUNT = 5;

    private final Vec3 pointPos;
    private final Vec3 forward;
    private final Vec3 right;
    private int stage;
    private FortBuilder.FortPlan currentPlan;
    private FortBuilder.FortPlan perimeterPlan;
    private FortBuilder.FortPlan nestPlan;
    private final List<FortBuilder.FortPlan> createdPlans = new ArrayList<>();
    private int perimeterForwardOffset = 2;
    private int perimeterHalfSpan = 6;

    AiFortifier(Vec3 pointPos, Vec3 towardThreat) {
        this.pointPos = pointPos;
        boolean alongX = Math.abs(towardThreat.x) > Math.abs(towardThreat.z);
        this.forward = alongX
                ? new Vec3(Math.signum(towardThreat.x), 0.0, 0.0)
                : new Vec3(0.0, 0.0, towardThreat.z < 0.0 ? -1.0 : 1.0);
        this.right = new Vec3(-this.forward.z, 0.0, this.forward.x);
    }

    boolean ensureValid(ServerLevel level) {
        if (!this.createdPlans.stream().allMatch(plan -> FortBuilder.isPlanStillValid(level, plan))) {
            return false;
        }
        this.createdPlans.forEach(FortBuilder::readdPlan);
        return true;
    }

    boolean isComplete() {
        return this.stage >= STAGE_COUNT && (this.currentPlan == null || this.currentPlan.isDone());
    }

    FortBuilder.FortPlan nextPlan(ServerLevel level) {
        while ((this.currentPlan == null || this.currentPlan.isDone()) && this.stage < STAGE_COUNT) {
            this.currentPlan = this.planStage(level, this.stage++);
            if (this.currentPlan != null) {
                this.createdPlans.add(this.currentPlan);
            }
        }
        return this.currentPlan != null && !this.currentPlan.isDone() ? this.currentPlan : null;
    }

    void assignGarrison(ServerLevel level, List<Mob> squadMobs) {
        List<Mob> available = new ArrayList<>();
        for (Mob mob : squadMobs) {
            UnitState state = Units.getState(mob);
            if (!state.occupyingFort && state.order != dev.mcsrts.net.UnitView.OrderMode.MOVE) {
                available.add(mob);
            }
        }

        if (this.nestPlan != null && this.nestPlan.isDone()) {
            List<Mob> gunners = available.stream()
                    .filter(mob -> Units.getState(mob).role == UnitRole.GUNNER)
                    .toList();
            if (!gunners.isEmpty()) {
                Units.assignFortGarrison(level, gunners, this.nestPlan, this.pointPos);
                available.removeAll(gunners);
            }
        }

        if (!available.isEmpty() && this.perimeterPlan != null && this.perimeterPlan.isDone()) {
            Units.assignFortGarrison(level, available, this.perimeterPlan, this.pointPos);
        }
    }

    private FortBuilder.FortPlan planStage(ServerLevel level, int stageIndex) {
        int facingRot = Direction.getNearest(this.forward.x, 0.0, this.forward.z).get2DDataValue();
        switch (stageIndex) {
            case STAGE_PERIMETER:
                for (FortType type : new FortType[]{FortType.TRENCH, FortType.SANDBAGS}) {
                    for (int span : new int[]{6, 4, 3}) {
                        for (int fwdOffset : new int[]{2, 3, 4}) {
                            Vec3 center = this.pointPos.add(this.forward.scale(fwdOffset));
                            this.perimeterPlan = this.tryPlan(
                                    level,
                                    type,
                                    facingRot,
                                    center.subtract(this.right.scale(span)),
                                    center.add(this.right.scale(span)));
                            if (this.perimeterPlan != null) {
                                this.perimeterForwardOffset = fwdOffset;
                                this.perimeterHalfSpan = span;
                                return this.perimeterPlan;
                            }
                        }
                    }
                }
                return null;
            case STAGE_NEST:
                for (int extraOffset : new int[]{4, 6}) {
                    for (int side : new int[]{1, -1}) {
                        this.nestPlan = this.tryPlan(
                                level,
                                FortType.NEST,
                                facingRot,
                                this.pointPos
                                        .add(this.right.scale(side * (this.perimeterHalfSpan + extraOffset)))
                                        .add(this.forward.scale(this.perimeterForwardOffset)));
                        if (this.nestPlan != null) {
                            return this.nestPlan;
                        }
                    }
                }
                return null;
            case STAGE_WIRE_1:
            case STAGE_WIRE_2:
                int sideSign = stageIndex == STAGE_WIRE_1 ? 1 : -1;
                for (int depth : new int[]{5, 6, 7}) {
                    Vec3 base = this.pointPos.add(this.forward.scale(this.perimeterForwardOffset + depth));
                    FortBuilder.FortPlan wire = this.tryPlan(
                            level,
                            FortType.WIRE,
                            facingRot,
                            base.add(this.right.scale(sideSign * 2)),
                            base.add(this.right.scale(sideSign * 9)));
                    if (wire != null) {
                        return wire;
                    }
                }
                return null;
            default:
                for (int back : new int[]{3, 4, 5}) {
                    FortBuilder.FortPlan medpost = this.tryPlan(
                            level, FortType.MEDPOST, facingRot, this.pointPos.subtract(this.forward.scale(back)));
                    if (medpost != null) {
                        return medpost;
                    }
                }
                return null;
        }
    }

    private FortBuilder.FortPlan tryPlan(ServerLevel level, FortType type, int rotation, Vec3... points) {
        return FortBuilder.createAiPlan(level, type, List.of(points), rotation, this.pointPos, this.forward);
    }
}
