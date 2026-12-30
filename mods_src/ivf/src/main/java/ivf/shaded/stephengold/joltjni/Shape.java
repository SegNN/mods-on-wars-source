package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;
import ivf.shaded.stephengold.joltjni.enumerate.EShapeType;
import ivf.shaded.stephengold.joltjni.readonly.ConstColor;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.RMat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.RefTarget;
import java.nio.FloatBuffer;

public abstract class Shape extends NonCopyable implements ConstShape, RefTarget {
   Shape() {
   }

   static Shape newShape(long shapeVa) {
      if (shapeVa == 0L) {
         return null;
      } else {
         int ordinal = getSubType(shapeVa);
         EShapeSubType subType = EShapeSubType.values()[ordinal];
         Shape result;
         switch (subType) {
            case Box:
               result = new BoxShape(shapeVa);
               break;
            case Capsule:
               result = new CapsuleShape(shapeVa);
               break;
            case ConvexHull:
               result = new ConvexHullShape(shapeVa);
               break;
            case Cylinder:
               result = new CylinderShape(shapeVa);
               break;
            case Empty:
               result = new EmptyShape(shapeVa);
               break;
            case HeightField:
               result = new HeightFieldShape(shapeVa);
               break;
            case Mesh:
               result = new MeshShape(shapeVa);
               break;
            case MutableCompound:
               result = new MutableCompoundShape(shapeVa);
               break;
            case OffsetCenterOfMass:
               result = new OffsetCenterOfMassShape(shapeVa);
               break;
            case Plane:
               result = new PlaneShape(shapeVa);
               break;
            case RotatedTranslated:
               result = new RotatedTranslatedShape(shapeVa);
               break;
            case Scaled:
               result = new ScaledShape(shapeVa);
               break;
            case SoftBody:
               result = new SoftBodyShape(shapeVa);
               break;
            case Sphere:
               result = new SphereShape(shapeVa);
               break;
            case StaticCompound:
               result = new StaticCompoundShape(shapeVa);
               break;
            case TaperedCapsule:
               result = new TaperedCapsuleShape(shapeVa);
               break;
            case TaperedCylinder:
               result = new TaperedCylinderShape(shapeVa);
               break;
            case Triangle:
               result = new TriangleShape(shapeVa);
               break;
            default:
               throw new IllegalArgumentException("subType = " + subType);
         }

         return result;
      }
   }

   public static ShapeResult sRestoreFromBinaryState(StreamIn stream) {
      long streamVa = stream.va();
      long resultVa = sRestoreFromBinaryState(streamVa);
      return new ShapeResult(resultVa, true);
   }

   protected final void setVirtualAddressAsCoOwner(long shapeVa) {
      long refVa = toRef(shapeVa);
      Runnable freeingAction = () -> ShapeRef.free(refVa);
      this.setVirtualAddress(shapeVa, freeingAction);
   }

   @Override
   public void copyDebugTriangles(FloatBuffer storeBuffer) {
      long shapeVa = this.va();
      int numTriangles = storeBuffer.capacity() / 9;
      copyDebugTriangles(shapeVa, numTriangles, storeBuffer);
   }

   @Override
   public int countDebugTriangles() {
      long shapeVa = this.va();
      int result = countDebugTriangles(shapeVa);

      assert result > 0 : "result = " + result;

      return result;
   }

   @Override
   public void draw(DebugRenderer renderer, RMat44Arg comTransform, Vec3Arg scale, ConstColor color, boolean useMaterialColors, boolean wireframe) {
      long shapeVa = this.va();
      long rendererVa = renderer.va();
      long transformVa = comTransform.targetVa();
      float scaleX = scale.getX();
      float scaleY = scale.getY();
      float scaleZ = scale.getZ();
      int colorInt = color.getUInt32();
      draw(shapeVa, rendererVa, transformVa, scaleX, scaleY, scaleZ, colorInt, useMaterialColors, wireframe);
   }

   @Override
   public void drawGetSupportFunction(DebugRenderer renderer, RMat44Arg comTransform, Vec3Arg scale, ConstColor color, boolean drawSupportDirection) {
      long shapeVa = this.va();
      long rendererVa = renderer.va();
      long transformVa = comTransform.targetVa();
      float scaleX = scale.getX();
      float scaleY = scale.getY();
      float scaleZ = scale.getZ();
      int colorInt = color.getUInt32();
      drawGetSupportFunction(shapeVa, rendererVa, transformVa, scaleX, scaleY, scaleZ, colorInt, drawSupportDirection);
   }

