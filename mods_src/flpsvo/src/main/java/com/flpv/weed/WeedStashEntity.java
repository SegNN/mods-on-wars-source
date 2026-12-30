package com.flpv.weed;

import com.flpv.entity.FLPVEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class WeedStashEntity extends Entity {
   public static final int LIFESPAN = 6000;
   private int age;

   public WeedStashEntity(EntityType<? extends WeedStashEntity> var1, Level var2) {
      super(var1, var2);
   }

   public WeedStashEntity(Level var1, Vec3 var2, Vec3 var3, float var4) {
      this((EntityType<? extends WeedStashEntity>)FLPVEntities.WEED_STASH.get(), var1);
      this.setPos(var2);
      this.setDeltaMovement(var3);
      this.setYRot(var4);
      this.yRotO = var4;
   }

   protected void defineSynchedData() {
   }

   public void tick() {
      super.tick();
      Vec3 var1 = this.getDeltaMovement();
      if (!this.isNoGravity()) {
         var1 = var1.add(0.0, -0.04, 0.0);
      }

      this.setDeltaMovement(var1);
      this.move(MoverType.SELF, this.getDeltaMovement());
      boolean var2 = this.onGround();
      float var3 = var2 ? 0.55F : 0.98F;
      var1 = this.getDeltaMovement().multiply(var3, 0.98, var3);
      if (var2 && var1.y < 0.0) {
         var1 = new Vec3(var1.x, 0.0, var1.z);
      }

      this.setDeltaMovement(var1);
      if (!var2) {
         this.setYRot(this.getYRot() + 14.0F);
      }

      if (!this.level().isClientSide && ++this.age >= 6000) {
         this.discard();
      }
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   protected void readAdditionalSaveData(CompoundTag var1) {
      this.age = var1.getInt("Age");
   }

   protected void addAdditionalSaveData(CompoundTag var1) {
      var1.putInt("Age", this.age);
   }
}
