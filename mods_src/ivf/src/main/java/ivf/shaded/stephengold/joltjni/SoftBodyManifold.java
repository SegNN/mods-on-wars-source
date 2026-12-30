package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodyManifold;
import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodyVertex;

public final class SoftBodyManifold extends JoltPhysicsObject implements ConstSoftBodyManifold {
   public SoftBodyManifold(long manifoldVa) {
      this.setVirtualAddress(manifoldVa);
   }

   @Override
   public int getContactBodyId(ConstSoftBodyVertex vertex) {
      long manifoldVa = this.va();
      long vertexVa = vertex.targetVa();
      return getContactBodyId(manifoldVa, vertexVa);
   }

   @Override
   public Vec3 getContactNormal(ConstSoftBodyVertex vertex) {
      long manifoldVa = this.va();
      long vertexVa = vertex.targetVa();
      float nx = getLocalContactNormalX(manifoldVa, vertexVa);
      float ny = getLocalContactNormalY(manifoldVa, vertexVa);
      float nz = getLocalContactNormalZ(manifoldVa, vertexVa);
      return new Vec3(nx, ny, nz);
   }

   @Override
   public Vec3 getLocalContactPoint(ConstSoftBodyVertex vertex) {
      long manifoldVa = this.va();
      long vertexVa = vertex.targetVa();
      float x = getLocalContactPointX(manifoldVa, vertexVa);
      float y = getLocalContactPointY(manifoldVa, vertexVa);
      float z = getLocalContactPointZ(manifoldVa, vertexVa);
      return new Vec3(x, y, z);
   }

   @Override
   public int getNumSensorContacts() {
      long manifoldVa = this.va();
      return getNumSensorContacts(manifoldVa);
   }

   @Override
   public int getSensorContactBodyId(int index) {
      long manifoldVa = this.va();
      return getSensorContactBodyId(manifoldVa, index);
   }

   @Override
   public ConstSoftBodyVertex[] getVertices() {
      long manifoldVa = this.va();
      int numVertices = countVertices(manifoldVa);
      ConstSoftBodyVertex[] result = new SoftBodyVertex[numVertices];
      JoltPhysicsObject container = this.ownsNativeObject() ? this : null;

      for (int i = 0; i < numVertices; i++) {
         long vertexVa = getVertex(manifoldVa, i);
         result[i] = new SoftBodyVertex(container, vertexVa);
      }

      return result;
   }

   @Override
   public boolean hasContact(ConstSoftBodyVertex vertex) {
      long manifoldVa = this.va();
      long vertexVa = vertex.targetVa();
      return hasContact(manifoldVa, vertexVa);
   }

   private static native int countVertices(long var0);

   private static native int getContactBodyId(long var0, long var2);

   private static native float getLocalContactNormalX(long var0, long var2);

   private static native float getLocalContactNormalY(long var0, long var2);

   private static native float getLocalContactNormalZ(long var0, long var2);

   private static native float getLocalContactPointX(long var0, long var2);

   private static native float getLocalContactPointY(long var0, long var2);

   private static native float getLocalContactPointZ(long var0, long var2);

   private static native int getNumSensorContacts(long var0);

   private static native int getSensorContactBodyId(long var0, int var2);

   private static native long getVertex(long var0, int var2);

   private static native boolean hasContact(long var0, long var2);
}
