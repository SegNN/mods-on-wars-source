package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstAaBox;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public final class AaBoxCast extends JoltPhysicsObject {
   public AaBoxCast() {
      long boxCastVa = createDefault();
      this.setVirtualAddress(boxCastVa, () -> free(boxCastVa));
   }

   public AaBoxCast(AaBoxCast original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public AaBox getBox() {
      long boxCastVa = this.va();
      long boxVa = getBox(boxCastVa);
      return new AaBox(this, boxVa);
   }

   public Vec3 getDirection() {
      long boxCastVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getDirection(boxCastVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getDirection(Vec3 storeResult) {
      long boxCastVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getDirection(boxCastVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public void set(AaBoxCast source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setBox(ConstAaBox box) {
      long boxCastVa = this.va();
      long boxVa = box.targetVa();
      setBox(boxCastVa, boxVa);
   }

   public void setDirection(float x, float y, float z) {
      long boxCastVa = this.va();
      setDirection(boxCastVa, x, y, z);
   }

   public void setDirection(Vec3Arg offset) {
      long boxCastVa = this.va();
      float dx = offset.getX();
      float dy = offset.getY();
      float dz = offset.getZ();
      setDirection(boxCastVa, dx, dy, dz);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native long getBox(long var0);

   private static native void getDirection(long var0, FloatBuffer var2);

   private static native void setBox(long var0, long var2);

   private static native void setDirection(long var0, float var2, float var3, float var4);
}
