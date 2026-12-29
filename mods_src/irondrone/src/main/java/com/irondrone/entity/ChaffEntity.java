package com.irondrone.entity;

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

public class ChaffEntity extends Entity {
    public static final int LIFE = 170;
    public static final int BLOOM = 12;
    public static final int THINNING = 45;
    private static final double DRAG = 0.8;
    private static final double FALL = 0.01;
    private static final double SINK = 0.03;
    private static final EntityDataAccessor<Vector3f> DATA_LAUNCH = SynchedEntityData.defineId(ChaffEntity.class, EntityDataSerializers.VECTOR3);
    private boolean launched;

    public ChaffEntity(EntityType<? extends ChaffEntity> type, Level level) {
        super(type, level);
    }

    public ChaffEntity(Level level, Vec3 at, Vec3 velocity) {
        this((EntityType<? extends ChaffEntity>)ModEntities.CHAFF.get(), level);
        this.setPos(at);
        this.setDeltaMovement(velocity);
        this.entityData.set(DATA_LAUNCH, velocity.toVector3f());
        this.launched = true;
    }

    protected void defineSynchedData(Builder builder) {
        builder.define(DATA_LAUNCH, new Vector3f());
    }

    public boolean dense() {
        return this.tickCount < 125;
    }

    public float spread(float partialTick) {
        float t = Math.min(1.0F, (this.tickCount + partialTick) / 12.0F);
        return 1.0F - (1.0F - t) * (1.0F - t);
    }

    public float fade(float partialTick) {
        return Mth.clamp((170 - this.tickCount - partialTick) / 45.0F, 0.0F, 1.0F);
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
        this.setDeltaMovement(v.x * 0.8, Math.max(-0.03, v.y * 0.8 - 0.01), v.z * 0.8);
        if (!this.level().isClientSide && this.tickCount > 170) {
            this.discard();
        }
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 65536.0;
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
