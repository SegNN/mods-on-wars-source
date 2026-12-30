package com.flpv.network;

import com.flpv.server.FLPVAmmoSupply;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVBuild;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class FLPVOpenAmmoDepotPacket {
   public static void encode(FLPVOpenAmmoDepotPacket var0, FriendlyByteBuf var1) {
   }

   public static FLPVOpenAmmoDepotPacket decode(FriendlyByteBuf var0) {
      return new FLPVOpenAmmoDepotPacket();
   }

   public static void handle(FLPVOpenAmmoDepotPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var1x = var2.getSender();
         if (var1x != null && FLPVAuthStorage.isAuthenticated(var1x.getUUID())) {
            FLPVBuild.PlacedStructureState var2x = FLPVBuild.findNearestAmmoDepot(var1x.level(), var1x.position(), 15.0);
            if (var2x != null) {
               FLPVAmmoSupply.openAmmoDepotMenu(var1x, var2x);
            }
         }
      });
      var2.setPacketHandled(true);
   }
}
