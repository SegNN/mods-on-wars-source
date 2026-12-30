package ivf.forge.vehicle;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class BulletCalibre {
   public static final Map<String, Double> TABLE = Map.ofEntries(
      Map.entry("tacz:545x39", 5.45),
      Map.entry("tacz:556x45", 5.56),
      Map.entry("tacz:57x28", 5.7),
      Map.entry("tacz:58x42", 5.8),
      Map.entry("tacz:46x30", 4.6),
      Map.entry("tacz:762x25", 7.62),
      Map.entry("tacz:762x39", 7.62),
      Map.entry("tacz:762x54", 7.62),
      Map.entry("tacz:792x57", 7.92),
      Map.entry("tacz:68x51fury", 6.8),
      Map.entry("tacz:308", 7.62),
      Map.entry("tacz:30_06", 7.62),
      Map.entry("tacz:338", 8.6),
      Map.entry("tacz:357mag", 9.1),
      Map.entry("tacz:45acp", 11.43),
      Map.entry("tacz:45_70", 11.6),
      Map.entry("tacz:50ae", 12.7),
      Map.entry("tacz:500mag", 12.7),
      Map.entry("tacz:50bmg", 12.7),
      Map.entry("tacz:9mm", 9.0),
      Map.entry("tacz:12g", 8.4),
      Map.entry("tacz:22wmr", 5.7),
      Map.entry("tacz:40mm", 40.0),
      Map.entry("tacz:rpg_rocket", 85.0),
      Map.entry("ea:10mm", 10.0),
      Map.entry("ea:127x55", 12.7),
      Map.entry("ea:17hmr", 4.4),
      Map.entry("ea:20g", 7.6),
      Map.entry("ea:223remington", 5.56),
      Map.entry("ea:22hornet", 5.7),
      Map.entry("ea:22lr", 5.6),
      Map.entry("ea:300blk", 7.62),
      Map.entry("ea:300winmag", 7.62),
      Map.entry("ea:32acp", 7.65),
      Map.entry("ea:357sig", 9.0),
      Map.entry("ea:366tkm", 9.5),
      Map.entry("ea:380auto", 9.0),
      Map.entry("ea:408cheytac", 10.4),
      Map.entry("ea:40sw", 10.2),
      Map.entry("ea:410bore", 6.9),
      Map.entry("ea:416barrett", 10.6),
      Map.entry("ea:44magnum", 10.9),
      Map.entry("ea:44special", 10.9),
      Map.entry("ea:454casull", 11.5),
      Map.entry("ea:458hamr", 11.6),
      Map.entry("ea:458socom", 11.6),
      Map.entry("ea:4g", 9.1),
      Map.entry("ea:500sw", 12.7),
      Map.entry("ea:50beowulf", 12.7),
      Map.entry("ea:545x39", 5.45),
      Map.entry("ea:556x30", 5.56),
      Map.entry("ea:602x41", 6.02),
      Map.entry("ea:65creedmoor", 6.5),
      Map.entry("ea:68tvcm", 6.8),
      Map.entry("ea:75fk", 7.5),
      Map.entry("ea:792x33", 7.92),
      Map.entry("ea:792x57", 7.92),
      Map.entry("ea:9x18", 9.2),
      Map.entry("ea:9x21", 9.0),
      Map.entry("ea:9x39", 9.0)
   );
   private static final Pattern METRIC = Pattern.compile("(\\d{1,3})x\\d+");
   private static final Pattern MILLIMETRES = Pattern.compile("(\\d{1,2})mm");
   private static final Pattern GAUGE = Pattern.compile("\\d+(g|ga|gauge|bore)\\b");
   private static final Pattern INCH = Pattern.compile("^(\\d{2,3})(?!\\d)");
   private static final Map<String, Double> READ = new ConcurrentHashMap<>();
   public static final Map<String, Double> ARMOUR = Map.of("tacz:50bmg", 12.7, "ea:416barrett", 12.7, "ea:950jdj", 12.7);
   private static final Pattern CASED = Pattern.compile("(\\d{1,3}(?:\\.\\d)?)x(\\d{2,3})");
   private static final Map<String, Double> READ_ARMOUR = new ConcurrentHashMap<>();

   private BulletCalibre() {
   }

   public static double of(String ammo, double damage) {
      if (ammo != null) {
         Double known = TABLE.get(ammo);
         if (known != null) {
            return known;
         }

         double read = READ.computeIfAbsent(ammo, BulletCalibre::read);
         if (Double.isFinite(read)) {
            return read;
         }
      }

      return byDamage(damage);
   }

   static double read(String ammo) {
      String path = ammo.substring(ammo.indexOf(58) + 1).toLowerCase(Locale.ROOT);
      Matcher m = METRIC.matcher(path);
      if (m.find()) {
         int d = Integer.parseInt(m.group(1));
         return d >= 100 ? (d < 200 ? d / 10.0 : d / 100.0) : (d >= 40 ? d / 10.0 : d);
      } else {
         m = MILLIMETRES.matcher(path);
         if (m.find()) {
            return Integer.parseInt(m.group(1));
         } else if (GAUGE.matcher(path).find()) {
            return 8.4;
         } else {
            m = INCH.matcher(path);
            if (m.find()) {
               int d = Integer.parseInt(m.group(1));
               return Math.max(4.0, Math.min(16.0, (d >= 100 ? d / 1000.0 : d / 100.0) * 25.4));
            } else {
               return Double.NaN;
            }
         }
      }
   }

   public static double armour(String ammo, double damage) {
      if (ammo != null) {
         Double known = ARMOUR.get(ammo);
         return known != null ? known : READ_ARMOUR.computeIfAbsent(ammo, BulletCalibre::readArmour);
      } else {
         return Double.isFinite(damage) && damage >= 50.0 ? 12.7 : 0.0;
      }
   }

   static double readArmour(String ammo) {
      String path = ammo.substring(ammo.indexOf(58) + 1).toLowerCase(Locale.ROOT);
      if (!path.contains("bmg") && !path.contains("barrett")) {
         Matcher m = CASED.matcher(path);

         while (m.find()) {
            double d = Double.parseDouble(m.group(1));
            if (d >= 100.0) {
               d /= 10.0;
            }

            if (Integer.parseInt(m.group(2)) >= 90 && d >= 12.5 && d <= 40.0) {
               return d;
            }
         }

         return 0.0;
      } else {
         return 12.7;
      }
   }

   public static double byDamage(double damage) {
      if (!Double.isFinite(damage) || damage < 8.0) {
         return 5.56;
      } else if (damage < 30.0) {
         return 7.62;
      } else {
         return damage < 50.0 ? 8.6 : 12.7;
      }
   }
}
