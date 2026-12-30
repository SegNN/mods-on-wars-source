package com.flpv.data;

import net.minecraft.network.FriendlyByteBuf;

public record FLPVSquadMember(String name, boolean leader, boolean local) {
   public void encode(FriendlyByteBuf var1) {
      var1.writeUtf(this.name == null ? "" : this.name);
      var1.writeBoolean(this.leader);
      var1.writeBoolean(this.local);
   }

   public static FLPVSquadMember decode(FriendlyByteBuf var0) {
      return new FLPVSquadMember(var0.readUtf(), var0.readBoolean(), var0.readBoolean());
   }
}
