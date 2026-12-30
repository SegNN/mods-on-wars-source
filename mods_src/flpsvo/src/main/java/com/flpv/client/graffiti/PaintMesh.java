package com.flpv.client.graffiti;

import com.flpv.FLPV;
import java.lang.reflect.Field;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import minecrafttransportsimulator.entities.components.AEntityD_Definable;
import minecrafttransportsimulator.jsondefs.AJSONMultiModelProvider;
import minecrafttransportsimulator.jsondefs.JSONSubDefinition;
import minecrafttransportsimulator.rendering.AModelParser;
import minecrafttransportsimulator.rendering.RenderableVertices;

public final class PaintMesh {
   public static final int PAD = 1;
   private static final float[] TEXELS = new float[]{0.03F, 0.04F, 0.05F, 0.064F, 0.08F, 0.1F};
   private static final int[] WIDTHS = new int[]{512, 1024, 2048};
   private static final int MAX_SIDE = 2048;
   private static final Map<String, PaintMesh> CACHE = new HashMap<>();
   public final String key;
   public final String[] groupNames;
   public final int count;
   public final float[] pos;
   public final float[] nrm;
   public final float[] uv;
   public final int[] triGroup;
   public final int[] triChart;
   public final PaintMesh.Chart[] charts;
   public final int[] chartTris;
   public final int[][] groupCharts;
   public final int[] groupStart;
   public final int width;
   public final int height;
   public final float texel;
   private static String problem = "";
   private static final Set<String> REPORTED = new HashSet<>();
   private static final Map<String, Long> FAILED = new HashMap<>();
   private static String stats = "";
   private static final Field ERROR_FIELD = errorField();

   private PaintMesh(
      String var1,
      String[] var2,
      int var3,
      float[] var4,
      float[] var5,
      float[] var6,
      int[] var7,
      int[] var8,
      PaintMesh.Chart[] var9,
      int[] var10,
      int[][] var11,
      int[] var12,
      int var13,
      int var14,
      float var15
   ) {
      this.key = var1;
      this.groupNames = var2;
      this.count = var3;
      this.pos = var4;
      this.nrm = var5;
      this.uv = var6;
      this.triGroup = var7;
      this.triChart = var8;
      this.charts = var9;
      this.chartTris = var10;
      this.groupCharts = var11;
      this.groupStart = var12;
      this.width = var13;
      this.height = var14;
      this.texel = var15;
   }

   public static synchronized String problem() {
      return problem;
   }

   private static void fail(String var0, String var1, Throwable var2) {
      problem = var1;
      if (REPORTED.add(var0)) {
         if (var2 == null) {
            FLPV.LOGGER.warn("Paint: {} ({})", var1, var0);
         } else {
            FLPV.LOGGER.warn("Paint: {} ({})", new Object[]{var1, var0, var2});
         }
      }
   }

   public static synchronized PaintMesh of(AEntityD_Definable<?> var0) {
      try {
         return of(var0.definition, var0.subDefinition);
      } catch (Throwable var2) {
         fail("entity", "ошибка: " + var2.getClass().getSimpleName(), var2);
         return null;
      }
   }

   public static synchronized PaintMesh of(AJSONMultiModelProvider var0, JSONSubDefinition var1) {
      String var2 = var0.packID + ":" + var0.systemName;

      try {
         if (var1 == null && var0.definitions != null && !var0.definitions.isEmpty()) {
            var1 = (JSONSubDefinition)var0.definitions.get(0);
         }

         String var3 = var0.getModelLocation(var1);
         if (var3 == null) {
            fail(var2, "у модели нет файла", null);
            return null;
         } else {
            var2 = var2 + "|" + var3;
            Long var4 = FAILED.get(var2);
            if (var4 != null && System.currentTimeMillis() - var4 < 5000L) {
               return null;
            } else if (CACHE.containsKey(var2)) {
               PaintMesh var7 = CACHE.get(var2);
               if (var7 == null) {
                  fail(var2, "модель не удалось разобрать", null);
               }

               return var7;
            } else {
               PaintMesh var5 = build(var2, var3);
               if (var5 != null && var5.count != 0) {
                  CACHE.put(var2, var5);
                  return var5;
               } else {
                  fail(var2, "в модели нет рисуемых поверхностей (" + stats + ")", null);
                  FAILED.put(var2, System.currentTimeMillis());
                  return null;
               }
            }
         }
      } catch (Throwable var6) {
         fail(var2, "ошибка: " + var6.getClass().getSimpleName(), var6);
         return null;
      }
   }

