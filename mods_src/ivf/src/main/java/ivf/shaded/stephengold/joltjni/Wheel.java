package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstWheel;
import ivf.shaded.stephengold.joltjni.readonly.ConstWheelSettings;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class Wheel extends NonCopyable implements ConstWheel {
   Wheel(VehicleConstraintRef container, long wheelVa) {
      super(container, wheelVa);
   }

   static Wheel newWheel(long wheelVa, int ordinal, VehicleConstraintRef containerRef) {
      if (wheelVa == 0L) {
         return null;
      } else {
         Wheel result;
         switch (ordinal) {
            case 2:
            case 4:
               result = new WheelWv(containerRef, wheelVa);
               break;
            case 3:
               result = new WheelTv(containerRef, wheelVa);
               break;
            default:
               throw new IllegalArgumentException("ordinal = " + ordinal);
         }

         return result;
      }
   }

   @Override
   public float getAngularVelocity() {
      long wheelVa = this.va();
      return getAngularVelocity(wheelVa);
   }

   @Override
   public int getContactBodyId() {
      long wheelVa = this.va();
      return getContactBodyId(wheelVa);
   }

   @Override
   public Vec3 getContactLateral() {
      long wheelVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getContactLateral(wheelVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getContactLateral(Vec3 storeResult) {
      long wheelVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getContactLateral(wheelVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getContactLongitudinal() {
      long wheelVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getContactLongitudinal(wheelVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getContactLongitudinal(Vec3 storeResult) {
      long wheelVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getContactLongitudinal(wheelVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getContactNormal() {
      long wheelVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getContactNormal(wheelVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getContactNormal(Vec3 storeResult) {
      long wheelVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getContactNormal(wheelVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getContactPointVelocity() {
      long wheelVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getContactPointVelocity(wheelVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getContactPointVelocity(Vec3 storeResult) {
      long wheelVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getContactPointVelocity(wheelVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public RVec3 getContactPosition() {
      long wheelVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getContactPosition(wheelVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   @Override
   public void getContactPosition(RVec3 storeResult) {
      long wheelVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getContactPosition(wheelVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   @Override
   public int getContactSubShapeId() {
      long wheelVa = this.va();
      return getContactSubShapeId(wheelVa);
   }

   @Override
   public float getLateralLambda() {
      long wheelVa = this.va();
      return getLateralLambda(wheelVa);
   }

   @Override
   public float getLongitudinalLambda() {
      long wheelVa = this.va();
      return getLongitudinalLambda(wheelVa);
   }

   @Override
   public float getRotationAngle() {
      long wheelVa = this.va();
      return getRotationAngle(wheelVa);
   }

   @Override
   public ConstWheelSettings getSettings() {
      long wheelVa = this.va();
      long settingsVa = getSettings(wheelVa);
      ConstWheelSettings result = WheelSettings.newSettings(settingsVa);
      return result;
   }

   @Override
   public float getSteerAngle() {
      long wheelVa = this.va();
      return getSteerAngle(wheelVa);
   }

   @Override
   public float getSuspensionLambda() {
      long wheelVa = this.va();
      return getSuspensionLambda(wheelVa);
   }

   @Override
   public float getSuspensionLength() {
      long wheelVa = this.va();
      return getSuspensionLength(wheelVa);
   }

   @Override
   public boolean hasContact() {
      long wheelVa = this.va();
      return hasContact(wheelVa);
   }

   @Override
   public boolean hasHitHardPoint() {
      long wheelVa = this.va();
      return hasHitHardPoint(wheelVa);
   }

   private static native float getAngularVelocity(long var0);

   private static native int getContactBodyId(long var0);

   private static native void getContactLateral(long var0, FloatBuffer var2);

   private static native void getContactLongitudinal(long var0, FloatBuffer var2);

   private static native void getContactNormal(long var0, FloatBuffer var2);

   private static native void getContactPointVelocity(long var0, FloatBuffer var2);

   private static native void getContactPosition(long var0, DoubleBuffer var2);

   private static native int getContactSubShapeId(long var0);

   private static native float getLateralLambda(long var0);

   private static native float getLongitudinalLambda(long var0);

   private static native float getRotationAngle(long var0);

   private static native long getSettings(long var0);

   private static native float getSteerAngle(long var0);

   private static native float getSuspensionLambda(long var0);

   private static native float getSuspensionLength(long var0);

   private static native boolean hasContact(long var0);

   private static native boolean hasHitHardPoint(long var0);
}
