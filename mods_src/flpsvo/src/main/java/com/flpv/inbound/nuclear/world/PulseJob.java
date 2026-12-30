package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.NuclearWarhead;
import com.flpv.inbound.nuclear.radiation.FlashEyes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

final class PulseJob {
   private final Detonation d;
   @Nullable
   private final UUID owner;
   @Nullable
   private List<LivingEntity> targets;
   private int next;
   private int touched;
   private long nanos;
   private final long startTick;

   PulseJob(ServerLevel var1, Detonation var2, @Nullable UUID var3) {
      this.d = var2;
      this.owner = var3;
      this.startTick = var1.getGameTime();
   }

   Detonation detonation() {
      return this.d;
   }

   boolean listed() {
      return this.targets != null;
   }

   private static List<LivingEntity> inRange(ServerLevel var0, Detonation var1) {
      double var2 = NuclearWarhead.exposureRange(var1);
      double var4 = FlashEyes.reach(var1);
      ArrayList var6 = new ArrayList(
         var0.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(var1.burst(), var2 * 2.0, var2 * 2.0, var2 * 2.0), var3 -> var3.distanceToSqr(var1.burst()) <= var2 * var2)
      );

      for (ServerPlayer var8 : var0.players()) {
         double var9 = var8.distanceToSqr(var1.burst());
         if (var9 > var2 * var2 && var9 <= var4 * var4) {
            var6.add(var8);
         }
      }

      var6.sort(Comparator.<Entity, Boolean>comparing(var0x -> !(var0x instanceof Player)).thenComparingDouble(var1x -> var1x.distanceToSqr(var1.burst())));
      return var6;
   }

   boolean work(ServerLevel var1, WorkClock var2) {
      Player var5 = this.owner == null ? null : var1.getPlayerByUUID(this.owner);

      while ((this.targets == null || this.next < this.targets.size()) && var2.canStart()) {
         long var3 = var2.begin();
         if (this.targets == null) {
            this.targets = inRange(var1, this.d);
         } else if (NuclearWarhead.expose(var1, this.d, this.targets.get(this.next++), var5)) {
            this.touched++;
         }

         this.nanos = this.nanos + var2.end(var3);
      }

      if (this.targets != null && this.next >= this.targets.size()) {
         Inbound.LOG
            .info(
               "Nuclear detonation #{}: light and radiation — {} of {} entities in {} ticks, {} ms",
               new Object[]{this.d.id(), this.touched, this.targets.size(), var1.getGameTime() - this.startTick + 1L, this.nanos / 1000000L}
            );
         return true;
      } else {
         return false;
      }
   }
}
