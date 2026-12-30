package com.flpv.client.graffiti;

import com.flpv.client.hangar.FLPVHangarClient;
import com.flpv.hangar.FLPVHangarIv;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import mcinterface1201.BuilderEntityExisting;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;

public final class GraffitiSync {
   private static final Map<String, GraffitiSync.Line> INDEX = new HashMap<>();
   private static final Map<String, GraffitiSync.Cached> CACHE = new HashMap<>();
   private static final Map<String, Long> ASKED = new HashMap<>();
   private static final Set<String> EDITING = new HashSet<>();
   private static int tickCounter;

   private GraffitiSync() {
   }

   public static String idFor(String var0) {
      GraffitiSync.Line var1 = INDEX.get(var0);
      return var1 == null ? null : var1.id();
   }

   public static long versionFor(String var0) {
      GraffitiSync.Line var1 = INDEX.get(var0);
      return var1 == null ? 0L : var1.version();
   }

   public static void setEditing(String var0, boolean var1) {
      if (var1) {
         EDITING.add(var0);
      } else {
         EDITING.remove(var0);
      }
   }

   public static void clear() {
      INDEX.clear();
      CACHE.clear();
      ASKED.clear();
      EDITING.clear();
   }

   public static byte[] png(String var0, long var1) {
      GraffitiSync.Cached var3 = CACHE.get(var0);
      return var3 != null && var3.version == var1 && var3.have == var3.parts.length ? var3.join() : null;
   }

   public static void receiveIndex(FriendlyByteBuf var0) {
      HashMap var1 = new HashMap();
      int var2 = Math.min(var0.readVarInt(), 2000);

      for (int var3 = 0; var3 < var2; var3++) {
         var1.put(var0.readUtf(40), new GraffitiSync.Line(var0.readUtf(16), var0.readLong()));
      }

      for (String var4 : new HashSet<>(INDEX.keySet())) {
         if (!var1.containsKey(var4) && !EDITING.contains(var4)) {
            PaintRegistry.detach(var4);
         }
      }

      INDEX.clear();
      INDEX.putAll(var1);
   }

   public static void receiveData(FriendlyByteBuf var0) {
      String var1 = var0.readUtf(16);
      long var2 = var0.readLong();
      int var4 = var0.readVarInt();
      int var5 = var0.readVarInt();
      byte[] var6 = var0.readByteArray(200000);
      if (var4 > 0 && var4 <= 64 && var5 >= 0 && var5 < var4) {
         GraffitiSync.Cached var7 = CACHE.get(var1);
         if (var7 == null || var7.version != var2 || var7.parts.length != var4) {
            var7 = new GraffitiSync.Cached();
            var7.version = var2;
            var7.parts = new byte[var4][];
            CACHE.put(var1, var7);
         }

         if (var7.parts[var5] == null) {
            var7.parts[var5] = var6;
            var7.have++;
         }
      }
   }

   public static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.level != null && !INDEX.isEmpty() && ++tickCounter % 10 == 0) {
         long var1 = System.currentTimeMillis();
         Map var3 = null;
         Iterator var4 = INDEX.entrySet().iterator();

         while (true) {
            String var6;
            GraffitiSync.Line var7;
            Entity var9;
            while (true) {
               if (!var4.hasNext()) {
                  return;
               }

               Entry var5 = (Entry)var4.next();
               var6 = (String)var5.getKey();
               if (!EDITING.contains(var6)) {
                  var7 = (GraffitiSync.Line)var5.getValue();
                  PaintOverlay var8 = PaintRegistry.get(var6);
                  if (var8 == null || var8.version != var7.version()) {
                     try {
                        if (var3 == null) {
                           var3 = vehicleEntities(var0);
                        }

                        var9 = (Entity)var3.get(UUID.fromString(var6));
                        break;
                     } catch (IllegalArgumentException var14) {
                     }
                  }
               }
            }

            if (var9 != null) {
               PaintSource var10 = sourceOf(var9);
               if (var10 != null) {
                  byte[] var11 = png(var7.id(), var7.version());
                  if (var11 == null) {
                     Long var12 = ASKED.get(var7.id());
                     if (var12 == null || var1 - var12 > 4000L) {
                        ASKED.put(var7.id(), var1);
                        String var13 = var7.id();
                        FLPVHangarClient.send(16, var1x -> var1x.writeUtf(var13, 16));
                     }
                  } else {
                     PaintOverlay var15 = PaintRegistry.attach(var6, var10, var11);
                     if (var15 != null) {
                        var15.version = var7.version();
                     }
                  }
               }
            }
         }
      }
   }

   private static Map<UUID, Entity> vehicleEntities(Minecraft var0) {
      HashMap var1 = new HashMap();

      for (Entity var3 : var0.level.entitiesForRendering()) {
         if (var3 instanceof BuilderEntityExisting || IvfPaintSource.isIvf(var3)) {
            var1.put(var3.getUUID(), var3);
         }
      }

      return var1;
   }

   public static PaintSource sourceOf(Entity var0) {
      if (var0 instanceof BuilderEntityExisting) {
         EntityVehicleF_Physics var1 = FLPVHangarIv.vehicleOf(var0);
         return var1 == null ? null : new IvPaintSource(var1);
      } else {
         return IvfPaintSource.of(var0);
      }
   }

   private static final class Cached {
      long version;
      byte[][] parts;
      int have;

      byte[] join() {
         int var1 = 0;

         for (byte[] var5 : this.parts) {
            var1 += var5.length;
         }

         byte[] var8 = new byte[var1];
         int var9 = 0;

         for (byte[] var7 : this.parts) {
            System.arraycopy(var7, 0, var8, var9, var7.length);
            var9 += var7.length;
         }

         return var8;
      }
   }

   private static final class FLPVHangarClientLimit {
      static final int CHUNK = 200000;
   }

   private record Line(String id, long version) {
   }
}
