package com.flpv.network.interaction;

import com.flpv.client.gui.rp.FLPVRPClientHandler;
import com.flpv.server.interaction.FLPVServerTradeManager;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class FLPVTradePacket {
   public static final int OP_REQUEST = 1;
   public static final int OP_OPEN = 2;
   public static final int OP_UPDATE_MY_OFFER = 3;
   public static final int OP_SYNC_PARTNER_OFFER = 4;
   public static final int OP_SET_READY = 5;
   public static final int OP_CONFIRM = 6;
   public static final int OP_CANCEL = 7;
   public static final int OP_SUCCESS = 8;
   private final int op;
   private final int targetEntityId;
   private final UUID partnerUuid;
   private final String partnerName;
   private final int offerDollars;
   private final int offerCoins;
   private final boolean ready;
   private final boolean confirmed;
   private final String itemSummary;

   public FLPVTradePacket(int var1, int var2, UUID var3, String var4, int var5, int var6, boolean var7, boolean var8, String var9) {
      this.op = var1;
      this.targetEntityId = var2;
      this.partnerUuid = var3 != null ? var3 : new UUID(0L, 0L);
      this.partnerName = var4 != null ? var4 : "";
      this.offerDollars = var5;
      this.offerCoins = var6;
      this.ready = var7;
      this.confirmed = var8;
      this.itemSummary = var9 != null ? var9 : "";
   }

   public FLPVTradePacket(FriendlyByteBuf var1) {
      this.op = var1.readVarInt();
      this.targetEntityId = var1.readVarInt();
      this.partnerUuid = var1.readUUID();
      this.partnerName = var1.readUtf(64);
      this.offerDollars = var1.readVarInt();
      this.offerCoins = var1.readVarInt();
      this.ready = var1.readBoolean();
      this.confirmed = var1.readBoolean();
      this.itemSummary = var1.readUtf(32767);
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeVarInt(this.op);
      var1.writeVarInt(this.targetEntityId);
      var1.writeUUID(this.partnerUuid);
      var1.writeUtf(this.partnerName, 64);
      var1.writeVarInt(this.offerDollars);
      var1.writeVarInt(this.offerCoins);
      var1.writeBoolean(this.ready);
      var1.writeBoolean(this.confirmed);
      var1.writeUtf(this.itemSummary, 32767);
   }

   public void handle(Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      if (var2.getDirection().getReceptionSide().isServer()) {
         var2.enqueueWork(
            () -> {
               ServerPlayer var2x = var2.getSender();
               if (var2x != null) {
                  FLPVServerTradeManager.handleClientPacket(
                     var2x, this.op, this.targetEntityId, this.offerDollars, this.offerCoins, this.ready, this.confirmed, this.itemSummary
                  );
               }
            }
         );
      } else {
         var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVRPClientHandler.handleTradeClientPacket(this)));
      }

      var2.setPacketHandled(true);
   }

   public int getOp() {
      return this.op;
   }

   public int getTargetEntityId() {
      return this.targetEntityId;
   }

   public UUID getPartnerUuid() {
      return this.partnerUuid;
   }

   public String getPartnerName() {
      return this.partnerName;
   }

   public int getOfferDollars() {
      return this.offerDollars;
   }

   public int getOfferCoins() {
      return this.offerCoins;
   }

   public boolean isReady() {
      return this.ready;
   }

   public boolean isConfirmed() {
      return this.confirmed;
   }

   public String getItemSummary() {
      return this.itemSummary;
   }
}
