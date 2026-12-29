package com.irondrone.entity;

import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class Trailer {
    private final GroundVehicle tractor;
    private final double hitch;
    private final double length;
    private final float lock;
    private boolean started;
    private float heading;
    private float headingO;
    public float pitch;
    public float pitchO;
    public double run;
    public double runO;
    private Vec3 bogie = Vec3.ZERO;
    private float startBend = Float.NaN;

    public Trailer(GroundVehicle tractor, double hitch, double length, float lock) {
        this.tractor = tractor;
        this.hitch = hitch;
        this.length = length;
        this.lock = lock;
    }

    public void tick() {
        Vec3 pin = this.tractor.local(0.0, 0.0, -this.hitch);
        this.headingO = this.heading;
        this.pitchO = this.pitch;
        this.runO = this.run;
        float yaw = this.tractor.getYRot();
        if (this.started && !(pin.distanceToSqr(this.bogie) > 4.0 * (this.length + 1.0) * (this.length + 1.0))) {
            Vec3 to = pin.subtract(this.bogie);
            boolean backing = to.subtract(ahead(this.heading).scale(this.length)).dot(ahead(yaw)) < -1.0E-4;
            float bend = Mth.wrapDegrees(this.heading - yaw);
            if (backing) {
                bend *= 0.94F;
            } else if (to.x * to.x + to.z * to.z > 1.0E-6) {
                bend = Mth.wrapDegrees((float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI) - yaw);
            }

            bend = Mth.clamp(bend, -this.lock, this.lock);
            this.heading = yaw + bend;
            this.headingO = this.heading + Mth.wrapDegrees(this.headingO - this.heading);
            Vec3 now = pin.subtract(ahead(this.heading).scale(this.length));
            this.run = this.run + now.subtract(this.bogie).dot(ahead(this.heading));
            this.bogie = now;
            double stiff = this.tractor.getY() + this.tractor.onHull(0.0, 0.0, -this.hitch - this.length).y;
            double want = Math.toDegrees(Math.atan2(this.ground(this.bogie.x, stiff, this.bogie.z) - stiff, this.length));
            this.pitch = this.pitch + (float)(Mth.clamp(want, -25.0, 25.0) - this.pitch) * 0.25F;
            if (!this.tractor.level().isClientSide) {
                this.tractor.syncTrailerBend(this.bend());
            }
        } else {
            float from = this.started
                ? 0.0F
                : (!Float.isNaN(this.startBend) ? this.startBend : (this.tractor.level().isClientSide ? this.tractor.syncedTrailerBend() : 0.0F));
            this.started = true;
            this.startBend = Float.NaN;
            this.heading = this.headingO = yaw + Mth.clamp(from, -this.lock, this.lock);
            this.bogie = pin.subtract(ahead(this.heading).scale(this.length));
            this.pitch = this.pitchO = 0.0F;
            if (!this.tractor.level().isClientSide) {
                this.tractor.syncTrailerBend(this.bend());
            }
        }
    }

    public void restore(float bend) {
        this.startBend = bend;
    }

    private static Vec3 ahead(float yaw) {
        return Vec3.directionFromRotation(0.0F, yaw);
    }

    private double ground(double x, double y, double z) {
        Level level = this.tractor.level();
        MutableBlockPos pos = new MutableBlockPos();

        for (int by = Mth.floor(y + 1.6); by >= Mth.floor(y - 4.0); by--) {
            pos.set(Mth.floor(x), by, Mth.floor(z));
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                return by + shape.max(Axis.Y);
            }
        }

        return y;
    }

    public float bend() {
        return this.started ? Mth.wrapDegrees(this.heading - this.tractor.getYRot()) : 0.0F;
    }

    public float bend(float partialTick) {
        return this.started
            ? Mth.wrapDegrees(Mth.rotLerp(partialTick, this.headingO, this.heading) - Mth.rotLerp(partialTick, this.tractor.yRotO, this.tractor.getYRot()))
            : 0.0F;
    }

    public float pitch(float partialTick) {
        return Mth.lerp(partialTick, this.pitchO, this.pitch);
    }

    public double right(double right, double back) {
        double b = this.bend() * (float) (Math.PI / 180.0);
        return right * Math.cos(b) - back * Math.sin(b);
    }

    public double forward(double right, double back) {
        double b = this.bend() * (float) (Math.PI / 180.0);
        return -this.hitch - back * Math.cos(b) - right * Math.sin(b);
    }

    public double lift(double back) {
        return Math.tan(this.pitch * (float) (Math.PI / 180.0)) * back;
    }

    public Vec3 onTurret(SamVehicle v, double pivotUp, double pivotForward, double right, double up, double forward) {
        double back = -pivotForward - this.hitch;
        float bearing = (v.getYRot() + v.turretYaw()) * (float) (Math.PI / 180.0);
        Vec3 r = new Vec3(-Mth.cos(bearing), 0.0, -Mth.sin(bearing));
        Vec3 f = new Vec3(-Mth.sin(bearing), 0.0, Mth.cos(bearing));
        return v.local(this.right(0.0, back), pivotUp + this.lift(back), this.forward(0.0, back)).add(r.scale(right)).add(f.scale(forward)).add(0.0, up, 0.0);
    }

    public void place(HullPart<GroundVehicle>[] parts, int first, int rows, double from, double to, double half, float height) {
        double row = (to - from) / rows;
        float cell = (float)Math.max(row, half);

        for (int i = 0; i < rows; i++) {
            double back = from + row * (i + 0.5);

            for (int col = 0; col < 2; col++) {
                double x = (col == 0 ? -0.5 : 0.5) * half;
                parts[first + i * 2 + col].place(this.forward(x, back), this.right(x, back), Math.max(0.0, this.lift(back)), cell, height);
            }
        }
    }

    public interface Carrier {
        Trailer trailer();
    }
}
