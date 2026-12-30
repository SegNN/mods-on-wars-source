package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.DhUpdates;
import com.flpv.inbound.grid.ChunkLights;
import com.flpv.inbound.grid.PowerGrid;
import com.flpv.inbound.nuclear.Detonation;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.jetbrains.annotations.Nullable;

final class FrontLods {
   static final int READS = 16;
   static final int PER_TICK = 8;
   static final long READ_BYTES = 98304L;
   static final long SEND_NANOS = 2000000L;
   static final int NONE = 0;
   static final int OURS = 1;
   static final int AFTER_FRONT = 2;
   private static final byte BUILDING = 1;
   private static final byte READY = 2;
   private static final byte SENT = 3;
   private static final byte NOTHING = 4;
   private static final int[] NO_LAMPS = new int[0];
   private final int strike;
   private final LongArrayList candidates = new LongArrayList();
   private int next;
   private final Long2ObjectOpenHashMap<FrontLods.Copy> copies = new Long2ObjectOpenHashMap();
   private final ConcurrentLinkedQueue<FrontLods.Built> built = new ConcurrentLinkedQueue<>();
   private final FrontSchedule schedule = new FrontSchedule();
   private int reading;
   private long readyBytes;
   private final ArrayDeque<long[]> inDh = new ArrayDeque<>();
   private long dhBytes;
   @Nullable
   private DiskShots.Format format;
   @Nullable
   private Detonation d;
   private long made;
   private long sent;
   private long late;
   private long offsetSum;
   private long offsetMin = Long.MAX_VALUE;
   private long offsetMax = Long.MIN_VALUE;
   private long loaded;
   private long evicted;
   private long abandoned;
   private long failed;
   private long unchanged;
   private boolean announced;
   private boolean counting;
   private boolean reported;

   FrontLods(int var1) {
      this.strike = var1;
   }

   void offer(long var1) {
      this.candidates.add(var1);
   }

   long bytes() {
      return this.readyBytes + this.dhBytes + this.reading * 98304L;
   }

   void tick(ServerLevel var1, Long2ObjectOpenHashMap<RuinPlan> var2, long var3, boolean var5, long var6) {
      this.harvest(var1);
      if (!DhUpdates.enabled(var1)) {
         this.clear(var1);
      } else {
         long var8 = System.nanoTime();

         long[] var10;
         while ((var10 = this.inDh.peek()) != null && var8 - var10[0] >= 15000000000L) {
            this.dhBytes = this.dhBytes - var10[1];
            this.inDh.poll();
         }

         this.fit(var1, var3);
         if (var5) {
            this.start(var1, var2, var3, var6);
         }

         if (this.d != null) {
            this.release(var1, var6);
         }
      }
   }

   private void harvest(ServerLevel var1) {
      FrontLods.Built var2;
      while ((var2 = this.built.poll()) != null) {
         this.reading--;
         FrontLods.Copy var3 = (FrontLods.Copy)this.copies.get(var2.chunk);
         if (var3 != null && var3.state == 1) {
            if (var2.copy == null) {
               this.copies.remove(var2.chunk);
               this.failed++;
               if (var3.lights) {
                  FarLods.request(var1, var2.chunk, false);
               }
            } else {
               this.made++;
               if (!var2.ruined && var2.lamps.length == 0) {
                  var3.state = 4;
                  this.unchanged++;
               } else {
                  var3.state = 2;
                  var3.chunk = var2.copy;
                  var3.lamps = var2.lamps;
                  var3.ruined = var2.ruined;
                  var3.bytes = var2.bytes;
                  this.readyBytes = this.readyBytes + var2.bytes;
                  if (this.d != null) {
                     this.schedule.add(var2.chunk, this.sendAt(var2.chunk));
                  }
               }
            }
         }
      }
   }

