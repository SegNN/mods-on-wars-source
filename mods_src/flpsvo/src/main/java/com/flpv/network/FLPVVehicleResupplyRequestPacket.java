package com.flpv.network;

import com.flpv.compat.FLPVVehicleResupplyCompat;
import com.flpv.server.FLPVAuthStorage;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVVehicleResupplyRequestPacket(UUID vehicleId, int targetFuelPct, int targetMainPct, int targetSpecPct) {
   public static void encode(FLPVVehicleResupplyRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeUUID(var0.vehicleId != null ? var0.vehicleId : new UUID(0L, 0L));
      var1.writeInt(var0.targetFuelPct);
      var1.writeInt(var0.targetMainPct);
      var1.writeInt(var0.targetSpecPct);
   }

   public static FLPVVehicleResupplyRequestPacket decode(FriendlyByteBuf var0) {
      return new FLPVVehicleResupplyRequestPacket(var0.readUUID(), var0.readInt(), var0.readInt(), var0.readInt());
   }

   public static void handle(FLPVVehicleResupplyRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> {
            ServerPlayer var2x = var2.getSender();
            if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
               FLPVVehicleResupplyCompat.ResupplyResult var3 = FLPVVehicleResupplyCompat.startResupply(
                  var2x, var0.vehicleId, var0.targetFuelPct, var0.targetMainPct, var0.targetSpecPct
               );
               int var4 = var3.updatedStatus() != null ? var3.updatedStatus().fuelPct() : var0.targetFuelPct;
               int var5 = var3.updatedStatus() != null ? var3.updatedStatus().mainAmmoPct() : var0.targetMainPct;
               int var6 = var3.updatedStatus() != null ? var3.updatedStatus().specialAmmoPct() : var0.targetSpecPct;
               int var7 = var3.updatedStatus() != null ? var3.updatedStatus().overallReadinessPct() : 100;
               if (var3.success() && var3.started()) {
                  FLPVNetwork.CHANNEL
                     .send(
                        PacketDistributor.PLAYER.with(() -> var2x),
                        new FLPVVehicleResupplyResultPacket(true, true, var3.durationTicks(), var3.message(), var4, var5, var6, var7)
                     );
               } else {
                  FLPVNetwork.CHANNEL
                     .send(
                        PacketDistributor.PLAYER.with(() -> var2x),
                        new FLPVVehicleResupplyResultPacket(var3.success(), false, 0, var3.message(), var4, var5, var6, var7)
                     );
               }
            }
         }
      );
      var2.setPacketHandled(true);
   }
}
