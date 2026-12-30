package com.flpv.network;

import com.flpv.data.FLPVTeam;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;

public record LeaderInfo(
   UUID uuid, String name, double x, double z, FLPVTeam team, boolean inMenu, int combatCooldownSecs, boolean vehicleFull, boolean alive, String role
) {
   public LeaderInfo(UUID var1, String var2, double var3, double var5, FLPVTeam var7) {
      this(var1, var2, var3, var5, var7, false, 0, false, true, "");
   }

   public LeaderInfo(UUID var1, String var2, double var3, double var5, FLPVTeam var7, boolean var8, int var9, boolean var10, boolean var11) {
      this(var1, var2, var3, var5, var7, var8, var9, var10, var11, "");
   }

   public static LeaderInfo decode(FriendlyByteBuf var0) {
      UUID var1 = var0.readUUID();
      String var2 = var0.readUtf();
      double var3 = var0.readDouble();
      double var5 = var0.readDouble();
      FLPVTeam var7 = FLPVTeam.byId(var0.readByte());
      boolean var8 = var0.readBoolean();
      int var9 = var0.readInt();
      boolean var10 = var0.readBoolean();
      boolean var11 = var0.readBoolean();
      String var12 = var0.readUtf();
      return new LeaderInfo(var1, var2, var3, var5, var7, var8, var9, var10, var11, var12);
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeUUID(this.uuid);
      var1.writeUtf(this.name != null ? this.name : "");
      var1.writeDouble(this.x);
      var1.writeDouble(this.z);
      var1.writeByte(this.team.ordinal());
      var1.writeBoolean(this.inMenu);
      var1.writeInt(this.combatCooldownSecs);
      var1.writeBoolean(this.vehicleFull);
      var1.writeBoolean(this.alive);
      var1.writeUtf(this.role != null ? this.role : "");
   }
}
