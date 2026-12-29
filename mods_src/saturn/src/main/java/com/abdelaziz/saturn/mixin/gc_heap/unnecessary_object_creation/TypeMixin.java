package com.abdelaziz.saturn.mixin.gc_heap.unnecessary_object_creation;

import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.types.templates.TypeTemplate;
import com.mojang.serialization.Codec;
import javax.annotation.Nullable;
import org.checkerframework.checker.units.qual.A;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Type.class})
public abstract class TypeMixin {
   @Shadow
   @Nullable
   private Codec<A> codec;
   @Shadow
   @Nullable
   private TypeTemplate template;

   @Shadow
   protected abstract Codec<A> buildCodec();

   @Shadow
   public abstract TypeTemplate buildTemplate();

   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void nullValue(CallbackInfo ci) {
      this.codec = null;
      this.template = null;
   }

   @Overwrite(
      remap = false
   )
   public final Codec<A> codec() {
      return this.buildCodec();
   }

   @Overwrite(
      remap = false
   )
   public TypeTemplate template() {
      return this.buildTemplate();
   }
}
