package com.flpv.mixin;

import com.flpv.client.face.Smoking;
import com.flpv.client.view.FpBody;
import com.flpv.kit.client.KitArms;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

@Mixin(
   value = {GeoArmorRenderer.class},
   remap = false
)
public abstract class WarbornGeoArmorRendererMixin {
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
      method = {"applyBoneVisibilityBySlot"},
      at = {@At("TAIL")},
      require = 0
   )
   private void flpv$firstPersonBody(EquipmentSlot var1, CallbackInfo var2) {
      GeoArmorRenderer<?> var3 = (GeoArmorRenderer<?>)(Object)this;
      int var4 = KitArms.only();
      if (var4 != 0) {
         GeoBone[] var5 = new GeoBone[]{
            var3.getHeadBone(),
            var3.getBodyBone(),
            var3.getRightArmBone(),
            var3.getLeftArmBone(),
            var3.getRightLegBone(),
            var3.getLeftLegBone(),
            var3.getRightBootBone(),
            var3.getLeftBootBone()
         };

         for (GeoBone var9 : var5) {
            if (var9 != null) {
               var9.setHidden(var9 != (var4 > 0 ? var3.getRightArmBone() : var3.getLeftArmBone()));
            }
         }
      } else if (!FpBody.drawing()) {
         if (var1 == EquipmentSlot.CHEST && this.getCurrentEntity() != null && Smoking.handUp(this.getCurrentEntity().getId())) {
            if (var3.getRightArmBone() != null) {
               var3.getRightArmBone().setHidden(false);
            }

            if (var3.getLeftArmBone() != null) {
               var3.getLeftArmBone().setHidden(false);
            }
         }
      } else {
         if (var3.getHeadBone() != null) {
            var3.getHeadBone().setHidden(true);
         }

         if (var3.getRightArmBone() != null && FpBody.armHidden(true)) {
            var3.getRightArmBone().setHidden(true);
         }

         if (var3.getLeftArmBone() != null && FpBody.armHidden(false)) {
            var3.getLeftArmBone().setHidden(true);
         }
      }
   }

   @Shadow
   public abstract Entity getCurrentEntity();

   @Inject(
      method = {"m_7695_"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void skipHiddenWarbornGeoArmor(
      PoseStack var1, VertexConsumer var2, int var3, int var4, float var5, float var6, float var7, float var8, CallbackInfo var9
   ) {
      if (this.getClass().getName().startsWith("com.raiiiden.warborn.client.renderer.armor.")) {
         if (this.getCurrentEntity() instanceof LivingEntity var11 && !callShouldRender(var11)) {
            var9.cancel();
         }
      }
   }
}
