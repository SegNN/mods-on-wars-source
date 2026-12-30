package com.flpv.entity;

public enum FlightPhase {
   LAUNCH("Старт"),
   BOOST("Разгон"),
   ASCENT("Набор высоты"),
   CRUISE_TRANSITION("Выравнивание"),
   CRUISE("Крейсерский полёт"),
   TERMINAL_ENTRY("Подход к цели"),
   TERMINAL_DESCENT("Пикирование"),
   IMPACT("Попадание");

   private final String displayName;

   private FlightPhase(String var3) {
      this.displayName = var3;
   }

   public String getDisplayName() {
      return this.displayName;
   }
}