   public static synchronized PaintMesh ofTriangles(String var0, Supplier<PaintMesh.Triangles> var1) {
      try {
         Long var2 = FAILED.get(var0);
         if (var2 != null && System.currentTimeMillis() - var2 < 5000L) {
            return null;
         } else {
            PaintMesh var3 = CACHE.get(var0);
            if (var3 != null) {
               return var3;
            } else {
               PaintMesh.Triangles var4 = (PaintMesh.Triangles)var1.get();
               int var5 = 0;

               for (float[] var7 : var4.corners()) {
                  var5 += var7.length / 9;
               }

               PaintMesh var9 = var5 == 0 ? null : layout(var0, var4.names(), var4.corners(), var5);
               if (var9 != null && var9.count != 0) {
                  CACHE.put(var0, var9);
                  return var9;
               } else {
                  fail(var0, "у корпуса нет рисуемых поверхностей", null);
                  FAILED.put(var0, System.currentTimeMillis());
                  return null;
               }
            }
         }
      } catch (Throwable var8) {
         fail(var0, "ошибка: " + var8.getClass().getSimpleName(), var8);
         return null;
      }
   }

   public static synchronized void clearCache() {
      CACHE.clear();
   }

   private static boolean usable(RenderableVertices var0) {
      return var0 != null
         && var0.vertices != null
         && !var0.isLines
         && !placeholder(var0)
         && !var0.isTranslucent
         && var0.name != null
         && !var0.name.startsWith("&")
         && !var0.name.toLowerCase(Locale.ROOT).contains("window");
   }

   private static Field errorField() {
      try {
         return RenderableVertices.class.getField("isErrorPlaceholder");
      } catch (Throwable var1) {
         return null;
      }
   }

   private static boolean placeholder(RenderableVertices var0) {
      if (ERROR_FIELD == null) {
         return false;
      } else {
         try {
            return ERROR_FIELD.getBoolean(var0);
         } catch (Throwable var2) {
            return false;
         }
      }
   }

   private static PaintMesh build(String var0, String var1) {
      ArrayList var2 = new ArrayList();
      ArrayList var3 = new ArrayList();
      int var4 = 0;
      List<RenderableVertices> var5 = AModelParser.parseModel(var1, true);
      int var6 = 0;
      int var7 = 0;
      int var8 = 0;
      int var9 = 0;
      int var10 = 0;

      for (RenderableVertices var12 : var5) {
         var6++;
         if (var12 == null || var12.vertices == null) {
            var10++;
         } else if (placeholder(var12)) {
            var7++;
         } else if (var12.isLines) {
            var8++;
         } else if (var12.isTranslucent) {
            var9++;
         }
      }

      stats = "групп "
         + var6
         + (var7 > 0 ? ", заглушек " + var7 : "")
         + (var10 > 0 ? ", без данных " + var10 : "")
         + (var8 > 0 ? ", линий " + var8 : "")
         + (var9 > 0 ? ", прозрачных " + var9 : "");

      for (RenderableVertices var21 : var5) {
         if (usable(var21)) {
            FloatBuffer var13 = var21.vertices.duplicate();
            int var14 = var13.limit() / 8 / 3;
            float[] var15 = new float[var14 * 9];
            int var16 = 0;

            for (int var17 = 0; var17 < var14; var17++) {
               for (int var18 = 0; var18 < 3; var18++) {
                  int var19 = (var17 * 3 + var18) * 8;
                  var15[var16++] = var13.get(var19 + 5);
                  var15[var16++] = var13.get(var19 + 6);
                  var15[var16++] = var13.get(var19 + 7);
               }
            }

            var2.add(var21.name);
            var3.add(var15);
            var4 += var14;
         }
      }

      return layout(var0, var2, var3, var4);
   }

