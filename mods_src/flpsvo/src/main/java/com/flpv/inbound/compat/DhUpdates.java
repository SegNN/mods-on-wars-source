package com.flpv.inbound.compat;

import com.flpv.inbound.compat.mc120.LevelTickEvent;
import com.flpv.inbound.nuclear.world.FarLods;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.util.Terrain;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.Long2LongMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectBidirectionalIterator;
import java.util.ArrayDeque;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class DhUpdates {
   static final int PER_TICK = 20;
   static final int RESEND = 40;
   public static final int SETTLE = 10;
   static final int OFFER_LIMIT = 512;
   static final int SCAN = 256;
   public static final int LEAD = 27;
   public static final long HOLD_NANOS = 15000000000L;
   private final Long2LongLinkedOpenHashMap due = new Long2LongLinkedOpenHashMap();
   private final Long2LongOpenHashMap later = new Long2LongOpenHashMap();
   private final Long2LongOpenHashMap sent = new Long2LongOpenHashMap();
   private final Long2ObjectOpenHashMap<DhUpdates.SavedRead> unloaded = new Long2ObjectOpenHashMap();
   private final ArrayDeque<ChunkAccess> offered = new ArrayDeque<>();
   private final Long2IntOpenHashMap offeredCount = new Long2IntOpenHashMap();
   private final DhQueue held = new DhQueue();
   private final ConcurrentLinkedQueue<long[]> acks = new ConcurrentLinkedQueue<>();
   private long sentTotal;
   private long offeredTotal;
   private int scannedMax;
   private DhUpdates.Sink sink = DhUpdates::deliver;
   private boolean test;
   private boolean listening;
   private static volatile int waitingLevels;

   private void setListening(boolean var1) {
      if (this.listening != var1) {
         this.listening = var1;
         waitingLevels += var1 ? 1 : -1;
      }
   }

   static void resetWaiting() {
      waitingLevels = 0;
   }

   private static DhUpdates active(ServerLevel var0) {
      DhUpdates var1 = ModAttachments.get(var0, ModAttachments.DH_UPDATES);
      return !var1.test && !DhChunks.available() && !VoxyLods.wanted(var0) ? null : var1;
   }

   private static void deliver(ServerLevel var0, ChunkAccess var1) {
      DhChunks.overwrite(var0, var1);
      VoxyLods.send(var0, var1);
   }

   private boolean paced() {
      return this.test || DhChunks.available();
   }

   public static void testSink(ServerLevel var0, @Nullable DhUpdates.Sink var1) {
      DhUpdates var2 = ModAttachments.get(var0, ModAttachments.DH_UPDATES);
      var2.sink = var1 != null ? var1 : DhUpdates::deliver;
      var2.test = var1 != null;
      if (var1 == null) {
         var2.due.clear();
         var2.unloaded.clear();
         var2.later.clear();
         var2.offered.clear();
         var2.offeredCount.clear();
         var2.held.clear();
         var2.setListening(false);
         var2.acks.clear();
      }
   }

   public static void mark(ServerLevel var0, ChunkPos var1, long var2) {
      DhUpdates var4 = active(var0);
      if (var4 != null) {
         DhUpdates.SavedRead var5 = (DhUpdates.SavedRead)var4.unloaded.get(var1.toLong());
         if (var5 != null) {
            var5.obsolete = true;
         }

         Long2LongLinkedOpenHashMap var6 = var4.due;
         long var7 = var1.toLong();
         if (!var6.containsKey(var7)) {
            var6.put(var7, var2);
         } else {
            long var9 = var6.get(var7);
            if (var2 < var9) {
               var6.put(var7, var2);
            }

            long var11 = Math.max(var9, var2);
            if (var11 > var6.get(var7) && var11 > var4.later.get(var7)) {
               var4.later.put(var7, var11);
            }
         }
      }
   }

   public static void markArea(ServerLevel var0, Vec3 var1, double var2, long var4) {
      if (active(var0) != null) {
         int var6 = Mth.floor(var1.x - var2) >> 4;
         int var7 = Mth.floor(var1.x + var2) >> 4;
         int var8 = Mth.floor(var1.z - var2) >> 4;
         int var9 = Mth.floor(var1.z + var2) >> 4;

         for (int var10 = var6; var10 <= var7; var10++) {
            for (int var11 = var8; var11 <= var9; var11++) {
               mark(var0, new ChunkPos(var10, var11), var4);
            }
         }
      }
   }

   public static boolean pending(ServerLevel var0, long var1) {
      DhUpdates var3 = active(var0);
      return var3 != null && var3.due.containsKey(var1);
   }

   public static boolean enabled(ServerLevel var0) {
      return active(var0) != null;
   }

   public static int room(ServerLevel var0) {
      DhUpdates var1 = active(var0);
      return var1 == null ? 0 : Math.max(0, Math.min(512 - var1.offered.size(), VoxyLods.room(var0) - var1.offered.size()));
   }

   public static void offer(ServerLevel var0, ChunkAccess var1) {
      DhUpdates var2 = active(var0);
      if (var2 != null) {
         var2.offered.add(var1);
         var2.offeredCount.addTo(var1.getPos().toLong(), 1);
         var2.offeredTotal++;
      }
   }

   public static int heldRoom(ServerLevel var0) {
      DhUpdates var1 = active(var0);
      if (var1 == null) {
         return 0;
      } else {
         int var2 = var1.paced() ? DhQueue.window(DhChunks.threads()) - var1.held.waiting() : Integer.MAX_VALUE;
         return Math.min(var2, VoxyLods.room(var0));
      }
   }

   public static boolean sendHeld(ServerLevel var0, ChunkAccess var1) {
      DhUpdates var2 = active(var0);
      if (var2 == null) {
         return true;
      } else {
         long var3 = var1.getPos().toLong();
         long var5 = var0.getGameTime();
         if (!var2.offeredCount.containsKey(var3) && (!var2.sent.containsKey(var3) || var5 - var2.sent.get(var3) >= 40L)) {
            boolean var7 = var2.paced();
            if (var7 && var2.held.waiting() == 0) {
               var2.setListening(true);
               DhChunks.listen();
            }

            if (var2.test) {
               var2.sink.overwrite(var0, var1);
            } else {
               DhChunks.overwrite(var0, var1);
               VoxyLods.send(var0, var1, var5 + 27L);
            }

            if (var7) {
               var2.held.sent(var3, System.nanoTime());
            }

            var2.sent.put(var3, var5);
            return true;
         } else {
            return false;
         }
      }
   }

   public static void saved(Object var0, int var1, int var2) {
      if (waitingLevels != 0 && var0 instanceof ServerLevel var3) {
         MinecraftServer var4 = var3.getServer();
         if (var4.isRunning()) {
            long var5 = System.nanoTime();
            var4.execute(() -> {
               if (var4.isRunning() && var4.getLevel(var3.dimension()) == var3 && ModAttachments.has(var3, ModAttachments.DH_UPDATES)) {
                  DhUpdates var6 = ModAttachments.get(var3, ModAttachments.DH_UPDATES);
                  if (var6.listening) {
                     var6.acks.add(new long[]{ChunkPos.asLong(var1, var2), var5});
                  }
               }
            });
         }
      }
   }

   public static long[] takeHeldStats(ServerLevel var0) {
      return ModAttachments.get(var0, ModAttachments.DH_UPDATES).held.take();
   }

   public static void onLevelTick(LevelTickEvent.Post var0) {
      if (var0.getLevel() instanceof ServerLevel var2 && ModAttachments.has(var2, ModAttachments.DH_UPDATES)) {
         ModAttachments.get(var2, ModAttachments.DH_UPDATES).tick(var2);
      }
   }

   private void tick(ServerLevel var1) {
      long var2 = var1.getGameTime();
      this.unloaded
         .long2ObjectEntrySet()
         .removeIf(var1x -> ((DhUpdates.SavedRead)var1x.getValue()).future.isDone() && !this.due.containsKey(var1x.getLongKey()));
      if (this.held.waiting() > 0) {
         long[] var4;
         while ((var4 = this.acks.poll()) != null) {
            this.held.ack(var4[0], var4[1]);
         }

         this.held.expire(System.nanoTime());
         if (this.held.waiting() == 0) {
            this.setListening(false);
         }
      }

      if (!this.due.isEmpty() || !this.offered.isEmpty()) {
         int var18 = Math.min(20, VoxyLods.room(var1));
         int var5 = 0;

         for (int var6 = this.offered.size(); var18 > 0 && var5 < var6; var5++) {
            ChunkAccess var7 = this.offered.poll();
            long var8 = var7.getPos().toLong();
            if (this.sent.containsKey(var8) && var2 - this.sent.get(var8) < 40L) {
               this.offered.add(var7);
            } else {
               if (this.offeredCount.addTo(var8, -1) <= 1) {
                  this.offeredCount.remove(var8);
               }

               this.sink.overwrite(var1, var7);
               this.sent.put(var8, var2);
               var18--;
            }
         }

         this.sent.long2LongEntrySet().removeIf(var2x -> var2 - var2x.getLongValue() >= 40L);
         DhUpdates.Pending var19 = new DhUpdates.Pending();
         LongArrayList var20 = new LongArrayList();
         ObjectBidirectionalIterator var21 = this.due.long2LongEntrySet().fastIterator();
         int var9 = 0;

         while (var18 > 0 && var9 < 256 && var21.hasNext()) {
            Entry var10 = (Entry)var21.next();
            var9++;
            long var11 = var10.getLongKey();
            long var13 = Math.max(var10.getLongValue(), this.sent.containsKey(var11) ? this.sent.get(var11) + 40L : Long.MIN_VALUE);
            if (var13 > var2) {
               var10.setValue(var13);
               var20.add(var11);
            } else {
               Object var15 = Terrain.inMemory(var1, var11);
               if (var15 == null) {
                  DhUpdates.SavedRead var16 = (DhUpdates.SavedRead)this.unloaded.get(var11);
                  if (var16 == null) {
                     if (this.unloaded.size() < 4) {
                        this.unloaded.put(var11, new DhUpdates.SavedRead(FarLods.savedCopy(var1, var11)));
                     }
                  } else if (var16.future.isDone()) {
                     this.unloaded.remove(var11);
                     if (var16.obsolete) {
                        var20.add(var11);
                        continue;
                     }

                     if (var16.future.isCompletedExceptionally()) {
                        var10.setValue(var2 + 20L);
                     } else {
                        var15 = var16.future.getNow(null);
                        if (var15 == null) {
                           var21.remove();
                           this.later.remove(var11);
                           continue;
                        }
                     }
                  }

                  if (var15 == null) {
                     var20.add(var11);
                     continue;
                  }
               }

               var21.remove();
               if (this.later.containsKey(var11)) {
                  long var24 = this.later.remove(var11);
                  if (var24 > var2) {
                     var19.add(var11, var24);
                  }
               }

               this.sink.overwrite(var1, (ChunkAccess)var15);
               this.sent.put(var11, var2);
               this.sentTotal++;
               var18--;
            }
         }

         this.scannedMax = Math.max(this.scannedMax, var9);
         if (var21.hasNext()) {
            for (int var22 = 0; var22 < var20.size(); var22++) {
               this.due.getAndMoveToLast(var20.getLong(var22));
            }
         }

         for (int var23 = 0; var23 < var19.keys.size(); var23++) {
            this.due.put(var19.keys.getLong(var23), var19.ats.getLong(var23));
         }
      }
   }

   public static long[] stats(ServerLevel var0) {
      DhUpdates var1 = ModAttachments.get(var0, ModAttachments.DH_UPDATES);
      return new long[]{var1.due.size(), var1.offered.size(), var1.sentTotal, var1.offeredTotal - var1.offered.size(), var1.scannedMax};
   }

   private static final class Pending {
      final LongArrayList keys = new LongArrayList();
      final LongArrayList ats = new LongArrayList();

      void add(long var1, long var3) {
         this.keys.add(var1);
         this.ats.add(var3);
      }
   }

   static final class SavedRead {
      final CompletableFuture<ChunkAccess> future;
      boolean obsolete;

      SavedRead(CompletableFuture<ChunkAccess> var1) {
         this.future = var1;
      }
   }

   public interface Sink {
      void overwrite(ServerLevel var1, ChunkAccess var2);
   }
}
