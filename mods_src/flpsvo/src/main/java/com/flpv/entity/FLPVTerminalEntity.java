package com.flpv.entity;

import com.flpv.data.FLPVTeam;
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
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class FLPVTerminalEntity extends Entity implements GeoEntity {
   private static final EntityDataAccessor<Integer> TEAM = SynchedEntityData.defineId(FLPVTerminalEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PLATFORM = SynchedEntityData.defineId(FLPVTerminalEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<String> TITLE = SynchedEntityData.defineId(FLPVTerminalEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(FLPVTerminalEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PCT = SynchedEntityData.defineId(FLPVTerminalEntity.class, EntityDataSerializers.INT);
   public static final int STATE_FREE = 0;
   public static final int STATE_BUILDING = 1;
   public static final int STATE_ACTIVE = 2;
   public static final int STATE_DESTROYED = 3;
   public static final int STATE_REPAIRING = 4;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public FLPVTerminalEntity(EntityType<? extends FLPVTerminalEntity> var1, Level var2) {
      super(var1, var2);
      this.noCulling = true;
   }

   protected void defineSynchedData() {
      this.entityData.define(TEAM, FLPVTeam.NONE.ordinal());
      this.entityData.define(PLATFORM, -1);
      this.entityData.define(TITLE, "");
      this.entityData.define(STATE, 0);
      this.entityData.define(PCT, 0);
   }

   public String getTitle() {
      return (String)this.entityData.get(TITLE);
   }

   public int getStatusState() {
      return (Integer)this.entityData.get(STATE);
   }

   public int getPct() {
      return (Integer)this.entityData.get(PCT);
   }

   public void setStatus(String var1, int var2, int var3) {
      this.entityData.set(TITLE, var1 == null ? "" : var1);
      this.entityData.set(STATE, var2);
      this.entityData.set(PCT, Math.max(0, Math.min(100, var3)));
   }

   public FLPVTeam getSide() {
      return FLPVTeam.byId((Integer)this.entityData.get(TEAM));
   }

   public void setSide(FLPVTeam var1) {
      this.entityData.set(TEAM, var1 == null ? FLPVTeam.NONE.ordinal() : var1.ordinal());
   }

   public int getPlatformId() {
      return (Integer)this.entityData.get(PLATFORM);
   }

   public void setPlatformId(int var1) {
      this.entityData.set(PLATFORM, var1);
   }

   protected void readAdditionalSaveData(CompoundTag var1) {
      this.setSide(FLPVTeam.byId(var1.getInt("Team")));
      this.setPlatformId(var1.contains("Platform") ? var1.getInt("Platform") : -1);
   }

   protected void addAdditionalSaveData(CompoundTag var1) {
      var1.putInt("Team", this.getSide().ordinal());
      var1.putInt("Platform", this.getPlatformId());
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         this.discard();
      }
   }

   public InteractionResult interact(Player var1, InteractionHand var2) {
      return InteractionResult.PASS;
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean canBeCollidedWith() {
      return true;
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

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
