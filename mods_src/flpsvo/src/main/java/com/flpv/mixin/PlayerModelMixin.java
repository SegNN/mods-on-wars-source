package com.flpv.mixin;

import com.flpv.entity.FLPVCarry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {PlayerModel.class},
   priority = 3000
)
public class PlayerModelMixin {
   @Inject(method={"setupAnim","m_6973_"},at=@At("HEAD"),remap=false,require=0)
   private void field$reset(LivingEntity who,float a,float b,float c,float d,float e,CallbackInfo ci){
      ru.front.field.client.FieldClient.restore((PlayerModel<?>)(Object)this);
   }

   @Inject(
      method = {"setupAnim", "m_6973_"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$carry(LivingEntity var1, float var2, float var3, float var4, float var5, float var6, CallbackInfo var7) {
      if (ru.front.field.client.FieldClient.pose((PlayerModel<?>)(Object)this, var1, var2, var3, var4)) return;
      int var8 = FLPVCarry.tier(var1.getId());
      if (var8 != 0) {
         Minecraft var9 = Minecraft.getInstance();
         if (var1 != var9.player || !var9.options.getCameraType().isFirstPerson()) {
            float var10 = FLPVCarry.blend(var1.getId());
            if (!(var10 <= 0.0F)) {
               PlayerModel<?> var11 = (PlayerModel<?>)(Object)this;
               float var12 = Mth.clamp((FLPVCarry.halfWidth(var8) - 0.31F) / 0.6F, -0.1F, 0.3F);
               float var13 = -1.0F + var11.head.xRot * 0.25F;
               var11.rightArm.xRot = Mth.lerp(var10, var11.rightArm.xRot, var13);
               var11.rightArm.yRot = Mth.lerp(var10, var11.rightArm.yRot, var12);
               var11.rightArm.zRot = Mth.lerp(var10, var11.rightArm.zRot, 0.0F);
               var11.leftArm.xRot = Mth.lerp(var10, var11.leftArm.xRot, var13);
               var11.leftArm.yRot = Mth.lerp(var10, var11.leftArm.yRot, -var12);
               var11.leftArm.zRot = Mth.lerp(var10, var11.leftArm.zRot, 0.0F);
               var11.rightSleeve.copyFrom(var11.rightArm);
               var11.leftSleeve.copyFrom(var11.leftArm);
            }
         }
      }
   }
}
