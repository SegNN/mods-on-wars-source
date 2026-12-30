package com.flpv.data;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;

public record MapMarker(
   UUID id,
   double x,
   double z,
   MapMarkerType type,
   String name,
   String owner,
   FLPVTeam team,
   int squadId,
   double sourceX,
   double sourceZ,
   long createdAtMillis,
   long expiresAtMillis
) {
   public MapMarker(UUID var1, double var2, double var4, MapMarkerType var6, String var7, String var8, FLPVTeam var9, long var10) {
      this(var1, var2, var4, var6, var7, var8, var9, 0, var2, var4, System.currentTimeMillis(), var10);
   }

   public boolean isExpired(long var1) {
      return this.expiresAtMillis > 0L && var1 >= this.expiresAtMillis;
   }

   public boolean isPermanent() {
      return this.expiresAtMillis <= 0L;
   }

   public float getAlpha(long var1) {
      if (this.expiresAtMillis <= 0L) {
         return 1.0F;
      } else {
         long var3 = this.expiresAtMillis - var1;
         if (var3 <= 0L) {
            return 0.0F;
         } else if (this.type == MapMarkerType.SKULL) {
            long var5 = Math.max(1L, this.expiresAtMillis - this.createdAtMillis);
            return Math.max(0.0F, Math.min(1.0F, (float)var3 / (float)var5));
         } else if (this.type.isDanger()) {
            return var3 < 10000L ? Math.max(0.0F, Math.min(1.0F, (float)var3 / 10000.0F)) : 1.0F;
         } else {
            return var3 < 3000L ? Math.max(0.0F, Math.min(1.0F, (float)var3 / 3000.0F)) : 1.0F;
         }
      }
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeUUID(this.id);
      var1.writeDouble(this.x);
      var1.writeDouble(this.z);
      var1.writeByte(this.type.ordinal());
      var1.writeUtf(this.name == null ? "" : this.name);
      var1.writeUtf(this.owner == null ? "" : this.owner);
      var1.writeByte(this.team.ordinal());
      var1.writeInt(this.squadId);
      var1.writeDouble(this.sourceX);
      var1.writeDouble(this.sourceZ);
      var1.writeLong(this.createdAtMillis);
      var1.writeLong(this.expiresAtMillis);
   }

   public static MapMarker decode(FriendlyByteBuf var0) {
      UUID var1 = var0.readUUID();
      double var2 = var0.readDouble();
      double var4 = var0.readDouble();
      MapMarkerType var6 = MapMarkerType.byId(var0.readByte());
      String var7 = var0.readUtf();
      String var8 = var0.readUtf();
      FLPVTeam var9 = FLPVTeam.byId(var0.readByte());
      int var10 = var0.readInt();
      double var11 = var0.readDouble();
      double var13 = var0.readDouble();
      long var15 = var0.readLong();
      long var17 = var0.readLong();
      return new MapMarker(var1, var2, var4, var6, var7, var8, var9, var10, var11, var13, var15, var17);
   }
}
