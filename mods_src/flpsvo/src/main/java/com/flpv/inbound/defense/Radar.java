package com.flpv.inbound.defense;

import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.target.Sides;
import com.flpv.inbound.util.LineOfSight;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class Radar {
   private Radar() {
   }

   public static boolean airborne(StrikeProjectile var0) {
      if (!var0.isRemoved() && var0.isActive()) {
         FlightPhase var1 = var0.flightPhase();
         return !var1.onLauncher() && var1 != FlightPhase.DRILL;
      } else {
         return false;
      }
   }

   public static List<Radar.Track> scan(ServerLevel var0, Vec3 var1, double var2, double var4, @Nullable UUID var6) {
      MinecraftServer var7 = var0.getServer();
      ArrayList var8 = new ArrayList();
      double var9 = var2 * var2;

      for (StrikeProjectile var12 : DefenseWorld.get(var0).projectiles(var0)) {
         if (airborne(var12)) {
            double var13 = var12.position().distanceToSqr(var1);
            if (!(var13 > var9)) {
               WeaponSpec.Signature var15 = var12.airframe().radar();
               double var16 = Math.sqrt(var13);
               if (!(var16 > var2 * var15.visibility()) && LineOfSight.clear(var0, var1, var12.position())) {
                  boolean var18 = !Sides.friendly(var7, var6, var12.ownerId());
                  boolean var19 = var18 && var15.intercept() && !var12.isVehicle() && var16 <= var4;
                  var8.add(new Radar.Track(var12, var16, var18, var19));
               }
            }
         }
      }

      var8.sort(Comparator.comparingDouble(Radar.Track::distance));
      return var8;
   }

   public record Track(StrikeProjectile projectile, double distance, boolean hostile, boolean engageable) {
      public UUID id() {
         return this.projectile.getUUID();
      }

      public Vec3 position() {
         return this.projectile.position();
      }
   }
}