   private void fit(ServerLevel var1, long var2) {
      for (int var4 = this.candidates.size() - 1; var4 >= 0 && this.bytes() > var2 && this.readyBytes > 0L; var4--) {
         long var5 = this.candidates.getLong(var4);
         FrontLods.Copy var7 = (FrontLods.Copy)this.copies.get(var5);
         if (var7 != null && var7.state == 2 && var7.index == var4) {
            this.drop(var5, var7);
            giveBack(var1, var5, var7);
            this.evicted++;
         }
      }
   }

   private void start(ServerLevel var1, Long2ObjectOpenHashMap<RuinPlan> var2, long var3, long var5) {
      boolean var7 = false;
      int var8 = 0;

      while (this.next < this.candidates.size() && var8 < 8 && this.reading < 16 && this.bytes() + 98304L <= var3) {
         if (!RuinWorkers.admit(RuinWorkers.Priority.FAR) || this.d != null && RuinWorkers.inFlight() >= RuinWorkers.capacity() / 2) {
            return;
         }

         int var9 = this.next++;
         long var10 = this.candidates.getLong(var9);
         RuinPlan var12 = (RuinPlan)var2.get(var10);
         if (var12 != null
            && !this.copies.containsKey(var10)
            && !FarLods.inWorld(var1, var10)
            && FarLods.nearPlayer(var1, var10)
            && (this.d == null || ScarQueue.due(this.d, new ChunkPos(var10)) - var5 > 27L)) {
            FrontLods.Copy var13 = new FrontLods.Copy(var9);
            if (this.d != null) {
               var13.due = ScarQueue.due(this.d, new ChunkPos(var10));
            }

            this.copies.put(var10, var13);
            this.reading++;
            var8++;
            if (this.format == null) {
               this.format = DiskShots.Format.of(var1);
            }

            DiskShots.Format var14 = this.format;
            DiskShots.readSections(var14, new ChunkPos(var10))
               .thenApply(var3x -> build(var14, var3x, var12, var7))
               .exceptionally(var2x -> new FrontLods.Built(var10, (ProtoChunk)null, false, NO_LAMPS, 0L))
               .thenAccept(this.built::add);
         }
      }
   }

   private static FrontLods.Built build(DiskShots.Format var0, DiskShots.Sections var1, RuinPlan var2, boolean var3) {
      FarLods.Built var4 = FarLods.build(var0, var1, var2, var3, false, false);
      if (var4.copy() == null) {
         return new FrontLods.Built(var4.chunk(), (ProtoChunk)null, false, NO_LAMPS, 0L);
      } else {
         LevelChunkSection[] var5 = var4.copy().getSections();
         int[] var6 = ChunkLights.litLamps(var5);
         return new FrontLods.Built(var4.chunk(), var4.copy(), var4.ruined(), var6, bytes(var5) + 4L * var6.length);
      }
   }

   private static long bytes(LevelChunkSection[] var0) {
      long var1 = 1024L;

      for (LevelChunkSection var6 : var0) {
         if (var6 != null) {
            var1 += 64 + var6.getStates().getSerializedSize() + var6.getBiomes().getSerializedSize();
         }
      }

      return var1;
   }

   void handOff(Detonation var1) {
      this.d = var1;
      int var2 = 0;
      int var3 = 0;

      for (int var4 = 0; var4 < this.next; var4++) {
         long var5 = this.candidates.getLong(var4);
         FrontLods.Copy var7 = (FrontLods.Copy)this.copies.get(var5);
         if (var7 != null && var7.index == var4) {
            var7.due = ScarQueue.due(var1, new ChunkPos(var5));
            if (var7.state == 2) {
               this.schedule.add(var5, this.sendAt(var5));
               var2++;
            } else if (var7.state == 1) {
               var3++;
            }
         }
      }

      this.announced = this.next > 0 || !this.candidates.isEmpty();
      if (this.announced) {
         Inbound.LOG
            .info(
               "Detonation #{}: heavy zone LODs held for the wave front — {} ready ({} MB), {} reading, {} more queued; sent {} ticks before the front reaches their Distant Horizons section",
               new Object[]{var1.id(), var2, this.readyBytes >> 20, var3, this.candidates.size() - this.next, 27}
            );
      }
   }

