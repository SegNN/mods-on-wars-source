package com.flpv.network;

import com.flpv.data.FLPVTeam;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public record TeamSelectRequestPacket(FLPVTeam team, boolean pmc) {
   public TeamSelectRequestPacket(FLPVTeam var1) {
      this(var1, false);
   }

   public static void encode(TeamSelectRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeByte(var0.team.ordinal());
      var1.writeBoolean(var0.pmc);
   }

   public static TeamSelectRequestPacket decode(FriendlyByteBuf var0) {
      FLPVTeam var1 = FLPVTeam.byId(var0.readByte());
      return new TeamSelectRequestPacket(var1, var0.isReadable() && var0.readBoolean());
   }

   public static void handle(TeamSelectRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVNetwork.handleServerPacket(var0, var2));
      var2.setPacketHandled(true);
   }
}
