package com.flpv.mixin;

import com.flpv.client.draw.PackBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(
   targets = {"net.irisshaders.batchedentityrendering.impl.FullyBufferedMultiBufferSource"},
   remap = false
)
public abstract class PackBuffersMixin {
   @ModifyConstant(
      method = {"<init>"},
      constant = {@Constant(
         intValue = 32
      )},
      require = 0
   )
   private static int flpv$more(int var0) {
      return PackBuffers.buffers(var0);
   }
}
