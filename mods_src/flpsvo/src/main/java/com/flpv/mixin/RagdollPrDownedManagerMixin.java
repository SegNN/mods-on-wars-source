package com.flpv.mixin;

import com.flpv.knock.FLPVVehicleLastStand;
import com.flpv.kpz.FLPVKpz;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.ragdollifiedpr.DownedManager"},
   remap = false
)
public class RagdollPrDownedManagerMixin {
   @Inject(
      method = {"onHurt"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$noKnockdownInASeat(LivingHurtEvent var0, CallbackInfo var1) {
      if (FLPVVehicleLastStand.onHurt(var0)) {
         var1.cancel();
      }
   }

   @ModifyConstant(
      method = {"tickGiveUp"},
      constant = {@Constant(
         intValue = 108
      )},
      remap = false,
      require = 0
   )
   private static int flpv$holdTenSeconds(int var0) {
      return 200;
   }

   @ModifyConstant(
      method = {"tickGiveUp"},
      constant = {@Constant(
         longValue = 3L
      )},
      remap = false,
      require = 0
   )
   private static long flpv$aHitchIsNoRelease(long var0) {
      return 15L;
   }

   @Inject(
      method = {"giveUpInput"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$notInHandcuffs(ServerPlayer var0, boolean var1, CallbackInfo var2) {
      if (var1 && FLPVKpz.isCuffed(var0.getUUID())) {
         var2.cancel();
      }
   }
}
