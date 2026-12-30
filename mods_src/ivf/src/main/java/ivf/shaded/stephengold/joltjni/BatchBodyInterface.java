package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EActivation;
import ivf.shaded.stephengold.joltjni.readonly.ConstBodyIdArray;
import java.nio.ByteBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;

public class BatchBodyInterface extends BodyInterface {
   BatchBodyInterface(PhysicsSystem system, long bodyInterfaceVa) {
      super(system, bodyInterfaceVa);
   }

   public void areActive(ConstBodyIdArray bodyIds, ByteBuffer storeStatus) {
      int numBodies = bodyIds.length();

      assert storeStatus.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      areActive(bodyInterfaceVa, arrayVa, numBodies, storeStatus);
   }

   public void areAdded(ConstBodyIdArray bodyIds, ByteBuffer storeStatus) {
      int numBodies = bodyIds.length();

      assert storeStatus.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      areAdded(bodyInterfaceVa, arrayVa, numBodies, storeStatus);
   }

   public void areSensors(ConstBodyIdArray bodyIds, ByteBuffer storeStatus) {
      int numBodies = bodyIds.length();

      assert storeStatus.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      areSensors(bodyInterfaceVa, arrayVa, numBodies, storeStatus);
   }

   public void getAngularVelocities(ConstBodyIdArray bodyIds, FloatBuffer storeVelocities) {
      int numBodies = bodyIds.length();

      assert storeVelocities.capacity() >= numBodies * 3;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getAngularVelocities(bodyInterfaceVa, arrayVa, numBodies, storeVelocities);
   }

   public void getBodyTypes(ConstBodyIdArray bodyIds, ByteBuffer storeTypes) {
      int numBodies = bodyIds.length();

      assert storeTypes.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getBodyTypes(bodyInterfaceVa, arrayVa, numBodies, storeTypes);
   }

   public void getCenterOfMassPositions(ConstBodyIdArray bodyIds, DoubleBuffer storePositions) {
      int numBodies = bodyIds.length();

      assert storePositions.capacity() >= numBodies * 3;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getCenterOfMassPositions(bodyInterfaceVa, arrayVa, numBodies, storePositions);
   }

   public void getCenterOfMassTransforms(ConstBodyIdArray bodyIds, RMat44Array storeMatrices) {
      int numBodies = bodyIds.length();
      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      long matricesVa = storeMatrices.va();
      getCenterOfMassTransforms(bodyInterfaceVa, arrayVa, numBodies, matricesVa);
   }

   public void getFrictions(ConstBodyIdArray bodyIds, FloatBuffer storeFrictions) {
      int numBodies = bodyIds.length();

      assert storeFrictions.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getFrictions(bodyInterfaceVa, arrayVa, numBodies, storeFrictions);
   }

   public void getGravityFactors(ConstBodyIdArray bodyIds, FloatBuffer storeFactors) {
      int numBodies = bodyIds.length();

      assert storeFactors.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getGravityFactors(bodyInterfaceVa, arrayVa, numBodies, storeFactors);
   }

   public void getInverseInertias(ConstBodyIdArray bodyIds, Mat44Array storeMatrices) {
      int numBodies = bodyIds.length();
      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      long matricesVa = storeMatrices.va();
      getInverseInertias(bodyInterfaceVa, arrayVa, numBodies, matricesVa);
   }

   public void getLinearVelocities(ConstBodyIdArray bodyIds, FloatBuffer storeVelocities) {
      int numBodies = bodyIds.length();

      assert storeVelocities.capacity() >= numBodies * 3;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getLinearVelocities(bodyInterfaceVa, arrayVa, numBodies, storeVelocities);
   }

   public void getMotionQualities(ConstBodyIdArray bodyIds, ByteBuffer storeQualities) {
      int numBodies = bodyIds.length();

      assert storeQualities.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getMotionQualities(bodyInterfaceVa, arrayVa, numBodies, storeQualities);
   }

   public void getMotionTypes(ConstBodyIdArray bodyIds, ByteBuffer storeTypes) {
      int numBodies = bodyIds.length();

      assert storeTypes.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getMotionTypes(bodyInterfaceVa, arrayVa, numBodies, storeTypes);
   }

   public void getObjectLayers(ConstBodyIdArray bodyIds, IntBuffer storeLayers) {
      int numBodies = bodyIds.length();

      assert storeLayers.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getObjectLayers(bodyInterfaceVa, arrayVa, numBodies, storeLayers);
   }

   public void getPositions(ConstBodyIdArray bodyIds, DoubleBuffer storeLocations) {
      int numBodies = bodyIds.length();

      assert storeLocations.capacity() >= numBodies * 3;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getPositions(bodyInterfaceVa, arrayVa, numBodies, storeLocations);
   }

   public void getRestitutions(ConstBodyIdArray bodyIds, FloatBuffer storeRestitutions) {
      int numBodies = bodyIds.length();

      assert storeRestitutions.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getRestitutions(bodyInterfaceVa, arrayVa, numBodies, storeRestitutions);
   }

   public void getRotations(ConstBodyIdArray bodyIds, FloatBuffer storeOrientations) {
      int numBodies = bodyIds.length();

      assert storeOrientations.capacity() >= numBodies * 4;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getRotations(bodyInterfaceVa, arrayVa, numBodies, storeOrientations);
   }

   public void getShapes(ConstBodyIdArray bodyIds, ShapeRefCArray storeShapes) {
      int numBodies = bodyIds.length();
      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      long shapesVa = storeShapes.va();
      getShapes(bodyInterfaceVa, arrayVa, numBodies, shapesVa);
   }

