package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstMassProperties;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;

public final class MassProperties extends JoltPhysicsObject implements ConstMassProperties {
   public MassProperties() {
      long propertiesVa = createDefault();
      this.setVirtualAddress(propertiesVa, () -> free(propertiesVa));
   }

   public MassProperties(ConstMassProperties original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   MassProperties(JoltPhysicsObject container, long propertiesVa) {
      super(container, propertiesVa);
   }

   MassProperties(long propertiesVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(propertiesVa) : null;
      this.setVirtualAddress(propertiesVa, freeingAction);
   }

   public void rotate(Mat44Arg rotation) {
      long propertiesVa = this.va();
      long matrixVa = rotation.targetVa();
      rotate(propertiesVa, matrixVa);
   }

   public void scale(Vec3Arg scaleFactors) {
      long propertiesVa = this.va();
      float x = scaleFactors.getX();
      float y = scaleFactors.getY();
      float z = scaleFactors.getZ();
      scale(propertiesVa, x, y, z);
   }

   public void scaleToMass(float mass) {
      long propertiesVa = this.va();
      scaleToMass(propertiesVa, mass);
   }

   public MassProperties set(ConstMassProperties source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
      return this;
   }

   public MassProperties setInertia(Mat44Arg inertia) {
      long propertiesVa = this.va();
      long matrixVa = inertia.targetVa();
      setInertia(propertiesVa, matrixVa);
      return this;
   }

   public MassProperties setMass(float mass) {
      long propertiesVa = this.va();
      setMass(propertiesVa, mass);
      return this;
   }

   public void setMassAndInertiaOfSolidBox(Vec3Arg boxSize, float density) {
      long propertiesVa = this.va();
      float sx = boxSize.getX();
      float sy = boxSize.getY();
      float sz = boxSize.getZ();
      setMassAndInertiaOfSolidBox(propertiesVa, sx, sy, sz, density);
   }

   public void translate(Vec3Arg offset) {
      long propertiesVa = this.va();
      float x = offset.getX();
      float y = offset.getY();
      float z = offset.getZ();
      translate(propertiesVa, x, y, z);
   }

   @Override
   public boolean decomposePrincipalMomentsOfInertia(Mat44 storeRotation, Vec3 storeDiagonal) {
      long propertiesVa = this.va();
      long matrixVa = storeRotation.va();
      float[] diagonal = new float[3];
      boolean result = decomposePrincipalMomentsOfInertia(propertiesVa, matrixVa, diagonal);
      storeDiagonal.set(diagonal);
      return result;
   }

   @Override
   public Mat44 getInertia() {
      long propertiesVa = this.va();
      long matrixVa = getInertia(propertiesVa);
      return new Mat44(matrixVa, true);
   }

   @Override
   public float getMass() {
      long propertiesVa = this.va();
      return getMass(propertiesVa);
   }

   @Override
   public boolean isEqual(ConstMassProperties other) {
      long thisVa = this.va();
      long otherVa = other.targetVa();
      return isEqual(thisVa, otherVa);
   }

   @Override
   public String toString() {
      return "MassProperties(mass=" + this.getMass() + " inertia=" + this.getInertia() + ")";
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native boolean decomposePrincipalMomentsOfInertia(long var0, long var2, float[] var4);

   private static native void free(long var0);

   private static native long getInertia(long var0);

   private static native float getMass(long var0);

   private static native boolean isEqual(long var0, long var2);

   private static native void rotate(long var0, long var2);

   private static native void scale(long var0, float var2, float var3, float var4);

   private static native void scaleToMass(long var0, float var2);

   private static native void setInertia(long var0, long var2);

   private static native void setMass(long var0, float var2);

   private static native void setMassAndInertiaOfSolidBox(long var0, float var2, float var3, float var4, float var5);

   private static native void translate(long var0, float var2, float var3, float var4);
}
