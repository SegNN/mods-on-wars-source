package com.fpsvo.mixin;

import com.fpsvo.SvoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Biome.class})
public class BiomeWinterMixin {
   @Inject(
      method = {"getTemperature", "m_47505_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void fpsvo$cold(BlockPos var1, CallbackInfoReturnable<Float> var2) {
      SvoConfig.Data var3 = SvoConfig.C;
      if (var3.winter) {
         var2.setReturnValue(var3.temperature);
      }
   }

   @Inject(
      method = {"hasPrecipitation", "m_264473_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void fpsvo$precipitation(CallbackInfoReturnable<Boolean> var1) {
      if (SvoConfig.C.winter) {
         var1.setReturnValue(true);
      }
   }

   @Inject(
      method = {"shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Z)Z", "m_47480_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void fpsvo$freeze(LevelReader var1, BlockPos var2, boolean var3, CallbackInfoReturnable<Boolean> var4) {
      SvoConfig.Data var5 = SvoConfig.C;
      if (var5.winter && !var5.freezeWater) {
         var4.setReturnValue(false);
      }
   }
}
