package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.common.item.Fp5FlamingoItem;
import com.fullfud.fullfud.common.item.MonitorItem;
import com.fullfud.fullfud.core.FullfudRegistries;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class Fp5LauncherEntity extends Entity implements GeoEntity {
   public static final float SCALE = 2.25F;
   private static final String TAG_STORED_FLAMINGO = "StoredFlamingo";
   private static final float HITBOX_WIDTH = 2.53125F;
   private static final float HITBOX_LENGTH = 16.453125F;
   public static final double RAIL_LENGTH = 16.453125;
   private static final float HITBOX_HEIGHT = 6.1875F;
   private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
   private int storedFlamingoId = -1;
   private UUID storedFlamingoUuid;
   private boolean destroying;

   public Fp5LauncherEntity(EntityType<? extends Fp5LauncherEntity> type, Level level) {
      super(type, level);
      this.blocksBuilding = true;
      this.noPhysics = true;
      this.setNoGravity(true);
      this.updateBoundingBox();
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.hasUUID("StoredFlamingo")) {
         this.storedFlamingoUuid = tag.getUUID("StoredFlamingo");
      }

      this.updateBoundingBox();
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      if (this.storedFlamingoUuid != null) {
         tag.putUUID("StoredFlamingo", this.storedFlamingoUuid);
      }
   }

   public void tick() {
      super.tick();
      this.setDeltaMovement(Vec3.ZERO);
      this.resolveStoredFlamingo();
      this.updateBoundingBox();
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (this.level() instanceof ServerLevel serverLevel) {
         if (held.getItem() instanceof Fp5FlamingoItem missileItem) {
            if (this.hasFlamingo()) {
               return InteractionResult.FAIL;
            } else {
               Fp5FlamingoEntity flamingo = missileItem.createMissile(serverLevel, held);
               if (flamingo == null) {
                  return InteractionResult.FAIL;
               } else {
                  flamingo.mountLauncher(this);
                  serverLevel.addFreshEntity(flamingo);
                  if (player instanceof ServerPlayer serverPlayer) {
                     flamingo.assignOwner(serverPlayer);
                  }

                  this.setStoredFlamingo(flamingo);
                  if (!player.getAbilities().instabuild) {
                     held.shrink(1);
                  }

                  return InteractionResult.sidedSuccess(this.level().isClientSide);
               }
            }
         } else if (held.getItem() instanceof MonitorItem) {
            Fp5FlamingoEntity flamingo = this.getStoredFlamingo();
            if (flamingo != null && player instanceof ServerPlayer serverPlayer) {
               MonitorItem.linkAndOpenFp5Monitor(serverPlayer, held, flamingo);
               return InteractionResult.sidedSuccess(this.level().isClientSide);
            } else {
               return InteractionResult.FAIL;
            }
         } else if (player.isShiftKeyDown() && held.isEmpty() && this.hasFlamingo()) {
            this.ejectStoredFlamingo(player);
            return InteractionResult.sidedSuccess(this.level().isClientSide);
         } else {
            return InteractionResult.PASS;
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   public boolean isPickable() {
      return true;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isAttackable() {
      return true;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.level().isClientSide && this.isAlive() && !this.destroying) {
         this.destroying = true;
         Fp5FlamingoEntity mounted = this.getStoredFlamingo();
         if (mounted != null) {
            this.storedFlamingoUuid = null;
            this.storedFlamingoId = -1;
            mounted.detonateMounted();
         }

         this.dropSelf();
         this.discard();
         return true;
      } else {
         return false;
      }
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide && reason.shouldDestroy() && !this.destroying) {
         this.destroying = true;
         Fp5FlamingoEntity mounted = this.getStoredFlamingo();
         if (mounted != null) {
            this.clearStoredFlamingo();
            mounted.detonateMounted();
         }
      }

      super.remove(reason);
   }

   public void refreshLauncherBounds() {
      this.updateBoundingBox();
   }

   protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
   }

   public AABB getBoundingBoxForCulling() {
      return super.getBoundingBoxForCulling().inflate(2.25, 1.125, 2.25);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.animationCache;
   }

   void onStoredFlamingoRemoved(Fp5FlamingoEntity flamingo) {
      if (flamingo != null) {
         if (this.storedFlamingoUuid != null && this.storedFlamingoUuid.equals(flamingo.getUUID()) || this.storedFlamingoId == flamingo.getId()) {
            this.clearStoredFlamingo();
         }
      }
   }

   private boolean hasFlamingo() {
      return this.getStoredFlamingo() != null;
   }

   private void resolveStoredFlamingo() {
      if (this.storedFlamingoId > 0) {
         if (this.level().getEntity(this.storedFlamingoId) instanceof Fp5FlamingoEntity flamingo
            && flamingo.isAlive()
            && flamingo.isOnLauncher()
            && this.getUUID().equals(flamingo.getLauncherUuid())) {
            return;
         }

         this.storedFlamingoId = -1;
      }

      if (this.storedFlamingoUuid != null && this.level() instanceof ServerLevel serverLevel) {
         if (serverLevel.getEntity(this.storedFlamingoUuid) instanceof Fp5FlamingoEntity flamingo
            && flamingo.isAlive()
            && flamingo.isOnLauncher()
            && this.getUUID().equals(flamingo.getLauncherUuid())) {
            this.storedFlamingoId = flamingo.getId();
         } else {
            this.storedFlamingoUuid = null;
         }
      }
   }

   private Fp5FlamingoEntity getStoredFlamingo() {
      if (this.storedFlamingoId > 0) {
         if (this.level().getEntity(this.storedFlamingoId) instanceof Fp5FlamingoEntity flamingo
            && flamingo.isAlive()
            && flamingo.isOnLauncher()
            && this.getUUID().equals(flamingo.getLauncherUuid())) {
            return flamingo;
         }

         this.storedFlamingoId = -1;
      }

      if (this.storedFlamingoUuid != null && this.level() instanceof ServerLevel serverLevel) {
         if (serverLevel.getEntity(this.storedFlamingoUuid) instanceof Fp5FlamingoEntity flamingo
            && flamingo.isAlive()
            && flamingo.isOnLauncher()
            && this.getUUID().equals(flamingo.getLauncherUuid())) {
            this.storedFlamingoId = flamingo.getId();
            return flamingo;
         }

         this.storedFlamingoUuid = null;
      }

      return null;
   }

   public void setStoredFlamingo(Fp5FlamingoEntity flamingo) {
      this.storedFlamingoId = flamingo.getId();
      this.storedFlamingoUuid = flamingo.getUUID();
   }

   private void clearStoredFlamingo() {
      this.storedFlamingoId = -1;
      this.storedFlamingoUuid = null;
   }

   private void ejectStoredFlamingo(Player player) {
      Fp5FlamingoEntity flamingo = this.getStoredFlamingo();
      if (flamingo != null && flamingo.canAccess(player)) {
         ItemStack stack = flamingo.createItemStack();
         if (!player.addItem(stack)) {
            this.spawnAtLocation(stack);
         }

         flamingo.suppressItemDrop();
         flamingo.discard();
         this.clearStoredFlamingo();
      }
   }

   private void dropStoredFlamingoAsItem() {
      Fp5FlamingoEntity flamingo = this.getStoredFlamingo();
      if (flamingo != null) {
         this.spawnAtLocation(flamingo.createItemStack());
         flamingo.suppressItemDrop();
         flamingo.discard();
         this.clearStoredFlamingo();
      }
   }

   private void dropSelf() {
      this.spawnAtLocation(new ItemStack((ItemLike)FullfudRegistries.FP5_LAUNCHER_ITEM.get()));
   }

   private void updateBoundingBox() {
      float halfWidth = 1.265625F;
      float halfLength = 8.2265625F;
      Vec3 center = this.position();
      double yawRad = Math.toRadians(this.getYRot());
      double cos = Math.cos(yawRad);
      double sin = Math.sin(yawRad);
      Vec3[] corners = new Vec3[]{
         new Vec3(-1.265625, 0.0, -8.2265625), new Vec3(1.265625, 0.0, -8.2265625), new Vec3(1.265625, 0.0, 8.2265625), new Vec3(-1.265625, 0.0, 8.2265625)
      };
      double minX = Double.POSITIVE_INFINITY;
      double minZ = Double.POSITIVE_INFINITY;
      double maxX = Double.NEGATIVE_INFINITY;
      double maxZ = Double.NEGATIVE_INFINITY;

      for (Vec3 corner : corners) {
         double rotX = corner.x * cos - corner.z * sin;
         double rotZ = corner.x * sin + corner.z * cos;
         minX = Math.min(minX, center.x + rotX);
         minZ = Math.min(minZ, center.z + rotZ);
         maxX = Math.max(maxX, center.x + rotX);
         maxZ = Math.max(maxZ, center.z + rotZ);
      }

      this.setBoundingBox(new AABB(minX, this.getY(), minZ, maxX, this.getY() + 6.1875, maxZ));
   }
}
