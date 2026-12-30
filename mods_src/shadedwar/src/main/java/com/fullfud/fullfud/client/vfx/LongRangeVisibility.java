package com.fullfud.fullfud.client.vfx;

import org.joml.Matrix4f;

public final class LongRangeVisibility {
   private final float[][] planes = new float[5][4];
   private final double cameraX;
   private final double cameraY;
   private final double cameraZ;

   public LongRangeVisibility(Matrix4f view, Matrix4f projection, double x, double y, double z) {
      this.cameraX = x;
      this.cameraY = y;
      this.cameraZ = z;
      Matrix4f m = new Matrix4f(projection).mul(view);
      this.set(0, m.m03() + m.m00(), m.m13() + m.m10(), m.m23() + m.m20(), m.m33() + m.m30());
      this.set(1, m.m03() - m.m00(), m.m13() - m.m10(), m.m23() - m.m20(), m.m33() - m.m30());
      this.set(2, m.m03() + m.m01(), m.m13() + m.m11(), m.m23() + m.m21(), m.m33() + m.m31());
      this.set(3, m.m03() - m.m01(), m.m13() - m.m11(), m.m23() - m.m21(), m.m33() - m.m31());
      this.set(4, m.m03() + m.m02(), m.m13() + m.m12(), m.m23() + m.m22(), m.m33() + m.m32());
   }

   private void set(int index, float a, float b, float c, float d) {
      float length = (float)Math.sqrt(a * a + b * b + c * c);
      if (length > 1.0E-8F) {
         this.planes[index][0] = a / length;
         this.planes[index][1] = b / length;
         this.planes[index][2] = c / length;
         this.planes[index][3] = d / length;
      }
   }

   public boolean visible(double x, double y, double z, double radius) {
      double dx = x - this.cameraX;
      double dy = y - this.cameraY;
      double dz = z - this.cameraZ;

      for (float[] p : this.planes) {
         if (p[0] * dx + p[1] * dy + p[2] * dz + p[3] < -radius) {
            return false;
         }
      }

      return true;
   }
}
