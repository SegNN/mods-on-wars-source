package com.flpv.data;

import com.flpv.FLPV;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import javax.imageio.ImageIO;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

public final class StructureCollisionGeometry {
   private static final double PX = 0.0625;
   private static final double EPS = 1.0E-5;
   private static final int ALPHA_TRANSPARENT_MAX = 0;
   private static final double FLAT_PLANE_THICKNESS = 0.25;
   private static final int REGULAR_OPENING_RADIUS = 0;
   private static final int NET_OPENING_RADIUS = 2;
   private static final int ROTATED_ALPHA_TILE_SIZE = 2;
   private static final Map<FLPVStructures, List<StructureCollisionGeometry.ModelCube>> CUBE_CACHE = new EnumMap<>(FLPVStructures.class);
   private static final Map<FLPVStructures, List<StructureCollisionGeometry.ModelBox>> BOX_CACHE = new EnumMap<>(FLPVStructures.class);
   private static final Map<StructureCollisionGeometry.TemplateKey, StructureCollisionGeometry.CollisionTemplate> TEMPLATE_CACHE = new HashMap<>();
   private static final Map<StructureCollisionGeometry.TemplateKey, StructureCollisionGeometry.CollisionTemplate> PROJECTILE_TEMPLATE_CACHE = new HashMap<>();
   private static final Map<FLPVStructures, BufferedImage> TEXTURE_CACHE = new EnumMap<>(FLPVStructures.class);

   private StructureCollisionGeometry() {
   }

   public static List<StructureCollisionGeometry.ModelBox> boxesFor(FLPVStructures var0) {
      if (var0 != null && var0.hasGeoModel()) {
         synchronized (BOX_CACHE) {
            return BOX_CACHE.computeIfAbsent(var0, StructureCollisionGeometry::loadBoxes);
         }
      } else {
         return Collections.emptyList();
      }
   }

   public static StructureCollisionGeometry.ModelBox boundsFor(FLPVStructures var0) {
      List var1 = boxesFor(var0);
      if (var1.isEmpty()) {
         return new StructureCollisionGeometry.ModelBox(
            -var0.footprintHalfLength(), 0.0, -var0.footprintHalfDepth(), var0.footprintHalfLength(), var0.height(), var0.footprintHalfDepth()
         );
      } else {
         double var2 = Double.POSITIVE_INFINITY;
         double var4 = Double.POSITIVE_INFINITY;
         double var6 = Double.POSITIVE_INFINITY;
         double var8 = Double.NEGATIVE_INFINITY;
         double var10 = Double.NEGATIVE_INFINITY;
         double var12 = Double.NEGATIVE_INFINITY;

         for (StructureCollisionGeometry.ModelBox var15 : (List<StructureCollisionGeometry.ModelBox>)var1) {
            var2 = Math.min(var2, var15.minX());
            var4 = Math.min(var4, var15.minY());
            var6 = Math.min(var6, var15.minZ());
            var8 = Math.max(var8, var15.maxX());
            var10 = Math.max(var10, var15.maxY());
            var12 = Math.max(var12, var15.maxZ());
         }

         return new StructureCollisionGeometry.ModelBox(var2, var4, var6, var8, var10, var12);
      }
   }

   public static AABB worldBoundsFor(FLPVStructures var0, double var1, double var3, double var5, float var7) {
      if (var0 == null) {
         return new AABB(var1, var3, var5, var1, var3, var5);
      } else {
         List<StructureCollisionGeometry.ModelBox> var8 = boxesFor(var0);
         if (var8.isEmpty()) {
            double var35 = Math.toRadians(var7);
            double var11 = Math.cos(var35);
            double var13 = Math.sin(var35);
            double var15 = Math.abs(var11);
            double var17 = Math.abs(var13);
            double var19 = var0.hasGeoModel() ? var0.geoWorldXOffset() : var0.renderXOffset();
            double var21 = var0.hasGeoModel() ? var0.geoWorldZOffset() : var0.renderZOffset();
            double var23 = var1 + var19 * var11 + var21 * var13;
            double var36 = var5 - var19 * var13 + var21 * var11;
            double var27 = var0.footprintHalfLength() * var15 + var0.footprintHalfDepth() * var17;
            double var29 = var0.footprintHalfLength() * var17 + var0.footprintHalfDepth() * var15;
            double var31 = Math.max(var3, var3 + var0.renderYOffset() + var0.geoWorldYOffset());
            double var33 = var3 + var0.renderYOffset() + var0.geoWorldYOffset() + var0.height();
            return new AABB(var23 - var27, var31, var36 - var29, var23 + var27, var33, var36 + var29);
         } else {
            StructureCollisionGeometry.ModelBox var9 = boundsFor(var0);
            double var10 = Math.toRadians(var7);
            double var12 = Math.cos(var10);
            double var14 = Math.sin(var10);
            double var16 = var0.geoWorldXOffset() + var9.minX();
            double var18 = var0.geoWorldXOffset() + var9.maxX();
            double var20 = var0.geoWorldZOffset() + var9.minZ();
            double var22 = var0.geoWorldZOffset() + var9.maxZ();
            double[] var24 = new double[4];
            double[] var25 = new double[4];
            worldCorner(var16, var20, var1, var5, var12, var14, var24, var25, 0);
            worldCorner(var18, var20, var1, var5, var12, var14, var24, var25, 1);
            worldCorner(var16, var22, var1, var5, var12, var14, var24, var25, 2);
            worldCorner(var18, var22, var1, var5, var12, var14, var24, var25, 3);
            double var26 = Math.max(var3, var3 + var0.renderYOffset() + var0.geoWorldYOffset() + var9.minY());
            double var28 = var3 + var0.renderYOffset() + var0.geoWorldYOffset() + var9.maxY();
            return new AABB(min(var24), var26, min(var25), max(var24), var28, max(var25));
         }
      }
   }

