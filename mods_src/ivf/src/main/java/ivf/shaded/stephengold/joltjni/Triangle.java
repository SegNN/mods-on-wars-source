package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstFloat3;
import ivf.shaded.stephengold.joltjni.readonly.ConstTriangle;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public final class Triangle extends JoltPhysicsObject implements ConstTriangle {
   public Triangle() {
      long triangleVa = createDefault();
      this.setVirtualAddress(triangleVa, () -> free(triangleVa));
   }

   public Triangle(ConstFloat3 v1, ConstFloat3 v2, ConstFloat3 v3) {
      this(v1, v2, v3, 0);
   }

   public Triangle(ConstFloat3 v1, ConstFloat3 v2, ConstFloat3 v3, int materialIndex) {
      this(v1, v2, v3, materialIndex, 0);
   }

   public Triangle(ConstFloat3 v1, ConstFloat3 v2, ConstFloat3 v3, int materialIndex, int userData) {
      float v1x = v1.x();
      float v1y = v1.y();
      float v1z = v1.z();
      float v2x = v2.x();
      float v2y = v2.y();
      float v2z = v2.z();
      float v3x = v3.x();
      float v3y = v3.y();
      float v3z = v3.z();
      long triangleVa = createTriangle(v1x, v1y, v1z, v2x, v2y, v2z, v3x, v3y, v3z, materialIndex, userData);
      this.setVirtualAddress(triangleVa, () -> free(triangleVa));
   }

   public Triangle(ConstTriangle original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public Triangle(float v1x, float v1y, float v1z, float v2x, float v2y, float v2z, float v3x, float v3y, float v3z) {
      this(v1x, v1y, v1z, v2x, v2y, v2z, v3x, v3y, v3z, 0, 0);
   }

   public Triangle(float v1x, float v1y, float v1z, float v2x, float v2y, float v2z, float v3x, float v3y, float v3z, int materialIndex, int userData) {
      long triangleVa = createTriangle(v1x, v1y, v1z, v2x, v2y, v2z, v3x, v3y, v3z, materialIndex, userData);
      this.setVirtualAddress(triangleVa, () -> free(triangleVa));
   }

   public Triangle(Vec3Arg v1, Vec3Arg v2, Vec3Arg v3) {
      this(v1, v2, v3, 0);
   }

   public Triangle(Vec3Arg v1, Vec3Arg v2, Vec3Arg v3, int materialIndex) {
      this(v1, v2, v3, materialIndex, 0);
   }

   public Triangle(Vec3Arg v1, Vec3Arg v2, Vec3Arg v3, int materialIndex, int userData) {
      float v1x = v1.getX();
      float v1y = v1.getY();
      float v1z = v1.getZ();
      float v2x = v2.getX();
      float v2y = v2.getY();
      float v2z = v2.getZ();
      float v3x = v3.getX();
      float v3y = v3.getY();
      float v3z = v3.getZ();
      long triangleVa = createTriangle(v1x, v1y, v1z, v2x, v2y, v2z, v3x, v3y, v3z, materialIndex, userData);
      this.setVirtualAddress(triangleVa, () -> free(triangleVa));
   }

   public void set(ConstTriangle source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setMaterialIndex(int materialIndex) {
      long triangleVa = this.va();
      setMaterialIndex(triangleVa, materialIndex);
   }

   public void setUserData(int value) {
      long triangleVa = this.va();
      setUserData(triangleVa, value);
   }

   @Override
   public int getMaterialIndex() {
      long triangleVa = this.va();
      return getMaterialIndex(triangleVa);
   }

   @Override
   public int getUserData() {
      long triangleVa = this.va();
      return getUserData(triangleVa);
   }

   @Override
   public void putVertices(FloatBuffer storeBuffer) {
      long triangleVa = this.va();

      for (int vertexIndex = 0; vertexIndex < 3; vertexIndex++) {
         for (int axisIndex = 0; axisIndex < 3; axisIndex++) {
            float f = getCoordinate(triangleVa, vertexIndex, axisIndex);
            storeBuffer.put(f);
         }
      }
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long createTriangle(
      float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9, int var10
   );

   private static native void free(long var0);

   private static native float getCoordinate(long var0, int var2, int var3);

   private static native int getMaterialIndex(long var0);

   private static native int getUserData(long var0);

   private static native void setMaterialIndex(long var0, int var2);

   private static native void setUserData(long var0, int var2);
}
