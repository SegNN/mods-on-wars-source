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

public class BanderolEntity extends GuidedMunition {
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(6.0, 7.0, 0.09, 24, 0.6, 18.0, 2.6, 10.0F, 8.0F, 4.0F, 0.5, 2);
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.45F, 0.45F, 0.0, 0.5, 1.45),
        new GuidedMunition.PartDef("body_front", GuidedMunition.PartKind.BODY, 0.5F, 0.5F, 0.0, 0.5, 0.6),
        new GuidedMunition.PartDef("body_rear", GuidedMunition.PartKind.BODY, 0.5F, 0.5F, 0.0, 0.5, -0.3),
        new GuidedMunition.PartDef("tail", GuidedMunition.PartKind.BODY, 0.5F, 0.5F, 0.0, 0.5, -1.2),
        new GuidedMunition.PartDef("wing_right", GuidedMunition.PartKind.WING_RIGHT, 0.4F, 0.2F, 0.5, 0.23125, 0.1),
        new GuidedMunition.PartDef("wing_left", GuidedMunition.PartKind.WING_LEFT, 0.4F, 0.2F, -0.5, 0.23125, 0.1)
    );
    private static final RawAnimation FOLDED = RawAnimation.begin().thenPlayAndHold("animation.banderol.wings_folded");
    private static final RawAnimation DEPLOY = RawAnimation.begin().thenPlayAndHold("animation.banderol.wings_deploy");
    private static final RawAnimation ENGINE = RawAnimation.begin().thenLoop("animation.banderol.engine");
    public static final int WINGS_OUT = 10;
    public static final int ENGINE_START = 30;

    public BanderolEntity(EntityType<? extends BanderolEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected int dropTicks() {
        return 30;
    }

    @Override
    protected int wingsOutAt() {
        return 10;
    }

    @Override
    protected double dropDrag() {
        return 0.994;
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
        return (Item)ModItems.BANDEROL.get();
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
        controllers.add(new AnimationController(this, "engine", 0, state -> this.engineRunning() ? state.setAndContinue(ENGINE) : PlayState.STOP));
    }
}
