package com.flpv.data;

import net.minecraft.network.FriendlyByteBuf;

public record SupplyPoint(
   char letter,
   double x,
   double z,
   double radius,
   String name,
   int supply,
   int maxSupply,
   CapturePoint.Owner owner,
   boolean capturing,
   int progress,
   CapturePoint.Owner capturingTeam
) {
   public static final int DEFAULT_INITIAL_SUPPLY = 5000;
   public static final int DEFAULT_MAX_SUPPLY = 10000;

   public SupplyPoint(
      char letter,
      double x,
      double z,
      double radius,
      String name,
      int supply,
      int maxSupply,
      CapturePoint.Owner owner,
      boolean capturing,
      int progress,
      CapturePoint.Owner capturingTeam
   ) {
      letter = Character.toUpperCase(letter);
      name = name == null ? "" : name.trim();
      supply = Math.max(0, supply);
      maxSupply = maxSupply <= 0 ? 10000 : maxSupply;
      owner = owner == null ? CapturePoint.Owner.NEUTRAL : owner;
      capturingTeam = capturingTeam == null ? CapturePoint.Owner.NEUTRAL : capturingTeam;
      this.letter = letter;
      this.x = x;
      this.z = z;
      this.radius = radius;
      this.name = name;
      this.supply = supply;
      this.maxSupply = maxSupply;
      this.owner = owner;
      this.capturing = capturing;
      this.progress = progress;
      this.capturingTeam = capturingTeam;
   }

   public SupplyPoint(char var1, double var2, double var4, double var6, String var8) {
      this(var1, var2, var4, var6, var8, 5000, 10000, CapturePoint.Owner.NEUTRAL, false, 0, CapturePoint.Owner.NEUTRAL);
   }

   public static SupplyPoint decode(FriendlyByteBuf var0) {
      char var1 = (char)var0.readByte();
      double var2 = var0.readDouble();
      double var4 = var0.readDouble();
      double var6 = var0.readDouble();
      String var8 = var0.readUtf();
      int var9 = var0.readInt();
      int var10 = var0.readInt();
      CapturePoint.Owner var11 = CapturePoint.Owner.values()[Math.max(0, Math.min(CapturePoint.Owner.values().length - 1, var0.readVarInt()))];
      boolean var12 = var0.readBoolean();
      int var13 = var0.readVarInt();
      CapturePoint.Owner var14 = CapturePoint.Owner.values()[Math.max(0, Math.min(CapturePoint.Owner.values().length - 1, var0.readVarInt()))];
      return new SupplyPoint(var1, var2, var4, var6, var8, var9, var10, var11, var12, var13, var14);
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeByte(this.letter);
      var1.writeDouble(this.x);
      var1.writeDouble(this.z);
      var1.writeDouble(this.radius);
      var1.writeUtf(this.name != null ? this.name : "");
      var1.writeInt(this.supply);
      var1.writeInt(this.maxSupply);
      var1.writeVarInt(this.owner.ordinal());
      var1.writeBoolean(this.capturing);
      var1.writeVarInt(this.progress);
      var1.writeVarInt(this.capturingTeam.ordinal());
   }
}
