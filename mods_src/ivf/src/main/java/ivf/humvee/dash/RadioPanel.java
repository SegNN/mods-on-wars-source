package ivf.humvee.dash;

import ivf.physics.math.Vec3;

public final class RadioPanel {
   public static final int NONE = 0;
   public static final int KNOB = 1;
   public static final int DISPLAY = 2;
   public static final int PRESET = 3;
   public static final int PRESETS = 6;
   static final float KNOB_X = -0.77F;
   static final float KNOB_R = 0.52F;
   static final float LEFT = -0.5F;
   static final float RIGHT = 0.95F;
   static final float LCD_LOW = -0.06F;
   static final float LCD_HIGH = 0.86F;
   static final float KEY_LOW = -0.86F;
   static final float KEY_HIGH = -0.24F;

   private RadioPanel() {
   }

   public static CabinDash.Face face(CabinDash.Cluster c) {
      if (c != null) {
         for (CabinDash.Face f : c.faces()) {
            for (CabinDash.Item i : f.items()) {
               if (i.show() == CabinDash.Show.RADIO) {
                  return f;
               }
            }
         }
      }

      return null;
   }

   public static CabinDash.Item item(CabinDash.Cluster c) {
      if (c != null) {
         for (CabinDash.Face f : c.faces()) {
            for (CabinDash.Item i : f.items()) {
               if (i.show() == CabinDash.Show.RADIO) {
                  return i;
               }
            }
         }
      }

      return null;
   }

   public static Vec3 centre(CabinDash.Cluster c) {
      CabinDash.Face f = face(c);
      if (f == null) {
         return null;
      } else {
         CabinDash.Item i = item(c);
         return f.n().multiply(f.d() + i.base()).add(f.right().multiply(i.x())).add(f.up().multiply(i.y()));
      }
   }

   static float keyX(CabinDash.Item i, int key) {
      return i.x() + i.w() * (-0.5F + 1.45F * (key + 0.5F) / 6.0F);
   }

   static float keyHalf(CabinDash.Item i) {
      return i.w() * 1.45F / 6.0F * 0.41F;
   }

   public static int hit(CabinDash.Cluster c, Vec3 eye, Vec3 look, double reach) {
      CabinDash.Face f = face(c);
      if (f == null) {
         return 0;
      } else {
         CabinDash.Item i = item(c);
         double facing = look.dot(f.n());
         if (facing > -0.08) {
            return 0;
         } else {
            double t = (f.d() + i.base() - eye.dot(f.n())) / facing;
            if (!(t <= 0.0) && !(t > reach)) {
               Vec3 p = eye.add(look.multiply(t));
               double x = p.dot(f.right()) - i.x();
               double y = p.dot(f.up()) - i.y();
               if (!(Math.abs(x) > i.w() + 0.025) && !(Math.abs(y) > i.h() + 0.025)) {
                  double kx = x - -0.77F * i.w();
                  double kr = 0.52F * i.h() + 0.006;
                  if (kx * kx + y * y < kr * kr) {
                     return 1;
                  } else {
                     if (y < -0.18999999463558198 * i.h()) {
                        int key = (int)Math.floor((x / i.w() - -0.5) / 1.45F * 6.0);
                        if (key >= 0 && key < 6) {
                           return 3 + key;
                        }
                     }

                     return 2;
                  }
               } else {
                  return 0;
               }
            } else {
               return 0;
            }
         }
      }
   }
}
