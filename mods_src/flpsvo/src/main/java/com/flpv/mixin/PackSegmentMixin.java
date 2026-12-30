package com.flpv.mixin;

import com.flpv.client.draw.PackBuffers;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"net.irisshaders.batchedentityrendering.impl.SegmentedBufferBuilder"},
   remap = false
)
public abstract class PackSegmentMixin {
   @ModifyConstant(
      method = {"<init>"},
      constant = {@Constant(
         intValue = 524288
      )},
      require = 0
   )
   private static int flpv$size(int var0) {
      return PackBuffers.size(var0);
   }

   @Inject(
      method = {"m_6299_", "getBuffer"},
      at = {@At("RETURN")},
      cancellable = true,
      require = 0
   )
   private void flpv$writer(RenderType var1, CallbackInfoReturnable<VertexConsumer> var2) {
      VertexConsumer var3 = PackBuffers.writer(var1, (VertexConsumer)var2.getReturnValue());
      if (var3 != null) {
         var2.setReturnValue(var3);
      }
   }
}
