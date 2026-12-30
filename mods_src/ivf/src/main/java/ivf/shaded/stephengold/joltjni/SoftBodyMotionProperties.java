package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstFace;
import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodyMotionProperties;
import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodySharedSettings;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.RMat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import java.nio.FloatBuffer;

public class SoftBodyMotionProperties extends MotionProperties implements ConstSoftBodyMotionProperties {
   public SoftBodyMotionProperties() {
      super(false);
      long propertiesVa = createDefault();
      this.setVirtualAddress(propertiesVa, () -> free(propertiesVa));
   }

   SoftBodyMotionProperties(JoltPhysicsObject container, long propertiesVa) {
      super(container, propertiesVa);
   }

   public void customUpdate(float deltaTime, Body softBody, PhysicsSystem system) {
      long propertiesVa = this.va();
      long bodyVa = softBody.va();
      long systemVa = system.va();
      customUpdate(propertiesVa, deltaTime, bodyVa, systemVa);
   }

   public void setEnableSkinConstraints(boolean enable) {
      long propertiesVa = this.va();
      setEnableSkinConstraints(propertiesVa, enable);
   }

   public void setNumIterations(int numIterations) {
      long propertiesVa = this.va();
      setNumIterations(propertiesVa, numIterations);
   }

   public void setSkinnedMaxDistanceMultiplier(float multiplier) {
      long propertiesVa = this.va();
      setSkinnedMaxDistanceMultiplier(propertiesVa, multiplier);
   }

   public void skinVertices(RMat44Arg comTransform, Mat44Arg[] jointMatrices, int numJoints, boolean hardSkinAll, TempAllocator allocator) {
      long propertiesVa = this.va();
      long comTransformVa = comTransform.targetVa();
      long[] jointMatrixVas = new long[numJoints];

      for (int i = 0; i < numJoints; i++) {
         jointMatrixVas[i] = jointMatrices[i].targetVa();
      }

      long allocatorVa = allocator.va();
      skinVertices(propertiesVa, comTransformVa, jointMatrixVas, hardSkinAll, allocatorVa);
   }

   @Override
   public boolean getEnableSkinConstraints() {
      long propertiesVa = this.va();
      return getEnableSkinConstraints(propertiesVa);
   }

   @Override
   public ConstFace getFace(int index) {
      long propertiesVa = this.va();
      long faceVa = getFace(propertiesVa, index);
      ConstFace result = new Face(this, faceVa);
      return result;
   }

   @Override
   public ConstFace[] getFaces() {
      long propertiesVa = this.va();
      int numFaces = countFaces(propertiesVa);
      ConstFace[] result = new Face[numFaces];

      for (int i = 0; i < numFaces; i++) {
         long faceVa = getFace(propertiesVa, i);
         result[i] = new Face(this, faceVa);
      }

      return result;
   }

   @Override
   public int getNumIterations() {
      long propertiesVa = this.va();
      return getNumIterations(propertiesVa);
   }

   @Override
   public ConstSoftBodySharedSettings getSettings() {
      long propertiesVa = this.va();
      long settingsVa = getSettings(propertiesVa);
      ConstSoftBodySharedSettings result = new SoftBodySharedSettings(settingsVa);
      return result;
   }

   @Override
   public float getSkinnedMaxDistanceMultiplier() {
      long propertiesVa = this.va();
      return getSkinnedMaxDistanceMultiplier(propertiesVa);
   }

   public SoftBodyVertex getVertex(int index) {
      long propertiesVa = this.va();
      JoltPhysicsObject container = this.getContainingObject();
      if (container == null) {
         container = this;
      }

      long vertexVa = getVertex(propertiesVa, index);
      return new SoftBodyVertex(container, vertexVa);
   }

   public SoftBodyVertex[] getVertices() {
      long propertiesVa = this.va();
      int numVertices = countVertices(propertiesVa);
      SoftBodyVertex[] result = new SoftBodyVertex[numVertices];

      for (int i = 0; i < numVertices; i++) {
         long vertexVa = getVertex(propertiesVa, i);
         result[i] = new SoftBodyVertex(this, vertexVa);
      }

      return result;
   }

   @Override
   public void putPinLocations(RVec3Arg comLocation, FloatBuffer storeFloats) {
      long propertiesVa = this.va();
      float x = comLocation.x();
      float y = comLocation.y();
      float z = comLocation.z();
      int bufferPosition = storeFloats.position();
      bufferPosition = putPinLocations(propertiesVa, x, y, z, bufferPosition, storeFloats);
      storeFloats.position(bufferPosition);
   }

   @Override
   public void putVertexLocations(RVec3Arg comLocation, FloatBuffer storeFloats) {
      long propertiesVa = this.va();
      float x = comLocation.x();
      float y = comLocation.y();
      float z = comLocation.z();
      int bufferPosition = storeFloats.position();
      bufferPosition = putVertexLocations(propertiesVa, x, y, z, bufferPosition, storeFloats);
      storeFloats.position(bufferPosition);
   }

   private static native int countFaces(long var0);

   private static native int countVertices(long var0);

   private static native long createDefault();

   private static native void customUpdate(long var0, float var2, long var3, long var5);

   private static native void free(long var0);

   private static native boolean getEnableSkinConstraints(long var0);

   private static native long getFace(long var0, int var2);

   private static native int getNumIterations(long var0);

   private static native long getSettings(long var0);

   private static native float getSkinnedMaxDistanceMultiplier(long var0);

   private static native long getVertex(long var0, int var2);

   private static native int putPinLocations(long var0, float var2, float var3, float var4, int var5, FloatBuffer var6);

   private static native int putVertexLocations(long var0, float var2, float var3, float var4, int var5, FloatBuffer var6);

   private static native void setEnableSkinConstraints(long var0, boolean var2);

   private static native void setNumIterations(long var0, int var2);

   private static native void setSkinnedMaxDistanceMultiplier(long var0, float var2);

   private static native void skinVertices(long var0, long var2, long[] var4, boolean var5, long var6);
}
