package com.flpv.kit.client;

import com.flpv.FLPV;
import com.flpv.client.patch.PatchFit;
import com.flpv.kit.KitAnchor;
import com.flpv.kit.KitFp;
import com.flpv.kit.KitModelItem;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public final class KitMounts {
   public static final ResourceLocation FILE = new ResourceLocation("flpv", "kit/mounts.json");
   private static final String CARRIER = "flpv:geo/kit/vest_carrier.geo.json";
   private static Map<String, Map<KitAnchor, float[]>> vests = Map.of();
   private static Map<String, float[]> helmets = Map.of();
   private static Map<String, KitMounts.Piece> pieces = Map.of();
   private static Map<String, Map<KitAnchor, float[]>> helmetPlaces = Map.of();
   private static Map<String, float[]> ghillies = Map.of();

   private KitMounts() {
   }

   public static String geoOf(Item var0) {
      return var0 instanceof KitModelItem var1 ? var1.piece().geoLocation().toString() : KitFp.geoOf(var0);
   }

   public static Map<KitAnchor, float[]> vest(String var0) {
      Map var1 = var0 == null ? null : vests.get(var0);
      return var1 != null ? var1 : vests.getOrDefault("flpv:geo/kit/vest_carrier.geo.json", Map.of());
   }

   public static float[] helmetAt(String var0, KitAnchor var1) {
      if (var1 == KitAnchor.NVG) {
         return helmet(var0).orElse(null);
      } else {
         Map var2 = var0 == null ? null : helmetPlaces.get(var0);
         return var2 == null ? null : (float[])var2.get(var1);
      }
   }

   public static Optional<float[]> helmet(String var0) {
      return Optional.ofNullable(var0 == null ? null : helmets.get(var0));
   }

   public static KitMounts.Piece piece(String var0) {
      return pieces.get(var0);
   }

   static float[] ghillie(String var0) {
      float[] var1 = var0 == null ? null : ghillies.get(var0);
      return var1 != null ? var1 : ghillies.getOrDefault("flpv:geo/kit/vest_carrier.geo.json", KitGhillieFit.MODELLED);
   }

   static void load(ResourceManager var0) {
      HashMap var1 = new HashMap();
      HashMap var2 = new HashMap();
      HashMap var3 = new HashMap();
      HashMap var4 = new HashMap();
      HashMap var5 = new HashMap();
      Optional var6 = var0.getResource(FILE);
      if (var6.isPresent()) {
         try (BufferedReader var7 = ((Resource)var6.get()).openAsReader()) {
            JsonObject var8 = JsonParser.parseReader(var7).getAsJsonObject();

            for (Entry var10 : var8.getAsJsonObject("vests").entrySet()) {
               EnumMap var11 = new EnumMap<>(KitAnchor.class);

               for (Entry var13 : ((JsonElement)var10.getValue()).getAsJsonObject().entrySet()) {
                  KitAnchor var14 = KitAnchor.byName((String)var13.getKey());
                  if (var14 != null) {
                     var11.put(var14, vec(((JsonElement)var13.getValue()).getAsJsonArray()));
                  }
               }

               float[] var31 = (float[])var11.get(KitAnchor.PATCH_CHEST);
               if (var31 != null) {
                  for (KitAnchor var16 : new KitAnchor[]{KitAnchor.STRAP_R, KitAnchor.STRAP_L, KitAnchor.NECK}) {
                     var11.putIfAbsent(var16, new float[]{0.0F, var31[1], var31[2]});
                  }
               }

               var1.put((String)var10.getKey(), var11);
            }

            if (var8.has("helmet_places")) {
               for (Entry var24 : var8.getAsJsonObject("helmet_places").entrySet()) {
                  EnumMap var28 = new EnumMap<>(KitAnchor.class);

                  for (Entry var34 : ((JsonElement)var24.getValue()).getAsJsonObject().entrySet()) {
                     KitAnchor var36 = KitAnchor.byName((String)var34.getKey());
                     if (var36 != null) {
                        var28.put(var36, vec(((JsonElement)var34.getValue()).getAsJsonArray()));
                     }
                  }

                  var4.put((String)var24.getKey(), var28);
               }
            }

            for (Entry var25 : var8.getAsJsonObject("helmets").entrySet()) {
               var2.put((String)var25.getKey(), vec(((JsonElement)var25.getValue()).getAsJsonArray()));
            }

            for (Entry var26 : var8.getAsJsonObject("pieces").entrySet()) {
               JsonObject var29 = ((JsonElement)var26.getValue()).getAsJsonObject();
               var3.put(
                  "flpv:geo/kit/" + (String)var26.getKey() + ".geo.json",
                  new KitMounts.Piece(KitAnchor.byName(var29.get("anchor").getAsString()), vec(var29.getAsJsonArray("mount")))
               );
            }

            if (var8.has("ghillie")) {
               for (Entry var27 : var8.getAsJsonObject("ghillie").entrySet()) {
                  JsonArray var30 = ((JsonElement)var27.getValue()).getAsJsonArray();
                  var5.put(
                     (String)var27.getKey(),
                     new float[]{var30.get(0).getAsFloat(), var30.get(1).getAsFloat(), var30.get(2).getAsFloat(), var30.get(3).getAsFloat()}
                  );
               }
            }
         } catch (Exception var19) {
            FLPV.LOGGER.warn("[kit] mounts.json: {}", var19.toString());
         }
      }

      vests = var1;
      helmets = var2;
      pieces = var3;
      helmetPlaces = var4;
      ghillies = var5;
      PatchFit.clear();
   }

   private static float[] vec(JsonArray var0) {
      return new float[]{var0.get(0).getAsFloat(), var0.get(1).getAsFloat(), var0.get(2).getAsFloat()};
   }

   public record Piece(KitAnchor anchor, float[] mount) {
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Registration {
      @SubscribeEvent
      public static void listeners(RegisterClientReloadListenersEvent var0) {
         var0.registerReloadListener((ResourceManagerReloadListener)KitMounts::load);
      }
   }
}
