package com.flpv.look;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class HairStyles {
   public static final String UNIFORM = "";
   public static final String NO_BOW = "";
   public static final int BOW_COLOUR = 10235701;
   public static final int FACES = 4;
   public static final int[] BOW_SWATCHES = new int[]{10235701, 12150138, 13208124, 14271098, 6191685, 4161402, 4087690, 7032454, 14801096, 2499103};
   private static final Map<String, HairStyles.Style> STYLES = new LinkedHashMap<>();
   private static final Map<String, HairStyles.Bow> BOWS = new LinkedHashMap<>();
   private static final Map<String, HairStyles.Beard> BEARDS = new LinkedHashMap<>();
   private static final List<HairStyles.Style> WOMEN = of(true);
   private static final List<HairStyles.Style> MEN = of(false);
   public static final int UNIFORM_ROW = STYLES.size();
   private static final List<HairStyles.Bow> ALL_BOWS = Collections.unmodifiableList(new ArrayList<>(BOWS.values()));
   private static final List<HairStyles.Beard> ALL_BEARDS;

   private HairStyles() {
   }

   private static void woman(String var0, boolean var1, boolean var2) {
      STYLES.put(var0, new HairStyles.Style(var0, true, var1, var2, STYLES.size()));
   }

   private static void man(String var0, boolean var1) {
      STYLES.put(var0, new HairStyles.Style(var0, false, var1, false, STYLES.size()));
   }

   private static void bow(String var0, boolean var1) {
      BOWS.put(var0, new HairStyles.Bow(var0, var1));
   }

   private static List<HairStyles.Style> of(boolean var0) {
      ArrayList var1 = new ArrayList();

      for (HairStyles.Style var3 : STYLES.values()) {
         if (var3.female == var0) {
            var1.add(var3);
         }
      }

      return Collections.unmodifiableList(var1);
   }

   public static List<HairStyles.Style> styles(boolean var0) {
      return var0 ? WOMEN : MEN;
   }

   public static List<HairStyles.Bow> bows() {
      return ALL_BOWS;
   }

   public static List<HairStyles.Beard> beards() {
      return ALL_BEARDS;
   }

   public static HairStyles.Beard beard(String var0) {
      return var0 == null ? null : BEARDS.get(var0);
   }

   public static HairStyles.Style style(String var0) {
      return var0 == null ? null : STYLES.get(var0);
   }

   public static HairStyles.Bow bow(String var0) {
      return var0 == null ? null : BOWS.get(var0);
   }

   static String knownStyle(String var0) {
      return style(var0) == null ? "" : var0;
   }

   static String knownBeard(String var0) {
      return beard(var0) == null ? "" : var0;
   }

   static String knownBow(String var0) {
      return bow(var0) == null ? "" : var0;
   }

   static {
      woman("bob", false, false);
      woman("bob_fringe", false, false);
      woman("long", true, true);
      woman("hime", true, true);
      woman("half", true, true);
      woman("high_tail", true, true);
      woman("low_tail", true, true);
      woman("twin_tails", false, true);
      woman("braid", true, true);
      woman("two_braids", false, true);
      woman("side_tail", false, true);
      woman("wavy", true, true);
      woman("bun", true, false);
      woman("pixie", false, false);
      man("m_zero", false);
      man("m_crew", false);
      man("m_fade", false);
      man("m_side_part", false);
      man("m_slick", false);
      man("m_messy", false);
      man("m_curtain", false);
      man("m_long", false);
      man("m_mullet", true);
      man("m_curls", false);
      man("m_mohawk", false);
      man("m_tail", true);
      man("m_man_bun", true);
      man("m_bald", false);
      bow("big", true);
      bow("side", false);
      bow("two", false);
      bow("band", false);
      bow("band_bow", false);
      bow("ears", false);
      bow("ribbon", true);
      bow("tie", true);
      bow("clip", false);
      bow("flower", false);
      BEARDS.put("none", new HairStyles.Beard("none", -1));

      for (String var3 : new String[]{"stubble", "mustache", "horseshoe", "goatee", "burns", "skipper", "short", "full", "long", "viking"}) {
         BEARDS.put(var3, new HairStyles.Beard(var3, UNIFORM_ROW + BEARDS.size()));
      }

      ALL_BEARDS = Collections.unmodifiableList(new ArrayList<>(BEARDS.values()));
   }

   public record Beard(String id, int row) {
      public String langKey() {
         return "flpv.beard." + this.id;
      }
   }

   public record Bow(String id, boolean back) {
      public String langKey() {
         return "flpv.bow." + this.id;
      }
   }

   public record Style(String id, boolean female, boolean back, boolean low, int row) {
      public String langKey() {
         return "flpv.hair." + this.id;
      }
   }
}