   private long sendAt(long var1) {
      long var3 = FrontSchedule.section(var1);
      double var5 = FrontSchedule.middle((int)var3) - this.d.burst().x;
      double var7 = FrontSchedule.middle((int)(var3 >>> 32)) - this.d.burst().z;
      double var9 = this.d.burst().y - this.d.groundY();
      long var11 = this.d.gameTime() + (long)this.d.arrivalTicks(Math.sqrt(var5 * var5 + var9 * var9 + var7 * var7));
      return Math.max(this.d.gameTime(), var11 - 27L);
   }

   private void release(ServerLevel var1, long var2) {
      long var4 = System.nanoTime() + 2000000L;

      LongArrayList var6;
      for (boolean var7 = true; (var6 = this.schedule.head(var2)) != null; var7 = false) {
         if (!var7 && System.nanoTime() >= var4 || var6.size() > DhUpdates.heldRoom(var1)) {
            return;
         }

         long[] var8 = var6.toLongArray();
         this.schedule.pop();

         for (long var12 : var8) {
            this.send(var1, var12, var2);
         }
      }
   }

   private void send(ServerLevel var1, long var2, long var4) {
      FrontLods.Copy var6 = (FrontLods.Copy)this.copies.get(var2);
      if (var6 != null && var6.state == 2) {
         if (FarLods.inWorld(var1, var2)) {
            this.drop(var2, var6);
            this.loaded++;
         } else {
            boolean var7 = PowerGrid.get(var1).dark(ChunkPos.getX(var2), ChunkPos.getZ(var2), Math.max(var4, var6.due));
            int var8 = var7 ? ChunkLights.darken(var6.chunk.getSections(), var6.lamps) : 0;
            if (!var6.ruined && var8 == 0 && !var6.lights) {
               this.readyBytes = this.readyBytes - var6.bytes;
               var6.chunk = null;
               var6.lit = var6.lamps.length > 0;
               var6.lamps = NO_LAMPS;
               var6.dark = var7;
               var6.state = (byte)(var6.lit ? 3 : 4);
               this.unchanged++;
            } else {
               if (!this.counting) {
                  DhUpdates.takeHeldStats(var1);
                  this.counting = true;
               }

               if (!DhUpdates.sendHeld(var1, var6.chunk)) {
                  this.schedule.add(var2, var4 + 1L);
               } else {
                  this.readyBytes = this.readyBytes - var6.bytes;
                  this.dhBytes = this.dhBytes + var6.bytes;
                  this.inDh.add(new long[]{System.nanoTime(), var6.bytes});
                  var6.chunk = null;
                  var6.lit = var6.lamps.length > 0;
                  var6.lamps = NO_LAMPS;
                  var6.state = 3;
                  var6.dark = var7;
                  this.sent++;
                  long var9 = var4 - var6.due;
                  if (var9 > -27L) {
                     this.late++;
                  }

                  this.offsetSum += var9;
                  this.offsetMin = Math.min(this.offsetMin, var9);
                  this.offsetMax = Math.max(this.offsetMax, var9);
               }
            }
         }
      }
   }

   private void drop(long var1, FrontLods.Copy var3) {
      this.copies.remove(var1);
      this.readyBytes = this.readyBytes - var3.bytes;
      this.schedule.remove(var1);
   }

   private static void giveBack(ServerLevel var0, long var1, FrontLods.Copy var3) {
      if (var3.ruins) {
         FarLods.request(var0, var1, true);
      }

      if (var3.lights) {
         FarLods.request(var0, var1, false);
      }
   }

