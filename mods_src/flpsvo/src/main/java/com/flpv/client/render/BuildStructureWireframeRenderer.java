package com.flpv.client.render;

import com.flpv.data.FLPVStructures;
import com.flpv.data.StructureCollisionGeometry;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class BuildStructureWireframeRenderer {
   private static final double PX = 0.0625;
   private static final Map<FLPVStructures, List<BuildStructureWireframeRenderer.Segment>> CACHE = new EnumMap<>(FLPVStructures.class);
   private static final int[][] FACES = new int[][]{{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};

   private BuildStructureWireframeRenderer() {
   }

   public static boolean render(FLPVStructures var0, PoseStack var1, BufferSource var2, float var3, float var4, float var5, float var6) {
      if (!var0.hasGeoModel()) {
         return false;
      } else if (var0.mesh() != null) {
         StructureCollisionGeometry.ModelBox var11 = StructureCollisionGeometry.boundsFor(var0);
         LevelRenderer.renderLineBox(
            var1, var2.getBuffer(RenderType.lines()), var11.minX(), 0.02, var11.minZ(), var11.maxX(), var11.maxY(), var11.maxZ(), var3, var4, var5, var6
         );
         var2.endBatch(RenderType.lines());
         return true;
      } else {
         List<BuildStructureWireframeRenderer.Segment> var7 = segmentsFor(var0);
         if (var7.isEmpty()) {
            return false;
         } else {
            var1.pushPose();
            var1.translate(var0.geoWorldXOffset(), var0.geoWorldYOffset(), var0.geoWorldZOffset());
            VertexConsumer var8 = var2.getBuffer(RenderType.lines());

            for (BuildStructureWireframeRenderer.Segment var10 : var7) {
               line(var1, var8, var10.a(), var10.b(), var3, var4, var5, var6);
            }

            var1.popPose();
            var2.endBatch(RenderType.lines());
            return true;
         }
      }
   }

   private static List<BuildStructureWireframeRenderer.Segment> segmentsFor(FLPVStructures var0) {
      synchronized (CACHE) {
         return CACHE.computeIfAbsent(var0, BuildStructureWireframeRenderer::loadSegments);
      }
   }

   private static List<BuildStructureWireframeRenderer.Segment> loadSegments(FLPVStructures var0) {
      String var1 = "assets/flpv/" + var0.geoPath();

      try {
         List var5;
         try (InputStream var2 = BuildStructureWireframeRenderer.class.getClassLoader().getResourceAsStream(var1)) {
            if (var2 == null) {
               return Collections.emptyList();
            }

            JsonObject var3 = JsonParser.parseReader(new InputStreamReader(var2, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray var4 = var3.getAsJsonArray("minecraft:geometry");
            if (var4 != null && !var4.isEmpty()) {
               ArrayList var19 = new ArrayList();

               for (JsonElement var7 : var4) {
                  JsonArray var8 = var7.getAsJsonObject().getAsJsonArray("bones");
                  if (var8 != null && !var8.isEmpty()) {
                     HashMap<String, BuildStructureWireframeRenderer.Bone> var9 = new HashMap<>();
                     ArrayList<BuildStructureWireframeRenderer.Bone> var10 = new ArrayList<>();

                     for (JsonElement var12 : var8) {
                        JsonObject var13 = var12.getAsJsonObject();
                        BuildStructureWireframeRenderer.Bone var14 = new BuildStructureWireframeRenderer.Bone(
                           stringOrNull(var13, "name"),
                           stringOrNull(var13, "parent"),
                           vec3(var13, "pivot"),
                           vec3(var13, "rotation"),
                           var13.getAsJsonArray("cubes")
                        );
                        var10.add(var14);
                        if (var14.name() != null) {
                           var9.put(var14.name(), var14);
                        }
                     }

                     for (BuildStructureWireframeRenderer.Bone var22 : var10) {
                        if (var22.cubes() != null) {
                           for (JsonElement var24 : var22.cubes()) {
                              addCubeSegments(var9, var22, var24.getAsJsonObject(), var19);
                           }
                        }
                     }
                  }
               }

               return var19.isEmpty() ? Collections.emptyList() : List.copyOf(var19);
            }

            var5 = Collections.emptyList();
         }

         return var5;
      } catch (IOException | RuntimeException var17) {
         return Collections.emptyList();
      }
   }

   private static void addCubeSegments(
      Map<String, BuildStructureWireframeRenderer.Bone> var0,
      BuildStructureWireframeRenderer.Bone var1,
      JsonObject var2,
      List<BuildStructureWireframeRenderer.Segment> var3
   ) {
      double[] var4 = vec3(var2, "origin");
      double[] var5 = vec3(var2, "size");
      double var6 = var2.has("inflate") ? var2.get("inflate").getAsDouble() : 0.0;
      if (!(var5[0] <= 0.0) && !(var5[1] <= 0.0) && !(var5[2] <= 0.0)) {
         var4[0] -= var6;
         var4[1] -= var6;
         var4[2] -= var6;
         var5[0] += var6 * 2.0;
         var5[1] += var6 * 2.0;
         var5[2] += var6 * 2.0;
         double[] var8 = var2.has("pivot") ? vec3(var2, "pivot") : var1.pivot();
         double[] var9 = vec3(var2, "rotation");
         BuildStructureWireframeRenderer.Point[] var10 = new BuildStructureWireframeRenderer.Point[8];

         for (int var11 = 0; var11 <= 1; var11++) {
            for (int var12 = 0; var12 <= 1; var12++) {
               for (int var13 = 0; var13 <= 1; var13++) {
                  double[] var14 = new double[]{var4[0] + var5[0] * var11, var4[1] + var5[1] * var12, var4[2] + var5[2] * var13};
                  var14 = rotateAround(var14, var8, var9);
                  var14 = applyBoneRotations(var14, var1, var0);
                  var10[index(var11, var12, var13)] = new BuildStructureWireframeRenderer.Point(var14[0] * 0.0625, var14[1] * 0.0625, var14[2] * 0.0625);
               }
            }
         }

         for (int[] var20 : FACES) {
            addFaceSegments(var10, var20, var3);
         }
      }
   }

   private static void addFaceSegments(BuildStructureWireframeRenderer.Point[] var0, int[] var1, List<BuildStructureWireframeRenderer.Segment> var2) {
      addSegment(var0[var1[0]], var0[var1[1]], var2);
      addSegment(var0[var1[1]], var0[var1[2]], var2);
      addSegment(var0[var1[2]], var0[var1[3]], var2);
      addSegment(var0[var1[3]], var0[var1[0]], var2);
      addSegment(var0[var1[0]], var0[var1[2]], var2);
   }

   private static void addSegment(
      BuildStructureWireframeRenderer.Point var0, BuildStructureWireframeRenderer.Point var1, List<BuildStructureWireframeRenderer.Segment> var2
   ) {
      if (var0 != null && var1 != null && !var0.equals(var1)) {
         var2.add(new BuildStructureWireframeRenderer.Segment(var0, var1));
      }
   }

   private static int index(int var0, int var1, int var2) {
      return var0 * 4 + var1 * 2 + var2;
   }

   private static void line(
      PoseStack var0,
      VertexConsumer var1,
      BuildStructureWireframeRenderer.Point var2,
      BuildStructureWireframeRenderer.Point var3,
      float var4,
      float var5,
      float var6,
      float var7
   ) {
      Matrix4f var8 = var0.last().pose();
      Matrix3f var9 = var0.last().normal();
      float var10 = (float)(var3.x() - var2.x());
      float var11 = (float)(var3.y() - var2.y());
      float var12 = (float)(var3.z() - var2.z());
      float var13 = (float)Math.sqrt(var10 * var10 + var11 * var11 + var12 * var12);
      if (!(var13 < 1.0E-5F)) {
         var10 /= var13;
         var11 /= var13;
         var12 /= var13;
         var1.vertex(var8, (float)var2.x(), (float)var2.y(), (float)var2.z())
            .color(var4, var5, var6, var7)
            .normal(var9, var10, var11, var12)
            .endVertex();
         var1.vertex(var8, (float)var3.x(), (float)var3.y(), (float)var3.z())
            .color(var4, var5, var6, var7)
            .normal(var9, var10, var11, var12)
            .endVertex();
      }
   }

   private static double[] applyBoneRotations(double[] var0, BuildStructureWireframeRenderer.Bone var1, Map<String, BuildStructureWireframeRenderer.Bone> var2) {
      double[] var3 = var0;
      BuildStructureWireframeRenderer.Bone var4 = var1;

      while (var4 != null) {
         var3 = rotateAround(var3, var4.pivot(), var4.rotation());
         var4 = var4.parent() == null ? null : (BuildStructureWireframeRenderer.Bone)var2.get(var4.parent());
      }

      return var3;
   }

   private static double[] rotateAround(double[] var0, double[] var1, double[] var2) {
      if (isZero(var2)) {
         return var0;
      } else {
         double var3 = var0[0] - var1[0];
         double var5 = var0[1] - var1[1];
         double var7 = var0[2] - var1[2];
         if (var2[0] != 0.0) {
            double var9 = Math.toRadians(-var2[0]);
            double var11 = Math.cos(var9);
            double var13 = Math.sin(var9);
            double var15 = var5 * var11 - var7 * var13;
            double var17 = var5 * var13 + var7 * var11;
            var5 = var15;
            var7 = var17;
         }

         if (var2[1] != 0.0) {
            double var19 = Math.toRadians(var2[1]);
            double var21 = Math.cos(var19);
            double var23 = Math.sin(var19);
            double var25 = var3 * var21 + var7 * var23;
            double var27 = -var3 * var23 + var7 * var21;
            var3 = var25;
            var7 = var27;
         }

         if (var2[2] != 0.0) {
            double var20 = Math.toRadians(-var2[2]);
            double var22 = Math.cos(var20);
            double var24 = Math.sin(var20);
            double var26 = var3 * var22 - var5 * var24;
            double var28 = var3 * var24 + var5 * var22;
            var3 = var26;
            var5 = var28;
         }

         return new double[]{var3 + var1[0], var5 + var1[1], var7 + var1[2]};
      }
   }

   private static boolean isZero(double[] var0) {
      return var0[0] == 0.0 && var0[1] == 0.0 && var0[2] == 0.0;
   }

   private static String stringOrNull(JsonObject var0, String var1) {
      JsonElement var2 = var0.get(var1);
      return var2 != null && !var2.isJsonNull() ? var2.getAsString() : null;
   }

   private static double[] vec3(JsonObject var0, String var1) {
      JsonArray var2 = var0.getAsJsonArray(var1);
      return var2 != null && var2.size() >= 3
         ? new double[]{var2.get(0).getAsDouble(), var2.get(1).getAsDouble(), var2.get(2).getAsDouble()}
         : new double[]{0.0, 0.0, 0.0};
   }

   private record Bone(String name, String parent, double[] pivot, double[] rotation, JsonArray cubes) {
   }

   private record Point(double x, double y, double z) {
   }

   private record Segment(BuildStructureWireframeRenderer.Point a, BuildStructureWireframeRenderer.Point b) {
   }
}
