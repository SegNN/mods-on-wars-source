package com.irondrone.entity;

import com.irondrone.mission.Squads;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public abstract class PilotedMunition extends Geran2Entity {
    private static final EntityDataAccessor<Integer> DATA_LOCK = SynchedEntityData.defineId(PilotedMunition.class, EntityDataSerializers.INT);
    private static final double LOCK_RANGE = 600.0;
    private static final double SEARCH_FROM = 160.0;
    private static final double SEARCH_RADIUS = 64.0;
    private static final double LOITER_RADIUS = 36.0;
    private static final int LOITER_TICKS = 1200;
    private static final int SEARCH_EVERY = 10;
    private static final double LEAD = 0.8;
    private static final double LEAD_MOST = 40.0;
    private static final double[] NOTICE_BAND = new double[]{450.0, 220.0, 90.0};
    private static final float[] NOTICE_ODDS = new float[]{0.35F, 0.5F, 0.6F};
    private final Map<Integer, Integer> spotted = new HashMap<>();
    private int linkLost;
    private static final int LINK_FAIL = 30;

    protected PilotedMunition(EntityType<? extends PilotedMunition> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LOCK, -1);
    }

    @Override
    boolean wantsLand() {
        return true;
    }

    @Nullable
    @Override
    protected Vec3 controlStation() {
        return this.pilotAt != null && this.level().getGameTime() <= this.pilotUntil + 30L ? this.pilotAt : super.controlStation();
    }

    @Override
    public int lockedId() {
        return (Integer)this.entityData.get(DATA_LOCK);
    }

    public void lockOn(int id) {
        Entity e = GuidedMunition.entity(this.level(), id);
        if (this.linkJam() < 0.7F && this.locks(e) && e.distanceToSqr(this) < 360000.0) {
            this.entityData.set(DATA_LOCK, id);
        }
    }

    public void unlock() {
        this.entityData.set(DATA_LOCK, -1);
    }

    public boolean locks(@Nullable Entity e) {
        return lockable(e);
    }

    public static boolean lockable(@Nullable Entity e) {
        if (e != null && !e.isRemoved()) {
            return e instanceof GroundVehicle v
                ? !v.isWreck()
                : e instanceof ContainerEntity || ForeignVehicles.is(e) || e instanceof Player p && p.isAlive() && !p.isSpectator();
        } else {
            return false;
        }
    }

    @Nullable
    @Override
    protected Vec3 pilotDirection() {
        boolean lost = this.linkJam() >= 0.7F;
        this.linkLost = lost ? this.linkLost + 1 : 0;
        if (this.linkLost > 30 && !this.autonomous()) {
            this.cripple();
            return null;
        } else {
            Entity locked = this.locked();
            if (locked != null) {
                if (!lost || this.autonomous()) {
                    return this.homeOn(locked);
                }

                this.unlock();
            }

            boolean flown = this.pilot != null && this.level().getGameTime() <= this.pilotUntil + 30L;
            if (flown && lost) {
                if (this.linkLost > 30) {
                    this.pilot = null;
                    return null;
                } else {
                    return this.pilot;
                }
            } else if (this.pilot != null && this.level().getGameTime() <= this.pilotUntil) {
                return this.pilot;
            } else if (!lost && this.tickCount % 10 == 0 && (locked = this.search()) != null) {
                this.entityData.set(DATA_LOCK, locked.getId());
                return this.homeOn(locked);
            } else {
                return null;
            }
        }
    }

    protected boolean autonomous() {
        return true;
    }

    @Nullable
    protected Entity locked() {
        int id = this.lockedId();
        if (id < 0) {
            return null;
        } else {
            Entity e = GuidedMunition.entity(this.level(), id);
            if (this.locks(e) && !(e.distanceToSqr(this) > 360000.0)) {
                return e;
            } else {
                this.unlock();
                return null;
            }
        }
    }

    protected Vec3 homeOn(Entity e) {
        Vec3 from = this.position().add(0.0, this.spec().centerY(), 0.0);
        Vec3 aim = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0);
        Vec3 moved = e.position().subtract(e.xo, e.yo, e.zo);
        double ticks = Math.min(aim.distanceTo(from) / Math.max(0.5, this.getDeltaMovement().length()) * 0.8, 40.0);
        Vec3 to = aim.add(moved.x * ticks, 0.0, moved.z * ticks).subtract(from);
        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        if (flat > 24.0) {
            int aheadX = Mth.floor(this.getX() + to.x / flat * 8.0);
            int aheadZ = Mth.floor(this.getZ() + to.z / flat * 8.0);
            if (MunitionChunkLoader.loaded(this.level(), new BlockPos(aheadX, 0, aheadZ))
                && this.level().getHeight(Types.MOTION_BLOCKING, aheadX, aheadZ) + 2 > this.getY()) {
                to = new Vec3(to.x, Math.max(to.y, flat * 0.3), to.z);
            }
        }

        return to.normalize();
    }

    @Nullable
    protected Entity search() {
        Vec3 point = this.aimed();
        double dx = point.x - this.getX();
        double dz = point.z - this.getZ();
        if (dx * dx + dz * dz > 25600.0) {
            return null;
        } else {
            Entity best = null;
            double nearest = 4096.0;

            for (Entity e : this.level()
                .getEntities(
                    this,
                    new AABB(point, point).inflate(64.0, 32.0, 64.0),
                    ex -> (ex instanceof GroundVehicle || ex instanceof ContainerEntity || ForeignVehicles.is(ex)) && lockable(ex) && !this.friendly(ex)
                )) {
                double d = Mth.square(e.getX() - point.x) + Mth.square(e.getZ() - point.z);
                if (d < nearest) {
                    nearest = d;
                    best = e;
                }
            }

            return best;
        }
    }

    private boolean friendly(Entity e) {
        UUID by = this.ownerId();
        if (by == null) {
            return false;
        } else {
            UUID theirs = e instanceof AirDefence d
                ? d.owner()
                : (e instanceof ArmyTruckEntity t ? t.owner() : (e instanceof ContainerEntity c ? c.owner() : (e instanceof Artillery a ? a.owner() : null)));
            MinecraftServer server = this.level().getServer();
            return Squads.allied(server, by, theirs) || e.getPassengers().stream().anyMatch(p -> Squads.allied(server, by, p.getUUID()));
        }
    }

    @Override
    protected double loiterRadius() {
        return 36.0;
    }

    @Override
    protected int loiterTicks() {
        return 1200;
    }

    @Override
    public boolean noticedBy(Entity site) {
        double d = site.distanceTo(this);
        int band = 0;

        while (band < NOTICE_BAND.length && d <= NOTICE_BAND[band]) {
            band++;
        }

        if (band == 0) {
            return false;
        } else {
            Integer state = this.spotted.get(site.getId());
            if (state == null || state <= 0 && -state < band) {
                boolean seen = this.random.nextFloat() < NOTICE_ODDS[band - 1];
                this.spotted.put(site.getId(), seen ? 1 : -band);
                return seen;
            } else {
                return state > 0;
            }
        }
    }

    @Override
    public boolean rocketLaunch() {
        return false;
    }

    @Override
    public void launch(List<Vec3> route, Vec3 target, double altitude, @Nullable UUID launcher) {
        boolean onRail = this.getVehicle() instanceof LaunchRail;
        super.launch(route, target, altitude, launcher);
        if (!onRail && this.getState() == GuidedMunition.State.LAUNCH && this.catapulted()) {
            this.catapult();
        }
    }

    @Override
    public void leaveRail(Vec3 at, Vec3 dir, Entity launcher) {
        super.leaveRail(at, dir, launcher);
        this.catapult();
    }

    protected boolean catapulted() {
        return true;
    }

    private void catapult() {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WIND_CHARGE_BURST, SoundSource.NEUTRAL, 2.0F, 0.7F);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 1.5F, 0.6F);
    }
}