   public static StructureCollisionGeometry.CollisionTemplate collisionTemplateFor(FLPVStructures var0, int var1) {
      return collisionTemplateFor(var0, var1, StructureCollisionGeometry.CollisionMode.MOVEMENT);
   }

   public static StructureCollisionGeometry.CollisionTemplate projectileCollisionTemplateFor(FLPVStructures var0, int var1) {
      return collisionTemplateFor(var0, var1, StructureCollisionGeometry.CollisionMode.PROJECTILE);
   }

   private static StructureCollisionGeometry.CollisionTemplate collisionTemplateFor(
      FLPVStructures var0, int var1, StructureCollisionGeometry.CollisionMode var2
   ) {
      if (var0 != null && var0.hasGeoModel()) {
         StructureCollisionGeometry.TemplateKey var3 = new StructureCollisionGeometry.TemplateKey(var0, Math.floorMod(var1, 4));
         Map<StructureCollisionGeometry.TemplateKey, StructureCollisionGeometry.CollisionTemplate> var4 = var2 == StructureCollisionGeometry.CollisionMode.PROJECTILE ? PROJECTILE_TEMPLATE_CACHE : TEMPLATE_CACHE;
         synchronized (var4) {
            return var4.computeIfAbsent(var3, var2x -> loadTemplate(var3, var2));
         }
      } else {
         return StructureCollisionGeometry.CollisionTemplate.empty(var0 == null ? -1 : var0.ordinal(), var1);
      }
   }

   private static StructureCollisionGeometry.CollisionTemplate loadTemplate(
      StructureCollisionGeometry.TemplateKey var0, StructureCollisionGeometry.CollisionMode var1
   ) {
      long var2 = System.nanoTime();
      Map<BlockPos, List<AABB>> var4 = var0.structure().mesh() != null ? ownBoxes(var0, var1) : buildBoxes(var0.structure(), 0.5, 0.0, 0.5, var0.rotationQuarter() * 90.0F, var1);
      int var5 = var4.values().stream().mapToInt(List::size).sum();
      FLPV.LOGGER
         .info(
            "Built {} collision template for {} rotation {}: {} parts in {} ms",
            new Object[]{var1.name().toLowerCase(Locale.ROOT), var0.structure().name(), var0.rotationQuarter(), var5, (System.nanoTime() - var2) / 1000000L}
         );
      return new StructureCollisionGeometry.CollisionTemplate(var0.structure().ordinal(), var0.rotationQuarter(), var4);
   }

   private static Map<BlockPos, List<AABB>> ownBoxes(StructureCollisionGeometry.TemplateKey var0, StructureCollisionGeometry.CollisionMode var1) {
      PvdModel var2 = PvdModel.of(var0.structure().mesh());
      LinkedHashMap<BlockPos, List<AABB>> var3 = new LinkedHashMap<>();

      for (AABB var5 : var1 == StructureCollisionGeometry.CollisionMode.PROJECTILE ? var2.bullets : var2.walls) {
         AABB var6 = PvdModel.turned(var5, var0.rotationQuarter()).move(0.5, 0.0, 0.5);
         int var7 = (int)Math.floor(var6.minX + 1.0E-5);
         int var8 = (int)Math.floor(var6.minY + 1.0E-5);
         int var9 = (int)Math.floor(var6.minZ + 1.0E-5);

         for (int var10 = var7; var10 < var6.maxX - 1.0E-5; var10++) {
            for (int var11 = var8; var11 < var6.maxY - 1.0E-5; var11++) {
               for (int var12 = var9; var12 < var6.maxZ - 1.0E-5; var12++) {
                  var3.computeIfAbsent(new BlockPos(var10, var11, var12), var0x -> new ArrayList());
               }
            }
         }

         var3.computeIfAbsent(new BlockPos(var7, var8, var9), var0x -> new ArrayList<>()).add(var6.move(-var7, -var8, -var9));
      }

      var3.replaceAll((var0x, var1x) -> List.copyOf(var1x));
      return Collections.unmodifiableMap(var3);
   }

   private static Map<BlockPos, List<AABB>> buildBoxes(
      FLPVStructures var0, double var1, double var3, double var5, float var7, StructureCollisionGeometry.CollisionMode var8
   ) {
      List<StructureCollisionGeometry.ModelCube> var9 = cubesFor(var0);
      if (var9.isEmpty()) {
         return Collections.emptyMap();
      } else {
         LinkedHashMap<BlockPos, List<AABB>> var10 = new LinkedHashMap<>();
         double var11 = Math.toRadians(var7);
         double var13 = Math.cos(var11);
         double var15 = Math.sin(var11);
         boolean var17 = usesAlphaCollision(var0);

         for (StructureCollisionGeometry.ModelCube var19 : var9) {
            if (!isTentDoorwayCube(var0, var19)) {
               if (var17 && var19.net()) {
                  if (var8 != StructureCollisionGeometry.CollisionMode.PROJECTILE
                     && !addAlphaAwareSheetShapes(var10, var0, var19, 2, var1, var3, var5, var13, var15)) {
                     addCubeShapes(var10, var0, var19, var1, var3, var5, var13, var15);
                  }
               } else if (!var17 || !addAlphaAwareSheetShapes(var10, var0, var19, 0, var1, var3, var5, var13, var15)) {
                  addCubeShapes(var10, var0, var19, var1, var3, var5, var13, var15);
               }
            }
         }

         if (var10.isEmpty()) {
            return Collections.emptyMap();
         } else {
            LinkedHashMap var21 = new LinkedHashMap();

            for (Entry<BlockPos, List<AABB>> var20 : var10.entrySet()) {
               var21.put((BlockPos)var20.getKey(), List.copyOf((Collection)var20.getValue()));
            }

            return Collections.unmodifiableMap(var21);
         }
      }
   }

