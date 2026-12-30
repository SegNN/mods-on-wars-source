package com.flpv.weed.client;

import com.flpv.client.face.Smoking;
import com.flpv.item.FLPVItems;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class WeedHands {
   private static final float UNIT = 0.05F;
   private static Map<Item, WeedHands.Palm> palms;

   private WeedHands() {
   }

   private static Map<Item, WeedHands.Palm> palms() {
      if (palms == null) {
         IdentityHashMap var0 = new IdentityHashMap();
         WeedHands.Palm var1 = new WeedHands.Palm(0.55F, 0.0F, 0.0F, 0.0F, -12.0F, 20.0F);
         WeedHands.Palm var2 = new WeedHands.Palm(0.34F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
         var0.put((Item)FLPVItems.WEED_BUD.get(), new WeedHands.Palm(0.62F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
         var0.put((Item)FLPVItems.TOBACCO_LEAF.get(), new WeedHands.Palm(0.7F, 0.0F, -0.3F, 0.4F, 4.0F, 205.0F));
         var0.put((Item)FLPVItems.WEED_ZIPBAG.get(), var1);
         var0.put((Item)FLPVItems.WEED_ZIPBAG_FULL.get(), var1);
         var0.put((Item)FLPVItems.WEED_STASH.get(), new WeedHands.Palm(0.62F, 0.0F, 0.0F, 0.0F, 0.0F, 65.0F));
         var0.put((Item)FLPVItems.WEED_TAPE_BLACK.get(), var2);
         var0.put((Item)FLPVItems.WEED_TAPE_ORANGE.get(), var2);
         var0.put((Item)FLPVItems.NICOTINE.get(), new WeedHands.Palm(0.52F, 0.0F, 0.0F, 0.0F, 0.0F, 200.0F));
         var0.put((Item)FLPVItems.PIPE_BLANK.get(), new WeedHands.Palm(0.52F, 0.0F, 0.0F, -0.3F, 0.0F, 215.0F));
         palms = var0;
      }

      return palms;
   }

   private static Vector3f v(float var0, float var1, float var2) {
      return new Vector3f(var0, var1, var2);
   }

   public static boolean render(RenderHandEvent var0, LocalPlayer var1) {
      ItemStack var2 = var0.getItemStack();
      if (!var2.isEmpty() && !var1.isInvisible() && WeedPotGame.active == null) {
         Item var3 = var2.getItem();
         WeedHands.Palm var4 = palms().get(var3);
         boolean var5 = var3 == FLPVItems.WEED_POT.get();
         boolean var6 = var3 == FLPVItems.WEED_WATERING_CAN.get();
         boolean var7 = var3 == FLPVItems.WEED_PRUNER.get();
         if (var4 == null && !var5 && !var6 && !var7) {
            return false;
         } else {
            boolean var8 = var1.getMainArm() == HumanoidArm.LEFT;
            float var9 = var8 ? -1.0F : 1.0F;
            float var10 = Mth.sin(Mth.sqrt(var0.getSwingProgress()) * (float) Math.PI);
            PoseStack var11 = var0.getPoseStack();
            MultiBufferSource var12 = var0.getMultiBufferSource();
            int var13 = var0.getPackedLight();
            var11.pushPose();
            var11.translate(0.0F, -0.6F * var0.getEquipProgress(), 0.0F);
            if (var5) {
               var11.translate(0.0F, 0.03F * var10, -0.1F * var10);
               Vector3f var14 = v(0.0F, -0.42F, -0.8F);

               for (byte var15 = -1; var15 <= 1; var15 += 2) {
                  Smoking.ownArm(
                     var11,
                     var12,
                     var13,
                     var1,
                     v(var15 * 0.17F, 0.03F, 0.02F).add(var14),
                     v(-var15 * 0.3F, 0.2F, -0.93F).normalize(),
                     v(-var15, 0.12F, 0.0F),
                     var15 < 0,
                     0.05F
                  );
               }

               thing(
                  var11,
                  var12,
                  var13,
                  var1,
                  var2,
                  var14.sub(0.0F, 0.17F, 0.0F),
                  new Quaternionf().rotationY(20.0F * var9 * (float) (Math.PI / 180.0)),
                  0.62F,
                  v(0.0F, 0.0F, 0.0F)
               );
            } else if (var6) {
               Vector3f var20 = v(0.33F * var9, -0.2F, -0.6F);
               Vector3f var23 = v(-0.3F * var9, 0.2F, -0.93F).normalize();
               Smoking.ownArm(var11, var12, var13, var1, v(var23.x, var23.y, var23.z).mul(0.07F).add(var20), var23, v(-var9, 0.0F, 0.2F), var8, 0.05F);
               thing(
                  var11,
                  var12,
                  var13,
                  var1,
                  var2,
                  var20,
                  new Quaternionf()
                     .rotationZ(24.0F * var10 * var9 * (float) (Math.PI / 180.0))
                     .rotateY((var8 ? 124.0F : 236.0F) * (float) (Math.PI / 180.0))
                     .rotateX(0.06981317F),
                  0.6F,
                  v(0.0F, 3.6F, -5.6F)
               );
            } else if (var7) {
               var11.translate(-0.06F * var9 * var10, 0.02F * var10, -0.1F * var10);
               Vector3f var21 = v(0.2F * var9, -0.215F, -0.56F);
               Vector3f var24 = v(-0.22F * var9, 0.8F, -0.5F).normalize();
               Vector3f var16 = v(0.9F, 0.3F * var9, 0.1F * var9);
               var16.sub(v(var24.x, var24.y, var24.z).mul(var16.dot(var24))).normalize();
               Smoking.ownArm(
                  var11,
                  var12,
                  var13,
                  var1,
                  v(1.5F * var9, -0.4F, -0.3F).mul(0.05F).add(var21),
                  v(-0.5F * var9, 0.3F, -0.81F).normalize(),
                  v(-0.8F * var9, -0.1F, 0.4F),
                  var8,
                  0.05F
               );
               float var17 = WeedItemRenderer.jawClose;
               WeedItemRenderer.jawClose = var10;
               thing(
                  var11,
                  var12,
                  var13,
                  var1,
                  var2,
                  var21,
                  new Quaternionf().setFromNormalized(new Matrix3f(var16, var24, v(var16.x, var16.y, var16.z).cross(var24))),
                  0.44F,
                  v(0.0F, 3.0F, 0.0F)
               );
               WeedItemRenderer.jawClose = var17;
            } else {
               var11.translate(-0.05F * var9 * var10, 0.03F * var10, -0.12F * var10);
               Vector3f var22 = v(-0.42F * var9, 0.16F, -0.9F).normalize();
               Vector3f var25 = v(0.18F * var9, -0.3F, -0.62F);
               Vector3f var26 = v(-0.1F * var9, 1.0F, 0.14F);
               var26.sub(v(var22.x, var22.y, var22.z).mul(var26.dot(var22))).normalize();
               Smoking.ownArm(var11, var12, var13, var1, v(var25.x, var25.y, var25.z), v(var22.x, var22.y, var22.z), v(var26.x, var26.y, var26.z), var8, 0.05F);
               Vector3f var27 = v(var26.y, -var26.x, 0.0F).normalize();
               Vector3f var18 = var25.sub(var22.mul(0.115F)).add(v(var26.x, var26.y, var26.z).mul(0.1F));
               Quaternionf var19 = new Quaternionf()
                  .setFromNormalized(new Matrix3f(var27, var26, v(var27.x, var27.y, var27.z).cross(var26)))
                  .rotateY(var4.ry * var9 * (float) (Math.PI / 180.0))
                  .rotateX(var4.rx * (float) (Math.PI / 180.0));
               thing(var11, var12, var13, var1, var2, var18, var19, var4.scale, v(-var4.x, -var4.y, -var4.z));
            }

            var11.popPose();
            var0.setCanceled(true);
            return true;
         }
      } else {
         return false;
      }
   }

   private static void thing(
      PoseStack var0, MultiBufferSource var1, int var2, LocalPlayer var3, ItemStack var4, Vector3f var5, Quaternionf var6, float var7, Vector3f var8
   ) {
      var0.pushPose();
      var0.translate(var5.x, var5.y, var5.z);
      var0.mulPose(var6);
      var0.scale(var7, var7, var7);
      var0.translate(-var8.x / 16.0F, -var8.y / 16.0F, -var8.z / 16.0F);
      Minecraft.getInstance()
         .getItemRenderer()
         .renderStatic(var3, var4, ItemDisplayContext.NONE, false, var0, var1, var3.level(), var2, OverlayTexture.NO_OVERLAY, var3.getId());
      var0.popPose();
   }

   private record Palm(float scale, float x, float y, float z, float rx, float ry) {
   }
}
