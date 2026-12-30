package com.flpv.mixin;

import com.flpv.couple.CarryLink;
import com.flpv.couple.FLPVCarry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {Entity.class},
   priority = 900
)
public abstract class PlayerCarryMixin {
   @Inject(
      method = {"positionRider(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$MoveFunction;)V", "m_19956_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$inTheArms(Entity var1, MoveFunction var2, CallbackInfo var3) {
      Entity var4 = (Entity)(Object)this;
      if (var4 instanceof Player && var1 instanceof Player && var1.getVehicle() == var4) {
         if (var4.level().isClientSide ? CarryLink.rides(var1.getId(), var4.getId()) : FLPVCarry.rides(var1, var4)) {
            var2.accept(var1, var4.getX(), var4.getY(), var4.getZ());
            var3.cancel();
         }
      }
   }

   @Inject(
      method = {"getDismountLocationForPassenger", "m_7688_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$onHerFeet(LivingEntity var1, CallbackInfoReturnable<Vec3> var2) {
      if ((Object)this instanceof Player && var1 instanceof Player && !var1.level().isClientSide) {
         Vec3 var3 = FLPVCarry.takePlace(var1);
         if (var3 != null) {
            var2.setReturnValue(var3);
         }
      }
   }
}
