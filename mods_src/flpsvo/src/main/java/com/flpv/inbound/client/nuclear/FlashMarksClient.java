package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.replay.Replay;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.flash.FlashChar;
import com.flpv.inbound.nuclear.flash.FlashMarks;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.level.ChunkEvent.Unload;
import org.jetbrains.annotations.Nullable;

public final class FlashMarksClient {
   private static final int CLOCK_SLACK = 20;
   private static final Map<Long, FlashMarks> CHUNKS = new ConcurrentHashMap<>();
   private static final Long2IntOpenHashMap SHOWN = new Long2IntOpenHashMap();
   private static final Map<Long, FlashMarksClient.Index> INDEX = new ConcurrentHashMap<>();

   private FlashMarksClient() {
   }

   public static void receive(S2C.NukeFlashMarks var0) {
   }

   @Nullable
   static List<FlashMarksClient.Slice> section(long var0, int var2, long var3) {
      FlashMarksClient.Index var5 = index(var0, var3);
      return var5 == null ? null : (List)var5.sections.get(var2);
   }

   @Nullable
   static Int2IntOpenHashMap levels(long var0, long var2) {
      FlashMarksClient.Index var4 = index(var0, var2);
      return var4 == null ? null : var4.levels;
   }

   static List<long[]> activeSections() {
      ArrayList var0 = new ArrayList();
      long var1 = now();
      CHUNKS.keySet().forEach(var3 -> {
         FlashMarksClient.Index var4 = index(var3, var1);
         if (var4 != null) {
            var4.sections().keySet().forEach(var2x -> var0.add(new long[]{ChunkPos.getX(var3), var2x, ChunkPos.getZ(var3)}));
         }
      });
      return var0;
   }

   @Nullable
   private static FlashMarksClient.Index index(long var0, long var2) {
      FlashMarks var4 = CHUNKS.get(var0);
      if (var4 == null) {
         return null;
      } else {
         int var5 = shown(var4, var2);
         FlashMarksClient.Index var6 = INDEX.get(var0);
         if (var6 != null && var6.marks == var4 && var6.shown == var5) {
            return var6;
         } else {
            Int2IntOpenHashMap var7 = new Int2IntOpenHashMap();
            Int2ObjectOpenHashMap var8 = new Int2ObjectOpenHashMap();

            for (FlashMarks.Layer var10 : var4.layers()) {
               if (var10.time() <= var2 + 20L) {
                  Int2ObjectOpenHashMap var11 = new Int2ObjectOpenHashMap();
                  Int2ObjectOpenHashMap var12 = new Int2ObjectOpenHashMap();
                  Int2ObjectOpenHashMap var13 = new Int2ObjectOpenHashMap();

                  for (int var17 : var10.chars()) {
                     var7.mergeInt(var17 & 8388607, FlashChar.level(var17), Math::max);
                     ((IntArrayList)var11.computeIfAbsent(FlashChar.y(var17) >> 4, var0x -> new IntArrayList())).add(var17);
                  }

                  for (int var21 = 0; var21 < var10.shadows().length; var21++) {
                     int var23 = var10.shadows()[var21];
                     int var25 = FlashChar.y(var23) >> 4;
                     var7.mergeInt(var23 & 8388607, FlashChar.level(var23), Math::max);
                     ((IntArrayList)var12.computeIfAbsent(var25, var0x -> new IntArrayList())).add(var23);
                     LongArrayList var27 = (LongArrayList)var13.computeIfAbsent(var25, var0x -> new LongArrayList());
                     var27.addElements(var27.size(), var10.masks(), var21 * 8, 8);
                  }

                  IntOpenHashSet var22 = new IntOpenHashSet(var11.keySet());
                  var22.addAll(var12.keySet());
                  IntIterator var24 = var22.iterator();

                  while (var24.hasNext()) {
                     int var26 = var24.next();
                     IntArrayList var28 = (IntArrayList)var11.get(var26);
                     IntArrayList var18 = (IntArrayList)var12.get(var26);
                     LongArrayList var19 = (LongArrayList)var13.get(var26);
                     ((List)var8.computeIfAbsent(var26, var0x -> new ArrayList()))
                        .add(
                           new FlashMarksClient.Slice(
                              var28 == null ? new int[0] : var28.toIntArray(),
                              var18 == null ? new int[0] : var18.toIntArray(),
                              var19 == null ? new long[0] : var19.toLongArray()
                           )
                        );
                  }
               }
            }

            FlashMarksClient.Index var20 = new FlashMarksClient.Index(var4, var5, var7, var8);
            INDEX.put(var0, var20);
            return var20;
         }
      }
   }

