package com.flpv.network;

import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MaintenanceTerminalGeometry;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.hangar.FLPVHangar;
import com.flpv.hangar.FLPVHangarSessions;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVBuild;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVVehicleTerminalManager;
import java.util.ArrayList;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVVehicleTerminalRequestPacket(long terminalId) {
   public static void encode(FLPVVehicleTerminalRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeLong(var0.terminalId);
   }

   public static FLPVVehicleTerminalRequestPacket decode(FriendlyByteBuf var0) {
      return new FLPVVehicleTerminalRequestPacket(var0.readLong());
   }

   public static void handle(FLPVVehicleTerminalRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> {
            ServerPlayer var2x = var2.getSender();
            if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
               FLPVVehicleTerminalManager.activeTerminalViewers.put(var2x.getUUID(), var0.terminalId);
               FLPVBuild.PlacedStructureState var3 = FLPVBuild.findPlacedById(var0.terminalId);
               if (var3 != null && var3.complete() && (var3.structure == FLPVStructures.MAINTENANCE || var3.structure == FLPVStructures.HELIPAD)) {
                  Vec3 var4 = MaintenanceTerminalGeometry.interactionCenter(var3.x, var3.y, var3.z, var3.rotationQuarter);
                  Vec3 var5 = var2x.position().add(0.0, var2x.getBbHeight() * 0.5, 0.0);
                  if (!(var5.distanceToSqr(var4) > 64.0)) {
                     FLPVTeam var6 = FLPVTeams.teamOf(var2x);
                     if (var3.team == FLPVTeam.NONE || var6 == var3.team || var2x.isCreative()) {
                        FLPVTeam var7 = var3.team != FLPVTeam.NONE ? var3.team : var6;
                        if (FLPVHangar.configured(var7) || var3.team == FLPVTeam.NONE && FLPVHangar.usesPmc(var2x.getUUID())) {
                           FLPVVehicleTerminalManager.activeTerminalViewers.remove(var2x.getUUID());
                           String var19 = FLPVHangarSessions.open(var2x, var3);
                           if (var19 != null) {
                              var2x.displayClientMessage(Component.literal("§c[Ангар] " + var19), true);
                           }
                        } else {
                           String var8 = var3.structure == FLPVStructures.HELIPAD ? "AIR" : "LAND";
                           String var9 = var7.configName();
                           ArrayList var10 = new ArrayList();
                           ArrayList var11 = new ArrayList();

                           for (FLPVVehicleTerminalManager.VehicleConfig var13 : FLPVVehicleTerminalManager.getConfiguredVehicles()) {
                              if (var13.category.equalsIgnoreCase(var8)
                                 && var13.side != null
                                 && var13.side.equalsIgnoreCase(var9)
                                 && FLPVFactoryCatalog.terminalSells(var13.registryName, var13.subName, var9)) {
                                 var10.add(var13);
                                 var11.add(FLPVVehicleTerminalManager.getStockState(var7.name(), var8, var13.registryName, var13.subName));
                              }
                           }

                           double var20 = var3.x;
                           double var14 = var3.y + 1.0;
                           double var16 = var3.z;
                           float var18 = var3.rotationQuarter * 90.0F;
                           FLPVVehicleTerminalManager.rememberViewerPosition(var2x);
                           FLPVNetwork.CHANNEL
                              .send(
                                 PacketDistributor.PLAYER.with(() -> var2x),
                                 new FLPVVehicleTerminalSyncPacket(var0.terminalId, var8, var10, var11, var20, var14, var16, var18)
                              );
                        }
                     }
                  }
               }
            }
         }
      );
      var2.setPacketHandled(true);
   }
}
