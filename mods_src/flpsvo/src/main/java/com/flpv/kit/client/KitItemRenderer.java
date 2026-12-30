package com.flpv.kit.client;

import com.flpv.kit.KitAnchor;
import com.flpv.kit.KitData;
import com.flpv.kit.KitModelItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class KitItemRenderer<T extends Item & GeoAnimatable & KitModelItem> extends GeoItemRenderer<T> {
   private static final float FILL = 0.92F;
   private boolean attached;

   public KitItemRenderer() {
      super(new KitGeoModel());
   }

   public ResourceLocation getTextureLocation(T var1) {
      ItemStack var2 = this.getCurrentItemStack();
      return ((KitModelItem)var1).piece().texture(var2 == null ? null : KitData.camo(var2));
   }

   public void preRender(
      PoseStack var1,
      T var2,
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
      super.preRender(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13);
      if (!var6) {
         if (this.attached) {
            var1.translate(-0.5F, -0.51F, -0.5F);
         } else {
            float[] var14 = this.fullBounds((T)var2, var3);
            Vec3 var15 = KitGeoModel.center(var14);
            float var16 = Math.max(var14[3] - var14[0], Math.max(var14[4] - var14[1], var14[5] - var14[2]));
            float var17 = var16 > 0.0F ? 0.92F / var16 : 1.0F;
            var1.translate(0.0F, -0.01F, 0.0F);
            var1.scale(var17, var17, var17);
            var1.translate(-var15.x, -var15.y, -var15.z);
         }
      }
   }

   public void actuallyRender(
      PoseStack var1,
      T var2,
      BakedGeoModel var3,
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
      super.actuallyRender(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14);
      if (!var7 && !this.attached && var5 != null) {
         ItemStack var15 = this.getCurrentItemStack();
         if (var15 != null && !var15.isEmpty()) {
            String var16 = ((KitModelItem)var2).piece().geoLocation().toString();
            Map<KitAnchor, KitData.Part> var17 = KitData.attachments(var15);
            if (!var17.isEmpty()) {
               Map<KitAnchor, float[]> var18 = KitMounts.vest(var16);
               var17.forEach((var5x, var6x) -> drawPart(var1, var5, var9, var10, var6x, var18.get(var5x)));
            }

            for (KitAnchor var21 : KitAnchor.HELMET) {
               KitData.Part var22 = KitData.helmetPart(var15, var21);
               if (var22 != null) {
                  drawPart(var1, var5, var9, var10, var22, KitMounts.helmetAt(var16, var21));
               }
            }
         }
      }
   }

   private float[] fullBounds(T var1, BakedGeoModel var2) {
      float[] var3 = (float[])KitGeoModel.bounds(var2).clone();
      ItemStack var4 = this.getCurrentItemStack();
      if (var4 != null && !var4.isEmpty()) {
         String var5 = ((KitModelItem)var1).piece().geoLocation().toString();
         Map<KitAnchor, KitData.Part> var6 = KitData.attachments(var4);
         if (!var6.isEmpty()) {
            Map<KitAnchor, float[]> var7 = KitMounts.vest(var5);
            var6.forEach((var2x, var3x) -> growBy(var3, var3x, var7.get(var2x)));
         }

         for (KitAnchor var10 : KitAnchor.HELMET) {
            KitData.Part var11 = KitData.helmetPart(var4, var10);
            if (var11 != null) {
               growBy(var3, var11, KitMounts.helmetAt(var5, var10));
            }
         }

         return var3;
      } else {
         return var3;
      }
   }

   private static void growBy(float[] var0, KitData.Part var1, float[] var2) {
      if (var1.item() instanceof KitModelItem var3) {
         KitMounts.Piece var20 = KitMounts.piece(var3.piece().geoLocation().toString());
         KitItemRenderer var5 = KitClientItems.itemRenderer(var1.item());
         if (var20 != null && var5 != null) {
            float[] var6 = var20.mount();
            float[] var7 = var2 != null ? var2 : var6;
            float[] var8 = var5.modelBounds(var1.item());
            boolean var9 = KitGeoModel.mirrored(var6[0], var7[0]);
            boolean var10 = KitGeoModel.mirrored(var6[2], var7[2]);
            float var11 = -var6[0] / 16.0F;
            float var12 = var6[2] / 16.0F;
            float var13 = var9 ? 2.0F * var11 - var8[3] : var8[0];
            float var14 = var9 ? 2.0F * var11 - var8[0] : var8[3];
            float var15 = var10 ? 2.0F * var12 - var8[5] : var8[2];
            float var16 = var10 ? 2.0F * var12 - var8[2] : var8[5];
            float var17 = -(var7[0] - var6[0]) / 16.0F;
            float var18 = (var7[1] - var6[1]) / 16.0F;
            float var19 = (var7[2] - var6[2]) / 16.0F;
            var0[0] = Math.min(var0[0], var13 + var17);
            var0[1] = Math.min(var0[1], var8[1] + var18);
            var0[2] = Math.min(var0[2], var15 + var19);
            var0[3] = Math.max(var0[3], var14 + var17);
            var0[4] = Math.max(var0[4], var8[4] + var18);
            var0[5] = Math.max(var0[5], var16 + var19);
         }
      }
   }

   @SuppressWarnings("unchecked")
   float[] modelBounds(Item var1) {
      return KitGeoModel.bounds(this.getGeoModel().getBakedModel(this.getGeoModel().getModelResource((T)var1)));
   }

   private static void drawPart(PoseStack var0, MultiBufferSource var1, int var2, int var3, KitData.Part var4, float[] var5) {
      if (var4.item() instanceof KitModelItem var6) {
         KitMounts.Piece var11 = KitMounts.piece(var6.piece().geoLocation().toString());
         KitItemRenderer var8 = KitClientItems.itemRenderer(var4.item());
         if (var11 != null && var8 != null) {
            float[] var9 = var5 != null ? var5 : var11.mount();
            float[] var10 = new float[]{var9[0] - var11.mount()[0], var9[1] - var11.mount()[1], var9[2] - var11.mount()[2]};
            var8.renderOn(
               var0, var1, var2, var3, var4.stack(), var10, KitGeoModel.mirrored(var11.mount()[0], var9[0]), KitGeoModel.mirrored(var11.mount()[2], var9[2])
            );
         }
      }
   }

   @SuppressWarnings("unchecked")
   void renderOn(PoseStack var1, MultiBufferSource var2, int var3, int var4, ItemStack var5, float[] var6, boolean var7, boolean var8) {
      T var9 = (T)var5.getItem();
      this.animatable = var9;
      this.currentItemStack = var5;
      BakedGeoModel var10 = this.getGeoModel().getBakedModel(this.getGeoModel().getModelResource(var9));
      KitGeoModel.place(var10, var6, var7, var8);
      RenderType var11 = RenderType.entityCutoutNoCull(this.getTextureLocation(var9));
      this.attached = true;

      try {
         this.defaultRender(var1, var9, var2, var11, var2.getBuffer(var11), 0.0F, 0.0F, var3);
      } finally {
         this.attached = false;
      }
   }
}
