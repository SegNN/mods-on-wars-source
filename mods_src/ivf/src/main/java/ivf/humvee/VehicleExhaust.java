package ivf.humvee;

import ivf.physics.math.Vec3;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class VehicleExhaust {
   private static final Map<HumveeVariant, List<VehicleExhaust.Pipe>> CACHE = new EnumMap<>(HumveeVariant.class);

   private VehicleExhaust() {
   }

   public static synchronized List<VehicleExhaust.Pipe> of(HumveeVariant v) {
      return CACHE.computeIfAbsent(v, VehicleExhaust::place);
   }

   private static List<VehicleExhaust.Pipe> place(HumveeVariant v) {
      CubeVehicle c = v.cube();
      if (c == null) {
         return List.of(
            v.armored()
               ? new VehicleExhaust.Pipe(new Vec3(1.3875, 2.3137, -1.4875), new Vec3(0.0, 0.6, -0.8), 1.0)
               : new VehicleExhaust.Pipe(new Vec3(1.375, 0.4137, -0.9875), new Vec3(0.8, 0.0, -0.6), 1.0)
         );
      } else if (v.bike()) {
         return List.of(new VehicleExhaust.Pipe(PitBikeSpec.EXHAUST, PitBikeSpec.EXHAUST_NORMAL, 0.45));
      } else {
         Vec3 min = c.bodyMin();
         Vec3 max = c.bodyMax();
         Vec3 e = c.enginePoint();
         Vec3 back = new Vec3(0.0, -0.08, -1.0).normalized();
         Vec3 up = new Vec3(0.0, 1.0, 0.0);
         new Vec3(-1.0, 0.0, 0.0);
         String var8 = v.family();

         return switch (var8) {
            case "m939" -> List.of(new VehicleExhaust.Pipe(new Vec3(min.x() + 0.39, e.y() + 1.8, e.z() - 2.23), up, 1.3));
            case "kamaz4350" -> List.of(new VehicleExhaust.Pipe(new Vec3(1.56, 0.4, 1.25), new Vec3(0.9, -0.35, -0.25).normalized(), 1.3));
            case "himars" -> List.of(new VehicleExhaust.Pipe(new Vec3(-1.525, -0.03, -0.75), new Vec3(-1.0, 0.0, 0.0), 1.2));
            case "bm21", "ural4320", "ural4320_s60" -> List.of(
               new VehicleExhaust.Pipe(new Vec3(-1.46, 0.42, 4.46), new Vec3(-0.85, -0.4, 0.2).normalized(), 1.2)
            );
            case "scorpion" -> List.of(new VehicleExhaust.Pipe(new Vec3(0.5875, 0.15, -2.9), back, 1.0));
            case "maxxpro" -> List.of(new VehicleExhaust.Pipe(new Vec3(min.x() + 0.25, e.y() + 1.25, e.z() - 0.95), up, 1.2));
            case "varta" -> List.of(new VehicleExhaust.Pipe(new Vec3(min.x() + 0.25, e.y() + 1.0, e.z() - 0.95), up, 1.2));
            case "tigr" -> List.of(new VehicleExhaust.Pipe(new Vec3(min.x() + 0.08, min.y() + 0.4, e.z() - 1.1), new Vec3(-1.0, -0.15, 0.0).normalized(), 1.0));
            case "toyota", "scout", "merc230" -> List.of(new VehicleExhaust.Pipe(new Vec3(min.x() * 0.45, min.y() + 0.22, min.z() + 0.12), back, 0.8));
            case "fordmustang69" -> List.of(
               new VehicleExhaust.Pipe(new Vec3(max.x() * 0.55, min.y() + 0.22, min.z() + 0.12), back, 0.85),
               new VehicleExhaust.Pipe(new Vec3(min.x() * 0.55, min.y() + 0.22, min.z() + 0.12), back, 0.85)
            );
            case "quad" -> List.of(new VehicleExhaust.Pipe(new Vec3(min.x() * 0.3, min.y() + 0.3, min.z() + 0.08), new Vec3(0.0, 0.15, -1.0).normalized(), 0.5));
            case "brdm2" -> List.of(
               new VehicleExhaust.Pipe(new Vec3(max.x() - 0.3, e.y() + 0.35, min.z() + 0.3), back, 1.1),
               new VehicleExhaust.Pipe(new Vec3(min.x() + 0.3, e.y() + 0.35, min.z() + 0.3), back, 1.1)
            );
            case "btr80" -> List.of(
               new VehicleExhaust.Pipe(new Vec3(min.x() + 0.45, e.y() + 0.55, min.z() + 0.35), new Vec3(-0.35, 0.15, -1.0).normalized(), 1.3)
            );
            case "uaz469", "vaz2107", "landcruiser", "suburban" -> List.of(
               new VehicleExhaust.Pipe(new Vec3(min.x() * 0.45, min.y() + 0.22, min.z() + 0.12), back, 0.85)
            );
            case "uaz452", "gazelle" -> List.of(new VehicleExhaust.Pipe(new Vec3(min.x() * 0.5, min.y() + 0.25, min.z() + 0.15), back, 0.9));
            case "paz3205" -> List.of(new VehicleExhaust.Pipe(new Vec3(max.x() * 0.55, min.y() + 0.25, min.z() + 0.12), back, 1.1));
            default -> List.of();
         };
      }
   }

   public record Pipe(Vec3 point, Vec3 out, double size) {
   }
}
