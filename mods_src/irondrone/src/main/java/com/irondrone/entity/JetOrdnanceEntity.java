package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.network.FallMarkPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import java.util.UUID;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class JetOrdnanceEntity extends Entity implements GeoEntity, MunitionChunkLoader.Carried {
    private static final double TURN = 0.07;
    private static final ExplosionDamageCalculator WARHEAD = new WarheadBlast(1.5F);
    private static final int NOT_FIRED = Integer.MIN_VALUE;
    private static final EntityDataAccessor<Vector3f> DATA_FROM = SynchedEntityData.defineId(JetOrdnanceEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_VELOCITY = SynchedEntityData.defineId(JetOrdnanceEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_TARGET = SynchedEntityData.defineId(JetOrdnanceEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_FIRED = SynchedEntityData.defineId(JetOrdnanceEntity.class, EntityDataSerializers.INT);
    public final JetOrdnanceEntity.Kind kind;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Vec3 at = Vec3.ZERO;
    private Vec3 v = Vec3.ZERO;
    private int flown;
    private boolean started;
    private boolean struck;
    @Nullable
    private UUID owner;
    private int jetId = -1;
    @Nullable
    private MunitionChunkLoader chunks;
    private int blastWait;

    public JetOrdnanceEntity(EntityType<? extends JetOrdnanceEntity> type, Level level, JetOrdnanceEntity.Kind kind) {
        super(type, level);
        this.kind = kind;
        this.noPhysics = true;
    }

    @Nullable
    public static JetOrdnanceEntity launch(
        ServerLevel level, JetOrdnanceEntity.Kind kind, Entity jet, @Nullable UUID owner, Vec3 from, Vec3 velocity, @Nullable Vec3 target
    ) {
        JetOrdnanceEntity o = (JetOrdnanceEntity)kind.type().create(level);
        if (o == null) {
            return null;
        } else {
            o.owner = owner;
            o.jetId = jet.getId();
            o.entityData.set(DATA_FROM, from.toVector3f());
            o.entityData.set(DATA_VELOCITY, velocity.toVector3f());
            o.entityData.set(DATA_TARGET, (target == null ? from : target).toVector3f());
            o.entityData.set(DATA_FIRED, (int)level.getGameTime());
            o.start();
            o.moveTo(o.at.x, o.at.y, o.at.z);
            o.face(o.v);
            o.setOldPosAndRot();
            level.addFreshEntity(o);
            o.chunks = new MunitionChunkLoader(o);
            o.chunks.update(level);
            MunitionChunkLoader.carry(o);
            return o;
        }
    }

    protected void defineSynchedData(Builder builder) {
        builder.define(DATA_FROM, new Vector3f());
        builder.define(DATA_VELOCITY, new Vector3f());
        builder.define(DATA_TARGET, new Vector3f());
        builder.define(DATA_FIRED, Integer.MIN_VALUE);
    }

    private void start() {
        this.at = new Vec3((Vector3f)this.entityData.get(DATA_FROM));
        this.v = new Vec3((Vector3f)this.entityData.get(DATA_VELOCITY));
        this.flown = 0;
        this.started = true;
    }

    public boolean motorBurning() {
        return this.started && this.flown >= this.kind.ignite && this.flown < this.kind.burnout;
    }

    public Vec3 velocity() {
        return this.v;
    }

    private void step() {
        boolean motor = this.flown >= this.kind.ignite && this.flown < this.kind.burnout;
        double speed = this.v.length();
        Vec3 dir = speed > 1.0E-6 ? this.v.scale(1.0 / speed) : new Vec3(0.0, -1.0, 0.0);
        if (motor && this.kind == JetOrdnanceEntity.Kind.KH25) {
            Vec3 want = new Vec3((Vector3f)this.entityData.get(DATA_TARGET)).subtract(this.at);
            double far = want.length();
            if (far > 0.001) {
                want = want.scale(1.0 / far);
                double chord = want.subtract(dir).length();
                if (chord > 1.0E-5) {
                    Vec3 turned = dir.add(want.subtract(dir).scale(Math.min(1.0, 0.07 / chord)));
                    double len = turned.length();
                    if (len > 0.001) {
                        dir = turned.scale(1.0 / len);
                    }
                }
            }

            this.v = dir.scale(Math.min(this.kind.top, speed + this.kind.thrust));
        } else {
            if (motor) {
                this.v = dir.scale(Math.min(this.kind.top, speed + this.kind.thrust));
            }

            this.v = this.v.scale(this.kind.drag).add(0.0, -this.kind.gravity, 0.0);
        }

        this.at = this.at.add(this.v);
        this.flown++;
    }

    private void face(Vec3 d) {
        double h = Math.sqrt(d.x * d.x + d.z * d.z);
        if (!(h * h + d.y * d.y < 1.0E-10)) {
            this.setYRot((float)(Mth.atan2(-d.x, d.z) * 180.0F / (float)Math.PI));
            this.setXRot((float)(-Mth.atan2(d.y, h) * 180.0F / (float)Math.PI));
        }
    }

    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
    }

    public void lerpMotion(double x, double y, double z) {
    }

    public void tick() {
        super.tick();
        int fired = (Integer)this.entityData.get(DATA_FIRED);
        if (fired == Integer.MIN_VALUE) {
            if (!this.level().isClientSide && this.tickCount > 2) {
                this.discard();
            }
        } else {
            int due = (int)this.level().getGameTime() - fired;
            if (this.level().isClientSide) {
                this.clientTick(due);
            } else {
                ServerLevel server = (ServerLevel)this.level();
                if (this.chunks == null) {
                    this.chunks = new MunitionChunkLoader(this);
                }

                this.chunks.update(server);

                for (int n = 0; this.flown < due && n < 4; n++) {
                    Vec3 was = this.at;
                    Vec3 wasV = this.v;
                    int wasFlown = this.flown;
                    this.step();
                    if (!MunitionChunkLoader.loaded(this.level(), new AABB(was, this.at).inflate(1.0))) {
                        this.at = was;
                        this.v = wasV;
                        this.flown = wasFlown;
                        break;
                    } else {
                        BlockHitResult block = this.level().clip(new ClipContext(was, this.at, Block.COLLIDER, Fluid.ANY, this));
                        Vec3 end = block.getType() == Type.BLOCK ? block.getLocation() : this.at;
                        EntityHitResult hit = this.flown > 3
                            ? ProjectileUtil.getEntityHitResult(this.level(), this, was, end, new AABB(was, end).inflate(1.5), this::strikes)
                            : null;
                        if (hit != null || block.getType() == Type.BLOCK) {
                            Vec3 where = hit != null ? hit.getLocation() : block.getLocation();
                            if (MunitionChunkLoader.loaded(this.level(), new AABB(where, where).inflate(16.0)) || ++this.blastWait > 60) {
                                this.setPos(where.x, where.y, where.z);
                                this.burst(where);
                                return;
                            }

                            this.at = was;
                            this.v = wasV;
                            this.flown = wasFlown;
                            break;
                        }
                    }
                }

                this.setDeltaMovement(this.v);
                this.face(this.v);
                this.setPos(this.at.x, this.at.y, this.at.z);
                if (this.flown > this.kind.life || this.tickCount > this.kind.life + 200 || this.at.y < this.level().getMinBuildHeight() - 32) {
                    this.discard();
                }

                return;
            }
        }
    }

    private boolean strikes(Entity e) {
        if (e.isPickable() && !e.isSpectator() && !(e instanceof JetOrdnanceEntity)) {
            Entity whole = e instanceof PartEntity<?> part ? part.getParent() : e;
            return whole.getId() != this.jetId && (whole.getVehicle() == null || whole.getVehicle().getId() != this.jetId)
                ? whole instanceof GroundVehicle || whole instanceof Su24mEntity || e instanceof HullPart || whole instanceof LivingEntity
                : false;
        } else {
            return false;
        }
    }

    private void clientTick(int due) {
        boolean jumped = false;
        if (!this.started) {
            this.start();
            jumped = true;
            this.launchSound();
        }

        if (due - this.flown > 3) {
            jumped = true;

            for (int n = 0; this.flown < due && n < this.kind.life; n++) {
                this.step();
            }
        } else if (!this.struck && this.flown - due <= 3) {
            Vec3 was = this.at;
            this.step();
            BlockHitResult block = this.level().clip(new ClipContext(was, this.at, Block.COLLIDER, Fluid.ANY, this));
            if (block.getType() == Type.BLOCK) {
                this.at = block.getLocation();
                this.struck = true;
            }
        }

        this.setDeltaMovement(this.v);
        this.face(this.v);
        this.setPos(this.at.x, this.at.y, this.at.z);
        if (jumped) {
            this.setOldPosAndRot();
        }

        if (!this.struck && this.motorBurning()) {
            double size = this.kind == JetOrdnanceEntity.Kind.S8 ? 0.55 : 1.3;
            ClientHooks.motorSmoke(
                this,
                this.kind == JetOrdnanceEntity.Kind.S8 ? 0.06 : 0.4,
                this.kind == JetOrdnanceEntity.Kind.S8 ? 0.8 : 1.5,
                size,
                Math.min(1.0, (this.kind.burnout - this.flown) / 4.0),
                this.kind == JetOrdnanceEntity.Kind.S8 ? 0.7 : 1.4
            );
        }
    }

    private void launchSound() {
        if (this.kind == JetOrdnanceEntity.Kind.S8) {
            this.level()
                .playLocalSound(
                    this.at.x,
                    this.at.y,
                    this.at.z,
                    (SoundEvent)ModSounds.STINGER_LAUNCH.get(),
                    SoundSource.NEUTRAL,
                    3.0F,
                    1.25F + this.random.nextFloat() * 0.15F,
                    false
                );
        }
    }

    private void burst(Vec3 where) {
        ServerLevel server = (ServerLevel)this.level();
        Entity by = this.owner == null ? null : server.getPlayerByUUID(this.owner);
        this.level()
            .explode(
                this,
                this.level().damageSources().explosion(this, by),
                WARHEAD,
                where.x,
                where.y,
                where.z,
                this.kind.power,
                false,
                ExplosionInteraction.TNT,
                (ParticleOptions)ModParticles.FLASH.get(),
                (ParticleOptions)ModParticles.FLASH.get(),
                ModSounds.SILENT
            );
        WarheadBlast.crater(server, where, this.kind.power);
        Fragments.burst(server, this, by, where, this.kind.fragments);
        if (this.kind.power >= 4.0F) {
            BlastWave.blast(server, where, this.kind.power);
            Destruction.after(server, where, this.kind.power);
        }

        PacketDistributor.sendToPlayersNear(
            server,
            null,
            where.x,
            where.y,
            where.z,
            3200.0,
            DistantSoundPayload.rocketBlast(where.x, where.y, where.z, this.kind.power),
            new CustomPacketPayload[0]
        );
        FallMarkPayload.send(server, where.x, where.y, where.z);
        this.discard();
    }

    @Nullable
    public static Vec3 fall(Level level, Vec3 from, Vec3 velocity) {
        JetOrdnanceEntity.Kind k = JetOrdnanceEntity.Kind.FAB250;
        Vec3 p = from;
        Vec3 vel = velocity;
        MutableBlockPos pos = new MutableBlockPos();

        for (int n = 0; n < k.life; n++) {
            vel = vel.scale(k.drag).add(0.0, -k.gravity, 0.0);
            Vec3 next = p.add(vel);
            pos.set(Mth.floor(next.x), 0, Mth.floor(next.z));
            if (!level.hasChunkAt(pos)) {
                return null;
            }

            int ground = level.getHeight(Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
            if (next.y <= ground) {
                double t = p.y - next.y < 1.0E-6 ? 1.0 : Mth.clamp((p.y - ground) / (p.y - next.y), 0.0, 1.0);
                return p.add(vel.scale(t));
            }

            p = next;
        }

        return null;
    }

    @Override
    public void refreshChunks(ServerLevel level) {
        if (this.chunks == null) {
            this.chunks = new MunitionChunkLoader(this);
        }

        this.chunks.refresh(level);
    }

    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (this.chunks != null && this.level() instanceof ServerLevel server) {
            this.chunks.releaseAll(server);
        }
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 147456.0;
    }

    public boolean shouldBeSaved() {
        return false;
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    public void registerControllers(ControllerRegistrar controllers) {
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public static enum Kind {
        S8("s8_rocket", 3.0F, Fragments.Kind.BOMBLET, 0, 14, 0.45, 9.5, 0.996, 0.025, 200),
        FAB250("fab250", 12.0F, Fragments.Kind.WARHEAD, 0, 0, 0.0, 0.0, 0.999, 0.07, 700),
        MK82("mk82", 11.0F, Fragments.Kind.WARHEAD, 0, 0, 0.0, 0.0, 0.999, 0.07, 700),
        KH25("kh25ml", 10.0F, Fragments.Kind.SHELL, 7, 500, 0.3, 7.0, 0.999, 0.04, 500);

        public final String model;
        public final float power;
        final Fragments.Kind fragments;
        public final int ignite;
        public final int burnout;
        final double thrust;
        final double top;
        final double drag;
        final double gravity;
        final int life;

        private Kind(
            String model, float power, Fragments.Kind fragments, int ignite, int burnout, double thrust, double top, double drag, double gravity, int life
        ) {
            this.model = model;
            this.power = power;
            this.fragments = fragments;
            this.ignite = ignite;
            this.burnout = burnout;
            this.thrust = thrust;
            this.top = top;
            this.drag = drag;
            this.gravity = gravity;
            this.life = life;
        }

        public EntityType<JetOrdnanceEntity> type() {
            return switch (this) {
                case S8 -> (EntityType)ModEntities.S8_ROCKET.get();
                case FAB250 -> (EntityType)ModEntities.FAB250.get();
                case MK82 -> (EntityType)ModEntities.MK82.get();
                case KH25 -> (EntityType)ModEntities.KH25ML.get();
            };
        }
    }
}
