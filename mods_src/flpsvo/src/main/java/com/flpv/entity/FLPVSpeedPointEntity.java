package com.flpv.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

public class FLPVSpeedPointEntity extends Entity {
   private static final EntityDataAccessor<Integer> PLATFORM = SynchedEntityData.defineId(FLPVSpeedPointEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> BONUS_SECONDS = SynchedEntityData.defineId(FLPVSpeedPointEntity.class, EntityDataSerializers.INT);

   public FLPVSpeedPointEntity(EntityType<? extends FLPVSpeedPointEntity> var1, Level var2) {
      super(var1, var2);
      this.noPhysics = true;
      this.noCulling = true;
   }

   protected void defineSynchedData() {
      this.entityData.define(PLATFORM, -1);
      this.entityData.define(BONUS_SECONDS, 0);
   }

   public int getPlatformId() {
      return (Integer)this.entityData.get(PLATFORM);
   }

   public int getBonusSeconds() {
      return (Integer)this.entityData.get(BONUS_SECONDS);
   }

   public void setup(int var1, int var2) {
      this.entityData.set(PLATFORM, var1);
      this.entityData.set(BONUS_SECONDS, var2);
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public InteractionResult interact(Player var1, InteractionHand var2) {
      if (!this.level().isClientSide) {
         this.discard();
      }

      return InteractionResult.PASS;
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isInvulnerable() {
      return true;
   }

   public boolean hurt(DamageSource var1, float var2) {
      return false;
   }

   public boolean skipAttackInteraction(Entity var1) {
      return true;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void readAdditionalSaveData(CompoundTag var1) {
   }

   protected void addAdditionalSaveData(CompoundTag var1) {
   }
}
