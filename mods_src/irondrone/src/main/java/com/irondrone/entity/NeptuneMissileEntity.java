package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;

public class NeptuneMissileEntity extends GuidedMunition {
    public static final double CRUISE = 9.0;
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(9.0, 10.5, 0.08, 30, 0.58, 14.0, 2.6, 13.0F, 12.0F, 5.0F, 0.375, 2);
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.45F, 0.45F, 0.0, 0.375, 1.85),
        new GuidedMunition.PartDef("body_front", GuidedMunition.PartKind.BODY, 0.55F, 0.55F, 0.0, 0.375, 0.95),
        new GuidedMunition.PartDef("body_middle", GuidedMunition.PartKind.BODY, 0.55F, 0.55F, 0.0, 0.375, 0.0),
        new GuidedMunition.PartDef("body_rear", GuidedMunition.PartKind.BODY, 0.55F, 0.55F, 0.0, 0.375, -0.95),
        new GuidedMunition.PartDef("tail", GuidedMunition.PartKind.BODY, 0.5F, 0.5F, 0.0, 0.375, -1.85),
        new GuidedMunition.PartDef("wing_right", GuidedMunition.PartKind.WING_RIGHT, 0.55F, 0.9F, 0.5, 0.375, -0.1),
        new GuidedMunition.PartDef("wing_left", GuidedMunition.PartKind.WING_LEFT, 0.55F, 0.9F, -0.5, 0.375, -0.1)
    );
    private static final RawAnimation FOLDED = RawAnimation.begin().thenPlayAndHold("animation.neptune_missile.wings_folded");
    private static final RawAnimation DEPLOY = RawAnimation.begin().thenPlayAndHold("animation.neptune_missile.wings_deploy");

    public NeptuneMissileEntity(EntityType<? extends NeptuneMissileEntity> type, Level level) {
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
        return (Item)ModItems.NEPTUNE_MISSILES.get();
    }

    @Override
    public boolean jetEngine() {
        return true;
    }

    @Override
    protected boolean cruiseMissile() {
        return true;
    }

    @Override
    public double exhaustBack() {
        return 2.3;
    }

    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController(this, "wings", 0, state -> state.setAndContinue(this.wingsFolded() ? FOLDED : DEPLOY)));
    }
}
