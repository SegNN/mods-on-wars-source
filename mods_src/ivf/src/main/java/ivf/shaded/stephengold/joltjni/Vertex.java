package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstFloat3;
import ivf.shaded.stephengold.joltjni.readonly.ConstVertex;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class Vertex extends JoltPhysicsObject implements ConstVertex {
   public Vertex() {
      long vertexVa = createDefault();
      this.setVirtualAddress(vertexVa, () -> free(vertexVa));
   }

   public Vertex(ConstVertex original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   Vertex(JoltPhysicsObject container, long vertexVa) {
      super(container, vertexVa);
   }

   public Vertex set(ConstVertex source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
      return this;
   }

   public Vertex setInvMass(float invMass) {
      long vertexVa = this.va();
      setInvMass(vertexVa, invMass);
      return this;
   }

   public Vertex setPosition(ConstFloat3 location) {
      long vertexVa = this.va();
      float x = location.x();
      float y = location.y();
      float z = location.z();
      setPosition(vertexVa, x, y, z);
      return this;
   }

   public Vertex setPosition(float x, float y, float z) {
      long vertexVa = this.va();
      setPosition(vertexVa, x, y, z);
      return this;
   }

   public Vertex setPosition(Vec3Arg location) {
      long vertexVa = this.va();
      float x = location.getX();
      float y = location.getY();
      float z = location.getZ();
      setPosition(vertexVa, x, y, z);
      return this;
   }

   public Vertex setVelocity(ConstFloat3 velocity) {
      long vertexVa = this.va();
      float vx = velocity.x();
      float vy = velocity.y();
      float vz = velocity.z();
      setVelocity(vertexVa, vx, vy, vz);
      return this;
   }

   public Vertex setVelocity(float x, float y, float z) {
      long vertexVa = this.va();
      setVelocity(vertexVa, x, y, z);
      return this;
   }

   public Vertex setVelocity(Vec3Arg velocity) {
      long vertexVa = this.va();
      float x = velocity.getX();
      float y = velocity.getY();
      float z = velocity.getZ();
      setVelocity(vertexVa, x, y, z);
      return this;
   }

   @Override
   public float getInvMass() {
      long vertexVa = this.va();
      return getInvMass(vertexVa);
   }

   @Override
   public Float3 getPosition() {
      long vertexVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPosition(vertexVa, storeFloats);
      return new Float3(storeFloats);
   }

   @Override
   public Float3 getVelocity() {
      long vertexVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getVelocity(vertexVa, storeFloats);
      return new Float3(storeFloats);
   }

   @Override
   public String toString() {
      Float3 p = this.getPosition();
      Float3 v = this.getVelocity();
      float im = this.getInvMass();
      return "Vertex{(" + p.x + " " + p.y + " " + p.z + ") v(" + v.x + " " + v.y + " " + v.z + ") im=" + im + "}";
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getInvMass(long var0);

   private static native void getPosition(long var0, FloatBuffer var2);

   private static native void getVelocity(long var0, FloatBuffer var2);

   private static native void setInvMass(long var0, float var2);

   private static native void setPosition(long var0, float var2, float var3, float var4);

   private static native void setVelocity(long var0, float var2, float var3, float var4);
}
