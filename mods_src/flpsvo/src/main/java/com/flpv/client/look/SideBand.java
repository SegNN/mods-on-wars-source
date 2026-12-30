package com.flpv.client.look;

import com.flpv.client.FLPVClientData;
import com.flpv.client.SafeLayer;
import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.face.SeatFollow;
import com.flpv.client.gunpose.GunPoses;
import com.flpv.client.org.OrgTags;
import com.flpv.data.FLPVTeam;
import com.flpv.kit.KitAnchor;
import com.flpv.kit.KitData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.UUID;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public final class SideBand extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   public static final int RED = 13116458;
   public static final int BLUE = 2777820;
   public static final int WHITE = 15855592;
   private static final ResourceLocation TEXTURE = new ResourceLocation("flpv", "textures/entity/side_band.png");
   private static final float TOP = 0.35F;
   private static final float FOOT = 2.9F;
   private static final float OUT = 0.5F;
   private static final float OVER_CLOAK = 1.05F;
   private static final float KNOT = 24.0F;
   private static final float EDGES = 48.0F;
   private static final float W = 64.0F;
   private static final float H = 16.0F;

   public SideBand(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1) {
      super(var1);
   }

   public static int colour(UUID var0) {
      if (var0 == null) {
         return 0;
      } else if (OrgTags.isPmc(var0)) {
         return 15855592;
      } else {
         String var1 = FLPVClientData.getUniform(var0);
         if (var1 == null || !var1.startsWith("chvk") && !var1.startsWith("love")) {
            FLPVTeam var2 = FLPVClientData.sideOfUniform(var1);
            return var2 == FLPVTeam.RED ? 13116458 : (var2 == FLPVTeam.BLUE ? 2777820 : 0);
         } else {
            return 15855592;
         }
      }
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      if (!var4.isInvisible() && !var4.isSpectator() && !FLPVShaderPack.shadows()) {
         int var11 = colour(var4.getUUID());
         if (var11 != 0) {
            boolean var12 = "slim".equals(var4.getModelName());
            float var13 = over(var4.getItemBySlot(EquipmentSlot.CHEST));
            float var14 = GunPoses.distance(var4);

            for (int var15 = 0; var15 < 2; var15++) {
               boolean var16 = var15 == 0;
               var1.pushPose();
               if (SeatFollow.to(var4, var1, var16 ? ((PlayerModel)this.getParentModel()).rightArm : ((PlayerModel)this.getParentModel()).leftArm, var16 ? 0 : 1)) {
                  band(var1, var2, var3, var11, var16, var12, var13, var14);
               }

               var1.popPose();
            }
         }
      }
   }

   public static void arm(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, HumanoidModel<?> var4, boolean var5) {
      int var6 = colour(var3.getUUID());
      if (var6 != 0) {
         var0.pushPose();
         (var5 ? var4.rightArm : var4.leftArm).translateAndRotate(var0);
         band(var0, var1, var2, var6, var5, "slim".equals(var3.getModelName()), over(var3.getItemBySlot(EquipmentSlot.CHEST)), 0.0F);
         var0.popPose();
      }
   }

   public static void onBody(
      PoseStack var0, MultiBufferSource var1, int var2, PlayerModel<?> var3, int var4, ItemStack var5, boolean var6, float var7, boolean var8, boolean var9
   ) {
      if (var4 != 0) {
         float var10 = over(var5);

         for (int var11 = 0; var11 < 2; var11++) {
            boolean var12 = var11 == 0;
            if (var12 ? var8 : var9) {
               var0.pushPose();
               (var12 ? var3.rightArm : var3.leftArm).translateAndRotate(var0);
               band(var0, var1, var2, var4, var12, var6, var10, var7);
               var0.popPose();
            }
         }
      }
   }

   private static float over(ItemStack var0) {
      return !var0.isEmpty() && KitData.helmetPart(var0, KitAnchor.VGHILLIE) != null ? 1.05F : 0.5F;
   }

   private static void band(PoseStack var0, MultiBufferSource var1, int var2, int var3, boolean var4, boolean var5, float var6, float var7) {
      float var8 = var5 ? 1.5F : 2.0F;
      float var9 = (var4 ? -1.0F : 1.0F) * (var8 - 1.0F);
      float var10 = var9 - var8 - var6;
      float var11 = var9 + var8 + var6;
      float var12 = 2.0F + var6;
      VertexConsumer var13 = var1.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
      Pose var14 = var0.last();
      side(var13, var14, var2, var3, var10, -var12, var11, -var12, 0.0F, -1.0F, 0);
      side(var13, var14, var2, var3, var11, -var12, var11, var12, 1.0F, 0.0F, 12);
      side(var13, var14, var2, var3, var11, var12, var10, var12, 0.0F, 1.0F, 24);
      side(var13, var14, var2, var3, var10, var12, var10, -var12, -1.0F, 0.0F, 36);
      if (!(var7 > 48.0F)) {
         for (int var15 = 0; var15 < 2; var15++) {
            float var16 = var15 == 0 ? 0.35F : 2.9F;
            float var17 = var15 == 0 ? -1.0F : 1.0F;
            put(var13, var14, var2, var3, var10, var16, -var12, 0.0F, 8.0F, 0.0F, var17, 0.0F);
            put(var13, var14, var2, var3, var10, var16, var12, 0.0F, 14.0F, 0.0F, var17, 0.0F);
            put(var13, var14, var2, var3, var11, var16, var12, 10.0F, 14.0F, 0.0F, var17, 0.0F);
            put(var13, var14, var2, var3, var11, var16, -var12, 10.0F, 8.0F, 0.0F, var17, 0.0F);
         }

         if (!(var7 > 24.0F)) {
            float var20 = var9 - 0.7F;
            float var21 = 0.9F;
            float var22 = var12 + 0.55F;
            quad(
               var13,
               var14,
               var2,
               var3,
               var20,
               var21,
               var22,
               var20 + 1.4F,
               var21,
               var22,
               var20 + 1.4F,
               var21 + 1.4F,
               var22,
               var20,
               var21 + 1.4F,
               var22,
               48,
               0,
               4,
               4,
               0.0F,
               0.0F,
               1.0F
            );
            quad(
               var13,
               var14,
               var2,
               var3,
               var20,
               var21,
               var12,
               var20,
               var21,
               var22,
               var20,
               var21 + 1.4F,
               var22,
               var20,
               var21 + 1.4F,
               var12,
               48,
               0,
               2,
               4,
               -1.0F,
               0.0F,
               0.0F
            );
            quad(
               var13,
               var14,
               var2,
               var3,
               var20 + 1.4F,
               var21,
               var22,
               var20 + 1.4F,
               var21,
               var12,
               var20 + 1.4F,
               var21 + 1.4F,
               var12,
               var20 + 1.4F,
               var21 + 1.4F,
               var22,
               50,
               0,
               2,
               4,
               1.0F,
               0.0F,
               0.0F
            );
            quad(
               var13,
               var14,
               var2,
               var3,
               var20,
               var21,
               var12,
               var20 + 1.4F,
               var21,
               var12,
               var20 + 1.4F,
               var21,
               var22,
               var20,
               var21,
               var22,
               48,
               0,
               4,
               2,
               0.0F,
               -1.0F,
               0.0F
            );
            quad(
               var13,
               var14,
               var2,
               var3,
               var20,
               var21 + 1.4F,
               var22,
               var20 + 1.4F,
               var21 + 1.4F,
               var22,
               var20 + 1.4F,
               var21 + 1.4F,
               var12,
               var20,
               var21 + 1.4F,
               var12,
               48,
               2,
               4,
               2,
               0.0F,
               1.0F,
               0.0F
            );
            float var18 = var21 + 1.2F;
            float var19 = var12 + 0.35F;
            quad(
               var13,
               var14,
               var2,
               var3,
               var9 - 0.55F,
               var18,
               var19,
               var9 + 0.05F,
               var18,
               var19,
               var9 - 0.35F,
               var18 + 2.5F,
               var19 + 0.35F,
               var9 - 1.15F,
               var18 + 2.3F,
               var19 + 0.35F,
               54,
               0,
               2,
               7,
               0.0F,
               0.0F,
               1.0F
            );
            quad(
               var13,
               var14,
               var2,
               var3,
               var9 - 0.05F,
               var18,
               var19 + 0.05F,
               var9 + 0.55F,
               var18,
               var19 + 0.05F,
               var9 + 1.2F,
               var18 + 1.8F,
               var19 + 0.2F,
               var9 + 0.45F,
               var18 + 2.1F,
               var19 + 0.2F,
               57,
               0,
               2,
               6,
               0.0F,
               0.0F,
               1.0F
            );
         }
      }
   }

   private static void side(
      VertexConsumer var0, Pose var1, int var2, int var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10
   ) {
      put(var0, var1, var2, var3, var4, 0.35F, var5, var10, 0.0F, var8, 0.0F, var9);
      put(var0, var1, var2, var3, var4, 2.9F, var5, var10, 6.0F, var8, 0.0F, var9);
      put(var0, var1, var2, var3, var6, 2.9F, var7, var10 + 10.0F, 6.0F, var8, 0.0F, var9);
      put(var0, var1, var2, var3, var6, 0.35F, var7, var10 + 10.0F, 0.0F, var8, 0.0F, var9);
   }

   private static void quad(
      VertexConsumer var0,
      Pose var1,
      int var2,
      int var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15,
      int var16,
      int var17,
      int var18,
      int var19,
      float var20,
      float var21,
      float var22
   ) {
      put(var0, var1, var2, var3, var4, var5, var6, var16, var17, var20, var21, var22);
      put(var0, var1, var2, var3, var7, var8, var9, var16 + var18, var17, var20, var21, var22);
      put(var0, var1, var2, var3, var10, var11, var12, var16 + var18, var17 + var19, var20, var21, var22);
      put(var0, var1, var2, var3, var13, var14, var15, var16, var17 + var19, var20, var21, var22);
   }

   private static void put(
      VertexConsumer var0, Pose var1, int var2, int var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, float var11
   ) {
      var0.vertex(var1.pose(), var4 / 16.0F, var5 / 16.0F, var6 / 16.0F)
         .color(var3 >> 16 & 0xFF, var3 >> 8 & 0xFF, var3 & 0xFF, 255)
         .uv(var7 / 64.0F, var8 / 16.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var2)
         .normal(var1.normal(), var9, var10, var11)
         .endVertex();
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class BandLayers {
      @SubscribeEvent
      public static void bands(AddLayers var0) {
         for (String var4 : new String[]{"default", "slim"}) {
            if (var0.getSkin(var4) instanceof PlayerRenderer var5) {
               SafeLayer.add(var5, new SideBand(var5));
            }
         }
      }
   }
}
