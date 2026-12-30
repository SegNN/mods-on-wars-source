package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstVehicleConstraintSettings;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.Ref;
import java.nio.FloatBuffer;

public final class VehicleConstraintSettingsRef extends Ref implements ConstVehicleConstraintSettings {
   public VehicleConstraintSettingsRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   VehicleConstraintSettingsRef(long refVa, VehicleConstraintSettings settings) {
      assert settings != null;

      this.ptr = settings;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public void addWheels(WheelSettings... wheelSettingsArray) {
      long constraintSettingsVa = this.targetVa();

      for (WheelSettings wheelSettings : wheelSettingsArray) {
         long wheelSettingsVa = wheelSettings.va();
         VehicleConstraintSettings.addWheel(constraintSettingsVa, wheelSettingsVa);
      }
   }

   public void setController(VehicleControllerSettings controllerSettings) {
      long constraintSettingsVa = this.targetVa();
      long controllerSettingsVa = controllerSettings.va();
      VehicleConstraintSettings.setController(constraintSettingsVa, controllerSettingsVa);
      int controllerType = controllerSettings.controllerTypeOrdinal();
      ConstraintSettings.setControllerType(constraintSettingsVa, controllerType);
   }

   public void setForward(float dx, float dy, float dz) {
      long settingsVa = this.targetVa();
      VehicleConstraintSettings.setForward(settingsVa, dx, dy, dz);
   }

   public void setForward(Vec3Arg forward) {
      long settingsVa = this.targetVa();
      float dx = forward.getX();
      float dy = forward.getY();
      float dz = forward.getZ();
      VehicleConstraintSettings.setForward(settingsVa, dx, dy, dz);
   }

   public void setMaxPitchRollAngle(float angle) {
      long settingsVa = this.targetVa();
      VehicleConstraintSettings.setMaxPitchRollAngle(settingsVa, angle);
   }

   public void setNumAntiRollBars(int count) {
      long settingsVa = this.targetVa();
      VehicleConstraintSettings.setNumAntiRollBars(settingsVa, count);
   }

   public void setUp(float dx, float dy, float dz) {
      long settingsVa = this.targetVa();
      VehicleConstraintSettings.setUp(settingsVa, dx, dy, dz);
   }

   public void setUp(Vec3Arg up) {
      long settingsVa = this.targetVa();
      float dx = up.getX();
      float dy = up.getY();
      float dz = up.getZ();
      VehicleConstraintSettings.setUp(settingsVa, dx, dy, dz);
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      if (targetVa == 0L) {
         this.ptr = null;
      } else {
         this.ptr = new VehicleConstraintSettings(targetVa);
      }
   }

   public VehicleAntiRollBar getAntiRollBar(int barIndex) {
      long settingsVa = this.targetVa();
      long barVa = VehicleConstraintSettings.getAntiRollBar(settingsVa, barIndex);
      return new VehicleAntiRollBar(this, barVa);
   }

   @Override
   public int getConstraintPriority() {
      long settingsVa = this.targetVa();
      return ConstraintSettings.getConstraintPriority(settingsVa);
   }

   public VehicleControllerSettings getController() {
      long constraintSettingsVa = this.targetVa();
      long controllerSettingsVa = VehicleConstraintSettings.getController(constraintSettingsVa);
      return VehicleControllerSettings.newSettings(controllerSettingsVa);
   }

   @Override
   public int getControllerType() {
      long settingsVa = this.targetVa();
      return ConstraintSettings.getControllerType(settingsVa);
   }

   @Override
   public float getDrawConstraintSize() {
      long settingsVa = this.targetVa();
      return ConstraintSettings.getDrawConstraintSize(settingsVa);
   }

   @Override
   public boolean getEnabled() {
      long settingsVa = this.targetVa();
      return ConstraintSettings.getEnabled(settingsVa);
   }

   @Override
   public Vec3 getForward() {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      VehicleConstraintSettings.getForward(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getForward(Vec3 storeResult) {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      VehicleConstraintSettings.getForward(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getMaxPitchRollAngle() {
      long settingsVa = this.targetVa();
      return VehicleConstraintSettings.getMaxPitchRollAngle(settingsVa);
   }

   @Override
   public int getNumAntiRollBars() {
      long settingsVa = this.targetVa();
      return VehicleConstraintSettings.getNumAntiRollBars(settingsVa);
   }

   @Override
   public int getNumPositionStepsOverride() {
      long settingsVa = this.targetVa();
      return ConstraintSettings.getNumPositionStepsOverride(settingsVa);
   }

   @Override
   public int getNumVelocityStepsOverride() {
      long settingsVa = this.targetVa();
      return ConstraintSettings.getNumVelocityStepsOverride(settingsVa);
   }

   @Override
   public int getNumWheels() {
      long settingsVa = this.targetVa();
      return VehicleConstraintSettings.getNumWheels(settingsVa);
   }

   @Override
   public Rtti getRtti() {
      long jpoVa = this.targetVa();
      long resultVa = SerializableObject.getRtti(jpoVa);
      return new Rtti(resultVa);
   }

   @Override
   public Vec3 getUp() {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      VehicleConstraintSettings.getUp(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getUp(Vec3 storeResult) {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      VehicleConstraintSettings.getUp(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public WheelSettings getWheel(int wheelIndex) {
      long constraintSettingsVa = this.targetVa();
      long wheelSettingsVa = VehicleConstraintSettings.getWheel(constraintSettingsVa, wheelIndex);
      return WheelSettings.newSettings(wheelSettingsVa);
   }

   public WheelSettings[] getWheels() {
      long constraintSettingsVa = this.targetVa();
      int numWheels = VehicleConstraintSettings.getNumWheels(constraintSettingsVa);
      WheelSettings[] result = new WheelSettings[numWheels];

      for (int wheelIndex = 0; wheelIndex < numWheels; wheelIndex++) {
         long wheelSettingsVa = VehicleConstraintSettings.getWheel(constraintSettingsVa, wheelIndex);
         WheelSettings ws = WheelSettings.newSettings(wheelSettingsVa);
         result[wheelIndex] = ws;
      }

      return result;
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long settingsVa = this.targetVa();
      long streamVa = stream.va();
      ConstraintSettings.saveBinaryState(settingsVa, streamVa);
   }

   public VehicleConstraintSettings getPtr() {
      return (VehicleConstraintSettings)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public VehicleConstraintSettingsRef toRef() {
      VehicleConstraintSettingsRef result;
      if (this.ptr == null) {
         result = new VehicleConstraintSettingsRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         VehicleConstraintSettings settings = (VehicleConstraintSettings)this.ptr;
         result = new VehicleConstraintSettingsRef(copyVa, settings);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native long getPtr(long var0);
}
