package com.flpv.network.interaction;

import com.flpv.server.interaction.FLPVServerInteractionHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class FLPVIncomingResponsePacket {
   private final int senderEntityId;
   private final int offerType;
   private final boolean accepted;

   public FLPVIncomingResponsePacket(int var1, int var2, boolean var3) {
      this.senderEntityId = var1;
      this.offerType = var2;
      this.accepted = var3;
   }

   public FLPVIncomingResponsePacket(FriendlyByteBuf var1) {
      this.senderEntityId = var1.readVarInt();
      this.offerType = var1.readVarInt();
      this.accepted = var1.readBoolean();
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeVarInt(this.senderEntityId);
      var1.writeVarInt(this.offerType);
      var1.writeBoolean(this.accepted);
   }

   public void handle(Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null) {
            FLPVServerInteractionHandler.handleOfferResponse(var2x, this.senderEntityId, this.offerType, this.accepted);
         }
      });
      var2.setPacketHandled(true);
   }

   public int getSenderEntityId() {
      return this.senderEntityId;
   }

   public int getOfferType() {
      return this.offerType;
   }

   public boolean isAccepted() {
      return this.accepted;
   }
}
