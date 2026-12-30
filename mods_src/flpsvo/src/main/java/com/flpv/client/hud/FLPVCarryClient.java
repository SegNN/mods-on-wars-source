package com.flpv.client.hud;

import com.flpv.entity.FLPVCarry;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVCarryClient {
   private FLPVCarryClient() {
   }

   @SubscribeEvent
   public static void offHand(RenderHandEvent var0) {
      if (var0.getHand() == InteractionHand.OFF_HAND) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && FLPVCarry.tier(var1.player.getId()) > 0) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut var0) {
      FLPVCarry.clear();
   }

   public static boolean renderArms(RenderHandEvent var0, LocalPlayer var1) {
      int var2 = FLPVCarry.tier(var1.getId());
      if (var2 != 0 && !var1.isInvisible()) {
         if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(var1) instanceof PlayerRenderer var3) {
            float var14 = FLPVCarry.blend(var1.getId());
            PoseStack var5 = var0.getPoseStack();
            MultiBufferSource var6 = var0.getMultiBufferSource();
            int var7 = var0.getPackedLight();
            float var8 = FLPVCarry.halfWidth(var2);

            for (byte var9 = -1; var9 <= 1; var9 += 2) {
               boolean var10 = var9 > 0;
               Vector3f var11 = new Vector3f(var9 * 0.32F, -0.26F, 0.05F);
               Vector3f var12 = new Vector3f(var9 * (var8 + 0.02F), -0.3F - (1.0F - var14) * 0.55F, -0.72F + (1.0F - var14) * 0.3F);
               Vector3f var13 = new Vector3f(var12).sub(var11).normalize();
               var5.pushPose();
               var5.translate(var11.x, var11.y, var11.z);
               var5.mulPose(new Quaternionf().rotateTo(0.0F, 1.0F, 0.0F, var13.x, var13.y, var13.z));
               var5.translate(var10 ? 0.3125F : -0.3125F, -0.125F, 0.0F);
               RenderSystem.setShaderTexture(0, var1.getSkinTextureLocation());
               if (var10) {
                  var3.renderRightHand(var5, var6, var7, var1);
               } else {
                  var3.renderLeftHand(var5, var6, var7, var1);
               }

               var5.popPose();
            }

            var0.setCanceled(true);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
