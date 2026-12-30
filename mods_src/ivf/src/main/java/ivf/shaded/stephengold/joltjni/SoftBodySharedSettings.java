package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EBendType;
import ivf.shaded.stephengold.joltjni.readonly.ConstEdge;
import ivf.shaded.stephengold.joltjni.readonly.ConstFace;
import ivf.shaded.stephengold.joltjni.readonly.ConstRodBendTwist;
import ivf.shaded.stephengold.joltjni.readonly.ConstRodStretchShear;
import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodySharedSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstVertex;
import ivf.shaded.stephengold.joltjni.readonly.ConstVertexAttributes;
import ivf.shaded.stephengold.joltjni.readonly.ConstVolume;
import ivf.shaded.stephengold.joltjni.streamutils.IdToMaterialMap;
import ivf.shaded.stephengold.joltjni.streamutils.IdToSharedSettingsMap;
import ivf.shaded.stephengold.joltjni.streamutils.MaterialToIdMap;
import ivf.shaded.stephengold.joltjni.streamutils.SharedSettingsToIdMap;
import ivf.shaded.stephengold.joltjni.template.RefTarget;
import java.nio.IntBuffer;

public class SoftBodySharedSettings extends JoltPhysicsObject implements ConstSoftBodySharedSettings, RefTarget {
   public SoftBodySharedSettings() {
      long settingsVa = createDefault();
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> SoftBodySharedSettingsRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   public SoftBodySharedSettings(ConstSoftBodySharedSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      long refVa = toRef(copyVa);
      Runnable freeingAction = () -> SoftBodySharedSettingsRef.free(refVa);
      this.setVirtualAddress(copyVa, freeingAction);
   }

   SoftBodySharedSettings(long settingsVa) {
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> SoftBodySharedSettingsRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   public void addEdgeConstraint(ConstEdge edge) {
      long settingsVa = this.va();
      long edgeVa = edge.targetVa();
      addEdgeConstraint(settingsVa, edgeVa);
   }

   public void addFace(ConstFace face) {
      long settingsVa = this.va();
      long faceVa = face.targetVa();
      addFace(settingsVa, faceVa);
   }

   public void addInvBindMatrix(InvBind invBind) {
      long settingsVa = this.va();
      long invBindVa = invBind.va();
      addInvBindMatrix(settingsVa, invBindVa);
   }

   public void addRodBendTwistConstraint(ConstRodBendTwist constraint) {
      long settingsVa = this.va();
      long constraintVa = constraint.targetVa();
      addRodBendTwistConstraint(settingsVa, constraintVa);
   }

   public void addRodStretchShearConstraint(ConstRodStretchShear rod) {
      long settingsVa = this.va();
      long rodVa = rod.targetVa();
      addRodStretchShearConstraint(settingsVa, rodVa);
   }

   public void addSkinnedConstraint(Skinned skinned) {
      long settingsVa = this.va();
      long skinnedVa = skinned.va();
      addSkinnedConstraint(settingsVa, skinnedVa);
   }

   public void addVertex(ConstVertex vertex) {
      long settingsVa = this.va();
      long vertexVa = vertex.targetVa();
      addVertex(settingsVa, vertexVa);
   }

   public void addVolumeConstraint(ConstVolume volume) {
      long settingsVa = this.va();
      long volumeVa = volume.targetVa();
      addVolumeConstraint(settingsVa, volumeVa);
   }

   public void calculateEdgeLengths() {
      long settingsVa = this.va();
      calculateEdgeLengths(settingsVa);
   }

   public void calculateRodProperties() {
      long settingsVa = this.va();
      calculateRodProperties(settingsVa);
   }

   public void calculateSkinnedConstraintNormals() {
      long settingsVa = this.va();
      calculateSkinnedConstraintNormals(settingsVa);
   }

   public void calculateVolumeConstraintVolumes() {
      long settingsVa = this.va();
      calculateVolumeConstraintVolumes(settingsVa);
   }

   public void createConstraints(ConstVertexAttributes vertexAttributes, int numAttributes, EBendType bendType) {
      this.createConstraints(new ConstVertexAttributes[]{vertexAttributes}, bendType);
   }

   public void createConstraints(ConstVertexAttributes[] vertexAttributes, EBendType bendType) {
      this.createConstraints(vertexAttributes, bendType, JphMath.degreesToRadians(8.0F));
   }

   public void createConstraints(ConstVertexAttributes[] vertexAttributes, EBendType bendType, float angleTolerance) {
      long settingsVa = this.va();
      int numAttributes = vertexAttributes.length;
      long[] attributeVas = new long[numAttributes];

      for (int i = 0; i < numAttributes; i++) {
         attributeVas[i] = vertexAttributes[i].targetVa();
      }

      int ordinal = bendType.ordinal();
      createConstraints(settingsVa, attributeVas, ordinal, angleTolerance);
   }

   public void optimize() {
      long settingsVa = this.va();
      optimize(settingsVa);
   }

   public void restoreBinaryState(StreamIn stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      restoreBinaryState(settingsVa, streamVa);
   }

   public static SoftBodySharedSettingsRef sCreateCube(int gridSize, float gridSpacing) {
      long refVa = sCreateCubeNative(gridSize, gridSpacing);
      long targetVa = SoftBodySharedSettingsRef.getPtr(refVa);
      SoftBodySharedSettings target = new SoftBodySharedSettings(targetVa);
      return new SoftBodySharedSettingsRef(refVa, target);
   }

   public void set(ConstSoftBodySharedSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setMaterials(PhysicsMaterial material) {
      long settingsVa = this.va();
      long materialVa = material == null ? 0L : material.va();
      setMaterialsSingle(settingsVa, materialVa);
   }

   public static SettingsResult sRestoreWithMaterials(StreamIn stream, IdToSharedSettingsMap settingsMap, IdToMaterialMap materialMap) {
      long streamVa = stream.va();
      long settingsMapVa = settingsMap.va();
      long materialMapVa = materialMap.va();
      long resultVa = sRestoreWithMaterials(streamVa, settingsMapVa, materialMapVa);
      return new SettingsResult(resultVa, true);
   }

   @Override
   public int countEdgeConstraints() {
      long settingsVa = this.va();
      return countEdgeConstraints(settingsVa);
   }

   @Override
   public int countFaces() {
      long settingsVa = this.va();
      return countFaces(settingsVa);
   }

   @Override
   public int countPinnedVertices() {
      long settingsVa = this.va();
      return countPinnedVertices(settingsVa);
   }

   @Override
   public int countRodBendTwistConstraints() {
      long settingsVa = this.va();
      return countRodBendTwistConstraints(settingsVa);
   }

   @Override
   public int countRodStretchShearConstraints() {
      long settingsVa = this.va();
      return countRodStretchShearConstraints(settingsVa);
   }

   @Override
   public int countVertices() {
      long settingsVa = this.va();
      return countVertices(settingsVa);
   }

   @Override
   public int countVolumeConstraints() {
      long settingsVa = this.va();
      return countVolumeConstraints(settingsVa);
   }

   public Edge[] getEdgeConstraints() {
      long settingsVa = this.va();
      int numEdges = countEdgeConstraints(settingsVa);
      Edge[] result = new Edge[numEdges];

      for (int index = 0; index < numEdges; index++) {
         long edgeVa = getEdgeConstraint(settingsVa, index);
         result[index] = new Edge(this, edgeVa);
      }

      return result;
   }

   public RodBendTwist[] getRodBendTwistConstraints() {
      long settingsVa = this.va();
      int numConstraints = countRodBendTwistConstraints(settingsVa);
      RodBendTwist[] result = new RodBendTwist[numConstraints];

      for (int index = 0; index < numConstraints; index++) {
         long edgeVa = getRodBendTwistConstraint(settingsVa, index);
         result[index] = new RodBendTwist(this, edgeVa);
      }

      return result;
   }

   public RodStretchShear[] getRodStretchShearConstraints() {
      long settingsVa = this.va();
      int numRods = countRodBendTwistConstraints(settingsVa);
      RodStretchShear[] result = new RodStretchShear[numRods];

      for (int index = 0; index < numRods; index++) {
         long edgeVa = getRodStretchShearConstraint(settingsVa, index);
         result[index] = new RodStretchShear(this, edgeVa);
      }

      return result;
   }

   public Vertex getVertex(int index) {
      long settingsVa = this.va();
      long vertexVa = getVertex(settingsVa, index);
      return new Vertex(this, vertexVa);
   }

   public Vertex[] getVertices() {
      long settingsVa = this.va();
      int numVertices = countVertices(settingsVa);
      Vertex[] result = new Vertex[numVertices];

      for (int index = 0; index < numVertices; index++) {
         long vertexVa = getVertex(settingsVa, index);
         result[index] = new Vertex(this, vertexVa);
      }

      return result;
   }

   @Override
   public void putEdgeIndices(IntBuffer storeIndices) {
      long settingsVa = this.va();
      int bufferPosition = storeIndices.position();
      bufferPosition = putEdgeIndices(settingsVa, bufferPosition, storeIndices);
      storeIndices.position(bufferPosition);
   }

   @Override
   public void putFaceIndices(IntBuffer storeIndices) {
      long settingsVa = this.va();
      int bufferPosition = storeIndices.position();
      bufferPosition = putFaceIndices(settingsVa, bufferPosition, storeIndices);
      storeIndices.position(bufferPosition);
   }

   @Override
   public void putRodIndices(IntBuffer storeIndices) {
      long settingsVa = this.va();
      int bufferPosition = storeIndices.position();
      bufferPosition = putRodIndices(settingsVa, bufferPosition, storeIndices);
      storeIndices.position(bufferPosition);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(settingsVa, streamVa);
   }

   @Override
   public void saveWithMaterials(StreamOut stream, SharedSettingsToIdMap settingsMap, MaterialToIdMap materialMap) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      long settingsMapVa = settingsMap.va();
      long materialMapVa = materialMap.va();
      saveWithMaterials(settingsVa, streamVa, settingsMapVa, materialMapVa);
   }

   @Override
   public int getRefCount() {
      long settingsVa = this.va();
      return getRefCount(settingsVa);
   }

   @Override
   public void setEmbedded() {
      long settingsVa = this.va();
      setEmbedded(settingsVa);
   }

   public SoftBodySharedSettingsRef toRef() {
      long settingsVa = this.va();
      long refVa = toRef(settingsVa);
      return new SoftBodySharedSettingsRef(refVa, this);
   }

   static native void addEdgeConstraint(long var0, long var2);

   static native void addFace(long var0, long var2);

   static native void addInvBindMatrix(long var0, long var2);

   static native void addRodBendTwistConstraint(long var0, long var2);

   static native void addRodStretchShearConstraint(long var0, long var2);

   static native void addSkinnedConstraint(long var0, long var2);

   static native void addVertex(long var0, long var2);

   static native void addVolumeConstraint(long var0, long var2);

   private static native void assign(long var0, long var2);

   static native void calculateEdgeLengths(long var0);

   static native void calculateRodProperties(long var0);

   static native void calculateSkinnedConstraintNormals(long var0);

   static native void calculateVolumeConstraintVolumes(long var0);

   static native int countEdgeConstraints(long var0);

   static native int countFaces(long var0);

   static native int countPinnedVertices(long var0);

   static native int countRodBendTwistConstraints(long var0);

   static native int countRodStretchShearConstraints(long var0);

   static native int countVertices(long var0);

   static native int countVolumeConstraints(long var0);

   static native void createConstraints(long var0, long[] var2, int var3, float var4);

   private static native long createCopy(long var0);

   private static native long createDefault();

   static native long getEdgeConstraint(long var0, int var2);

   private static native int getRefCount(long var0);

   static native long getRodBendTwistConstraint(long var0, int var2);

   static native long getRodStretchShearConstraint(long var0, int var2);

   static native long getVertex(long var0, int var2);

   static native void optimize(long var0);

   static native int putEdgeIndices(long var0, int var2, IntBuffer var3);

   static native int putFaceIndices(long var0, int var2, IntBuffer var3);

   static native int putRodIndices(long var0, int var2, IntBuffer var3);

   static native void restoreBinaryState(long var0, long var2);

   static native void saveBinaryState(long var0, long var2);

   static native void saveWithMaterials(long var0, long var2, long var4, long var6);

   private static native long sCreateCubeNative(int var0, float var1);

   private static native void setEmbedded(long var0);

   static native void setMaterialsSingle(long var0, long var2);

   private static native long toRef(long var0);

   private static native long sRestoreWithMaterials(long var0, long var2, long var4);
}
