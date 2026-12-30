package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.common.item.RebBatteryItem;
import com.fullfud.fullfud.core.FullfudRegistries;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.animation.Animation.LoopType;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class RebEmitterEntity extends Entity implements GeoEntity {
   private static final EntityDataAccessor<Boolean> DATA_HAS_BATTERY = SynchedEntityData.defineId(RebEmitterEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> DATA_CHARGE_TICKS = SynchedEntityData.defineId(RebEmitterEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> DATA_STARTUP_DONE = SynchedEntityData.defineId(RebEmitterEntity.class, EntityDataSerializers.BOOLEAN);
   private static final RawAnimation START_ANIMATION = RawAnimation.begin().then("animation.reb.start", LoopType.PLAY_ONCE);
   private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("animation.reb.idle");
   private static final int STARTUP_DURATION_TICKS = 60;
   private ItemStack battery = ItemStack.EMPTY;
   private int chargeTicks;
   private boolean fallingFromSupport;
   private boolean wasOnGround;
   private int energyTickCounter;
   private int startupTicks;
   private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

   public RebEmitterEntity(EntityType<? extends RebEmitterEntity> type, Level level) {
      super(type, level);
      this.blocksBuilding = true;
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_HAS_BATTERY, false);
      this.entityData.define(DATA_CHARGE_TICKS, 0);
      this.entityData.define(DATA_STARTUP_DONE, false);
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         Vec3 motion = this.getDeltaMovement();
         this.setDeltaMovement(0.0, motion.y, 0.0);
         if (this.wasOnGround && !this.onGround()) {
            this.fallingFromSupport = true;
         }

         if (this.fallingFromSupport && this.onGround()) {
            this.dropContents();
            this.discard();
         }

         this.updateStartup();
         this.drainEnergy();
      }

      this.wasOnGround = this.onGround();
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.contains("Battery")) {
         this.battery = ItemStack.of(tag.getCompound("Battery"));
         this.chargeTicks = tag.getInt("ChargeTicks");
         this.entityData.set(DATA_HAS_BATTERY, true);
         this.entityData.set(DATA_CHARGE_TICKS, this.chargeTicks);
      }

      this.startupTicks = tag.getInt("StartupTicks");
      boolean startupDone = tag.getBoolean("StartupDone");
      this.entityData.set(DATA_STARTUP_DONE, startupDone);
      if (startupDone) {
         this.startupTicks = 60;
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      if (this.hasBattery()) {
         tag.put("Battery", this.battery.save(new CompoundTag()));
         tag.putInt("ChargeTicks", this.chargeTicks);
      }

      tag.putInt("StartupTicks", this.startupTicks);
      tag.putBoolean("StartupDone", (Boolean)this.entityData.get(DATA_STARTUP_DONE));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.level().isClientSide && this.isAlive()) {
         this.dropContents();
         this.discard();
         return true;
      } else {
         return false;
      }
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isPickable() {
      return true;
   }

   public boolean isAttackable() {
      return true;
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      ItemStack heldItem = player.getItemInHand(hand);
      if (!this.hasBattery() && heldItem.getItem() == FullfudRegistries.REB_BATTERY_ITEM.get()) {
         if (!this.level().isClientSide) {
            this.insertBattery(heldItem, player);
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else if (player.isCrouching() && this.hasBattery() && heldItem.isEmpty()) {
         if (!this.level().isClientSide) {
            ItemStack extracted = this.removeBattery();
            if (!extracted.isEmpty() && !player.addItem(extracted)) {
               this.spawnAtLocation(extracted, 0.25F);
            }
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else {
         return InteractionResult.PASS;
      }
   }

   public boolean hasBattery() {
      return (Boolean)this.entityData.get(DATA_HAS_BATTERY);
   }

   public int getChargeTicks() {
      return (Integer)this.entityData.get(DATA_CHARGE_TICKS);
   }

   private void insertBattery(ItemStack stack, Player player) {
      ItemStack single = stack.copy();
      single.setCount(1);
      this.chargeTicks = RebBatteryItem.getChargeTicks(single);
      RebBatteryItem.setChargeTicks(single, this.chargeTicks);
      this.battery = single;
      this.syncBatteryState(true, this.chargeTicks);
      this.energyTickCounter = 0;
      if (!player.getAbilities().instabuild) {
         stack.shrink(1);
      }
   }

   private ItemStack removeBattery() {
      if (!this.hasBattery()) {
         return ItemStack.EMPTY;
      } else {
         ItemStack result = this.battery.copy();
         RebBatteryItem.setChargeTicks(result, this.chargeTicks);
         this.clearBattery();
         return result;
      }
   }

   private void clearBattery() {
      this.battery = ItemStack.EMPTY;
      this.chargeTicks = 0;
      this.syncBatteryState(false, 0);
      this.energyTickCounter = 0;
   }

   private void dropContents() {
      if (!this.level().isClientSide) {
         this.spawnAtLocation(new ItemStack((ItemLike)FullfudRegistries.REB_EMITTER_ITEM.get()));
         if (this.hasBattery()) {
            ItemStack dropBattery = this.removeBattery();
            if (!dropBattery.isEmpty()) {
               this.spawnAtLocation(dropBattery);
            }
         }
      }
   }

   private void drainEnergy() {
      if (this.hasBattery()) {
         this.energyTickCounter++;
         if (this.energyTickCounter >= 20) {
            this.energyTickCounter = 0;
            this.setChargeTicks(Math.max(0, this.chargeTicks - 20));
            if (this.chargeTicks <= 0) {
               ItemStack discharged = this.removeBattery();
               if (!discharged.isEmpty()) {
                  this.spawnAtLocation(discharged);
               }
            }
         }
      }
   }

   private void setChargeTicks(int value) {
      this.chargeTicks = value;
      this.entityData.set(DATA_CHARGE_TICKS, this.chargeTicks);
   }

   private void syncBatteryState(boolean hasBattery, int charge) {
      this.entityData.set(DATA_HAS_BATTERY, hasBattery);
      this.entityData.set(DATA_CHARGE_TICKS, charge);
   }

   private void updateStartup() {
      if (!(Boolean)this.entityData.get(DATA_STARTUP_DONE)) {
         this.startupTicks++;
         if (this.startupTicks >= 60) {
            this.startupTicks = 60;
            this.entityData.set(DATA_STARTUP_DONE, true);
         }
      }
   }

   public boolean hasFinishedStartup() {
      return (Boolean)this.entityData.get(DATA_STARTUP_DONE);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(new AnimationController[]{new AnimationController(this, "reb", 0, state -> {
         if (!this.hasFinishedStartup()) {
            state.setAndContinue(START_ANIMATION);
         } else {
            state.setAndContinue(IDLE_ANIMATION);
         }

         return PlayState.CONTINUE;
      })});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.animationCache;
   }
}
