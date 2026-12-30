package com.flpv.weed.client;

import com.flpv.item.FLPVItems;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class WeedBucketHand {
   private static final float ARM = 0.625F;
   private static final float GRIP_IN = 0.1125F;
   private static final float SCALE = 0.52F;
   private static final float GRIP_Y = 12.0F;
   private static final float ARM_THICK = 0.8F;

   private WeedBucketHand() {
   }

   public static boolean render(RenderHandEvent var0, LocalPlayer var1) {
      ItemStack var2 = var0.getItemStack();
      if (var2.is((Item)FLPVItems.WEED_BUCKET.get()) && !var1.isInvisible()) {
         if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(var1) instanceof PlayerRenderer var3) {
            boolean var12 = var1.getMainArm() == HumanoidArm.RIGHT;
            float var5 = var12 ? 1.0F : -1.0F;
            PoseStack var6 = var0.getPoseStack();
            MultiBufferSource var7 = var0.getMultiBufferSource();
            int var8 = var0.getPackedLight();
            var6.pushPose();
            var6.translate(0.0F, -0.6F * var0.getEquipProgress(), 0.0F);
            Vector3f var9 = new Vector3f(var5 * 0.3F, -0.08F, -0.7F);
            Vector3f var10 = new Vector3f(-var5 * 0.45F, 0.22F, -0.25F).normalize();
            Vector3f var11 = new Vector3f(var10).mul(-0.5125F).add(var9);
            var6.pushPose();
            var6.translate(var11.x, var11.y, var11.z);
            var6.mulPose(new Quaternionf().rotateTo(0.0F, 1.0F, 0.0F, var10.x, var10.y, var10.z));
            var6.scale(0.8F, 1.0F, 0.8F);
            var6.translate(var12 ? 0.3125F : -0.3125F, -0.125F, 0.0F);
            RenderSystem.setShaderTexture(0, var1.getSkinTextureLocation());
            if (var12) {
               var3.renderRightHand(var6, var7, var8, var1);
            } else {
               var3.renderLeftHand(var6, var7, var8, var1);
            }

            var6.popPose();
            var6.translate(var9.x, var9.y, var9.z);
            var6.mulPose(Axis.YP.rotationDegrees(var5 * 20.0F));
            var6.scale(0.52F, 0.52F, 0.52F);
            var6.translate(0.0F, -0.75F, 0.0F);
            Minecraft.getInstance()
               .getItemRenderer()
               .renderStatic(var1, var2, ItemDisplayContext.NONE, !var12, var6, var7, var1.level(), var8, OverlayTexture.NO_OVERLAY, var1.getId());
            var6.popPose();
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
