package com.irondrone.entity;

import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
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

public class PantsirSaEntity extends SamVehicle implements Trailer.Carrier {
    public static final int MAX_AMMO = 18;
    public static final double SEARCH_RANGE = 2400.0;
    public static final double ENGAGE_RANGE = 1600.0;
    public static final double[] WHEEL_Z = TorM2dtEntity.WHEEL_Z;
    private static final double TURRET_UP = 2.4375;
    private static final double TURRET_FORWARD = -8.375;
    private static final double ARM_UP = 0.5625;
    private static final double[] TUBE_OUT = new double[]{12.3, 17.0, 21.7};
    private static final double[] TUBE_OVER = new double[]{-3.9, 0.7, 5.3};
    private static final double MOUTH_ALONG = 2.975;
    private static final double SIGHT_UP = 4.125;
    private static final double RIDER_EYE = 1.02;
    private static final double DRIVER_RIGHT = -0.6875;
    private static final double DRIVER_UP = 1.55;
    private static final double DRIVER_FORWARD = 3.25;
    private static final Vec3[] HEADLAMPS = new Vec3[]{new Vec3(-0.9125, 1.625, 4.4875), new Vec3(0.9125, 1.625, 4.4875)};
    private static final GroundVehicle.SeatSpot[] SEAT_SPOTS = new GroundVehicle.SeatSpot[]{
        new GroundVehicle.SeatSpot(1, new AABB(-1.6, 1.0, -3.8, 1.6, 3.2, 4.6)), new GroundVehicle.SeatSpot(0, new AABB(-6.0, 0.5, -12.0, 6.0, 4.4, -3.8))
    };
    private final Trailer trailer = new Trailer(this, 4.25, 4.15625, 38.0F);
    private static final int RAISE_TICKS = 64;
    private static final int FOLD_TICKS = 64;
    private static final float LAUNCHER_REST = 20.0F;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.pantsir_sa.idle");
    private static final RawAnimation DESTROY = RawAnimation.begin().thenPlay("animation.pantsir_sa.destroy").thenLoop("animation.pantsir_sa.wreck");
    private static final RawAnimation BURNING = RawAnimation.begin().thenLoop("animation.pantsir_sa.wreck");
    private static final RawAnimation DEPLOY = RawAnimation.begin().thenPlayAndHold("animation.pantsir_sa.deploy");
    private static final RawAnimation STOW = RawAnimation.begin().thenPlayAndHold("animation.pantsir_sa.stow");
    private static final RawAnimation DEPLOYED = RawAnimation.begin().thenLoop("animation.pantsir_sa.deployed");

    public PantsirSaEntity(EntityType<? extends PantsirSaEntity> type, Level level) {
        super(type, level, TorM2dtEntity.chassis(4.3), 8);
    }

    @Override
    public Trailer trailer() {
        return this.trailer;
    }

    @Override
    public void tick() {
        super.tick();
        this.trailer.tick();
    }

    @Override
    protected Vec3 onTurret(double pivotUp, double pivotForward, double right, double up, double forward) {
        return this.trailer == null
            ? super.onTurret(pivotUp, pivotForward, right, up, forward)
            : this.trailer.onTurret(this, pivotUp, pivotForward, right, up, forward);
    }

    @Override
    protected void placeExtraParts(HullPart<GroundVehicle>[] parts, int from) {
        if (this.trailer != null) {
            this.trailer.place(parts, from, 4, 0.75, 7.25, 1.5625, 1.9F);
        }
    }

    @Override
    public byte siteKind() {
        return 29;
    }

    @Override
    public int maxAmmo() {
        return 18;
    }

    @Override
    public double searchRange() {
        return 2400.0;
    }

    @Override
    public double engageRange() {
        return 1600.0;
    }

    @Override
    protected double minRange() {
        return 40.0;
    }

    @Override
    protected float turretRate() {
        return 7.0F;
    }

    @Override
    protected float launcherRate() {
        return 5.0F;
    }

    @Override
    protected float maxElevation() {
        return 80.0F;
    }

    @Override
    protected float aimTolerance() {
        return 5.0F;
    }

    @Override
    protected int launchGap() {
        return 60;
    }

    @Override
    protected int autoReloadTicks() {
        return 400;
    }

