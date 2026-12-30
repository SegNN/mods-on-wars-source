package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class RayCast extends JoltPhysicsObject {
   public RayCast(float startX, float startY, float startZ, float dx, float dy, float dz) {
      long raycastVa = createRayCast(startX, startY, startZ, dx, dy, dz);
      this.setVirtualAddress(raycastVa, () -> free(raycastVa));
   }

   public RayCast(Vec3Arg startLocation, Vec3Arg offset) {
      float startX = startLocation.getX();
      float startY = startLocation.getY();
      float startZ = startLocation.getZ();
      float dx = offset.getX();
      float dy = offset.getY();
      float dz = offset.getZ();
      long raycastVa = createRayCast(startX, startY, startZ, dx, dy, dz);
      this.setVirtualAddress(raycastVa, () -> free(raycastVa));
   }

   public Vec3 getDirection() {
      long raycastVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getDirection(raycastVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public Vec3 getOrigin() {
      long raycastVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getOrigin(raycastVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public Vec3 getPointOnRay(float fraction) {
      long raycastVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPointOnRay(raycastVa, fraction, storeFloats);
      return new Vec3(storeFloats);
   }

   private static native long createRayCast(float var0, float var1, float var2, float var3, float var4, float var5);

   private static native void free(long var0);

   private static native void getDirection(long var0, FloatBuffer var2);

   private static native void getOrigin(long var0, FloatBuffer var2);

   private static native void getPointOnRay(long var0, float var2, FloatBuffer var3);
}
