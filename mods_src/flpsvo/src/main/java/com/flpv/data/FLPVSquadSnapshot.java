package com.flpv.data;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record FLPVSquadSnapshot(List<FLPVSquadMember> members, int maxMembers, boolean closed, List<FLPVSquadSummary> availableSquads, String customName) {
   public FLPVSquadSnapshot(List<FLPVSquadMember> members, int maxMembers, boolean closed, List<FLPVSquadSummary> availableSquads, String customName) {
      members = members == null ? List.of() : List.copyOf(members);
      availableSquads = availableSquads == null ? List.of() : List.copyOf(availableSquads);
      customName = customName == null ? "" : customName;
      this.members = members;
      this.maxMembers = maxMembers;
      this.closed = closed;
      this.availableSquads = availableSquads;
      this.customName = customName;
   }

   public static FLPVSquadSnapshot empty() {
      return new FLPVSquadSnapshot(List.of(), 9, false, List.of(), "");
   }

   public boolean hasSquad() {
      return !this.members.isEmpty();
   }

   public boolean localLeader() {
      for (FLPVSquadMember var2 : this.members) {
         if (var2.local()) {
            return var2.leader();
         }
      }

      return false;
   }

   public String leaderName() {
      for (FLPVSquadMember var2 : this.members) {
         if (var2.leader()) {
            return var2.name();
         }
      }

      return "";
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeVarInt(this.members.size());

      for (FLPVSquadMember var3 : this.members) {
         var3.encode(var1);
      }

      var1.writeVarInt(this.maxMembers);
      var1.writeBoolean(this.closed);
      var1.writeVarInt(this.availableSquads.size());

      for (FLPVSquadSummary var5 : this.availableSquads) {
         var5.encode(var1);
      }

      var1.writeUtf(this.customName);
   }

   public static FLPVSquadSnapshot decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      ArrayList var2 = new ArrayList(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.add(FLPVSquadMember.decode(var0));
      }

      int var8 = var0.readVarInt();
      boolean var4 = var0.readBoolean();
      int var5 = var0.readVarInt();
      ArrayList var6 = new ArrayList(var5);

      for (int var7 = 0; var7 < var5; var7++) {
         var6.add(FLPVSquadSummary.decode(var0));
      }

      String var9 = var0.readUtf();
      return new FLPVSquadSnapshot(var2, var8, var4, var6, var9);
   }

   public static String formatSquadName(int var0, String var1) {
      if (var1 != null && !var1.trim().isEmpty()) {
         String var2 = var1.trim();
         if (var2.length() > 24) {
            var2 = var2.substring(0, 24);
         }

         return "ОТРЯД " + var0 + " (" + var2 + ")";
      } else {
         return "ОТРЯД " + var0;
      }
   }
}
