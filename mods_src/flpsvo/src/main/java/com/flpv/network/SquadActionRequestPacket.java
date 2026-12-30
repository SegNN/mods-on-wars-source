package com.flpv.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record SquadActionRequestPacket(SquadActionRequestPacket.Action action, String targetName) {
   private static final int MAX_TARGET_NAME_LENGTH = 32;

   public static void encode(SquadActionRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeByte(var0.action.ordinal());
      var1.writeUtf(var0.targetName == null ? "" : var0.targetName, 32);
   }

   public static SquadActionRequestPacket decode(FriendlyByteBuf var0) {
      return new SquadActionRequestPacket(SquadActionRequestPacket.Action.byId(var0.readByte()), var0.readUtf(32));
   }

   public static void handle(SquadActionRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }

   public static enum Action {
      CREATE,
      JOIN,
      LEAVE,
      CLOSE,
      KICK,
      TRANSFER,
      RENAME;

      public static SquadActionRequestPacket.Action byId(int var0) {
         SquadActionRequestPacket.Action[] var1 = values();
         return var0 >= 0 && var0 < var1.length ? var1[var0] : CREATE;
      }
   }
}
