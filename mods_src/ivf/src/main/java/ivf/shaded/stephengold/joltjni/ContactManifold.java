package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstContactManifold;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public final class ContactManifold extends JoltPhysicsObject implements ConstContactManifold {
   public ContactManifold(long manifoldVa) {
      this.setVirtualAddress(manifoldVa);
   }

   @Override
   public RVec3 getBaseOffset() {
      long manifoldVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getBaseOffset(manifoldVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   @Override
   public float getPenetrationDepth() {
      long manifoldVa = this.va();
      return getPenetrationDepth(manifoldVa);
   }

   @Override
   public int getSubShapeId1() {
      long manifoldVa = this.va();
      return getSubShapeId1(manifoldVa);
   }

   @Override
   public int getSubShapeId2() {
      long manifoldVa = this.va();
      return getSubShapeId2(manifoldVa);
   }

   @Override
   public Vec3 getWorldSpaceNormal() {
      long manifoldVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getWorldSpaceNormal(manifoldVa, storeFloats);
      return new Vec3(storeFloats);
   }

   private static native void getBaseOffset(long var0, DoubleBuffer var2);

   private static native float getPenetrationDepth(long var0);

   private static native int getSubShapeId1(long var0);

   private static native int getSubShapeId2(long var0);

   private static native void getWorldSpaceNormal(long var0, FloatBuffer var2);
}
