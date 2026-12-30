package com.flpv.mixin;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ChunkSerializer.class})
public abstract class ChunkSerializerCodecMixin {
   @Unique
   private static volatile Object[] flpv$biomes;

   @Inject(
      method = {"makeBiomeCodec", "m_188260_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$same(Registry<?> var0, CallbackInfoReturnable<Codec<?>> var1) {
      Object[] var2 = flpv$biomes;
      if (var2 != null && var2[0] == var0) {
         var1.setReturnValue((Codec)var2[1]);
      }
   }

   @Inject(
      method = {"makeBiomeCodec", "m_188260_"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private static void flpv$keep(Registry<?> var0, CallbackInfoReturnable<Codec<?>> var1) {
      Object[] var2 = flpv$biomes;
      if (var2 == null || var2[0] != var0) {
         flpv$biomes = new Object[]{var0, var1.getReturnValue()};
      }
   }
}
