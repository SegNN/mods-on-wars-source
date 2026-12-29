package com.irondrone.entity;

import com.irondrone.network.F16RadarPayload;
import com.irondrone.network.Nearest;
import com.irondrone.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public class F16Entity extends Su25Entity {
    private static final Su24mEntity.PartBox[] BOXES = new Su24mEntity.PartBox[]{
        new Su24mEntity.PartBox(new Vec3(-4.625, 1.812, -2.625), 0.25F, 0.375F, 0.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-4.562, 1.812, -1.875), 0.375F, 0.375F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-4.562, 1.812, -0.625), 0.375F, 0.375F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.75, 1.688, -1.875), 1.25F, 0.625F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-3.75, 1.688, -0.625), 1.25F, 0.625F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.5, 1.625, -1.875), 1.25F, 0.75F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.5, 1.625, -0.625), 1.25F, 0.75F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.5, 1.625, 0.5), 1.25F, 0.75F, 1.0F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.438, 1.625, -1.875), 0.875F, 0.75F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.438, 1.625, -0.625), 0.875F, 0.75F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.312, 1.625, 0.625), 1.125F, 0.75F, 1.25F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-1.125, 1.812, 1.5), 0.75F, 0.375F, 0.5F, true, -1),
        new Su24mEntity.PartBox(new Vec3(-2.375, 1.562, -5.562), 1.0F, 0.375F, 1.125F),
        new Su24mEntity.PartBox(new Vec3(-2.25, 1.562, -4.688), 0.75F, 0.375F, 0.625F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 1.812, -5.562), 1.25F, 0.625F, 1.125F),
        new Su24mEntity.PartBox(new Vec3(-1.25, 1.812, -4.375), 1.25F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-0.938, 1.812, -3.125), 0.625F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-0.875, 1.812, -1.875), 0.5F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-0.875, 1.812, -0.625), 0.5F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-0.875, 1.812, 0.625), 0.5F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-1.0, 1.812, 1.875), 0.75F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-0.875, 1.812, 3.125), 0.5F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(-0.75, 1.938, 4.375), 0.25F, 0.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 4.812, -6.438), 0.25F, 0.875F, 0.375F),
        new Su24mEntity.PartBox(new Vec3(0.0, 3.25, -5.625), 1.25F, 4.0F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.938, -4.375), 1.25F, 3.875F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.125, -3.125), 1.25F, 3.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.75, -1.875), 1.25F, 2.5F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.938, -0.625), 1.25F, 2.125F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.938, 0.625), 1.25F, 2.125F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.812, 1.875), 1.25F, 2.375F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 2.0, 3.125), 1.25F, 2.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.875, 4.375), 1.25F, 1.25F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.938, 5.625), 1.25F, 1.125F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.938, 6.875), 1.0F, 0.875F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.0, 1.688, 8.0), 0.5F, 0.375F, 1.0F),
        new Su24mEntity.PartBox(new Vec3(1.25, 1.812, -5.562), 1.25F, 0.625F, 1.125F),
        new Su24mEntity.PartBox(new Vec3(1.25, 1.812, -4.375), 1.25F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.938, 1.812, -3.125), 0.625F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.875, 1.812, -1.875), 0.5F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.875, 1.812, -0.625), 0.5F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.875, 1.812, 0.625), 0.5F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(1.0, 1.812, 1.875), 0.75F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.875, 1.812, 3.125), 0.5F, 0.625F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(0.75, 1.812, 4.375), 0.25F, 0.125F, 1.25F),
        new Su24mEntity.PartBox(new Vec3(2.375, 1.562, -5.562), 1.0F, 0.375F, 1.125F),
        new Su24mEntity.PartBox(new Vec3(2.25, 1.562, -4.688), 0.75F, 0.375F, 0.625F),
        new Su24mEntity.PartBox(new Vec3(1.438, 1.625, -1.875), 0.875F, 0.75F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(1.438, 1.625, -0.625), 0.875F, 0.75F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(1.312, 1.625, 0.625), 1.125F, 0.75F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(1.125, 1.812, 1.5), 0.75F, 0.375F, 0.5F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.5, 1.625, -1.875), 1.25F, 0.75F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.5, 1.625, -0.625), 1.25F, 0.75F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(2.5, 1.625, 0.5), 1.25F, 0.75F, 1.0F, true, 1),
        new Su24mEntity.PartBox(new Vec3(3.75, 1.688, -1.875), 1.25F, 0.625F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(3.75, 1.688, -0.625), 1.25F, 0.625F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(4.625, 1.812, -2.625), 0.25F, 0.375F, 0.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(4.562, 1.812, -1.875), 0.375F, 0.375F, 1.25F, true, 1),
        new Su24mEntity.PartBox(new Vec3(4.562, 1.812, -0.625), 0.375F, 0.375F, 1.25F, true, 1)
    };
    public static final Su24mEntity.Airframe FRAME = new Su24mEntity.Airframe(
        "f16",
        1.84375,
        6.0625,
        0.0,
        1.84375,
        new Vec3[]{new Vec3(0.0, 2.725, 3.875)},
        new Vec3[]{new Vec3(0.0, 1.8125, 3.875)},
        new Vec3[]{
            new Vec3(1.875, 1.375, -0.59375), new Vec3(-1.875, 1.375, -0.59375), new Vec3(2.8125, 1.375, -1.103125), new Vec3(-2.8125, 1.375, -1.103125)
        },
        3.3,
        4.3,
        0.9F,
        1.35,
        1.6,
        2.3,
        0.75,
        3.9375,
        72.0F,
        9.0F,
        3.2F,
        4.2F,
        80.0F,
        5.0F,
        false,
        false,
        false,
        new String[]{"stab_l", "stab_r"},
        BOXES
    );
    private static final Su25Entity.Weapon[] WEAPONS = new Su25Entity.Weapon[]{
        Su25Entity.Weapon.GUN, Su25Entity.Weapon.AIM9, Su25Entity.Weapon.AIM120, Su25Entity.Weapon.MK82
    };
    private static final double[][] FEET = new double[][]{{30.0, 22.0, 9.52}, {45.0, 22.0, 17.65}, {60.0, 24.0, 23.29}, {76.5, 29.0, 21.0}};
    private static final Su25Entity.Gun M61 = new Su25Entity.Gun(new Vec3(-0.59375, 1.96875, 3.75), 511, 2, 62.0, 700.0, 0.4F, 9.0F, 8.0F);
    private static final int[] MISSILES = new int[]{6, 7, 4, 5, 2, 3, 0, 1};
    private static final int[] BOMBS = new int[]{0, 1, 2, 3, 4, 5};
    public static final double RADAR_RANGE = 1200.0;
    private static final double RADAR_SCAN = Math.cos(Math.toRadians(60.0));
    public static final int RADAR_EVERY = 4;

    public F16Entity(EntityType<? extends F16Entity> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && !this.isRemoved()) {
            radarTick(this);
        }
    }

    static void radarTick(Su24mEntity self) {
        if (self.tickCount % 4 == 0 && self.pilot() instanceof ServerPlayer player && self.flying() && !self.isWreck() && !self.doomed()) {
            Vec3 from = self.position().add(0.0, self.airframe().centerY(), 0.0);
            Vec3 nose = Vec3.directionFromRotation(self.getXRot(), self.getYRot());
            List<F16RadarPayload.Blip> blips = new ArrayList<>();

            for (GuidedMunition m : GuidedMunition.airborne(self.level())) {
                see(blips, m, from, nose, m.getDeltaMovement(), false);
            }

            for (Su24mEntity jet : List.copyOf(LOADED)) {
                if (jet != self && jet.level() == self.level() && jet.targetable()) {
                    see(blips, jet, from, nose, jet.motion(), true);
                }
            }

            PacketDistributor.sendToPlayer(
                player, new F16RadarPayload(Nearest.cut(blips, 256, player, F16RadarPayload.Blip::x, F16RadarPayload.Blip::z)), new CustomPacketPayload[0]
            );
        }
    }

    private static void see(List<F16RadarPayload.Blip> blips, Entity e, Vec3 from, Vec3 nose, Vec3 motion, boolean jet) {
        Vec3 at = e.getBoundingBox().getCenter();
        Vec3 to = at.subtract(from);
        double far = to.length();
        if (!(far < 20.0) && !(far > 1200.0 * Signature.of(e).visibility(true)) && !(to.dot(nose) / far < RADAR_SCAN)) {
            blips.add(new F16RadarPayload.Blip(e.getId(), (float)at.x, (float)at.y, (float)at.z, (float)motion.x, (float)motion.y, (float)motion.z, jet));
        }
    }

    @Override
    public Su25Entity.Weapon[] weapons() {
        return WEAPONS;
    }

    @Override
    public Su25Entity.Gun gun() {
        return M61;
    }

    @Override
    protected double[][] feet() {
        return FEET;
    }

    @Override
    protected boolean accepts(Su25Entity.Store store) {
        return store == Su25Entity.Store.AIM9 || store == Su25Entity.Store.AIM120 || store == Su25Entity.Store.MK82;
    }

    @Override
    protected int free(Su25Entity.Store store) {
        for (int i : store == Su25Entity.Store.MK82 ? BOMBS : MISSILES) {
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
        return (Item)ModItems.F16.get();
    }
}
