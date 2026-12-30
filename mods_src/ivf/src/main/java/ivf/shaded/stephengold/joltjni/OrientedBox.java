package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstOrientedBox;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public final class OrientedBox extends JoltPhysicsObject implements ConstOrientedBox {
   public OrientedBox() {
      long boxVa = createDefault();
      this.setVirtualAddress(boxVa, () -> free(boxVa));
   }

   public OrientedBox(ConstOrientedBox original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public OrientedBox(Mat44Arg orientation, float hx, float hy, float hz) {
      long orientationVa = orientation.targetVa();
      long boxVa = createBox(orientationVa, hx, hy, hz);
      this.setVirtualAddress(boxVa, () -> free(boxVa));
   }

   public OrientedBox(Mat44Arg orientation, Vec3Arg halfExtents) {
      long orientationVa = orientation.targetVa();
      float hx = halfExtents.getX();
      float hy = halfExtents.getY();
      float hz = halfExtents.getZ();
      long boxVa = createBox(orientationVa, hx, hy, hz);
      this.setVirtualAddress(boxVa, () -> free(boxVa));
   }

   public void set(ConstOrientedBox source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   @Override
   public Vec3 getHalfExtents() {
      long boxVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getHalfExtents(boxVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public Mat44 getOrientation() {
      long boxVa = this.va();
      long resultVa = getOrientation(boxVa);
      return new Mat44((float)resultVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createBox(long var0, float var2, float var3, float var4);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native void getHalfExtents(long var0, FloatBuffer var2);

   private static native long getOrientation(long var0);
}
