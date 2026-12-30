package com.fpsvo.weather;

import com.fpsvo.SvoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.LightLayer;

final class SvoCold {
   private SvoCold() {
   }

   static void tick(ServerLevel var0, float var1) {
      SvoConfig.Data var2 = SvoConfig.C;
      if (var2.cold && !(var1 < 0.5F) && !(var2.maxFrost <= 0.0F)) {
         float var3 = (var1 - 0.5F) * 3.0F + 0.25F;
         long var4 = var0.getGameTime() / 2L;

         for (ServerPlayer var7 : var0.players()) {
            FrostHold var8 = var7 instanceof FrostHold var9 ? var9 : null;
            if (var8 != null && (var4 + var7.getId()) % 5L != 0L) {
               if (!var8.flpv$frostHeld()) {
                  continue;
               }
            } else {
               if (var7.isCreative() || var7.isSpectator() || !var7.canFreeze() || var7.isInPowderSnow || SvoShelter.closedVehicle(var7)) {
                  continue;
               }

               BlockPos var12 = BlockPos.containing(var7.getEyePosition());
               if (!var0.canSeeSky(var12) || var0.getBrightness(LightLayer.BLOCK, var12) >= 11) {
                  continue;
               }

               if (var8 != null) {
                  var8.flpv$holdFrost(var7.tickCount + 12);
               }
            }

            int var13 = var7.getTicksRequiredToFreeze();
            int var10 = var2.freezeDamage
               ? Math.round(var13 * var2.maxFrost) + (var2.maxFrost >= 1.0F ? 2 : 0)
               : Math.min(var13 - 1, Math.round(var13 * var2.maxFrost));
            int var11 = var7.getTicksFrozen();
            if (var11 < var10) {
               var7.setTicksFrozen(Math.min(var10, var11 + Math.round((var8 == null ? var3 + 2.0F : var3) * 2.0F)));
            }
         }
      }
   }
}
