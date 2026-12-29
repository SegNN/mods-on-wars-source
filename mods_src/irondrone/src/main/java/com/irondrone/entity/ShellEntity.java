package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.network.FallMarkPayload;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ShellEntity extends Entity implements GeoEntity, MunitionChunkLoader.Carried {
    public static final double GRAVITY = 0.2;
    private static final double LOW = 20.0;
    private static final double HIGH = 45.0;
    private static final double REACH = 2800.0;
    private static final int OVERRUN = 400;
    private static final float HARM = 1.5F;
    private static final ExplosionDamageCalculator WARHEAD = new WarheadBlast(1.5F);
    private static final EntityDataAccessor<Vector3f> DATA_FROM = SynchedEntityData.defineId(ShellEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_VELOCITY = SynchedEntityData.defineId(ShellEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_FIRED = SynchedEntityData.defineId(ShellEntity.class, EntityDataSerializers.INT);
    private static final int NOT_FIRED = Integer.MIN_VALUE;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private float power = 5.0F;
    private int flown;
    private double flight;
    @Nullable
    private MunitionChunkLoader chunks;
    private long targetChunk = Long.MIN_VALUE;
    @Nullable
    public Object clientWhistle;
    private static final double BLAST_LAND = 16.0;
    private static final int BLAST_WAIT = 60;
    private int blastWait;

    public ShellEntity(EntityType<? extends ShellEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static double elevation(double flat, double rise, double reach) {
        double share = Math.min(1.0, flat / Math.max(1.0, reach));
        double e = Math.toRadians(20.0 + 25.0 * share * share);
        return Math.max(e, Math.atan2(rise, flat) + Math.toRadians(10.0));
    }

    private static double speed(double flat, double rise, double e) {
        double cos = Math.cos(e);
        double drop = flat * Math.tan(e) - rise;
        return Math.sqrt(0.2 * flat * flat / (2.0 * cos * cos * Math.max(0.05 * flat, drop)));
    }

    public static Vec3 velocity(Vec3 from, Vec3 to) {
        return velocity(from, to, 2800.0);
    }

    public static Vec3 velocity(Vec3 from, Vec3 to, double reach) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        double rise = to.y - from.y;
        double flat = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
        double e = elevation(flat, rise, reach);
        double v = speed(flat, rise, e);
        double across = v * Math.cos(e);
        return new Vec3(dx / flat * across, v * Math.sin(e), dz / flat * across);
    }

    public static double flightTicks(double flat, double rise) {
        return flightTicks(flat, rise, 2800.0);
    }

    public static double flightTicks(double flat, double rise, double reach) {
        flat = Math.max(1.0, flat);
        double e = elevation(flat, rise, reach);
        return Math.max(1.0, flat / (speed(flat, rise, e) * Math.cos(e)));
    }

    public static void fire(ServerLevel level, EntityType<ShellEntity> type, Vec3 from, Vec3 to, float power) {
        fire(level, type, from, to, power, 2800.0);
    }

    public static void fire(ServerLevel level, EntityType<ShellEntity> type, Vec3 from, Vec3 to, float power, double reach) {
        ShellEntity s = launch(level, type, from, velocity(from, to, reach), flightTicks(Math.hypot(to.x - from.x, to.z - from.z), to.y - from.y, reach), power);
        if (s != null) {
            s.targetChunk = ChunkPos.asLong(BlockPos.containing(to));
            MunitionChunkLoader.hold(level, s.getUUID(), s.targetChunk, true);
        }
    }

    public static void fireAlong(ServerLevel level, EntityType<ShellEntity> type, Vec3 from, Vec3 v, float power) {
        launch(level, type, from, v, Math.max(1.0, 2.0 * Math.max(0.0, v.y) / 0.2), power);
    }

    @Nullable
    private static ShellEntity launch(ServerLevel level, EntityType<ShellEntity> type, Vec3 from, Vec3 v, double flight, float power) {
        ShellEntity s = (ShellEntity)type.create(level);
        if (s == null) {
            return null;
        } else {
            s.power = power;
            s.flight = flight;
            s.entityData.set(DATA_FROM, from.toVector3f());
            s.entityData.set(DATA_VELOCITY, v.toVector3f());
            s.entityData.set(DATA_FIRED, (int)level.getGameTime());
            s.moveTo(from.x, from.y, from.z);
            s.face(v);
            level.addFreshEntity(s);
            s.chunks = new MunitionChunkLoader(s);
            s.chunks.update(level);
            MunitionChunkLoader.carry(s);
            return s;
        }
    }

    protected void defineSynchedData(Builder builder) {
        builder.define(DATA_FROM, new Vector3f());
        builder.define(DATA_VELOCITY, new Vector3f());
        builder.define(DATA_FIRED, Integer.MIN_VALUE);
    }

    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
    }

    public void lerpMotion(double x, double y, double z) {
    }

    public Vec3 muzzle() {
        return new Vec3((Vector3f)this.entityData.get(DATA_FROM));
    }

    public Vec3 muzzleVelocity() {
        return new Vec3((Vector3f)this.entityData.get(DATA_VELOCITY));
    }

    public int flown() {
        return this.flown;
    }

    private Vec3 at(double tick) {
        Vec3 v = new Vec3((Vector3f)this.entityData.get(DATA_VELOCITY));
        return new Vec3((Vector3f)this.entityData.get(DATA_FROM)).add(v.scale(tick)).add(0.0, -0.2 * tick * tick / 2.0, 0.0);
    }

    private Vec3 heading(double tick) {
        return new Vec3((Vector3f)this.entityData.get(DATA_VELOCITY)).add(0.0, -0.2 * tick, 0.0);
    }

    private void face(Vec3 d) {
        double h = Math.sqrt(d.x * d.x + d.z * d.z);
        this.setYRot((float)(Mth.atan2(-d.x, d.z) * 180.0F / (float)Math.PI));
        this.setXRot((float)(-Mth.atan2(d.y, h) * 180.0F / (float)Math.PI));
    }

    public void tick() {
        super.tick();
        Vec3 was = this.position();
        boolean jumped = false;
        int fired = (Integer)this.entityData.get(DATA_FIRED);
        if (this.level().isClientSide && fired != Integer.MIN_VALUE) {
            int due = (int)this.level().getGameTime() - fired;
            jumped = Math.abs(due - (this.flown + 1)) > 2;
            this.flown = jumped ? Math.max(1, due) : this.flown + 1;
        } else {
            this.flown++;
        }

        Vec3 next = this.at(this.flown);
        this.setDeltaMovement(jumped ? this.heading(this.flown) : next.subtract(was));
        this.face(this.heading(this.flown));
        if (this.level().isClientSide) {
            this.setPos(next.x, next.y, next.z);
            if (jumped) {
                this.setOldPosAndRot();
            }

            ClientHooks.shellTick(this);
        } else {
            ServerLevel server = (ServerLevel)this.level();
            if (this.chunks == null) {
                this.chunks = new MunitionChunkLoader(this);
            }

            this.chunks.update(server);
            int due = fired == Integer.MIN_VALUE ? this.flown : (int)this.level().getGameTime() - fired;
            if (due > this.flown) {
                this.flown = due;
                next = this.at(this.flown);
            }

            if (this.flown > 1 && this.at(this.flown - 1).distanceToSqr(was) > 1.0E-4) {
                was = this.at(this.flown - 1);
                this.setDeltaMovement(next.subtract(was));
                this.face(this.heading(this.flown));
            }

            if (!MunitionChunkLoader.loaded(this.level(), new AABB(was, next).inflate(1.0))) {
                this.flown--;
            } else {
                BlockHitResult block = this.level().clip(new ClipContext(was, next, Block.COLLIDER, Fluid.ANY, this));
                Vec3 end = block.getType() == Type.BLOCK ? block.getLocation() : next;
                EntityHitResult struck = this.flown > 2
                    ? ProjectileUtil.getEntityHitResult(
                        this.level(),
                        this,
                        was,
                        end,
                        this.getBoundingBox().expandTowards(end.subtract(was)).inflate(1.0),
                        e -> e.isPickable() && !e.isSpectator() && (e instanceof GroundVehicle || e instanceof HullPart || e instanceof LivingEntity)
                    )
                    : null;
                if (struck == null && block.getType() != Type.BLOCK) {
                    this.setPos(next.x, next.y, next.z);
                    if (this.flown > this.flight + 400.0 || next.y < this.level().getMinBuildHeight() - 32) {
                        this.discard();
                    }
                } else {
                    Vec3 at = struck != null ? struck.getLocation() : block.getLocation();
                    if (!MunitionChunkLoader.loaded(this.level(), new AABB(at, at).inflate(16.0)) && ++this.blastWait <= 60) {
                        this.flown--;
                    } else {
                        this.burst(at);
                    }
                }
            }
        }
    }

    private void burst(Vec3 at) {
        ServerLevel server = (ServerLevel)this.level();
        this.level()
            .explode(
                this,
                null,
                WARHEAD,
                at.x,
                at.y,
                at.z,
                this.power,
                false,
                ExplosionInteraction.TNT,
                (ParticleOptions)ModParticles.FLASH.get(),
                (ParticleOptions)ModParticles.FLASH.get(),
                ModSounds.SILENT
            );
        WarheadBlast.crater(server, at, this.power);
        Fragments.burst(server, this, null, at, Fragments.Kind.SHELL);
        if (this.power >= 4.0F) {
            BlastWave.blast(server, at, this.power);
            Destruction.after(server, at, this.power);
        }

        PacketDistributor.sendToPlayersNear(
            server, null, at.x, at.y, at.z, 3200.0, DistantSoundPayload.shellBlast(at.x, at.y, at.z, this.power), new CustomPacketPayload[0]
        );
        FallMarkPayload.send(server, at.x, at.y, at.z);
        this.discard();
    }

    @Override
    public void refreshChunks(ServerLevel level) {
        if (this.chunks == null) {
            this.chunks = new MunitionChunkLoader(this);
        }

        this.chunks.refresh(level);
    }

    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (this.level().isClientSide) {
            ClientHooks.roundAdded(this);
        }
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (this.level() instanceof ServerLevel server) {
            if (this.chunks != null) {
                this.chunks.releaseAll(server);
            }

            if (this.targetChunk != Long.MIN_VALUE) {
                MunitionChunkLoader.letGo(server, this.getUUID(), this.targetChunk, true);
            }
        }
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 262144.0;
    }

    public boolean shouldBeSaved() {
        return false;
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    public void registerControllers(ControllerRegistrar controllers) {
        RawAnimation spin = RawAnimation.begin().thenLoop("animation." + BuiltInRegistries.ENTITY_TYPE.getKey(this.getType()).getPath() + ".fly");
        controllers.add(new AnimationController(this, "spin", 0, state -> state.setAndContinue(spin)));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
