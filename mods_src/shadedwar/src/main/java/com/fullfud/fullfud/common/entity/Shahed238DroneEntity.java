package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.client.particle.Shahed238ClientVfx;
import com.fullfud.fullfud.core.FullfudRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class Shahed238DroneEntity extends ShahedDroneEntity {
   public Shahed238DroneEntity(EntityType<? extends ShahedDroneEntity> entityType, Level level) {
      super(entityType, level);
   }

   @Override
   public ItemStack createItemStack() {
      return this.isSlowVariant()
         ? new ItemStack(
            this.getColor() == ShahedColor.BLACK
               ? (ItemLike)FullfudRegistries.SHAHED_238_BLACK_ITEM_SLOW.get()
               : (ItemLike)FullfudRegistries.SHAHED_238_ITEM_SLOW.get()
         )
         : new ItemStack(
            this.getColor() == ShahedColor.BLACK ? (ItemLike)FullfudRegistries.SHAHED_238_BLACK_ITEM.get() : (ItemLike)FullfudRegistries.SHAHED_238_ITEM.get()
         );
   }

   @Override
   ShahedFlight.Powerplant powerplant() {
      return ShahedFlight.Powerplant.JET;
   }

   @Override
   public void tick() {
      super.tick();
      if (this.level().isClientSide() && !this.isOnLauncher()) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Shahed238ClientVfx.tick(this));
      }
   }

   @Override
   public void remove(RemovalReason reason) {
      super.remove(reason);
      if (this.level().isClientSide()) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            if (reason.shouldDestroy()) {
               Shahed238ClientVfx.forget(this.getUUID());
            } else {
               Shahed238ClientVfx.remove(this.getUUID());
            }
         });
      }
   }

   @Override
   protected byte getAudioDroneType() {
      return 2;
   }

   @Override
   protected float computeAudioLoopPitch(float engineMix, float speedFactor, float airSpeed) {
      return 1.18F + engineMix * 0.12F + speedFactor * 0.15F;
   }
}
