package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstFloat3;
import ivf.shaded.stephengold.joltjni.readonly.ConstHairMaterial;
import ivf.shaded.stephengold.joltjni.readonly.ConstHairSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstIndexedTriangleNoMaterial;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.RefTarget;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;

public final class HairSettings extends JoltPhysicsObject implements ConstHairSettings, RefTarget {
   public static final int cDefaultIterationsPerSecond = 360;

   public HairSettings() {
      long settingsVa = createDefault();
      long refVa = toRef(settingsVa);
      this.setVirtualAddress(settingsVa, () -> HairSettingsRef.free(refVa));
   }

   public HairSettings(ConstHairSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      long refVa = toRef(copyVa);
      Runnable freeingAction = () -> HairSettingsRef.free(refVa);
      this.setVirtualAddress(copyVa, freeingAction);
   }

   HairSettings(long settingsVa) {
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> HairSettingsRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   public HairSettings addMaterial(ConstHairMaterial material) {
      long settingsVa = this.va();
      long materialVa = material.targetVa();
      addMaterial(settingsVa, materialVa);
      return this;
   }

   public HairMaterial[] getMaterials() {
      long settingsVa = this.va();
      int numMaterials = countMaterials(settingsVa);
      HairMaterial[] result = new HairMaterial[numMaterials];

      for (int index = 0; index < numMaterials; index++) {
         long materialVa = getMaterial(settingsVa, index);
         result[index] = new HairMaterial(this, materialVa);
      }

      return result;
   }

   public RStrand[] getRenderStrands() {
      long settingsVa = this.va();
      int numStrands = countRenderStrands(settingsVa);
      RStrand[] result = new RStrand[numStrands];

      for (int index = 0; index < numStrands; index++) {
         long strandVa = getRenderStrand(settingsVa, index);
         result[index] = new RStrand(this, strandVa);
      }

      return result;
   }

   public IndexedTriangleNoMaterial[] getScalpTriangles() {
      long settingsVa = this.va();
      int numTriangles = countScalpTriangles(settingsVa);
      IndexedTriangleNoMaterial[] result = new IndexedTriangleNoMaterial[numTriangles];

      for (int index = 0; index < numTriangles; index++) {
         long triangleVa = getScalpTriangle(settingsVa, index);
         result[index] = new IndexedTriangleNoMaterial(this, triangleVa);
      }

      return result;
   }

   public HairSettings init(float[] maxDistSqHairToScalp) {
      long settingsVa = this.va();
      maxDistSqHairToScalp[0] = init(settingsVa);
      return this;
   }

   public HairSettings initCompute(ComputeSystem system) {
      long settingsVa = this.va();
      long systemVa = system.va();
      initCompute(settingsVa, systemVa);
      return this;
   }

   public HairSettings initRenderAndSimulationStrands(SVertexList vertices, SStrandList strands) {
      long settingsVa = this.va();
      long verticesVa = vertices.va();
      long strandsVa = strands.va();
      initRenderAndSimulationStrands(settingsVa, verticesVa, strandsVa);
      return this;
   }

   public void restoreBinaryState(StreamIn streamIn) {
      long settingsVa = this.va();
      long streamVa = streamIn.va();
      restoreBinaryState(settingsVa, streamVa);
   }

   public void set(ConstHairSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public HairSettings setInitialGravity(Vec3Arg gravity) {
      long settingsVa = this.va();
      float gx = gravity.getX();
      float gy = gravity.getY();
      float gz = gravity.getZ();
      setInitialGravity(settingsVa, gx, gy, gz);
      return this;
   }

   public HairSettings setNumIterationsPerSecond(int numIterations) {
      long settingsVa = this.va();
      setNumIterationsPerSecond(settingsVa, numIterations);
      return this;
   }

   public HairSettings setScalpInverseBindPose(Mat44Arg... pose) {
      long settingsVa = this.va();
      int numJoints = pose.length;
      LongBuffer poseVas = Jolt.newDirectLongBuffer(numJoints);

      for (int i = 0; i < numJoints; i++) {
         poseVas.put(i, pose[i].targetVa());
      }

      setScalpInverseBindPose(settingsVa, poseVas);
      return this;
   }

   public HairSettings setScalpNumSkinWeightsPerVertex(int numWeights) {
      long settingsVa = this.va();
      setScalpNumSkinWeightsPerVertex(settingsVa, numWeights);
      return this;
   }

   public HairSettings setScalpSkinWeights(HairSkinWeight... weights) {
      long settingsVa = this.va();
      int numWeights = weights.length;
      LongBuffer weightVas = Jolt.newDirectLongBuffer(numWeights);

      for (int i = 0; i < numWeights; i++) {
         weightVas.put(i, weights[i].va());
      }

      setScalpSkinWeights(settingsVa, weightVas);
      return this;
   }

   public HairSettings setScalpTriangles(ConstIndexedTriangleNoMaterial... triangles) {
      long settingsVa = this.va();
      int numTriangles = triangles.length;
      LongBuffer triangleVas = Jolt.newDirectLongBuffer(numTriangles);

      for (int i = 0; i < numTriangles; i++) {
         triangleVas.put(i, triangles[i].targetVa());
      }

      setScalpTriangles(settingsVa, triangleVas);
      return this;
   }

   public HairSettings setScalpVertices(ConstFloat3... vertices) {
      long settingsVa = this.va();
      int numFloats = 3 * vertices.length;
      FloatBuffer buffer = Jolt.newDirectFloatBuffer(numFloats);

      for (ConstFloat3 vertex : vertices) {
         vertex.put(buffer);
      }

      setScalpVertices(settingsVa, buffer);
      return this;
   }

   public HairSettings setSimulationBoundsPadding(Vec3Arg padding) {
      long settingsVa = this.va();
      float px = padding.getX();
      float py = padding.getY();
      float pz = padding.getZ();
      setSimulationBoundsPadding(settingsVa, px, py, pz);
      return this;
   }

   public static void sResample(SVertexList vertices, SStrandList strands, int numVerticesPerStrand) {
      long verticesVa = vertices.va();
      long strandsVa = strands.va();
      sResample(verticesVa, strandsVa, numVerticesPerStrand);
   }

   @Override
   public int countMaterials() {
      long settingsVa = this.va();
      return countMaterials(settingsVa);
   }

   @Override
   public int countRenderStrands() {
      long settingsVa = this.va();
      return countRenderStrands(settingsVa);
   }

   @Override
   public int countRenderVertices() {
      long settingsVa = this.va();
      return countRenderVertices(settingsVa);
   }

   @Override
   public int countScalpTriangles() {
      long settingsVa = this.va();
      return countScalpTriangles(settingsVa);
   }

   @Override
   public int countScalpVertices() {
      long settingsVa = this.va();
      return countScalpVertices(settingsVa);
   }

   @Override
   public int countSimStrands() {
      long settingsVa = this.va();
      return countSimStrands(settingsVa);
   }

   @Override
   public Vec3 getInitialGravity() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getInitialGravity(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public HairMaterial getMaterial(int index) {
      long settingsVa = this.va();
      long materialVa = getMaterial(settingsVa, index);
      return new HairMaterial(this, materialVa);
   }

   @Override
   public int getNumIterationsPerSecond() {
      long settingsVa = this.va();
      return getNumIterationsPerSecond(settingsVa);
   }

   public RStrand getRenderStrand(int index) {
      long settingsVa = this.va();
      long strandVa = getRenderStrand(settingsVa, index);
      return new RStrand(this, strandVa);
   }

   @Override
   public int getScalpNumSkinWeightsPerVertex() {
      long settingsVa = this.va();
      return getScalpNumSkinWeightsPerVertex(settingsVa);
   }

   public IndexedTriangleNoMaterial getScalpTriangle(int triangleIndex) {
      long settingsVa = this.va();
      long triangleVa = getScalpTriangle(settingsVa, triangleIndex);
      return new IndexedTriangleNoMaterial(this, triangleVa);
   }

   @Override
   public Float3 getScalpVertex(int vertexIndex) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getScalpVertex(settingsVa, vertexIndex, storeFloats);
      return new Float3(storeFloats);
   }

   public SStrand getSimStrand(int strandIndex) {
      long settingsVa = this.va();
      long strandVa = getSimStrand(settingsVa, strandIndex);
      return new SStrand(this, strandVa);
   }

   public AaBox getSimulationBounds() {
      long settingsVa = this.va();
      long resultVa = getSimulationBounds(settingsVa);
      return new AaBox(this, resultVa);
   }

   @Override
   public void putEdgeIndices(IntBuffer storeIndices) {
      long settingsVa = this.va();
      putEdgeIndices(settingsVa, storeIndices);
   }

   @Override
   public void saveBinaryState(StreamOut streamOut) {
      long settingsVa = this.va();
      long streamVa = streamOut.va();
      saveBinaryState(settingsVa, streamVa);
   }

   @Override
   public int getRefCount() {
      long sceneVa = this.va();
      return getRefCount(sceneVa);
   }

   @Override
   public void setEmbedded() {
      long sceneVa = this.va();
      setEmbedded(sceneVa);
   }

   public HairSettingsRef toRef() {
      long settingsVa = this.va();
      long refVa = toRef(settingsVa);
      return new HairSettingsRef(refVa, this);
   }

   static native void addMaterial(long var0, long var2);

   private static native void assign(long var0, long var2);

   static native int countMaterials(long var0);

   static native int countRenderStrands(long var0);

   static native int countRenderVertices(long var0);

   static native int countScalpTriangles(long var0);

   static native int countScalpVertices(long var0);

   static native int countSimStrands(long var0);

   private static native long createCopy(long var0);

   private static native long createDefault();

   static native void getInitialGravity(long var0, FloatBuffer var2);

   static native long getMaterial(long var0, int var2);

   static native int getNumIterationsPerSecond(long var0);

   private static native int getRefCount(long var0);

   static native long getRenderStrand(long var0, int var2);

   static native int getScalpNumSkinWeightsPerVertex(long var0);

   static native long getScalpTriangle(long var0, int var2);

   static native void getScalpVertex(long var0, int var2, FloatBuffer var3);

   static native long getSimStrand(long var0, int var2);

   static native long getSimulationBounds(long var0);

   static native float init(long var0);

   static native void initCompute(long var0, long var2);

   static native void initRenderAndSimulationStrands(long var0, long var2, long var4);

   static native void putEdgeIndices(long var0, IntBuffer var2);

   static native void restoreBinaryState(long var0, long var2);

   static native void saveBinaryState(long var0, long var2);

   private static native void setEmbedded(long var0);

   static native void setInitialGravity(long var0, float var2, float var3, float var4);

   static native void setNumIterationsPerSecond(long var0, int var2);

   static native void setScalpInverseBindPose(long var0, LongBuffer var2);

   static native void setScalpNumSkinWeightsPerVertex(long var0, int var2);

   static native void setScalpSkinWeights(long var0, LongBuffer var2);

   static native void setScalpTriangles(long var0, LongBuffer var2);

   static native void setScalpVertices(long var0, FloatBuffer var2);

   static native void setSimulationBoundsPadding(long var0, float var2, float var3, float var4);

   static native void sResample(long var0, long var2, int var4);

   private static native long toRef(long var0);
}
