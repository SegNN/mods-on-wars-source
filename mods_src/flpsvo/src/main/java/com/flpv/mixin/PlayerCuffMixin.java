package com.flpv.mixin;

import com.flpv.client.kpz.FLPVKpzClient;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerModel.class})
public class PlayerCuffMixin {
   @Inject(
      method = {"setupAnim", "m_6973_"},
      at = {@At("TAIL")},
      remap = false
   )
   private void flpv$cuffedArms(LivingEntity var1, float var2, float var3, float var4, float var5, float var6, CallbackInfo var7) {
      if (var1 instanceof Player var8 && FLPVKpzClient.isCuffed(var8.getUUID())) {
         PlayerModel<?> var9 = (PlayerModel<?>)(Object)this;
         var9.rightArm.xRot = 0.42F;
         var9.rightArm.yRot = 0.0F;
         var9.rightArm.zRot = -0.47F;
         var9.leftArm.xRot = 0.42F;
         var9.leftArm.yRot = 0.0F;
         var9.leftArm.zRot = 0.47F;
         var9.rightSleeve.copyFrom(var9.rightArm);
         var9.leftSleeve.copyFrom(var9.leftArm);
      }
   }
}
