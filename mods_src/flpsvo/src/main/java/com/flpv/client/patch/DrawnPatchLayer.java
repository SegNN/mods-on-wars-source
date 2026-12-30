package com.flpv.client.patch;

import com.flpv.client.SafeLayer;
import com.flpv.client.face.SeatFollow;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;

public final class DrawnPatchLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   private static final float BODY_SIZE = 3.2F;
   private static final float ARM_SIZE = 2.8F;
   private static final float OVER_SKIN = 0.32F;
   private static final float OVER_ARMOR = 1.06F;
   private final boolean slim;

   public DrawnPatchLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1, boolean var2) {
      super(var1);
      this.slim = var2;
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      int var11 = DrawnPatchClient.drawSpot(var4.getUUID());
      if (var11 != 0 && !var4.isInvisible() && !var4.isSpectator()) {
         if (!(var4.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) > 2304.0)) {
            put(var1, var2, var3, var4, var4.getUUID(), (PlayerModel<AbstractClientPlayer>)this.getParentModel(), var4.getItemBySlot(EquipmentSlot.CHEST), this.slim);
         }
      }
   }

   public static void put(
      PoseStack var0,
      MultiBufferSource var1,
      int var2,
      AbstractClientPlayer var3,
      UUID var4,
      PlayerModel<AbstractClientPlayer> var5,
      ItemStack var6,
      boolean var7
   ) {
      int var8 = DrawnPatchClient.drawSpot(var4);
      RenderType var9 = var8 == 0 ? null : DrawnPatchClient.renderType(var4);
      if (var9 != null) {
         FLPVPatchLayer.Spot var10 = FLPVPatchLayer.spot(var6);
         boolean var11 = !var6.isEmpty();
         var0.pushPose();
         boolean var13 = var8 == 3 || var8 == 4;
         boolean var14 = var8 == 3;
         if (!SeatFollow.to(var3, var0, !var13 ? var5.body : (var14 ? var5.leftArm : var5.rightArm), !var13 ? 4 : (var14 ? 1 : 0))) {
            var0.popPose();
         } else {
            float var12;
            switch (var8) {
               case 1:
               case 2:
                  float var15 = var8 == 1 ? 2.0F : -2.0F;
                  if (var10 != null) {
                     var0.translate(var15 / 16.0F, (24.0F - var10.y()) / 16.0F, var10.z() / 16.0F);
                     if (var10.lean() != 0.0F) {
                        var0.mulPose(Axis.XP.rotationDegrees(-var10.lean()));
                     }

                     FLPVPatchLayer.out(var0, var6, var15, var10.y(), var10.z(), FLPVPatchLayer.front(var10.lean()), 1.6F, 1.6F);
                  } else {
                     var0.translate(var15 / 16.0F, 0.2F, -(2.0F + (var11 ? 1.06F : 0.32F)) / 16.0F);
                  }

                  var12 = 3.2F;
                  break;
               case 3:
               case 4:
                  float var16 = (var7 ? 2.0F : 3.0F) + (var11 && var10 == null ? 1.06F : 0.6F);
                  var0.translate((var14 ? var16 : -var16) / 16.0F, 0.1125F, 0.0F);
                  var0.mulPose(Axis.YP.rotationDegrees(var14 ? -90.0F : 90.0F));
                  var12 = 2.8F;
                  break;
               case 5:
                  var0.translate(0.0F, 0.25F, (var10 != null && var10.back() > 0.0F ? var10.back() : 2.0F + (var11 ? 1.06F : 0.32F)) / 16.0F);
                  var0.mulPose(Axis.YP.rotationDegrees(180.0F));
                  if (var10 != null && var10.back() > 0.0F) {
                     FLPVPatchLayer.out(var0, var6, 0.0F, 20.0F, var10.back(), FLPVPatchLayer.BACK, 1.6F, 1.6F);
                  }

                  var12 = 3.2F;
                  break;
               default:
                  var0.popPose();
                  return;
            }

            float var19 = var12 / 32.0F;
            VertexConsumer var20 = var1.getBuffer(var9);
            Pose var17 = var0.last();
            Matrix4f var18 = var17.pose();
            vertex(var20, var18, var17, -var19, -var19, 0.0F, 0.0F, var2);
            vertex(var20, var18, var17, -var19, var19, 0.0F, 1.0F, var2);
            vertex(var20, var18, var17, var19, var19, 1.0F, 1.0F, var2);
            vertex(var20, var18, var17, var19, -var19, 1.0F, 0.0F, var2);
            var0.popPose();
         }
      }
   }

   private static void vertex(VertexConsumer var0, Matrix4f var1, Pose var2, float var3, float var4, float var5, float var6, int var7) {
      var0.vertex(var1, var3, var4, 0.0F)
         .color(255, 255, 255, 255)
         .uv(var5, var6)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var7)
         .normal(var2.normal(), 0.0F, 0.0F, -1.0F)
         .endVertex();
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Registration {
      @SubscribeEvent
      public static void drawnLayers(AddLayers var0) {
         for (String var4 : new String[]{"default", "slim"}) {
            if (var0.getSkin(var4) instanceof PlayerRenderer var5) {
               SafeLayer.add(var5, new DrawnPatchLayer(var5, "slim".equals(var4)));
            }
         }
      }
   }
}
