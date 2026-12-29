package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class FlareEntity extends Entity implements LightSource {
    public static final int BURN = 110;
    public static final int LIFE = 130;
    private static final float DYING = 18.0F;
    private static final double DRAG = 0.93;
    private static final double GRAVITY = 0.032;
    private static final EntityDataAccessor<Vector3f> DATA_LAUNCH = SynchedEntityData.defineId(FlareEntity.class, EntityDataSerializers.VECTOR3);
    private boolean launched;

    public FlareEntity(EntityType<? extends FlareEntity> type, Level level) {
        super(type, level);
    }

    public FlareEntity(Level level, Vec3 at, Vec3 velocity) {
        this((EntityType<? extends FlareEntity>)ModEntities.FLARE.get(), level);
        this.setPos(at);
        this.setDeltaMovement(velocity);
        this.entityData.set(DATA_LAUNCH, velocity.toVector3f());
        this.launched = true;
    }

    protected void defineSynchedData(Builder builder) {
        builder.define(DATA_LAUNCH, new Vector3f());
    }

    public boolean burning() {
        return this.tickCount < 110;
    }

    public float brightness(float partialTick) {
        return Mth.clamp((110 - this.tickCount - partialTick) / 18.0F, 0.0F, 1.0F);
    }

    public void tick() {
        super.tick();
        if (!this.launched) {
            Vector3f v = (Vector3f)this.entityData.get(DATA_LAUNCH);
            this.setDeltaMovement(v.x, v.y, v.z);
            this.launched = true;
        }

        Vec3 v = this.getDeltaMovement();
        this.move(MoverType.SELF, v);
        v = v.scale(0.93).add(0.0, -0.032, 0.0);
        if (this.onGround()) {
            v = new Vec3(v.x * 0.4, 0.0, v.z * 0.4);
        }

        this.setDeltaMovement(v);
        if (this.level().isClientSide) {
            ClientHooks.flareTick(this);
        } else if (this.tickCount > 130 || this.isInWater()) {
            this.discard();
        }
    }

    @Override
    public void lights(LightSource.Sink sink) {
        float b = this.brightness(0.0F);
        if (b > 0.0F) {
            sink.add(this.position(), Math.round(15.0F * b));
        }
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 230400.0;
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
