package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class Fp1Entity extends Fp2Entity {
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(2.5, 3.4, 0.05, 40, 0.45, 30.0, 1.0, 7.0F, 20.0F, 15.0F, 0.4375, 22);

    public Fp1Entity(EntityType<? extends Fp1Entity> type, Level level) {
        super(type, level);
    }

    @Override
    protected String model() {
        return "fp1";
    }

    @Override
    public GuidedMunition.Spec spec() {
        return SPEC;
    }

    @Override
    protected Item item() {
        return (Item)ModItems.FP1.get();
    }
}