   private static boolean usesAlphaCollision(FLPVStructures var0) {
      return var0 != null && var0.hasGeoModel();
   }

   public static List<BlockPos> collisionPositionsFor(FLPVStructures var0, double var1, double var3, double var5, float var7) {
      if (var0 != null && var0.hasGeoModel()) {
         List<StructureCollisionGeometry.ModelBox> var8 = boxesFor(var0);
         if (var8.isEmpty()) {
            return Collections.emptyList();
         } else {
            LinkedHashMap var9 = new LinkedHashMap();
            double var10 = Math.toRadians(var7);
            double var12 = Math.cos(var10);
            double var14 = Math.sin(var10);

            for (StructureCollisionGeometry.ModelBox var17 : var8) {
               addModelBoxPositions(var9, var0, var17, var1, var3, var5, var12, var14);
            }

            return var9.isEmpty() ? Collections.emptyList() : List.copyOf(var9.keySet());
         }
      } else {
         return Collections.emptyList();
      }
   }

   private static void addModelBoxPositions(
      Map<BlockPos, BlockPos> var0,
      FLPVStructures var1,
      StructureCollisionGeometry.ModelBox var2,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11
   ) {
      double var13 = var1.geoWorldXOffset() + var2.minX();
      double var15 = var1.geoWorldXOffset() + var2.maxX();
      double var17 = var1.geoWorldZOffset() + var2.minZ();
      double var19 = var1.geoWorldZOffset() + var2.maxZ();
      double[] var21 = new double[4];
      double[] var22 = new double[4];
      worldCorner(var13, var17, var3, var7, var9, var11, var21, var22, 0);
      worldCorner(var15, var17, var3, var7, var9, var11, var21, var22, 1);
      worldCorner(var13, var19, var3, var7, var9, var11, var21, var22, 2);
      worldCorner(var15, var19, var3, var7, var9, var11, var21, var22, 3);
      int var23 = (int)Math.floor(min(var21)) - 1;
      int var24 = (int)Math.ceil(max(var21)) + 1;
      int var25 = (int)Math.floor(min(var22)) - 1;
      int var26 = (int)Math.ceil(max(var22)) + 1;
      double var27 = Math.max(var5, var5 + var1.renderYOffset() + var1.geoWorldYOffset() + var2.minY());
      double var29 = var5 + var1.renderYOffset() + var1.geoWorldYOffset() + var2.maxY();
      if (!(var29 <= var27 + 1.0E-5)) {
         int var31 = (int)Math.floor(var27);
         int var32 = (int)Math.floor(var29 - 1.0E-5);

         for (int var33 = var23; var33 <= var24; var33++) {
            for (int var34 = var25; var34 <= var26; var34++) {
               double var35 = var33 + 0.5 - var3;
               double var37 = var34 + 0.5 - var7;
               double var39 = var35 * var9 - var37 * var11;
               double var41 = var35 * var11 + var37 * var9;
               double var43 = Math.min(var39 + 0.5, var15) - Math.max(var39 - 0.5, var13);
               double var45 = Math.min(var41 + 0.5, var19) - Math.max(var41 - 0.5, var17);
               if (var43 > 0.02 && var45 > 0.02) {
                  for (int var47 = var31; var47 <= var32; var47++) {
                     BlockPos var48 = new BlockPos(var33, var47, var34).immutable();
                     var0.putIfAbsent(var48, var48);
                  }
               }
            }
         }
      }
   }

   private static void worldCorner(double var0, double var2, double var4, double var6, double var8, double var10, double[] var12, double[] var13, int var14) {
      var12[var14] = var4 + var0 * var8 + var2 * var10;
      var13[var14] = var6 - var0 * var10 + var2 * var8;
   }

   private static List<StructureCollisionGeometry.ModelBox> loadBoxes(FLPVStructures var0) {
      if (var0.mesh() == null) {
         List<StructureCollisionGeometry.ModelCube> var7 = cubesFor(var0);
         if (var7.isEmpty()) {
            return Collections.emptyList();
         } else {
            ArrayList var8 = new ArrayList(var7.size());

            for (StructureCollisionGeometry.ModelCube var4 : var7) {
               if (!isTentDoorwayCube(var0, var4)) {
                  double[][] var5 = transformedCorners(var4, 0.0, 0.0, 0.0, var4.size()[0], var4.size()[1], var4.size()[2]);
                  StructureCollisionGeometry.ModelBox var6 = bounds(var5, false);
                  if (var6 != null) {
                     var8.add(var6);
                  }
               }
            }

            return var8.isEmpty() ? Collections.emptyList() : List.copyOf(var8);
         }
      } else {
         ArrayList var1 = new ArrayList();

         for (AABB var3 : PvdModel.of(var0.mesh()).walls) {
            var1.add(new StructureCollisionGeometry.ModelBox(var3.minX, var3.minY, var3.minZ, var3.maxX, var3.maxY, var3.maxZ));
         }

         return List.copyOf(var1);
      }
   }

