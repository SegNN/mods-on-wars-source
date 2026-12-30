package com.flpv.network.interaction;

import com.flpv.client.gui.rp.FLPVRPClientHandler;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class FLPVPassportSyncPacket {
   private final UUID ownerUuid;
   private final String ownerName;
   private final String firstName;
   private final String lastName;
   private final String passportNumber;
   private final int factionId;
   private final String factionName;
   private final int rankIndex;
   private final String rankName;
   private final boolean militaryTicket;
   private final String residence;
   private final String issueDate;
   private final boolean isSelf;
   private final int age;
   private final String gender;
   private final byte[] signature;
   private final boolean stamped;

   public FLPVPassportSyncPacket(
      UUID var1,
      String var2,
      String var3,
      String var4,
      String var5,
      int var6,
      String var7,
      int var8,
      String var9,
      boolean var10,
      String var11,
      String var12,
      boolean var13
   ) {
      this(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, 0, "", new byte[0], false);
   }

   public FLPVPassportSyncPacket(
      UUID var1,
      String var2,
      String var3,
      String var4,
      String var5,
      int var6,
      String var7,
      int var8,
      String var9,
      boolean var10,
      String var11,
      String var12,
      boolean var13,
      int var14,
      String var15,
      byte[] var16,
      boolean var17
   ) {
      this.ownerUuid = var1;
      this.ownerName = var2 != null ? var2 : "";
      this.firstName = var3 != null ? var3 : "";
      this.lastName = var4 != null ? var4 : "";
      this.passportNumber = var5 != null ? var5 : "00000000";
      this.factionId = var6;
      this.factionName = var7 != null ? var7 : "Нейтрал";
      this.rankIndex = var8;
      this.rankName = var9 != null ? var9 : "Рядовой";
      this.militaryTicket = var10;
      this.residence = var11 != null ? var11 : "г. Лос-Сантос";
      this.issueDate = var12 != null ? var12 : "01.01.2026";
      this.isSelf = var13;
      this.age = var14;
      this.gender = var15 != null ? var15 : "";
      this.signature = var16 != null ? var16 : new byte[0];
      this.stamped = var17;
   }

   public FLPVPassportSyncPacket(FriendlyByteBuf var1) {
      this.ownerUuid = var1.readUUID();
      this.ownerName = var1.readUtf(64);
      this.firstName = var1.readUtf(64);
      this.lastName = var1.readUtf(64);
      this.passportNumber = var1.readUtf(32);
      this.factionId = var1.readVarInt();
      this.factionName = var1.readUtf(64);
      this.rankIndex = var1.readVarInt();
      this.rankName = var1.readUtf(64);
      this.militaryTicket = var1.readBoolean();
      this.residence = var1.readUtf(128);
      this.issueDate = var1.readUtf(32);
      this.isSelf = var1.readBoolean();
      this.age = var1.readVarInt();
      this.gender = var1.readUtf(16);
      this.signature = var1.readByteArray(732);
      this.stamped = var1.readBoolean();
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeUUID(this.ownerUuid);
      var1.writeUtf(this.ownerName, 64);
      var1.writeUtf(this.firstName, 64);
      var1.writeUtf(this.lastName, 64);
      var1.writeUtf(this.passportNumber, 32);
      var1.writeVarInt(this.factionId);
      var1.writeUtf(this.factionName, 64);
      var1.writeVarInt(this.rankIndex);
      var1.writeUtf(this.rankName, 64);
      var1.writeBoolean(this.militaryTicket);
      var1.writeUtf(this.residence, 128);
      var1.writeUtf(this.issueDate, 32);
      var1.writeBoolean(this.isSelf);
      var1.writeVarInt(this.age);
      var1.writeUtf(this.gender, 16);
      var1.writeByteArray(this.signature);
      var1.writeBoolean(this.stamped);
   }

   public void handle(Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVRPClientHandler.handlePassportSync(this)));
      var2.setPacketHandled(true);
   }

   public UUID getOwnerUuid() {
      return this.ownerUuid;
   }

   public String getOwnerName() {
      return this.ownerName;
   }

   public String getFirstName() {
      return this.firstName;
   }

   public String getLastName() {
      return this.lastName;
   }

   public String getPassportNumber() {
      return this.passportNumber;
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

   public boolean isMilitaryTicket() {
      return this.militaryTicket;
   }

   public String getResidence() {
      return this.residence;
   }

   public String getIssueDate() {
      return this.issueDate;
   }

   public boolean isSelf() {
      return this.isSelf;
   }

   public int getAge() {
      return this.age;
   }

   public String getGender() {
      return this.gender;
   }

   public byte[] getSignature() {
      return this.signature;
   }

   public boolean isStamped() {
      return this.stamped;
   }
}