   @Override
   public Vec3 getCenterOfMass() {
      long shapeVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getCenterOfMass(shapeVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public float getInnerRadius() {
      long shapeVa = this.va();
      return getInnerRadius(shapeVa);
   }

   @Override
   public ConstShape getLeafShape(int subShapeId, int[] storeRemainderId) {
      long currentVa = this.va();
      long leafVa = getLeafShape(currentVa, subShapeId, storeRemainderId);
      ConstShape result = newShape(leafVa);
      return result;
   }

   @Override
   public AaBox getLocalBounds() {
      long shapeVa = this.va();
      long boxVa = getLocalBounds(shapeVa);
      return new AaBox(boxVa, true);
   }

   @Override
   public MassProperties getMassProperties() {
      long shapeVa = this.va();
      long propertiesVa = getMassProperties(shapeVa);
      return new MassProperties(propertiesVa, true);
   }

   @Override
   public ConstPhysicsMaterial getMaterial(int subShapeId) {
      long shapeVa = this.va();
      long materialVa = getMaterial(shapeVa, subShapeId);
      ConstPhysicsMaterial result = new PhysicsMaterial(materialVa);
      return result;
   }

   @Override
   public long getRevisionCount() {
      long shapeVa = this.va();
      return getUserData(shapeVa);
   }

   @Override
   public Stats getStats() {
      long shapeVa = this.va();
      long statsVa = getStats(shapeVa);
      return new Stats(statsVa, true);
   }

   @Override
   public int getSubShapeIdBitsRecursive() {
      long shapeVa = this.va();
      return getSubShapeIdBitsRecursive(shapeVa);
   }

   @Override
   public EShapeSubType getSubType() {
      long shapeVa = this.va();
      int ordinal = getSubType(shapeVa);
      return EShapeSubType.values()[ordinal];
   }

   @Override
   public EShapeType getType() {
      long shapeVa = this.va();
      int ordinal = getType(shapeVa);
      return EShapeType.values()[ordinal];
   }

   @Override
   public AaBox getWorldSpaceBounds(Mat44Arg comTransform, Vec3Arg scale) {
      long shapeVa = this.va();
      long matrixVa = comTransform.targetVa();
      float sx = scale.getX();
      float sy = scale.getY();
      float sz = scale.getZ();
      long boxVa = getWorldSpaceBounds(shapeVa, matrixVa, sx, sy, sz);
      return new AaBox(boxVa, true);
   }

   @Override
   public AaBox getWorldSpaceBounds(RMat44Arg comTransform, Vec3Arg scale) {
      long shapeVa = this.va();
      long rMat44Va = comTransform.targetVa();
      float sx = scale.getX();
      float sy = scale.getY();
      float sz = scale.getZ();
      long boxVa = getWorldSpaceBoundsReal(shapeVa, rMat44Va, sx, sy, sz);
      return new AaBox(boxVa, true);
   }

   @Override
   public boolean isValidScale(Vec3Arg scale) {
      long shapeVa = this.va();
      float sx = scale.getX();
      float sy = scale.getY();
      float sz = scale.getZ();
      return isValidScale(shapeVa, sx, sy, sz);
   }

   @Override
   public Vec3 makeScaleValid(Vec3Arg scale) {
      long shapeVa = this.va();
      FloatBuffer floatBuffer = Temporaries.floatBuffer1.get();
      scale.copyTo(floatBuffer);
      makeScaleValid(shapeVa, floatBuffer);
      return new Vec3(floatBuffer);
   }

   @Override
   public boolean mustBeStatic() {
      long shapeVa = this.va();
      return mustBeStatic(shapeVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long shapeVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(shapeVa, streamVa);
   }

   @Override
   public ShapeResult scaleShape(Vec3Arg scaleFactors) {
      long shapeVa = this.va();
      float sx = scaleFactors.getX();
      float sy = scaleFactors.getY();
      float sz = scaleFactors.getZ();
      long resultVa = scaleShape(shapeVa, sx, sy, sz);
      return new ShapeResult(resultVa, true);
   }

   @Override
   public ShapeRefC toRefC() {
      long shapeVa = this.va();
      long refVa = toRefC(shapeVa);
      return new ShapeRefC(refVa, this);
   }

   @Override
   public int getRefCount() {
      long shapeVa = this.va();
      return getRefCount(shapeVa);
   }

   @Override
   public void setEmbedded() {
      long shapeVa = this.va();
      setEmbedded(shapeVa);
   }

   public ShapeRef toRef() {
      long shapeVa = this.va();
      long refVa = toRef(shapeVa);
      return new ShapeRef(refVa, this);
   }

   static native void copyDebugTriangles(long var0, int var2, FloatBuffer var3);

   static native int countDebugTriangles(long var0);

   static native void draw(long var0, long var2, long var4, float var6, float var7, float var8, int var9, boolean var10, boolean var11);

   static native void drawGetSupportFunction(long var0, long var2, long var4, float var6, float var7, float var8, int var9, boolean var10);

   static native void getCenterOfMass(long var0, FloatBuffer var2);

   static native float getInnerRadius(long var0);

   static native long getLeafShape(long var0, int var2, int[] var3);

   static native long getLocalBounds(long var0);

   static native long getMassProperties(long var0);

   static native long getMaterial(long var0, int var2);

   static native int getRefCount(long var0);

   static native long getStats(long var0);

   static native int getSubShapeIdBitsRecursive(long var0);

   static native int getSubType(long var0);

   static native int getType(long var0);

   static native long getUserData(long var0);

   static native long getWorldSpaceBounds(long var0, long var2, float var4, float var5, float var6);

   static native long getWorldSpaceBoundsReal(long var0, long var2, float var4, float var5, float var6);

   static native boolean isValidScale(long var0, float var2, float var3, float var4);

   static native void makeScaleValid(long var0, FloatBuffer var2);

   static native boolean mustBeStatic(long var0);

   static native void saveBinaryState(long var0, long var2);

   static native long scaleShape(long var0, float var2, float var3, float var4);

   private static native void setEmbedded(long var0);

   private static native long sRestoreFromBinaryState(long var0);

   private static native long toRef(long var0);

   private static native long toRefC(long var0);
}
