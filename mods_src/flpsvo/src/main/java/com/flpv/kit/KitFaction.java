package com.flpv.kit;

import com.flpv.data.FLPVTeam;

public enum KitFaction {
   RF("РФ"),
   NATO("НАТО / ВСУ"),
   ANY("Общее");

   public final String title;

   private KitFaction(String var3) {
      this.title = var3;
   }

   public static KitFaction of(FLPVTeam var0) {
      if (var0 == FLPVTeam.RED) {
         return RF;
      } else {
         return var0 == FLPVTeam.BLUE ? NATO : ANY;
      }
   }

   public boolean openTo(KitFaction var1) {
      return this == ANY || var1 == ANY || this == var1;
   }

   public static KitFaction byId(int var0) {
      KitFaction[] var1 = values();
      return var0 >= 0 && var0 < var1.length ? var1[var0] : ANY;
   }
}
