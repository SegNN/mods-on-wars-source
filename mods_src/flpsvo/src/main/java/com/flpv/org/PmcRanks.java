package com.flpv.org;

public final class PmcRanks {
   public static final String[] NAMES = new String[]{"Новичок", "Боец", "Старший боец", "Сержант", "Лейтенант", "Капитан", "Майор"};
   public static final int MAX = NAMES.length - 1;
   public static final String LEADER = "Командир";

   private PmcRanks() {
   }

   public static String name(int var0) {
      return NAMES[Math.max(0, Math.min(MAX, var0))];
   }
}
