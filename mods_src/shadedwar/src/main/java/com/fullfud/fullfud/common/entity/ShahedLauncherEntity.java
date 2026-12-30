package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.common.item.MonitorItem;
import com.fullfud.fullfud.common.item.ShahedDroneItem;
import com.fullfud.fullfud.common.item.ShahedStrikePlannerItem;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.ShahedLinkPacket;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ShahedLauncherEntity extends Entity implements GeoEntity {
   public static final float SCALE = 1.25F;
   private static final EntityDimensions LAUNCHER_SIZE = EntityDimensions.scalable(1.25F, 1.25F);
   private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
   private int storedDroneId = -1;
   private UUID storedDroneUuid;

   public ShahedLauncherEntity(EntityType<? extends ShahedLauncherEntity> type, Level level) {
      super(type, level);
      this.blocksBuilding = true;
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.hasUUID("StoredDrone")) {
         this.storedDroneUuid = tag.getUUID("StoredDrone");
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      if (this.storedDroneUuid != null) {
         tag.putUUID("StoredDrone", this.storedDroneUuid);
      }
   }

   public void tick() {
      super.tick();
      this.setDeltaMovement(Vec3.ZERO);
      this.resolveStoredDrone();
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (this.level() instanceof ServerLevel serverLevel) {
         if (held.getItem() instanceof ShahedDroneItem droneItem) {
            if (this.hasDrone()) {
               return InteractionResult.FAIL;
            } else {
               ShahedDroneEntity drone = droneItem.createDrone(serverLevel);
               if (drone == null) {
                  return InteractionResult.PASS;
               } else {
                  drone.setColor(droneItem.getColor());
                  drone.setSpeedScale(droneItem.getSpeedScale());
                  drone.mountLauncher(this);
                  serverLevel.addFreshEntity(drone);
                  if (player instanceof ServerPlayer serverPlayer) {
                     drone.assignOwner(serverPlayer);
                  }

                  this.setStoredDrone(drone);
                  if (!player.getAbilities().instabuild) {
                     held.shrink(1);
                  }

                  return InteractionResult.sidedSuccess(this.level().isClientSide);
               }
            }
         } else if (held.getItem() instanceof ShahedStrikePlannerItem) {
            ShahedDroneEntity drone = this.getStoredDrone();
            if (drone == null) {
               return InteractionResult.FAIL;
            } else {
               if (player instanceof ServerPlayer serverPlayer) {
                  ShahedStrikePlannerItem.open(serverPlayer, drone, held);
               }

               return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
         } else if (held.getItem() instanceof MonitorItem) {
            if (!this.hasDrone()) {
               return InteractionResult.FAIL;
            } else {
               this.launchStoredDrone(player, held);
               return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
         } else if (player.isShiftKeyDown() && held.isEmpty() && this.hasDrone()) {
            this.ejectStoredDrone(player);
            return InteractionResult.sidedSuccess(this.level().isClientSide);
         } else {
            return InteractionResult.PASS;
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   public boolean isPickable() {
      return true;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.level().isClientSide && this.isAlive()) {
         this.dropStoredDroneAsItem();
         this.dropSelf();
         this.discard();
         return true;
      } else {
         return false;
      }
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide && reason.shouldDestroy()) {
         this.dropStoredDroneAsItem();
      }

      super.remove(reason);
   }

   private boolean hasDrone() {
      return this.getStoredDrone() != null;
   }

   private void resolveStoredDrone() {
      if (this.storedDroneId <= 0) {
         if (this.storedDroneUuid != null && this.level() instanceof ServerLevel serverLevel) {
            if (serverLevel.getEntity(this.storedDroneUuid) instanceof ShahedDroneEntity drone) {
               this.storedDroneId = drone.getId();
            } else {
               this.storedDroneUuid = null;
            }
         }
      }
   }

   private ShahedDroneEntity getStoredDrone() {
      if (this.storedDroneId > 0) {
         if (this.level().getEntity(this.storedDroneId) instanceof ShahedDroneEntity drone
            && drone.isOnLauncher()
            && drone.getLauncherUuid() != null
            && drone.getLauncherUuid().equals(this.getUUID())) {
            return drone;
         }

         this.storedDroneId = -1;
      }

      if (this.storedDroneUuid != null && this.level() instanceof ServerLevel serverLevel) {
         if (serverLevel.getEntity(this.storedDroneUuid) instanceof ShahedDroneEntity drone
            && drone.isOnLauncher()
            && drone.getLauncherUuid() != null
            && drone.getLauncherUuid().equals(this.getUUID())) {
            this.storedDroneId = drone.getId();
            return drone;
         }

         this.storedDroneUuid = null;
      }

      return null;
   }

   private void setStoredDrone(ShahedDroneEntity drone) {
      this.storedDroneId = drone.getId();
      this.storedDroneUuid = drone.getUUID();
   }

   private void clearStoredDrone() {
      this.storedDroneId = -1;
      this.storedDroneUuid = null;
   }

   private void launchStoredDrone(Player player, ItemStack monitorStack) {
      ShahedDroneEntity drone = this.getStoredDrone();
      if (drone != null) {
         if (player instanceof ServerPlayer serverPlayer && !drone.assignOwner(serverPlayer)) {
            player.displayClientMessage(Component.translatable("message.fullfud.monitor.in_use"), true);
         } else {
            drone.launchFromLauncher(this);
            MonitorItem.setLinkedDrone(monitorStack, drone.getUUID());
            if (player instanceof ServerPlayer serverPlayer) {
               FullfudNetwork.getChannel().send(PacketDistributor.PLAYER.with(() -> serverPlayer), new ShahedLinkPacket(drone.getUUID(), true));
            }

            String msgKey = drone instanceof Shahed238DroneEntity ? "message.fullfud.monitor.linked_238" : "message.fullfud.monitor.linked";
            player.displayClientMessage(Component.translatable(msgKey), true);
            this.clearStoredDrone();
         }
      }
   }

   private void ejectStoredDrone(Player player) {
      ShahedDroneEntity drone = this.getStoredDrone();
      if (drone != null && !drone.getOwnerUUID().filter(id -> !id.equals(player.getUUID())).isPresent()) {
         ItemStack stack = drone.createItemStack();
         if (!player.addItem(stack)) {
            this.spawnAtLocation(stack);
         }

         drone.discard();
         this.clearStoredDrone();
      }
   }

   private void dropStoredDroneAsItem() {
      ShahedDroneEntity drone = this.getStoredDrone();
      if (drone != null) {
         ItemStack stack = drone.createItemStack();
         this.spawnAtLocation(stack);
         drone.discard();
         this.clearStoredDrone();
      }
   }

   private void dropSelf() {
      this.spawnAtLocation(new ItemStack((ItemLike)FullfudRegistries.SHAHED_LAUNCHER_ITEM.get()));
   }

   public EntityDimensions getDimensions(Pose pose) {
      return LAUNCHER_SIZE;
   }

   public AABB getBoundingBoxForCulling() {
      return super.getBoundingBoxForCulling().inflate(2.5, 1.875, 2.5);
   }

   protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.animationCache;
   }
}
