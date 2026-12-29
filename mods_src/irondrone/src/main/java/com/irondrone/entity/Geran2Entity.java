package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;

public class Geran2Entity extends GuidedMunition {
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(2.5, 3.4, 0.06, 40, 0.45, 30.0, 1.0, 7.0F, 14.0F, 10.0F, 0.5625, 22);
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.45F, 0.45F, 0.0, 0.5625, 1.3),
        new GuidedMunition.PartDef("body_front", GuidedMunition.PartKind.BODY, 0.5F, 0.45F, 0.0, 0.5625, 0.6),
        new GuidedMunition.PartDef("body_rear", GuidedMunition.PartKind.BODY, 0.5F, 0.45F, 0.0, 0.5625, -0.2),
        new GuidedMunition.PartDef("engine", GuidedMunition.PartKind.BODY, 0.6F, 0.45F, 0.0, 0.5625, -1.1),
        new GuidedMunition.PartDef("wing_right", GuidedMunition.PartKind.WING_RIGHT, 0.95F, 0.35F, 0.82, 0.40625, -0.4),
        new GuidedMunition.PartDef("wing_left", GuidedMunition.PartKind.WING_LEFT, 0.95F, 0.35F, -0.82, 0.40625, -0.4)
    );

    public Geran2Entity(EntityType<? extends Geran2Entity> type, Level level) {
        super(type, level);
    }

    protected String model() {
        return "geran2";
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
        return (Item)ModItems.GERAN2.get();
    }

    private RawAnimation anim(String name, boolean loop) {
        String id = "animation." + this.model() + "." + name;
        return loop ? RawAnimation.begin().thenLoop(id) : RawAnimation.begin().thenPlayAndHold(id);
    }

    public void registerControllers(ControllerRegistrar controllers) {
        RawAnimation fly = this.anim("fly", true);
        RawAnimation detonate = this.anim("detonate", false);
        controllers.add(new AnimationController(this, "engine", 0, state -> this.isFlying() ? state.setAndContinue(fly) : PlayState.STOP));
        controllers.add(this.wingController("right", GuidedMunition.PartKind.WING_RIGHT));
        controllers.add(this.wingController("left", GuidedMunition.PartKind.WING_LEFT));
        controllers.add(
            new AnimationController(
                this,
                "detonate",
                0,
                state -> this.getState() == GuidedMunition.State.DETONATED && this.shotApart() ? state.setAndContinue(detonate) : PlayState.STOP
            )
        );
    }

    private AnimationController<Geran2Entity> wingController(String side, GuidedMunition.PartKind kind) {
        RawAnimation damaged = this.anim("wing_" + side + "_damaged", true);
        RawAnimation off = this.anim("wing_" + side + "_off", false);
        return new AnimationController(this, "wing_" + side, 0, state -> {
            if (this.getState() == GuidedMunition.State.DETONATED) {
                return PlayState.STOP;
            } else {
                return switch (this.wing(kind)) {
                    case OK -> PlayState.STOP;
                    case DAMAGED -> state.setAndContinue(damaged);
                    case OFF -> state.setAndContinue(off);
                };
            }
        });
    }
}
