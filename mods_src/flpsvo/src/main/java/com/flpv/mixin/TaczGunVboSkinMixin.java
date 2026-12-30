package com.flpv.mixin;

import com.flpv.client.gunskin.GunSkinRender;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.renderer.item.ExternalGunItemVboRenderer"},
   remap = false
)
public abstract class TaczGunVboSkinMixin {
   @Unique
   private static Object flpv$unsupported;

   @Inject(
      method = {"tryRender"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$skinnedOldWay(
      ItemStack var0, ItemDisplayContext var1, boolean var2, PoseStack var3, MultiBufferSource var4, int var5, int var6, CallbackInfoReturnable<Object> var7
   ) {
      if (GunSkinRender.skinNear(var0, var1, var3)) {
         try {
            if (flpv$unsupported == null) {
               flpv$unsupported = Class.forName("com.tacz.guns.client.renderer.item.StaticGunRenderResult").getField("UNSUPPORTED").get(null);
            }

            var7.setReturnValue(flpv$unsupported);
         } catch (Throwable var9) {
         }
      }
   }
}
