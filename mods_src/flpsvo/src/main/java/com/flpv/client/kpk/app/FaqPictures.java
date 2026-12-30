package com.flpv.client.kpk.app;

import com.flpv.FLPV;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public final class FaqPictures {
   public static final float W = 1440.0F;
   public static final float H = 416.0F;
   private static final String DIR = "textures/gui/faq/";
   private static final Map<String, List<FaqPictures.Tag>> TAGS = new HashMap<>();
   private static final Map<String, ResourceLocation> SHOWN = new HashMap<>();
   private static boolean read;

   private FaqPictures() {
   }

   private static Map<String, List<FaqPictures.Tag>> all() {
      if (read) {
         return TAGS;
      } else {
         read = true;

         try (InputStream var0 = FaqPictures.class.getResourceAsStream("/assets/flpv/textures/gui/faq/tags.json")) {
            JsonObject var1 = JsonParser.parseReader(new InputStreamReader(var0, StandardCharsets.UTF_8)).getAsJsonObject();

            for (Entry var3 : var1.entrySet()) {
               ArrayList var4 = new ArrayList();

               for (JsonElement var6 : ((JsonElement)var3.getValue()).getAsJsonArray()) {
                  JsonArray var7 = var6.getAsJsonArray();
                  var4.add(new FaqPictures.Tag(var7.get(0).getAsString(), var7.get(1).getAsFloat(), var7.get(2).getAsFloat()));
               }

               TAGS.put((String)var3.getKey(), var4);
            }
         } catch (Throwable var10) {
            FLPV.LOGGER.warn("flpv: the pictures of the FAQ were not found: {}", var10.toString());
         }

         return TAGS;
      }
   }

   private static String key(String var0, boolean var1) {
      return (var1 ? "nato_" : "rf_") + var0;
   }

   static boolean known(String var0, boolean var1) {
      return var0 != null && !var0.isEmpty() && all().containsKey(key(var0, var1));
   }

   static List<FaqPictures.Tag> tags(String var0, boolean var1) {
      return all().getOrDefault(key(var0, var1), List.of());
   }

   static ResourceLocation texture(String var0, boolean var1) {
      return SHOWN.computeIfAbsent(key(var0, var1), var0x -> new ResourceLocation("flpv", "textures/gui/faq/" + var0x + ".jpg"));
   }

   public static ResourceLocation any(String var0, boolean var1) {
      return known(var0, var1) ? texture(var0, var1) : SHOWN.computeIfAbsent(var0, var0x -> new ResourceLocation("flpv", "textures/gui/faq/" + var0x + ".jpg"));
   }

   public static void release() {
      for (ResourceLocation var1 : SHOWN.values()) {
         Minecraft.getInstance().getTextureManager().release(var1);
      }

      SHOWN.clear();
   }

   record Tag(String label, float u, float v) {
   }
}
