package com.flpv.inbound.strike;

import com.flpv.inbound.util.Terrain;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

public final class LaunchPlaces {
   private static final TicketType<UUID> TYPE = TicketType.<UUID>create("inbound_launch_place", Comparator.naturalOrder());
   static final int KEEP = 100;
   public static final int WAIT = 600;
   static final int DISTANCE = Mth.ceil(6.5625);

   private LaunchPlaces() {
   }

   public static boolean waits(ServerLevel var0, WeaponType var1, @Nullable LaunchOrigin var2) {
      return var2 != null && fromPad(var1) && !ready(var0, var2);
   }

   public static boolean fromPad(WeaponType var0) {
      return var0.spec().rack() != null;
   }

   public static boolean ready(ServerLevel var0, LaunchOrigin var1) {
      boolean var2;
      if (var1 instanceof LaunchOrigin.Fixed var3) {
         var2 = Terrain.ready(var0, var3.pos());
      } else {
         var2 = Terrain.readyAround(var0, var1.at(), 105.0);
      }

      return var2;
   }

   public static void hold(ServerLevel var0, LaunchOrigin var1, UUID var2) {
      AreaLoader var3 = StrikeWorld.get(var0).areas();
      AreaLoader.Area var4 = area(var1, var2);
      long var5 = var0.getGameTime() + 100L;
      if (var3.holds(var4)) {
         var3.renew(var4, var5);
      } else {
         var3.hold(var0, var4, var5);
      }
   }

   public static boolean holds(ServerLevel var0, LaunchOrigin var1, UUID var2) {
      return StrikeWorld.get(var0).areas().holds(area(var1, var2));
   }

   private static AreaLoader.Area area(LaunchOrigin var0, UUID var1) {
      return new AreaLoader.Area(TYPE, new ChunkPos(BlockPos.containing(var0.at())), DISTANCE, var1);
   }
}
