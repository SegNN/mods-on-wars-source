package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.NuclearEvents;
import com.flpv.inbound.nuclear.NuclearWarhead;
import com.flpv.inbound.registry.ModAttachments;
import it.unimi.dsi.fastutil.ints.Int2DoubleOpenHashMap;
import java.util.ArrayDeque;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

final class LateExposure {
   private static final int LOG_PERIOD = 200;
   private final ArrayDeque<LivingEntity> unsorted = new ArrayDeque<>();
   private final ArrayDeque<LateExposure.Due> queue = new ArrayDeque<>();
   private final Int2DoubleOpenHashMap pulseRange = new Int2DoubleOpenHashMap();
   private int exposed;
   private int struck;
   private long lastLog = -4611686018427387904L;

   void joined(ServerLevel var1, LivingEntity var2, boolean var3, List<PulseJob> var4) {
      if (!(var2 instanceof Player)) {
         NuclearEvents var5 = NuclearEvents.get(var1);
         if (var5.lastId() >= var5.lateFrom()) {
            if (!var3) {
               NukeSeen var6 = ModAttachments.existing(var2, ModAttachments.NUKE_SEEN).orElse(NukeSeen.NONE);
               NukeSeen var7 = var6.withBorn(var1.getGameTime());
               if (!var5.detonations().isEmpty()) {
                  var7 = var7.withFallout(var1.getGameTime());
               }

               if (var7 != var6) {
                  ModAttachments.set(var2, ModAttachments.NUKE_SEEN, var7);
               }
            } else if (this.unsorted.isEmpty() && this.warm(var5)) {
               this.sort(var1, var5, var2, var4);
            } else {
               this.unsorted.add(var2);
            }
         }
      }
   }

   private boolean warm(NuclearEvents var1) {
      for (Detonation var3 : all(var1)) {
         if (var3.id() >= var1.lateFrom() && !this.pulseRange.containsKey(var3.id())) {
            return false;
         }
      }

      return true;
   }

   private static Iterable<Detonation> all(NuclearEvents var0) {
      return Stream.concat(var0.past().stream(), var0.detonations().stream())::iterator;
   }

   private void sort(ServerLevel var1, NuclearEvents var2, LivingEntity var3, List<PulseJob> var4) {
      NukeSeen var5 = ModAttachments.existing(var3, ModAttachments.NUKE_SEEN).orElse(NukeSeen.NONE);
      long var6 = var1.getGameTime();

      for (Detonation var9 : all(var2)) {
         if (var9.id() >= var2.lateFrom()) {
            boolean var10 = false;

            for (PulseJob var12 : var4) {
               var10 |= var12.detonation().id() == var9.id() && !var12.listed();
            }

            double var15 = var3.position().distanceTo(var9.burst());
            boolean var13 = !var5.pulsed(var9.id()) && !var5.bornAfter(var9.gameTime()) && !var10 && var15 <= this.pulseRange.get(var9.id());
            boolean var14 = !var5.blasted(var9.id())
               && var15 <= var9.blastReach()
               && var15 < var9.frontRadius(var6 - var9.gameTime())
               && !var5.bornAfter(var9.gameTime() + var9.arrivalTicks(var15));
            if (var13 || var14) {
               this.queue.add(new LateExposure.Due(var3, var9, var13, var14));
            }
         }
      }
   }

   boolean busy() {
      return !this.queue.isEmpty() || !this.unsorted.isEmpty();
   }

   void work(ServerLevel var1, WorkClock var2, List<PulseJob> var3) {
      NuclearEvents var4 = NuclearEvents.get(var1);

      for (Detonation var6 : all(var4)) {
         if (!var2.canStart()) {
            return;
         }

         if (var6.id() >= var4.lateFrom() && !this.pulseRange.containsKey(var6.id())) {
            long var7 = var2.begin();
            this.pulseRange.put(var6.id(), NuclearWarhead.exposureRange(var6));
            var6.blastReach();
            var6.frontRadius(0.0);
            var2.end(var7);
         }
      }

      while (!this.unsorted.isEmpty() && var2.canStart()) {
         long var11 = var2.begin();
         LivingEntity var13 = this.unsorted.removeFirst();
         if (var13.isAlive() && var13.level() == var1) {
            this.sort(var1, var4, var13, var3);
         }

         var2.end(var11);
      }

      while (!this.queue.isEmpty() && var2.canStart()) {
         LateExposure.Due var14 = this.queue.removeFirst();
         LivingEntity var8 = var14.e();
         if (var8.isAlive() && var8.level() == var1) {
            long var9 = var2.begin();
            if (var14.pulse() && NuclearWarhead.expose(var1, var14.d(), var8, (Entity)null, true)) {
               this.exposed++;
            }

            if (var14.blast() && var8.isAlive() && !ModAttachments.get(var8, ModAttachments.NUKE_SEEN).blasted(var14.d().id())) {
               ModAttachments.set(var8, ModAttachments.NUKE_SEEN, ModAttachments.get(var8, ModAttachments.NUKE_SEEN).withBlast(var14.d().id()));
               if (BlastBody.late(var1, var14.d(), var8, (Entity)null)) {
                  this.struck++;
               }
            }

            var2.end(var9);
         }
      }

      long var12 = var1.getGameTime();
      if (this.queue.isEmpty() && this.exposed + this.struck > 0 && var12 - this.lastLog >= 200L) {
         Inbound.LOG.info("Nuclear: bodies loaded after the detonation — light and radiation {}, wave {}", this.exposed, this.struck);
         this.exposed = this.struck = 0;
         this.lastLog = var12;
      }
   }

   void clear() {
      this.queue.clear();
      this.unsorted.clear();
      this.pulseRange.clear();
   }

   private record Due(LivingEntity e, Detonation d, boolean pulse, boolean blast) {
   }
}
