package com.flpv.ivf;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;

public final class IvfRules {
   public static final String REGISTRY = "ivf";
   public static final String KIT_PREFIX = "ivf|";
   public static final int MAX_NAME = 28;

   private IvfRules() {
   }

   public static boolean isIvfRegistry(String var0) {
      return var0 != null && var0.equalsIgnoreCase("ivf");
   }

   public static Map<String, List<String>> defaultReplaces() {
      LinkedHashMap var0 = new LinkedHashMap();
      var0.put("humvee", new ArrayList<>(List.of("qmp_n:humvee")));
      var0.put("tigr", new ArrayList<>(List.of("qmp_s:gaz_tiger")));
      var0.put("maxxpro", new ArrayList<>(List.of("qmp_n:maxxpro")));
      return var0;
   }

   public static boolean qmpHidden(String var0, boolean var1, boolean var2, boolean var3, boolean var4, Set<String> var5, Map<String, List<String>> var6) {
      if (var0 == null || !var1 || !var3) {
         return false;
      } else if (var2) {
         return true;
      } else if (var4 && var6 != null && var5 != null) {
         String var7 = var0.toLowerCase(Locale.ROOT);

         for (Entry<String, List<String>> var9 : var6.entrySet()) {
            if (var9.getKey() != null && var5.contains(var9.getKey().toLowerCase(Locale.ROOT)) && var9.getValue() != null) {
               for (String var11 : var9.getValue()) {
                  if (var11 != null && !var11.isBlank() && var7.startsWith(var11.toLowerCase(Locale.ROOT))) {
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static String clipName(String var0) {
      if (var0 == null) {
         return "";
      } else {
         String var1 = var0.trim();
         if (var1.length() <= 28) {
            return var1;
         } else {
            int var2 = 28;
            if (Character.isHighSurrogate(var1.charAt(var2 - 1))) {
               var2--;
            }

            return var1.substring(0, var2).trim();
         }
      }
   }

   public static String kitKey(String var0) {
      return "ivf|" + var0;
   }

   public static boolean isIvfKitKey(String var0) {
      return var0 != null && var0.startsWith("ivf|") && var0.length() > "ivf|".length();
   }

   public static String kitIdOf(String var0) {
      return isIvfKitKey(var0) ? var0.substring("ivf|".length()) : null;
   }

   public static List<String> kitIds(List<String> var0) {
      ArrayList var1 = new ArrayList();
      if (var0 == null) {
         return var1;
      } else {
         for (String var3 : var0) {
            String var4 = kitIdOf(var3);
            if (var4 != null && !var1.contains(var4)) {
               var1.add(var4);
            }
         }

         return var1;
      }
   }

   public static List<String> kitKeys(Collection<String> var0) {
      ArrayList var1 = new ArrayList();
      if (var0 == null) {
         return var1;
      } else {
         for (String var3 : var0) {
            if (var3 != null && !var3.isBlank() && !var1.contains(kitKey(var3))) {
               var1.add(kitKey(var3));
            }
         }

         return var1;
      }
   }

   public static String priceClass(String var0) {
      String var1 = var0 == null ? "" : var0.trim().toUpperCase(Locale.ROOT);

      return switch (var1) {
         case "APC", "ARMORED", "ARMOURED" -> "armored";
         case "TRUCK" -> "truck";
         default -> "light";
      };
   }

   public static String entrySide(String var0) {
      String var1 = var0 == null ? "" : var0.trim().toLowerCase(Locale.ROOT);
      return !var1.equals("blue") && !var1.equals("red") ? "any" : var1;
   }

   public static boolean sideServes(String var0, String var1) {
      String var2 = var0 == null ? "any" : var0.toLowerCase(Locale.ROOT);
      return var2.isEmpty() || var2.equals("any") || var2.equals(var1);
   }

   public static String entryId(String var0) {
      return "veh:ivf:" + var0;
   }

   public static String itemId(String var0) {
      return "ivf:" + var0;
   }

   public static String modelOfItemId(String var0) {
      return var0 != null && var0.startsWith("ivf:") && var0.length() > "ivf".length() + 1 ? var0.substring("ivf".length() + 1) : null;
   }
}
