package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstFloat3;
import ivf.shaded.stephengold.joltjni.readonly.ConstHairMaterial;
import ivf.shaded.stephengold.joltjni.readonly.ConstHairSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstIndexedTriangleNoMaterial;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.Ref;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;

public final class HairSettingsRef extends Ref implements ConstHairSettings {
   public HairSettingsRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   HairSettingsRef(long refVa, HairSettings settings) {
      assert settings != null;

      this.ptr = settings;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public HairSettingsRef addMaterial(ConstHairMaterial material) {
      long settingsVa = this.targetVa();
      long materialVa = material.targetVa();
      HairSettings.addMaterial(settingsVa, materialVa);
      return this;
   }

   public HairMaterial[] getMaterials() {
      long settingsVa = this.targetVa();
      int numMaterials = HairSettings.countMaterials(settingsVa);
      HairMaterial[] result = new HairMaterial[numMaterials];

      for (int index = 0; index < numMaterials; index++) {
         long materialVa = HairSettings.getMaterial(settingsVa, index);
         result[index] = new HairMaterial(this, materialVa);
      }

      return result;
   }

   public RStrand[] getRenderStrands() {
      long settingsVa = this.targetVa();
      int numStrands = HairSettings.countRenderStrands(settingsVa);
      RStrand[] result = new RStrand[numStrands];

      for (int index = 0; index < numStrands; index++) {
         long strandVa = HairSettings.getRenderStrand(settingsVa, index);
         result[index] = new RStrand(this, strandVa);
      }

      return result;
   }

   public IndexedTriangleNoMaterial[] getScalpTriangles() {
      long settingsVa = this.targetVa();
      int numTriangles = HairSettings.countScalpTriangles(settingsVa);
      IndexedTriangleNoMaterial[] result = new IndexedTriangleNoMaterial[numTriangles];

      for (int index = 0; index < numTriangles; index++) {
         long triangleVa = HairSettings.getScalpTriangle(settingsVa, index);
         result[index] = new IndexedTriangleNoMaterial(this, triangleVa);
      }

      return result;
   }

   public HairSettingsRef init(float[] maxDistSqHairToScalp) {
      long settingsVa = this.targetVa();
      maxDistSqHairToScalp[0] = HairSettings.init(settingsVa);
      return this;
   }

   public HairSettingsRef initCompute(ComputeSystem system) {
      long settingsVa = this.targetVa();
      long systemVa = system.va();
      HairSettings.initCompute(settingsVa, systemVa);
      return this;
   }

   public void initRenderAndSimulationStrands(SVertexList vertices, SStrandList strands) {
      long settingsVa = this.targetVa();
      long verticesVa = vertices.va();
      long strandsVa = strands.va();
      HairSettings.initRenderAndSimulationStrands(settingsVa, verticesVa, strandsVa);
   }

   public void restoreBinaryState(StreamIn streamIn) {
      long settingsVa = this.targetVa();
      long streamVa = streamIn.va();
      HairSettings.restoreBinaryState(settingsVa, streamVa);
   }

   public HairSettingsRef setInitialGravity(Vec3Arg gravity) {
      long settingsVa = this.targetVa();
      float gx = gravity.getX();
      float gy = gravity.getY();
      float gz = gravity.getZ();
      HairSettings.setInitialGravity(settingsVa, gx, gy, gz);
      return this;
   }

   public HairSettingsRef setNumIterationsPerSecond(int numIterations) {
      long settingsVa = this.targetVa();
      HairSettings.setNumIterationsPerSecond(settingsVa, numIterations);
      return this;
   }

   public HairSettingsRef setScalpInverseBindPose(Mat44Arg... pose) {
      long settingsVa = this.targetVa();
      int numJoints = pose.length;
      LongBuffer poseVas = Jolt.newDirectLongBuffer(numJoints);

      for (int i = 0; i < numJoints; i++) {
         poseVas.put(i, pose[i].targetVa());
      }

      HairSettings.setScalpInverseBindPose(settingsVa, poseVas);
      return this;
   }

   public HairSettingsRef setScalpNumSkinWeightsPerVertex(int numWeights) {
      long settingsVa = this.targetVa();
      HairSettings.setScalpNumSkinWeightsPerVertex(settingsVa, numWeights);
      return this;
   }

   public HairSettingsRef setScalpSkinWeights(HairSkinWeight... weights) {
      long settingsVa = this.targetVa();
      int numWeights = weights.length;
      LongBuffer weightVas = Jolt.newDirectLongBuffer(numWeights);

      for (int i = 0; i < numWeights; i++) {
         weightVas.put(i, weights[i].va());
      }

      HairSettings.setScalpSkinWeights(settingsVa, weightVas);
      return this;
   }

   public HairSettingsRef setScalpTriangles(ConstIndexedTriangleNoMaterial... triangles) {
      long settingsVa = this.targetVa();
      int numTriangles = triangles.length;
      LongBuffer triangleVas = Jolt.newDirectLongBuffer(numTriangles);

      for (int i = 0; i < numTriangles; i++) {
         triangleVas.put(i, triangles[i].targetVa());
      }

      HairSettings.setScalpTriangles(settingsVa, triangleVas);
      return this;
   }

   public HairSettingsRef setScalpVertices(ConstFloat3... vertices) {
      long settingsVa = this.targetVa();
      int numFloats = 3 * vertices.length;
      FloatBuffer buffer = Jolt.newDirectFloatBuffer(numFloats);

      for (ConstFloat3 vertex : vertices) {
         vertex.put(buffer);
      }

      HairSettings.setScalpVertices(settingsVa, buffer);
      return this;
   }

   public HairSettingsRef setSimulationBoundsPadding(Vec3Arg padding) {
      long settingsVa = this.targetVa();
      float px = padding.getX();
      float py = padding.getY();
      float pz = padding.getZ();
      HairSettings.setSimulationBoundsPadding(settingsVa, px, py, pz);
      return this;
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      if (targetVa == 0L) {
         this.ptr = null;
      } else {
         this.ptr = new HairSettings(targetVa);
      }
   }

   @Override
   public int countMaterials() {
      long settingsVa = this.targetVa();
      return HairSettings.countMaterials(settingsVa);
   }

   @Override
   public int countRenderStrands() {
      long settingsVa = this.targetVa();
      return HairSettings.countRenderStrands(settingsVa);
   }

   @Override
   public int countRenderVertices() {
      long settingsVa = this.targetVa();
      return HairSettings.countRenderVertices(settingsVa);
   }

   @Override
   public int countScalpTriangles() {
      long settingsVa = this.targetVa();
      return HairSettings.countScalpTriangles(settingsVa);
   }

   @Override
   public int countScalpVertices() {
      long settingsVa = this.targetVa();
      return HairSettings.countScalpVertices(settingsVa);
   }

   @Override
   public int countSimStrands() {
      long settingsVa = this.targetVa();
      return HairSettings.countSimStrands(settingsVa);
   }

   @Override
   public Vec3 getInitialGravity() {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      HairSettings.getInitialGravity(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public HairMaterial getMaterial(int index) {
      long settingsVa = this.targetVa();
      long materialVa = HairSettings.getMaterial(settingsVa, index);
      return new HairMaterial(this, materialVa);
   }

   @Override
   public int getNumIterationsPerSecond() {
      long settingsVa = this.targetVa();
      return HairSettings.getNumIterationsPerSecond(settingsVa);
   }

   public RStrand getRenderStrand(int index) {
      long settingsVa = this.targetVa();
      long strandVa = HairSettings.getRenderStrand(settingsVa, index);
      return new RStrand(this, strandVa);
   }

   @Override
   public int getScalpNumSkinWeightsPerVertex() {
      long settingsVa = this.targetVa();
      return HairSettings.getScalpNumSkinWeightsPerVertex(settingsVa);
   }

   public IndexedTriangleNoMaterial getScalpTriangle(int triangleIndex) {
      long settingsVa = this.targetVa();
      long triangleVa = HairSettings.getScalpTriangle(settingsVa, triangleIndex);
      return new IndexedTriangleNoMaterial(this, triangleVa);
   }

   @Override
   public Float3 getScalpVertex(int vertexIndex) {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      HairSettings.getScalpVertex(settingsVa, vertexIndex, storeFloats);
      return new Float3(storeFloats);
   }

   public SStrand getSimStrand(int strandIndex) {
      long settingsVa = this.targetVa();
      long strandVa = HairSettings.getSimStrand(settingsVa, strandIndex);
      return new SStrand(this, strandVa);
   }

   public AaBox getSimulationBounds() {
      long settingsVa = this.targetVa();
      long resultVa = HairSettings.getSimulationBounds(settingsVa);
      return new AaBox(this, resultVa);
   }

   @Override
   public void putEdgeIndices(IntBuffer storeIndices) {
      long settingsVa = this.targetVa();
      HairSettings.putEdgeIndices(settingsVa, storeIndices);
   }

   @Override
   public void saveBinaryState(StreamOut streamOut) {
      long settingsVa = this.targetVa();
      long streamVa = streamOut.va();
      HairSettings.saveBinaryState(settingsVa, streamVa);
   }

   public HairSettings getPtr() {
      return (HairSettings)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public HairSettingsRef toRef() {
      HairSettingsRef result;
      if (this.ptr == null) {
         result = new HairSettingsRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         HairSettings settings = (HairSettings)this.ptr;
         result = new HairSettingsRef(copyVa, settings);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   private static native long getPtr(long var0);
}
