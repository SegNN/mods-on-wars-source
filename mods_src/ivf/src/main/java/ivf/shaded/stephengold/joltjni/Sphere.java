package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstFloat3;
import ivf.shaded.stephengold.joltjni.readonly.ConstSphere;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class Sphere extends JoltPhysicsObject implements ConstSphere {
   public Sphere() {
      long sphereVa = createDefault();
      this.setVirtualAddress(sphereVa, () -> free(sphereVa));
   }

   public Sphere(ConstSphere original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public Sphere(ConstFloat3 center, float radius) {
      float x = center.x();
      float y = center.y();
      float z = center.z();
      long sphereVa = create(x, y, z, radius);
      this.setVirtualAddress(sphereVa, () -> free(sphereVa));
   }

   public Sphere(float x, float y, float z, float radius) {
      long sphereVa = create(x, y, z, radius);
      this.setVirtualAddress(sphereVa, () -> free(sphereVa));
   }

   public Sphere(Vec3Arg center, float radius) {
      float x = center.getX();
      float y = center.getY();
      float z = center.getZ();
      long sphereVa = create(x, y, z, radius);
      this.setVirtualAddress(sphereVa, () -> free(sphereVa));
   }

   public void encapsulatePoint(Vec3Arg point) {
      long sphereVa = this.va();
      float x = point.getX();
      float y = point.getY();
      float z = point.getZ();
      encapsulatePoint(sphereVa, x, y, z);
   }

   public void set(ConstSphere source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   @Override
   public Vec3 getCenter() {
      long sphereVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getCenter(sphereVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public float getRadius() {
      long sphereVa = this.va();
      return getRadius(sphereVa);
   }

   @Override
   public Vec3 getSupport(Vec3Arg direction) {
      long sphereVa = this.va();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSupport(sphereVa, dx, dy, dz, storeFloats);
      return new Vec3(storeFloats);
   }

   private static native void assign(long var0, long var2);

   private static native long create(float var0, float var1, float var2, float var3);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void encapsulatePoint(long var0, float var2, float var3, float var4);

   private static native void free(long var0);

   private static native void getCenter(long var0, FloatBuffer var2);

   private static native float getRadius(long var0);

   private static native void getSupport(long var0, float var2, float var3, float var4, FloatBuffer var5);
}
