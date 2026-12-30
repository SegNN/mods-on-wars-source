package com.flpv.data;

public enum FLPVTeam {
   NONE(-7434610, "none", "Нейтрал"),
   RED(-52429, "red", "Россия"),
   BLUE(-13399809, "blue", "НАТО"),
   ADM(-65281, "adm", "Администратор");

   private final int color;
   private final String configName;
   private final String label;

   private FLPVTeam(int var3, String var4, String var5) {
      this.color = var3;
      this.configName = var4;
      this.label = var5;
   }

   public int color() {
      return this.color;
   }

   public int accentColor() {
      return switch (this) {
         case RED -> -52429;
         case BLUE -> -13399809;
         case ADM -> -65281;
         default -> -103148;
      };
   }

   public String configName() {
      return this.configName;
   }

   public String label() {
      return this.label;
   }

   public boolean isPlayable() {
      return this == RED || this == BLUE;
   }

   public int id() {
      return this.ordinal();
   }

   public static FLPVTeam byId(int var0) {
      FLPVTeam[] var1 = values();
      return var0 >= 0 && var0 < var1.length ? var1[var0] : NONE;
   }

   public static FLPVTeam parse(String var0) {
      if (var0 == null) {
         return NONE;
      } else if (var0.equalsIgnoreCase("red")
         || var0.equalsIgnoreCase("rf")
         || var0.equalsIgnoreCase("russia")
         || var0.equalsIgnoreCase("рф")
         || var0.equalsIgnoreCase("россия")
         || var0.equalsIgnoreCase("igil")
         || var0.equalsIgnoreCase("игил")) {
         return RED;
      } else if (var0.equalsIgnoreCase("blue")
         || var0.equalsIgnoreCase("nato")
         || var0.equalsIgnoreCase("нато")
         || var0.equalsIgnoreCase("usa")
         || var0.equalsIgnoreCase("сша")) {
         return BLUE;
      } else {
         return !var0.equalsIgnoreCase("adm") && !var0.equalsIgnoreCase("admin") && !var0.equalsIgnoreCase("админ") && !var0.equalsIgnoreCase("администратор")
            ? NONE
            : ADM;
      }
   }
}
