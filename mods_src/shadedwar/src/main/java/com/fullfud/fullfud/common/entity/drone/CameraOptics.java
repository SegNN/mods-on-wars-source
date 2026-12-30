package com.fullfud.fullfud.common.entity.drone;

public final class CameraOptics {
   public static final double WIDE_DFOV = 84.0;
   public static final double WIDE_FOCAL = 24.0;
   public static final double TELE_FOCAL = 162.0;
   public static final double TELE_SWITCH = 7.0;
   public static final double MAX_HYBRID_ZOOM = 56.0;
   public static final double THERMAL_DFOV = 61.0;
   public static final double MAX_THERMAL_ZOOM = 28.0;
   public static final int THERMAL_WIDTH = 640;
   public static final int THERMAL_HEIGHT = 512;
   public static final double VIDEO_ASPECT = 1.7777777777777777;
   public static final double WHEEL_ZOOM_RATE = 0.06;
   public static final double THERMAL_ASPECT = 1.25;

   private CameraOptics() {
   }

   public static double verticalFov(double dfov, double aspect) {
      double halfDiagonal = Math.tan(Math.toRadians(dfov) * 0.5);
      double heightShare = 1.0 / Math.hypot(aspect, 1.0);
      return Math.toDegrees(2.0 * Math.atan(halfDiagonal * heightShare));
   }

   public static double zoomed(double fov, double zoom) {
      return Math.toDegrees(2.0 * Math.atan(Math.tan(Math.toRadians(fov) * 0.5) / Math.max(1.0, zoom)));
   }

   public static double verticalFov(CameraOptics.View view, double zoom) {
      return switch (view) {
         case WIDE, ZOOM -> zoomed(verticalFov(84.0, 1.7777777777777777), clampZoom(view, zoom));
         case IR -> zoomed(verticalFov(61.0, 1.25), clampZoom(view, zoom));
      };
   }

   public static double clampZoom(CameraOptics.View view, double zoom) {
      return Math.max(1.0, Math.min(view.maxZoom(), zoom));
   }

   public static boolean onTele(CameraOptics.View view, double zoom) {
      return view == CameraOptics.View.ZOOM && zoom >= 7.0;
   }

   public static double digitalFactor(CameraOptics.View view, double zoom) {
      double z = clampZoom(view, zoom);

      return switch (view) {
         case WIDE -> 1.0;
         case ZOOM -> onTele(view, z) ? z / 7.0 : z;
         case IR -> z;
      };
   }

   public static double stepZoom(CameraOptics.View view, double zoom, int direction) {
      double[] steps = new double[]{1.0, 2.0, 3.0, 5.0, 7.0, 10.0, 14.0, 20.0, 28.0, 40.0, 56.0};
      double z = clampZoom(view, zoom);
      if (direction > 0) {
         for (double step : steps) {
            if (step > z + 1.0E-6) {
               return clampZoom(view, step);
            }
         }
      } else if (direction < 0) {
         for (int i = steps.length - 1; i >= 0; i--) {
            if (steps[i] < z - 1.0E-6) {
               return clampZoom(view, steps[i]);
            }
         }
      }

      return z;
   }

   public static enum View {
      WIDE,
      ZOOM,
      IR;

      public CameraOptics.View next() {
         return values()[(this.ordinal() + 1) % values().length];
      }

      public double maxZoom() {
         return switch (this) {
            case WIDE -> 1.0;
            case ZOOM -> 56.0;
            case IR -> 28.0;
         };
      }
   }
}
