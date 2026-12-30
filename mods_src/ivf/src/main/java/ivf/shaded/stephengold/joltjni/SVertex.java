package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstFloat3;
import ivf.shaded.stephengold.joltjni.readonly.ConstSVertex;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class SVertex extends JoltPhysicsObject implements ConstSVertex {
   public SVertex() {
      long vertexVa = createDefault();
      this.setVirtualAddress(vertexVa, () -> free(vertexVa));
   }

   public SVertex(ConstFloat3 location, float inverseMass) {
      float x = location.x();
      float y = location.y();
      float z = location.z();
      long vertexVa = create(x, y, z, inverseMass);
      this.setVirtualAddress(vertexVa, () -> free(vertexVa));
   }

   public SVertex(float x, float y, float z, float inverseMass) {
      long vertexVa = create(x, y, z, inverseMass);
      this.setVirtualAddress(vertexVa, () -> free(vertexVa));
   }

   public SVertex(Vec3Arg location, float inverseMass) {
      float x = location.getX();
      float y = location.getY();
      float z = location.getZ();
      long vertexVa = create(x, y, z, inverseMass);
      this.setVirtualAddress(vertexVa, () -> free(vertexVa));
   }

   SVertex(JoltPhysicsObject container, long vertexVa) {
      super(container, vertexVa);
   }

   public void setInvMass(float inverseMass) {
      long vertexVa = this.va();
      setInvMass(vertexVa, inverseMass);
   }

   public void setPosition(ConstFloat3 location) {
      long vertexVa = this.va();
      float x = location.x();
      float y = location.y();
      float z = location.z();
      setPosition(vertexVa, x, y, z);
   }

   public void setPosition(Vec3Arg location) {
      long vertexVa = this.va();
      float x = location.getX();
      float y = location.getY();
      float z = location.getZ();
      setPosition(vertexVa, x, y, z);
   }

   @Override
   public Float4 getBishop() {
      long vertexVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getBishop(vertexVa, storeFloats);
      return new Float4(storeFloats);
   }

   @Override
   public float getInvMass() {
      long vertexVa = this.va();
      return getInvMass(vertexVa);
   }

   @Override
   public float getLength() {
      long vertexVa = this.va();
      return getLength(vertexVa);
   }

   @Override
   public Float4 getOmega0() {
      long vertexVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getOmega0(vertexVa, storeFloats);
      return new Float4(storeFloats);
   }

   @Override
   public Float3 getPosition() {
      long vertexVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPosition(vertexVa, storeFloats);
      return new Float3(storeFloats);
   }

   @Override
   public float getStrandFraction() {
      long vertexVa = this.va();
      return getStrandFraction(vertexVa);
   }

   private static native long create(float var0, float var1, float var2, float var3);

   private static native long createDefault();

   private static native void free(long var0);

   private static native void getBishop(long var0, FloatBuffer var2);

   private static native float getInvMass(long var0);

   private static native float getLength(long var0);

   private static native void getOmega0(long var0, FloatBuffer var2);

   private static native void getPosition(long var0, FloatBuffer var2);

   private static native float getStrandFraction(long var0);

   private static native void setInvMass(long var0, float var2);

   private static native void setPosition(long var0, float var2, float var3, float var4);
}