    @Override
    protected float maxHealth() {
        return 120.0F;
    }

    @Override
    protected float blastFactor() {
        return 1.6F;
    }

    @Override
    protected float armour() {
        return 0.5F;
    }

    @Override
    public int tubes() {
        return 18;
    }

    @Override
    protected int nextTube() {
        return Math.max(0, this.ammo() - 1);
    }

    @Nullable
    @Override
    protected StrelaMissileEntity newMissile() {
        return (StrelaMissileEntity)((EntityType)ModEntities.TOR_MISSILE.get()).create(this.level());
    }

    @Override
    protected double flightTicks(double distance) {
        return StrelaMissileEntity.flightTicks(ManpadsMissileEntity.Kind.TOR.flight, distance);
    }

    @Override
    protected Item vehicleItem() {
        return (Item)ModItems.PANTSIR_SA.get();
    }

    @Override
    protected Item missileItem() {
        return (Item)ModItems.TOR_MISSILE.get();
    }

    @Override
    protected String nameKey() {
        return "entity.irondrone.pantsir_sa";
    }

    @Override
    public Vec3 trunnion() {
        return this.onTurret(2.4375, -8.375, 0.0, 0.5625, 0.0);
    }

    @Override
    public Vec3 tubeExit(int tube) {
        int k = Math.floorMod(tube, 18);
        int place = k / 2;
        double over = TUBE_OVER[place / 3] / 16.0;
        double out = TUBE_OUT[place % 3] / 16.0;
        double e = this.launcherPitch() * (float) (Math.PI / 180.0);
        double along = 2.975 * Math.cos(e) - over * Math.sin(e);
        double up = 2.975 * Math.sin(e) + over * Math.cos(e);
        return this.onTurret(2.4375, -8.375, k % 2 == 0 ? -out : out, 0.5625 + up, along);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        if (passenger == this.driver()) {
            return this.onHull(-0.6875, 1.55, 3.25);
        } else {
            double back = 4.125;
            return this.onHull(this.trailer.right(0.0, back), 3.105 + this.trailer.lift(back), this.trailer.forward(0.0, back));
        }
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
        return 64;
    }

    @Override
    protected int foldTicks() {
        return 64;
    }

    @Override
    protected float radarRate() {
        return 18.0F;
    }

    @Override
    protected float restElevation() {
        return 20.0F;
    }

    @Override
    protected boolean readyToFold() {
        return super.readyToFold() && Math.abs(this.launcherPitch() - 20.0F) < 0.5F;
    }

    public boolean launcherUp() {
        return this.stage() == SamVehicle.Stage.UP || this.stage() == SamVehicle.Stage.RETURNING;
    }

    @Override
    protected void launchSound(Vec3 exit) {
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(), null, exit.x, exit.y, exit.z, 400.0, DistantSoundPayload.torLaunch(exit.x, exit.y, exit.z), new CustomPacketPayload[0]
        );
    }

    @Override
    protected void launched(int tube) {
        this.triggerAnim("fire", "fire_" + Math.floorMod(tube, 18));
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(CamoNet.controller(this, "pantsir_sa"));
        controllers.add(
            new AnimationController(this, "main", 0, state -> state.setAndContinue(this.isWreck() ? (this.wreckAge() < 60L ? DESTROY : BURNING) : IDLE))
        );
        controllers.add(new AnimationController(this, "launcher", 0, state -> {
            if (this.isWreck()) {
                return PlayState.STOP;
            } else {
                return switch (this.stage()) {
                    case DOWN -> PlayState.STOP;
                    case RAISING -> state.setAndContinue(DEPLOY);
                    case UP, RETURNING -> state.setAndContinue(this.raisedByAnimation() ? DEPLOY : DEPLOYED);
                    case FOLDING -> state.setAndContinue(STOW);
                };
            }
        }).setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler()));
        AnimationController<PantsirSaEntity> fire = new AnimationController(this, "fire", 0, state -> PlayState.STOP);

        for (int k = 0; k < 18; k++) {
            fire.triggerableAnim("fire_" + k, RawAnimation.begin().thenPlayAndHold("animation.pantsir_sa.fire_" + k));
        }

        controllers.add(fire);
    }

    @Override
    protected double cullReach() {
        return Math.max(super.cullReach(), 12.5);
    }
}
