package com.flpv.inbound.entity.flight;

import com.flpv.inbound.guidance.Route;
import com.flpv.inbound.strike.FlightTickets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class TargetAreaHold {
   @Nullable
   private ChunkPos area;
   private int size;
   private boolean ticking;
   private List<ChunkPos> approach = List.of();

   public boolean isEmpty() {
      return this.area == null && this.approach.isEmpty();
   }

   public void hold(ServerLevel var1, UUID var2, Vec3 var3, Vec3 var4, double var5, int var7, boolean var8, double var9, @Nullable Route var11, int var12) {
      if (this.area != null && this.area.getChessboardDistance(new ChunkPos(BlockPos.containing(var4))) >= 2) {
         this.release(var1, var2);
      }

      boolean var13 = false;
      if (this.area == null && var3.distanceTo(var4) <= var5) {
         this.area = new ChunkPos(BlockPos.containing(var4));
         this.size = var7;
         this.ticking = var8;
         FlightTickets.hold(var1, this.area, var7, var2, this.ticking, true);
         var13 = true;
      } else if (this.area != null && var8 && !this.ticking) {
         FlightTickets.hold(var1, this.area, this.size, var2, true, true);
         FlightTickets.hold(var1, this.area, this.size, var2, false, false);
         this.ticking = true;
      }

      if (this.area != null && var9 > 0.0 && (var13 || var12 % 20 == 0)) {
         this.updateApproach(var1, var2, var3, var4, var9, var11);
      }
   }

   private void updateApproach(ServerLevel var1, UUID var2, Vec3 var3, Vec3 var4, double var5, @Nullable Route var7) {
      if (!FlightTickets.watched(var1, var4, var5)) {
         FlightTickets.releaseApproach(var1, this.approach, var2);
         this.approach = List.of();
      } else if (this.approach.isEmpty()) {
         ArrayList var8 = new ArrayList();
         var8.add(var4);
         if (var7 != null) {
            List var9 = var7.points();

            for (int var10 = var9.size() - 1; var10 >= var7.index(); var10--) {
               var8.add((Vec3)var9.get(var10));
            }
         }

         var8.add(var3);
         List var11 = FlightTickets.approach(var8, var5);
         if (FlightTickets.holdApproach(var1, var11, var2)) {
            this.approach = var11;
         }
      }
   }

   public boolean ticking() {
      return this.area != null && this.ticking;
   }

   public void release(ServerLevel var1, UUID var2) {
      if (this.area != null) {
         FlightTickets.hold(var1, this.area, this.size, var2, this.ticking, false);
      }

      FlightTickets.releaseApproach(var1, this.approach, var2);
      this.area = null;
      this.approach = List.of();
   }
}