   private static boolean isTentDoorwayCube(FLPVStructures var0, StructureCollisionGeometry.ModelCube var1) {
      if (var0 != FLPVStructures.MAIN_TENT_STRUCTURE) {
         return false;
      } else {
         double[] var2 = var1.origin();
         double[] var3 = var1.size();
         double var4 = var2[0] + var3[0] * 0.5;
         double var6 = var2[1] + var3[1] * 0.5;
         double var8 = var2[2] + var3[2] * 0.5;
         return Math.abs(var4) <= 18.0 && var6 <= 42.0 && Math.abs(var8) >= 58.0;
      }
   }

   private static List<StructureCollisionGeometry.ModelCube> cubesFor(FLPVStructures var0) {
      synchronized (CUBE_CACHE) {
         return CUBE_CACHE.computeIfAbsent(var0, StructureCollisionGeometry::loadCubes);
      }
   }

   private static List<StructureCollisionGeometry.ModelCube> loadCubes(FLPVStructures var0) {
      String var1 = "assets/flpv/" + var0.geoPath();

      try {
         List var5;
         try (InputStream var2 = StructureCollisionGeometry.class.getClassLoader().getResourceAsStream(var1)) {
            if (var2 == null) {
               return Collections.emptyList();
            }

            JsonObject var3 = JsonParser.parseReader(new InputStreamReader(var2, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray var4 = var3.getAsJsonArray("minecraft:geometry");
            if (var4 != null && !var4.isEmpty()) {
               ArrayList var21 = new ArrayList();

               for (JsonElement var7 : var4) {
                  JsonArray var8 = var7.getAsJsonObject().getAsJsonArray("bones");
                  if (var8 != null && !var8.isEmpty()) {
                     HashMap var9 = new HashMap();
                     ArrayList var10 = new ArrayList();

                     for (JsonElement var12 : var8) {
                        JsonObject var13 = var12.getAsJsonObject();
                        StructureCollisionGeometry.Bone var14 = new StructureCollisionGeometry.Bone(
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

                     for (StructureCollisionGeometry.Bone var24 : (List<StructureCollisionGeometry.Bone>)var10) {
                        if (var24.cubes() != null) {
                           List var25 = transformsFor(var24, var9);

                           for (JsonElement var15 : var24.cubes()) {
                              StructureCollisionGeometry.ModelCube var16 = cubeFromJson(var15.getAsJsonObject(), var24, var25);
                              if (var16 != null) {
                                 var21.add(var16);
                              }
                           }
                        }
                     }
                  }
               }

               return var21.isEmpty() ? Collections.emptyList() : List.copyOf(var21);
            }

            var5 = Collections.emptyList();
         }

         return var5;
      } catch (IOException | RuntimeException var19) {
         return Collections.emptyList();
      }
   }

   private static StructureCollisionGeometry.ModelCube cubeFromJson(
      JsonObject var0, StructureCollisionGeometry.Bone var1, List<StructureCollisionGeometry.Transform> var2
   ) {
      double[] var3 = vec3(var0, "origin");
      double[] var4 = vec3(var0, "size");
      double var5 = var0.has("inflate") ? var0.get("inflate").getAsDouble() : 0.0;
      boolean var7 = isNetBone(var1.name());

      for (int var8 = 0; var8 < 3; var8++) {
         if (var4[var8] < 0.0) {
            return null;
         }

         if (var4[var8] <= 1.0E-5) {
            var3[var8] -= 0.125;
            var4[var8] = 0.25;
         }
      }

      var3[0] -= var5;
      var3[1] -= var5;
      var3[2] -= var5;
      var4[0] += var5 * 2.0;
      var4[1] += var5 * 2.0;
      var4[2] += var5 * 2.0;
      if (!(var4[0] <= 0.0) && !(var4[1] <= 0.0) && !(var4[2] <= 0.0)) {
         double[] var13 = var0.has("pivot") ? vec3(var0, "pivot") : var1.pivot();
         double[] var9 = vec3(var0, "rotation");
         boolean var10 = hasArbitraryRotation(var9);

         for (StructureCollisionGeometry.Transform var12 : var2) {
            var10 |= hasArbitraryRotation(var12.rotation());
         }

         return new StructureCollisionGeometry.ModelCube(var3, var4, var13, var9, var2, var10, var7, faceUvs(var0));
      } else {
         return null;
      }
   }

   private static boolean isNetBone(String var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = var0.toLowerCase(Locale.ROOT);
         return var1.contains("сетка") || var1.contains("mesh") || var1.contains("net");
      }
   }

   private static Map<StructureCollisionGeometry.ModelFace, StructureCollisionGeometry.FaceUv> faceUvs(JsonObject var0) {
      JsonElement var1 = var0.get("uv");
      if (var1 != null && var1.isJsonObject()) {
         JsonObject var2 = var1.getAsJsonObject();
         EnumMap var3 = new EnumMap<>(StructureCollisionGeometry.ModelFace.class);

         for (StructureCollisionGeometry.ModelFace var7 : StructureCollisionGeometry.ModelFace.values()) {
            JsonObject var8 = var2.getAsJsonObject(var7.jsonName());
            if (var8 != null) {
               double[] var9 = vec2(var8, "uv");
               double[] var10 = vec2(var8, "uv_size");
               if (Math.abs(var10[0]) > 1.0E-5 && Math.abs(var10[1]) > 1.0E-5) {
                  var3.put(var7, new StructureCollisionGeometry.FaceUv(var9[0], var9[1], var10[0], var10[1]));
               }
            }
         }

         return var3.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(var3);
      } else {
         return Collections.emptyMap();
      }
   }

   private static List<StructureCollisionGeometry.Transform> transformsFor(
      StructureCollisionGeometry.Bone var0, Map<String, StructureCollisionGeometry.Bone> var1
   ) {
      ArrayList var2 = new ArrayList();
      StructureCollisionGeometry.Bone var3 = var0;

      while (var3 != null) {
         var2.add(new StructureCollisionGeometry.Transform(var3.pivot(), var3.rotation()));
         var3 = var3.parent() == null ? null : (StructureCollisionGeometry.Bone)var1.get(var3.parent());
      }

      return var2.isEmpty() ? Collections.emptyList() : List.copyOf(var2);
   }

   private static boolean addAlphaAwareSheetShapes(
      Map<BlockPos, List<AABB>> var0,
      FLPVStructures var1,
      StructureCollisionGeometry.ModelCube var2,
      int var3,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12
   ) {
      int var14 = thinAxis(var2.size());
      if (var14 < 0) {
         return false;
      } else {
         StructureCollisionGeometry.ModelFace var15 = bestSheetFace(var2, var14);
         if (var15 == null) {
            return false;
         } else {
            StructureCollisionGeometry.FaceUv var16 = var2.faceUvs().get(var15);
            BufferedImage var17 = textureFor(var1);
            if (var16 != null && var17 != null) {
               int var18 = Math.max(1, Math.min(256, (int)Math.round(Math.abs(var16.width()))));
               int var19 = Math.max(1, Math.min(256, (int)Math.round(Math.abs(var16.height()))));
               if (var18 >= var3 * 2 + 1 && var19 >= var3 * 2 + 1) {
                  boolean[][] var20 = sampleTransparency(var17, var16, var18, var19);
                  boolean[][] var21 = largeTransparentOpenings(var20, var18, var19, var3);
                  if (!containsTrue(var21)) {
                     return false;
                  } else {
                     boolean[][] var22 = new boolean[var19][var18];

                     for (int var23 = 0; var23 < var19; var23++) {
                        for (int var24 = 0; var24 < var18; var24++) {
                           if (!var21[var23][var24] && !var22[var23][var24]) {
                              int var25 = var2.arbitraryRotation() ? 2 : Integer.MAX_VALUE;
                              int var26 = 1;

                              while (var26 < var25 && var24 + var26 < var18 && !var21[var23][var24 + var26] && !var22[var23][var24 + var26]) {
                                 var26++;
                              }

                              int var27;
                              label90:
                              for (var27 = 1; var27 < var25 && var23 + var27 < var19; var27++) {
                                 for (int var28 = 0; var28 < var26; var28++) {
                                    if (var21[var23 + var27][var24 + var28] || var22[var23 + var27][var24 + var28]) {
                                       break label90;
                                    }
                                 }
                              }

                              for (int var30 = 0; var30 < var27; var30++) {
                                 for (int var29 = 0; var29 < var26; var29++) {
                                    var22[var23 + var30][var24 + var29] = true;
                                 }
                              }

                              addSheetRectangle(
                                 var0,
                                 var1,
                                 var2,
                                 var15,
                                 (double)var24 / var18,
                                 (double)(var24 + var26) / var18,
                                 (double)var23 / var19,
                                 (double)(var23 + var27) / var19,
                                 var4,
                                 var6,
                                 var8,
                                 var10,
                                 var12
                              );
                           }
                        }
                     }

                     return true;
                  }
               } else {
                  return false;
               }
            } else {
               return false;
            }
         }
      }
   }

   private static int thinAxis(double[] var0) {
      byte var1 = 0;
      if (var0[1] < var0[var1]) {
         var1 = 1;
      }

      if (var0[2] < var0[var1]) {
         var1 = 2;
      }

      int var2 = (var1 + 1) % 3;
      int var3 = (var1 + 2) % 3;
      return var0[var2] >= 1.0 && var0[var3] >= 1.0 ? var1 : -1;
   }

   private static StructureCollisionGeometry.ModelFace bestSheetFace(StructureCollisionGeometry.ModelCube var0, int var1) {
      StructureCollisionGeometry.ModelFace[] var2 = switch (var1) {
         case 0 -> new StructureCollisionGeometry.ModelFace[]{StructureCollisionGeometry.ModelFace.WEST, StructureCollisionGeometry.ModelFace.EAST};
         case 1 -> new StructureCollisionGeometry.ModelFace[]{StructureCollisionGeometry.ModelFace.UP, StructureCollisionGeometry.ModelFace.DOWN};
         default -> new StructureCollisionGeometry.ModelFace[]{StructureCollisionGeometry.ModelFace.NORTH, StructureCollisionGeometry.ModelFace.SOUTH};
      };
      StructureCollisionGeometry.ModelFace var3 = null;
      double var4 = 0.0;

      for (StructureCollisionGeometry.ModelFace var9 : var2) {
         StructureCollisionGeometry.FaceUv var10 = var0.faceUvs().get(var9);
         if (var10 != null) {
            double var11 = Math.abs(var10.width() * var10.height());
            if (var11 > var4) {
               var4 = var11;
               var3 = var9;
            }
         }
      }

      return var3;
   }

   private static BufferedImage textureFor(FLPVStructures var0) {
      synchronized (TEXTURE_CACHE) {
         BufferedImage var2 = TEXTURE_CACHE.get(var0);
         if (var2 != null) {
            return var2;
         } else {
            String var3 = "assets/flpv/" + var0.texturePath();

            BufferedImage var6;
            try (InputStream var4 = StructureCollisionGeometry.class.getClassLoader().getResourceAsStream(var3)) {
               BufferedImage var5 = var4 == null ? null : ImageIO.read(var4);
               if (var5 != null) {
                  TEXTURE_CACHE.put(var0, var5);
               }

               var6 = var5;
            } catch (IOException var10) {
               return null;
            }

            return var6;
         }
      }
   }

   private static boolean[][] sampleTransparency(BufferedImage var0, StructureCollisionGeometry.FaceUv var1, int var2, int var3) {
      boolean[][] var4 = new boolean[var3][var2];

      for (int var5 = 0; var5 < var3; var5++) {
         double var6 = var1.v() + (var5 + 0.5) * var1.height() / var3;
         int var8 = (int)Math.floor(var6);

         for (int var9 = 0; var9 < var2; var9++) {
            double var10 = var1.u() + (var9 + 0.5) * var1.width() / var2;
            int var12 = (int)Math.floor(var10);
            if (var12 >= 0 && var12 < var0.getWidth() && var8 >= 0 && var8 < var0.getHeight()) {
               var4[var5][var9] = var0.getRGB(var12, var8) >>> 24 <= 0;
            }
         }
      }

      return var4;
   }

   private static boolean[][] largeTransparentOpenings(boolean[][] var0, int var1, int var2, int var3) {
      boolean[][] var4 = new boolean[var2][var1];

      for (int var5 = var3; var5 < var2 - var3; var5++) {
         for (int var6 = var3; var6 < var1 - var3; var6++) {
            boolean var7 = true;

            for (int var8 = -var3; var8 <= var3 && var7; var8++) {
               for (int var9 = -var3; var9 <= var3; var9++) {
                  if (!var0[var5 + var8][var6 + var9]) {
                     var7 = false;
                     break;
                  }
               }
            }

            var4[var5][var6] = var7;
         }
      }

      boolean[][] var12 = new boolean[var2][var1];

      for (int var13 = 0; var13 < var2; var13++) {
         for (int var14 = 0; var14 < var1; var14++) {
            if (var0[var13][var14]) {
               for (int var15 = -var3; var15 <= var3 && !var12[var13][var14]; var15++) {
                  int var16 = var13 + var15;
                  if (var16 >= 0 && var16 < var2) {
                     for (int var10 = -var3; var10 <= var3; var10++) {
                        int var11 = var14 + var10;
                        if (var11 >= 0 && var11 < var1 && var4[var16][var11]) {
                           var12[var13][var14] = true;
                           break;
                        }
                     }
                  }
               }
            }
         }
      }

      return var12;
   }

   private static boolean containsTrue(boolean[][] var0) {
      for (boolean[] var4 : var0) {
         for (boolean var8 : var4) {
            if (var8) {
               return true;
            }
         }
      }

      return false;
   }

   private static void addSheetRectangle(
      Map<BlockPos, List<AABB>> var0,
      FLPVStructures var1,
      StructureCollisionGeometry.ModelCube var2,
      StructureCollisionGeometry.ModelFace var3,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      double var14,
      double var16,
      double var18,
      double var20
   ) {
      double var22;
      double var24;
      double var26;
      double var28;
      double var30;
      double var32;
      switch (var3) {
         case WEST:
         case EAST:
            var22 = 0.0;
            var28 = var2.size()[0];
            var24 = (1.0 - var10) * var2.size()[1];
            var30 = (var10 - var8) * var2.size()[1];
            var26 = var4 * var2.size()[2];
            var32 = (var6 - var4) * var2.size()[2];
            break;
         case NORTH:
            var22 = var4 * var2.size()[0];
            var28 = (var6 - var4) * var2.size()[0];
            var24 = (1.0 - var10) * var2.size()[1];
            var30 = (var10 - var8) * var2.size()[1];
            var26 = 0.0;
            var32 = var2.size()[2];
            break;
         case SOUTH:
            var22 = (1.0 - var6) * var2.size()[0];
            var28 = (var6 - var4) * var2.size()[0];
            var24 = (1.0 - var10) * var2.size()[1];
            var30 = (var10 - var8) * var2.size()[1];
            var26 = 0.0;
            var32 = var2.size()[2];
            break;
         case UP:
            var22 = var4 * var2.size()[0];
            var28 = (var6 - var4) * var2.size()[0];
            var24 = 0.0;
            var30 = var2.size()[1];
            var26 = (1.0 - var10) * var2.size()[2];
            var32 = (var10 - var8) * var2.size()[2];
            break;
         case DOWN:
            var22 = var4 * var2.size()[0];
            var28 = (var6 - var4) * var2.size()[0];
            var24 = 0.0;
            var30 = var2.size()[1];
            var26 = var8 * var2.size()[2];
            var32 = (var10 - var8) * var2.size()[2];
            break;
         default:
            throw new IllegalStateException("Unsupported model face: " + var3);
      }

      double[][] var34 = transformedCorners(var2, var22, var24, var26, var28, var30, var32);
      addWorldAabb(var0, var1, var34, var12, var14, var16, var18, var20);
   }

   private static void addCubeShapes(
      Map<BlockPos, List<AABB>> var0,
      FLPVStructures var1,
      StructureCollisionGeometry.ModelCube var2,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11
   ) {
      double var13 = var2.arbitraryRotation() ? voxelStepPixels(var1) : maxComponent(var2.size());
      if (var13 <= 1.0E-5) {
         var13 = 1.0;
      }

      for (double var15 = 0.0; var15 < var2.size()[0] - 1.0E-5; var15 += var13) {
         double var17 = Math.min(var13, var2.size()[0] - var15);

         for (double var19 = 0.0; var19 < var2.size()[1] - 1.0E-5; var19 += var13) {
            double var21 = Math.min(var13, var2.size()[1] - var19);

            for (double var23 = 0.0; var23 < var2.size()[2] - 1.0E-5; var23 += var13) {
               double var25 = Math.min(var13, var2.size()[2] - var23);
               double[][] var27 = transformedCorners(var2, var15, var19, var23, var17, var21, var25);
               addWorldAabb(var0, var1, var27, var3, var5, var7, var9, var11);
            }
         }
      }
   }

   private static void addWorldAabb(
      Map<BlockPos, List<AABB>> var0, FLPVStructures var1, double[][] var2, double var3, double var5, double var7, double var9, double var11
   ) {
      double var13 = Double.POSITIVE_INFINITY;
      double var15 = Double.POSITIVE_INFINITY;
      double var17 = Double.POSITIVE_INFINITY;
      double var19 = Double.NEGATIVE_INFINITY;
      double var21 = Double.NEGATIVE_INFINITY;
      double var23 = Double.NEGATIVE_INFINITY;

      for (double[] var28 : var2) {
         double var29 = var1.geoWorldXOffset() + var28[0];
         double var31 = var1.geoWorldZOffset() + var28[2];
         double var33 = var3 + var29 * var9 + var31 * var11;
         double var35 = var5 + var1.renderYOffset() + var1.geoWorldYOffset() + var28[1];
         double var37 = var7 - var29 * var11 + var31 * var9;
         var13 = Math.min(var13, var33);
         var15 = Math.min(var15, var35);
         var17 = Math.min(var17, var37);
         var19 = Math.max(var19, var33);
         var21 = Math.max(var21, var35);
         var23 = Math.max(var23, var37);
      }

      var15 = Math.max(var15, var5);
      if (!(var21 <= var15 + 1.0E-5) && !(var19 <= var13 + 1.0E-5) && !(var23 <= var17 + 1.0E-5)) {
         addSplitBox(var0, var13, var15, var17, var19, var21, var23);
      }
   }

   private static void addSplitBox(Map<BlockPos, List<AABB>> var0, double var1, double var3, double var5, double var7, double var9, double var11) {
      int var13 = (int)Math.floor(var1);
      int var14 = (int)Math.floor(var3);
      int var15 = (int)Math.floor(var5);
      int var16 = (int)Math.floor(var7 - 1.0E-5);
      int var17 = (int)Math.floor(var9 - 1.0E-5);
      int var18 = (int)Math.floor(var11 - 1.0E-5);

      for (int var19 = var13; var19 <= var16; var19++) {
         for (int var20 = var14; var20 <= var17; var20++) {
            for (int var21 = var15; var21 <= var18; var21++) {
               double var22 = clamp01(Math.max(var1, (double)var19) - var19);
               double var24 = clamp01(Math.max(var3, (double)var20) - var20);
               double var26 = clamp01(Math.max(var5, (double)var21) - var21);
               double var28 = clamp01(Math.min(var7, var19 + 1.0) - var19);
               double var30 = clamp01(Math.min(var9, var20 + 1.0) - var20);
               double var32 = clamp01(Math.min(var11, var21 + 1.0) - var21);
               if (!(var28 <= var22 + 1.0E-5) && !(var30 <= var24 + 1.0E-5) && !(var32 <= var26 + 1.0E-5)) {
                  BlockPos var34 = new BlockPos(var19, var20, var21).immutable();
                  AABB var35 = new AABB(var22, var24, var26, var28, var30, var32);
                  var0.computeIfAbsent(var34, var0x -> new ArrayList<>()).add(var35);
               }
            }
         }
      }
   }

   private static double[][] transformedCorners(
      StructureCollisionGeometry.ModelCube var0, double var1, double var3, double var5, double var7, double var9, double var11
   ) {
      double[][] var13 = new double[8][3];
      int var14 = 0;

      for (int var15 = 0; var15 <= 1; var15++) {
         for (int var16 = 0; var16 <= 1; var16++) {
            for (int var17 = 0; var17 <= 1; var17++) {
               double[] var18 = new double[]{
                  var0.origin()[0] + var1 + var7 * var15, var0.origin()[1] + var3 + var9 * var16, var0.origin()[2] + var5 + var11 * var17
               };
               var18 = rotateAround(var18, var0.pivot(), var0.rotation());

               for (StructureCollisionGeometry.Transform var20 : var0.transforms()) {
                  var18 = rotateAround(var18, var20.pivot(), var20.rotation());
               }

               var13[var14++] = new double[]{var18[0] * 0.0625, var18[1] * 0.0625, var18[2] * 0.0625};
            }
         }
      }

      return var13;
   }

   private static StructureCollisionGeometry.ModelBox bounds(double[][] var0, boolean var1) {
      double var2 = Double.POSITIVE_INFINITY;
      double var4 = Double.POSITIVE_INFINITY;
      double var6 = Double.POSITIVE_INFINITY;
      double var8 = Double.NEGATIVE_INFINITY;
      double var10 = Double.NEGATIVE_INFINITY;
      double var12 = Double.NEGATIVE_INFINITY;

      for (double[] var17 : var0) {
         var2 = Math.min(var2, var17[0]);
         var4 = Math.min(var4, var17[1]);
         var6 = Math.min(var6, var17[2]);
         var8 = Math.max(var8, var17[0]);
         var10 = Math.max(var10, var17[1]);
         var12 = Math.max(var12, var17[2]);
      }

      return !(var8 <= var2 + 1.0E-5) && !(var10 <= var4 + 1.0E-5) && !(var12 <= var6 + 1.0E-5)
         ? new StructureCollisionGeometry.ModelBox(var2, var4, var6, var8, var10, var12)
         : null;
   }

   private static double voxelStepPixels(FLPVStructures var0) {
      if (var0 == FLPVStructures.RADIO || var0 == FLPVStructures.RADIO_RELAY_STATION || var0 == FLPVStructures.MAIN_TENT_STRUCTURE) {
         return 4.0;
      } else if (var0 == FLPVStructures.AMMO || var0 == FLPVStructures.MAINTENANCE) {
         return 8.0;
      } else if (var0 == FLPVStructures.SAND_BLOCKS) {
         return 8.0;
      } else {
         return var0 != FLPVStructures.SANDBAGS_LOW && var0 != FLPVStructures.SANDBAGS_WALL ? 4.0 : 4.0;
      }
   }

   private static double maxComponent(double[] var0) {
      return Math.max(1.0, Math.max(var0[0], Math.max(var0[1], var0[2])));
   }

   private static double min(double[] var0) {
      double var1 = var0[0];

      for (int var3 = 1; var3 < var0.length; var3++) {
         var1 = Math.min(var1, var0[var3]);
      }

      return var1;
   }

   private static double max(double[] var0) {
      double var1 = var0[0];

      for (int var3 = 1; var3 < var0.length; var3++) {
         var1 = Math.max(var1, var0[var3]);
      }

      return var1;
   }

   private static double clamp01(double var0) {
      return Math.max(0.0, Math.min(1.0, var0));
   }

   private static boolean isGridAligned(double var0, double var2, double var4) {
      return isNearInteger(var0 - 0.5) && isNearInteger(var2) && isNearInteger(var4 - 0.5);
   }

   private static boolean isQuarterTurn(float var0) {
      if (!Float.isFinite(var0)) {
         return false;
      } else {
         float var1 = (var0 % 360.0F + 360.0F) % 360.0F;
         return Math.abs(var1 - Math.round(var1 / 90.0F) * 90.0F) < 0.001F;
      }
   }

   private static int quarterTurn(float var0) {
      float var1 = (var0 % 360.0F + 360.0F) % 360.0F;
      return Math.floorMod(Math.round(var1 / 90.0F), 4);
   }

   private static boolean isNearInteger(double var0) {
      return Math.abs(var0 - Math.rint(var0)) < 1.0E-4;
   }

   private static boolean hasArbitraryRotation(double[] var0) {
      return !isRightAngle(var0[0]) || !isRightAngle(var0[1]) || !isRightAngle(var0[2]);
   }

   private static boolean isRightAngle(double var0) {
      double var2 = Math.abs(var0 % 90.0);
      return var2 < 1.0E-4 || Math.abs(var2 - 90.0) < 1.0E-4;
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

   private static double[] vec2(JsonObject var0, String var1) {
      JsonArray var2 = var0.getAsJsonArray(var1);
      return var2 != null && var2.size() >= 2 ? new double[]{var2.get(0).getAsDouble(), var2.get(1).getAsDouble()} : new double[]{0.0, 0.0};
   }

   private record Bone(String name, String parent, double[] pivot, double[] rotation, JsonArray cubes) {
   }

   private static enum CollisionMode {
      MOVEMENT,
      PROJECTILE;
   }

   public static final class CollisionTemplate {
      private final int structureOrdinal;
      private final int rotationQuarter;
      private final Map<BlockPos, List<AABB>> relativeBoxes;

      private CollisionTemplate(int var1, int var2, Map<BlockPos, List<AABB>> var3) {
         this.structureOrdinal = var1;
         this.rotationQuarter = Math.floorMod(var2, 4);
         this.relativeBoxes = var3.isEmpty() ? Collections.emptyMap() : Collections.unmodifiableMap(new LinkedHashMap<>(var3));
      }

      private static StructureCollisionGeometry.CollisionTemplate empty(int var0, int var1) {
         return new StructureCollisionGeometry.CollisionTemplate(var0, var1, Collections.emptyMap());
      }

      public int structureOrdinal() {
         return this.structureOrdinal;
      }

      public int rotationQuarter() {
         return this.rotationQuarter;
      }

      public Map<BlockPos, List<AABB>> relativeBoxes() {
         return this.relativeBoxes;
      }
   }

   private record FaceUv(double u, double v, double width, double height) {
   }

   public record ModelBox(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
   }

   private record ModelCube(
      double[] origin,
      double[] size,
      double[] pivot,
      double[] rotation,
      List<StructureCollisionGeometry.Transform> transforms,
      boolean arbitraryRotation,
      boolean net,
      Map<StructureCollisionGeometry.ModelFace, StructureCollisionGeometry.FaceUv> faceUvs
   ) {
   }

   private static enum ModelFace {
      NORTH("north"),
      EAST("east"),
      SOUTH("south"),
      WEST("west"),
      UP("up"),
      DOWN("down");

      private final String jsonName;

      private ModelFace(String var3) {
         this.jsonName = var3;
      }

      private String jsonName() {
         return this.jsonName;
      }
   }

   private record TemplateKey(FLPVStructures structure, int rotationQuarter) {
   }

   private record Transform(double[] pivot, double[] rotation) {
   }
}
