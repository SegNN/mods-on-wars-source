package com.flpv.ivf;

import com.flpv.compat.MtsVehicleSpawnCompat;
import com.flpv.data.FLPVTeam;
import com.flpv.hangar.FLPVHangarLogic;
import com.flpv.keys.FLPVVehicleKeys;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeams;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

public final class IvfSpawn {
   private IvfSpawn() {
   }

   public static MtsVehicleSpawnCompat.SpawnResult spawn(ServerPlayer var0, String var1, double var2, double var4, double var6, float var8) {
      if (var0 == null || !IvfFleet.available()) {
         return new MtsVehicleSpawnCompat.SpawnResult(false, "Мод IVF не загружен.", false);
      } else if (var1 != null && IvfFleet.hasModel(var1)) {
         ServerLevel var9 = var0.serverLevel();
         String var10 = FLPVHangarLogic.padProblem(var9, var0, var2, var4, var6, IvfFleet.size(var1), var8);
         if (var10 != null) {
            return new MtsVehicleSpawnCompat.SpawnResult(false, var10, true);
         } else {
            double var11 = Math.max(var4, groundOf(var9, var2, var4, var6) + 1.35);
            Entity var13 = IvfFleet.spawn(var9, var1, null, null, var2, var11, var6, var8, null);

            for (int var14 = 1; var14 <= 6 && var13 == null; var14++) {
               var13 = IvfFleet.spawn(var9, var1, null, null, var2, var11 + var14, var6, var8, null);
            }

            if (var13 == null) {
               String var16 = FLPVHangarLogic.spawnFailure(var9, var2, var11, var6);
               return new MtsVehicleSpawnCompat.SpawnResult(
                  false,
                  "Зона вызова занята: "
                     + (
                        var16.isEmpty()
                           ? "IVF не смог поставить " + var1 + " (" + String.format(Locale.ROOT, "%.1f %.1f %.1f", var2, var11, var6) + ")."
                           : var16
                     ),
                  true
               );
            } else {
               FLPVHangarLogic.shoveOut(var9, var13, IvfFleet.size(var1));
               IvfFleet.resupply(var13);
               FLPVTeam var15 = FLPVTeams.teamOf(var0);
               if (var15.isPlayable()) {
                  FLPVServerEvents.VEHICLE_TEAMS.put(var13.getUUID(), var15);
               }

               FLPVVehicleKeys.calledOut(var13, var0, var15, "factory", null, "");
               return new MtsVehicleSpawnCompat.SpawnResult(true, "Техника вызвана.", false);
            }
         }
      } else {
         return new MtsVehicleSpawnCompat.SpawnResult(false, "IVF не знает такую технику: " + var1, false);
      }
   }

   private static double groundOf(ServerLevel var0, double var1, double var3, double var5) {
      int var7 = (int)Math.floor(var1);
      int var8 = (int)Math.floor(var5);
      int var9 = (int)Math.floor(var3 + 0.5);

      for (int var10 = var9; var10 >= var9 - 2; var10--) {
         BlockPos var11 = new BlockPos(var7, var10, var8);
         BlockState var12 = var0.getBlockState(var11);
         if (!var12.isAir() && !var12.liquid() && !var12.getCollisionShape(var0, var11).isEmpty()) {
            return var10;
         }
      }

      return var3 - 1.0;
   }
}
