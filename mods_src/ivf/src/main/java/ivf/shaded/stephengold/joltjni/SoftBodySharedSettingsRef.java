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
import ivf.shaded.stephengold.joltjni.streamutils.MaterialToIdMap;
import ivf.shaded.stephengold.joltjni.streamutils.SharedSettingsToIdMap;
import ivf.shaded.stephengold.joltjni.template.Ref;
import java.nio.IntBuffer;

public final class SoftBodySharedSettingsRef extends Ref implements ConstSoftBodySharedSettings {
   public SoftBodySharedSettingsRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   SoftBodySharedSettingsRef(long refVa) {
      assert getPtr(refVa) == 0L;

      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   SoftBodySharedSettingsRef(long refVa, SoftBodySharedSettings settings) {
      assert settings != null;

      this.ptr = settings;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public void addEdgeConstraint(ConstEdge edge) {
      long settingsVa = this.targetVa();
      long edgeVa = edge.targetVa();
      SoftBodySharedSettings.addEdgeConstraint(settingsVa, edgeVa);
   }

   public void addFace(ConstFace face) {
      long settingsVa = this.targetVa();
      long faceVa = face.targetVa();
      SoftBodySharedSettings.addFace(settingsVa, faceVa);
   }

   public void addInvBindMatrix(InvBind invBind) {
      long settingsVa = this.targetVa();
      long invBindVa = invBind.va();
      SoftBodySharedSettings.addInvBindMatrix(settingsVa, invBindVa);
   }

   public void addRodBendTwistConstraint(ConstRodBendTwist constraint) {
      long settingsVa = this.targetVa();
      long constraintVa = constraint.targetVa();
      SoftBodySharedSettings.addRodBendTwistConstraint(settingsVa, constraintVa);
   }

   public void addRodStretchShearConstraint(ConstRodStretchShear rod) {
      long settingsVa = this.targetVa();
      long rodVa = rod.targetVa();
      SoftBodySharedSettings.addRodStretchShearConstraint(settingsVa, rodVa);
   }

   public void addSkinnedConstraint(Skinned skinned) {
      long settingsVa = this.targetVa();
      long skinnedVa = skinned.va();
      SoftBodySharedSettings.addSkinnedConstraint(settingsVa, skinnedVa);
   }

   public void addVertex(ConstVertex vertex) {
      long settingsVa = this.targetVa();
      long vertexVa = vertex.targetVa();
      SoftBodySharedSettings.addVertex(settingsVa, vertexVa);
   }

   public void addVolumeConstraint(ConstVolume volume) {
      long settingsVa = this.targetVa();
      long volumeVa = volume.targetVa();
      SoftBodySharedSettings.addVolumeConstraint(settingsVa, volumeVa);
   }

   public void calculateEdgeLengths() {
      long settingsVa = this.targetVa();
      SoftBodySharedSettings.calculateEdgeLengths(settingsVa);
   }

   public void calculateRodProperties() {
      long settingsVa = this.targetVa();
      SoftBodySharedSettings.calculateRodProperties(settingsVa);
   }

   public void calculateSkinnedConstraintNormals() {
      long settingsVa = this.targetVa();
      SoftBodySharedSettings.calculateSkinnedConstraintNormals(settingsVa);
   }

   public void calculateVolumeConstraintVolumes() {
      long settingsVa = this.targetVa();
      SoftBodySharedSettings.calculateVolumeConstraintVolumes(settingsVa);
   }

   public void createConstraints(ConstVertexAttributes vertexAttributes, int numAttributes, EBendType bendType) {
      this.createConstraints(new ConstVertexAttributes[]{vertexAttributes}, bendType);
   }

   public void createConstraints(ConstVertexAttributes[] vertexAttributes, EBendType bendType) {
      this.createConstraints(vertexAttributes, bendType, JphMath.degreesToRadians(8.0F));
   }

   public void createConstraints(ConstVertexAttributes[] vertexAttributes, EBendType bendType, float angleTolerance) {
      long settingsVa = this.targetVa();
      int numAttributes = vertexAttributes.length;
      long[] attributeVas = new long[numAttributes];

      for (int i = 0; i < numAttributes; i++) {
         attributeVas[i] = vertexAttributes[i].targetVa();
      }

      int ordinal = bendType.ordinal();
      SoftBodySharedSettings.createConstraints(settingsVa, attributeVas, ordinal, angleTolerance);
   }

   public void optimize() {
      long settingsVa = this.targetVa();
      SoftBodySharedSettings.optimize(settingsVa);
   }

   public void setMaterials(PhysicsMaterial material) {
      long settingsVa = this.targetVa();
      long materialVa = material == null ? 0L : material.va();
      SoftBodySharedSettings.setMaterialsSingle(settingsVa, materialVa);
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      if (targetVa == 0L) {
         this.ptr = null;
      } else {
         this.ptr = new SoftBodySharedSettings(targetVa);
      }
   }

   @Override
   public int countEdgeConstraints() {
      long settingsVa = this.targetVa();
      return SoftBodySharedSettings.countEdgeConstraints(settingsVa);
   }

   @Override
   public int countFaces() {
      long settingsVa = this.targetVa();
      return SoftBodySharedSettings.countFaces(settingsVa);
   }

   @Override
   public int countPinnedVertices() {
      long settingsVa = this.targetVa();
      return SoftBodySharedSettings.countPinnedVertices(settingsVa);
   }

   @Override
   public int countRodBendTwistConstraints() {
      long settingsVa = this.targetVa();
      return SoftBodySharedSettings.countRodBendTwistConstraints(settingsVa);
   }

   @Override
   public int countRodStretchShearConstraints() {
      long settingsVa = this.targetVa();
      return SoftBodySharedSettings.countRodStretchShearConstraints(settingsVa);
   }

   @Override
   public int countVertices() {
      long settingsVa = this.targetVa();
      return SoftBodySharedSettings.countVertices(settingsVa);
   }

   @Override
   public int countVolumeConstraints() {
      long settingsVa = this.targetVa();
      return SoftBodySharedSettings.countVolumeConstraints(settingsVa);
   }

   public Edge[] getEdgeConstraints() {
      long settingsVa = this.targetVa();
      int numEdges = SoftBodySharedSettings.countEdgeConstraints(settingsVa);
      Edge[] result = new Edge[numEdges];

      for (int index = 0; index < numEdges; index++) {
         long edgeVa = SoftBodySharedSettings.getEdgeConstraint(settingsVa, index);
         result[index] = new Edge(this, edgeVa);
      }

      return result;
   }

   public RodBendTwist[] getRodBendTwistConstraints() {
      long settingsVa = this.targetVa();
      int numConstraints = SoftBodySharedSettings.countRodBendTwistConstraints(settingsVa);
      RodBendTwist[] result = new RodBendTwist[numConstraints];

      for (int index = 0; index < numConstraints; index++) {
         long edgeVa = SoftBodySharedSettings.getRodBendTwistConstraint(settingsVa, index);
         result[index] = new RodBendTwist(this, edgeVa);
      }

      return result;
   }

   public RodStretchShear[] getRodStretchShearConstraints() {
      long settingsVa = this.targetVa();
      int numRods = SoftBodySharedSettings.countRodBendTwistConstraints(settingsVa);
      RodStretchShear[] result = new RodStretchShear[numRods];

      for (int index = 0; index < numRods; index++) {
         long rodVa = SoftBodySharedSettings.getRodStretchShearConstraint(settingsVa, index);
         result[index] = new RodStretchShear(this, rodVa);
      }

      return result;
   }

   public Vertex getVertex(int index) {
      long settingsVa = this.targetVa();
      long vertexVa = SoftBodySharedSettings.getVertex(settingsVa, index);
      return new Vertex(this, vertexVa);
   }

   public Vertex[] getVertices() {
      long settingsVa = this.targetVa();
      int numVertices = SoftBodySharedSettings.countVertices(settingsVa);
      Vertex[] result = new Vertex[numVertices];

      for (int index = 0; index < numVertices; index++) {
         long vertexVa = SoftBodySharedSettings.getVertex(settingsVa, index);
         result[index] = new Vertex(this, vertexVa);
      }

      return result;
   }

   @Override
   public void putEdgeIndices(IntBuffer storeIndices) {
      long settingsVa = this.targetVa();
      int bufferPosition = storeIndices.position();
      bufferPosition = SoftBodySharedSettings.putEdgeIndices(settingsVa, bufferPosition, storeIndices);
      storeIndices.position(bufferPosition);
   }

   @Override
   public void putFaceIndices(IntBuffer storeIndices) {
      long settingsVa = this.targetVa();
      int bufferPosition = storeIndices.position();
      bufferPosition = SoftBodySharedSettings.putFaceIndices(settingsVa, bufferPosition, storeIndices);
      storeIndices.position(bufferPosition);
   }

   @Override
   public void putRodIndices(IntBuffer storeIndices) {
      long settingsVa = this.targetVa();
      int bufferPosition = storeIndices.position();
      bufferPosition = SoftBodySharedSettings.putRodIndices(settingsVa, bufferPosition, storeIndices);
      storeIndices.position(bufferPosition);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long settingsVa = this.targetVa();
      long streamVa = stream.va();
      SoftBodySharedSettings.saveBinaryState(settingsVa, streamVa);
   }

   @Override
   public void saveWithMaterials(StreamOut stream, SharedSettingsToIdMap settingsMap, MaterialToIdMap materialMap) {
      long settingsVa = this.targetVa();
      long streamVa = stream.va();
      long settingsMapVa = settingsMap.va();
      long materialMapVa = materialMap.va();
      SoftBodySharedSettings.saveWithMaterials(settingsVa, streamVa, settingsMapVa, materialMapVa);
   }

   public SoftBodySharedSettings getPtr() {
      return (SoftBodySharedSettings)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public SoftBodySharedSettingsRef toRef() {
      SoftBodySharedSettingsRef result;
      if (this.ptr == null) {
         result = new SoftBodySharedSettingsRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         SoftBodySharedSettings settings = (SoftBodySharedSettings)this.ptr;
         result = new SoftBodySharedSettingsRef(copyVa, settings);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   static native long getPtr(long var0);
}
