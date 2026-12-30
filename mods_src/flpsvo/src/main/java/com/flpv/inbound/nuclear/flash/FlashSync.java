package com.flpv.inbound.nuclear.flash;

import com.flpv.inbound.compat.mc120.LevelTickEvent;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.registry.ModAttachments;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.level.BlockEvent.NeighborNotifyEvent;
import net.minecraftforge.event.level.ChunkWatchEvent.Watch;
import org.jetbrains.annotations.Nullable;

public final class FlashSync {
   private FlashSync() {
   }

   public static void chars(ServerLevel var0, LevelChunk var1, Detonation var2, int[] var3) {
      FlashMarks var4 = ModAttachments.existingOrNull(var1, ModAttachments.FLASH_MARKS);
      if (var4 != null || var3.length != 0) {
         FlashMarks var5 = var4 == null ? FlashMarks.EMPTY : var4.pruned(var1);
         if (var3.length > 0) {
            var5 = var5.withChars(var2.id(), var2.gameTime(), var3);
         }

         put(var0, var1, var4, var5);
      }
   }

   public static void shadows(ServerLevel var0, LevelChunk var1, Detonation var2, int[] var3, long[] var4) {
      if (var3.length != 0) {
         FlashMarks var5 = ModAttachments.existingOrNull(var1, ModAttachments.FLASH_MARKS);
         FlashMarks var6 = var5 == null ? FlashMarks.EMPTY : var5.pruned(var1);
         put(var0, var1, var5, var6.withShadows(var2.id(), var2.gameTime(), var3, var4));
      }
   }

   public static FlashMarks of(LevelChunk var0) {
      FlashMarks var1 = ModAttachments.existingOrNull(var0, ModAttachments.FLASH_MARKS);
      return var1 == null ? FlashMarks.EMPTY : var1;
   }

   private static void put(ServerLevel var0, LevelChunk var1, @Nullable FlashMarks var2, FlashMarks var3) {
      if (var2 != null) {
         store(var1, FlashMarks.EMPTY);
      }
   }

   private static void store(LevelChunk var0, FlashMarks var1) {
      if (var1.isEmpty()) {
         ModAttachments.remove(var0, ModAttachments.FLASH_MARKS.get());
      } else {
         ModAttachments.set(var0, ModAttachments.FLASH_MARKS.get(), var1);
      }

      var0.setUnsaved(true);
   }

   private static void send(ServerLevel var0, LevelChunk var1, FlashMarks var2) {
      S2C.NukeFlashMarks var3 = new S2C.NukeFlashMarks(var1.getPos().toLong(), var2);

      for (ServerPlayer var5 : var0.getChunkSource().chunkMap.getPlayers(var1.getPos(), false)) {
         InboundNetwork.sendToPlayer(var5, var3);
      }
   }

   public static void onNeighborNotify(NeighborNotifyEvent var0) {
      if (var0.getLevel() instanceof ServerLevel var2) {
         BlockPos var3 = var0.getPos();
         LevelChunk var4 = var2.getChunkSource().getChunkNow(var3.getX() >> 4, var3.getZ() >> 4);
         if (var4 != null) {
            FlashMarks var5 = ModAttachments.existingOrNull(var4, ModAttachments.FLASH_MARKS);
            if (var5 != null) {
               FlashMarks var6 = var5.prunedAt(var3.getX() & 15, var3.getY(), var3.getZ() & 15, var0.getState());
               if (var6 != var5) {
                  store(var4, var6);
                  ModAttachments.get(var2, ModAttachments.FLASH_PENDING).chunks.add(var4.getPos().toLong());
               }
            }
         }
      }
   }

   public static void onLevelTick(LevelTickEvent.Post var0) {
      if (var0.getLevel() instanceof ServerLevel var2 && ModAttachments.has(var2, ModAttachments.FLASH_PENDING)) {
         LongOpenHashSet var3 = ModAttachments.get(var2, ModAttachments.FLASH_PENDING).chunks;
         if (!var3.isEmpty()) {
            LongIterator var4 = var3.iterator();

            while (var4.hasNext()) {
               long var5 = var4.nextLong();
               LevelChunk var7 = var2.getChunkSource().getChunkNow(ChunkPos.getX(var5), ChunkPos.getZ(var5));
               if (var7 != null) {
                  send(var2, var7, of(var7));
               }
            }

            var3.clear();
         }
      }
   }

   public static void onChunkSent(Watch var0) {
      S2C.NukeFlashMarks var1 = packet(var0.getChunk());
      if (var1 != null) {
         InboundNetwork.sendToPlayer(var0.getPlayer(), var1);
      }
   }

   @Nullable
   public static S2C.NukeFlashMarks packet(LevelChunk var0) {
      FlashMarks var1 = ModAttachments.existingOrNull(var0, ModAttachments.FLASH_MARKS);
      if (var1 == null) {
         return null;
      } else {
         store(var0, FlashMarks.EMPTY);
         return null;
      }
   }

   public static final class Pending {
      final LongOpenHashSet chunks = new LongOpenHashSet();
   }
}
