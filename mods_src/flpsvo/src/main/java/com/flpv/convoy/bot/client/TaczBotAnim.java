package com.flpv.convoy.bot.client;

import com.flpv.FLPV;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

final class TaczBotAnim {
   private static final String FILE = "assets/tacz/player_animator/rifle_default.player_animation.json";
   private static Map<String, TaczBotAnim.Clip> clips;

   private TaczBotAnim() {
   }

   static boolean ready() {
      if (clips == null) {
         clips = new HashMap<>();

         try {
            Path var0 = FMLPaths.GAMEDIR.get().resolve("tacz/tacz_default_gun").resolve("assets/tacz/player_animator/rifle_default.player_animation.json");
            if (!Files.isRegularFile(var0)) {
               var0 = ModList.get()
                  .getModFileById("tacz")
                  .getFile()
                  .findResource(new String[]{"assets/tacz/custom/tacz_default_gun/assets/tacz/player_animator/rifle_default.player_animation.json"});
            }

            for (Entry var2 : JsonParser.parseString(Files.readString(var0)).getAsJsonObject().getAsJsonObject("animations").entrySet()) {
               JsonObject var3 = ((JsonElement)var2.getValue()).getAsJsonObject();
               HashMap var4 = new HashMap();

               for (Entry var6 : var3.getAsJsonObject("bones").entrySet()) {
                  JsonObject var7 = ((JsonElement)var6.getValue()).getAsJsonObject();
                  var4.put((String)var6.getKey(), new TaczBotAnim.Channel(keys(var7.get("rotation")), keys(var7.get("position"))));
               }

               clips.put((String)var2.getKey(), new TaczBotAnim.Clip(var3.has("animation_length") ? var3.get("animation_length").getAsFloat() : 0.0F, var4));
            }

            for (String var12 : new String[]{
               "hold_upper", "hold_lower", "walk_upper", "walk_lower", "run_upper", "run_lower", "aim_upper", "lie_aim", "lie_move"
            }) {
               if (!clips.containsKey(var12)) {
                  throw new IllegalStateException("no " + var12);
               }
            }
         } catch (Throwable var8) {
            clips.clear();
            FLPV.LOGGER.warn("Bots keep the plain pose, TaCZ's animations were not read: {}", var8.toString());
         }
      }

      return !clips.isEmpty();
   }

   private static List<TaczBotAnim.Key> keys(JsonElement var0) {
      ArrayList var1 = new ArrayList();
      if (var0 == null) {
         return var1;
      } else if (!var0.isJsonObject()) {
         var1.add(key(0.0F, var0));
         return var1;
      } else {
         JsonObject var2 = var0.getAsJsonObject();
         if (!var2.has("post") && !var2.has("vector")) {
            for (Entry var4 : var2.entrySet()) {
               var1.add(key(Float.parseFloat((String)var4.getKey()), (JsonElement)var4.getValue()));
            }

            ((List<TaczBotAnim.Key>)var1).sort((var0x, var1x) -> Float.compare(var0x.at, var1x.at));
            return var1;
         } else {
            var1.add(key(0.0F, var2));
            return var1;
         }
      }
   }

   private static TaczBotAnim.Key key(float var0, JsonElement var1) {
      while (var1.isJsonObject()) {
         var1 = var1.getAsJsonObject().has("post") ? var1.getAsJsonObject().get("post") : var1.getAsJsonObject().get("vector");
      }

      JsonArray var2 = var1.getAsJsonArray();
      return new TaczBotAnim.Key(var0, var2.get(0).getAsFloat(), var2.get(1).getAsFloat(), var2.get(2).getAsFloat());
   }

   private static float spline(float var0, float var1, float var2, float var3, float var4) {
      return 0.5F
         * (
            2.0F * var1
               + (var2 - var0) * var4
               + (2.0F * var0 - 5.0F * var1 + 4.0F * var2 - var3) * var4 * var4
               + (3.0F * var1 - var0 - 3.0F * var2 + var3) * var4 * var4 * var4
         );
   }

   private static float[] sample(List<TaczBotAnim.Key> var0, float var1) {
      if (var0.isEmpty()) {
         return new float[3];
      } else {
         int var2 = var0.size();
         int var3 = 0;

         while (var3 < var2 && ((TaczBotAnim.Key)var0.get(var3)).at <= var1) {
            var3++;
         }

         TaczBotAnim.Key var4 = (TaczBotAnim.Key)var0.get(Math.max(0, var3 - 1));
         TaczBotAnim.Key var5 = (TaczBotAnim.Key)var0.get(Math.min(var2 - 1, var3));
         TaczBotAnim.Key var6 = (TaczBotAnim.Key)var0.get(Math.max(0, var3 - 2));
         TaczBotAnim.Key var7 = (TaczBotAnim.Key)var0.get(Math.min(var2 - 1, var3 + 1));
         float var8 = var5.at > var4.at ? (var1 - var4.at) / (var5.at - var4.at) : 0.0F;
         return new float[]{
            spline(var6.x, var4.x, var5.x, var7.x, var8), spline(var6.y, var4.y, var5.y, var7.y, var8), spline(var6.z, var4.z, var5.z, var7.z, var8)
         };
      }
   }

   static void mix(ModelPart var0, String var1, String var2, float var3, float var4) {
      TaczBotAnim.Clip var5 = clips.get(var1);
      TaczBotAnim.Channel var6 = var5 != null && !(var4 <= 0.0F) ? var5.parts.get(var2) : null;
      if (var6 != null) {
         float var7 = var5.length > 0.0F ? Mth.positiveModulo(var3, var5.length) : 0.0F;
         float[] var8 = sample(var6.turn, var7);
         float[] var9 = sample(var6.move, var7);
         PartPose var10 = var0.getInitialPose();
         var0.xRot = turn(var0.xRot, var8[0], var4);
         var0.yRot = turn(var0.yRot, var8[1], var4);
         var0.zRot = turn(var0.zRot, var8[2], var4);
         var0.x = Mth.lerp(var4, var0.x, var10.x + var9[0]);
         var0.y = Mth.lerp(var4, var0.y, var10.y - var9[1]);
         var0.z = Mth.lerp(var4, var0.z, var10.z + var9[2]);
      }
   }

   private static float turn(float var0, float var1, float var2) {
      return Mth.lerp(var2, var0, var1 * (float) (Math.PI / 180.0));
   }

   private record Channel(List<TaczBotAnim.Key> turn, List<TaczBotAnim.Key> move) {
   }

   private record Clip(float length, Map<String, TaczBotAnim.Channel> parts) {
   }

   private record Key(float at, float x, float y, float z) {
   }
}
