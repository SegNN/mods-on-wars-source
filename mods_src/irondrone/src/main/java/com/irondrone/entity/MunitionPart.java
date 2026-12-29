package com.irondrone.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

public class MunitionPart extends PartEntity<GuidedMunition> {
    public final GuidedMunition.PartDef def;
    private final EntityDimensions size;

    public MunitionPart(GuidedMunition parent, GuidedMunition.PartDef def) {
        super(parent);
        this.def = def;
        this.size = EntityDimensions.scalable(def.width(), def.height());
        this.refreshDimensions();
    }

    protected void defineSynchedData(Builder builder) {
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    public boolean isPickable() {
        return ((GuidedMunition)this.getParent()).isPartActive(this.def);
    }

    public boolean canBeCollidedWith() {
        GuidedMunition m = (GuidedMunition)this.getParent();
        return m.isIdle() && !m.isPassenger() && !m.isRemoved() && m.isPartActive(this.def);
    }

    public boolean hurt(DamageSource source, float amount) {
        return !this.isInvulnerableTo(source) && ((GuidedMunition)this.getParent()).hurtPart(this, source, amount);
    }

    @Nullable
    public ItemStack getPickResult() {
        return ((GuidedMunition)this.getParent()).getPickResult();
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
