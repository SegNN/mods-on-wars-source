package com.irondrone.entity;

import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.Arrays;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.keyframe.event.builtin.AutoPlayingSoundKeyframeHandler;

public class OsaEntity extends SamVehicle {
    public static final int MAX_AMMO = 6;
    public static final double SEARCH_RANGE = 1800.0;
    public static final double ENGAGE_RANGE = 1500.0;
    public static final double[] WHEEL_Z = new double[]{-52.8, 5.2, 59.2};
    public static final float BUILT_LIFT = 23.0F;
    private static final double TURRET_UP = 2.4375;
    private static final double TURRET_FORWARD = 0.0;
    private static final double ARM_UP = 0.59375;
    private static final double ARM_FORWARD = -2.875;
    private static final double MOUTH_ALONG = 3.5775;
    private static final double MOUTH_OVER = 0.334375;
    private static final double[] CELL_SIDE = new double[]{1.3875, 0.975, 0.55};
    private static final double SIGHT_UP = 4.6875;
    private static final double RIDER_EYE = 1.02;
    private static final float RADAR_PARK = 90.0F;
    private static final double DRIVER_RIGHT = -0.375;
    private static final double DRIVER_UP = 1.125;
    private static final double DRIVER_FORWARD = 3.625;
    private static final Vec3 DRIVER_HIP = new Vec3(-0.375, 1.125, 3.625);
    private static final float RIDER_SCALE = 0.9F;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-1.7, 2.08125, 4.7875), new Vec3(1.7, 2.08125, 4.7875)};
    private static final GroundVehicle.SeatSpot[] SEAT_SPOTS = new GroundVehicle.SeatSpot[]{
        new GroundVehicle.SeatSpot(1, new AABB(-1.7, 1.0, 2.6, 1.7, 2.5, 4.8)), new GroundVehicle.SeatSpot(0, new AABB(-1.7, 2.4, -3.5, 1.7, 6.0, 2.2))
    };
    private static final TrackedVehicle.Chassis CHASSIS = new TrackedVehicle.Chassis(
        5.5,
        5.875,
        1.5875,
        3.75F,
        10,
        1.28125,
        Arrays.stream(WHEEL_Z).map(z -> -z / 16.0).toArray(),
        new Suspension.Contact[]{
            new Suspension.Contact(0.0, -4.4, 0.7, false), new Suspension.Contact(0.0, 0.0, 0.7, false), new Suspension.Contact(0.0, 4.4, 0.7, false)
        },
        5.6,
        0.6,
        0.3,
        0.012,
        0.05,
        2.6F,
        28.0
    );
    private static final int RAISE_TICKS = 40;
    private static final int FOLD_TICKS = 40;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.osa.idle");
    private static final RawAnimation DESTROY = RawAnimation.begin().thenPlay("animation.osa.destroy").thenLoop("animation.osa.wreck");
    private static final RawAnimation BURNING = RawAnimation.begin().thenLoop("animation.osa.wreck");
    private static final RawAnimation DEPLOY = RawAnimation.begin().thenPlayAndHold("animation.osa.deploy");
    private static final RawAnimation STOW = RawAnimation.begin().thenPlayAndHold("animation.osa.stow");
    private static final RawAnimation STOWED = RawAnimation.begin().thenLoop("animation.osa.stowed");

    public OsaEntity(EntityType<? extends OsaEntity> type, Level level) {
        super(type, level, CHASSIS);
    }

    @Override
    public byte siteKind() {
        return 28;
    }

    @Override
    public int maxAmmo() {
        return 6;
    }

    @Override
    public int maxReserve() {
        return 12;
    }

    @Override
    public double searchRange() {
        return 1800.0;
    }

    @Override
    public double engageRange() {
        return 1500.0;
    }

    @Override
    protected double minRange() {
        return 30.0;
    }

    @Override
    protected float turretRate() {
        return 6.0F;
    }

    @Override
    protected float launcherRate() {
        float p = this.launcherPitch();
        return !this.radarParked() && !(p > 23.5F) ? Math.max(0.0F, Math.min(4.0F, 23.0F - p)) : 4.0F;
    }

    private boolean radarParked() {
        return Math.abs(Mth.wrapDegrees(this.radarYaw - 90.0F)) < 1.0F;
    }

    @Override
    protected boolean radarMayTurn() {
        Player op = this.operator();
        return this.targetId() < 0 && this.launcherPitch() <= 23.5F && (op == null || -op.getXRot() <= 23.0F);
    }

    @Override
    protected float radarPark() {
        return 90.0F;
    }

    @Override
    public Vec3 sightDirection(Player op) {
        float pitch = Mth.clamp(-op.getXRot(), -5.0F, this.maxElevation());
        return Vec3.directionFromRotation(-pitch, this.getYRot() + this.turretYaw());
    }

    @Override
    protected float maxElevation() {
        return 70.0F;
    }

    @Override
    protected float minElevation() {
        return 23.0F;
    }

    @Override
    protected float aimTolerance() {
        return 8.0F;
    }

    @Override
    protected double launchPush() {
        return 0.015;
    }

    @Override
    protected int launchGap() {
        return 30;
    }

    @Override
    protected int autoReloadTicks() {
        return 200;
    }

    @Override
    protected float maxHealth() {
        return 110.0F;
    }

    @Override
    protected float blastFactor() {
        return 1.5F;
    }

    @Override
    protected float armour() {
        return 0.4F;
    }

    @Override
    public int tubes() {
        return 6;
    }

    @Override
    protected int nextTube() {
        return Math.max(0, this.ammo() - 1);
    }

    @Nullable
    @Override
    protected StrelaMissileEntity newMissile() {
        return (StrelaMissileEntity)((EntityType)ModEntities.OSA_MISSILE.get()).create(this.level());
    }

    @Override
    protected double flightTicks(double distance) {
        return StrelaMissileEntity.flightTicks(ManpadsMissileEntity.Kind.OSA.flight, distance);
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.OSA.get();
    }

    @Override
    protected Item missileItem() {
        return (Item)ModItems.OSA_MISSILE.get();
    }

    @Override
    protected String nameKey() {
        return "entity.irondrone.osa";
    }

    @Override
    public Vec3 trunnion() {
        return this.onTurret(2.4375, 0.0, 0.0, 0.59375, -2.875);
    }

    @Override
    public Vec3 tubeExit(int tube) {
        int k = Mth.clamp(tube, 0, 5);
        double side = (k % 2 == 0 ? -1 : 1) * CELL_SIDE[k / 2];
        double e = this.launcherPitch() * (float) (Math.PI / 180.0);
        double c = Math.cos(e);
        double s = Math.sin(e);
        return this.onTurret(2.4375, 0.0, side, 0.59375 + 0.334375 * c + 3.5775 * s, -2.875 + 3.5775 * c - 0.334375 * s);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return passenger == this.driver() ? this.onHull(-0.375, 1.125, 3.625) : this.onHull(0.0, 3.6675, 0.0);
    }

    @Nullable
    @Override
    public GroundVehicle.SeenSeat seenSeat(Entity rider) {
        return rider != this.driver() && (this.driver() != null || rider != this.operator()) ? null : new GroundVehicle.SeenSeat(DRIVER_HIP, 0.0F, 0.9F);
    }

    @Override
    protected GroundVehicle.SeatSpot[] seatSpots() {
        return SEAT_SPOTS;
    }

    @Override
    public Vec3[] headlamps() {
        return HEADLAMPS;
    }

    @Override
    protected int raiseTicks() {
        return 40;
    }

    @Override
    protected int foldTicks() {
        return 40;
    }

    @Override
    protected float radarRate() {
        return 15.0F;
    }

    @Override
    protected float restElevation() {
        return 23.0F;
    }

    @Override
    protected boolean readyToFold() {
        return super.readyToFold() && Math.abs(this.launcherPitch() - 23.0F) < 0.5F;
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(CamoNet.controller(this, "osa"));
        controllers.add(
            new AnimationController(this, "main", 0, state -> state.setAndContinue(this.isWreck() ? (this.wreckAge() < 60L ? DESTROY : BURNING) : IDLE))
        );
        controllers.add(new AnimationController(this, "mast", 0, state -> {
            if (this.isWreck()) {
                return PlayState.STOP;
            } else {
                return switch (this.stage()) {
                    case DOWN -> state.setAndContinue(STOWED);
                    case RAISING -> state.setAndContinue(DEPLOY);
                    case UP, RETURNING -> this.raisedByAnimation() ? state.setAndContinue(DEPLOY) : PlayState.STOP;
                    case FOLDING -> state.setAndContinue(STOW);
                };
            }
        }).setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler()));
    }

    @Override
    protected void launchSound(Vec3 exit) {
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(), null, exit.x, exit.y, exit.z, 400.0, DistantSoundPayload.torLaunch(exit.x, exit.y, exit.z), new CustomPacketPayload[0]
        );
    }
}
