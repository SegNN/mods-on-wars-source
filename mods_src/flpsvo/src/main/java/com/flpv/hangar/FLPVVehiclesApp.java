package com.flpv.hangar;

import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVTeam;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfRules;
import com.flpv.network.FLPVPacketLimiter;
import com.flpv.server.FLPVTeams;
import com.flpv.vehicledmg.VehicleTeamGuard;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class FLPVVehiclesApp {
   public static final String APP = "veh";
   public static final int C_LIST = 1;
   public static final int C_SELL = 2;
   public static final int S_LIST = 1;
   public static final int S_RESULT = 2;
   public static final int F_GRAFFITI_BOUGHT = 1;
   public static final int F_GRAFFITI_DRAWN = 2;
   public static final int F_OWN_COLOUR = 4;
   public static final int F_KITS = 8;

   private FLPVVehiclesApp() {
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         sendList(var0);
      }

      if (var1 == 2) {
         String var3 = var2.readUtf(16);
         if (!FLPVPacketLimiter.allow(var0, "veh_sell", 1.0, 3.0)) {
            return;
         }

         String var4 = FLPVHangarLogic.sell(var0, var3);
         FLPVApps.send(var0, "veh", 2, var1x -> {
            var1x.writeBoolean(var4 == null);
            var1x.writeUtf(var4 == null ? "ТЕХНИКА ПРОДАНА" : var4, 200);
         });
         sendList(var0);
      }
   }

   public static void sendList(ServerPlayer var0) {
      List<FLPVHangarStore.Vehicle> var1 = FLPVHangarStore.personal(var0.getUUID());
      long var2 = FLPVHangarStore.now();
      FLPVApps.send(var0, "veh", 1, var4 -> {
         var4.writeVarInt(var1.size());

         for (FLPVHangarStore.Vehicle var6 : var1) {
            var4.writeUtf(var6.id, 16);
            var4.writeUtf(IvfRules.isIvfRegistry(var6.registry) ? IvfRules.itemId(var6.sub) : var6.registry, 80);
            var4.writeUtf(var6.name == null ? "" : var6.name, 60);
            int var7 = "OUT".equals(var6.status) ? 1 : ("DESTROYED".equals(var6.status) ? 2 : 0);
            var4.writeByte(var7);
            var4.writeLong(var7 == 2 ? Math.max(0L, var6.respawnAt - var2) : 0L);
            double var8 = var6.outX;
            double var10 = var6.outY;
            double var12 = var6.outZ;
            String var14 = var6.outDim == null ? "" : var6.outDim;
            if (var7 == 1 && !var6.outEntity.isEmpty()) {
               ServerLevel var15 = FLPVHangar.levelOf(var0.server, var14);
               FLPVHangarVehicles.Live var16 = var15 == null ? null : FLPVHangarVehicles.find(var15, var6.outEntity);
               if (var16 != null) {
                  Vec3 var17 = FLPVHangarVehicles.position(var16);
                  var8 = var17.x;
                  var10 = var17.y;
                  var12 = var17.z;
               }
            }

            var4.writeBoolean(var7 != 0 && !var14.isEmpty());
            var4.writeUtf(var14, 80);
            var4.writeDouble(var8);
            var4.writeDouble(var10);
            var4.writeDouble(var12);
            var4.writeBoolean(var6.graffiti != null && !var6.graffiti.isEmpty());
         }

         for (FLPVHangarStore.Vehicle var20 : var1) {
            var20.fix();
            var4.writeByte(customFlags(var20));
            var4.writeVarInt(var20.kitsActive.size());
         }

         FLPVTeam var19 = FLPVTeams.teamOf(var0);

         for (FLPVHangarStore.Vehicle var24 : var1) {
            long[] var27 = var19.isPlayable() ? FLPVHangarLogic.sellPrice(var19, var24) : null;
            var4.writeLong(var27 == null ? -1L : var27[0]);
            var4.writeLong(var27 == null ? -1L : var27[1]);
         }

         for (FLPVHangarStore.Vehicle var25 : var1) {
            var4.writeByte(occupancy(var0, var25));
         }

         for (FLPVHangarStore.Vehicle var26 : var1) {
            var4.writeLong(var26.temporary() ? Math.max(1L, var26.expiresAt - var2) : 0L);
         }
      });
   }

   static int occupancy(ServerPlayer var0, FLPVHangarStore.Vehicle var1) {
      if ("OUT".equals(var1.status) && var1.outEntity != null && !var1.outEntity.isEmpty()) {
         try {
            ServerLevel var2 = FLPVHangar.levelOf(var0.server, var1.outDim == null ? "" : var1.outDim);
            FLPVHangarVehicles.Live var3 = var2 == null ? null : FLPVHangarVehicles.find(var2, var1.outEntity);
            if (var3 == null) {
               return 0;
            } else {
               List<ServerPlayer> var4 = var3.ivf() ? IvfFleet.crewOf(var3.entity()) : VehicleTeamGuard.crewOf(FLPVHangarVehicles.ivOf(var3));
               FLPVTeam var5 = FLPVTeams.teamOf(var0);
               byte var6 = 0;

               for (ServerPlayer var8 : var4) {
                  FLPVTeam var9 = FLPVTeams.teamOf(var8);
                  if (var9.isPlayable() && var5.isPlayable() && var9 != var5) {
                     return 2;
                  }

                  var6 = 1;
               }

               return var6;
            }
         } catch (Throwable var10) {
            return 0;
         }
      } else {
         return 0;
      }
   }

   public static int customFlags(FLPVHangarStore.Vehicle var0) {
      byte var1 = 0;
      if (var0.graffitiUnlocked) {
         var1 |= 1;
      }

      if (var0.graffiti != null && !var0.graffiti.isEmpty()) {
         var1 |= 2;
      }

      if (ownColour(var0)) {
         var1 |= 4;
      }

      if (var0.kitsActive != null && !var0.kitsActive.isEmpty()) {
         var1 |= 8;
      }

      return var1;
   }

   private static boolean ownColour(FLPVHangarStore.Vehicle var0) {
      try {
         String var1 = FLPVHangarLogic.currentSkin(var0);
         if (var1 != null && !var1.isEmpty() && var0.subsOwned != null && var0.subsOwned.contains(var1)) {
            List var2 = FLPVHangarCustom.skins(var0.registry, var0.sub);
            return var2.isEmpty() || !((FLPVHangarCustom.Skin)var2.get(0)).sub().equals(var1);
         } else {
            return false;
         }
      } catch (Throwable var3) {
         return false;
      }
   }
}
