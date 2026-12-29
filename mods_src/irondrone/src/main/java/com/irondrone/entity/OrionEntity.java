package com.irondrone.entity;

import com.irondrone.mission.AirDefenceSites;
import com.irondrone.registry.ModItems;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;

public class OrionEntity extends GuidedMunition implements Stores.Carrier {
    private static final GuidedMunition.Spec SPEC = new GuidedMunition.Spec(1.2, 1.7, 0.05, 60, 0.22, 45.0, 1.0, 3.0F, 18.0F, 14.0F, 0.9375, 2);
    private static final double PYLON_OUT = 1.6;
    private static final double PYLON_UP = 0.78;
    private static final double PYLON_FORWARD = 0.1;
    public static final int PYLONS = 2;
    private static final double LOITER_RADIUS = 80.0;
    private static final double MIN_ALTITUDE = 120.0;
    private static final int ENDURANCE_TICKS = 36000;
    public static final double SPOT_RANGE = 250.0;
    public static int chased = -1;
    public static float chaseYaw;
    public static float chasePitch;
    public static final float NET_HIDES = 0.8F;
    public static final double NET_WEARS_OFF = 120.0;
    private final Map<UUID, Integer> watched = new HashMap<>();
    private static final List<GuidedMunition.PartDef> PARTS = List.of(
        new GuidedMunition.PartDef("nose", GuidedMunition.PartKind.BODY, 0.5F, 0.55F, 0.0, 0.9375, 2.4),
        new GuidedMunition.PartDef("body_front", GuidedMunition.PartKind.BODY, 0.5F, 0.55F, 0.0, 0.9375, 1.6),
        new GuidedMunition.PartDef("body_middle", GuidedMunition.PartKind.BODY, 0.5F, 0.55F, 0.0, 0.9375, 0.8),
        new GuidedMunition.PartDef("body_wing", GuidedMunition.PartKind.BODY, 0.55F, 0.6F, 0.0, 0.96875, 0.0),
        new GuidedMunition.PartDef("body_rear", GuidedMunition.PartKind.BODY, 0.5F, 0.6F, 0.0, 0.90625, -0.85),
        new GuidedMunition.PartDef("camera", GuidedMunition.PartKind.BODY, 0.3F, 0.45F, 0.0, 0.46875, -1.28),
        new GuidedMunition.PartDef("engine", GuidedMunition.PartKind.BODY, 0.45F, 0.55F, 0.0, 0.875, -1.65),
        new GuidedMunition.PartDef("tail", GuidedMunition.PartKind.BODY, 1.0F, 1.1F, 0.0, 1.375, -2.2),
        new GuidedMunition.PartDef("wing_right_1", GuidedMunition.PartKind.WING_RIGHT, 1.1F, 0.3F, 0.75, 1.0375, -0.03),
        new GuidedMunition.PartDef("wing_right_2", GuidedMunition.PartKind.WING_RIGHT, 1.1F, 0.3F, 1.85, 1.05625, -0.03),
        new GuidedMunition.PartDef("wing_right_3", GuidedMunition.PartKind.WING_RIGHT, 1.1F, 0.3F, 2.95, 1.075, -0.02),
        new GuidedMunition.PartDef("wing_right_4", GuidedMunition.PartKind.WING_RIGHT, 1.0F, 0.3F, 4.05, 1.09375, -0.02),
        new GuidedMunition.PartDef("wing_left_1", GuidedMunition.PartKind.WING_LEFT, 1.1F, 0.3F, -0.75, 1.0375, -0.03),
        new GuidedMunition.PartDef("wing_left_2", GuidedMunition.PartKind.WING_LEFT, 1.1F, 0.3F, -1.85, 1.05625, -0.03),
        new GuidedMunition.PartDef("wing_left_3", GuidedMunition.PartKind.WING_LEFT, 1.1F, 0.3F, -2.95, 1.075, -0.02),
        new GuidedMunition.PartDef("wing_left_4", GuidedMunition.PartKind.WING_LEFT, 1.0F, 0.3F, -4.05, 1.09375, -0.02)
    );
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("animation.orion.fly");
    private static final RawAnimation GEAR_UP = RawAnimation.begin().thenPlayAndHold("animation.orion.gear_retract");
    private static final RawAnimation SCAN = RawAnimation.begin().thenLoop("animation.orion.turret_scan");

    @Override
    protected double linkHardness() {
        return 0.15;
    }

    public OrionEntity(EntityType<? extends OrionEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public GuidedMunition.Spec spec() {
        return SPEC;
    }

    @Override
    public boolean pilotable() {
        return false;
    }

    @Override
    protected List<GuidedMunition.PartDef> partDefs() {
        return PARTS;
    }

    @Override
    protected Item item() {
        return (Item)ModItems.ORION.get();
    }

    @Override
    public boolean rocketLaunch() {
        return false;
    }

    @Override
    protected boolean runwayTakeoff() {
        return true;
    }

    @Override
    protected double loiterRadius() {
        return 80.0;
    }

    @Override
    protected int maxFlightTicks() {
        return 36000;
    }

    @Override
    protected double minAltitude() {
        return 120.0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.isFlying() && this.ownerId() != null && this.tickCount % 20 == 7) {
            this.spot();
        }
    }

    @Nullable
    public GuidedMunition carried() {
        List<Entity> on = this.getPassengers();
        return !on.isEmpty() && on.get(on.size() - 1) instanceof GuidedMunition m ? m : null;
    }

    public int carriedCount() {
        return (int)this.getPassengers().stream().filter(e -> e instanceof GuidedMunition).count();
    }

    public boolean release(Vec3 target) {
        return this.release(target, -1.0);
    }

