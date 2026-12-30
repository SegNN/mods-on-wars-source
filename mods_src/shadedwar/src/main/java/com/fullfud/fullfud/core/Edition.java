package com.fullfud.fullfud.core;

public final class Edition {
   public static final boolean CURSEFORGE = Edition.class.getResource("/fullfud_curseforge_edition") != null;

   private Edition() {
   }

   public static String name(String name, String curseforgeName) {
      return CURSEFORGE ? curseforgeName : name;
   }
}
