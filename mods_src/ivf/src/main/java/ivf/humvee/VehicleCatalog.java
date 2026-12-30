package ivf.humvee;

import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheelMount;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class VehicleCatalog {
   private static final List<String> FAMILIES = List.of(
      "humvee",
      "tigr",
      "maxxpro",
      "m939",
      "toyota",
      "pitbike",
      "scout",
      "merc230",
      "fordmustang69",
      "quad",
      "brdm2",
      "ural4320",
      "btr80",
      "ural4320_s60",
      "uaz469",
      "uaz452",
      "vaz2107",
      "paz3205",
      "gazelle",
      "landcruiser",
      "suburban",
      "varta",
      "sprutb",
      "kamaz4350",
      "scorpion",
      "bm21",
      "himars"
   );
   private static final List<HumveeVariant> ORDER;
   private static final Map<String, HumveeVariant> BY_ID = new LinkedHashMap<>();
   private static final Map<String, double[]> SIZES = new ConcurrentHashMap<>();

   private VehicleCatalog() {
   }

   public static List<String> modelIds() {
      return List.copyOf(BY_ID.keySet());
   }

   public static Optional<HumveeVariant> variant(String modelId) {
      return Optional.ofNullable(modelId == null ? null : BY_ID.get(modelId));
   }

   private static HumveeVariant require(String modelId) {
      return variant(modelId).orElseThrow(() -> new IllegalArgumentException("Unknown IVF model id: " + modelId));
   }

   public static String name(String modelId) {
      return nameRu(require(modelId));
   }

   public static String nameRu(HumveeVariant v) {
      return switch (v) {
         case M1167 -> "HMMWV M1167A1";
         case M1167_M2 -> "HMMWV M1167A1 · M2 Browning";
         case M1167_DSHK -> "HMMWV M1167A1 · ДШК";
         case M1167_MK19 -> "HMMWV M1167A1 · Mk 19";
         case M1167_CROWS -> "HMMWV M1167A1 · M2 CROWS";
         case M1036_TOW -> "HMMWV M1036 · BGM-71 TOW";
         case M1114 -> "HMMWV M1114";
         case M1114_M2 -> "HMMWV M1114 · M2 Browning";
         case M1114_DSHK -> "HMMWV M1114 · ДШК";
         case M1114_MK19 -> "HMMWV M1114 · Mk 19";
         case M1114_CROWS -> "HMMWV M1114 · M2 CROWS";
         case M1046_TOW -> "HMMWV M1046 · BGM-71 TOW";
         case M939 -> "Грузовик M939 (5 т, 6x6)";
         case TOYOTA -> "Пикап Toyota";
         case TIGR_M -> "Тигр-М «Арбалет-ДМ»";
         case TIGR_M1 -> "ГАЗ-233014 Тигр-М";
         case MAXXPRO -> "Navistar MaxxPro";
         case MAXXPRO_M2 -> "MaxxPro · M2 Browning";
         case MAXXPRO_DSHK -> "MaxxPro · ДШК";
         case MAXXPRO_MK19 -> "MaxxPro · Mk 19";
         case PITBIKE -> "Питбайк 125";
         case SCOUT -> "Внедорожник Scout";
         case MERC230 -> "Седан Mercedes-Benz 230";
         case FORDMUSTANG69 -> "Ford Mustang 1969";
         case QUAD -> "Квадроцикл";
         case BRDM2 -> "БРДМ-2";
         case URAL4320 -> "Урал-4320";
         case BTR80UP -> "БТР-80УП";
         case URAL4320_S60 -> "Урал-4320 · С-60 57 мм";
         case UAZ469 -> "УАЗ-469";
         case UAZ452 -> "УАЗ-452 «Буханка»";
         case VAZ2107 -> "ВАЗ-2107";
         case PAZ3205 -> "Автобус ПАЗ-3205";
         case GAZELLE -> "ГАЗель (маршрутка)";
         case LANDCRUISER -> "Toyota Land Cruiser 80";
         case SUBURBAN -> "Chevrolet Suburban";
         case BTR80A -> "БТР-80А";
         case VARTA -> "Бронеавтомобиль «Варта»";
         case VARTA_DSHK -> "«Варта» · ДШК";
         case VARTA_M2 -> "«Варта» · M2 Browning";
         case VARTA_MK19 -> "«Варта» · Mk 19";
         case SPRUTB -> "2А45М «Спрут-Б»";
         case KAMAZ4350 -> "КамАЗ-4350";
         case SCORPION_AGS -> "Скорпион ЛТА-2Б · АГС";
         case SCORPION_KORD -> "Скорпион ЛТА-2Б · Корд";
         case BM21 -> "БМ-21 «Град»";
         case HIMARS -> "M142 HIMARS";
      };
   }

   public static String family(String modelId) {
      return require(modelId).family();
   }

   public static String vehicleClass(String modelId) {
      HumveeVariant v = require(modelId);
      String var2 = v.family();

      return switch (var2) {
         case "m939", "ural4320", "ural4320_s60", "paz3205", "kamaz4350", "bm21", "himars" -> "TRUCK";
         case "tigr", "maxxpro", "brdm2", "btr80", "varta", "sprutb", "scorpion" -> "APC";
         case "humvee" -> v.armored() ? "APC" : "LIGHT";
         default -> "LIGHT";
      };
   }

   public static String side(String modelId) {
      String var1 = require(modelId).family();

      return switch (var1) {
         case "tigr", "brdm2", "ural4320", "btr80", "ural4320_s60", "paz3205", "sprutb", "kamaz4350", "scorpion", "bm21" -> "red";
         case "toyota", "pitbike", "scout", "merc230", "fordmustang69", "quad", "uaz469", "uaz452", "vaz2107", "gazelle", "landcruiser", "suburban" -> "both";
         default -> "blue";
      };
   }

   public static int seats(String modelId) {
      return require(modelId).seats().size();
   }

   public static double[] size(String modelId) {
      return (double[])SIZES.computeIfAbsent(modelId, id -> measure(require(id))).clone();
   }

   public static String icon(String modelId) {
      return "ivf:textures/item/" + require(modelId).id() + ".png";
   }

   public static Optional<HumveeVariant> legacyItemVariant(String path) {
      if (path == null) {
         return Optional.empty();
      } else {
         for (HumveeLivery paint : HumveeLivery.values()) {
            String suffix = "_" + paint.id();
            if (paint != HumveeLivery.GREEN && paint.humveeAtlas() && path.endsWith(suffix)) {
               String base = path.substring(0, path.length() - suffix.length());
               return HumveeVariant.humvees().stream().filter(v -> v.id().equals(base)).findFirst();
            }
         }

         return Optional.empty();
      }
   }

   public static List<String> paintIds(String modelId) {
      return require(modelId).paints().stream().map(VehiclePaints.Paint::id).toList();
   }

   public static String paintName(String modelId, String paintId) {
      return paint(modelId, paintId).nameRu();
   }

   public static String paintTexture(String modelId, String paintId) {
      return paint(modelId, paintId).texture();
   }

   private static VehiclePaints.Paint paint(String modelId, String paintId) {
      HumveeVariant v = require(modelId);
      return VehiclePaints.paint(v.family(), paintId).orElseThrow(() -> new IllegalArgumentException("Paint " + paintId + " does not exist for " + modelId));
   }

   public static List<String> kitIds(String modelId) {
      return require(modelId).kits().stream().map(VehicleKit::id).toList();
   }

   public static String kitName(String kitId) {
      return VehicleKit.parse(kitId).orElseThrow(() -> new IllegalArgumentException("Unknown kit " + kitId)).nameRu();
   }

   public static String kitIvPartId(String kitId) {
      return VehicleKit.parse(kitId).map(VehicleKit::ivPartId).orElse("");
   }

   private static double[] measure(HumveeVariant v) {
      double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
      double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};
      if (v.custom()) {
         boolean thin = !v.family().equals("m939") && !v.family().equals("toyota");

         for (ShapeChild c : v.cube().hullShapes()) {
            if (c.shape() instanceof ShapeSpec.Box box) {
               for (int sx = -1; sx <= 1; sx += 2) {
                  for (int sy = -1; sy <= 1; sy += 2) {
                     for (int sz = -1; sz <= 1; sz += 2) {
                        grow(
                           lo,
                           hi,
                           c.position().add(c.rotation().rotate(new Vec3(sx * box.halfExtents().x(), sy * box.halfExtents().y(), sz * box.halfExtents().z())))
                        );
                     }
                  }
               }
            } else if (c.shape() instanceof ConvexPolyhedron p && (!thin || !(p.volume() < 0.001) && !pole(p))) {
               for (Vec3 point : p.vertices()) {
                  grow(lo, hi, c.position().add(c.rotation().rotate(point)));
               }
            }
         }
      } else {
         for (QmpHumveeGeometry.Solid s : HumveeSpec.solids(v)) {
            if (!(s.shape().volume() < 0.001)) {
               for (Vec3 point : s.shape().vertices()) {
                  grow(lo, hi, point);
               }
            }
         }
      }

      double groundY = 1.0E9;

      for (WheelMount w : HumveeSpec.definition("catalog", v).wheels()) {
         groundY = Math.min(groundY, w.hub().y() - w.radius());
         grow(lo, hi, new Vec3(w.hub().x() + Math.signum(w.hub().x()) * w.width() / 2.0, w.hub().y() + w.radius(), w.hub().z() + w.radius()));
         grow(lo, hi, new Vec3(w.hub().x() - Math.signum(w.hub().x()) * w.width() / 2.0, w.hub().y() - w.radius(), w.hub().z() - w.radius()));
      }

      lo[1] = Math.min(lo[1], groundY);
      return new double[]{round(hi[0] - lo[0]), round(hi[1] - groundY), round(hi[2] - lo[2])};
   }

   private static boolean pole(ConvexPolyhedron p) {
      double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
      double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

      for (Vec3 v : p.vertices()) {
         grow(lo, hi, v);
      }

      return hi[0] - lo[0] < 0.2 && hi[2] - lo[2] < 0.2 && hi[1] - lo[1] > 0.8;
   }

   private static void grow(double[] lo, double[] hi, Vec3 p) {
      lo[0] = Math.min(lo[0], p.x());
      lo[1] = Math.min(lo[1], p.y());
      lo[2] = Math.min(lo[2], p.z());
      hi[0] = Math.max(hi[0], p.x());
      hi[1] = Math.max(hi[1], p.y());
      hi[2] = Math.max(hi[2], p.z());
   }

   private static double round(double x) {
      return Math.round(x * 100.0) / 100.0;
   }

   static {
      ArrayList<HumveeVariant> order = new ArrayList<>();

      for (String family : FAMILIES) {
         for (HumveeVariant v : HumveeVariant.values()) {
            if (v.family().equals(family)) {
               order.add(v);
            }
         }
      }

      ORDER = List.copyOf(order);

      for (HumveeVariant vx : ORDER) {
         if (BY_ID.put(vx.modelId(), vx) != null) {
            throw new IllegalStateException("Duplicate model id " + vx.modelId());
         }
      }
   }
}
