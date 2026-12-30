package com.flpv.inbound.client.render;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.screen.MwcRocketPda;
import com.flpv.inbound.item.DesignatorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.event.RenderHandEvent;

public final class PdaHands {
   private static Method mapHand;
   private static boolean unavailable;

   private PdaHands() {
   }

   public static void render(RenderHandEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      LocalPlayer var2 = var1.player;
      if (!unavailable && var2 != null && !var0.isCanceled()) {
         InteractionHand var3;
         if (var2.getMainHandItem().getItem() instanceof DesignatorItem) {
            var3 = InteractionHand.MAIN_HAND;
         } else {
            if (!var2.getMainHandItem().isEmpty() || !(var2.getOffhandItem().getItem() instanceof DesignatorItem)) {
               return;
            }

            var3 = InteractionHand.OFF_HAND;
         }

         float var5;
         if (var1.screen instanceof MwcRocketPda var6) {
            var5 = var6.approach();
         } else {
            var5 = 0.0F;
         }

         float var29 = var5;
         if (var5 >= 1.0F || var0.getHand() != var3) {
            var0.setCanceled(true);
         } else if (var0.getItemStack().getItem() instanceof DesignatorItem) {
            PoseStack var7 = var0.getPoseStack();
            var7.pushPose();

            try {
               float var8 = var0.getSwingProgress();
               float var9 = Mth.sin(Mth.sqrt(var8) * (float) Math.PI);
               float var10 = 0.35F;
               var10 = (1.0F - Mth.cos(var10 * (float) Math.PI)) * 0.5F;
               var7.translate(0.0F, 0.1F * Mth.sin(var8 * (float) Math.PI), -0.4F * var9);
               float var11 = -0.28F - 0.8F * var0.getEquipProgress();
               var7.translate(0.0F, Mth.lerp(var29, var11, 0.01F), Mth.lerp(var29, -1.0F, -0.5F));
               var7.mulPose(Axis.XP.rotationDegrees(-8.0F * (1.0F - var29)));
               ItemInHandRenderer var12 = var1.gameRenderer.itemInHandRenderer;
               if (!var2.isInvisible()) {
                  var7.pushPose();

                  try {
                     PlayerRenderer var13 = (PlayerRenderer)var1.getEntityRenderDispatcher().getRenderer(var2);

                     for (int var17 : new int[]{-1, 1}) {
                        var7.pushPose();
                        var7.translate(var17 * 0.62, -0.38, 0.12);
                        var7.mulPose(Axis.XP.rotationDegrees(-105.0F));
                        var7.mulPose(Axis.ZP.rotationDegrees(var17 * -12));
                        if (var17 > 0) {
                           var13.renderRightHand(var7, var0.getMultiBufferSource(), var0.getPackedLight(), var2);
                        } else {
                           var13.renderLeftHand(var7, var0.getMultiBufferSource(), var0.getPackedLight(), var2);
                        }

                        var7.popPose();
                     }
                  } finally {
                     var7.popPose();
                  }
               }

               var7.mulPose(Axis.XP.rotationDegrees(20.0F * var9));
               var7.translate(0.0F, -0.01F, 0.025F);
               float var31 = Mth.lerp(var29, 0.72F, 0.64F);
               var7.scale(var31, var31, var31);
               var12.renderItem(var2, var0.getItemStack(), ItemDisplayContext.NONE, false, var7, var0.getMultiBufferSource(), var0.getPackedLight());
               var0.setCanceled(true);
            } catch (RuntimeException | LinkageError var27) {
               unavailable = true;
               Inbound.LOG.warn("Could not render Inbound PDA map grip", var27);
            } finally {
               var7.popPose();
            }
         }
      }
   }
}
