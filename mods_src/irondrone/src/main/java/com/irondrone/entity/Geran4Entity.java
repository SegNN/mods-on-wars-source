package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class Geran4Entity extends Geran2Entity {
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(4.8, 7.5, 0.07, 30, 0.5, 30.0, 2.2, 7.0F, 11.0F, 8.0F, 0.5625, 22);
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.45F, 0.45F, 0.0, 0.5625, 1.3),
        new GuidedMunition.PartDef("body_front", GuidedMunition.PartKind.BODY, 0.5F, 0.45F, 0.0, 0.5625, 0.6),
        new GuidedMunition.PartDef("body_rear", GuidedMunition.PartKind.BODY, 0.5F, 0.55F, 0.0, 0.6125, -0.4),
        new GuidedMunition.PartDef("engine", GuidedMunition.PartKind.BODY, 0.5F, 0.4F, 0.0, 0.5625, -1.4),
        new GuidedMunition.PartDef("wing_right", GuidedMunition.PartKind.WING_RIGHT, 0.95F, 0.35F, 0.82, 0.40625, -0.4),
        new GuidedMunition.PartDef("wing_left", GuidedMunition.PartKind.WING_LEFT, 0.95F, 0.35F, -0.82, 0.40625, -0.4)
    );

    public Geran4Entity(EntityType<? extends Geran4Entity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String model() {
        return "geran4";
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
        return (Item)ModItems.GERAN4.get();
    }

    @Override
    public boolean jetEngine() {
        return true;
    }
}
