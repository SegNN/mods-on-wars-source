package com.flpv.client.shovel;

import com.flpv.FLPV;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;

public final class ShovelAnim {
   public static final String FP = "animation.shovel.dig_1p";
   public static final String TP = "animation.shovel.dig_3p";
   private static final ResourceLocation FILE = new ResourceLocation("flpv", "animations/shovel_dig.animation.json");
   private static Map<String, ShovelAnim.Clip> clips;
   private static final float SOFT = 0.025F;

   private ShovelAnim() {
   }

   private static synchronized Map<String, ShovelAnim.Clip> clips() {
      if (clips != null) {
         return clips;
      } else {
         clips = new HashMap<>();

         try (InputStreamReader var0 = new InputStreamReader(Minecraft.getInstance().getResourceManager().open(FILE), StandardCharsets.UTF_8)) {
            JsonObject var1 = JsonParser.parseReader(var0).getAsJsonObject().getAsJsonObject("animations");

            for (Entry var3 : var1.entrySet()) {
               JsonObject var4 = ((JsonElement)var3.getValue()).getAsJsonObject();
               HashMap var5 = new HashMap();

               for (Entry var7 : var4.getAsJsonObject("bones").entrySet()) {
                  for (Entry var9 : ((JsonElement)var7.getValue()).getAsJsonObject().entrySet()) {
                     var5.put((String)var7.getKey() + "." + (String)var9.getKey(), track((JsonElement)var9.getValue(), "rotation".equals(var9.getKey())));
                  }
               }

               clips.put((String)var3.getKey(), new ShovelAnim.Clip(var4.has("animation_length") ? var4.get("animation_length").getAsFloat() : 1.0F, var5));
            }
         } catch (Exception var12) {
            FLPV.LOGGER.warn("[FLPV] shovel animation not read: {}", var12.toString());
         }

         return clips;
      }
   }

   private static ShovelAnim.Track track(JsonElement var0, boolean var1) {
      if (!var0.isJsonObject()) {
         float[] var7 = vec(var0);
         return new ShovelAnim.Track(new float[]{0.0F}, new float[][]{var7}, var1 ? new Quaternionf[]{turn(var7)} : null);
      } else {
         ArrayList<Entry<String, JsonElement>> var2 = new ArrayList<>(var0.getAsJsonObject().entrySet());
         var2.sort((var0x, var1x) -> Float.compare(Float.parseFloat(var0x.getKey()), Float.parseFloat(var1x.getKey())));
         float[] var3 = new float[var2.size()];
         float[][] var4 = new float[var2.size()][];

         for (int var5 = 0; var5 < var2.size(); var5++) {
            var3[var5] = Float.parseFloat((String)((Entry)var2.get(var5)).getKey());
            JsonElement var6 = (JsonElement)((Entry)var2.get(var5)).getValue();
            if (var6.isJsonObject() && var6.getAsJsonObject().has("post")) {
               var6 = var6.getAsJsonObject().get("post");
            }

            var4[var5] = vec(var6);
         }

         Quaternionf[] var8 = null;
         if (var1) {
            var8 = new Quaternionf[var4.length];

            for (int var9 = 0; var9 < var8.length; var9++) {
               var8[var9] = turn(var4[var9]);
            }
         }

         return new ShovelAnim.Track(var3, var4, var8);
      }
   }

   private static Quaternionf turn(float[] var0) {
      return new Quaternionf().rotationZYX((float)Math.toRadians(var0[2]), (float)Math.toRadians(var0[1]), (float)Math.toRadians(var0[0]));
   }

   public static Quaternionf turn(String var0, String var1, float var2) {
      ShovelAnim.Clip var3 = clips().get(var0);
      ShovelAnim.Track var4 = var3 == null ? null : var3.tracks.get(var1 + ".rotation");
      return var4 == null ? null : turn(var3, var4, var2 - 0.025F).slerp(turn(var3, var4, var2 + 0.025F), 0.5F);
   }

   private static Quaternionf turn(ShovelAnim.Clip var0, ShovelAnim.Track var1, float var2) {
      float var3 = var0.length > 0.0F ? var2 % var0.length : var2;
      if (var3 < 0.0F) {
         var3 += var0.length;
      }

      int var4 = var1.t.length;
      if (var4 == 1 || var3 <= var1.t[0]) {
         return new Quaternionf(var1.q[0]);
      } else if (var3 >= var1.t[var4 - 1]) {
         return new Quaternionf(var1.q[var4 - 1]);
      } else {
         int var5 = 1;

         while (var5 < var4 - 1 && var1.t[var5] < var3) {
            var5++;
         }

         return new Quaternionf(var1.q[var5 - 1]).slerp(var1.q[var5], (var3 - var1.t[var5 - 1]) / Math.max(1.0E-4F, var1.t[var5] - var1.t[var5 - 1]));
      }
   }

   private static float[] vec(JsonElement var0) {
      if (var0.isJsonArray()) {
         JsonArray var2 = var0.getAsJsonArray();
         return new float[]{var2.get(0).getAsFloat(), var2.get(1).getAsFloat(), var2.get(2).getAsFloat()};
      } else {
         float var1 = var0.getAsFloat();
         return new float[]{var1, var1, var1};
      }
   }

   public static float length(String var0) {
      ShovelAnim.Clip var1 = clips().get(var0);
      return var1 == null ? 1.0F : var1.length;
   }

   public static float[] sample(String var0, String var1, String var2, float var3) {
      ShovelAnim.Clip var4 = clips().get(var0);
      if (var4 == null) {
         return null;
      } else {
         ShovelAnim.Track var5 = var4.tracks.get(var1 + "." + var2);
         if (var5 == null) {
            return null;
         } else {
            float var6 = var4.length > 0.0F ? var3 % var4.length : var3;
            if (var6 < 0.0F) {
               var6 += var4.length;
            }

            int var7 = var5.t.length;
            if (var7 == 1 || var6 <= var5.t[0]) {
               return var5.v[0];
            } else if (var6 >= var5.t[var7 - 1]) {
               return var5.v[var7 - 1];
            } else {
               int var8 = 1;

               while (var8 < var7 - 1 && var5.t[var8] < var6) {
                  var8++;
               }

               float var9 = (var6 - var5.t[var8 - 1]) / Math.max(1.0E-4F, var5.t[var8] - var5.t[var8 - 1]);
               float[] var10 = var5.v[var8 - 1];
               float[] var11 = var5.v[var8];
               return new float[]{var10[0] + (var11[0] - var10[0]) * var9, var10[1] + (var11[1] - var10[1]) * var9, var10[2] + (var11[2] - var10[2]) * var9};
            }
         }
      }
   }

   private record Clip(float length, Map<String, ShovelAnim.Track> tracks) {
   }

   private record Track(float[] t, float[][] v, Quaternionf[] q) {
   }
}
