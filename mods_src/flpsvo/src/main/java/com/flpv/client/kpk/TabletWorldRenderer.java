package com.flpv.client.kpk;

import com.flpv.client.kpk.app.AppBadges;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoObjectRenderer;

public final class TabletWorldRenderer extends GeoObjectRenderer<TabletAnimatable> {
   static final TabletAnimatable STILL = new TabletAnimatable();
   private String sign = "";
   private String lamp = "lamp_green";
   private float glow = 1.0F;

   public TabletWorldRenderer() {
      super(new TabletGeoModel());
   }

   void dress(Player var1, boolean var2) {
      boolean var3 = var2 && AppBadges.messenger() > 0;
      this.sign = TabletSign.bone(var1);
      this.lamp = var3 ? "lamp_amber" : "lamp_green";
      this.glow = var3 ? 0.74F + 0.26F * (float)Math.sin(System.nanoTime() / 1.0E9 % 1000.0 * 4.6) : 1.0F;
   }

   public void preRender(
      PoseStack var1,
      TabletAnimatable var2,
      BakedGeoModel var3,
      MultiBufferSource var4,
      VertexConsumer var5,
      boolean var6,
      float var7,
      int var8,
      int var9,
      float var10,
      float var11,
      float var12,
      float var13
   ) {
      this.objectRenderTranslations = new Matrix4f(var1.last().pose());
   }

   public void renderRecursively(
      PoseStack var1,
      TabletAnimatable var2,
      GeoBone var3,
      RenderType var4,
      MultiBufferSource var5,
      VertexConsumer var6,
      boolean var7,
      float var8,
      int var9,
      int var10,
      float var11,
      float var12,
      float var13,
      float var14
   ) {
      String var15 = var3.getName();
      if (!var15.startsWith("sign_") || var15.equals(this.sign)) {
         if (var15.startsWith("lamp_")) {
            if (!var15.equals(this.lamp)) {
               return;
            }

            var9 = 15728880;
            var11 *= this.glow;
            var12 *= this.glow;
            var13 *= this.glow;
         }

         var6 = var5.getBuffer(var4);
         super.renderRecursively(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14);
      }
   }
}
