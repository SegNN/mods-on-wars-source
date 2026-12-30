package com.flpv.pvd;

public enum PvdCargo {
   SUPPLY("Снабжение", "Ящик снабжения", -3562390),
   AMMO("Боеприпасы", "Ящик боеприпасов", -7560358),
   FUEL("Топливо", "Бочка топлива", -4171969);

   public final String title;
   public final String crate;
   public final int colour;

   private PvdCargo(String var3, String var4, int var5) {
      this.title = var3;
      this.crate = var4;
      this.colour = var5;
   }

   public static PvdCargo of(int var0) {
      return values()[Math.max(0, Math.min(values().length - 1, var0))];
   }
}
