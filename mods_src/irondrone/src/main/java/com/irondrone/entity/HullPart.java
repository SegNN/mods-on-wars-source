package com.irondrone.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

public class HullPart<T extends Entity> extends PartEntity<T> {
    public double forward;
    public double right;
    public double up;
    private EntityDimensions size;

    public HullPart(T parent, double forward, double right, float width, float height) {
        super(parent);
        this.forward = forward;
        this.right = right;
        this.size = EntityDimensions.scalable(width, height);
        this.refreshDimensions();
    }

    public void place(double forward, double right, double up, float width, float height) {
        this.forward = forward;
        this.place(right, up, width, height);
    }

    public void place(double right, double up, float width, float height) {
        this.right = right;
        this.up = up;
        this.size = EntityDimensions.scalable(width, height);
        this.refreshDimensions();
    }

    public static boolean of(Entity entity, Entity vehicle) {
        return entity instanceof HullPart<?> part && part.getParent() == vehicle;
    }

    protected void defineSynchedData(Builder builder) {
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    public boolean canBeCollidedWith() {
        return true;
    }

    public boolean isPickable() {
        return !this.getParent().isRemoved();
    }

    public boolean hurt(DamageSource source, float amount) {
        return !this.isInvulnerableTo(source) && !source.is(DamageTypeTags.IS_EXPLOSION) && this.getParent().hurt(source, amount);
    }

    @Nullable
    public ItemStack getPickResult() {
        return this.getParent().getPickResult();
    }

    public boolean is(Entity entity) {
        return this == entity || this.getParent() == entity;
    }

    public EntityDimensions getDimensions(Pose pose) {
        return this.size;
    }

    public boolean shouldBeSaved() {
        return false;
    }
}
