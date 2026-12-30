package com.flpv.network.interaction;

import com.flpv.client.gui.rp.FLPVRPClientHandler;
import com.flpv.data.FLPVSoldierCard;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class FLPVDocumentSyncPacket {
   public static final int TYPE_REPORT_BOOK = 1;
   public static final int TYPE_WORK_BOOK = 2;
   public static final int TYPE_LICENSES = 3;
   public static final int TYPE_UDO = 4;
   private final int docType;
   private final UUID ownerUuid;
   private final String ownerName;
   private final int factionId;
   private final String factionName;
   private final int rankIndex;
   private final String rankName;
   private final boolean isSelf;
   private final String payload;
   private final FLPVSoldierCard card;

   public FLPVDocumentSyncPacket(int var1, UUID var2, String var3, int var4, String var5, int var6, String var7, boolean var8, String var9) {
      this(var1, var2, var3, var4, var5, var6, var7, var8, var9, null);
   }

   public FLPVDocumentSyncPacket(
      int var1, UUID var2, String var3, int var4, String var5, int var6, String var7, boolean var8, String var9, FLPVSoldierCard var10
   ) {
      this.card = var10;
      this.docType = var1;
      this.ownerUuid = var2;
      this.ownerName = var3 != null ? var3 : "";
      this.factionId = var4;
      this.factionName = var5 != null ? var5 : "Нейтрал";
      this.rankIndex = var6;
      this.rankName = var7 != null ? var7 : "Рядовой";
      this.isSelf = var8;
      this.payload = var9 != null ? var9 : "";
   }

   public FLPVDocumentSyncPacket(FriendlyByteBuf var1) {
      this.docType = var1.readVarInt();
      this.ownerUuid = var1.readUUID();
      this.ownerName = var1.readUtf(64);
      this.factionId = var1.readVarInt();
      this.factionName = var1.readUtf(64);
      this.rankIndex = var1.readVarInt();
      this.rankName = var1.readUtf(64);
      this.isSelf = var1.readBoolean();
      this.payload = var1.readUtf(1024);
      this.card = var1.isReadable() && var1.readBoolean() ? FLPVSoldierCard.read(var1) : null;
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeVarInt(this.docType);
      var1.writeUUID(this.ownerUuid);
      var1.writeUtf(this.ownerName, 64);
      var1.writeVarInt(this.factionId);
      var1.writeUtf(this.factionName, 64);
      var1.writeVarInt(this.rankIndex);
      var1.writeUtf(this.rankName, 64);
      var1.writeBoolean(this.isSelf);
      var1.writeUtf(this.payload, 1024);
      var1.writeBoolean(this.card != null);
      if (this.card != null) {
         this.card.write(var1);
      }
   }

   public void handle(Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVRPClientHandler.handleDocumentSync(this)));
      var2.setPacketHandled(true);
   }

   public int getDocType() {
      return this.docType;
   }

   public UUID getOwnerUuid() {
      return this.ownerUuid;
   }

   public String getOwnerName() {
      return this.ownerName;
   }

   public int getFactionId() {
      return this.factionId;
   }

   public String getFactionName() {
      return this.factionName;
   }

   public int getRankIndex() {
      return this.rankIndex;
   }

   public String getRankName() {
      return this.rankName;
   }

   public boolean isSelf() {
      return this.isSelf;
   }

   public String getPayload() {
      return this.payload;
   }

   public FLPVSoldierCard getCard() {
      return this.card;
   }
}
