package com.flpv.tech;

public enum WeaponFaction {
   RF("РФ (КРАСНЫЕ)", "РФ", -46518, -1996535222),
   NATO("NATO (СИНИЕ)", "NATO", -11887361, -2008376065),
   ALL("ОБЩЕЕ", "ОБЩЕЕ", -22016, -1996510720);

   private final String fullName;
   private final String shortName;
   private final int color;
   private final int accentGlow;

   private WeaponFaction(String var3, String var4, int var5, int var6) {
      this.fullName = var3;
      this.shortName = var4;
      this.color = var5;
      this.accentGlow = var6;
   }

   public String fullName() {
      return this.fullName;
   }

   public String shortName() {
      return this.shortName;
   }

   public int color() {
      return this.color;
   }

   public int accentGlow() {
      return this.accentGlow;
   }
}
