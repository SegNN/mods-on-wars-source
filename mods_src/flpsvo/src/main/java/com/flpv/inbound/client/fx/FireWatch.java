package com.flpv.inbound.client.fx;

import com.flpv.inbound.client.nuclear.ClientNuclear;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.jetbrains.annotations.Nullable;

public final class FireWatch {
   static final long BUDGET_NANOS = 100000L;
   static final int MAX_PER_TICK = 8;
   static final int SAMPLE = 8;
   public static final double NUKE_MARGIN = 64.0;
   private static final Long2LongOpenHashMap SEEN = new Long2LongOpenHashMap();
   @Nullable
   private static ClientLevel level;
   private static int cursor;
   private static int total;
   private static int phase;
   private static long spent;
   private static long ticks;
   private static long slowest;
   private static long chunks;
   private static long scanned;

   private FireWatch() {
   }

   public static void tick(ClientLevel var0, int var1, int var2, int var3) {
      long var4 = System.nanoTime();
      if (var0 != level) {
         reset();
      }

      level = var0;
      List var6 = ClientNuclear.detonations();
      if (var6.isEmpty()) {
         if (!SEEN.isEmpty()) {
            SEEN.clear();
            total = 0;
         }
      } else {
         int var7 = var6.size();
         double[] var8 = new double[var7];
         double[] var9 = new double[var7];
         double[] var10 = new double[var7];

         for (int var11 = 0; var11 < var7; var11++) {
            ClientNuclear.Active var12 = (ClientNuclear.Active)var6.get(var11);
            var8[var11] = var12.d.burst().x;
            var9[var11] = var12.d.burst().z;
            var10[var11] = var12.d.ruinRadius() + 64.0;
         }

         FireWatch.Box var26 = box(var8, var9, var10, var1, var2, var3);
         if (var26 == null) {
            if (!SEEN.isEmpty()) {
               SEEN.clear();
               total = 0;
            }
         } else {
            int var27 = var26.x1 - var26.x0 + 1;
            int var13 = var27 * (var26.z1 - var26.z0 + 1);
            int var14 = 0;

            for (int var15 = 0; var14 < 8 && var15 < var13 && (var15 <= 0 || System.nanoTime() - var4 <= 100000L); var15++) {
               int var16 = cursor++ % var13;
               if (cursor >= var13) {
                  cursor = 0;
                  phase = (phase + 1) % 8;
                  prune(var0, var26);
               }

               int var17 = var26.x0 + var16 % var27;
               int var18 = var26.z0 + var16 / var27;
               long var19 = ChunkPos.asLong(var17, var18);
               long var21 = SEEN.remove(var19);
               total -= (int)(var21 >>> 16);
               if (nuclear(var8, var9, var10, var17, var18)) {
                  var14++;
                  LevelChunk var23 = var0.getChunkSource().getChunk(var17, var18, false);
                  if (var23 != null) {
                     chunks++;
                     long var24 = scan(var23, phase);
                     if (var24 != 0L) {
                        SEEN.put(var19, var24);
                        total += (int)(var24 >>> 16);
                     }
                  }
               }
            }

            long var28 = System.nanoTime() - var4;
            spent += var28;
            ticks++;
            slowest = Math.max(slowest, var28);
         }
      }
   }

   @Nullable
   static FireWatch.Box box(double[] var0, double[] var1, double[] var2, int var3, int var4, int var5) {
      int var6 = Integer.MAX_VALUE;
      int var7 = Integer.MAX_VALUE;
      int var8 = Integer.MIN_VALUE;
      int var9 = Integer.MIN_VALUE;

      for (int var10 = 0; var10 < var0.length; var10++) {
         var6 = Math.min(var6, Math.floorDiv((int)Math.floor(var0[var10] - var2[var10]), 16));
         var7 = Math.min(var7, Math.floorDiv((int)Math.floor(var1[var10] - var2[var10]), 16));
         var8 = Math.max(var8, Math.floorDiv((int)Math.floor(var0[var10] + var2[var10]), 16));
         var9 = Math.max(var9, Math.floorDiv((int)Math.floor(var1[var10] + var2[var10]), 16));
      }

      var6 = Math.max(var6, var3 - var5);
      var7 = Math.max(var7, var4 - var5);
      var8 = Math.min(var8, var3 + var5);
      var9 = Math.min(var9, var4 + var5);
      return var6 <= var8 && var7 <= var9 ? new FireWatch.Box(var6, var7, var8, var9) : null;
   }