   private static long vertexKey(float var0, float var1, float var2) {
      long var3 = Math.round(var0 * 2000.0);
      long var5 = Math.round(var1 * 2000.0);
      long var7 = Math.round(var2 * 2000.0);
      return (var3 & 2097151L) << 42 | (var5 & 2097151L) << 21 | var7 & 2097151L;
   }

   private static PaintMesh layout(String var0, List<String> var1, List<float[]> var2, int var3) {
      float[] var4 = new float[var3 * 9];
      int[] var5 = new int[var3];
      int var6 = 0;

      for (int var7 = 0; var7 < var2.size(); var7++) {
         float[] var8 = (float[])var2.get(var7);
         System.arraycopy(var8, 0, var4, var6 * 9, var8.length);

         for (int var9 = 0; var9 < var8.length / 9; var9++) {
            var5[var6 + var9] = var7;
         }

         var6 += var8.length / 9;
      }

      float[] var79 = new float[var3 * 3];
      boolean[] var80 = new boolean[var3];
      double[] var81 = new double[var3];

      for (int var10 = 0; var10 < var3; var10++) {
         int var11 = var10 * 9;
         double var12 = var4[var11 + 3] - var4[var11];
         double var14 = var4[var11 + 4] - var4[var11 + 1];
         double var16 = var4[var11 + 5] - var4[var11 + 2];
         double var18 = var4[var11 + 6] - var4[var11];
         double var20 = var4[var11 + 7] - var4[var11 + 1];
         double var22 = var4[var11 + 8] - var4[var11 + 2];
         double var24 = var14 * var22 - var16 * var20;
         double var26 = var16 * var18 - var12 * var22;
         double var28 = var12 * var20 - var14 * var18;
         double var30 = Math.sqrt(var24 * var24 + var26 * var26 + var28 * var28);
         var81[var10] = var30 / 2.0;
         var80[var10] = var30 > 1.0E-7;
         if (var80[var10]) {
            var79[var10 * 3] = (float)(var24 / var30);
            var79[var10 * 3 + 1] = (float)(var26 / var30);
            var79[var10 * 3 + 2] = (float)(var28 / var30);
         }
      }

      HashMap var82 = new HashMap();
      int[] var83 = new int[var3 * 3];

      for (int var84 = 0; var84 < var3; var84++) {
         for (int var13 = 0; var13 < 3; var13++) {
            long var88 = vertexKey(var4[var84 * 9 + var13 * 3], var4[var84 * 9 + var13 * 3 + 1], var4[var84 * 9 + var13 * 3 + 2]);
            Integer var92 = (Integer)var82.get(var88);
            if (var92 == null) {
               var92 = var82.size();
               var82.put(var88, var92);
            }

            var83[var84 * 3 + var13] = var92;
         }
      }

      HashMap<Long, List<Integer>> var85 = new HashMap<>();

      for (int var86 = 0; var86 < var3; var86++) {
         if (var80[var86]) {
            for (int var89 = 0; var89 < 3; var89++) {
               int var15 = var83[var86 * 3 + var89];
               int var93 = var83[var86 * 3 + (var89 + 1) % 3];
               long var17 = (long)Math.min(var15, var93) << 32 | Math.max(var15, var93);
               var85.computeIfAbsent(var17, var0x -> new ArrayList<>(2)).add(var86);
            }
         }
      }

      int[] var87 = new int[var3];
      Arrays.fill(var87, -1);
      ArrayList var90 = new ArrayList();
      int[] var91 = new int[var3 + 1];
      int[] var94 = new int[var3 + 1];

      for (int var95 = 0; var95 < var3; var95++) {
         if (var80[var95] && var87[var95] < 0) {
            int var97 = var90.size();
            int var19 = 0;
            int var101 = 0;
            var91[var19++] = var95;
            var87[var95] = var97;
            float var21 = var79[var95 * 3];
            float var105 = var79[var95 * 3 + 1];
            float var23 = var79[var95 * 3 + 2];

            while (var19 > 0) {
               int var111 = var91[--var19];
               var94[var101++] = var111;

               for (int var25 = 0; var25 < 3; var25++) {
                  int var117 = var83[var111 * 3 + var25];
                  int var27 = var83[var111 * 3 + (var25 + 1) % 3];
                  long var125 = (long)Math.min(var117, var27) << 32 | Math.max(var117, var27);

                  for (int var31 : var85.get(var125)) {
                     if (var87[var31] < 0 && var80[var31] && var5[var31] == var5[var95]) {
                        float var32 = var79[var31 * 3] * var21 + var79[var31 * 3 + 1] * var105 + var79[var31 * 3 + 2] * var23;
                        if (!(var32 < 0.985F)) {
                           var87[var31] = var97;
                           var91[var19++] = var31;
                        }
                     }
                  }
               }
            }

            int[] var112 = Arrays.copyOf(var94, var101);
            Arrays.sort(var112);
            var90.add(var112);
         }
      }

      int var96 = var90.size();
      PaintMesh.Chart[] var98 = new PaintMesh.Chart[var96];
      int[] var100 = new int[var3];
      int var102 = 0;

      for (int var103 = 0; var103 < var96; var103++) {
         int[] var106 = (int[])var90.get(var103);
         PaintMesh.Chart var109 = new PaintMesh.Chart();
         var109.group = var5[var106[0]];
         var109.firstTri = var102;
         var109.triCount = var106.length;
         System.arraycopy(var106, 0, var100, var102, var106.length);
         var102 += var106.length;
         double var113 = 0.0;
         double var118 = 0.0;
         double var126 = 0.0;

         for (int var33 : var106) {
            var113 += var79[var33 * 3] * var81[var33];
            var118 += var79[var33 * 3 + 1] * var81[var33];
            var126 += var79[var33 * 3 + 2] * var81[var33];
         }

         double var138 = Math.sqrt(var113 * var113 + var118 * var118 + var126 * var126);
         if (var138 < 1.0E-9) {
            var113 = var79[var106[0] * 3];
            var118 = var79[var106[0] * 3 + 1];
            var126 = var79[var106[0] * 3 + 2];
            var138 = 1.0;
         }

         var113 /= var138;
         var118 /= var138;
         var126 /= var138;
         double var151 = -1.0;
         double var34 = 1.0;
         double var36 = 0.0;
         double var38 = 0.0;

         for (int var43 : var106) {
            for (int var44 = 0; var44 < 3; var44++) {
               int var45 = var43 * 9 + var44 * 3;
               int var46 = var43 * 9 + (var44 + 1) % 3 * 3;
               double var47 = var4[var46] - var4[var45];
               double var49 = var4[var46 + 1] - var4[var45 + 1];
               double var51 = var4[var46 + 2] - var4[var45 + 2];
               double var53 = var47 * var47 + var49 * var49 + var51 * var51;
               if (var53 > var151) {
                  var151 = var53;
                  var34 = var47;
                  var36 = var49;
                  var38 = var51;
               }
            }
         }

         double var161 = var34 * var113 + var36 * var118 + var38 * var126;
         double var163 = var34 - var113 * var161;
         double var166 = var36 - var118 * var161;
         double var169 = var38 - var126 * var161;
         double var48 = Math.sqrt(var163 * var163 + var166 * var166 + var169 * var169);
         if (var48 < 1.0E-9) {
            double var164 = Math.abs(var118) < 0.9 ? 0.0 : 1.0;
            double var167 = Math.abs(var118) < 0.9 ? 1.0 : 0.0;
            double var170 = 0.0;
            var161 = var164 * var113 + var167 * var118 + var170 * var126;
            var163 = var164 - var113 * var161;
            var166 = var167 - var118 * var161;
            var169 = var170 - var126 * var161;
            var48 = Math.sqrt(var163 * var163 + var166 * var166 + var169 * var169);
         }

         var163 /= var48;
         var166 /= var48;
         var169 /= var48;
         double var50 = var118 * var169 - var126 * var166;
         double var52 = var126 * var163 - var113 * var169;
         double var54 = var113 * var166 - var118 * var163;
         var109.nx = (float)var113;
         var109.ny = (float)var118;
         var109.nz = (float)var126;
         var109.ux = (float)var163;
         var109.uy = (float)var166;
         var109.uz = (float)var169;
         var109.vx = (float)var50;
         var109.vy = (float)var52;
         var109.vz = (float)var54;
         var109.ox = var4[var106[0] * 9];
         var109.oy = var4[var106[0] * 9 + 1];
         var109.oz = var4[var106[0] * 9 + 2];
         float var56 = Float.MAX_VALUE;
         float var57 = Float.MAX_VALUE;
         float var58 = -Float.MAX_VALUE;
         float var59 = -Float.MAX_VALUE;
         float var60 = Float.MAX_VALUE;
         float var61 = Float.MAX_VALUE;
         float var62 = Float.MAX_VALUE;
         float var63 = -Float.MAX_VALUE;
         float var64 = -Float.MAX_VALUE;
         float var65 = -Float.MAX_VALUE;

         for (int var69 : var106) {
            for (int var70 = 0; var70 < 3; var70++) {
               float var71 = var4[var69 * 9 + var70 * 3];
               float var72 = var4[var69 * 9 + var70 * 3 + 1];
               float var73 = var4[var69 * 9 + var70 * 3 + 2];
               float var74 = var71 - var109.ox;
               float var75 = var72 - var109.oy;
               float var76 = var73 - var109.oz;
               float var77 = var74 * var109.ux + var75 * var109.uy + var76 * var109.uz;
               float var78 = var74 * var109.vx + var75 * var109.vy + var76 * var109.vz;
               var56 = Math.min(var56, var77);
               var58 = Math.max(var58, var77);
               var57 = Math.min(var57, var78);
               var59 = Math.max(var59, var78);
               var60 = Math.min(var60, var71);
               var61 = Math.min(var61, var72);
               var62 = Math.min(var62, var73);
               var63 = Math.max(var63, var71);
               var64 = Math.max(var64, var72);
               var65 = Math.max(var65, var73);
            }
         }

         var109.minA = var56;
         var109.maxA = var58;
         var109.minB = var57;
         var109.maxB = var59;
         var109.cx = (var60 + var63) / 2.0F;
         var109.cy = (var61 + var64) / 2.0F;
         var109.cz = (var62 + var65) / 2.0F;
         var109.radius = (float)Math.sqrt((var63 - var60) * (var63 - var60) + (var64 - var61) * (var64 - var61) + (var65 - var62) * (var65 - var62)) / 2.0F;
         var98[var103] = var109;
      }

      Integer[] var104 = new Integer[var96];

      for (int var107 = 0; var107 < var96; var107++) {
         var104[var107] = var107;
      }

      int var108 = 2048;
      int var110 = 2048;
      float var115 = TEXELS[TEXELS.length - 1];
      boolean var116 = false;

      for (float var29 : TEXELS) {
         for (PaintMesh.Chart var156 : var98) {
            var156.pw = (int)Math.ceil((var156.maxA - var156.minA) / var29) + 2;
            var156.ph = (int)Math.ceil((var156.maxB - var156.minB) / var29) + 2;
         }

         Arrays.sort(var104, (var1x, var2x) -> {
            PaintMesh.Chart var3x = var98[var1x];
            PaintMesh.Chart var4x = var98[var2x];
            if (var3x.ph != var4x.ph) {
               return Integer.compare(var4x.ph, var3x.ph);
            } else {
               return var3x.pw != var4x.pw ? Integer.compare(var4x.pw, var3x.pw) : Integer.compare(var1x, var2x);
            }
         });

         for (int var157 : WIDTHS) {
            int var159 = shelf(var98, var104, var157);
            if (var159 > 0 && (var159 <= var157 || var157 == 2048) && var159 <= 2048) {
               var108 = var157;
               var110 = var159;
               var115 = var29;
               var116 = true;
               break;
            }
         }

         if (var116) {
            break;
         }
      }

      if (!var116) {
         shelf(var98, var104, 2048);
         var108 = 2048;
         var110 = 2048;
      }

      float[] var121 = new float[var3 * 6];

      for (int var123 = 0; var123 < var3; var123++) {
         if (var87[var123] >= 0) {
            PaintMesh.Chart var129 = var98[var87[var123]];

            for (int var131 = 0; var131 < 3; var131++) {
               float var141 = var4[var123 * 9 + var131 * 3] - var129.ox;
               float var147 = var4[var123 * 9 + var131 * 3 + 1] - var129.oy;
               float var154 = var4[var123 * 9 + var131 * 3 + 2] - var129.oz;
               float var158 = var141 * var129.ux + var147 * var129.uy + var154 * var129.uz - var129.minA;
               float var160 = var141 * var129.vx + var147 * var129.vy + var154 * var129.vz - var129.minB;
               var121[var123 * 6 + var131 * 2] = (var129.px + 1 + var158 / var115) / var108;
               var121[var123 * 6 + var131 * 2 + 1] = (var129.py + 1 + var160 / var115) / var110;
            }
         }
      }

      int[][] var124 = new int[var1.size()][];
      int[] var130 = new int[var1.size()];

      for (PaintMesh.Chart var155 : var98) {
         var130[var155.group]++;
      }

      for (int var133 = 0; var133 < var124.length; var133++) {
         var124[var133] = new int[var130[var133]];
      }

      Arrays.fill(var130, 0);
      int var134 = 0;

      while (var134 < var96) {
         var124[var98[var134].group][var130[var98[var134].group]++] = var134++;
      }

      int[] var135 = new int[var1.size() + 1];
      int var143 = 0;

      for (int var149 = 0; var149 < var1.size(); var149++) {
         var135[var149] = var143;
         var143 += ((float[])var2.get(var149)).length / 9;
      }

      var135[var1.size()] = var143;
      return new PaintMesh(var0, var1.toArray(new String[0]), var3, var4, var79, var121, var5, var87, var98, var100, var124, var135, var108, var110, var115);
   }

