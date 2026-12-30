package com.flpv.client.face;

import com.flpv.FLPV;
import com.flpv.item.EnergyDrinkItem;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import java.io.BufferedReader;
import java.util.Arrays;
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
final class CanModel {
   static final float HEIGHT = 6.4F;
   static final Vector3f LIP = new Vector3f(0.0F, 6.36F, 0.86F);
   static final Vector3f RING = new Vector3f(0.0F, 6.26F, -0.52F);
   static final Vector3f HOLE = new Vector3f(0.0F, 6.3F, 0.38F);
   private static final ResourceLocation RIG = new ResourceLocation("flpv", "rigs/energy_can.json");
   private static final ResourceLocation[] TEXTURES = Arrays.stream(EnergyDrinkItem.Kind.values())
      .map(var0 -> new ResourceLocation("flpv", "textures/entity/energy_can_" + var0.id + ".png"))
      .toArray(ResourceLocation[]::new);
   private static Map<String, CanModel.Part> parts;
   private static float wide = 256.0F;
   private static float high = 256.0F;

   private CanModel() {
   }

   @SubscribeEvent
   public static void reloads(RegisterClientReloadListenersEvent var0) {
      var0.registerReloadListener((ResourceManagerReloadListener)var0x -> parts = null);
   }

   private static Map<String, CanModel.Part> parts() {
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

               var0.put((String)var5.getKey(), new CanModel.Part(floats(((JsonElement)var5.getValue()).getAsJsonObject().getAsJsonArray("pivot")), var7));
            }
         } catch (Exception var11) {
            FLPV.LOGGER.error("[Drink] cannot load the can", var11);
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

   static void draw(PoseStack var0, MultiBufferSource var1, int var2, int var3, EnergyDrinkItem.Kind var4, float var5, boolean var6, float var7) {
      VertexConsumer var8 = var1.getBuffer(RenderType.entityCutoutNoCull(TEXTURES[var4.ordinal()]));

      for (Entry var10 : parts().entrySet()) {
         boolean var11 = var5 != 0.0F && ((String)var10.getKey()).equals("tab");
         if (var6 || !((String)var10.getKey()).equals("hole")) {
            CanModel.Part var12 = (CanModel.Part)var10.getValue();
            var0.pushPose();
            if (var11) {
               var0.translate(var12.pivot[0] / 16.0F, var12.pivot[1] / 16.0F, var12.pivot[2] / 16.0F);
               var0.mulPose(Axis.XP.rotationDegrees(var5));
               var0.translate(-var12.pivot[0] / 16.0F, -var12.pivot[1] / 16.0F, -var12.pivot[2] / 16.0F);
            }

            Pose var13 = var0.last();

            for (float[] var17 : var12.quads) {
               for (int var18 = 0; var18 < 4; var18++) {
                  float var19 = var17[var18 * 3];
                  float var20 = var17[var18 * 3 + 1];
                  float var21 = var17[var18 * 3 + 2];
                  if (var7 > 0.0F) {
                     float var22 = Mth.sin(Mth.clamp(var20 / 6.4F, 0.0F, 1.0F) * (float) Math.PI);
                     float var23 = 0.1F * Mth.sin(var20 * 4.1F + (var19 > 0.0F ? 1.3F : 0.0F));
                     var19 *= 1.0F - var7 * (0.42F + var23) * var22;
                     var21 *= 1.0F - var7 * (0.1F - var23) * var22;
                     var20 -= var7 * 0.1F * var20;
                  }

                  var8.vertex(var13.pose(), var19 / 16.0F, var20 / 16.0F, var21 / 16.0F)
                     .color(255, 255, 255, 255)
                     .uv(var17[12 + var18 * 2] / wide, var17[13 + var18 * 2] / high)
                     .overlayCoords(var3)
                     .uv2(var2)
                     .normal(var13.normal(), var17[20], var17[21], var17[22])
                     .endVertex();
               }
            }

            var0.popPose();
         }
      }
   }

   private record Part(float[] pivot, float[][] quads) {
   }
}
