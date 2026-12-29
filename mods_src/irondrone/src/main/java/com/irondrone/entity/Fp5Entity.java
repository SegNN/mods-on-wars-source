package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class Fp5Entity extends Geran2Entity {
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(8.0, 9.6, 0.06, 30, 0.5, 20.0, 2.6, 18.0F, 18.0F, 9.0F, 1.0, 22);
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.7F, 0.7F, 0.0, 1.0, 5.6),
        new GuidedMunition.PartDef("body_1", GuidedMunition.PartKind.BODY, 0.95F, 0.95F, 0.0, 1.0, 4.3),
        new GuidedMunition.PartDef("body_2", GuidedMunition.PartKind.BODY, 0.95F, 0.95F, 0.0, 1.0, 3.0),
        new GuidedMunition.PartDef("body_3", GuidedMunition.PartKind.BODY, 0.95F, 0.95F, 0.0, 1.0, 1.7),
        new GuidedMunition.PartDef("body_wing", GuidedMunition.PartKind.BODY, 0.95F, 0.95F, 0.0, 1.0, 0.4),
        new GuidedMunition.PartDef("body_4", GuidedMunition.PartKind.BODY, 0.95F, 0.95F, 0.0, 1.0, -0.9),
        new GuidedMunition.PartDef("body_5", GuidedMunition.PartKind.BODY, 0.95F, 0.95F, 0.0, 1.0, -2.2),
        new GuidedMunition.PartDef("body_6", GuidedMunition.PartKind.BODY, 0.9F, 0.9F, 0.0, 1.0, -3.5),
        new GuidedMunition.PartDef("tail", GuidedMunition.PartKind.BODY, 0.95F, 0.95F, 0.0, 1.0, -4.8),
        new GuidedMunition.PartDef("tail_end", GuidedMunition.PartKind.BODY, 0.8F, 0.8F, 0.0, 1.0, -5.9),
        new GuidedMunition.PartDef("engine", GuidedMunition.PartKind.BODY, 0.85F, 0.85F, 0.0, 1.9375, -2.4),
        new GuidedMunition.PartDef("engine_rear", GuidedMunition.PartKind.BODY, 0.65F, 0.65F, 0.0, 1.9375, -4.4),
        new GuidedMunition.PartDef("wing_right_inner", GuidedMunition.PartKind.WING_RIGHT, 0.7F, 0.25F, 0.9, 0.95, 0.1),
        new GuidedMunition.PartDef("wing_right_middle", GuidedMunition.PartKind.WING_RIGHT, 0.7F, 0.25F, 1.6, 0.95, 0.1),
        new GuidedMunition.PartDef("wing_right_outer", GuidedMunition.PartKind.WING_RIGHT, 0.6F, 0.25F, 2.3, 0.95, 0.1),
        new GuidedMunition.PartDef("wing_right_tip", GuidedMunition.PartKind.WING_RIGHT, 0.5F, 0.25F, 2.85, 0.95, 0.1),
        new GuidedMunition.PartDef("wing_left_inner", GuidedMunition.PartKind.WING_LEFT, 0.7F, 0.25F, -0.9, 0.95, 0.1),
        new GuidedMunition.PartDef("wing_left_middle", GuidedMunition.PartKind.WING_LEFT, 0.7F, 0.25F, -1.6, 0.95, 0.1),
        new GuidedMunition.PartDef("wing_left_outer", GuidedMunition.PartKind.WING_LEFT, 0.6F, 0.25F, -2.3, 0.95, 0.1),
        new GuidedMunition.PartDef("wing_left_tip", GuidedMunition.PartKind.WING_LEFT, 0.5F, 0.25F, -2.85, 0.95, 0.1)
    );

    public Fp5Entity(EntityType<? extends Fp5Entity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String model() {
        return "fp5";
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
        return (Item)ModItems.FP5.get();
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
        return 5.4;
    }

    @Override
    public double exhaustUp() {
        return 0.9375;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(7.5);
    }
}
