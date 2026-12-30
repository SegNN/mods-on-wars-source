package com.flpv.economy;

import com.flpv.FLPV;
import com.google.common.collect.MapMaker;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.resource.pojo.data.gun.GunReloadData;
import com.tacz.guns.resource.pojo.data.gun.GunReloadTime;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

public final class FLPVGunTimes {
   private static final float SLACK = 0.002F;
   private static final Map<String, FLPVGunTimes.Times> TABLE = read();
   private static final Set<Object> SEEN = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
   private static final Set<String> SHORTENED = ConcurrentHashMap.newKeySet();
   private static Field emptyTime;
   private static Field tacticalTime;
   private static Method get;
   private static Method set;
   private static Method number;

   private FLPVGunTimes() {
   }

   private static Map<String, FLPVGunTimes.Times> read() {
      HashMap var0 = new HashMap();

      try (InputStream var1 = FLPVGunTimes.class.getResourceAsStream("/data/flpv/gun_times.json")) {
         for (Entry var3 : JsonParser.parseReader(new InputStreamReader(var1, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()) {
            JsonObject var4 = ((JsonElement)var3.getValue()).getAsJsonObject();
            float[] var5 = new float[4];

            for (int var6 = 0; var6 < 4; var6++) {
               var5[var6] = var4.getAsJsonArray("reload").get(var6).getAsFloat();
            }

            HashMap var12 = new HashMap();
            if (var4.has("script")) {
               for (Entry var8 : var4.getAsJsonObject("script").entrySet()) {
                  var12.put((String)var8.getKey(), ((JsonElement)var8.getValue()).getAsFloat());
               }
            }

            var0.put((String)var3.getKey(), new FLPVGunTimes.Times(var5, var12));
         }
      } catch (Exception var11) {
         FLPV.LOGGER.warn("Gun tuning: no table of the reload times, the guns keep those of the server's packs: {}", var11.toString());
      }

      return var0;
   }

   static boolean knows(String var0) {
      return TABLE.containsKey(var0);
   }

   public static int shortened() {
      return SHORTENED.size();
   }

   static boolean shorten(String var0, GunData var1, Object var2) throws ReflectiveOperationException {
      FLPVGunTimes.Times var3 = TABLE.get(var0);
      if (var3 == null) {
         return false;
      } else {
         boolean var4 = false;
         GunReloadData var5 = var1.getReloadData();
         if (var5 != null) {
            var4 = shorten(var5.getFeed(), var3.reload[0], var3.reload[1]) | shorten(var5.getCooldown(), var3.reload[2], var3.reload[3]);
         }

         if (var2 != null && !var3.script.isEmpty() && SEEN.add(var2)) {
            var4 |= script(var2, var3.script);
         }

         if (var4) {
            SHORTENED.add(var0);
         }

         return var4;
      }
   }

   private static boolean shorten(GunReloadTime var0, float var1, float var2) throws ReflectiveOperationException {
      if (var0 != null && (!(var0.getEmptyTime() <= var1 + 0.002F) || !(var0.getTacticalTime() <= var2 + 0.002F))) {
         if (tacticalTime == null) {
            (emptyTime = GunReloadTime.class.getDeclaredField("emptyTime")).setAccessible(true);
            (tacticalTime = GunReloadTime.class.getDeclaredField("tacticalTime")).setAccessible(true);
         }

         emptyTime.setFloat(var0, Math.min(var0.getEmptyTime(), var1));
         tacticalTime.setFloat(var0, Math.min(var0.getTacticalTime(), var2));
         return true;
      } else {
         return false;
      }
   }

   private static boolean script(Object var0, Map<String, Float> var1) throws ReflectiveOperationException {
      if (get == null) {
         Class var2 = Class.forName("org.luaj.vm2.LuaValue", false, var0.getClass().getClassLoader());
         number = var2.getMethod("optdouble", double.class);
         set = var2.getMethod("set", String.class, double.class);
         get = var2.getMethod("get", String.class);
      }

      boolean var5 = false;

      for (Entry var4 : var1.entrySet()) {
         if (!((Double)number.invoke(get.invoke(var0, var4.getKey()), 0.0) <= (Float)var4.getValue() + 0.002F)) {
            set.invoke(var0, var4.getKey(), (double)((Float)var4.getValue()).floatValue());
            var5 = true;
         }
      }

      return var5;
   }

   private record Times(float[] reload, Map<String, Float> script) {
   }
}
