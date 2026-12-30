package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstPlane;
import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodyVertex;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class SoftBodyVertex extends JoltPhysicsObject implements ConstSoftBodyVertex {
   public SoftBodyVertex() {
      long vertexVa = createDefault();
      this.setVirtualAddress(vertexVa, () -> free(vertexVa));
   }

   public SoftBodyVertex(ConstSoftBodyVertex original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   SoftBodyVertex(JoltPhysicsObject container, long vertexVa) {
      super(container, vertexVa);
   }

   public void resetCollision() {
      long vertexVa = this.va();
      resetCollision(vertexVa);
   }

   public void set(ConstSoftBodyVertex source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setCollidingShapeIndex(int index) {
      long vertexVa = this.va();
      setCollidingShapeIndex(vertexVa, index);
   }

   public void setCollisionPlane(ConstPlane plane) {
      long vertexVa = this.va();
      float nx = plane.getNormalX();
      float ny = plane.getNormalY();
      float nz = plane.getNormalZ();
      float c = plane.getConstant();
      setCollisionPlane(vertexVa, nx, ny, nz, c);
   }

   public void setHasContact(boolean setting) {
      long vertexVa = this.va();
      setHasContact(vertexVa, setting);
   }

   public void setInvMass(float invMass) {
      long vertexVa = this.va();
      setInvMass(vertexVa, invMass);
   }

   public void setLargestPenetration(float penetration) {
      long vertexVa = this.va();
      setLargestPenetration(vertexVa, penetration);
   }

   public void setPosition(float x, float y, float z) {
      long vertexVa = this.va();
      setPosition(vertexVa, x, y, z);
   }

   public void setPosition(Vec3Arg location) {
      long vertexVa = this.va();
      float x = location.getX();
      float y = location.getY();
      float z = location.getZ();
      setPosition(vertexVa, x, y, z);
   }

   public void setPreviousPosition(float x, float y, float z) {
      long vertexVa = this.va();
      setPreviousPosition(vertexVa, x, y, z);
   }

   public void setPreviousPosition(Vec3Arg location) {
      long vertexVa = this.va();
      float x = location.getX();
      float y = location.getY();
      float z = location.getZ();
      setPreviousPosition(vertexVa, x, y, z);
   }

   public void setVelocity(float vx, float vy, float vz) {
      long vertexVa = this.va();
      setVelocity(vertexVa, vx, vy, vz);
   }

   public void setVelocity(Vec3Arg velocity) {
      long vertexVa = this.va();
      float vx = velocity.getX();
      float vy = velocity.getY();
      float vz = velocity.getZ();
      setVelocity(vertexVa, vx, vy, vz);
   }

   @Override
   public int getCollidingShapeIndex() {
      long vertexVa = this.va();
      return getCollidingShapeIndex(vertexVa);
   }

   @Override
   public Plane getCollisionPlane() {
      long vertexVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getCollisionPlane(vertexVa, storeFloats);
      return new Plane(storeFloats);
   }

   @Override
   public float getInvMass() {
      long vertexVa = this.va();
      return getInvMass(vertexVa);
   }

   @Override
   public float getLargestPenetration() {
      long vertexVa = this.va();
      return getLargestPenetration(vertexVa);
   }

   @Override
   public Vec3 getPosition() {
      long vertexVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPosition(vertexVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getPosition(Vec3 storeResult) {
      long vertexVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPosition(vertexVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getPreviousPosition() {
      long vertexVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPreviousPosition(vertexVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getPreviousPosition(Vec3 storeResult) {
      long vertexVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPreviousPosition(vertexVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getVelocity() {
      long vertexVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getVelocity(vertexVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getVelocity(Vec3 storeResult) {
      long vertexVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getVelocity(vertexVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public boolean hasContact() {
      long vertexVa = this.va();
      return getHasContact(vertexVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native int getCollidingShapeIndex(long var0);

   private static native void getCollisionPlane(long var0, FloatBuffer var2);

   private static native boolean getHasContact(long var0);

   private static native float getInvMass(long var0);

   private static native float getLargestPenetration(long var0);

   private static native void getPosition(long var0, FloatBuffer var2);

   private static native void getPreviousPosition(long var0, FloatBuffer var2);

   private static native void getVelocity(long var0, FloatBuffer var2);

   private static native void resetCollision(long var0);

   private static native void setCollidingShapeIndex(long var0, int var2);

   private static native void setCollisionPlane(long var0, float var2, float var3, float var4, float var5);

   private static native void setHasContact(long var0, boolean var2);

   private static native void setInvMass(long var0, float var2);

   private static native void setLargestPenetration(long var0, float var2);

   private static native void setPosition(long var0, float var2, float var3, float var4);

   private static native void setPreviousPosition(long var0, float var2, float var3, float var4);

   private static native void setVelocity(long var0, float var2, float var3, float var4);
}
