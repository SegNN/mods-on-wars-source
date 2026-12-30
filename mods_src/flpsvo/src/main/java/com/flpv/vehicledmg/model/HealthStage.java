package com.flpv.vehicledmg.model;

public enum HealthStage {
   NORMAL("исправна", 0),
   DAMAGED("повреждена", 1),
   CRITICAL("критическое состояние", 2),
   DESTROYED("уничтожена", 3);

   private final String russian;
   private final int id;

   private HealthStage(String var3, int var4) {
      this.russian = var3;
      this.id = var4;
   }

   public String russian() {
      return this.russian;
   }

   public int id() {
      return this.id;
   }

   public static HealthStage byId(int var0) {
      for (HealthStage var4 : values()) {
         if (var4.id == var0) {
            return var4;
         }
      }

      return NORMAL;
   }

   public boolean atLeast(HealthStage var1) {
      return this.id >= var1.id;
   }
}
