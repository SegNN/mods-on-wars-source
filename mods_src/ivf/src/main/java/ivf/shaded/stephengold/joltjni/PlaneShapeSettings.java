package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;
import ivf.shaded.stephengold.joltjni.readonly.ConstPlane;
import java.nio.FloatBuffer;

public class PlaneShapeSettings extends ShapeSettings {
   public static final float cDefaultHalfExtent = 1000.0F;

   public PlaneShapeSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Plane);
   }

   public PlaneShapeSettings(ConstPlane plane) {
      this(plane, null);
   }

   public PlaneShapeSettings(ConstPlane plane, ConstPhysicsMaterial material) {
      this(plane, material, 1000.0F);
   }

   public PlaneShapeSettings(ConstPlane plane, ConstPhysicsMaterial material, float halfExtent) {
      float nx = plane.getNormalX();
      float ny = plane.getNormalY();
      float nz = plane.getNormalZ();
      float planeConstant = plane.getConstant();
      long materialVa = material == null ? 0L : material.targetVaOrZero();
      long settingsVa = create(nx, ny, nz, planeConstant, materialVa, halfExtent);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Plane);
   }

   PlaneShapeSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Plane);
   }

   public PlaneShapeSettings(PlaneShapeSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EShapeSubType.Plane);
   }

   public float getHalfExtent() {
      long settingsVa = this.va();
      return getHalfExtent(settingsVa);
   }

   public ConstPhysicsMaterial getMaterial() {
      long settingsVa = this.va();
      long materialVa = getMaterial(settingsVa);
      ConstPhysicsMaterial result;
      if (materialVa == 0L) {
         result = null;
      } else {
         result = new PhysicsMaterial(materialVa);
      }

      return result;
   }

   public Plane getPlane() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPlane(settingsVa, storeFloats);
      return new Plane(storeFloats);
   }

   public void set(PlaneShapeSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setHalfExtent(float halfExtent) {
      long settingsVa = this.va();
      setHalfExtent(settingsVa, halfExtent);
   }

   public void setMaterial(ConstPhysicsMaterial material) {
      long settingsVa = this.va();
      long materialVa = material == null ? 0L : material.targetVaOrZero();
      setMaterial(settingsVa, materialVa);
   }

   public void setPlane(ConstPlane plane) {
      long settingsVa = this.va();
      float nx = plane.getNormalX();
      float ny = plane.getNormalY();
      float nz = plane.getNormalZ();
      float c = plane.getConstant();
      setPlane(settingsVa, nx, ny, nz, c);
   }

   private static native void assign(long var0, long var2);

   private static native long create(float var0, float var1, float var2, float var3, long var4, float var6);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native float getHalfExtent(long var0);

   private static native long getMaterial(long var0);

   private static native void getPlane(long var0, FloatBuffer var2);

   private static native void setHalfExtent(long var0, float var2);

   private static native void setMaterial(long var0, long var2);

   private static native void setPlane(long var0, float var2, float var3, float var4, float var5);
}
