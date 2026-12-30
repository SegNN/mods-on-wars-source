package com.flpv.mixin;

import com.flpv.client.FLPVSkinEyes;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import net.minecraft.client.renderer.texture.HttpTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({HttpTexture.class})
public class HttpTextureMixin {
   @Inject(
      method = {"load(Ljava/io/InputStream;)Lcom/mojang/blaze3d/platform/NativeImage;", "m_118018_(Ljava/io/InputStream;)Lcom/mojang/blaze3d/platform/NativeImage;"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private void flpv$eyes(InputStream var1, CallbackInfoReturnable<NativeImage> var2) {
      try {
         FLPVSkinEyes.called();
         FLPVSkinEyes.apply((NativeImage)var2.getReturnValue());
      } catch (Throwable var4) {
      }
   }
}
