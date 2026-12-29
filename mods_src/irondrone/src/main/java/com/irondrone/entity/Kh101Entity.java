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

public class Kh101Entity extends GuidedMunition {
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(10.0, 12.0, 0.07, 24, 0.6, 18.0, 2.6, 15.0F, 16.0F, 6.0F, 0.8125, 2);
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.55F, 0.5F, 0.0, 0.78125, 3.0),
        new GuidedMunition.PartDef("body_front", GuidedMunition.PartKind.BODY, 0.8F, 0.7F, 0.0, 0.8125, 1.5),
        new GuidedMunition.PartDef("body_middle", GuidedMunition.PartKind.BODY, 0.8F, 0.7F, 0.0, 0.8125, 0.0),
        new GuidedMunition.PartDef("body_rear", GuidedMunition.PartKind.BODY, 0.8F, 0.7F, 0.0, 0.8125, -1.45),
        new GuidedMunition.PartDef("tail", GuidedMunition.PartKind.BODY, 0.6F, 0.55F, 0.0, 0.84375, -2.85),
        new GuidedMunition.PartDef("engine", GuidedMunition.PartKind.BODY, 0.45F, 0.45F, 0.0, 0.3125, -2.1),
        new GuidedMunition.PartDef("wing_right", GuidedMunition.PartKind.WING_RIGHT, 1.0F, 0.25F, 0.85, 0.625, 0.0),
        new GuidedMunition.PartDef("wing_left", GuidedMunition.PartKind.WING_LEFT, 1.0F, 0.25F, -0.85, 0.625, 0.0)
    );
    private static final RawAnimation FOLDED = RawAnimation.begin().thenPlayAndHold("animation.kh101.folded");
    private static final RawAnimation DEPLOY = RawAnimation.begin().thenPlayAndHold("animation.kh101.deploy");
    private static final RawAnimation FAN = RawAnimation.begin().thenLoop("animation.kh101.fly");
    public static final int WINGS_OUT = 10;
    public static final int ENGINE_START = 56;

    public Kh101Entity(EntityType<? extends Kh101Entity> type, Level level) {
        super(type, level);
    }

    @Override
    protected int dropTicks() {
        return 56;
    }

    @Override
    protected int wingsOutAt() {
        return 10;
    }

    @Override
    public boolean fallsFree() {
        return true;
    }

    @Override
    public GuidedMunition.Spec spec() {
        return SPEC;
    }

    @Override
    public double pylonBack() {
        return 0.3125;
    }

    @Override
    protected List<GuidedMunition.PartDef> partDefs() {
        return PARTS;
    }

    @Override
    protected Item item() {
        return (Item)ModItems.KH101.get();
    }

    @Override
    public boolean jetEngine() {
        return true;
    }

    @Override
    protected boolean cruiseMissile() {
        return true;
    }

    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController(this, "wings", 0, state -> state.setAndContinue(this.wingsFolded() ? FOLDED : DEPLOY)));
        controllers.add(new AnimationController(this, "engine", 0, state -> this.engineRunning() ? state.setAndContinue(FAN) : PlayState.STOP));
    }
}
