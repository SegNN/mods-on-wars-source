package com.flpv.explosives;

import com.flpv.explosives.entity.BaseMineEntity;
import com.flpv.ivf.IvfFleet;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class MineField {
   private static final int CELL = 3;
   private static final double WATCH = 4.0;
   private static final Map<ServerLevel, MineField> FIELDS = new WeakHashMap<>();
   private final Long2ObjectOpenHashMap<List<BaseMineEntity>> cells = new Long2ObjectOpenHashMap();
   private int count;

   private MineField() {
   }

   private static long key(int var0, int var1) {
      return (long)var0 << 32 | var1 & 4294967295L;
   }

   public static long add(BaseMineEntity var0) {
      long var1 = key(Mth.floor(var0.getX()) >> 3, Mth.floor(var0.getZ()) >> 3);
      if (var0.level() instanceof ServerLevel var3) {
         MineField var5 = FIELDS.computeIfAbsent(var3, var0x -> new MineField());
         ((List)var5.cells.computeIfAbsent(var1, var0x -> new ArrayList(4))).add(var0);
         var5.count++;
      }

      return var1;
   }

   public static void remove(BaseMineEntity var0, long var1) {
      MineField var3 = var0.level() instanceof ServerLevel var4 ? FIELDS.get(var4) : null;
      List var6 = var3 == null ? null : (List)var3.cells.get(var1);
      if (var6 != null && var6.remove(var0)) {
         var3.count--;
         if (var6.isEmpty()) {
            var3.cells.remove(var1);
         }
      }
   }

   public static int count(ServerLevel var0) {
      MineField var1 = FIELDS.get(var0);
      return var1 == null ? 0 : var1.count;
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinePlanting.sweep();
         List<BaseMineEntity> var1 = null;

         for (Entry var3 : FIELDS.entrySet()) {
            if (((MineField)var3.getValue()).count > 0) {
               var1 = ((MineField)var3.getValue()).look((ServerLevel)var3.getKey(), var1);
            }
         }

         if (var1 != null) {
            for (BaseMineEntity var5 : var1) {
               var5.detonate();
            }
         }
      }
   }

   private List<BaseMineEntity> look(ServerLevel var1, List<BaseMineEntity> var2) {
      for (ServerPlayer var4 : var1.players()) {
         if (!var4.isSpectator() && !var4.isPassenger() && var4.isAlive()) {
            AABB var5 = var4.getBoundingBox();

            for (BaseMineEntity var7 : this.near(var5.inflate(0.5))) {
               if (var7.steppedOn(var4, var5)) {
                  var2 = with(var2, var7);
               }
            }
         }
      }

      if (IvfFleet.hasWheels()) {
         for (Entity var9 : IvfFleet.vehicles(var1)) {
            AABB var10 = var9.getBoundingBox().inflate(4.0, 1.5, 4.0);

            for (BaseMineEntity var12 : this.near(var10)) {
               if (var12.live() && var10.contains(var12.position()) && IvfFleet.wheelOver(var9, var12.position(), var12.plateRadius(), var12.plateHeight())) {
                  var2 = with(var2, var12);
               }
            }
         }
      }

      return var2;
   }

   private static List<BaseMineEntity> with(List<BaseMineEntity> var0, BaseMineEntity var1) {
      if (var0 == null) {
         var0 = new ArrayList(2);
      }

      if (!var0.contains(var1)) {
         var0.add(var1);
      }

      return (List<BaseMineEntity>)var0;
   }

   private List<BaseMineEntity> near(AABB var1) {
      List<BaseMineEntity> var2 = null;
      boolean var3 = false;
      int var4 = Mth.floor(var1.maxX) >> 3;
      int var5 = Mth.floor(var1.maxZ) >> 3;

      for (int var6 = Mth.floor(var1.minX) >> 3; var6 <= var4; var6++) {
         for (int var7 = Mth.floor(var1.minZ) >> 3; var7 <= var5; var7++) {
            List<BaseMineEntity> var8 = (List<BaseMineEntity>)this.cells.get(key(var6, var7));
            if (var8 != null) {
               if (var2 == null) {
                  var2 = var8;
               } else {
                  if (!var3) {
                     var2 = new ArrayList<>(var2);
                  }

                  var3 = true;
                  var2.addAll(var8);
               }
            }
         }
      }

      return var2 == null ? List.of() : var2;
   }
}
