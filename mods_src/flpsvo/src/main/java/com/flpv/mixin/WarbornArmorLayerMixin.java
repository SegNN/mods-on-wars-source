package com.flpv.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.warborn.client.renderer.layer.WarbornBackpackLayer", "com.raiiiden.warborn.client.renderer.layer.WarbornShoulderpadsLayer", "com.raiiiden.warborn.client.renderer.layer.WarbornUniformLayer"},
   remap = false
)
public class WarbornArmorLayerMixin {
   private static Method shouldRenderMethod = null;
   private static boolean reflectionFailed = false;

   private static boolean callShouldRender(LivingEntity var0) {
      if (reflectionFailed) {
         return true;
      } else {
         try {
            if (shouldRenderMethod == null) {
               Class var1 = Class.forName("com.flpv.client.WarbornArmorCulling", true, Minecraft.class.getClassLoader());
               shouldRenderMethod = var1.getMethod("shouldRender", LivingEntity.class);
            }

            return (Boolean)shouldRenderMethod.invoke(null, var0);
         } catch (Throwable var2) {
            var2.printStackTrace();
            reflectionFailed = true;
            return true;
         }
      }
   }

   @Inject(
      method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void skipHiddenWarbornArmorLayer(
      PoseStack var1,
      MultiBufferSource var2,
      int var3,
      LivingEntity var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      CallbackInfo var11
   ) {
      if (!callShouldRender(var4)) {
         var11.cancel();
      }
   }
}
