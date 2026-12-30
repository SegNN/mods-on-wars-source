package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;
import ivf.shaded.stephengold.joltjni.enumerate.EShapeType;
import ivf.shaded.stephengold.joltjni.readonly.ConstColor;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.RMat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public final class ShapeRefC extends JoltPhysicsObject implements ConstShape {
   private ConstShape ptr;

   public ShapeRefC() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   ShapeRefC(long refVa) {
      assert getPtr(refVa) == 0L;

      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   ShapeRefC(long refVa, ConstShape shape) {
      assert shape != null;

      this.ptr = shape;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public ConstShape getPtr() {
      return this.ptr;
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      this.ptr = Shape.newShape(targetVa);
   }

   @Override
   public void copyDebugTriangles(FloatBuffer storeBuffer) {
      long shapeVa = this.targetVa();
      int numTriangles = storeBuffer.capacity() / 9;
      Shape.copyDebugTriangles(shapeVa, numTriangles, storeBuffer);
   }

   @Override
   public int countDebugTriangles() {
      long shapeVa = this.targetVa();
      int result = Shape.countDebugTriangles(shapeVa);

      assert result > 0 : "result = " + result;

      return result;
   }

   @Override
   public void draw(DebugRenderer renderer, RMat44Arg comTransform, Vec3Arg scale, ConstColor color, boolean useMaterialColors, boolean wireframe) {
      long shapeVa = this.targetVa();
      long rendererVa = renderer.va();
      long transformVa = comTransform.targetVa();
      float scaleX = scale.getX();
      float scaleY = scale.getY();
      float scaleZ = scale.getZ();
      int colorInt = color.getUInt32();
      Shape.draw(shapeVa, rendererVa, transformVa, scaleX, scaleY, scaleZ, colorInt, useMaterialColors, wireframe);
   }

   @Override
   public void drawGetSupportFunction(DebugRenderer renderer, RMat44Arg comTransform, Vec3Arg scale, ConstColor color, boolean drawSupportDirection) {
      long shapeVa = this.targetVa();
      long rendererVa = renderer.va();
      long transformVa = comTransform.targetVa();
      float scaleX = scale.getX();
      float scaleY = scale.getY();
      float scaleZ = scale.getZ();
      int colorInt = color.getUInt32();
      Shape.drawGetSupportFunction(shapeVa, rendererVa, transformVa, scaleX, scaleY, scaleZ, colorInt, drawSupportDirection);
   }

   @Override
   public Vec3 getCenterOfMass() {
      long shapeVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      Shape.getCenterOfMass(shapeVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public float getInnerRadius() {
      long shapeVa = this.targetVa();
      return Shape.getInnerRadius(shapeVa);
   }

   @Override
   public ConstShape getLeafShape(int subShapeId, int[] storeRemainderId) {
      long currentVa = this.targetVa();
      long leafVa = Shape.getLeafShape(currentVa, subShapeId, storeRemainderId);
      ConstShape result = Shape.newShape(leafVa);
      return result;
   }

   @Override
   public AaBox getLocalBounds() {
      long shapeVa = this.targetVa();
      long boxVa = Shape.getLocalBounds(shapeVa);
      return new AaBox(boxVa, true);
   }

   @Override
   public MassProperties getMassProperties() {
      long shapeVa = this.targetVa();
      long propertiesVa = Shape.getMassProperties(shapeVa);
      return new MassProperties(propertiesVa, true);
   }

   @Override
   public ConstPhysicsMaterial getMaterial(int subShapeId) {
      long shapeVa = this.targetVa();
      long materialVa = Shape.getMaterial(shapeVa, subShapeId);
      ConstPhysicsMaterial result = new PhysicsMaterial(materialVa);
      return result;
   }

   @Override
   public int getRefCount() {
      long shapeVa = this.targetVa();
      return Shape.getRefCount(shapeVa);
   }

   @Override
   public long getRevisionCount() {
      long shapeVa = this.targetVa();
      return Shape.getUserData(shapeVa);
   }

   @Override
   public Stats getStats() {
      long shapeVa = this.targetVa();
      long statsVa = Shape.getStats(shapeVa);
      return new Stats(statsVa, true);
   }

   @Override
   public int getSubShapeIdBitsRecursive() {
      long shapeVa = this.targetVa();
      return Shape.getSubShapeIdBitsRecursive(shapeVa);
   }

   @Override
   public EShapeSubType getSubType() {
      long shapeVa = this.targetVa();
      int ordinal = Shape.getSubType(shapeVa);
      return EShapeSubType.values()[ordinal];
   }

   @Override
   public EShapeType getType() {
      long shapeVa = this.targetVa();
      int ordinal = Shape.getType(shapeVa);
      return EShapeType.values()[ordinal];
   }

   @Override
   public AaBox getWorldSpaceBounds(Mat44Arg comTransform, Vec3Arg scale) {
      long shapeVa = this.targetVa();
      long matrixVa = comTransform.targetVa();
      float sx = scale.getX();
      float sy = scale.getY();
      float sz = scale.getZ();
      long boxVa = Shape.getWorldSpaceBounds(shapeVa, matrixVa, sx, sy, sz);
      return new AaBox(boxVa, true);
   }

   @Override
   public AaBox getWorldSpaceBounds(RMat44Arg comTransform, Vec3Arg scale) {
      long shapeVa = this.targetVa();
      long rMat44Va = comTransform.targetVa();
      float sx = scale.getX();
      float sy = scale.getY();
      float sz = scale.getZ();
      long boxVa = Shape.getWorldSpaceBoundsReal(shapeVa, rMat44Va, sx, sy, sz);
      return new AaBox(boxVa, true);
   }

   @Override
   public boolean isValidScale(Vec3Arg scale) {
      long shapeVa = this.targetVa();
      float sx = scale.getX();
      float sy = scale.getY();
      float sz = scale.getZ();
      return Shape.isValidScale(shapeVa, sx, sy, sz);
   }

   @Override
   public Vec3 makeScaleValid(Vec3Arg scale) {
      long shapeVa = this.targetVa();
      FloatBuffer floatBuffer = Temporaries.floatBuffer1.get();
      scale.copyTo(floatBuffer);
      Shape.makeScaleValid(shapeVa, floatBuffer);
      return new Vec3(floatBuffer);
   }

   @Override
   public boolean mustBeStatic() {
      long shapeVa = this.targetVa();
      return Shape.mustBeStatic(shapeVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long shapeVa = this.targetVa();
      long streamVa = stream.va();
      Shape.saveBinaryState(shapeVa, streamVa);
   }

   @Override
   public ShapeResult scaleShape(Vec3Arg scaleFactors) {
      long shapeVa = this.targetVa();
      float sx = scaleFactors.getX();
      float sy = scaleFactors.getY();
      float sz = scaleFactors.getZ();
      long resultVa = Shape.scaleShape(shapeVa, sx, sy, sz);
      return new ShapeResult(resultVa, true);
   }

   @Override
   public long targetVa() {
      assert this.ptr != null;

      long result = this.targetVaOrZero();

      assert result != 0L;

      return result;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.ptr.targetVaOrZero());

      return result;
   }

   @Override
   public ShapeRefC toRefC() {
      ShapeRefC result;
      if (this.ptr == null) {
         result = new ShapeRefC();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         result = new ShapeRefC(copyVa, this.ptr);
      }

      return result;
   }

   static native long copy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   static native long getPtr(long var0);
}
