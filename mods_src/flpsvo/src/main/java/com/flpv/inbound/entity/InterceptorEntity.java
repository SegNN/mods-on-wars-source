package com.flpv.inbound.entity;

import com.flpv.inbound.defense.Interceptor;
import com.flpv.inbound.guidance.FlightController;
import com.flpv.inbound.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import org.jetbrains.annotations.Nullable;

public class InterceptorEntity extends Entity implements IEntityAdditionalSpawnData {
   @Nullable
   private Interceptor flight;
   private int age;
   private final ArrivalQueue arrivals = new ArrivalQueue();

   public InterceptorEntity(EntityType<? extends InterceptorEntity> var1, Level var2) {
      super(var1, var2);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   public static InterceptorEntity of(ServerLevel var0, Interceptor var1) {
      InterceptorEntity var2 = new InterceptorEntity((EntityType<? extends InterceptorEntity>)ModEntities.INTERCEPTOR.get(), var0);
      var2.flight = var1;
      var2.setUUID(var1.id());
      var2.follow(var1);
      var2.xo = var2.getX();
      var2.yo = var2.getY();
      var2.zo = var2.getZ();
      var2.yRotO = var2.getYRot();
      var2.xRotO = var2.getXRot();
      return var2;
   }

   public void follow(Interceptor var1) {
      Vec3 var2 = var1.position();
      float[] var3 = FlightController.anglesTo(Vec3.ZERO, var1.direction());
      this.setPos(var2.x, var2.y, var2.z);
      this.setYRot(var3[0]);
      this.setXRot(var3[1]);
      this.setDeltaMovement(var1.direction().scale(var1.speed()));
      this.age = var1.age();
   }

   public int age() {
      return this.age;
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         ArrivalQueue.Sample var1 = this.arrivals.next(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
         if (var1 != null) {
            super.lerpTo(var1.x(), var1.y(), var1.z(), var1.yRot(), var1.xRot(), 1, false);
         }

         this.age++;
      } else if (this.flight == null || this.flight.done() || this.flight.view() != this) {
         this.discard();
      }
   }

   public boolean hurt(DamageSource var1, float var2) {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isAttackable() {
      return false;
   }

   public boolean shouldRenderAtSqrDistance(double var1) {
      return var1 < 262144.0;
   }

   public ItemStack getPickResult() {
      return ItemStack.EMPTY;
   }

   public void lerpTo(double var1, double var3, double var5, float var7, float var8, int var9, boolean var10) {
      this.arrivals.add(new ArrivalQueue.Sample(var1, var3, var5, var7, var8));
   }

   public double lerpTargetX() {
      ArrivalQueue.Sample var1 = this.arrivals.latest();
      return var1 != null ? var1.x() : this.getX();
   }

   public double lerpTargetY() {
      ArrivalQueue.Sample var1 = this.arrivals.latest();
      return var1 != null ? var1.y() : this.getY();
   }

   public double lerpTargetZ() {
      ArrivalQueue.Sample var1 = this.arrivals.latest();
      return var1 != null ? var1.z() : this.getZ();
   }

   public void writeSpawnData(FriendlyByteBuf var1) {
      var1.writeVarInt(this.age);
   }

   public void recreateFromPacket(ClientboundAddEntityPacket var1) {
      super.recreateFromPacket(var1);
      this.yRotO = this.getYRot();
      this.xRotO = this.getXRot();
   }

   public void readSpawnData(FriendlyByteBuf var1) {
      this.age = var1.readVarInt();
   }

   public void defineSynchedData() {
   }

   public void readAdditionalSaveData(CompoundTag var1) {
   }

   public void addAdditionalSaveData(CompoundTag var1) {
   }
}
