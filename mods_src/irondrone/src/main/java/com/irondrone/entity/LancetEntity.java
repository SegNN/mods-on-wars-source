package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class LancetEntity extends PilotedMunition {
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(1.55, 4.2, 0.1, 25, 0.35, 30.0, 1.3, 2.5F, 6.0F, 5.0F, 0.65, 22);
    private static final float SHAPED_CHARGE = 48.0F;
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.25F, 0.25F, 0.0, 0.65, 0.62),
        new GuidedMunition.PartDef("body", GuidedMunition.PartKind.BODY, 0.25F, 0.25F, 0.0, 0.65, 0.12),
        new GuidedMunition.PartDef("tail", GuidedMunition.PartKind.BODY, 0.7F, 0.75F, 0.0, 0.65, -0.5),
        new GuidedMunition.PartDef("wing_right", GuidedMunition.PartKind.WING_RIGHT, 0.4F, 0.7F, 0.2, 0.65, 0.33),
        new GuidedMunition.PartDef("wing_left", GuidedMunition.PartKind.WING_LEFT, 0.4F, 0.7F, -0.2, 0.65, 0.33)
    );

    public LancetEntity(EntityType<? extends LancetEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String model() {
        return "lancet";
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
        return (Item)ModItems.LANCET.get();
    }

    @Override
    protected float directHit() {
        return 48.0F;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(1.0);
    }
}
