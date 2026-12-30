package com.flpv.heads;

public enum HeadSide {
   ALL("all", 0),
   RED("red", 1),
   BLUE("blue", 2);

   public final String key;
   public final int id;

   private HeadSide(String var3, int var4) {
      this.key = var3;
      this.id = var4;
   }

   public static HeadSide byId(int var0) {
      for (HeadSide var4 : values()) {
         if (var4.id == var0) {
            return var4;
         }
      }

      return null;
   }

   public static HeadSide byKey(String var0) {
      for (HeadSide var4 : values()) {
         if (var4.key.equals(var0)) {
            return var4;
         }
      }

      return null;
   }

   public static HeadSide pick(HeadSide var0, boolean var1, boolean var2, boolean var3) {
      if (var0 == RED && var1) {
         return RED;
      } else if (var0 == BLUE && var2) {
         return BLUE;
      } else {
         return var3 ? ALL : null;
      }
   }
}
