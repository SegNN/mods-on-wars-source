package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record UnlockWeaponNodeC2SPacket(String nodeId) {
   public static void encode(UnlockWeaponNodeC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.nodeId() == null ? "" : var0.nodeId());
   }

   public static UnlockWeaponNodeC2SPacket decode(FriendlyByteBuf var0) {
      return new UnlockWeaponNodeC2SPacket(var0.readUtf(256));
   }

   public static void handle(UnlockWeaponNodeC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
