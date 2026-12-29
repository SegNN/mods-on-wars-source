package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class HornetEntity extends PilotedMunition {
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(1.55, 3.4, 0.08, 30, 0.35, 30.0, 1.2, 2.5F, 6.0F, 5.0F, 0.46875, 22);
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.3F, 0.3F, 0.0, 0.46875, 0.52),
        new GuidedMunition.PartDef("body", GuidedMunition.PartKind.BODY, 0.3F, 0.3F, 0.0, 0.4875, 0.06),
        new GuidedMunition.PartDef("tail", GuidedMunition.PartKind.BODY, 0.35F, 0.35F, 0.0, 0.55, -0.4),
        new GuidedMunition.PartDef("wing_right_inner", GuidedMunition.PartKind.WING_RIGHT, 0.4F, 0.15F, 0.3, 0.575, 0.05),
        new GuidedMunition.PartDef("wing_right_outer", GuidedMunition.PartKind.WING_RIGHT, 0.5F, 0.15F, 0.8, 0.5875, 0.06),
        new GuidedMunition.PartDef("wing_left_inner", GuidedMunition.PartKind.WING_LEFT, 0.4F, 0.15F, -0.3, 0.575, 0.05),
        new GuidedMunition.PartDef("wing_left_outer", GuidedMunition.PartKind.WING_LEFT, 0.5F, 0.15F, -0.8, 0.5875, 0.06)
    );
    private static final float AGAINST_HULL = 24.0F;

    public HornetEntity(EntityType<? extends HornetEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected float directHit() {
        return 24.0F;
    }

    @Override
    protected String model() {
        return "hornet";
    }

    @Override
    protected boolean autonomous() {
        return false;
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
        return (Item)ModItems.HORNET.get();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(1.2);
    }
}
