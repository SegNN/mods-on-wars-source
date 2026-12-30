package com.flpv.inbound.entity.flight;

import com.flpv.inbound.strike.ChunkTickets;
import com.flpv.inbound.util.Terrain;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

public final class ChunkHold {
   private final LongSet held = new LongOpenHashSet();

   public boolean isEmpty() {
      return this.held.isEmpty();
   }

   public void update(ServerLevel var1, UUID var2, Vec3 var3, Vec3 var4, double var5, boolean var7) {
      long var8 = ChunkPos.asLong(BlockPos.containing(var3));
      double var10 = Math.max(32.0, Math.min(64.0, var5 * 4.0));
      long var12 = var7 ? ChunkPos.asLong(BlockPos.containing(var3.add(var4.scale(var10)))) : var8;
      if (!this.held.contains(var8) || !this.held.contains(var12) || this.held.size() != (var8 == var12 ? 1 : 2)) {
         LongOpenHashSet var14 = new LongOpenHashSet();
         if (Terrain.ready(var1, ChunkPos.getX(var8), ChunkPos.getZ(var8))) {
            var14.add(var8);
         }

         if (var7) {
            var14.add(var12);
         }

         for (long var18 : this.held.toLongArray()) {
            if (!var14.contains(var18)) {
               ChunkTickets.hold(var1, var2, var18, false);
               this.held.remove(var18);
            }
         }

         LongIterator var20 = var14.iterator();

         while (var20.hasNext()) {
            long var21 = var20.next();
            if (this.held.add(var21)) {
               ChunkTickets.hold(var1, var2, var21, true);
            }
         }
      }
   }

   public void release(ServerLevel var1, UUID var2) {
      LongIterator var3 = this.held.iterator();

      while (var3.hasNext()) {
         long var4 = var3.next();
         ChunkTickets.hold(var1, var2, var4, false);
      }

      this.held.clear();
   }
}
