package com.flpv.data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;

public record FLPVSoldierCard(
   UUID uuid,
   String nick,
   String firstName,
   String lastName,
   int age,
   String gender,
   String number,
   String faction,
   int side,
   int rankLevel,
   String rank,
   String unit,
   String post,
   long playedSeconds,
   byte[] signature,
   List<FLPVSoldierCard.Entry> records
) {
   public static final int MAX_RECORDS = 60;
   public static final int MAX_SIGNERS = 8;

   public String fullName() {
      String var1 = (this.firstName + " " + this.lastName).trim();
      return var1.isEmpty() ? this.nick : var1;
   }

   private static String cut(String var0, int var1) {
      return var0 == null ? "" : (var0.length() > var1 ? var0.substring(0, var1) : var0);
   }

   public void write(FriendlyByteBuf var1) {
      var1.writeUUID(this.uuid);
      var1.writeUtf(cut(this.nick, 32), 32);
      var1.writeUtf(cut(this.firstName, 32), 32);
      var1.writeUtf(cut(this.lastName, 32), 32);
      var1.writeVarInt(this.age);
      var1.writeUtf(cut(this.gender, 16), 16);
      var1.writeUtf(cut(this.number, 16), 16);
      var1.writeUtf(cut(this.faction, 60), 60);
      var1.writeByte(this.side);
      var1.writeVarInt(this.rankLevel);
      var1.writeUtf(cut(this.rank, 40), 40);
      var1.writeUtf(cut(this.unit, 60), 60);
      var1.writeUtf(cut(this.post, 40), 40);
      var1.writeVarLong(this.playedSeconds);
      var1.writeByteArray(this.signature);
      int var2 = Math.min(this.records.size(), 60);
      var1.writeVarInt(var2);

      for (FLPVSoldierCard.Entry var4 : this.records.subList(this.records.size() - var2, this.records.size())) {
         var1.writeLong(var4.ts());
         var1.writeUtf(cut(var4.text(), 90), 90);
         var1.writeUtf(cut(var4.by(), 32), 32);
      }
   }

   public static FLPVSoldierCard read(FriendlyByteBuf var0) {
      UUID var1 = var0.readUUID();
      String var2 = var0.readUtf(32);
      String var3 = var0.readUtf(32);
      String var4 = var0.readUtf(32);
      int var5 = var0.readVarInt();
      String var6 = var0.readUtf(16);
      String var7 = var0.readUtf(16);
      String var8 = var0.readUtf(60);
      byte var9 = var0.readByte();
      int var10 = var0.readVarInt();
      String var11 = var0.readUtf(40);
      String var12 = var0.readUtf(60);
      String var13 = var0.readUtf(40);
      long var14 = var0.readVarLong();
      byte[] var16 = var0.readByteArray(732);
      int var17 = Math.min(var0.readVarInt(), 60);
      ArrayList var18 = new ArrayList(var17);

      for (int var19 = 0; var19 < var17; var19++) {
         var18.add(new FLPVSoldierCard.Entry(var0.readLong(), var0.readUtf(90), var0.readUtf(32)));
      }

      return new FLPVSoldierCard(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14, var16, var18);
   }

   public static void writeBook(FriendlyByteBuf var0, FLPVSoldierCard.Book var1) {
      var1.card().write(var0);
      var0.writeVarInt(var1.signers().size());

      for (List<FLPVSoldierCard.Signer> var3 : var1.signers()) {
         int var4 = Math.min(var3.size(), 8);
         var0.writeVarInt(var4);

         for (FLPVSoldierCard.Signer var6 : var3.subList(0, var4)) {
            var0.writeUtf(cut(var6.name(), 32), 32);
            var0.writeLong(var6.ts());
            var0.writeByteArray(var6.signature());
         }
      }

      var0.writeVarInt(var1.reprimands().size());

      for (FLPVSoldierCard.Reprimand var8 : var1.reprimands()) {
         var0.writeLong(var8.ts());
         var0.writeUtf(cut(var8.by(), 32), 32);
         var0.writeUtf(cut(var8.reason(), 60), 60);
      }
   }

   public static FLPVSoldierCard.Book readBook(FriendlyByteBuf var0) {
      FLPVSoldierCard var1 = read(var0);
      ArrayList var2 = new ArrayList();
      int var3 = Math.min(var0.readVarInt(), 64);

      for (int var4 = 0; var4 < var3; var4++) {
         ArrayList var5 = new ArrayList();
         int var6 = Math.min(var0.readVarInt(), 8);

         for (int var7 = 0; var7 < var6; var7++) {
            var5.add(new FLPVSoldierCard.Signer(var0.readUtf(32), var0.readLong(), var0.readByteArray(732)));
         }

         var2.add(var5);
      }

      ArrayList var8 = new ArrayList();
      int var9 = Math.min(var0.readVarInt(), 10);

      for (int var10 = 0; var10 < var9; var10++) {
         var8.add(new FLPVSoldierCard.Reprimand(var0.readLong(), var0.readUtf(32), var0.readUtf(60)));
      }

      return new FLPVSoldierCard.Book(var1, var2, var8);
   }

   public record Book(FLPVSoldierCard card, List<List<FLPVSoldierCard.Signer>> signers, List<FLPVSoldierCard.Reprimand> reprimands) {
   }

   public record Entry(long ts, String text, String by) {
   }

   public record Reprimand(long ts, String by, String reason) {
   }

   public record Signer(String name, long ts, byte[] signature) {
   }
}
