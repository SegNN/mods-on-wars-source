package com.flpv.data;

import net.minecraft.network.FriendlyByteBuf;

public record FLPVSquadSummary(String leaderName, int members, int maxMembers, boolean closed, String customName) {
   public boolean joinable() {
      return !this.closed && this.members < this.maxMembers;
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeUtf(this.leaderName == null ? "" : this.leaderName);
      var1.writeVarInt(this.members);
      var1.writeVarInt(this.maxMembers);
      var1.writeBoolean(this.closed);
      var1.writeUtf(this.customName == null ? "" : this.customName);
   }

   public static FLPVSquadSummary decode(FriendlyByteBuf var0) {
      return new FLPVSquadSummary(var0.readUtf(), var0.readVarInt(), var0.readVarInt(), var0.readBoolean(), var0.readUtf());
   }
}
