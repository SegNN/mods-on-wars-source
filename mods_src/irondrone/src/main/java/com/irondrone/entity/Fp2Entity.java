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

public class Fp2Entity extends Geran2Entity {
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(2.3, 3.2, 0.05, 40, 0.45, 30.0, 1.0, 9.0F, 26.0F, 18.0F, 0.4375, 22);
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.4F, 0.4F, 0.0, 0.4375, 1.5),
        new GuidedMunition.PartDef("body_front", GuidedMunition.PartKind.BODY, 0.4F, 0.45F, 0.0, 0.4375, 0.75),
        new GuidedMunition.PartDef("body_wing", GuidedMunition.PartKind.BODY, 1.2F, 0.45F, 0.0, 0.53125, 0.05),
        new GuidedMunition.PartDef("body_rear", GuidedMunition.PartKind.BODY, 0.45F, 0.6F, 0.0, 0.375, -0.7),
        new GuidedMunition.PartDef("engine", GuidedMunition.PartKind.BODY, 0.6F, 0.75F, 0.0, 0.4875, -1.2),
        new GuidedMunition.PartDef("tail", GuidedMunition.PartKind.BODY, 1.4F, 0.5F, 0.0, 0.84375, -2.1),
        new GuidedMunition.PartDef("wing_right_inner", GuidedMunition.PartKind.WING_RIGHT, 0.6F, 0.25F, 0.95, 0.671875, 0.16),
        new GuidedMunition.PartDef("wing_right_middle", GuidedMunition.PartKind.WING_RIGHT, 0.6F, 0.25F, 1.55, 0.671875, 0.16),
        new GuidedMunition.PartDef("wing_right_outer", GuidedMunition.PartKind.WING_RIGHT, 0.55F, 0.25F, 2.15, 0.671875, 0.17),
        new GuidedMunition.PartDef("wing_right_tip", GuidedMunition.PartKind.WING_RIGHT, 0.5F, 0.25F, 2.7, 0.671875, 0.18),
        new GuidedMunition.PartDef("wing_left_inner", GuidedMunition.PartKind.WING_LEFT, 0.6F, 0.25F, -0.95, 0.671875, 0.16),
        new GuidedMunition.PartDef("wing_left_middle", GuidedMunition.PartKind.WING_LEFT, 0.6F, 0.25F, -1.55, 0.671875, 0.16),
        new GuidedMunition.PartDef("wing_left_outer", GuidedMunition.PartKind.WING_LEFT, 0.55F, 0.25F, -2.15, 0.671875, 0.17),
        new GuidedMunition.PartDef("wing_left_tip", GuidedMunition.PartKind.WING_LEFT, 0.5F, 0.25F, -2.7, 0.671875, 0.18)
    );
    private boolean boosterSeen;

    public Fp2Entity(EntityType<? extends Fp2Entity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String model() {
        return "fp2";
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
        return (Item)ModItems.FP2.get();
    }

    private boolean boosterOn() {
        return this.getState() == GuidedMunition.State.IDLE || this.getState() == GuidedMunition.State.LAUNCH;
    }

    public boolean boosterShown() {
        return this.boosterOn() || this.boosterSeen;
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        RawAnimation drop = RawAnimation.begin().thenPlayAndHold("animation." + this.model() + ".booster_drop");
        controllers.add(new AnimationController(this, "booster", 0, state -> {
            if (this.boosterOn()) {
                this.boosterSeen = true;
                return PlayState.STOP;
            } else {
                return this.boosterSeen ? state.setAndContinue(drop) : PlayState.STOP;
            }
        }));
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(3.5);
    }
}
