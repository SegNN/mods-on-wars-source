package com.flpv.network.interaction;

import com.flpv.client.interaction.FLPVIncomingInteractionClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class FLPVIncomingOfferPacket {
   private final int senderEntityId;
   private final String senderName;
   private final int offerType;
   private final String promptText;

   public FLPVIncomingOfferPacket(int var1, String var2, int var3, String var4) {
      this.senderEntityId = var1;
      this.senderName = var2 != null ? var2 : "";
      this.offerType = var3;
      this.promptText = var4 != null ? var4 : "";
   }

   public FLPVIncomingOfferPacket(FriendlyByteBuf var1) {
      this.senderEntityId = var1.readVarInt();
      this.senderName = var1.readUtf(64);
      this.offerType = var1.readVarInt();
      this.promptText = var1.readUtf(256);
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeVarInt(this.senderEntityId);
      var1.writeUtf(this.senderName, 64);
      var1.writeVarInt(this.offerType);
      var1.writeUtf(this.promptText, 256);
   }

   public void handle(Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> FLPVIncomingInteractionClient.setOffer(this.senderEntityId, this.senderName, this.offerType, this.promptText));
      var2.setPacketHandled(true);
   }

   public int getSenderEntityId() {
      return this.senderEntityId;
   }

   public String getSenderName() {
      return this.senderName;
   }

   public int getOfferType() {
      return this.offerType;
   }

   public String getPromptText() {
      return this.promptText;
   }
}
