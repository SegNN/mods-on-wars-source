package com.irondrone.entity;

import com.irondrone.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class JetWingEntity extends Entity implements GeoEntity, Markable {
    private static final double DRAG = 0.965;
    private static final double FALL = 0.07;
    private static final int LIES = 400;
    private static final int MOST = 1600;
    private static final EntityDataAccessor<String> DATA_JET = SynchedEntityData.defineId(JetWingEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Byte> DATA_SIDE = SynchedEntityData.defineId(JetWingEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_SWEEP = SynchedEntityData.defineId(JetWingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_MID = SynchedEntityData.defineId(JetWingEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_WAY = SynchedEntityData.defineId(JetWingEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_ATTITUDE = SynchedEntityData.defineId(JetWingEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_SPIN = SynchedEntityData.defineId(JetWingEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<CompoundTag> DATA_MARKINGS = SynchedEntityData.defineId(JetWingEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Markings markings = Markings.EMPTY;
    public float yaw;
    public float pitch;
    public float bank;
    public float yawO;
    public float pitchO;
    public float bankO;
    private Vector3f spin = new Vector3f();
    private boolean launched;
    private boolean down;
    private int downAt;

    public JetWingEntity(EntityType<? extends JetWingEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public JetWingEntity(Level level, Su24mEntity jet, int side, Vec3 mid, double sweep, Vec3 at, Vec3 way) {
        this((EntityType<? extends JetWingEntity>)ModEntities.JET_WING.get(), level);
        this.setPos(at.x, at.y - this.getBbHeight() / 2.0F, at.z);
        Vec3 out = jet.toWorld(new Vec3(side, 0.0, 0.0)).subtract(jet.toWorld(Vec3.ZERO));
        Vec3 v = way.add(out.scale(0.25)).add(0.0, 0.15, 0.0);
        float s = jet.getId() % 3 == 0 ? 0.8F : 1.1F;
        this.entityData.set(DATA_JET, jet.airframe().id());
        this.entityData.set(DATA_SIDE, (byte)side);
        this.setMarkings(jet.markings());
        this.entityData.set(DATA_SWEEP, (float)sweep);
        this.entityData.set(DATA_MID, mid.toVector3f());
        this.entityData.set(DATA_WAY, v.toVector3f());
        this.entityData.set(DATA_ATTITUDE, new Vector3f(jet.getYRot(), jet.getXRot(), jet.bankTold()));
        this.entityData.set(DATA_SPIN, new Vector3f(side * 7.0F * s, 11.0F * s, side * 26.0F * s));
        this.launch();
    }

    protected void defineSynchedData(Builder builder) {
        builder.define(DATA_JET, "su24m");
        builder.define(DATA_SIDE, (byte)1);
        builder.define(DATA_SWEEP, 0.0F);
        builder.define(DATA_MID, new Vector3f());
        builder.define(DATA_WAY, new Vector3f());
        builder.define(DATA_ATTITUDE, new Vector3f());
        builder.define(DATA_SPIN, new Vector3f());
        builder.define(DATA_MARKINGS, new CompoundTag());
    }

    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_MARKINGS.equals(key)) {
            this.markings = Markings.load((CompoundTag)this.entityData.get(DATA_MARKINGS));
        }
    }

    @Override
    public Markings markings() {
        return this.markings;
    }

    @Override
    public void setMarkings(Markings markings) {
        this.markings = markings;
        this.entityData.set(DATA_MARKINGS, markings.save());
    }

    @Override
    public boolean takesMarkings() {
        return false;
    }

    private void launch() {
        Vector3f v = (Vector3f)this.entityData.get(DATA_WAY);
        Vector3f a = (Vector3f)this.entityData.get(DATA_ATTITUDE);
        this.setDeltaMovement(v.x, v.y, v.z);
        this.yaw = this.yawO = a.x;
        this.pitch = this.pitchO = a.y;
        this.bank = this.bankO = a.z;
        this.spin = new Vector3f((Vector3fc)this.entityData.get(DATA_SPIN));
        this.launched = true;
    }

    public String jet() {
        return (String)this.entityData.get(DATA_JET);
    }

    public int side() {
        return (Byte)this.entityData.get(DATA_SIDE);
    }

    public float sweep() {
        return (Float)this.entityData.get(DATA_SWEEP);
    }

    public Vec3 mid() {
        return new Vec3((Vector3f)this.entityData.get(DATA_MID));
    }

    public void tick() {
        super.tick();
        if (!this.launched) {
            this.launch();
        }

        this.yawO = this.yaw;
        this.pitchO = this.pitch;
        this.bankO = this.bank;
        if (!this.down) {
            Vec3 v = this.getDeltaMovement();
            this.move(MoverType.SELF, v);
            this.yaw = this.yaw + this.spin.x;
            this.pitch = this.pitch + this.spin.y;
            this.bank = this.bank + this.spin.z;
            this.spin.mul(0.995F);
            this.setDeltaMovement(v.x * 0.965, v.y * 0.965 - 0.07, v.z * 0.965);
            if (this.onGround() || this.horizontalCollision) {
                this.down = true;
                this.downAt = this.tickCount;
                this.setDeltaMovement(Vec3.ZERO);
                if (this.level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.5, this.getZ(), 2, 1.5, 0.3, 1.5, 0.0);
                    server.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 0.5, this.getZ(), 25, 1.8, 0.4, 1.8, 0.04);
                    server.playSound(
                        null, this.getX(), this.getY(), this.getZ(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 2.5F, 0.8F
                    );
                    server.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 2.0F, 0.5F);
                }
            }
        } else {
            this.pitch = Mth.approachDegrees(this.pitch, Math.round(this.pitch / 180.0F) * 180.0F, 12.0F);
            this.bank = Mth.approachDegrees(this.bank, Math.round(this.bank / 180.0F) * 180.0F, 12.0F);
            if (this.level().isClientSide && this.random.nextInt(4) == 0) {
                this.level()
                    .addParticle(
                        ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        this.getX() + this.random.nextGaussian(),
                        this.getY() + 0.4,
                        this.getZ() + this.random.nextGaussian(),
                        0.0,
                        0.04,
                        0.0
                    );
            }
        }

        if (!this.level().isClientSide && (this.down && this.tickCount - this.downAt > 400 || this.tickCount > 1600)) {
            this.discard();
        }
    }

    public void registerControllers(ControllerRegistrar controllers) {
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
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

    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }
}