   static boolean nuclear(double[] var0, double[] var1, double[] var2, int var3, int var4) {
      double var5 = var3 * 16 + 8;
      double var7 = var4 * 16 + 8;

      for (int var9 = 0; var9 < var0.length; var9++) {
         double var10 = var2[var9] + 12.0;
         double var12 = var5 - var0[var9];
         double var14 = var7 - var1[var9];
         if (var12 * var12 + var14 * var14 <= var10 * var10) {
            return true;
         }
      }

      return false;
   }

   private static long scan(LevelChunk var0, int var1) {
      LevelChunkSection[] var2 = var0.getSections();
      long var3 = 0L;
      long var5 = 0L;
      boolean var7 = FireSmoke.FUEL.inChunk(var0.getPos().toLong());
      int var8 = var0.getPos().getMinBlockX();
      int var9 = var0.getPos().getMinBlockZ();
      int var10 = var0.getMinBuildHeight();

      for (int var11 = 0; var11 < var2.length; var11++) {
         LevelChunkSection var12 = var2[var11];
         if (!var12.hasOnlyAir() && var12.maybeHas(FireWatch::fire)) {
            scanned++;
            PalettedContainer var13 = var12.getStates();
            int var14 = 0;

            for (int var15 = var1; var15 < 4096; var15 += 8) {
               if (fire((BlockState)var13.get(var15 & 15, var15 >> 8, var15 >> 4 & 15))
                  && (!var7 || !FireSmoke.FUEL.covers(var8 + (var15 & 15), var10 + var11 * 16 + (var15 >> 8), var9 + (var15 >> 4 & 15)))) {
                  var14++;
               }
            }

            var14 *= 8;
            var3 += var14;
            var5 += (long)var14 * (var11 * 16 + 8);
         }
      }

      return var3 == 0L ? 0L : Math.min(var3, 16777215L) << 16 | var5 / var3 & 65535L;
   }

   private static boolean fire(BlockState var0) {
      return var0.getBlock() instanceof BaseFireBlock;
   }

   private static void prune(ClientLevel var0, FireWatch.Box var1) {
      ObjectIterator var2 = SEEN.long2LongEntrySet().iterator();

      while (var2.hasNext()) {
         Entry var3 = (Entry)var2.next();
         int var4 = ChunkPos.getX(var3.getLongKey());
         int var5 = ChunkPos.getZ(var3.getLongKey());
         if (!var1.has(var4, var5) || var0.getChunkSource().getChunk(var4, var5, false) == null) {
            total = total - (int)(var3.getLongValue() >>> 16);
            var2.remove();
         }
      }
   }

   public static void forEach(FireWatch.Visitor var0) {
      if (level != null) {
         int var1 = level.getMinBuildHeight();
         ObjectIterator var2 = SEEN.long2LongEntrySet().iterator();

         while (var2.hasNext()) {
            Entry var3 = (Entry)var2.next();
            long var4 = var3.getLongKey();
            long var6 = var3.getLongValue();
            var0.fire(ChunkPos.getX(var4) * 16 + 8, var1 + (var6 & 65535L), ChunkPos.getZ(var4) * 16 + 8, (int)(var6 >>> 16));
         }
      }
   }

   public static int total() {
      return total;
   }

   public static void reset() {
      SEEN.clear();
      total = 0;
      cursor = 0;
      level = null;
   }

   public static String describe() {
      String var0 = ticks == 0L
         ? "watch -"
         : String.format(
            Locale.ROOT,
            "watch %.3f/%.3f ms/tick chunks %.1f sections %.1f fire %d",
            spent / 1000000.0 / ticks,
            slowest / 1000000.0,
            (double)chunks / ticks,
            (double)scanned / ticks,
            total
         );
      scanned = 0L;
      chunks = 0L;
      slowest = 0L;
      ticks = 0L;
      spent = 0L;
      return var0;
   }

   record Box(int x0, int z0, int x1, int z1) {
      boolean has(int var1, int var2) {
         return var1 >= this.x0 && var1 <= this.x1 && var2 >= this.z0 && var2 <= this.z1;
      }
   }

   public interface Visitor {
      void fire(double var1, double var3, double var5, int var7);
   }
}
