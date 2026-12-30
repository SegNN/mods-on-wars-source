package com.flpv.vehicledmg.model;

public enum ZoneType {
   ARMOR_FRONT("лобовая броня", true),
   ARMOR_SIDE("бортовая броня", true),
   ARMOR_REAR("кормовая броня", true),
   ARMOR_ROOF("крыша", true),
   ARMOR_BELLY("днище", true),
   GLASS("стекло", false),
   PANEL("небронированная панель", false),
   DOOR("дверь/люк", false),
   WHEEL("колесо/шина", false),
   WEAPON("внешнее вооружение", false),
   TURRET("башня", true),
   ENGINE("двигатель", false),
   INTERNAL("внутренний компонент", false),
   HULL("корпус", false);

   private final String russian;
   private final boolean armor;

   private ZoneType(String var3, boolean var4) {
      this.russian = var3;
      this.armor = var4;
   }

   public String russian() {
      return this.russian;
   }

   public boolean isArmor() {
      return this.armor;
   }

   public boolean canDetach() {
      return this == WHEEL || this == DOOR || this == WEAPON;
   }

   public boolean isInternal() {
      return this == ENGINE || this == INTERNAL;
   }
}
