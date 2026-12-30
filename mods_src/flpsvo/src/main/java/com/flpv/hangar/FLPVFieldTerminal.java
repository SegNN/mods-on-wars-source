package com.flpv.hangar;

import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVTeam;
import com.flpv.knock.FLPVKnockState;
import com.flpv.network.FLPVPacketLimiter;
import com.flpv.pbr.FLPVPbr;
import com.flpv.pvd.PvdOwner;
import com.flpv.server.FLPVSpawnZone;
import com.flpv.server.FLPVTeams;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class FLPVFieldTerminal {
   public static final String APP = "field";
   public static final int S_OPEN = 1;
   public static final int S_RESULT = 2;
   public static final int C_SPAWN = 1;
   public static final double RADIUS = 20.0;
   public static final double HEIGHT = 10.0;
   public static final double REACH = 8.0;

   private FLPVFieldTerminal() {
   }

   private static FLPVHangarSessions.Session session(ServerPlayer var0, FLPVTeam var1, double var2, double var4, double var6, float var8) {
      FLPVHangarSessions.Session var9 = new FLPVHangarSessions.Session(
         var0.getUUID(),
         var1,
         new FLPVHangar.Bay(),
         var0.level().dimension().location().toString(),
         var0.getX(),
         var0.getY(),
         var0.getZ(),
         var0.getYRot(),
         var0.getXRot(),
         var2,
         var4,
         var6,
         var8
      );
      var9.fieldSpot = true;
      if (FLPVHangar.usesPmc(var0.getUUID())) {
         var9.usePmc(var0.getUUID());
      }

      return var9;
   }

   private static List<FLPVHangarNet.Entry> cards(ServerPlayer var0, FLPVTeam var1) {
      FLPVHangarSessions.Session var2 = session(var0, var1, 0.0, 0.0, 0.0, 0.0F);
      ArrayList var3 = new ArrayList();

      for (String var7 : new String[]{"personal", "unit", "faction"}) {
         var2.mode = var7;

         for (FLPVHangarNet.Entry var9 : FLPVHangarNet.entries(var0, var2)) {
            if (var9.kind() != 3 && var3.size() < 80) {
               var3.add(var9);
            }
         }
      }

      return var3;
   }

   private static String refusal(ServerPlayer var0, FLPVTeam var1) {
      if (!var1.isPlayable()) {
         return "Сначала вступите в сторону.";
      } else if (var0.isPassenger()) {
         return "Сначала выйдите из техники.";
      } else {
         return var0.isAlive() && !FLPVKnockState.isKnocked(var0.getUUID()) ? null : "Вы ранены.";
      }
   }

   public static void open(ServerPlayer var0, BlockPos var1, Direction var2) {
      FLPVTeam var3 = FLPVTeams.teamOf(var0);
      String var4 = refusal(var0, var3);
      List<FLPVHangarNet.Entry> var5 = var4 == null ? cards(var0, var3) : List.of();
      if (var4 == null && var5.isEmpty()) {
         var4 = "У вас нет техники: купите её в ангаре на базе или завезите в ангар стороны.";
      }

      if (var4 != null) {
         var0.displayClientMessage(Component.literal("§c[Терминал] " + var4), true);
      } else {
         FLPVApps.send(var0, "field", 1, var3x -> {
            var3x.writeBlockPos(var1);
            var3x.writeFloat(var2.toYRot());
            var3x.writeFloat(20.0F);
            var3x.writeVarInt(var5.size());

            for (FLPVHangarNet.Entry var5x : var5) {
               double[] var6 = FLPVHangarVehicles.size(var5x.registry(), var5x.sub());
               var3x.writeUtf(var5x.ref(), 80);
               var3x.writeUtf(var5x.registry(), 80);
               var3x.writeUtf(var5x.sub(), 64);
               var3x.writeUtf(var5x.name() == null ? "" : var5x.name(), 60);
               var3x.writeByte(var5x.kind());
               var3x.writeVarLong(Math.max(0L, var5x.respawnLeftMs()));
               var3x.writeUtf(var5x.rankOk() ? "" : (var5x.minRank() == null ? "" : var5x.minRank()), 40);
               var3x.writeFloat((float)var6[0]);
               var3x.writeFloat((float)var6[1]);
               var3x.writeFloat((float)var6[2]);
               var3x.writeUtf(var5x.icon() == null ? "" : var5x.icon(), 120);
            }
         });
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         BlockPos var3 = var2.readBlockPos();
         String var4 = var2.readUtf(80);
         double var5 = var2.readDouble();
         double var7 = var2.readDouble();
         double var9 = var2.readDouble();
         float var11 = var2.readFloat();
         if (FLPVPacketLimiter.allow(var0, "fieldspawn", 2.0, 3.0)) {
            String var12 = spawn(var0, var3, var4, var5, var7, var9, var11);
            FLPVApps.send(var0, "field", 2, var1x -> {
               var1x.writeBoolean(var12 == null);
               var1x.writeUtf(var12 == null ? "Техника подана." : var12, 300);
            });
         }
      }
   }

   private static String spawn(ServerPlayer var0, BlockPos var1, String var2, double var3, double var5, double var7, float var9) {
      if (Double.isFinite(var3) && Double.isFinite(var5) && Double.isFinite(var7) && Float.isFinite(var9)) {
         FLPVTeam var10 = FLPVTeams.teamOf(var0);
         String var11 = refusal(var0, var10);
         if (var11 != null) {
            return var11;
         } else {
            FLPVGarageTerminals.Entry var12 = FLPVGarageTerminals.at(var0.level(), var1);
            if (var12 != null && var12.field) {
               if (var12.side != null && !var12.side.isEmpty() && !var12.side.equals(FLPVHangar.groupOf(var0)) && !var0.hasPermissions(2)) {
                  return "Это терминал другой стороны.";
               } else {
                  double var13 = var1.getX() + 0.5;
                  double var15 = var1.getZ() + 0.5;
                  if (var0.distanceToSqr(var13, var1.getY(), var15) > 64.0) {
                     return "Вы отошли от терминала.";
                  } else {
                     double var17 = var3 - var13;
                     double var19 = var7 - var15;
                     if (!(var17 * var17 + var19 * var19 > 420.25) && !(Math.abs(var5 - var1.getY()) > 11.0)) {
                        ServerLevel var21 = var0.serverLevel();
                        BlockPos var22 = BlockPos.containing(var3, var5, var7);
                        if (!var21.isLoaded(var22)) {
                           return "Это место не загружено.";
                        } else {
                           boolean var23 = false;

                           for (int var24 = 0; var24 <= 2 && !var23; var24++) {
                              BlockState var25 = var21.getBlockState(var22.below(var24));
                              var23 = !var25.isAir() && !var25.liquid() && !var25.getCollisionShape(var21, var22.below(var24)).isEmpty();
                           }

                           if (!var23) {
                              return "Нужна твёрдая земля.";
                           } else {
                              for (FLPVHangarNet.Entry var36 : cards(var0, var10)) {
                                 if (var36.ref().equals(var2)) {
                                    double[] var26 = FLPVHangarVehicles.size(var36.registry(), var36.sub());
                                    double var27 = Math.max(1.5, Math.max(var26[0], var26[2]) / 2.0);

                                    for (Entity var30 : var21.getEntities(
                                       var0,
                                       new AABB(var3 - var27, var5 - 1.0, var7 - var27, var3 + var27, var5 + Math.max(2.5, var26[1]), var7 + var27),
                                       FLPVHangarLogic::blocksPad
                                    )) {
                                       double var31 = var30.getX() - var3;
                                       double var33 = var30.getZ() - var7;
                                       if (var31 * var31 + var33 * var33 < var27 * var27) {
                                          return "Здесь уже стоит техника.";
                                       }
                                    }

                                    FLPVHangarSessions.Session var37 = session(var0, var10, var3, var5, var7, var9);
                                    var37.mode = var2.startsWith("p:") ? "personal" : (var2.startsWith("u:") ? "unit" : "faction");
                                    return FLPVHangarLogic.driveOut(var0, var37, var2);
                                 }
                              }

                              return "Этой машины уже нет в ангаре.";
                           }
                        }
                     } else {
                        return "Ставьте технику не дальше 20 блоков от терминала.";
                     }
                  }
               }
            } else {
               return "Терминал убран.";
            }
         }
      } else {
         return "Неверная точка.";
      }
   }

   static String placeName(ServerLevel var0, BlockPos var1) {
      if (FLPVSpawnZone.neutralAt(var0, var1.getX(), var1.getY(), var1.getZ())) {
         return "нейтральная зона";
      } else {
         for (FLPVPbr.Point var3 : FLPVPbr.all()) {
            if (var3.dim.equals(var0.dimension().location().toString()) && Math.hypot(var3.x - var1.getX(), var3.z - var1.getZ()) <= 60.0) {
               return String.format(Locale.ROOT, "ПВД «%s» (%s)", var3.name, PvdOwner.label(var3.side));
            }
         }

         return "§eвне ПВД и нейтральной зоны§a";
      }
   }
}