   public void getTransformedShapes(ConstBodyIdArray bodyIds, TransformedShapeArray storeShapes) {
      int numBodies = bodyIds.length();
      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      long shapesVa = storeShapes.va();
      getTransformedShapes(bodyInterfaceVa, arrayVa, numBodies, shapesVa);
   }

   public void getUseManifoldReductions(ConstBodyIdArray bodyIds, ByteBuffer storeStatus) {
      int numBodies = bodyIds.length();

      assert storeStatus.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getUseManifoldReductions(bodyInterfaceVa, arrayVa, numBodies, storeStatus);
   }

   public void getUserData(ConstBodyIdArray bodyIds, LongBuffer storeData) {
      int numBodies = bodyIds.length();

      assert storeData.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      getUserData(bodyInterfaceVa, arrayVa, numBodies, storeData);
   }

   public void setAngularVelocities(ConstBodyIdArray bodyIds, FloatBuffer velocities) {
      int numBodies = bodyIds.length();

      assert velocities.capacity() >= numBodies * 3;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      setAngularVelocities(bodyInterfaceVa, arrayVa, numBodies, velocities);
   }

   public void setFrictions(ConstBodyIdArray bodyIds, FloatBuffer frictions) {
      int numBodies = bodyIds.length();

      assert frictions.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      setFrictions(bodyInterfaceVa, arrayVa, numBodies, frictions);
   }

   public void setGravityFactors(ConstBodyIdArray bodyIds, FloatBuffer factors) {
      int numBodies = bodyIds.length();

      assert factors.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      setGravityFactors(bodyInterfaceVa, arrayVa, numBodies, factors);
   }

   public void setLinearVelocities(ConstBodyIdArray bodyIds, FloatBuffer velocities) {
      int numBodies = bodyIds.length();

      assert velocities.capacity() >= numBodies * 3;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      setLinearVelocities(bodyInterfaceVa, arrayVa, numBodies, velocities);
   }

   public void setObjectLayers(ConstBodyIdArray bodyIds, IntBuffer layers) {
      int numBodies = bodyIds.length();

      assert layers.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      setObjectLayers(bodyInterfaceVa, arrayVa, numBodies, layers);
   }

   public void setPositions(ConstBodyIdArray bodyIds, DoubleBuffer locations, EActivation activation) {
      int numBodies = bodyIds.length();

      assert locations.capacity() >= numBodies * 3;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      int activationOrdinal = activation.ordinal();
      setPositions(bodyInterfaceVa, arrayVa, numBodies, locations, activationOrdinal);
   }

   public void setRestitutions(ConstBodyIdArray bodyIds, FloatBuffer restitutions) {
      int numBodies = bodyIds.length();

      assert restitutions.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      setRestitutions(bodyInterfaceVa, arrayVa, numBodies, restitutions);
   }

   public void setUserData(ConstBodyIdArray bodyIds, LongBuffer data) {
      int numBodies = bodyIds.length();

      assert data.capacity() >= numBodies;

      long bodyInterfaceVa = this.va();
      long arrayVa = bodyIds.targetVa();
      setUserData(bodyInterfaceVa, arrayVa, numBodies, data);
   }

   private static native void areActive(long var0, long var2, int var4, ByteBuffer var5);

   private static native void areAdded(long var0, long var2, int var4, ByteBuffer var5);

   private static native void areSensors(long var0, long var2, int var4, ByteBuffer var5);

   private static native void getAngularVelocities(long var0, long var2, int var4, FloatBuffer var5);

   private static native void getBodyTypes(long var0, long var2, int var4, ByteBuffer var5);

   private static native void getCenterOfMassPositions(long var0, long var2, int var4, DoubleBuffer var5);

   private static native void getCenterOfMassTransforms(long var0, long var2, int var4, long var5);

   private static native void getFrictions(long var0, long var2, int var4, FloatBuffer var5);

   private static native void getGravityFactors(long var0, long var2, int var4, FloatBuffer var5);

   private static native void getInverseInertias(long var0, long var2, int var4, long var5);

   private static native void getLinearVelocities(long var0, long var2, int var4, FloatBuffer var5);

   private static native void getMotionQualities(long var0, long var2, int var4, ByteBuffer var5);

   private static native void getMotionTypes(long var0, long var2, int var4, ByteBuffer var5);

   private static native void getObjectLayers(long var0, long var2, int var4, IntBuffer var5);

   private static native void getPositions(long var0, long var2, int var4, DoubleBuffer var5);

   private static native void getRestitutions(long var0, long var2, int var4, FloatBuffer var5);

   private static native void getRotations(long var0, long var2, int var4, FloatBuffer var5);

   private static native void getShapes(long var0, long var2, int var4, long var5);

   private static native void getTransformedShapes(long var0, long var2, int var4, long var5);

   private static native void getUseManifoldReductions(long var0, long var2, int var4, ByteBuffer var5);

   private static native void getUserData(long var0, long var2, int var4, LongBuffer var5);

   private static native void setAngularVelocities(long var0, long var2, int var4, FloatBuffer var5);

   private static native void setFrictions(long var0, long var2, int var4, FloatBuffer var5);

   private static native void setGravityFactors(long var0, long var2, int var4, FloatBuffer var5);

   private static native void setLinearVelocities(long var0, long var2, int var4, FloatBuffer var5);

   private static native void setObjectLayers(long var0, long var2, int var4, IntBuffer var5);

   private static native void setPositions(long var0, long var2, int var4, DoubleBuffer var5, int var6);

   private static native void setRestitutions(long var0, long var2, int var4, FloatBuffer var5);

   private static native void setUserData(long var0, long var2, int var4, LongBuffer var5);
}
