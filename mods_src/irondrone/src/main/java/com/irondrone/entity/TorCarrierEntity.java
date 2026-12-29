package com.irondrone.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.keyframe.event.builtin.AutoPlayingSoundKeyframeHandler;

public abstract class TorCarrierEntity extends TorEntity {
    private static final double RIDER_EYE = 1.02;

    protected TorCarrierEntity(EntityType<? extends TorCarrierEntity> type, Level level, TrackedVehicle.Chassis chassis) {
        super(type, level, chassis);
    }

    protected TorCarrierEntity(EntityType<? extends TorCarrierEntity> type, Level level, TrackedVehicle.Chassis chassis, int extraParts) {
        super(type, level, chassis, extraParts);
    }

    protected abstract TorCarrierEntity.Layout layout();

    @Override
    protected String nameKey() {
        return "entity.irondrone." + this.layout().model();
    }

    @Override
    public Vec3 trunnion() {
        TorCarrierEntity.Layout l = this.layout();
        return this.onTurret(l.turretUp() / 16.0, -l.turretBack() / 16.0, 0.0, l.cellUp() / 16.0, 0.0);
    }

    @Override
    public Vec3 tubeExit(int tube) {
        TorCarrierEntity.Layout l = this.layout();
        int k = Math.floorMod(tube, 8);
        return this.onTurret(l.turretUp() / 16.0, -l.turretBack() / 16.0, l.cellX()[k] / 16.0, l.cellUp() / 16.0, -l.cellZ()[k] / 16.0);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        TorCarrierEntity.Layout l = this.layout();
        return passenger == this.driver()
            ? this.onHull(l.driver().x, l.driver().y, l.driver().z)
            : this.turretSeat(l.sightUp() / 16.0 - 1.02, -l.turretBack() / 16.0);
    }

    protected Vec3 turretSeat(double up, double forward) {
        return this.onHull(0.0, up, forward);
    }

    @Override
    protected GroundVehicle.SeatSpot[] seatSpots() {
        return this.layout().seats();
    }

    @Override
    public Vec3[] headlamps() {
        return this.layout().headlamps();
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        String model = this.layout().model();
        String a = "animation." + model + ".";
        RawAnimation idle = RawAnimation.begin().thenLoop(a + "idle");
        RawAnimation destroy = RawAnimation.begin().thenPlay(a + "destroy").thenLoop(a + "wreck");
        RawAnimation burning = RawAnimation.begin().thenLoop(a + "wreck");
        RawAnimation raise = RawAnimation.begin().thenPlayAndHold(a + "radar_raise");
        RawAnimation fold = RawAnimation.begin().thenPlayAndHold(a + "radar_fold");
        RawAnimation raised = RawAnimation.begin().thenLoop(a + "radar_up");
        controllers.add(CamoNet.controller(this, model));
        controllers.add(
            new AnimationController(this, "main", 0, state -> state.setAndContinue(this.isWreck() ? (this.wreckAge() < 60L ? destroy : burning) : idle))
        );
        controllers.add(new AnimationController(this, "radar", 0, state -> {
            if (this.isWreck()) {
                return PlayState.STOP;
            } else {
                return switch (this.stage()) {
                    case DOWN -> PlayState.STOP;
                    case RAISING -> state.setAndContinue(raise);
                    case UP, RETURNING -> state.setAndContinue(this.raisedByAnimation() ? raise : raised);
                    case FOLDING -> state.setAndContinue(fold);
                };
            }
        }).setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler()));
        AnimationController<TorCarrierEntity> lids = new AnimationController(this, "lids", 0, state -> PlayState.STOP);

        for (int k = 0; k < 8; k++) {
            lids.triggerableAnim("fire_" + k, RawAnimation.begin().thenPlayAndHold(a + "fire_" + k));
        }

        controllers.add(lids);
    }

    public record Layout(
        String model,
        double turretUp,
        double turretBack,
        double[] cellX,
        double[] cellZ,
        double cellUp,
        double sightUp,
        Vec3 driver,
        Vec3[] headlamps,
        GroundVehicle.SeatSpot[] seats
    ) {
    }
}
