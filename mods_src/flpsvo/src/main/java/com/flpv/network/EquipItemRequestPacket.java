package com.flpv.network;

import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVCaseOpener;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record EquipItemRequestPacket(String itemName) {
   private static final int MAX_ITEM_NAME_LENGTH = 96;

   public static void encode(EquipItemRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.itemName(), 96);
   }

   public static EquipItemRequestPacket decode(FriendlyByteBuf var0) {
      return new EquipItemRequestPacket(var0.readUtf(96));
   }

   public static void handle(EquipItemRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
            FLPVCaseOpener.handleEquipItem(var2x, var0.itemName());
         }
      });
      var2.setPacketHandled(true);
   }
}
