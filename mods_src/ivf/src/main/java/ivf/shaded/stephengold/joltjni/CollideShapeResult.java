package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstCollideShapeResult;
import java.nio.FloatBuffer;

public class CollideShapeResult extends JoltPhysicsObject implements ConstCollideShapeResult {
   CollideShapeResult(JoltPhysicsObject container, long shapeResultVa) {
      super(container, shapeResultVa);
   }

   public CollideShapeResult(long shapeResultVa) {
      this.setVirtualAddress(shapeResultVa);
   }

   @Override
   public int getBodyId2() {
      long shapeResultVa = this.va();
      return getBodyId2(shapeResultVa);
   }

   @Override
   public Vec3 getContactPointOn1() {
      long shapeResultVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getContactPointOn1(shapeResultVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public Vec3 getContactPointOn2() {
      long shapeResultVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getContactPointOn2(shapeResultVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public Vec3 getPenetrationAxis() {
      long shapeResultVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPenetrationAxis(shapeResultVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public float getPenetrationDepth() {
      long shapeResultVa = this.va();
      return getPenetrationDepth(shapeResultVa);
   }

   public CsrFace getShape1Face() {
      long shapeResultVa = this.va();
      long faceVa = getShape1Face(shapeResultVa);
      return new CsrFace(this, faceVa);
   }

   public CsrFace getShape2Face() {
      long shapeResultVa = this.va();
      long faceVa = getShape2Face(shapeResultVa);
      return new CsrFace(this, faceVa);
   }

   @Override
   public int getSubShapeId1() {
      long shapeResultVa = this.va();
      return getSubShapeId1(shapeResultVa);
   }

   @Override
   public int getSubShapeId2() {
      long shapeResultVa = this.va();
      return getSubShapeId2(shapeResultVa);
   }

   private static native int getBodyId2(long var0);

   private static native void getContactPointOn1(long var0, FloatBuffer var2);

   private static native void getContactPointOn2(long var0, FloatBuffer var2);

   private static native void getPenetrationAxis(long var0, FloatBuffer var2);

   private static native float getPenetrationDepth(long var0);

   private static native long getShape1Face(long var0);

   private static native long getShape2Face(long var0);

   private static native int getSubShapeId1(long var0);

   private static native int getSubShapeId2(long var0);
}
