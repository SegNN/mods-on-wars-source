package com.irondrone.entity;

import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class NeptuneEntity extends HimarsEntity {
    private static final HimarsEntity.Pod NEPTUNE_POD = new HimarsEntity.Pod(
        25.0, -64.0, 0.0, 25.0, 69.0, new double[]{-8.0, 8.0, -8.0, 8.0}, new double[]{9.0, 9.0, 24.0, 24.0}, 30.0F
    );
    private static final double MIN = 800.0;
    private static final double MAX = 24000.0;
    private static final double CEP = 4.0;
    private static final double LEAVES = 1.5;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-1.21875, 2.03125, 4.96875), new Vec3(1.21875, 2.03125, 4.96875)};
    private static final Vec3[] TAILLAMPS = new Vec3[]{new Vec3(-0.984375, 1.078125, -4.2875), new Vec3(0.984375, 1.078125, -4.2875)};

    public NeptuneEntity(EntityType<? extends NeptuneEntity> type, Level level) {
        super(type, level, ArmyTruckEntity.Kind.NEPTUNE, NEPTUNE_POD);
    }

    @Nullable
    @Override
    public Item podItem(HimarsEntity.Ammo ammo) {
        return ammo == HimarsEntity.Ammo.NEPTUNE ? (Item)ModItems.NEPTUNE_MISSILES.get() : null;
    }

    @Override
    protected boolean takes(HimarsEntity.Ammo ammo) {
        return ammo == HimarsEntity.Ammo.NEPTUNE;
    }

    @Override
    public byte siteKind() {
        return 25;
    }

    @Override
    protected int deployTicks() {
        return 60;
    }

    @Override
    protected double launchPush() {
        return 0.07;
    }

    @Override
    protected int salvoGap() {
        return 50 + this.random.nextInt(30);
    }

    @Override
    protected boolean traverses() {
        return false;
    }

    @Override
    public double minRange() {
        return 800.0;
    }

    @Override
    public double maxRange() {
        return 24000.0;
    }

    @Override
    public double[] spread(double far) {
        return new double[]{8.0, 8.0};
    }

    @Override
    protected Vec3 fall(Vec3 target) {
        double sigma = 3.397316120264991;
        return target.add(Mth.clamp(this.random.nextGaussian(), -3.0, 3.0) * sigma, 0.0, Mth.clamp(this.random.nextGaussian(), -3.0, 3.0) * sigma);
    }

    @Override
    public double flightSeconds(double far) {
        return far / 180.0 + 4.0;
    }

    @Override
    protected void launchRocket(int tube, Vec3 target) {
        if (this.level() instanceof ServerLevel server) {
            NeptuneMissileEntity missile = (NeptuneMissileEntity)((EntityType)ModEntities.NEPTUNE_MISSILE.get()).create(server);
            if (missile != null) {
                Vec3 dir = this.tubeDirection(this.launcherYaw());
                Vec3 from = this.mouth(tube, this.launcherYaw()).add(dir.scale(1.5));
                float yaw = (float)(Mth.atan2(-dir.x, dir.z) * 180.0F / (float)Math.PI);
                float pitch = (float)(-Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * 180.0F / (float)Math.PI);
                missile.moveTo(from.x, from.y - missile.spec().centerY(), from.z, yaw, pitch);
                if (server.addFreshEntity(missile)) {
                    int x = Mth.floor(target.x);
                    int z = Mth.floor(target.z);
                    double ground = MunitionChunkLoader.loaded(server, BlockPos.containing(target.x, 0.0, target.z))
                        ? server.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z)
                        : this.getY();
                    missile.launch(List.of(), new Vec3(target.x, ground, target.z), missile.spec().cruiseHeight(), this.orderer());
                }
            }
        }
    }

    @Override
    protected float cookOff(int left) {
        return 6 + 2 * left;
    }

    @Override
    public Vec3[] headlamps() {
        return HEADLAMPS;
    }

    @Override
    public Vec3[] taillamps() {
        return TAILLAMPS;
    }

    @Override
    public Vec3 exhaust() {
        return new Vec3(-1.03125, 1.375, 2.4375);
    }

    @Override
    protected double cullTop() {
        return Math.max(super.cullTop(), 7.5);
    }
}
