package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstVehicleConstraint;
import ivf.shaded.stephengold.joltjni.readonly.ConstVehicleConstraintSettings;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class VehicleConstraint extends Constraint implements ConstVehicleConstraint {
   private final Body body;
   private VehicleCollisionTester tester;
   private final VehicleController controller;

   public VehicleConstraint(Body body, ConstVehicleConstraintSettings settings) {
      long settingsVa = settings.targetVa();

      assert VehicleConstraintSettings.getController(settingsVa) != 0L : "no controller";

      assert settings.getNumWheels() > 0 : "no wheels";

      this.body = body;
      long bodyVa = body.va();
      long constraintVa = createConstraint(bodyVa, settingsVa);
      this.setVirtualAddressAsCoOwner(constraintVa);
      long controllerVa = getController(constraintVa);
      this.controller = VehicleController.newController(this, controllerVa);
   }

   VehicleConstraint(long constraintVa) {
      this.setVirtualAddressAsCoOwner(constraintVa);
      long bodyVa = getVehicleBody(constraintVa);
      this.body = new Body(bodyVa);
      long controllerVa = getController(constraintVa);
      this.controller = VehicleController.newController(this, controllerVa);
   }

   public VehicleController getController() {
      return this.controller;
   }

   public VehicleStepListener getStepListener() {
      long constraintVa = this.va();
      long listenerVa = getStepListener(constraintVa);
      return new VehicleStepListener(this, listenerVa);
   }

   public Body getVehicleBody() {
      return this.body;
   }

   public VehicleCollisionTester getVehicleCollisionTester() {
      assert this.verifyTester();

      return this.tester;
   }

   public void overrideGravity(float ax, float ay, float az) {
      long constraintVa = this.va();
      overrideGravity(constraintVa, ax, ay, az);
   }

   public void overrideGravity(Vec3Arg acceleration) {
      float ax = acceleration.getX();
      float ay = acceleration.getY();
      float az = acceleration.getZ();
      this.overrideGravity(ax, ay, az);
   }

   public void resetGravityOverride() {
      long constraintVa = this.va();
      resetGravityOverride(constraintVa);
   }

   public void setMaxPitchRollAngle(float angle) {
      long constraintVa = this.va();
      setMaxPitchRollAngle(constraintVa, angle);
   }

   public void setNumStepsBetweenCollisionTestActive(int numSteps) {
      long constraintVa = this.va();
      setNumStepsBetweenCollisionTestActive(constraintVa, numSteps);
   }

   public void setNumStepsBetweenCollisionTestInactive(int numSteps) {
      long constraintVa = this.va();
      setNumStepsBetweenCollisionTestInactive(constraintVa, numSteps);
   }

   public void setVehicleCollisionTester(VehicleCollisionTester tester) {
      this.tester = tester;
      long constraintVa = this.va();
      long testerVa = tester.va();
      setVehicleCollisionTester(constraintVa, testerVa);
   }

   @Override
   public int countAntiRollBars() {
      long constraintVa = this.va();
      return countAntiRollBars(constraintVa);
   }

   @Override
   public int countWheels() {
      long constraintVa = this.va();
      return countWheels(constraintVa);
   }

   public VehicleAntiRollBar getAntiRollBar(int barIndex) {
      long constraintVa = this.va();
      long barVa = getAntiRollBar(constraintVa, barIndex);
      return new VehicleAntiRollBar(this, barVa);
   }

   @Override
   public Vec3 getGravityOverride() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getGravityOverride(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getGravityOverride(Vec3 storeResult) {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getGravityOverride(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getLocalForward() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLocalForward(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getLocalForward(Vec3 storeResult) {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLocalForward(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getLocalUp() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLocalUp(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getLocalUp(Vec3 storeResult) {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLocalUp(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getMaxPitchRollAngle() {
      long constraintVa = this.va();
      return getMaxPitchRollAngle(constraintVa);
   }

   @Override
   public int getNumStepsBetweenCollisionTestActive() {
      long constraintVa = this.va();
      return getNumStepsBetweenCollisionTestActive(constraintVa);
   }

   @Override
   public int getNumStepsBetweenCollisionTestInactive() {
      long constraintVa = this.va();
      return getNumStepsBetweenCollisionTestInactive(constraintVa);
   }

   public Wheel getWheel(int wheelIndex) {
      long constraintVa = this.va();
      long wheelVa = getWheel(constraintVa, wheelIndex);
      int ordinal = Constraint.getControllerType(constraintVa);
      VehicleConstraintRef ref = this.toRef();
      return Wheel.newWheel(wheelVa, ordinal, ref);
   }

   @Override
   public void getWheelLocalBasis(Wheel wheel, Vec3 storeForward, Vec3 storeUp, Vec3 storeRight) {
      long constraintVa = this.va();
      long wheelVa = wheel.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getWheelLocalBasis(constraintVa, wheelVa, storeFloats);
      storeForward.set(storeFloats);
      storeUp.set(storeFloats, 3);
      storeRight.set(storeFloats, 6);
   }

   @Override
   public void getWheelPositionAndRotation(int wheelIndex, Vec3Arg right, Vec3Arg up, RVec3 storePosition, Quat storeRotation) {
      long constraintVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      right.copyTo(storeFloats);
      up.copyTo(storeFloats, 3);
      getWheelWorldTransformComponents(constraintVa, wheelIndex, storeDoubles, storeFloats);
      storePosition.set(storeDoubles);
      storeRotation.set(storeFloats);
   }

   @Override
   public RMat44 getWheelWorldTransform(int wheelIndex, Vec3Arg right, Vec3Arg up) {
      long constraintVa = this.va();
      float rx = right.getX();
      float ry = right.getY();
      float rz = right.getZ();
      float ux = up.getX();
      float uy = up.getY();
      float uz = up.getZ();
      long matrixVa = getWheelWorldTransform(constraintVa, wheelIndex, rx, ry, rz, ux, uy, uz);
      return new RMat44(matrixVa, true);
   }

   @Override
   public Vec3 getWorldUp() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getWorldUp(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getWorldUp(Vec3 storeResult) {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getWorldUp(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public boolean isGravityOverridden() {
      long constraintVa = this.va();
      return isGravityOverridden(constraintVa);
   }

   public VehicleConstraintRef toRef() {
      long constraintVa = this.va();
      long refVa = toRef(constraintVa);
      return new VehicleConstraintRef(refVa, this);
   }

   private boolean verifyTester() {
      long expectedVa = this.tester == null ? 0L : this.tester.targetVaOrZero();
      long constraintVa = this.va();
      long testerVa = getVehicleCollisionTester(constraintVa);
      return testerVa == expectedVa;
   }

   static native int countAntiRollBars(long var0);

   static native int countWheels(long var0);

   private static native long createConstraint(long var0, long var2);

   static native long getAntiRollBar(long var0, int var2);

   static native long getController(long var0);

   static native void getGravityOverride(long var0, FloatBuffer var2);

   static native void getLocalForward(long var0, FloatBuffer var2);

   static native void getLocalUp(long var0, FloatBuffer var2);

   static native float getMaxPitchRollAngle(long var0);

   static native int getNumStepsBetweenCollisionTestActive(long var0);

   static native int getNumStepsBetweenCollisionTestInactive(long var0);

   private static native long getStepListener(long var0);

   private static native long getVehicleBody(long var0);

   private static native long getVehicleCollisionTester(long var0);

   static native long getWheel(long var0, int var2);

   static native void getWheelLocalBasis(long var0, long var2, FloatBuffer var4);

   static native long getWheelWorldTransform(long var0, int var2, float var3, float var4, float var5, float var6, float var7, float var8);

   static native void getWheelWorldTransformComponents(long var0, int var2, DoubleBuffer var3, FloatBuffer var4);

   static native void getWorldUp(long var0, FloatBuffer var2);

   static native boolean isGravityOverridden(long var0);

   static native void overrideGravity(long var0, float var2, float var3, float var4);

   static native void resetGravityOverride(long var0);

   static native void setMaxPitchRollAngle(long var0, float var2);

   private static native void setNumStepsBetweenCollisionTestActive(long var0, int var2);

   private static native void setNumStepsBetweenCollisionTestInactive(long var0, int var2);

   private static native void setVehicleCollisionTester(long var0, long var2);

   private static native long toRef(long var0);
}
