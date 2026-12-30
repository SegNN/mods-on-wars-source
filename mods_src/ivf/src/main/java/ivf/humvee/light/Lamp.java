package ivf.humvee.light;

import ivf.physics.math.Vec3;
import java.util.Objects;

public record Lamp(Lamp.Kind kind, int side, String object, Vec3 center, Vec3 normal, double width, double height, boolean diamond) {
   public Lamp(Lamp.Kind kind, int side, String object, Vec3 center, Vec3 normal, double width, double height, boolean diamond) {
      Objects.requireNonNull(kind);
      Objects.requireNonNull(center);
      Objects.requireNonNull(normal);
      if (side >= -1 && side <= 1 && width > 0.0 && height > 0.0 && !(Math.abs(normal.length() - 1.0) > 1.0E-6)) {
         this.kind = kind;
         this.side = side;
         this.object = object;
         this.center = center;
         this.normal = normal;
         this.width = width;
         this.height = height;
         this.diamond = diamond;
      } else {
         throw new IllegalArgumentException("Lamp");
      }
   }

   static Lamp object(Lamp.Kind kind, int side, String object, double x, double y, double z, double size, Vec3 normal) {
      return new Lamp(kind, side, object, new Vec3(x, y, z), normal, size, size, false);
   }

   static Lamp object(Lamp.Kind kind, int side, String object, double x, double y, double z, double width, double height, Vec3 normal) {
      return new Lamp(kind, side, object, new Vec3(x, y, z), normal, width, height, false);
   }

   static Lamp quad(Lamp.Kind kind, int side, double x, double y, double z, double width, double height, Vec3 normal) {
      return new Lamp(kind, side, null, new Vec3(x, y, z), normal, width, height, false);
   }

   static Lamp diamond(Lamp.Kind kind, int side, double x, double y, double z, double across, Vec3 normal) {
      double edge = across / Math.sqrt(2.0);
      return new Lamp(kind, side, null, new Vec3(x, y, z), normal, edge, edge, true);
   }

   Lamp mirrored(String otherObject) {
      return new Lamp(
         this.kind,
         -this.side,
         otherObject,
         new Vec3(-this.center.x(), this.center.y(), this.center.z()),
         new Vec3(-this.normal.x(), this.normal.y(), this.normal.z()),
         this.width,
         this.height,
         this.diamond
      );
   }

   public static enum Kind {
      HEAD(1.0F, 0.95F, 0.86F),
      AUX(1.0F, 0.97F, 0.9F),
      TAIL(1.0F, 0.06F, 0.03F),
      REVERSE(1.0F, 1.0F, 0.94F),
      MARKER(1.0F, 0.55F, 0.08F),
      SEARCH(1.0F, 0.97F, 0.9F),
      GUN_SEARCH(1.0F, 0.97F, 0.9F);

      public final float red;
      public final float green;
      public final float blue;

      private Kind(float red, float green, float blue) {
         this.red = red;
         this.green = green;
         this.blue = blue;
      }
   }
}
