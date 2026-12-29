package dev.mcsrts.server;

import dev.mcsrts.McsRts;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

final class RtsMoveControl extends MoveControl {
    private final UnitState state;

    private RtsMoveControl(Mob mob, UnitState state) {
        super(mob);
        this.state = state;
    }

    static void attach(Mob mob, UnitState state) {
        try {
            // Keep SRG field name "f_21342_" (Mob.moveControl) so reflection succeeds in production obfuscated runtime.
            ObfuscationReflectionHelper.setPrivateValue(Mob.class, mob, new RtsMoveControl(mob, state), "f_21342_");
        } catch (RuntimeException ex) {
            McsRts.LOGGER.error("Could not take over movement of {}; orders will be ignored in combat", mob, ex);
        }
    }

    @Override
    public void tick() {
        WaypointPath path = this.state.path;
        if (this.state.moveState == UnitState.MoveState.MARCH && path != null) {
            path.advance(this.mob.position());
        }

        if (this.state.moveState == UnitState.MoveState.MARCH && path != null && !path.isFinished()) {
            this.moveTowards(path.current(), this.state.moveSpeed);
        } else if (this.state.moveState == UnitState.MoveState.STEP) {
            this.moveTowards(this.state.targetPos, 0.8);
        } else if (this.state.moveState == UnitState.MoveState.PLANTED
                || this.state.moveState == UnitState.MoveState.MARCH) {
            this.operation = Operation.WAIT;
            this.mob.setZza(0.0F);
        }

        super.tick();
    }

    private void moveTowards(Vec3 target, double speed) {
        this.mob.setZza(0.0F);
        this.operation = Operation.MOVE_TO;
        this.wantedX = target.x;
        this.wantedY = target.y;
        this.wantedZ = target.z;
        this.speedModifier = speed;
    }
}
