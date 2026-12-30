package com.flpv.data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;

public record MapLine(UUID id, List<MapLinePoint> points, String name, String owner, FLPVTeam team, long expiresAtMillis) {
   public boolean isExpired(long var1) {
      return this.expiresAtMillis > 0L && var1 >= this.expiresAtMillis;
   }

   public boolean isPermanent() {
      return this.expiresAtMillis <= 0L;
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeUUID(this.id);
      var1.writeVarInt(this.points.size());

      for (MapLinePoint var3 : this.points) {
         var3.encode(var1);
      }

      var1.writeUtf(this.name == null ? "" : this.name);
      var1.writeUtf(this.owner == null ? "" : this.owner);
      var1.writeByte(this.team.ordinal());
      var1.writeLong(this.expiresAtMillis);
   }

   public static MapLine decode(FriendlyByteBuf var0) {
      UUID var1 = var0.readUUID();
      int var2 = var0.readVarInt();
      ArrayList var3 = new ArrayList(var2);

      for (int var4 = 0; var4 < var2; var4++) {
         var3.add(MapLinePoint.decode(var0));
      }

      String var9 = var0.readUtf();
      String var5 = var0.readUtf();
      FLPVTeam var6 = FLPVTeam.byId(var0.readByte());
      long var7 = var0.readLong();
      return new MapLine(var1, var3, var9, var5, var6, var7);
   }
}