   private static int shelf(PaintMesh.Chart[] var0, Integer[] var1, int var2) {
      int var3 = 0;
      int var4 = 0;
      int var5 = 0;
      Integer[] var6 = var1;
      int var7 = var1.length;

      for (int var8 = 0; var8 < var7; var8++) {
         int var9 = var6[var8];
         PaintMesh.Chart var10 = var0[var9];
         if (var10.pw > var2) {
            return -1;
         }

         if (var3 + var10.pw > var2) {
            var4 += var5;
            var3 = 0;
            var5 = 0;
         }

         var10.px = var3;
         var10.py = var4;
         var3 += var10.pw;
         var5 = Math.max(var5, var10.ph);
      }

      return var4 + var5;
   }

   public static final class Chart {
      public int group;
      public float ox;
      public float oy;
      public float oz;
      public float ux;
      public float uy;
      public float uz;
      public float vx;
      public float vy;
      public float vz;
      public float nx;
      public float ny;
      public float nz;
      public float minA;
      public float minB;
      public float maxA;
      public float maxB;
      public int px;
      public int py;
      public int pw;
      public int ph;
      public float cx;
      public float cy;
      public float cz;
      public float radius;
      public int firstTri;
      public int triCount;
   }

   public record Triangles(List<String> names, List<float[]> corners) {
   }
}