   int claim(ServerLevel var1, long var2, boolean var4, long var5) {
      FrontLods.Copy var7 = (FrontLods.Copy)this.copies.get(var2);
      if (var7 == null) {
         return 0;
      } else {
         switch (var7.state) {
            case 1:
               if (!var4) {
                  this.copies.remove(var2);
                  this.abandoned++;
                  return 0;
               }

               var7.lights = true;
               return 1;
            case 2:
               if (var4) {
                  var7.lights = true;
               } else {
                  var7.ruins = true;
               }

               return 1;
            case 3:
               if (var4 && var7.lit) {
                  boolean var8 = PowerGrid.get(var1).dark(ChunkPos.getX(var2), ChunkPos.getZ(var2), Math.max(var5, var7.due));
                  if (var8 == var7.dark) {
                     return 1;
                  }

                  return var5 < var7.due ? 2 : 0;
               }

               return 1;
            default:
               return 1;
         }
      }
   }

   void loaded(long var1) {
      FrontLods.Copy var3 = (FrontLods.Copy)this.copies.get(var1);
      if (var3 != null) {
         if (var3.state == 2) {
            this.drop(var1, var3);
         } else {
            this.copies.remove(var1);
         }

         if (var3.state == 2 || var3.state == 1) {
            this.loaded++;
         }
      }
   }

   void clear(ServerLevel var1) {
      if (this.d != null && !this.reported && (this.announced || this.next > 0)) {
         this.report(var1);
      }

      LongArrayList var2 = new LongArrayList();
      ArrayList var3 = new ArrayList();
      ObjectIterator var4 = this.copies.long2ObjectEntrySet().iterator();

      while (var4.hasNext()) {
         Entry var5 = (Entry)var4.next();
         FrontLods.Copy var6 = (FrontLods.Copy)var5.getValue();
         if ((var6.state == 2 || var6.state == 1) && (var6.ruins || var6.lights)) {
            var2.add(var5.getLongKey());
            var3.add(var6);
         }
      }

      this.copies.clear();
      this.schedule.clear();
      this.candidates.clear();
      this.next = 0;
      this.readyBytes = 0L;

      for (int var7 = 0; var7 < var2.size(); var7++) {
         giveBack(var1, var2.getLong(var7), (FrontLods.Copy)var3.get(var7));
      }
   }

   private void report(ServerLevel var1) {
      this.reported = true;
      long[] var2 = this.counting ? DhUpdates.takeHeldStats(var1) : new long[6];
      Inbound.LOG
         .info(
            "Detonation #{} (strike #{}): heavy zone LODs at the wave front — built {}, sent {} ({} less than {} ticks before the front; send minus front arrival min {} avg {} max {} ticks); not sent: loaded {}, over memory {}, front came first {}, unread or stale plan {}, nothing to show {}; Distant Horizons saved {} of {} held after avg {} ms (max {}), unconfirmed {}, still waiting {}",
            new Object[]{
               this.d.id(),
               this.strike,
               this.made,
               this.sent,
               this.late,
               27,
               this.sent == 0L ? 0L : this.offsetMin,
               this.sent == 0L ? 0L : this.offsetSum / this.sent,
               this.sent == 0L ? 0L : this.offsetMax,
               this.loaded,
               this.evicted,
               this.abandoned,
               this.failed,
               this.unchanged,
               var2[1],
               var2[0],
               var2[3],
               var2[4],
               var2[2],
               var2[5]
            }
         );
   }

   long[] stats() {
      return new long[]{
         this.made,
         this.sent,
         this.late,
         this.sent == 0L ? 0L : this.offsetMin,
         this.sent == 0L ? 0L : this.offsetMax,
         this.loaded,
         this.evicted,
         this.abandoned,
         this.failed,
         this.unchanged,
         this.schedule.size(),
         this.bytes(),
         this.reading,
         this.candidates.size() - this.next
      };
   }

   private record Built(long chunk, @Nullable ProtoChunk copy, boolean ruined, int[] lamps, long bytes) {
   }

   private static final class Copy {
      final int index;
      byte state = 1;
      @Nullable
      ProtoChunk chunk;
      int[] lamps = FrontLods.NO_LAMPS;
      boolean ruined;
      boolean lights;
      boolean ruins;
      boolean lit;
      boolean dark;
      long bytes;
      long due;

      Copy(int var1) {
         this.index = var1;
      }
   }
}
