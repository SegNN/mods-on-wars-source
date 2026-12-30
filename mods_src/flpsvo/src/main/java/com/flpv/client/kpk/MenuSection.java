package com.flpv.client.kpk;

public enum MenuSection {
   SUPPLIER("supplier", "ПОСТАВЩИК"),
   TREASURY("treasury", "КАЗНА"),
   BANK("bank", "БАНК"),
   EQUIPMENT("equipment", "ТЕХНИКА"),
   FACTION("faction", "ФРАКЦИИ"),
   RESEARCH("research", "ПРОКАЧКА"),
   MESSENGER("messenger", "МЕССЕНДЖЕР"),
   TERRITORIES("territories", "КАРТА"),
   UNITS("units", "ПОДРАЗДЕЛЕНИЯ"),
   PVP("pvp", "PVP BATTLE"),
   STATS("stats", "ЛИЧНАЯ СТАТИСТИКА"),
   SKILLS("skills", "МЕНЮ НАВЫКОВ"),
   CONTRACTS("contracts", "БАТЛПАСС"),
   DONATE("donate", "МАРКЕТ"),
   MASKS("masks", "МАРКЕТ"),
   INVENTORY("inventory", "ИНВЕНТАРЬ"),
   ORG("org", "ЧВК/ССО"),
   FAQ("faq", "FAQ"),
   DARKNET("darknet", "ДАРКНЕТ"),
   CAMERA("camera", "КАМЕРА");

   private final String id;
   private final String caption;

   private MenuSection(String var3, String var4) {
      this.id = var3;
      this.caption = var4;
   }

   public String id() {
      return this.id;
   }

   public String caption() {
      return this.caption;
   }
}
