package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;

public class TaurusEntity extends GuidedMunition {
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(10.0, 12.0, 0.08, 24, 0.6, 18.0, 2.6, 15.0F, 14.0F, 6.0F, 0.59375, 2);
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.9F, 0.6F, 0.0, 0.4375, 2.1),
        new GuidedMunition.PartDef("body_front", GuidedMunition.PartKind.BODY, 1.2F, 0.75F, 0.0, 0.59375, 1.25),
        new GuidedMunition.PartDef("body_middle", GuidedMunition.PartKind.BODY, 1.2F, 0.9F, 0.0, 0.64375, 0.0),
        new GuidedMunition.PartDef("body_rear", GuidedMunition.PartKind.BODY, 1.2F, 0.75F, 0.0, 0.59375, -1.25),
        new GuidedMunition.PartDef("tail", GuidedMunition.PartKind.BODY, 1.0F, 0.7F, 0.0, 0.59375, -2.4),
        new GuidedMunition.PartDef("wing_right", GuidedMunition.PartKind.WING_RIGHT, 0.8F, 0.25F, 0.72, 1.0125, -1.01),
        new GuidedMunition.PartDef("wing_left", GuidedMunition.PartKind.WING_LEFT, 0.8F, 0.25F, -0.72, 1.0125, -1.01)
    );
    private static final RawAnimation FOLDED = RawAnimation.begin().thenPlayAndHold("animation.taurus.wings_folded");
    private static final RawAnimation DEPLOY = RawAnimation.begin().thenPlayAndHold("animation.taurus.wings_deploy");
    public static final int WINGS_OUT = 16;
    public static final int ENGINE_START = 44;
    public static final int BORE = 4;

    public TaurusEntity(EntityType<? extends TaurusEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected int penetration() {
        return 4;
    }

    @Override
    public double pylonBack() {
        return 0.571875;
    }

    @Override
    protected int dropTicks() {
        return 44;
    }

    @Override
    protected int wingsOutAt() {
        return 16;
    }

    @Override
    protected double dropDrag() {
        return 0.997;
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
        return (Item)ModItems.TAURUS.get();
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
    }
}
