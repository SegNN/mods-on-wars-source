package com.flpv.client.shovel;

import com.flpv.FLPV;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ShovelModel {
   public static final ResourceLocation TEXTURE = new ResourceLocation("flpv", "textures/item/shovel.png");
   private static final ResourceLocation FILE = new ResourceLocation("flpv", "models/entity/shovel_bb.json");
   private static List<ShovelModel.Quad> quads;

   private ShovelModel() {
   }

   private static synchronized List<ShovelModel.Quad> quads() {
      if (quads != null) {
         return quads;
      } else {
         quads = new ArrayList<>();

         try (InputStreamReader var0 = new InputStreamReader(Minecraft.getInstance().getResourceManager().open(FILE), StandardCharsets.UTF_8)) {
            JsonObject var1 = JsonParser.parseReader(var0).getAsJsonObject();
            float var2 = var1.getAsJsonArray("texture").get(0).getAsFloat();
            float var3 = var1.getAsJsonArray("texture").get(1).getAsFloat();

            for (JsonElement var5 : var1.getAsJsonArray("cubes")) {
               bake(var5.getAsJsonObject(), var2, var3);
            }
         } catch (Exception var8) {
            FLPV.LOGGER.warn("[FLPV] shovel model not read: {}", var8.toString());
         }

         return quads;
      }
   }

   private static float[] v3(JsonArray var0) {
      return new float[]{var0.get(0).getAsFloat(), var0.get(1).getAsFloat(), var0.get(2).getAsFloat()};
   }

   private static Matrix4f turn(float[] var0, float[] var1) {
      return new Matrix4f()
         .translate(var0[0], var0[1], var0[2])
         .rotateZ((float)Math.toRadians(var1[2]))
         .rotateY((float)Math.toRadians(var1[1]))
         .rotateX((float)Math.toRadians(var1[0]))
         .translate(-var0[0], -var0[1], -var0[2]);
   }

   private static void bake(JsonObject var0, float var1, float var2) {
      float[] var3 = v3(var0.getAsJsonArray("from"));
      float[] var4 = v3(var0.getAsJsonArray("to"));
      Matrix4f var5 = new Matrix4f();

      for (JsonElement var7 : var0.getAsJsonArray("groups")) {
         JsonObject var8 = var7.getAsJsonObject();
         var5.mul(turn(v3(var8.getAsJsonArray("origin")), v3(var8.getAsJsonArray("rotation"))));
      }

      var5.mul(turn(v3(var0.getAsJsonArray("origin")), v3(var0.getAsJsonArray("rotation"))));
      Matrix3f var25 = new Matrix3f(var5);
      float var26 = var3[0];
      float var27 = var3[1];
      float var9 = var3[2];
      float var10 = var4[0];
      float var11 = var4[1];
      float var12 = var4[2];

      for (Entry var14 : var0.getAsJsonObject("faces").entrySet()) {
         JsonArray var15 = ((JsonElement)var14.getValue()).getAsJsonArray();
         float var16 = var15.get(0).getAsFloat() / var1;
         float var17 = var15.get(1).getAsFloat() / var2;
         float var18 = var15.get(2).getAsFloat() / var1;
         float var19 = var15.get(3).getAsFloat() / var2;
         String var22 = (String)var14.getKey();
         float[][] var20;
         float[] var21;
         switch (var22) {
            case "north":
               var20 = new float[][]{{var10, var11, var9}, {var10, var27, var9}, {var26, var27, var9}, {var26, var11, var9}};
               var21 = new float[]{0.0F, 0.0F, -1.0F};
               break;
            case "south":
               var20 = new float[][]{{var26, var11, var12}, {var26, var27, var12}, {var10, var27, var12}, {var10, var11, var12}};
               var21 = new float[]{0.0F, 0.0F, 1.0F};
               break;
            case "east":
               var20 = new float[][]{{var10, var11, var12}, {var10, var27, var12}, {var10, var27, var9}, {var10, var11, var9}};
               var21 = new float[]{1.0F, 0.0F, 0.0F};
               break;
            case "west":
               var20 = new float[][]{{var26, var11, var9}, {var26, var27, var9}, {var26, var27, var12}, {var26, var11, var12}};
               var21 = new float[]{-1.0F, 0.0F, 0.0F};
               break;
            case "up":
               var20 = new float[][]{{var26, var11, var9}, {var26, var11, var12}, {var10, var11, var12}, {var10, var11, var9}};
               var21 = new float[]{0.0F, 1.0F, 0.0F};
               break;
            case "down":
               var20 = new float[][]{{var26, var27, var12}, {var26, var27, var9}, {var10, var27, var9}, {var10, var27, var12}};
               var21 = new float[]{0.0F, -1.0F, 0.0F};
               break;
            default:
               continue;
         }

         float[] var28 = new float[12];

         for (int var29 = 0; var29 < 4; var29++) {
            Vector3f var24 = var5.transformPosition(new Vector3f(var20[var29][0], var20[var29][1], var20[var29][2]));
            var28[var29 * 3] = var24.x;
            var28[var29 * 3 + 1] = var24.y;
            var28[var29 * 3 + 2] = var24.z;
         }

         Vector3f var30 = var25.transform(new Vector3f(var21[0], var21[1], var21[2])).normalize();
         quads.add(new ShovelModel.Quad(var28, new float[]{var16, var17, var16, var19, var18, var19, var18, var17}, new float[]{var30.x, var30.y, var30.z}));
      }
   }

   public static void render(PoseStack var0, MultiBufferSource var1, int var2) {
      List<ShovelModel.Quad> var3 = quads();
      if (!var3.isEmpty()) {
         VertexConsumer var4 = var1.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
         var0.pushPose();
         var0.scale(0.0625F, 0.0625F, 0.0625F);
         Matrix4f var5 = var0.last().pose();
         Matrix3f var6 = var0.last().normal();

         for (ShovelModel.Quad var8 : var3) {
            Vector3f var9 = var6.transform(new Vector3f(var8.n[0], var8.n[1], var8.n[2]));

            for (int var10 = 0; var10 < 4; var10++) {
               var4.vertex(var5, var8.xyz[var10 * 3], var8.xyz[var10 * 3 + 1], var8.xyz[var10 * 3 + 2])
                  .color(255, 255, 255, 255)
                  .uv(var8.uv[var10 * 2], var8.uv[var10 * 2 + 1])
                  .overlayCoords(OverlayTexture.NO_OVERLAY)
                  .uv2(var2)
                  .normal(var9.x, var9.y, var9.z)
                  .endVertex();
            }
         }

         var0.popPose();
      }
   }

   static Quaternionf euler(float[] var0) {
      return new Quaternionf().rotationZYX((float)Math.toRadians(var0[2]), (float)Math.toRadians(var0[1]), (float)Math.toRadians(var0[0]));
   }

   private record Quad(float[] xyz, float[] uv, float[] n) {
   }
}
