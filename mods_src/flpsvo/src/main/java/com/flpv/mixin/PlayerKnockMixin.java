package com.flpv.mixin;

import com.flpv.knock.FLPVKnockState;
import com.flpv.server.combat.FLPVProneHitbox;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Entity.class})
public class PlayerKnockMixin {
   @Inject(
      method = {"getPose", "m_20089_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onGetPose(CallbackInfoReturnable<Pose> var1) {
   }

   @ModifyVariable(
      method = {"setBoundingBox", "m_20011_"},
      at = @At("HEAD"),
      argsOnly = true,
      remap = false
   )
   private AABB onSetBoundingBox(AABB var1) {
      if ((Object)this instanceof Player var2) {
         if (FLPVKnockState.isKnocked(var2.getUUID()) && !var2.isPassenger()) {
            double var41 = var2.getX();
            double var5 = var2.getY();
            double var7 = var2.getZ();
            float var9 = var2.getYRot();
            float var42 = var9 * (float) (Math.PI / 180.0);
            double var11 = -Math.sin(var42) * 0.2;
            double var13 = Math.cos(var42) * 0.2;
            double var15 = Math.sin(var42) * 1.2;
            double var17 = -Math.cos(var42) * 1.2;
            double var19 = var41 + var11;
            double var21 = var7 + var13;
            double var23 = var41 + var15;
            double var25 = var7 + var17;
            double var27 = Math.min(var19, var23) - 0.35;
            double var29 = Math.max(var19, var23) + 0.35;
            double var31 = Math.min(var21, var25) - 0.35;
            double var43 = Math.max(var21, var25) + 0.35;
            double var44 = var5 + 0.6;
            return new AABB(var27, var5, var31, var29, var44, var43);
         }

         if (!var2.isPassenger() && !var2.isInWater() && FLPVProneHitbox.lying(var2)) {
            float var3 = FLPVProneHitbox.bodyYaw(var2) * (float) (Math.PI / 180.0);
            double var4 = -Math.sin(var3);
            double var6 = Math.cos(var3);
            double var8 = var6;
            double var10 = -var4;
            double var12 = FLPVProneHitbox.shift(var2);
            double var14 = -1.0 + var12;
            double var16 = 0.9 + var12;
            double var18 = 0.35;
            double var20 = var2.getX();
            double var22 = var2.getZ();
            double var24 = Double.MAX_VALUE;
            double var26 = -Double.MAX_VALUE;
            double var28 = Double.MAX_VALUE;
            double var30 = -Double.MAX_VALUE;

            for (int var32 = 0; var32 < 4; var32++) {
               double var33 = (var32 & 1) == 0 ? var14 : var16;
               double var35 = (var32 & 2) == 0 ? -var18 : var18;
               double var37 = var20 + var4 * var33 + var8 * var35;
               double var39 = var22 + var6 * var33 + var10 * var35;
               var24 = Math.min(var24, var37);
               var26 = Math.max(var26, var37);
               var28 = Math.min(var28, var39);
               var30 = Math.max(var30, var39);
            }

            return new AABB(var24, var2.getY(), var28, var26, var2.getY() + 0.6, var30);
         }
      }

      return var1;
   }
}
