package com.irondrone.entity;

import com.irondrone.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class Mig29Entity extends Su25Entity {
    private static final Su24mEntity.PartBox[] BOXES = new Su24mEntity.PartBox[]{
        new Su24mEntity.PartBox(new Vec3(-5.688, 1.688, -3.125), 0.125F, 0.375F, 0.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-5.0, 1.75, -3.0), 1.25F, 0.25F, 1.0F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-5.0, 1.75, -1.875), 1.25F, 0.25F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-4.5, 1.75, -1.125), 0.25F, 0.25F, 0.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.75, 1.625, -2.875), 1.25F, 0.5F, 0.75F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.75, 1.562, -1.875), 1.25F, 0.625F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.75, 1.562, -0.625), 1.25F, 0.625F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.188, 1.75, 0.125), 0.125F, 0.25F, 0.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.5, 1.812, -2.75), 1.25F, 0.375F, 0.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.5, 1.625, -1.875), 1.25F, 0.75F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.5, 1.625, -0.625), 1.25F, 0.75F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.5, 1.75, 0.625), 1.25F, 0.5F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.938, 1.938, 1.312), 0.125F, 0.125F, 0.125F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.625, 1.875, -2.625), 0.5F, 0.25F, 0.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.562, 1.875, -1.875), 0.625F, 0.25F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.562, 1.875, -0.625), 0.625F, 0.25F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.562, 1.875, 0.625), 0.625F, 0.25F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.438, 1.875, 1.5), 0.875F, 0.25F, 0.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.562, 1.688, -6.688), 0.875F, 0.375F, 0.875F),
        new Su24mEntity.PartBox(new Vec3(-3.5, 1.688, -5.75), 0.75F, 0.375F, 1.0F),
        new Su24mEntity.PartBox(new Vec3(-2.75, 1.75, -6.438), 0.75F, 0.25F, 0.375F),
        new Su24mEntity.PartBox(new Vec3(-2.5, 1.75, -5.625), 1.25F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.938, 4.438, -5.25), 0.125F, 0.625F, 0.5F),
        new Su24mEntity.PartBox(new Vec3(-2.438, 1.75, -4.375), 1.125F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.938, 4.438, -4.75), 0.125F, 0.625F, 0.5F),
        new Su24mEntity.PartBox(new Vec3(-1.938, 1.75, -3.688), 0.125F, 0.25F, 0.125F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.938, -5.5), 1.25F, 3.625F, 1.0F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.938, -4.375), 1.25F, 3.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 2.188, -3.125), 1.25F, 2.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 1.625, -1.875), 1.25F, 1.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 1.5, -0.625), 1.25F, 1.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.062, 1.5, 0.625), 0.875F, 1.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.125, 1.438, 1.875), 1.0F, 1.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.062, 1.688, 3.125), 0.875F, 1.125F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-0.875, 1.875, 4.375), 0.5F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-0.75, 1.875, 5.438), 0.25F, 0.25F, 0.875F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.625, -5.25), 1.25F, 0.75F, 0.5F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.625, -4.375), 1.25F, 1.0F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.562, -3.125), 1.25F, 1.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.625, -1.875), 1.25F, 1.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.688, -0.625), 1.25F, 1.875F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.812, 0.625), 1.25F, 2.125F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.875, 1.875), 1.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.25, 3.125), 1.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.312, 4.375), 1.25F, 1.875F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.0, 5.625), 1.25F, 1.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.062, 6.875), 1.25F, 1.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.938, 8.125), 0.75F, 0.875F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.75, 9.375), 0.5F, 0.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.688, 10.125), 0.25F, 0.125F, 0.25F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.938, -5.5), 1.25F, 3.625F, 1.0F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.938, -4.375), 1.25F, 3.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.25, 2.188, -3.125), 1.25F, 2.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.25, 1.625, -1.875), 1.25F, 1.75F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.25, 1.5, -0.625), 1.25F, 1.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.062, 1.5, 0.625), 0.875F, 1.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.125, 1.438, 1.875), 1.0F, 1.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.062, 1.688, 3.125), 0.875F, 1.125F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.875, 1.875, 4.375), 0.5F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.75, 1.875, 5.438), 0.25F, 0.25F, 0.875F),
        new Su24mEntity.PartBox(new Vec3(2.75, 1.75, -6.438), 0.75F, 0.25F, 0.375F),
        new Su24mEntity.PartBox(new Vec3(2.5, 1.75, -5.625), 1.25F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.938, 4.438, -5.25), 0.125F, 0.625F, 0.5F),
        new Su24mEntity.PartBox(new Vec3(2.438, 1.75, -4.375), 1.125F, 0.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.938, 4.438, -4.75), 0.125F, 0.625F, 0.5F),
        new Su24mEntity.PartBox(new Vec3(1.938, 1.75, -3.688), 0.125F, 0.25F, 0.125F),
        new Su24mEntity.PartBox(new Vec3(3.562, 1.688, -6.688), 0.875F, 0.375F, 0.875F),
        new Su24mEntity.PartBox(new Vec3(3.5, 1.688, -5.75), 0.75F, 0.375F, 1.0F),
        new Su24mEntity.PartBox(new Vec3(1.625, 1.875, -2.625), 0.5F, 0.25F, 0.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(1.562, 1.875, -1.875), 0.625F, 0.25F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(1.562, 1.875, -0.625), 0.625F, 0.25F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(1.562, 1.875, 0.625), 0.625F, 0.25F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(1.438, 1.875, 1.5), 0.875F, 0.25F, 0.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.5, 1.812, -2.75), 1.25F, 0.375F, 0.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.5, 1.625, -1.875), 1.25F, 0.75F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.5, 1.625, -0.625), 1.25F, 0.75F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.5, 1.75, 0.625), 1.25F, 0.5F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(1.938, 1.938, 1.312), 0.125F, 0.125F, 0.125F, true, 1),
        new Su24mEntity.PartBox(new Vec3(3.75, 1.625, -2.875), 1.25F, 0.5F, 0.75F, true, 1),
        new Su24mEntity.PartBox(new Vec3(3.75, 1.562, -1.875), 1.25F, 0.625F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(3.75, 1.562, -0.625), 1.25F, 0.625F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(3.188, 1.75, 0.125), 0.125F, 0.25F, 0.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.0, 1.75, -3.0), 1.25F, 0.25F, 1.0F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.0, 1.75, -1.875), 1.25F, 0.25F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(4.5, 1.75, -1.125), 0.25F, 0.25F, 0.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(5.688, 1.688, -3.125), 0.125F, 0.375F, 0.25F, true, 1)
    };
    public static final Su24mEntity.Airframe FRAME = new Su24mEntity.Airframe(
        "mig29",
        1.875,
        5.375,
        0.78125,
        1.625,
        new Vec3[]{new Vec3(0.0, 2.88125, 4.6875)},
        new Vec3[]{new Vec3(0.0, 1.96875, 4.6875)},
        new Vec3[]{new Vec3(2.5, 1.40625, -0.9375), new Vec3(-2.5, 1.40625, -0.9375), new Vec3(3.375, 1.40625, -1.4375), new Vec3(-3.375, 1.40625, -1.4375)},
        3.3,
        4.5,
        0.9F,
        1.4,
        1.65,
        2.35,
        0.475,
        3.6,
        72.0F,
        8.0F,
        3.3F,
        4.3F,
        85.0F,
        5.0F,
        false,
        false,
        false,
        new String[]{"stab_l", "stab_r"},
        BOXES
    );
    private static final Su25Entity.Weapon[] WEAPONS = new Su25Entity.Weapon[]{Su25Entity.Weapon.GUN, Su25Entity.Weapon.R73, Su25Entity.Weapon.R27};
    private static final double[][] FEET = new double[][]{{40.0, 22.5, 15.0}, {54.0, 22.5, 23.0}, {68.0, 23.5, 31.5}};
    private static final Su25Entity.Gun GSH301 = new Su25Entity.Gun(new Vec3(-0.515625, 1.84375, 4.3125), 150, 1, 56.0, 800.0, 0.3F, 22.0F, 14.0F);
    private static final int[] R27_FIRST = new int[]{0, 1, 2, 3, 4, 5};
    private static final int[] R73_FIRST = new int[]{4, 5, 2, 3, 0, 1};

    public Mig29Entity(EntityType<? extends Mig29Entity> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && !this.isRemoved()) {
            F16Entity.radarTick(this);
        }
    }

    @Override
    public Su25Entity.Weapon[] weapons() {
        return WEAPONS;
    }

    @Override
    public Su25Entity.Gun gun() {
        return GSH301;
    }

    @Override
    protected double[][] feet() {
        return FEET;
    }

    @Override
    protected boolean accepts(Su25Entity.Store store) {
        return store == Su25Entity.Store.R73 || store == Su25Entity.Store.R27;
    }

    @Override
    protected int free(Su25Entity.Store store) {
        for (int i : store == Su25Entity.Store.R27 ? R27_FIRST : R73_FIRST) {
            if (this.store(i) == Su25Entity.Store.NONE) {
                return i;
            }
        }

        return -1;
    }

    @Override
    public Su24mEntity.Airframe airframe() {
        return FRAME;
    }

    @Override
    protected Item item() {
        return (Item)ModItems.MIG29.get();
    }
}
