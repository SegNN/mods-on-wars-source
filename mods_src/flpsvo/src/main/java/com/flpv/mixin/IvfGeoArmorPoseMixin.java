package com.flpv.mixin;

import com.flpv.kit.client.KitArmorRenderer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.event.GeoRenderEvent.Armor.Post;
import software.bernie.geckolib.event.GeoRenderEvent.Armor.Pre;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

@Pseudo
@Mixin(
   targets = {"ivf.forge.client.GeoArmorPose"},
   remap = false
)
public abstract class IvfGeoArmorPoseMixin {
   private static boolean flpv$on = !"false".equals(System.getProperty("flpv.armorDirect"));

   @Inject(
      method = {"call"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void flpv$call(Object var0, String var1, Object[] var2, CallbackInfoReturnable<Object> var3) {
      if (flpv$on) {
         if (var0 instanceof GeoBone var4) {
            if (var2.length == 0) {
               switch (var1) {
                  case "isHidden":
                     var3.setReturnValue(var4.isHidden());
                     break;
                  case "getPosX":
                     var3.setReturnValue(var4.getPosX());
                     break;
                  case "getPosY":
                     var3.setReturnValue(var4.getPosY());
                     break;
                  case "getPosZ":
                     var3.setReturnValue(var4.getPosZ());
                     break;
                  case "getScaleX":
                     var3.setReturnValue(var4.getScaleX());
               }
            } else if (var2.length == 1 && var2[0] instanceof Float var8) {
               switch (var1) {
                  case "setPosX":
                     var4.setPosX(var8);
                     break;
                  case "setPosY":
                     var4.setPosY(var8);
                     break;
                  case "setPosZ":
                     var4.setPosZ(var8);
                     break;
                  case "setRotX":
                     var4.setRotX(var8);
                     break;
                  case "setRotY":
                     var4.setRotY(var8);
                     break;
                  case "setRotZ":
                     var4.setRotZ(var8);
                     break;
                  case "setScaleY":
                     var4.setScaleY(var8);
                     break;
                  default:
                     return;
               }

               var3.setReturnValue(null);
            } else if (var2.length == 1 && var2[0] instanceof Boolean var9 && var1.equals("setHidden")) {
               var4.setHidden(var9);
               var3.setReturnValue(null);
            }
         } else {
            if (var2.length != 0) {
               return;
            }

            if (var0 instanceof GeoArmorRenderer var5) {
               switch (var1) {
                  case "getCurrentEntity":
                     var3.setReturnValue(KitArmorRenderer.onBody() ? null : var5.getCurrentEntity());
                     break;
                  case "getCurrentSlot":
                     var3.setReturnValue(var5.getCurrentSlot());
                     break;
                  case "getHeadBone":
                     var3.setReturnValue(var5.getHeadBone());
                     break;
                  case "getBodyBone":
                     var3.setReturnValue(var5.getBodyBone());
                     break;
                  case "getRightArmBone":
                     var3.setReturnValue(var5.getRightArmBone());
                     break;
                  case "getLeftArmBone":
                     var3.setReturnValue(var5.getLeftArmBone());
                     break;
                  case "getRightLegBone":
                     var3.setReturnValue(var5.getRightLegBone());
                     break;
                  case "getLeftLegBone":
                     var3.setReturnValue(var5.getLeftLegBone());
                     break;
                  case "getRightBootBone":
                     var3.setReturnValue(var5.getRightBootBone());
                     break;
                  case "getLeftBootBone":
                     var3.setReturnValue(var5.getLeftBootBone());
               }
            } else if (var0 instanceof Pre var6) {
               switch (var1) {
                  case "getRenderer":
                     var3.setReturnValue(var6.getRenderer());
                     break;
                  case "getPoseStack":
                     var3.setReturnValue(var6.getPoseStack());
                     break;
                  case "getPackedLight":
                     var3.setReturnValue(var6.getPackedLight());
               }
            } else if (var0 instanceof Post var7 && var1.equals("getRenderer")) {
               var3.setReturnValue(var7.getRenderer());
            }
         }
      }
   }

   @Inject(
      method = {"buffer"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void flpv$buffer(Object var0, Object var1, CallbackInfoReturnable<VertexConsumer> var2) {
      if (flpv$on && var0 instanceof Pre var3 && var1 instanceof GeoArmorRenderer var4) {
         Item var5 = var4.getAnimatable();
         if (var5 != null) {
            RenderType var6 = var4.getRenderType(
               (GeoAnimatable)var5, var4.getTextureLocation((GeoAnimatable)var5), var3.getBufferSource(), var3.getPartialTick()
            );
            if (var6 != null) {
               var2.setReturnValue(var3.getBufferSource().getBuffer(var6));
            }
         }
      }
   }
}
