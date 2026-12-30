package com.fpsvo.mixin.client;

import com.fpsvo.client.WinterColors;
import net.minecraft.world.level.FoliageColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({FoliageColor.class})
public class FoliageColorWinterMixin {
   @Inject(
      method = {"getEvergreenColor", "m_46106_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void fpsvo$spruce(CallbackInfoReturnable<Integer> var0) {
      var0.setReturnValue(WinterColors.foliage(var0.getReturnValueI()));
   }

   @Inject(
      method = {"getBirchColor", "m_46112_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void fpsvo$birch(CallbackInfoReturnable<Integer> var0) {
      var0.setReturnValue(WinterColors.foliage(var0.getReturnValueI()));
   }

   @Inject(
      method = {"getMangroveColor", "m_220346_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void fpsvo$mangrove(CallbackInfoReturnable<Integer> var0) {
      var0.setReturnValue(WinterColors.foliage(var0.getReturnValueI()));
   }
}
