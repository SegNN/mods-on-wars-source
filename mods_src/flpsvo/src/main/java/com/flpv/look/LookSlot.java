package com.flpv.look;

public enum LookSlot {
   HEAD("head"),
   FACE("face"),
   BACK("back");

   public static final LookSlot[] ALL = values();
   public static final int COUNT = ALL.length;
   public final String key;

   private LookSlot(String var3) {
      this.key = var3;
   }

   public String langKey() {
      return "flpv.look.slot." + this.key;
   }
}
