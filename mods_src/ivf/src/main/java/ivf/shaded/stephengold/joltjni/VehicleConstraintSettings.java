package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.readonly.ConstVehicleConstraintSettings;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class VehicleConstraintSettings extends ConstraintSettings implements ConstVehicleConstraintSettings {
   public VehicleConstraintSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Vehicle);
   }

   public VehicleConstraintSettings(ConstVehicleConstraintSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EConstraintSubType.Vehicle);
   }

   VehicleConstraintSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Vehicle);
   }

   public void addWheels(WheelSettings... wheelSettingsArray) {
      long constraintSettingsVa = this.va();

      for (WheelSettings wheelSettings : wheelSettingsArray) {
         long wheelSettingsVa = wheelSettings.va();
         addWheel(constraintSettingsVa, wheelSettingsVa);
      }
   }

   public void set(ConstVehicleConstraintSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setController(VehicleControllerSettings controllerSettings) {
      long constraintSettingsVa = this.va();
      long controllerSettingsVa = controllerSettings.va();
      setController(constraintSettingsVa, controllerSettingsVa);
      int controllerType = controllerSettings.controllerTypeOrdinal();
      ConstraintSettings.setControllerType(constraintSettingsVa, controllerType);
   }

   public void setForward(Vec3Arg forward) {
      long settingsVa = this.va();
      float dx = forward.getX();
      float dy = forward.getY();
      float dz = forward.getZ();
      setForward(settingsVa, dx, dy, dz);
   }

   public void setMaxPitchRollAngle(float angle) {
      long settingsVa = this.va();
      setMaxPitchRollAngle(settingsVa, angle);
   }

   public void setNumAntiRollBars(int count) {
      long settingsVa = this.va();
      setNumAntiRollBars(settingsVa, count);
   }

   public void setUp(Vec3Arg up) {
      long settingsVa = this.va();
      float dx = up.getX();
      float dy = up.getY();
      float dz = up.getZ();
      setUp(settingsVa, dx, dy, dz);
   }

   public VehicleAntiRollBar getAntiRollBar(int barIndex) {
      long settingsVa = this.va();
      long barVa = getAntiRollBar(settingsVa, barIndex);
      return new VehicleAntiRollBar(this, barVa);
   }

   public VehicleControllerSettings getController() {
      long constraintSettingsVa = this.va();
      long controllerSettingsVa = getController(constraintSettingsVa);
      return VehicleControllerSettings.newSettings(controllerSettingsVa);
   }

   @Override
   public Vec3 getForward() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getForward(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getForward(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getForward(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getMaxPitchRollAngle() {
      long settingsVa = this.va();
      return getMaxPitchRollAngle(settingsVa);
   }

   @Override
   public int getNumAntiRollBars() {
      long settingsVa = this.va();
      return getNumAntiRollBars(settingsVa);
   }

   @Override
   public int getNumWheels() {
      long settingsVa = this.va();
      return getNumWheels(settingsVa);
   }

   @Override
   public Vec3 getUp() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getUp(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getUp(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getUp(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public WheelSettings getWheel(int wheelIndex) {
      long constraintSettingsVa = this.va();
      long wheelSettingsVa = getWheel(constraintSettingsVa, wheelIndex);
      return WheelSettings.newSettings(wheelSettingsVa);
   }

   public WheelSettings[] getWheels() {
      long constraintSettingsVa = this.va();
      int numWheels = getNumWheels(constraintSettingsVa);
      WheelSettings[] result = new WheelSettings[numWheels];

      for (int wheelIndex = 0; wheelIndex < numWheels; wheelIndex++) {
         long wheelSettingsVa = getWheel(constraintSettingsVa, wheelIndex);
         WheelSettings ws = WheelSettings.newSettings(wheelSettingsVa);
         result[wheelIndex] = ws;
      }

      return result;
   }

   public VehicleConstraintSettingsRef toRef() {
      long settingsVa = this.va();
      long refVa = toRef(settingsVa);
      return new VehicleConstraintSettingsRef(refVa, this);
   }

   static native void addWheel(long var0, long var2);

   private static native void assign(long var0, long var2);

   static native long createCopy(long var0);

   static native long createDefault();

   static native long getAntiRollBar(long var0, int var2);

   static native long getController(long var0);

   static native void getForward(long var0, FloatBuffer var2);

   static native float getMaxPitchRollAngle(long var0);

   static native int getNumAntiRollBars(long var0);

   static native int getNumWheels(long var0);

   static native void getUp(long var0, FloatBuffer var2);

   static native long getWheel(long var0, int var2);

   static native void setController(long var0, long var2);

   static native void setForward(long var0, float var2, float var3, float var4);

   static native void setMaxPitchRollAngle(long var0, float var2);

   static native void setNumAntiRollBars(long var0, int var2);

   static native void setUp(long var0, float var2, float var3, float var4);

   private static native long toRef(long var0);
}
