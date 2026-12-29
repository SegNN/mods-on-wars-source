package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class Geran5Entity extends Geran2Entity {
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(7.0, 8.3, 0.06, 30, 0.5, 35.0, 2.6, 8.5F, 14.0F, 10.0F, 0.5625, 22);
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.45F, 0.45F, 0.0, 0.5625, 2.35),
        new GuidedMunition.PartDef("body_front", GuidedMunition.PartKind.BODY, 0.5F, 0.45F, 0.0, 0.5625, 1.55),
        new GuidedMunition.PartDef("body_middle", GuidedMunition.PartKind.BODY, 0.5F, 0.45F, 0.0, 0.5625, 0.75),
        new GuidedMunition.PartDef("body_wing", GuidedMunition.PartKind.BODY, 0.5F, 0.45F, 0.0, 0.5625, -0.05),
        new GuidedMunition.PartDef("body_rear", GuidedMunition.PartKind.BODY, 0.5F, 0.85F, 0.0, 0.75, -0.95),
        new GuidedMunition.PartDef("engine", GuidedMunition.PartKind.BODY, 0.55F, 0.85F, 0.0, 0.75, -1.85),
        new GuidedMunition.PartDef("wing_right_inner", GuidedMunition.PartKind.WING_RIGHT, 0.7F, 0.25F, 0.6, 0.5625, 0.05),
        new GuidedMunition.PartDef("wing_right_middle", GuidedMunition.PartKind.WING_RIGHT, 0.6F, 0.25F, 1.25, 0.5625, 0.06),
        new GuidedMunition.PartDef("wing_right_outer", GuidedMunition.PartKind.WING_RIGHT, 0.45F, 0.25F, 1.75, 0.5625, 0.07),
        new GuidedMunition.PartDef("wing_left_inner", GuidedMunition.PartKind.WING_LEFT, 0.7F, 0.25F, -0.6, 0.5625, 0.05),
        new GuidedMunition.PartDef("wing_left_middle", GuidedMunition.PartKind.WING_LEFT, 0.6F, 0.25F, -1.25, 0.5625, 0.06),
        new GuidedMunition.PartDef("wing_left_outer", GuidedMunition.PartKind.WING_LEFT, 0.45F, 0.25F, -1.75, 0.5625, 0.07)
    );

    public Geran5Entity(EntityType<? extends Geran5Entity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String model() {
        return "geran5";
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
        return (Item)ModItems.GERAN5.get();
    }

    @Override
    public boolean jetEngine() {
        return true;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(3.5);
    }
}
