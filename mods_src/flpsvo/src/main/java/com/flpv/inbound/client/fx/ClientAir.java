package com.flpv.inbound.client.fx;

import com.flpv.inbound.client.far.FarTerrain;
import com.flpv.inbound.client.far.Sightline;
import com.flpv.inbound.util.Air;
import com.flpv.inbound.util.LocalWind;
import com.flpv.inbound.util.Stability;
import java.lang.ref.WeakReference;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

public final class ClientAir {
   private static long tick = Long.MIN_VALUE;
   private static Air now = Air.CALM;
   private static final int SITES = 256;
   private static final int CELL = 4;
   private static final double TURN = Math.PI / 16;
   private static final Map<Long, LocalWind> CACHE = new LinkedHashMap<Long, LocalWind>(64, 0.75F, true) {
      @Override
      public boolean removeEldestEntry(Entry<Long, LocalWind> var1) {
         return this.size() > 256;
      }
   };
   private static WeakReference<ClientLevel> cached = new WeakReference<>(null);

   private ClientAir() {
   }

   public static Air now() {
      Minecraft var0 = Minecraft.getInstance();
      ClientLevel var1 = var0 == null ? null : var0.level;
      if (var1 == null) {
         return Air.CALM;
      } else {
         long var2 = var1.getGameTime();
         if (var2 != tick) {
            tick = var2;
            now = Air.of(var1);
         }

         return now;
      }
   }

   public static LocalWind site(double var0, double var2) {
      Minecraft var4 = Minecraft.getInstance();
      ClientLevel var5 = var4 == null ? null : var4.level;
      if (var5 == null) {
         return LocalWind.OPEN;
      } else {
         if (var5 != cached.get()) {
            CACHE.clear();
            cached = new WeakReference<>(var5);
         }

         Air var6 = now();
         long var7 = Math.floorMod(Math.round(var6.wind().direction() / (Math.PI / 16)), Math.round(32.0));
         long var9 = (Math.floorDiv((long)Math.floor(var0), 4) & 4194303L) << 42 | (Math.floorDiv((long)Math.floor(var2), 4) & 4194303L) << 20 | var7;
         LocalWind var11 = CACHE.get(var9);
         if (var11 == null) {
            double var12 = var7 * (Math.PI / 16);
            Sightline.Heights var14 = FarTerrain.of(var5);
            var11 = LocalWind.of(var14::at, var0, var2, Math.cos(var12), Math.sin(var12));
            CACHE.put(var9, var11);
         }

         return var11;
      }
   }

   public static LocalWind site(double var0, double var2, double var4) {
      return site(var0, var4).from(var2);
   }

   public static double speed(double var0, double var2, double var4) {
      Air var6 = now();
      LocalWind var7 = site(var0, var4);
      double var8 = var7.above(var2);
      return var6.wind().at(var8, Stability.alpha(var6.stability())) * var7.overGround(var8);
   }

   public static double windX(double var0) {
      Air var2 = now();
      return var2.speed(var0) * var2.wind().x() / 20.0;
   }

   public static double windZ(double var0) {
      Air var2 = now();
      return var2.speed(var0) * var2.wind().z() / 20.0;
   }
}
