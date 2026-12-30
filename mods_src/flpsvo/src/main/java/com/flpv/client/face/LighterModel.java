package com.flpv.client.face;

import com.flpv.FLPV;
import com.flpv.client.atmo.FLPVShaderPack;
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
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class LighterModel {
   private static final ResourceLocation RIG = new ResourceLocation("flpv", "rigs/lighter.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("flpv", "textures/entity/lighter.png");
   private static final ResourceLocation FLAME = new ResourceLocation("flpv", "textures/entity/lighter_flame.png");
   private static final ResourceLocation GLOW = new ResourceLocation("flpv", "textures/item/lighter_glow.png");
   static final Vector3f FIRE = new Vector3f(-0.02F, 2.83F, 0.0F);
   public static final float HEIGHT = 3.4F;
   private static final int FRAMES = 16;
   private static final int PIECES = 6;
   private static final float OPEN = 118.0F;
   private static Map<String, LighterModel.Part> parts;
   private static float wide = 128.0F;
   private static float high = 64.0F;

   private LighterModel() {
   }

   @SubscribeEvent
   public static void reloads(RegisterClientReloadListenersEvent var0) {
      var0.registerReloadListener((ResourceManagerReloadListener)var0x -> parts = null);
   }

   private static Map<String, LighterModel.Part> parts() {
      if (parts != null) {
         return parts;
      } else {
         HashMap var0 = new HashMap();

         try (BufferedReader var1 = Minecraft.getInstance().getResourceManager().getResourceOrThrow(RIG).openAsReader()) {
            JsonObject var2 = JsonParser.parseReader(var1).getAsJsonObject();
            JsonArray var3 = var2.getAsJsonArray("size");
            wide = var3.get(0).getAsFloat();
            high = var3.get(1).getAsFloat();

            for (Entry var5 : var2.getAsJsonObject("parts").entrySet()) {
               JsonArray var6 = ((JsonElement)var5.getValue()).getAsJsonObject().getAsJsonArray("quads");
               float[][] var7 = new float[var6.size()][];

               for (int var8 = 0; var8 < var7.length; var8++) {
                  var7[var8] = floats(var6.get(var8).getAsJsonArray());
               }

               var0.put((String)var5.getKey(), new LighterModel.Part(floats(((JsonElement)var5.getValue()).getAsJsonObject().getAsJsonArray("pivot")), var7));
            }
         } catch (Exception var11) {
            FLPV.LOGGER.error("[Lighter] cannot load the model", var11);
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

   public static void draw(PoseStack var0, MultiBufferSource var1, int var2, int var3, float var4, float var5) {
      VertexConsumer var6 = var1.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
      parts()
         .forEach(
            (var6x, var7) -> {
               float var8 = var6x.equals("lid") ? var4 * 118.0F : (var6x.equals("wheel") ? var5 : 0.0F);
               var0.pushPose();
               if (var8 != 0.0F) {
                  var0.translate(var7.pivot[0] / 16.0F, var7.pivot[1] / 16.0F, var7.pivot[2] / 16.0F);
                  var0.mulPose(Axis.ZP.rotationDegrees(var8));
                  var0.translate(-var7.pivot[0] / 16.0F, -var7.pivot[1] / 16.0F, -var7.pivot[2] / 16.0F);
               }

               Pose var9 = var0.last();

               for (float[] var13 : var7.quads) {
                  for (int var14 = 0; var14 < 4; var14++) {
                     var6.vertex(var9.pose(), var13[var14 * 3] / 16.0F, var13[var14 * 3 + 1] / 16.0F, var13[var14 * 3 + 2] / 16.0F)
                        .color(255, 255, 255, 255)
                        .uv(var13[12 + var14 * 2] / wide, var13[13 + var14 * 2] / high)
                        .overlayCoords(var3)
                        .uv2(var2)
                        .normal(var9.normal(), var13[20], var13[21], var13[22])
                        .endVertex();
                  }
               }

               var0.popPose();
            }
         );
   }

   static Vector3f up() {
      float var0 = Minecraft.getInstance().gameRenderer.getMainCamera().getXRot() * (float) (Math.PI / 180.0);
      return new Vector3f(0.0F, Mth.cos(var0), Mth.sin(var0));
   }

   static Vector3f fire(PoseStack var0) {
      return var0.last().pose().transformPosition(new Vector3f(FIRE).div(16.0F));
   }

   static void flame(PoseStack var0, MultiBufferSource var1, float var2, Vector3f var3, Vector3f var4, float var5, float var6) {
      if (!(var2 < 0.03F)) {
         Vector3f var7 = fire(var0);
         Vector3f var8 = up();
         float var9 = var0.last().pose().transformDirection(new Vector3f(0.0F, 0.0625F, 0.0F)).length();
         float var10 = var9 * 2.05F * var2 * (0.95F + 0.05F * Mth.sin(var6 * 31.0F)) * (1.0F - 0.15F * var5);
         float var11 = var9 * 1.1F * (0.55F + 0.45F * Math.min(1.0F, var2));
         Vector3f var12 = new Vector3f(var8).mul(var10).add(var7);
         Vector3f var13 = var4 == null ? new Vector3f() : new Vector3f(var4).sub(var12).mul(0.85F * var5);
         Vector3f[] var14 = new Vector3f[7];

         for (int var15 = 0; var15 <= 6; var15++) {
            float var16 = var15 / 6.0F;
            float var17 = (float)Math.pow(var16, 1.6);
            var14[var15] = new Vector3f(var8).mul(var16 * var10).add(var7).add(new Vector3f(var13).mul(var17));
            if (var3 != null) {
               var14[var15].add(new Vector3f(var3).mul(var17));
            }
         }

         int var28 = Math.floorMod((int)(var6 * 20.0F), 16);
         float var29 = var28 / 16.0F;
         float var30 = (var28 + 1) / 16.0F;
         int var18 = Math.round(255.0F * Mth.clamp(var2 * 2.5F, 0.0F, 1.0F));
         VertexConsumer var19 = var1.getBuffer(RenderType.entityTranslucentEmissive(FLAME));
         Vector3f[] var20 = new Vector3f[7];

         for (int var21 = 0; var21 <= 6; var21++) {
            var20[var21] = new Vector3f(var14[Math.min(6, var21 + 1)]).sub(var14[Math.max(0, var21 - 1)]).cross(var14[var21]).normalize().mul(var11 / 2.0F);
         }

         for (int var32 = 0; var32 < 6; var32++) {
            float var22 = 1.0F - var32 / 6.0F;
            float var23 = 1.0F - (var32 + 1) / 6.0F;
            corner(var19, var14[var32], var20[var32], 1.0F, var29, var22, var8, var18);
            corner(var19, var14[var32], var20[var32], -1.0F, var30, var22, var8, var18);
            corner(var19, var14[var32 + 1], var20[var32 + 1], -1.0F, var30, var23, var8, var18);
            corner(var19, var14[var32 + 1], var20[var32 + 1], 1.0F, var29, var23, var8, var18);
         }

         if (!FLPVShaderPack.running()) {
            Vector3f var33 = var14[3];
            var33.mul(Math.max(0.5F, 1.0F - var9 * 2.0F / var33.length()));
            float var34 = 0.9F + 0.07F * Mth.sin(var6 * 23.0F) + 0.05F * Mth.sin(var6 * 57.0F);
            float var35 = var9 * 6.5F * var34 * Math.min(1.0F, var2);
            var19 = var1.getBuffer(RenderType.eyes(GLOW));
            int var24 = Math.round(150.0F * var34 * Mth.clamp(var2, 0.0F, 1.0F));

            for (int var25 = 0; var25 < 4; var25++) {
               float var26 = var25 != 0 && var25 != 3 ? 1.0F : -1.0F;
               float var27 = var25 < 2 ? -1.0F : 1.0F;
               var19.vertex(var33.x + var26 * var35, var33.y + var27 * var35, var33.z)
                  .color(var24, var24, var24, 255)
                  .uv((var26 + 1.0F) / 2.0F, (1.0F - var27) / 2.0F)
                  .overlayCoords(OverlayTexture.NO_OVERLAY)
                  .uv2(15728880)
                  .normal(var8.x, var8.y, var8.z)
                  .endVertex();
            }
         }
      }
   }

   private static void corner(VertexConsumer var0, Vector3f var1, Vector3f var2, float var3, float var4, float var5, Vector3f var6, int var7) {
      var0.vertex(var1.x + var2.x * var3, var1.y + var2.y * var3, var1.z + var2.z * var3)
         .color(255, 255, 255, var7)
         .uv(var4, var5)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(var6.x, var6.y, var6.z)
         .endVertex();
   }

   static void sparks(PoseStack var0, MultiBufferSource var1, float var2, int var3) {
      if (!(var2 < 0.0F) && !(var2 > 0.45F)) {
         Matrix4f var4 = var0.last().pose();
         Vector3f var5 = var4.transformPosition(new Vector3f(0.45F, 2.92F, 0.0F).div(16.0F));
         Vector3f var6 = up();
         float var7 = var4.transformDirection(new Vector3f(0.0F, 0.0625F, 0.0F)).length();
         RandomSource var8 = RandomSource.create(var3);
         VertexConsumer var9 = var1.getBuffer(RenderType.eyes(FLAME));

         for (int var10 = 0; var10 < 16; var10++) {
            Vector3f var11 = var4.transformDirection(
                  new Vector3f(-0.75F + 0.7F * (var8.nextFloat() - 0.5F), 0.55F + 0.8F * var8.nextFloat(), 0.9F * (var8.nextFloat() - 0.5F))
               )
               .normalize()
               .mul(var7 * (6.0F + 16.0F * var8.nextFloat()));
            float var12 = 0.1F + 0.32F * var8.nextFloat();
            float var13 = (var2 - 0.03F * var8.nextFloat()) / var12;
            if (!(var13 <= 0.0F) && !(var13 >= 1.0F)) {
               float var14 = var13 * var12;
               Vector3f var15 = new Vector3f(var11).mul(var14 * (1.0F - 0.45F * var13)).add(var5).add(new Vector3f(var6).mul(-var7 * 34.0F * var14 * var14));
               Vector3f var16 = new Vector3f(var11).mul(1.0F - 0.9F * var13).add(new Vector3f(var6).mul(-var7 * 68.0F * var14));
               Vector3f var17 = new Vector3f(var16).cross(var15).normalize().mul(var7 * 0.055F);
               var16.normalize().mul(var7 * (0.1F + 0.22F * (1.0F - var13)));
               float var18 = 1.0F - 0.35F * var13 * var13;
               float var19 = 0.85F - 0.65F * var13;
               float var20 = 0.55F * (1.0F - var13) * (1.0F - var13);

               for (int var21 = 0; var21 < 4; var21++) {
                  float var22 = var21 != 0 && var21 != 3 ? 1.0F : -1.0F;
                  float var23 = var21 < 2 ? -1.0F : 1.0F;
                  var9.vertex(
                        var15.x + var16.x * var22 + var17.x * var23, var15.y + var16.y * var22 + var17.y * var23, var15.z + var16.z * var22 + var17.z * var23
                     )
                     .color(var18, var19, var20, 1.0F)
                     .uv(0.033203125F, 0.6041667F)
                     .overlayCoords(OverlayTexture.NO_OVERLAY)
                     .uv2(15728880)
                     .normal(0.0F, 1.0F, 0.0F)
                     .endVertex();
               }

               for (int var24 = 3; var24 >= 0; var24--) {
                  float var25 = var24 != 0 && var24 != 3 ? 1.0F : -1.0F;
                  float var26 = var24 < 2 ? -1.0F : 1.0F;
                  var9.vertex(
                        var15.x + var16.x * var25 + var17.x * var26, var15.y + var16.y * var25 + var17.y * var26, var15.z + var16.z * var25 + var17.z * var26
                     )
                     .color(var18, var19, var20, 1.0F)
                     .uv(0.033203125F, 0.6041667F)
                     .overlayCoords(OverlayTexture.NO_OVERLAY)
                     .uv2(15728880)
                     .normal(0.0F, 1.0F, 0.0F)
                     .endVertex();
               }
            }
         }
      }
   }

   private record Part(float[] pivot, float[][] quads) {
   }
}
