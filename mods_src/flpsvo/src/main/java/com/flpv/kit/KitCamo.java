package com.flpv.kit;

public enum KitCamo {
   MULTICAM("multicam", "Мультикам", KitFaction.NATO, -7570859),
   MM14("mm14", "ММ-14", KitFaction.NATO, -10655165),
   WOODLAND("woodland", "Вудленд", KitFaction.NATO, -11642310),
   COYOTE("coyote", "Койот", KitFaction.NATO, -6519710),
   RANGER_GREEN("ranger_green", "Рейнджер грин", KitFaction.NATO, -11183291),
   BLACK("black", "Чёрный", KitFaction.ANY, -14013651),
   EMR("emr", "ЕМР «цифра»", KitFaction.RF, -9736370),
   MOSS("moss", "Мох", KitFaction.RF, -10525882),
   OLIVE("olive", "Олива", KitFaction.RF, -10790340),
   SNOW("snow", "Зимняя цифра", KitFaction.RF, -2697004),
   ALPINE("alpine", "Мультикам Альпайн", KitFaction.NATO, -1908002),
   WHITE("white", "Белый", KitFaction.ANY, -1184020);

   public final String id;
   public final String title;
   public final KitFaction faction;
   public final int chip;

   private KitCamo(String var3, String var4, KitFaction var5, int var6) {
      this.id = var3;
      this.title = var4;
      this.faction = var5;
      this.chip = var6;
   }

   public static KitCamo byId(String var0) {
      if (var0 != null) {
         for (KitCamo var4 : values()) {
            if (var4.id.equals(var0)) {
               return var4;
            }
         }
      }

      return null;
   }
}
