package com.fpsvo.mixin.client;

import com.fpsvo.SvoConfig;
import com.fpsvo.client.WinterColors;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Biome.class})
public class BiomeColorWinterMixin {
   @Inject(
      method = {"getGrassColor", "m_47464_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void fpsvo$grass(double var1, double var3, CallbackInfoReturnable<Integer> var5) {
      var5.setReturnValue(WinterColors.grass(this.fpsvo$hot() ? 9551193 : var5.getReturnValueI()));
   }

   @Inject(
      method = {"getFoliageColor", "m_47542_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void fpsvo$foliage(CallbackInfoReturnable<Integer> var1) {
      var1.setReturnValue(WinterColors.foliage(this.fpsvo$hot() ? 7842607 : var1.getReturnValueI()));
   }

   private boolean fpsvo$hot() {
      return SvoConfig.C.winter && ((Biome)(Object)this).getBaseTemperature() > 1.0F;
   }

   @Inject(
      method = {"getWaterColor", "m_47560_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void fpsvo$water(CallbackInfoReturnable<Integer> var1) {
      var1.setReturnValue(WinterColors.water(var1.getReturnValueI()));
   }

   @Inject(
      method = {"getWaterFogColor", "m_47561_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void fpsvo$waterFog(CallbackInfoReturnable<Integer> var1) {
      var1.setReturnValue(WinterColors.water(var1.getReturnValueI()));
   }
}
