package com.flpv.mixin;

import com.flpv.client.draw.PackOrder;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"net.irisshaders.batchedentityrendering.impl.ordering.GraphTranslucencyRenderOrderManager"},
   remap = false
)
public abstract class PackOrderMixin {
   @Shadow
   private boolean inGroup;
   @Unique
   private PackOrder flpv$order;

   @Unique
   private PackOrder flpv$order() {
      return this.flpv$order == null ? (this.flpv$order = new PackOrder()) : this.flpv$order;
   }

   @Inject(
      method = {"begin"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$begin(RenderType var1, CallbackInfo var2) {
      PackOrder var3 = this.flpv$order();
      if (var3.mine()) {
         var3.begin(var1, this.inGroup);
         var2.cancel();
      }
   }

   @Inject(
      method = {"startGroup", "endGroup"},
      at = {@At("HEAD")},
      require = 0
   )
   private void flpv$group(CallbackInfo var1) {
      this.flpv$order().group();
   }

   @Inject(
      method = {"maybeStartGroup"},
      at = {@At("HEAD")},
      require = 0
   )
   private void flpv$maybe(CallbackInfoReturnable<Boolean> var1) {
      if (!this.inGroup) {
         this.flpv$order().group();
      }
   }

   @Inject(
      method = {"getRenderOrder"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$list(CallbackInfoReturnable<List<RenderType>> var1) {
      PackOrder var2 = this.flpv$order();
      if (var2.mine()) {
         var1.setReturnValue(var2.order());
      }
   }

   @Inject(
      method = {"reset"},
      at = {@At("HEAD")},
      require = 0
   )
   private void flpv$reset(CallbackInfo var1) {
      this.flpv$order().clear();
   }
}
