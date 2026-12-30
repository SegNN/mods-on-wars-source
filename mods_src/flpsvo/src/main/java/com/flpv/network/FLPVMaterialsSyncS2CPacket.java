package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVMaterialsSyncS2CPacket(int personal, int faction, int factionCap) {
   public static void encode(FLPVMaterialsSyncS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.personal);
      var1.writeVarInt(var0.faction);
      var1.writeVarInt(var0.factionCap);
   }

   public static FLPVMaterialsSyncS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVMaterialsSyncS2CPacket(var0.readVarInt(), var0.readVarInt(), var0.readVarInt());
   }

   public static void handle(FLPVMaterialsSyncS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         FLPVClientData.materials = var0.personal;
         FLPVClientData.factionMaterials = var0.faction;
         FLPVClientData.factionMaterialsCap = var0.factionCap;
      }));
      var2.setPacketHandled(true);
   }
}
