package com.flpv.client.look;

import com.flpv.client.SafeLayer;
import com.flpv.client.face.SeatFollow;
import com.flpv.client.heads.ClientHeads;
import com.flpv.client.view.FpBody;
import com.flpv.look.LookData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public final class LidLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   private static final float NEAR = 20.0F;
   private static final float SKIN_U = 0.3203125F;
   private static final float SKIN_V = 0.0703125F;
   private static final float HAIR_U = 0.1953125F;
   private static final float HAIR_V = 0.0703125F;

   public LidLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1) {
      super(var1);
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      ResourceLocation var11 = var4.getSkinTextureLocation();
      if (!var4.isInvisible() && !var4.isSpectator()) {
         LookData var12 = ClientLook.lookFor(var4.getUUID());
         int var13 = HairCover.of(var4, var12);
         if (!ClientHeads.isOurs(var11)) {
            LookMasks.Mask var14 = LookMasks.forSkin(ClientHeads.baseOf(var11));
            if (var14 != null && (var12 != null || var14.woman())) {
               if (var12 == null) {
                  var12 = HairStore.NOTHING;
               }

               if (HairStore.girl(var14, var12) && blinks(var4) && !FpBody.ownEyes(var4)) {
                  Minecraft var15 = Minecraft.getInstance();
                  if (var15.level == null || var15.level.getEntity(var4.getId()) != var4 || !(var15.getEntityRenderDispatcher().distanceToSqr(var4) > 400.0)) {
                     var1.pushPose();
                     if (SeatFollow.to(var4, var1, ((PlayerModel)this.getParentModel()).head, 5)) {
                        var1.scale(0.0625F, 0.0625F, 0.0625F);
                        if ((var13 & 7) != 0) {
                           var1.translate(0.0F, -2.0F, 0.0F);
                        }

                        VertexConsumer var16 = var2.getBuffer(RenderType.entityCutoutNoCull(var11));
                        int var17 = LivingEntityRenderer.getOverlayCoords(var4, 0.0F);

                        for (byte var18 = -3; var18 <= 1; var18 += 4) {
                           lid(var16, var1.last(), var18, -3.0F, 0.3203125F, 0.0703125F, 1.0F, var3, var17);
                           lid(var16, var1.last(), var18, -2.0F, 0.1953125F, 0.0703125F, 0.42F, var3, var17);
                        }
                     }

                     var1.popPose();
                  }
               }
            }
         }
      }
   }

   private static void lid(VertexConsumer var0, Pose var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8) {
      for (int var9 = 0; var9 < 4; var9++) {
         var0.vertex(var1.pose(), var9 != 0 && var9 != 3 ? var2 + 2.0F : var2, var9 < 2 ? var3 : var3 + 1.0F, -4.03F)
            .color(var6, var6, var6, 1.0F)
            .uv(var4, var5)
            .overlayCoords(var8)
            .uv2(var7)
            .normal(var1.normal(), 0.0F, 0.0F, -1.0F)
            .endVertex();
      }
   }

   private static boolean blinks(AbstractClientPlayer var0) {
      if (!var0.isSleeping() && var0.deathTime <= 0) {
         int var1 = var0.tickCount + (var0.getId() & 1023) * 37;
         int var2 = var1 / 80;
         int var3 = Math.floorMod(var2 * -1640531535 >>> 7, 70);
         return var1 % 80 >= var3 && var1 % 80 < var3 + 3;
      } else {
         return true;
      }
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class LidRegistration {
      @SubscribeEvent
      public static void lidLayers(AddLayers var0) {
         for (String var4 : new String[]{"default", "slim"}) {
            if (var0.getSkin(var4) instanceof PlayerRenderer var5) {
               SafeLayer.add(var5, new LidLayer(var5));
            }
         }
      }
   }
}
