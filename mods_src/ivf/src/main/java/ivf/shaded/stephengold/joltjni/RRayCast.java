package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class RRayCast extends JoltPhysicsObject {
   public RRayCast(double xx, double yy, double zz, float dx, float dy, float dz) {
      long raycastVa = createRRayCast(xx, yy, zz, dx, dy, dz);
      this.setVirtualAddress(raycastVa, () -> free(raycastVa));
   }

   public RRayCast(RVec3Arg startLocation, Vec3Arg offset) {
      double xx = startLocation.xx();
      double yy = startLocation.yy();
      double zz = startLocation.zz();
      float dx = offset.getX();
      float dy = offset.getY();
      float dz = offset.getZ();
      long raycastVa = createRRayCast(xx, yy, zz, dx, dy, dz);
      this.setVirtualAddress(raycastVa, () -> free(raycastVa));
   }

   public Vec3 getDirection() {
      long raycastVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getDirection(raycastVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public RVec3 getOrigin() {
      long raycastVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getOrigin(raycastVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   public RVec3 getPointOnRay(float fraction) {
      long raycastVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPointOnRay(raycastVa, fraction, storeDoubles);
      return new RVec3(storeDoubles);
   }

   private static native long createRRayCast(double var0, double var2, double var4, float var6, float var7, float var8);

   private static native void free(long var0);

   private static native void getDirection(long var0, FloatBuffer var2);

   private static native void getOrigin(long var0, DoubleBuffer var2);

   private static native void getPointOnRay(long var0, float var2, DoubleBuffer var3);
}
