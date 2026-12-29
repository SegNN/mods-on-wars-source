package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;

public class Mq9Entity extends OrionEntity {
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(1.6, 2.0, 0.045, 70, 0.2, 55.0, 1.0, 3.0F, 24.0F, 18.0F, 0.84375, 2);
    private static final double LOITER_RADIUS = 100.0;
    private static final double MIN_ALTITUDE = 150.0;
    private static final int ENDURANCE_TICKS = 54000;
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.55F, 0.55F, 0.0, 0.825, 2.875),
        new GuidedMunition.PartDef("body_front", GuidedMunition.PartKind.BODY, 0.6F, 0.75F, 0.0, 0.925, 2.125),
        new GuidedMunition.PartDef("body_middle", GuidedMunition.PartKind.BODY, 0.6F, 0.72F, 0.0, 0.9, 1.375),
        new GuidedMunition.PartDef("body_wing", GuidedMunition.PartKind.BODY, 0.6F, 0.64F, 0.0, 0.8625, 0.625),
        new GuidedMunition.PartDef("body_centre", GuidedMunition.PartKind.BODY, 0.6F, 0.6F, 0.0, 0.85, -0.125),
        new GuidedMunition.PartDef("body_rear", GuidedMunition.PartKind.BODY, 0.55F, 0.57F, 0.0, 0.85, -0.875),
        new GuidedMunition.PartDef("engine", GuidedMunition.PartKind.BODY, 0.5F, 0.52F, 0.0, 0.85625, -1.625),
        new GuidedMunition.PartDef("camera", GuidedMunition.PartKind.BODY, 0.35F, 0.4F, 0.0, 0.3875, 2.5),
        new GuidedMunition.PartDef("tail", GuidedMunition.PartKind.BODY, 1.3F, 1.2F, 0.0, 1.5625, -2.75),
        new GuidedMunition.PartDef("ventral_fin", GuidedMunition.PartKind.BODY, 0.4F, 0.6F, 0.0, 0.375, -2.8),
        new GuidedMunition.PartDef("wing_right_1", GuidedMunition.PartKind.WING_RIGHT, 1.2F, 0.3F, 0.8, 0.925, -0.34),
        new GuidedMunition.PartDef("wing_right_2", GuidedMunition.PartKind.WING_RIGHT, 1.2F, 0.3F, 2.0, 0.94375, -0.33),
        new GuidedMunition.PartDef("wing_right_3", GuidedMunition.PartKind.WING_RIGHT, 1.2F, 0.3F, 3.2, 0.9625, -0.33),
        new GuidedMunition.PartDef("wing_right_4", GuidedMunition.PartKind.WING_RIGHT, 1.2F, 0.3F, 4.4, 0.975, -0.32),
        new GuidedMunition.PartDef("wing_right_5", GuidedMunition.PartKind.WING_RIGHT, 1.1F, 0.3F, 5.55, 0.99375, -0.32),
        new GuidedMunition.PartDef("wing_left_1", GuidedMunition.PartKind.WING_LEFT, 1.2F, 0.3F, -0.8, 0.925, -0.34),
        new GuidedMunition.PartDef("wing_left_2", GuidedMunition.PartKind.WING_LEFT, 1.2F, 0.3F, -2.0, 0.94375, -0.33),
        new GuidedMunition.PartDef("wing_left_3", GuidedMunition.PartKind.WING_LEFT, 1.2F, 0.3F, -3.2, 0.9625, -0.33),
        new GuidedMunition.PartDef("wing_left_4", GuidedMunition.PartKind.WING_LEFT, 1.2F, 0.3F, -4.4, 0.975, -0.32),
        new GuidedMunition.PartDef("wing_left_5", GuidedMunition.PartKind.WING_LEFT, 1.1F, 0.3F, -5.55, 0.99375, -0.32)
    );
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("animation.mq9.fly");
    private static final RawAnimation GEAR_UP = RawAnimation.begin().thenPlayAndHold("animation.mq9.gear_retract");
    private static final RawAnimation SCAN = RawAnimation.begin().thenLoop("animation.mq9.turret_scan");

    @Override
    public boolean carriesBanderols() {
        return false;
    }

    public Mq9Entity(EntityType<? extends Mq9Entity> type, Level level) {
        super(type, level);
    }

    @Override
    public GuidedMunition.Spec spec() {
        return SPEC;
    }

    @Override
    protected List<GuidedMunition.PartDef> partDefs() {
        return PARTS;
    }

    @Override
    protected Item item() {
        return (Item)ModItems.MQ9.get();
    }

    @Override
    protected double loiterRadius() {
        return 100.0;
    }

    @Override
    protected int maxFlightTicks() {
        return 54000;
    }

    @Override
    protected double minAltitude() {
        return 150.0;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(7.0);
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController(this, "propeller", 0, state -> this.isFlying() ? state.setAndContinue(FLY) : PlayState.STOP));
        controllers.add(
            new AnimationController(
                this, "gear", 0, state -> this.isFlying() && this.getState() != GuidedMunition.State.TAKEOFF ? state.setAndContinue(GEAR_UP) : PlayState.STOP
            )
        );
        controllers.add(new AnimationController(this, "turret", 0, state -> this.isFlying() ? state.setAndContinue(SCAN) : PlayState.STOP));
    }
}
