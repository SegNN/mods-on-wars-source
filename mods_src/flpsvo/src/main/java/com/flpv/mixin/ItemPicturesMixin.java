package com.flpv.mixin;

import com.flpv.FLPV;
import com.flpv.client.VideoMemory;
import com.mojang.blaze3d.platform.NativeImage;
import java.lang.reflect.Field;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({SpriteLoader.class})
public abstract class ItemPicturesMixin {
   @Unique
   private static Field flpv$image;

   @Inject(
      method = {"loadSprite", "m_245083_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$fit(ResourceLocation var0, Resource var1, CallbackInfoReturnable<SpriteContents> var2) {
      SpriteContents var3 = (SpriteContents)var2.getReturnValue();
      if (var3 != null && Math.max(var3.width(), var3.height()) > 64 && var0.getPath().startsWith("item/")) {
         try {
            if (flpv$image == null) {
               flpv$image = ObfuscationReflectionHelper.findField(SpriteContents.class, "f_243904_");
            }

            SpriteContents var4 = VideoMemory.fit(var3, (NativeImage)flpv$image.get(var3));
            if (var4 != var3) {
               var2.setReturnValue(var4);
            }
         } catch (Throwable var5) {
            FLPV.LOGGER.warn("[FLPV] the picture {} stays as it is: {}", var0, var5.toString());
         }
      }
   }
}
