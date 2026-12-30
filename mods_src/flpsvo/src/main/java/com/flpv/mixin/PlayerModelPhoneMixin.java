package com.flpv.mixin;

import com.flpv.client.c4.FLPVPhoneClient;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {PlayerModel.class},
   priority = 3100
)
public class PlayerModelPhoneMixin {
   @Inject(
      method = {"setupAnim", "m_6973_"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$phone(LivingEntity var1, float var2, float var3, float var4, float var5, float var6, CallbackInfo var7) {
      try {
         if (FLPVPhoneClient.phonePose(var1)) {
            FLPVPhoneClient.pose((PlayerModel<?>)(Object)this, var1);
         }
      } catch (Throwable var9) {
      }
   }
}