   @Nullable
   public static FlashMarks of(long var0) {
      return CHUNKS.get(var0);
   }

   public static int chunks() {
      return CHUNKS.size();
   }

   public static void tick() {
      if (!CHUNKS.isEmpty()) {
         long var0 = now();

         for (Entry var3 : CHUNKS.entrySet()) {
            long var4 = (Long)var3.getKey();
            int var6 = shown((FlashMarks)var3.getValue(), var0);
            if (SHOWN.getOrDefault(var4, -1) != var6) {
               SHOWN.put(var4, var6);
               dirty(var4, (FlashMarks)var3.getValue());
            }
         }
      }
   }

   private static int shown(FlashMarks var0, long var1) {
      int var3 = 0;

      for (FlashMarks.Layer var5 : var0.layers()) {
         if (var5.time() <= var1 + 20L) {
            var3++;
         }
      }

      return var3;
   }

   private static long now() {
      ClientLevel var0 = Minecraft.getInstance().level;
      return var0 == null ? -4611686018427387904L : var0.getGameTime();
   }

   private static void dirty(long var0, @Nullable FlashMarks var2) {
      if (var2 != null && !var2.isEmpty()) {
         Minecraft var3 = Minecraft.getInstance();
         if (var3.levelRenderer != null) {
            int var4 = Integer.MAX_VALUE;
            int var5 = Integer.MIN_VALUE;
            int var6 = 0;

            for (FlashMarks.Layer var8 : var2.layers()) {
               for (int[] var12 : new int[][]{var8.chars(), var8.shadows()}) {
                  for (int var16 : var12) {
                     var4 = Math.min(var4, FlashChar.y(var16));
                     var5 = Math.max(var5, FlashChar.y(var16));
                     var6 |= (FlashChar.lx(var16) == 0 ? 1 : 0)
                        | (FlashChar.lx(var16) == 15 ? 2 : 0)
                        | (FlashChar.lz(var16) == 0 ? 4 : 0)
                        | (FlashChar.lz(var16) == 15 ? 8 : 0);
                  }
               }
            }

            if (var4 <= var5) {
               int var17 = ChunkPos.getX(var0);
               int var18 = ChunkPos.getZ(var0);

               for (int var19 = var4 >> 4; var19 <= var5 >> 4; var19++) {
                  var3.levelRenderer.setSectionDirty(var17, var19, var18);
                  if ((var6 & 1) != 0) {
                     var3.levelRenderer.setSectionDirty(var17 - 1, var19, var18);
                  }

                  if ((var6 & 2) != 0) {
                     var3.levelRenderer.setSectionDirty(var17 + 1, var19, var18);
                  }

                  if ((var6 & 4) != 0) {
                     var3.levelRenderer.setSectionDirty(var17, var19, var18 - 1);
                  }

                  if ((var6 & 8) != 0) {
                     var3.levelRenderer.setSectionDirty(var17, var19, var18 + 1);
                  }
               }
            }
         }
      }
   }

   public static void onChunkUnload(Unload var0) {
      if (var0.getLevel().isClientSide() && !Replay.active()) {
         long var1 = var0.getChunk().getPos().toLong();
         CHUNKS.remove(var1);
         SHOWN.remove(var1);
         INDEX.remove(var1);
      }
   }

   public static void onLevelUnload(net.minecraftforge.event.level.LevelEvent.Unload var0) {
      if (var0.getLevel().isClientSide()) {
         reset();
      }
   }

   public static void reset() {
      CHUNKS.clear();
      SHOWN.clear();
      INDEX.clear();
   }

   private record Index(FlashMarks marks, int shown, Int2IntOpenHashMap levels, Int2ObjectOpenHashMap<List<FlashMarksClient.Slice>> sections) {
   }

   record Slice(int[] chars, int[] shadows, long[] masks) {
   }
}
