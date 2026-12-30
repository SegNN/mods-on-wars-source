package com.flpv.mixin;

import com.flpv.compat.c4.FLPVC4Body;
import com.flpv.compat.c4.FLPVC4Charge;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.example.remotec4.entity.C4ChargeEntity"},
   remap = false
)
public abstract class AllahC4ChargeMixin implements FLPVC4Charge {
   @Shadow
   @Final
   private static EntityDataAccessor<Boolean> STUCK;
   @Shadow
   @Final
   private static EntityDataAccessor<Integer> STUCK_ENTITY;
   @Shadow
   @Final
   private static EntityDataAccessor<Byte> SUPPORT_FACE;
   @Shadow
   @Final
   private static EntityDataAccessor<Float> OFFSET_X;
   @Shadow
   @Final
   private static EntityDataAccessor<Float> OFFSET_Y;
   @Shadow
   @Final
   private static EntityDataAccessor<Float> OFFSET_Z;
   @Shadow
   @Final
   private static EntityDataAccessor<Float> STUCK_YAW;
   @Shadow
   @Final
   private static EntityDataAccessor<Float> STUCK_PITCH;
   @Shadow
   @Final
   private static EntityDataAccessor<Optional<UUID>> VEHICLE_TARGET;
   @Unique
   private float flpv$framePitch = 90.0F;

   @Unique
   private Entity flpv$self() {
      return (Entity)(Object)this;
   }

   @Unique
   private SynchedEntityData flpv$data() {
      return this.flpv$self().getEntityData();
   }

   @Override
   public boolean flpv$stuck() {
      return (Boolean)this.flpv$data().get(STUCK);
   }

   @Override
   public void flpv$setStuck(boolean var1) {
      this.flpv$data().set(STUCK, var1);
   }

   @Override
   public int flpv$stuckEntity() {
      return (Integer)this.flpv$data().get(STUCK_ENTITY);
   }

   @Override
   public void flpv$setStuckEntity(int var1) {
      this.flpv$data().set(STUCK_ENTITY, var1);
   }

   @Override
   public boolean flpv$vehicleAttached() {
      return ((Optional)this.flpv$data().get(VEHICLE_TARGET)).isPresent();
   }

   @Override
   public int flpv$supportFace() {
      return (Byte)this.flpv$data().get(SUPPORT_FACE);
   }

   @Override
   public float flpv$offsetX() {
      return (Float)this.flpv$data().get(OFFSET_X);
   }

   @Override
   public float flpv$offsetY() {
      return (Float)this.flpv$data().get(OFFSET_Y);
   }

   @Override
   public float flpv$offsetZ() {
      return (Float)this.flpv$data().get(OFFSET_Z);
   }

   @Override
   public void flpv$setOffsets(float var1, float var2, float var3) {
      this.flpv$data().set(OFFSET_X, var1);
      this.flpv$data().set(OFFSET_Y, var2);
      this.flpv$data().set(OFFSET_Z, var3);
   }

   @Override
   public void flpv$setStuckAngles(float var1, float var2) {
      this.flpv$data().set(STUCK_YAW, var1);
      this.flpv$data().set(STUCK_PITCH, var2);
   }

   @Inject(
      method = {"stick(DDDLnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)V"},
      at = {@At("RETURN")},
      require = 0
   )
   private void flpv$stuckToBody(double var1, double var3, double var5, Vec3 var7, Entity var8, BlockPos var9, Direction var10, CallbackInfo var11) {
      try {
         if (var8 instanceof LivingEntity) {
            FLPVC4Body.onStuck(this.flpv$self(), this, var8, new Vec3(var1, var3, var5), var7);
         }
      } catch (Throwable var13) {
      }
   }

   @Inject(
      method = {"tick", "m_8119_"},
      at = {@At("HEAD")},
      require = 0
   )
   private void flpv$followBefore(CallbackInfo var1) {
      try {
         FLPVC4Body.tick(this.flpv$self(), this);
      } catch (Throwable var3) {
      }
   }

   @Inject(
      method = {"tick", "m_8119_"},
      at = {@At("RETURN")},
      require = 0
   )
   private void flpv$followAfter(CallbackInfo var1) {
      try {
         LivingEntity var2 = FLPVC4Body.bodyOf(this.flpv$self(), this);
         if (var2 != null && var2.isAlive() && !var2.isRemoved()) {
            this.flpv$self().setPos(FLPVC4Body.pose(this, var2, 1.0F).position());
         }
      } catch (Throwable var3) {
      }
   }

   @Inject(
      method = {"readAdditionalSaveData", "m_7378_"},
      at = {@At("RETURN")},
      require = 0
   )
   private void flpv$afterLoad(CompoundTag var1, CallbackInfo var2) {
      try {
         FLPVC4Body.afterLoad(this.flpv$self(), this);
      } catch (Throwable var4) {
      }
   }

   @Inject(
      method = {"isPickable", "m_6087_"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$notPickableOnBody(CallbackInfoReturnable<Boolean> var1) {
      try {
         if (FLPVC4Body.onBody(this.flpv$self(), this)) {
            var1.setReturnValue(false);
         }
      } catch (Throwable var3) {
      }
   }

   @Inject(
      method = {"getEntityAttachmentRenderOffset"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$renderOffset(float var1, CallbackInfoReturnable<Vec3> var2) {
      try {
         LivingEntity var3 = FLPVC4Body.bodyOf(this.flpv$self(), this);
         if (var3 == null || !var3.isAlive()) {
            return;
         }

         Entity var4 = this.flpv$self();
         Vec3 var5 = FLPVC4Body.pose(this, var3, var1).position();
         Vec3 var6 = new Vec3(
            Mth.lerp(var1, var4.xo, var4.getX()),
            Mth.lerp(var1, var4.yo, var4.getY()),
            Mth.lerp(var1, var4.zo, var4.getZ())
         );
         var2.setReturnValue(var5.subtract(var6));
      } catch (Throwable var7) {
      }
   }

   @Inject(
      method = {"getAttachedEntityYaw"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$renderYaw(float var1, CallbackInfoReturnable<Float> var2) {
      try {
         LivingEntity var3 = FLPVC4Body.bodyOf(this.flpv$self(), this);
         if (var3 == null || !var3.isAlive()) {
            return;
         }

         FLPVC4Body.BodyPose var4 = FLPVC4Body.pose(this, var3, var1);
         this.flpv$framePitch = var4.pitch();
         var2.setReturnValue(var4.yaw());
      } catch (Throwable var5) {
      }
   }

   @Inject(
      method = {"getStuckPitch"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$renderPitch(CallbackInfoReturnable<Float> var1) {
      try {
         if (!this.flpv$self().level().isClientSide) {
            return;
         }

         LivingEntity var2 = FLPVC4Body.bodyOf(this.flpv$self(), this);
         if (var2 != null && var2.isAlive()) {
            var1.setReturnValue(this.flpv$framePitch);
         }
      } catch (Throwable var3) {
      }
   }
}
