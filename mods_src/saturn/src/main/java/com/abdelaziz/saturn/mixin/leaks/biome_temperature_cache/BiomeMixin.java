package com.abdelaziz.saturn.mixin.leaks.biome_temperature_cache;

import it.unimi.dsi.fastutil.longs.Long2FloatLinkedOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Biome.class})
public abstract class BiomeMixin {
   @Shadow
   @Final
   @Mutable
   private ThreadLocal<Long2FloatLinkedOpenHashMap> temperatureCache;

   @Shadow
   protected abstract float getHeightAdjustedTemperature(BlockPos var1);

   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void nullThreadLocal(CallbackInfo ci) {
      this.temperatureCache = null;
   }

   @Deprecated
   @Overwrite
   public float getTemperature(BlockPos pos) {
      return this.getHeightAdjustedTemperature(pos);
   }
}
