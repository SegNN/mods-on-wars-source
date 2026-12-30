package com.flpv.client.face;

import com.flpv.FLPV;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import java.io.BufferedReader;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class MedModel {
   static final ResourceLocation TEXTURE = new ResourceLocation("flpv", "textures/entity/medicine.png");
   private static final ResourceLocation RIG = new ResourceLocation("flpv", "rigs/medicine.json");
   private static final float SHEET = 128.0F;
   private static final float LONG = 64.0F;
   private static final float BAND = 16.0F;
   private static Map<String, MedModel.Part> parts;

   private MedModel() {
   }

   @SubscribeEvent
   public static void medicineReloads(RegisterClientReloadListenersEvent var0) {
      var0.registerReloadListener((ResourceManagerReloadListener)var0x -> parts = null);
   }

   private static Map<String, MedModel.Part> parts() {
      if (parts != null) {
         return parts;
      } else {
         HashMap var0 = new HashMap();

         try (BufferedReader var1 = Minecraft.getInstance().getResourceManager().getResourceOrThrow(RIG).openAsReader()) {
            JsonObject var2 = JsonParser.parseReader(var1).getAsJsonObject();

            for (Entry var4 : var2.getAsJsonObject("parts").entrySet()) {
               JsonArray var5 = ((JsonElement)var4.getValue()).getAsJsonObject().getAsJsonArray("quads");
               float[][] var6 = new float[var5.size()][];

               for (int var7 = 0; var7 < var6.length; var7++) {
                  var6[var7] = floats(var5.get(var7).getAsJsonArray());
               }

               var0.put((String)var4.getKey(), new MedModel.Part(floats(((JsonElement)var4.getValue()).getAsJsonObject().getAsJsonArray("pivot")), var6));
            }
         } catch (Exception var10) {
            FLPV.LOGGER.error("[Medicine] cannot load the models", var10);
         }

         parts = var0;
         return var0;
      }
   }

   private static float[] floats(JsonArray var0) {
      float[] var1 = new float[var0.size()];

      for (int var2 = 0; var2 < var1.length; var2++) {
         var1[var2] = var0.get(var2).getAsFloat();
      }

      return var1;
   }

   static VertexConsumer buffer(MultiBufferSource var0) {
      return var0.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
   }

   static void roll(PoseStack var0, MultiBufferSource var1, int var2, int var3) {
      part("roll", var0, buffer(var1), var2, var3, 0.0F);
   }

   static void box(PoseStack var0, MultiBufferSource var1, int var2, int var3, float var4, boolean var5) {
      VertexConsumer var6 = buffer(var1);
      part("case", var0, var6, var2, var3, 0.0F);
      var0.pushPose();
      MedModel.Part var7 = parts().get("lid");
      if (var4 != 0.0F && var7 != null) {
         var0.translate(var7.pivot[0] / 16.0F, var7.pivot[1] / 16.0F, var7.pivot[2] / 16.0F);
         var0.mulPose(Axis.XP.rotationDegrees(var4));
         var0.translate(-var7.pivot[0] / 16.0F, -var7.pivot[1] / 16.0F, -var7.pivot[2] / 16.0F);
      }

      part("lid", var0, var6, var2, var3, 0.0F);
      var0.popPose();
      if (var5 && !(var4 > -10.0F)) {
         var0.pushPose();
         var0.translate(MedPose.LIES.x / 16.0F, MedPose.LIES.y / 16.0F, MedPose.LIES.z / 16.0F);
         var0.mulPose(Axis.ZP.rotationDegrees(-90.0F));
         var0.translate(0.0F, -0.084375F, 0.0F);
         tube(var0, var1, var2, var3, 0.0F);
         var0.popPose();
      }
   }

   static void tube(PoseStack var0, MultiBufferSource var1, int var2, int var3, float var4) {
      VertexConsumer var5 = buffer(var1);
      part("tube", var0, var5, var2, var3, var4);
      part("needle", var0, var5, var2, var3, 0.0F);
   }

   private static void part(String var0, PoseStack var1, VertexConsumer var2, int var3, int var4, float var5) {
      MedModel.Part var6 = parts().get(var0);
      if (var6 != null) {
         Pose var7 = var1.last();

         for (float[] var11 : var6.quads) {
            for (int var12 = 0; var12 < 4; var12++) {
               float var13 = var11[var12 * 3];
               float var14 = var11[var12 * 3 + 1];
               float var15 = var11[var12 * 3 + 2];
               if (var5 > 0.0F) {
                  var15 *= 1.0F - 0.6F * var5 * Mth.clamp(var14 - 0.7F, 0.0F, 1.0F);
               }

               var2.vertex(var7.pose(), var13 / 16.0F, var14 / 16.0F, var15 / 16.0F)
                  .color(255, 255, 255, 255)
                  .uv(var11[12 + var12 * 2] / 128.0F, var11[13 + var12 * 2] / 128.0F)
                  .overlayCoords(var4)
                  .uv2(var3)
                  .normal(var7.normal(), var11[20], var11[21], var11[22])
                  .endVertex();
            }
         }
      }
   }

   static void strip(PoseStack var0, VertexConsumer var1, int var2, int var3, Vector3f var4, Vector3f var5, Vector3f var6, float var7) {
      Pose var8 = var0.last();
      Vector3f var9 = new Vector3f(var5).sub(var4);
      Vector3f var10 = new Vector3f(var9).cross(var6);
      if (!(var10.lengthSquared() < 1.0E-12F)) {
         var10.normalize();
         float var11 = Math.min(64.0F, var9.length() / var7 * 4.0F) / 128.0F;
         float var12 = 0.125F;
         corner(var8, var1, var4.x - var6.x, var4.y - var6.y, var4.z - var6.z, 0.0F, 0.0F, var2, var3, var10.x, var10.y, var10.z);
         corner(var8, var1, var4.x + var6.x, var4.y + var6.y, var4.z + var6.z, 0.0F, var12, var2, var3, var10.x, var10.y, var10.z);
         corner(var8, var1, var5.x + var6.x, var5.y + var6.y, var5.z + var6.z, var11, var12, var2, var3, var10.x, var10.y, var10.z);
         corner(var8, var1, var5.x - var6.x, var5.y - var6.y, var5.z - var6.z, var11, 0.0F, var2, var3, var10.x, var10.y, var10.z);
      }
   }

   static void ring(PoseStack var0, VertexConsumer var1, int var2, int var3, float var4, float var5, float var6, float var7, float var8, float var9) {
      Pose var10 = var0.last();
      float var11 = 0.0F;
      float var12 = (var5 - var4) * 4.0F / 128.0F;
      float var13 = (var9 - var8) * 4.0F / 128.0F;
      float var14 = 0.125F;
      side(var10, var1, var2, var3, var4, var6, var8, var5, var7, var8, var11, var11 + var12, var14, 0.0F, -1.0F);
      side(var10, var1, var2, var3, var5, var6, var8, var5, var7, var9, var11 + 0.02F, var11 + 0.02F + var13, var14, 1.0F, 0.0F);
      side(var10, var1, var2, var3, var5, var6, var9, var4, var7, var9, var11 + 0.01F, var11 + 0.01F + var12, var14, 0.0F, 1.0F);
      side(var10, var1, var2, var3, var4, var6, var9, var4, var7, var8, var11 + 0.03F, var11 + 0.03F + var13, var14, -1.0F, 0.0F);

      for (int var15 = 0; var15 < 2; var15++) {
         float var16 = var15 == 0 ? var6 : var7;
         float var17 = var15 == 0 ? -1.0F : 1.0F;
         corner(var10, var1, var4 / 16.0F, var16 / 16.0F, var8 / 16.0F, 0.0F, 0.0F, var2, var3, 0.0F, var17, 0.0F);
         corner(var10, var1, var5 / 16.0F, var16 / 16.0F, var8 / 16.0F, var12, 0.0F, var2, var3, 0.0F, var17, 0.0F);
         corner(var10, var1, var5 / 16.0F, var16 / 16.0F, var9 / 16.0F, var12, var14, var2, var3, 0.0F, var17, 0.0F);
         corner(var10, var1, var4 / 16.0F, var16 / 16.0F, var9 / 16.0F, 0.0F, var14, var2, var3, 0.0F, var17, 0.0F);
      }
   }

   private static void side(
      Pose var0,
      VertexConsumer var1,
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
      float var14
   ) {
      corner(var0, var1, var4 / 16.0F, var5 / 16.0F, var6 / 16.0F, var10, 0.0F, var2, var3, var13, 0.0F, var14);
      corner(var0, var1, var7 / 16.0F, var5 / 16.0F, var9 / 16.0F, var11, 0.0F, var2, var3, var13, 0.0F, var14);
      corner(var0, var1, var7 / 16.0F, var8 / 16.0F, var9 / 16.0F, var11, var12, var2, var3, var13, 0.0F, var14);
      corner(var0, var1, var4 / 16.0F, var8 / 16.0F, var6 / 16.0F, var10, var12, var2, var3, var13, 0.0F, var14);
   }

   private static void corner(
      Pose var0, VertexConsumer var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8, float var9, float var10, float var11
   ) {
      var1.vertex(var0.pose(), var2, var3, var4)
         .color(255, 255, 255, 255)
         .uv(var5, var6)
         .overlayCoords(var8)
         .uv2(var7)
         .normal(var0.normal(), var9, var10, var11)
         .endVertex();
   }

   private record Part(float[] pivot, float[][] quads) {
   }
}
