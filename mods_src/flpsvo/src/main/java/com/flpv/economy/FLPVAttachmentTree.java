package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.data.FLPVTeam;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class FLPVAttachmentTree {
   public static final String PREFIX = "att:";
   public static final int KIND_SIGHT = 0;
   public static final int KIND_MUZZLE = 1;
   public static final int KIND_GRIP = 2;
   public static final int KIND_LASER = 3;
   public static final int KIND_MAG = 4;
   public static final int KIND_STOCK = 5;
   public static final String[] KIND_LABEL = new String[]{"ПРИЦЕЛ", "ДУЛО", "РУКОЯТЬ", "ЛЦУ", "МАГАЗИН", "ПРИКЛАД"};
   public static final List<FLPVAttachmentTree.Att> TABLE = List.of(
      new FLPVAttachmentTree.Att("tacz:sight_okp7", 0, 1, "Коллиматор ОКП-7"),
      new FLPVAttachmentTree.Att("tacz:sight_t1", 0, 1, "Красная точка T1"),
      new FLPVAttachmentTree.Att("tacz:sight_fastfire_rifle", 0, 1, "Красная точка FastFire"),
      new FLPVAttachmentTree.Att("tacz:sight_exp3", 0, 2, "Голографический EXP3"),
      new FLPVAttachmentTree.Att("tacz:sight_coyote", 0, 2, "Коллиматор Coyote"),
      new FLPVAttachmentTree.Att("tacz:sight_acro_rifle", 0, 2, "Красная точка Acro"),
      new FLPVAttachmentTree.Att("tacz:sight_552", 0, 2, "Коллиматор 552"),
      new FLPVAttachmentTree.Att("tacz:scope_acog_ta31", 0, 3, "Оптика ACOG TA31"),
      new FLPVAttachmentTree.Att("tacz:scope_lpvo_1_6", 0, 3, "Оптика LPVO 1-6x"),
      new FLPVAttachmentTree.Att("tacz:scope_hamr", 0, 3, "Оптика HAMR"),
      new FLPVAttachmentTree.Att("tacz:scope_elcan_4x", 0, 4, "Оптика ELCAN 4x"),
      new FLPVAttachmentTree.Att("tacz:scope_standard_8x", 0, 4, "Оптика 8x"),
      new FLPVAttachmentTree.Att("tacz:scope_mk5hd", 0, 4, "Оптика Mk5 HD"),
      new FLPVAttachmentTree.Att("tacz:muzzle_brake_pioneer", 1, 1, "Пламегаситель Pioneer A3"),
      new FLPVAttachmentTree.Att("tacz:muzzle_brake_cyclone_d2", 1, 1, "Пламегаситель Cyclone D2"),
      new FLPVAttachmentTree.Att("tacz:muzzle_brake_cthulhu", 1, 2, "Пламегаситель Cthulhu K7"),
      new FLPVAttachmentTree.Att("tacz:muzzle_brake_trex", 1, 2, "Пламегаситель T-Rex"),
      new FLPVAttachmentTree.Att("tacz:muzzle_compensator_trident", 1, 2, "Компенсатор Trident"),
      new FLPVAttachmentTree.Att("tacz:muzzle_silencer_ursus", 1, 3, "Глушитель Ursus"),
      new FLPVAttachmentTree.Att("tacz:muzzle_silencer_phantom_s1", 1, 4, "Глушитель Phantom-S1"),
      new FLPVAttachmentTree.Att("hare:muzzle_silencer_cs5", 1, 1, "Глушитель McMillan CS5", "both"),
      new FLPVAttachmentTree.Att("tacz:grip_vertical_military", 2, 1, "Рукоять вертикальная"),
      new FLPVAttachmentTree.Att("tacz:grip_magpul_afg_2", 2, 2, "Рукоять AFG-2"),
      new FLPVAttachmentTree.Att("tacz:laser_peq15", 3, 1, "ЛЦУ PEQ-15"),
      new FLPVAttachmentTree.Att("tacz:laser_compact", 3, 2, "ЛЦУ компактный"),
      new FLPVAttachmentTree.Att("tacz:extended_mag_1", 4, 1, "Расширенный магазин I"),
      new FLPVAttachmentTree.Att("tacz:extended_mag_2", 4, 2, "Расширенный магазин II"),
      new FLPVAttachmentTree.Att("tacz:extended_mag_3", 4, 3, "Расширенный магазин III"),
      new FLPVAttachmentTree.Att("maxstuff:scope_pso1_ak", 0, 3, "Оптика ПСО-1", "red"),
      new FLPVAttachmentTree.Att("tacz:oem_stock_light", 5, 1, "Приклад лёгкий"),
      new FLPVAttachmentTree.Att("tacz:oem_stock_tactical", 5, 2, "Приклад тактический"),
      new FLPVAttachmentTree.Att("maxstuff:stock_ak_ar", 5, 2, "Приклад АК/АР (в игре: AK12 Stock)"),
      new FLPVAttachmentTree.Att("tacz:stock_ak12", 5, 3, "Приклад АК-12 (в игре: AK-12 Regular Stock)")
   );
   public static final Set<String> THERMAL = Set.of("tacz:sight_infitac_fmp13", "tacz:scope_reap_ir", "tacz:scope_xl50");
   public static final List<String> ROUND83 = List.of(
      "maxstuff:scope_pso1_ak", "tacz:oem_stock_light", "tacz:oem_stock_tactical", "maxstuff:stock_ak_ar", "tacz:stock_ak12"
   );
   public static final List<String> ROUND112 = List.of("tacz:muzzle_brake_cyclone_d2", "tacz:muzzle_brake_cthulhu", "tacz:muzzle_brake_trex");
   public static final List<String> ROUND167 = List.of("tacz:sight_infitac_fmp13", "tacz:scope_reap_ir", "tacz:scope_xl50");
   public static final List<String> ROUND256 = List.of("hare:muzzle_silencer_cs5");
   public static final String PMC = "pmc";
   public static final String BOTH = "both";
   private static final Pattern ATTACHMENT_ID = Pattern.compile("AttachmentId\\s*:\\s*\"([^\"]+)\"");
   private static final long CACHE_MS = 60000L;
   private static long cacheAt;
   private static final Map<String, int[]> COMPAT = new HashMap<>();

   public static boolean thermal(String var0) {
      String var1 = idOf(var0);
      return var1 != null && THERMAL.contains(var1);
   }

   public static String renamed(String var0) {
      if ("Приклад АК/АР".equals(var0)) {
         return "Приклад АК/АР (в игре: AK12 Stock)";
      } else {
         return "Приклад АК-12".equals(var0) ? "Приклад АК-12 (в игре: AK-12 Regular Stock)" : var0;
      }
   }

   public static boolean pmcOnly(String var0) {
      FLPVAttachmentTree.Att var1 = att(var0);
      return var1 != null && "pmc".equals(var1.side());
   }

   private FLPVAttachmentTree() {
   }

   public static Map<String, Integer> defaultPoints() {
      HashMap var0 = new HashMap();

      for (FLPVAttachmentTree.Att var2 : TABLE) {
         var0.put(var2.id(), var2.points());
      }

      return var0;
   }

   public static String idOf(String var0) {
      if (var0 == null) {
         return null;
      } else {
         Matcher var1 = ATTACHMENT_ID.matcher(var0);
         return var1.find() ? var1.group(1).toLowerCase(Locale.ROOT) : null;
      }
   }

   public static FLPVAttachmentTree.Att att(String var0) {
      if (var0 == null) {
         return null;
      } else {
         for (FLPVAttachmentTree.Att var2 : TABLE) {
            if (var2.id().equals(var0)) {
               return var2;
            }
         }

         return null;
      }
   }

   public static int points(String var0) {
      if (var0 == null) {
         return 0;
      } else {
         Map var1 = FLPVResearch.config().attachmentPoints;
         Integer var2 = var1 == null ? null : (Integer)var1.get(var0);
         return var2 == null ? 0 : Math.max(0, var2);
      }
   }

   public static int kindOf(String var0) {
      FLPVAttachmentTree.Att var1 = att(var0);
      if (var1 != null) {
         return var1.kind();
      } else {
         String var2 = var0 == null ? "" : var0.toLowerCase(Locale.ROOT);
         if (var2.contains("silenc") || var2.contains("muzzle") || var2.contains("brake") || var2.contains("compens")) {
            return 1;
         } else if (var2.contains("grip")) {
            return 2;
         } else if (var2.contains("laser") || var2.contains("peq")) {
            return 3;
         } else if (var2.contains("mag")) {
            return 4;
         } else {
            return var2.contains("stock") ? 5 : 0;
         }
      }
   }

   public static synchronized void clearCache() {
      COMPAT.clear();
      cacheAt = 0L;
   }

   public static synchronized int[] compat(String var0) {
      long var1 = System.currentTimeMillis();
      if (var1 - cacheAt > 60000L) {
         COMPAT.clear();
         cacheAt = var1;
      }

      if (COMPAT.containsKey(var0)) {
         return COMPAT.get(var0);
      } else {
         int[] var3 = count(var0);
         COMPAT.put(var0, var3);
         return var3;
      }
   }

   private static int[] count(String var0) {
      try {
         ResourceLocation var1 = new ResourceLocation("tacz", "modern_kinetic_gun");
         ResourceLocation var2 = new ResourceLocation("tacz", "attachment");
         if (BuiltInRegistries.ITEM.containsKey(var1) && BuiltInRegistries.ITEM.containsKey(var2)) {
            ItemStack var3 = new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(var2));
            var3.getOrCreateTag().putString("AttachmentId", var0);
            int[] var4 = new int[2];
            int var5 = 0;

            for (FLPVArsenal.Gun var7 : FLPVArsenal.GUNS) {
               ResourceLocation var8 = ResourceLocation.tryParse(var7.gunId());
               if (var8 != null && !TimelessAPI.getCommonGunIndex(var8).isEmpty()) {
                  var5++;
                  ItemStack var9 = new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(var1));
                  var9.getOrCreateTag().putString("GunId", var7.gunId());
                  IGun var10 = IGun.getIGunOrNull(var9);
                  if (var10 != null && var10.allowAttachment(var9, var3)) {
                     var4["red".equalsIgnoreCase(var7.side()) ? 0 : 1]++;
                  }
               }
            }

            return var5 == 0 ? null : var4;
         } else {
            return null;
         }
      } catch (Throwable var11) {
         FLPV.LOGGER.warn("Attachment tree: cannot ask TACZ about {}: {}", var0, var11.toString());
         return null;
      }
   }

   public static boolean offeredTo(FLPVTeam var0, String var1) {
      int[] var2 = compat(var1);
      FLPVAttachmentTree.Att var3 = att(var1);
      if (var3 != null && "pmc".equals(var3.side())) {
         return false;
      } else if (var3 != null && "both".equals(var3.side())) {
         return var2 == null || var2[0] + var2[1] > 0;
      } else if (var3 != null && !var3.side().isEmpty()) {
         return !var3.side().equalsIgnoreCase(var0 == FLPVTeam.RED ? "red" : "blue") ? false : var2 == null || var2[var0 == FLPVTeam.RED ? 0 : 1] > 0;
      } else if (var2 == null) {
         return true;
      } else {
         return kindOf(var1) != 0 ? var2[var0 == FLPVTeam.RED ? 0 : 1] > 0 : var2[0] > 0 && var2[1] > 0;
      }
   }

   public static List<String> report() {
      ArrayList var0 = new ArrayList();

      for (FLPVAttachmentTree.Att var2 : TABLE) {
         int[] var3 = compat(var2.id());
         int var4 = points(var2.id());
         String var5 = var3 == null ? "TACZ не знает пушек" : "РФ " + var3[0] + " пушек, НАТО " + var3[1];
         boolean var6 = "pmc".equals(var2.side())
            || var3 == null
            || "both".equals(var2.side()) && var3[0] + var3[1] > 0
            || (
               !var2.side().isEmpty()
                  ? var3["red".equals(var2.side()) ? 0 : 1] > 0
                  : (var2.kind() == 0 ? var3[0] > 0 && var3[1] > 0 : var3[0] > 0 || var3[1] > 0)
            );
         var0.add(KIND_LABEL[var2.kind()] + " · " + var2.name() + " · " + var4 + " оч. · " + var5 + (var6 ? "" : " · СКРЫТ"));
      }

      return var0;
   }

   public record Att(String id, int kind, int points, String name, String side) {
      public Att(String var1, int var2, int var3, String var4) {
         this(var1, var2, var3, var4, "");
      }

      public String lineId() {
         return "att:" + this.id.substring(this.id.indexOf(58) + 1);
      }
   }
}
