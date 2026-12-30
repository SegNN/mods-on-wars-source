package com.flpv.data;

import com.flpv.FLPV;
import com.google.gson.Gson;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.AABB;

public final class PvdModel {
   private static final Map<String, PvdModel> ALL = new HashMap<>();
   private static final PvdModel NONE = new PvdModel();
   public final List<AABB> walls = new ArrayList<>();
   public final List<AABB> bullets = new ArrayList<>();
   private Map<String, double[][]> marks = Map.of();
   public final float[] shadow = new float[4];

   private PvdModel() {
   }

   public static PvdModel of(String var0) {
      synchronized (ALL) {
         return ALL.computeIfAbsent(var0, PvdModel::load);
      }
   }

   private static PvdModel load(String var0) {
      try {
         PvdModel var13;
         try (InputStream var1 = PvdModel.class.getClassLoader().getResourceAsStream("data/flpv/pvd/" + var0 + ".json")) {
            if (var1 == null) {
               throw new FileNotFoundException(var0);
            }

            PvdModel.File var2 = (PvdModel.File)new Gson().fromJson(new InputStreamReader(var1, StandardCharsets.UTF_8), PvdModel.File.class);
            PvdModel var3 = new PvdModel();

            for (int[] var7 : var2.boxes) {
               AABB var8 = new AABB(var7[0] / 16.0, var7[1] / 16.0, var7[2] / 16.0, var7[3] / 16.0, var7[4] / 16.0, var7[5] / 16.0);
               var3.walls.add(var8);
               if ((var7[6] & 2) != 0) {
                  var3.bullets.add(var8);
               }
            }

            var3.marks = var2.marks;

            for (int var12 = 0; var12 < 4; var12++) {
               var3.shadow[var12] = var2.shadow[var12] / 16.0F;
            }

            var13 = var3;
         }

         return var13;
      } catch (Exception var11) {
         FLPV.LOGGER.error("The building {} has no body", var0, var11);
         return NONE;
      }
   }

   public double[][] marks(String var1) {
      double[][] var2 = this.marks.get(var1);
      if (var2 == null) {
         return new double[0][];
      } else {
         double[][] var3 = new double[var2.length][];

         for (int var4 = 0; var4 < var2.length; var4++) {
            var3[var4] = (double[])var2[var4].clone();

            for (int var5 = 0; var5 < 3; var5++) {
               var3[var4][var5] = var3[var4][var5] / 16.0;
            }
         }

         return var3;
      }
   }

   public static AABB turned(AABB var0, int var1) {
      return switch (var1 & 3) {
         case 1 -> new AABB(var0.minZ, var0.minY, -var0.maxX, var0.maxZ, var0.maxY, -var0.minX);
         case 2 -> new AABB(-var0.maxX, var0.minY, -var0.maxZ, -var0.minX, var0.maxY, -var0.minZ);
         case 3 -> new AABB(-var0.maxZ, var0.minY, var0.minX, -var0.minZ, var0.maxY, var0.maxX);
         default -> var0;
      };
   }

   private static final class File {
      int[][] boxes = new int[0][];
      Map<String, double[][]> marks = Map.of();
      int[] shadow = new int[]{0, 0, 0, 0};
   }
}
