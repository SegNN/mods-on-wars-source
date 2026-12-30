package com.flpv.network;

import com.flpv.compat.FLPVVehicleResupplyCompat;
import com.flpv.compat.MtsVehicleSpawnCompat;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MaintenanceTerminalGeometry;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVBuild;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVSupply;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVVehicleTerminalManager;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVVehicleSpawnRequestPacket(long terminalId, String registryName, String subName, double x, double y, double z, float yaw) {
   private static final int MAX_REGISTRY_NAME = 96;
   private static final int MAX_SUB_NAME = 64;

   public static void encode(FLPVVehicleSpawnRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeLong(var0.terminalId);
      var1.writeUtf(var0.registryName, 96);
      var1.writeUtf(var0.subName, 64);
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeFloat(var0.yaw);
   }

   public static FLPVVehicleSpawnRequestPacket decode(FriendlyByteBuf var0) {
      return new FLPVVehicleSpawnRequestPacket(
         var0.readLong(), var0.readUtf(96), var0.readUtf(64), var0.readDouble(), var0.readDouble(), var0.readDouble(), var0.readFloat()
      );
   }

   public static void handle(FLPVVehicleSpawnRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> {
            ServerPlayer var2x = var2.getSender();
            if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
               FLPVBuild.MaintenanceTerminal var3 = FLPVBuild.maintenanceTerminal(var0.terminalId);
               if (var3 != null && Double.isFinite(var0.x) && Double.isFinite(var0.y) && Double.isFinite(var0.z) && Float.isFinite(var0.yaw)) {
                  Vec3 var4 = MaintenanceTerminalGeometry.interactionCenter(var3.x(), var3.y(), var3.z(), var3.rotationQuarter());
                  Vec3 var5 = var2x.position().add(0.0, var2x.getBbHeight() * 0.5, 0.0);
                  if (var5.distanceToSqr(var4) > 64.0) {
                     sendResult(var2x, false, "Вы отошли от терминала.");
                  } else {
                     double var6 = var0.x - var3.x();
                     double var8 = var0.z - var3.z();
                     if (var6 * var6 + var8 * var8 > 400.0) {
                        sendResult(var2x, false, "Техника должна быть размещена не дальше 20 блоков от пункта технического обслуживания.");
                     } else if (!(Math.abs(var0.y - var3.y()) > 32.0) && var2x.level().hasChunkAt(BlockPos.containing(var0.x, var0.y, var0.z))) {
                        long var10 = var2x.level().getGameTime();
                        long var12 = var2x.getPersistentData().getLong("flpvVehicleSpawnTick");
                        if (var12 > 0L && var10 - var12 < 20L) {
                           sendResult(var2x, false, "Подождите перед следующим вызовом.");
                        } else {
                           FLPVBuild.PlacedStructureState var14 = FLPVBuild.findPlacedById(var0.terminalId);
                           if (var14 == null) {
                              sendResult(var2x, false, "Пункт техобслуживания не найден.");
                           } else {
                              FLPVTeam var15 = FLPVTeams.teamOf(var2x);
                              if (var14.team != FLPVTeam.NONE && var15 != var14.team && !var2x.isCreative()) {
                                 sendResult(var2x, false, "Это терминал чужой стороны!");
                              } else {
                                 FLPVTeam var16 = var14.team != FLPVTeam.NONE ? var14.team : var15;
                                 String var17 = var14.structure == FLPVStructures.HELIPAD ? "AIR" : "LAND";
                                 String var18 = var16.configName();
                                 FLPVVehicleTerminalManager.VehicleConfig var19 = null;

                                 for (FLPVVehicleTerminalManager.VehicleConfig var21 : FLPVVehicleTerminalManager.getConfiguredVehicles()) {
                                    if (var21.registryName.equalsIgnoreCase(var0.registryName)
                                       && var21.subName.equalsIgnoreCase(var0.subName)
                                       && var21.side != null
                                       && var21.side.equalsIgnoreCase(var18)) {
                                       var19 = var21;
                                       break;
                                    }
                                 }

                                 if (var19 == null || !var19.available) {
                                    sendResult(var2x, false, "Техника не настроена или недоступна.");
                                 } else if (!FLPVFactoryCatalog.terminalSells(var19.registryName, var19.subName, var18)) {
                                    sendResult(var2x, false, "Эта техника снята с производства: теперь выдаётся только техника IVF (ангар и завод).");
                                 } else {
                                    int var26 = FLPVLevels.getRankIndex(FLPVLevels.getLevel(var2x.getUUID()));
                                    int var27 = FLPVVehicleTerminalManager.parseRank(var19.minRank);
                                    if (var26 < var27 && !var2x.hasPermissions(2)) {
                                       String var28 = FLPVLevels.getRankNameForIndex(var27);
                                       sendResult(var2x, false, "Ваше звание слишком низкое! Требуется: " + var28);
                                    } else {
                                       String var22 = FLPVVehicleResupplyCompat.getZoneKeyForPos(var3.x(), var3.z());
                                       int var23 = FLPVSupply.get(var22);
                                       if (var23 < var19.spawnCostMS && !var2x.isCreative()) {
                                          sendResult(
                                             var2x, false, "Недостаточно Supplies на точке! Требуется: " + var19.spawnCostMS + " MS (доступно " + var23 + ")."
                                          );
                                       } else {
                                          FLPVVehicleTerminalManager.StockState var24 = FLPVVehicleTerminalManager.getStockState(
                                             var16.name(), var17, var19.registryName, var19.subName
                                          );
                                          if (var24.cooldownTicks > 0) {
                                             sendResult(var2x, false, "Техника на перезарядке! Пожалуйста, подождите.");
                                          } else {
                                             MtsVehicleSpawnCompat.SpawnResult var25 = MtsVehicleSpawnCompat.spawnVehicle(
                                                var2x, var19, var0.registryName, var0.subName, var0.x, var0.y, var0.z, var0.yaw
                                             );
                                             if (var25.success()) {
                                                var24.cooldownTicks = var19.cooldownTicks;
                                                var24.currentStock = 0;
                                                FLPVVehicleTerminalManager.save();
                                                if (!var2x.isCreative()) {
                                                   FLPVSupply.spend(var22, var19.spawnCostMS);
                                                   FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new FLPVSupplySyncPacket(FLPVSupply.snapshot()));
                                                }

                                                var2x.getPersistentData().putLong("flpvVehicleSpawnTick", var10);
                                             }

                                             sendResult(var2x, var25.success(), var25.message());
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     } else {
                        sendResult(var2x, false, "Место вызова недоступно.");
                     }
                  }
               } else {
                  sendResult(var2x, false, "Пункт техобслуживания не найден.");
               }
            }
         }
      );
      var2.setPacketHandled(true);
   }

   private static void sendResult(ServerPlayer var0, boolean var1, String var2) {
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVVehicleSpawnResultPacket(var1, var2));
   }
}
