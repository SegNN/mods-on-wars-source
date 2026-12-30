package com.flpv.mixin;

import com.flpv.client.VideoMemory;
import net.minecraft.client.gui.font.FontTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({FontTexture.class})
public abstract class FontPagesMixin {
   @Unique
   private float flpv$times;

   @ModifyArg(
      method = {"<init>"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/font/FontTexture$Node;<init>(IIII)V",
         remap = false
      ),
      index = 2,
      remap = false
   )
   private int flpv$width(int var1) {
      this.flpv$times = (float)var1 / VideoMemory.fontPage();
      return VideoMemory.fontPage();
   }

   @ModifyArg(
      method = {"<init>"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/font/FontTexture$Node;<init>(IIII)V",
         remap = false
      ),
      index = 3,
      remap = false
   )
   private int flpv$height(int var1) {
      return VideoMemory.fontPage();
   }

   @ModifyArg(
      method = {"<init>"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/platform/TextureUtil;prepareImage(Lcom/mojang/blaze3d/platform/NativeImage$InternalGlFormat;III)V",
         remap = false
      ),
      index = 2,
      remap = false
   )
   private int flpv$imageWidth(int var1) {
      return VideoMemory.fontPage();
   }

   @ModifyArg(
      method = {"<init>"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/platform/TextureUtil;prepareImage(Lcom/mojang/blaze3d/platform/NativeImage$InternalGlFormat;III)V",
         remap = false
      ),
      index = 3,
      remap = false
   )
   private int flpv$imageHeight(int var1) {
      return VideoMemory.fontPage();
   }

   @ModifyArg(
      method = {"add", "m_232568_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;<init>(Lnet/minecraft/client/gui/font/GlyphRenderTypes;FFFFFFFF)V",
         remap = false
      ),
      index = 1,
      remap = false
   )
   private float flpv$left(float var1) {
      return var1 * this.flpv$times;
   }

   @ModifyArg(
      method = {"add", "m_232568_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;<init>(Lnet/minecraft/client/gui/font/GlyphRenderTypes;FFFFFFFF)V",
         remap = false
      ),
      index = 2,
      remap = false
   )
   private float flpv$right(float var1) {
      return var1 * this.flpv$times;
   }

   @ModifyArg(
      method = {"add", "m_232568_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;<init>(Lnet/minecraft/client/gui/font/GlyphRenderTypes;FFFFFFFF)V",
         remap = false
      ),
      index = 3,
      remap = false
   )
   private float flpv$top(float var1) {
      return var1 * this.flpv$times;
   }

   @ModifyArg(
      method = {"add", "m_232568_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;<init>(Lnet/minecraft/client/gui/font/GlyphRenderTypes;FFFFFFFF)V",
         remap = false
      ),
      index = 4,
      remap = false
   )
   private float flpv$bottom(float var1) {
      return var1 * this.flpv$times;
   }
}
