package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record VicinityActionPacket(VicinityActionPacket.ActionType action, int entityId, int slotFrom, int slotTo, int count) {
   public static void encode(VicinityActionPacket var0, FriendlyByteBuf var1) {
      var1.writeEnum(var0.action);
      var1.writeInt(var0.entityId);
      var1.writeInt(var0.slotFrom);
      var1.writeInt(var0.slotTo);
      var1.writeInt(var0.count);
   }

   public static VicinityActionPacket decode(FriendlyByteBuf var0) {
      return new VicinityActionPacket(
         (VicinityActionPacket.ActionType)var0.readEnum(VicinityActionPacket.ActionType.class), var0.readInt(), var0.readInt(), var0.readInt(), var0.readInt()
      );
   }

   public static void handle(VicinityActionPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }

   public static enum ActionType {
      TAKE_GROUND_ITEM,
      DROP_ITEM,
      EQUIP_QUICK_SLOT,
      LOOT_ALL_CORPSE;
   }
}
