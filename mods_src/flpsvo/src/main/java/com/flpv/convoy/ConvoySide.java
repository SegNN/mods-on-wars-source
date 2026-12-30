package com.flpv.convoy;

public enum ConvoySide {
   USA("usa", "НАТО"),
   ISIL("isil", "РФ");

   private final String id;
   private final String title;

   private ConvoySide(String var3, String var4) {
      this.id = var3;
      this.title = var4;
   }

   public String id() {
      return this.id;
   }

   public String title() {
      return this.title;
   }

   public static ConvoySide byId(String var0) {
      if (var0 == null) {
         return null;
      } else {
         for (ConvoySide var4 : values()) {
            if (var4.id.equalsIgnoreCase(var0.trim()) || var4.title.equalsIgnoreCase(var0.trim())) {
               return var4;
            }
         }

         return null;
      }
   }
}
