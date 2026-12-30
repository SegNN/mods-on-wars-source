package com.flpv.client.patch;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public final class PatchFit {
   static final float CLEAR = 0.1F;
   private static final float STEP = 0.6F;
   private static final float DEPTH = 1.6F;
   private static final Map<String, CompletableFuture<PatchFit.Shape>> SHAPES = new HashMap<>();
   private static final Map<String, Float> LIFT = new HashMap<>();

   private PatchFit() {
   }

   public static void clear() {
      SHAPES.clear();
      LIFT.clear();
   }

   static float lift(String var0, float var1, float var2, float var3, float[] var4, float[] var5, float var6, float var7) {
      if (var0 == null) {
         return 0.1F;
      } else {
         CompletableFuture var8 = SHAPES.computeIfAbsent(var0, var0x -> CompletableFuture.supplyAsync(() -> read(var0x), Util.backgroundExecutor()));
         if (var8.isDone() && !var8.isCompletedExceptionally()) {
            String var9 = var0
               + "|"
               + Math.round(var1 * 50.0F)
               + "|"
               + Math.round(var2 * 50.0F)
               + "|"
               + Math.round(var3 * 50.0F)
               + "|"
               + Math.round(var4[0] * 20.0F)
               + "|"
               + Math.round(var4[1] * 20.0F)
               + "|"
               + Math.round(var6 * 20.0F);
            Float var10 = LIFT.get(var9);
            if (var10 == null) {
               if (LIFT.size() > 400) {
                  LIFT.clear();
               }

               var10 = measure((PatchFit.Shape)var8.join(), var1, var2, var3, var4, var5, var6, var7);
               LIFT.put(var9, var10);
            }

            return var10;
         } else {
            return 0.1F;
         }
      }
   }

   static float measure(PatchFit.Shape var0, float var1, float var2, float var3, float[] var4, float[] var5, float var6, float var7) {
      if (var0 == null) {
         return 0.1F;
      } else {
         float[] var8 = new float[]{var4[1] * var5[2] - var4[2] * var5[1], var4[2] * var5[0] - var4[0] * var5[2], var4[0] * var5[1] - var4[1] * var5[0]};
         float[] var9 = new float[63];
         int var10 = 0;

         for (int var11 = -4; var11 <= 4; var11++) {
            for (int var12 = -3; var12 <= 3; var12++) {
               float var13 = var6 * var11 / 4.0F;
               float var14 = var7 * var12 / 3.0F;
               float var15 = surface(
                  var0.tris(),
                  var1 + var5[0] * var13 + var8[0] * var14,
                  var2 + var5[1] * var13 + var8[1] * var14,
                  var3 + var5[2] * var13 + var8[2] * var14,
                  var4
               );
               if (var15 > -1.6F) {
                  var9[var10++] = var15;
               }
            }
         }

         if (var10 == 0) {
            return 0.1F;
         } else {
            Arrays.sort(var9, 0, var10);
            float var16 = var9[var10 / 2];
            float var17 = var16;

            for (int var18 = 0; var18 < var10; var18++) {
               if (var9[var18] <= var16 + 0.6F) {
                  var17 = var9[var18];
               }
            }

            return (var9[var10 - 1] > var16 + 0.6F ? Math.max(var17, 0.0F) : var17) + 0.1F;
         }
      }
   }

   private static float surface(float[] var0, float var1, float var2, float var3, float[] var4) {
      float var5 = -1.6F;

      for (byte var6 = 0; var6 < var0.length; var6 += 9) {
         float var7 = var0[var6] - var1;
         float var8 = var0[var6 + 1] - var2;
         float var9 = var0[var6 + 2] - var3;
         float var10 = var0[var6 + 3] - var1;
         float var11 = var0[var6 + 4] - var2;
         float var12 = var0[var6 + 5] - var3;
         float var13 = var0[var6 + 6] - var1;
         float var14 = var0[var6 + 7] - var2;
         float var15 = var0[var6 + 8] - var3;
         float var16 = var10 - var7;
         float var17 = var11 - var8;
         float var18 = var12 - var9;
         float var19 = var13 - var7;
         float var20 = var14 - var8;
         float var21 = var15 - var9;
         float var22 = var17 * var21 - var18 * var20;
         float var23 = var18 * var19 - var16 * var21;
         float var24 = var16 * var20 - var17 * var19;
         float var25 = var22 * var4[0] + var23 * var4[1] + var24 * var4[2];
         if (!(Math.abs(var25) < 1.0E-5F)) {
            float var26 = (var22 * var7 + var23 * var8 + var24 * var9) / var25;
            if (!(var26 <= var5) && !(var26 > 1.6F)) {
               float var27 = var4[0] * var26;
               float var28 = var4[1] * var26;
               float var29 = var4[2] * var26;
               float var30 = side(var7, var8, var9, var10, var11, var12, var27, var28, var29, var22, var23, var24);
               float var31 = side(var10, var11, var12, var13, var14, var15, var27, var28, var29, var22, var23, var24);
               float var32 = side(var13, var14, var15, var7, var8, var9, var27, var28, var29, var22, var23, var24);
               if (var30 >= -1.0E-4F && var31 >= -1.0E-4F && var32 >= -1.0E-4F) {
                  var5 = var26;
               }
            }
         }
      }

      return var5;
   }

   private static float side(
      float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, float var11
   ) {
      float var12 = var3 - var0;
      float var13 = var4 - var1;
      float var14 = var5 - var2;
      float var15 = var6 - var0;
      float var16 = var7 - var1;
      float var17 = var8 - var2;
      return (var13 * var17 - var14 * var16) * var9 + (var14 * var15 - var12 * var17) * var10 + (var12 * var16 - var13 * var15) * var11;
   }

   private static PatchFit.Shape read(String var0) {
      try {
         PatchFit.Shape var2;
         try (BufferedReader var1 = Minecraft.getInstance().getResourceManager().openAsReader(new ResourceLocation(var0))) {
            var2 = parse(var1);
         }

         return var2;
      } catch (Exception var6) {
         return null;
      }
   }

   static PatchFit.Shape parse(Reader var0) {
      JsonObject var1 = JsonParser.parseReader(var0).getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
      HashMap<String, JsonObject> var2 = new HashMap<>();

      for (JsonElement var4 : var1.getAsJsonArray("bones")) {
         var2.put(var4.getAsJsonObject().get("name").getAsString(), var4.getAsJsonObject());
      }

      ArrayList var21 = new ArrayList();

      for (JsonObject var5 : var2.values()) {
         boolean var6 = false;

         for (JsonObject var7 = var5; var7 != null; var7 = var7.has("parent") ? (JsonObject)var2.get(var7.get("parent").getAsString()) : null) {
            var6 |= var7.get("name").getAsString().toLowerCase(Locale.ROOT).matches(".*(arm|leg|boot|head).*")
               && !var7.get("name").getAsString().toLowerCase(Locale.ROOT).contains("armor");
         }

         if (!var6 && var5.has("cubes")) {
            for (JsonElement var8 : var5.getAsJsonArray("cubes")) {
               JsonObject var9 = var8.getAsJsonObject();
               float[] var10 = numbers(var9, "origin");
               float[] var11 = numbers(var9, "size");
               float[] var12 = numbers(var9, "pivot");
               float[] var13 = numbers(var9, "rotation");
               float var14 = var9.has("inflate") ? var9.get("inflate").getAsFloat() : 0.0F;
               float[][] var15 = new float[8][];

               for (int var16 = 0; var16 < 8; var16++) {
                  float[] var17 = new float[]{
                     -(var10[0] + ((var16 & 1) == 0 ? -var14 : var11[0] + var14)),
                     var10[1] + ((var16 & 2) == 0 ? -var14 : var11[1] + var14),
                     var10[2] + ((var16 & 4) == 0 ? -var14 : var11[2] + var14)
                  };
                  turn(var17, var12, var13);

                  for (JsonObject var18 = var5; var18 != null; var18 = var18.has("parent") ? (JsonObject)var2.get(var18.get("parent").getAsString()) : null) {
                     turn(var17, numbers(var18, "pivot"), numbers(var18, "rotation"));
                  }

                  var15[var16] = var17;
               }

               int[][] var26 = new int[][]{{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};

               for (int[] var20 : var26) {
                  var21.add(join(var15[var20[0]], var15[var20[1]], var15[var20[2]]));
                  var21.add(join(var15[var20[0]], var15[var20[2]], var15[var20[3]]));
               }
            }
         }
      }

      float[] var23 = new float[var21.size() * 9];

      for (int var24 = 0; var24 < var21.size(); var24++) {
         System.arraycopy(var21.get(var24), 0, var23, var24 * 9, 9);
      }

      return new PatchFit.Shape(var23);
   }

   private static float[] join(float[] var0, float[] var1, float[] var2) {
      return new float[]{var0[0], var0[1], var0[2], var1[0], var1[1], var1[2], var2[0], var2[1], var2[2]};
   }

   private static void turn(float[] var0, float[] var1, float[] var2) {
      if (var2[0] != 0.0F || var2[1] != 0.0F || var2[2] != 0.0F) {
         double var3 = var0[0] + var1[0];
         double var5 = var0[1] - var1[1];
         double var7 = var0[2] - var1[2];
         double var9 = Math.toRadians(-var2[0]);
         double var11 = Math.toRadians(-var2[1]);
         double var13 = Math.toRadians(var2[2]);
         double var15 = var5 * Math.cos(var9) - var7 * Math.sin(var9);
         var7 = var5 * Math.sin(var9) + var7 * Math.cos(var9);
         double var22 = var3 * Math.cos(var11) + var7 * Math.sin(var11);
         var7 = -var3 * Math.sin(var11) + var7 * Math.cos(var11);
         double var23 = var22 * Math.cos(var13) - var15 * Math.sin(var13);
         var5 = var22 * Math.sin(var13) + var15 * Math.cos(var13);
         var0[0] = (float)(var23 - var1[0]);
         var0[1] = (float)(var5 + var1[1]);
         var0[2] = (float)(var7 + var1[2]);
      }
   }

   private static float[] numbers(JsonObject var0, String var1) {
      float[] var2 = new float[3];
      if (var0.has(var1) && var0.get(var1).isJsonArray()) {
         JsonArray var3 = var0.getAsJsonArray(var1);

         for (int var4 = 0; var4 < 3 && var4 < var3.size(); var4++) {
            if (var3.get(var4).isJsonPrimitive() && var3.get(var4).getAsJsonPrimitive().isNumber()) {
               var2[var4] = var3.get(var4).getAsFloat();
            }
         }
      }

      return var2;
   }

   record Shape(float[] tris) {
   }
}