    public boolean release(Vec3 target, double altitude) {
        GuidedMunition m = this.carried();
        if (m != null && this.isFlying() && this.getState() != GuidedMunition.State.FALLING && this.getState() != GuidedMunition.State.TAKEOFF) {
            m.dropFrom(this, target, altitude);
            return true;
        } else {
            return false;
        }
    }

    protected boolean canAddPassenger(Entity passenger) {
        return Stores.accepts(this, passenger);
    }

    public boolean carriesBanderols() {
        return true;
    }

    @Nullable
    @Override
    public Stores.Spec stores() {
        return this.carriesBanderols() ? Stores.of(MunitionTypes.ORION) : null;
    }

    @Override
    public boolean canHang() {
        return this.isIdle();
    }

    public boolean hangBanderol() {
        return Stores.hang(this, MunitionTypes.BANDEROL);
    }

    public boolean takeBanderolOff() {
        return Stores.takeOff(this, null) != null;
    }

    protected void positionRider(Entity passenger, MoveFunction callback) {
        double side = this.getPassengers().indexOf(passenger) == 0 ? 1.0 : -1.0;
        Vec3 at = this.localToWorld(side * 1.6, 0.78, 0.1, 1.0F);
        double centre = passenger instanceof GuidedMunition m ? m.spec().centerY() : 0.0;
        callback.accept(passenger, at.x, at.y - centre - Stores.hoist(this, passenger, 0.3), at.z);
        passenger.setYRot(this.getYRot());
        passenger.setXRot(this.getXRot());
    }

    @Override
    public void detonate() {
        List<Entity> on = this.level().isClientSide ? List.of() : List.copyOf(this.getPassengers());
        super.detonate();

        for (Entity e : on) {
            if (e instanceof GuidedMunition m) {
                m.stopRiding();
                m.setOffBy(this.setOffBy());
                m.detonate();
            }
        }
    }

    private void spot() {
        AirDefenceSites sites = AirDefenceSites.get(this.level().getServer());

        for (AirDefence d : List.copyOf(AirDefence.LOADED)) {
            Entity e = d.entity();
            if (e.level() == this.level()
                && !e.isRemoved()
                && !this.ownerId().equals(d.owner())
                && Math.hypot(e.getX() - this.getX(), e.getZ() - this.getZ()) <= 250.0
                && !(e instanceof GroundVehicle v && v.covered() && this.netHides(v))) {
                sites.spot(this.ownerId(), d, this.level().getGameTime());
            }
        }

        for (CommandPostEntity post : List.copyOf(CommandPostEntity.LOADED)) {
            if (post.level() == this.level()
                && !post.isRemoved()
                && !post.isWreck()
                && !this.ownerId().equals(post.owner())
                && Math.hypot(post.getX() - this.getX(), post.getZ() - this.getZ()) <= 250.0
                && (!post.covered() || !this.netHides(post))) {
                sites.spot(this.ownerId(), post, (byte)10, post.getYRot(), this.level().getGameTime());
            }
        }

        for (Artillery a : List.copyOf(Artillery.LOADED)) {
            Entity e = (Entity)a;
            if (e.level() == this.level()
                && !e.isRemoved()
                && !a.isWreck()
                && !this.ownerId().equals(a.owner())
                && Math.hypot(e.getX() - this.getX(), e.getZ() - this.getZ()) <= 250.0
                && !(e instanceof GroundVehicle v && v.covered() && this.netHides(v))) {
                sites.spot(this.ownerId(), e, a.siteKind(), (float)a.maxRange(), this.level().getGameTime());
            }
        }

        for (ContainerEntity store : List.copyOf(ContainerEntity.LOADED)) {
            if (store.level() == this.level()
                && !store.isRemoved()
                && !this.ownerId().equals(store.owner())
                && Math.hypot(store.getX() - this.getX(), store.getZ() - this.getZ()) <= 250.0
                && (!store.covered() || !this.netHides(store))) {
                sites.spot(this.ownerId(), store, (byte)11, store.range(), this.level().getGameTime());
            }
        }
    }

    private boolean netHides(Entity e) {
        return netHides(this.getUUID(), e.getUUID(), this.watched.merge(e.getUUID(), 1, Integer::sum));
    }

    public static boolean netHides(UUID drone, UUID target, int seconds) {
        long h = HashCommon.murmurHash3(
            drone.getMostSignificantBits() * 31L + drone.getLeastSignificantBits()
                ^ HashCommon.murmurHash3(target.getMostSignificantBits() * 31L + target.getLeastSignificantBits())
        );
        return (h >>> 40) / 1.6777216E7 >= seenThrough(seconds);
    }

    public static double seenThrough(int seconds) {
        return 1.0 - 0.8F * Math.exp(-Math.max(0, seconds - 1) / 120.0);
    }

    public float getViewYRot(float partialTick) {
        return this.level().isClientSide && this.getId() == chased ? super.getViewYRot(partialTick) + chaseYaw : super.getViewYRot(partialTick);
    }

    public float getViewXRot(float partialTick) {
        return this.level().isClientSide && this.getId() == chased ? chasePitch : super.getViewXRot(partialTick);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(6.0);
    }

    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController(this, "propeller", 0, state -> this.isFlying() ? state.setAndContinue(FLY) : PlayState.STOP));
        controllers.add(
            new AnimationController(
                this, "gear", 0, state -> this.isFlying() && this.getState() != GuidedMunition.State.TAKEOFF ? state.setAndContinue(GEAR_UP) : PlayState.STOP
            )
        );
        controllers.add(new AnimationController(this, "turret", 0, state -> this.isFlying() ? state.setAndContinue(SCAN) : PlayState.STOP));
    }
}
