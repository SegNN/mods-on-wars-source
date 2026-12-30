package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.readonly.ConstConstraintSettings;
import ivf.shaded.stephengold.joltjni.template.Ref;

public abstract class ConstraintSettings extends SerializableObject implements ConstConstraintSettings {
   ConstraintSettings() {
   }

   static ConstraintSettings newConstraintSettings(long settingsVa) {
      if (settingsVa == 0L) {
         return null;
      } else {
         int ordinal = getConstraintSubType(settingsVa);
         EConstraintSubType subType = EConstraintSubType.values()[ordinal];
         ConstraintSettings result;
         switch (subType) {
            case Cone:
               result = new ConeConstraintSettings(settingsVa);
               break;
            case Distance:
               result = new DistanceConstraintSettings(settingsVa);
               break;
            case Fixed:
               result = new FixedConstraintSettings(settingsVa);
               break;
            case Gear:
               result = new GearConstraintSettings(settingsVa);
               break;
            case Hinge:
               result = new HingeConstraintSettings(settingsVa);
               break;
            case Path:
               result = new PathConstraintSettings(settingsVa);
               break;
            case Point:
               result = new PointConstraintSettings(settingsVa);
               break;
            case Pulley:
               result = new PulleyConstraintSettings(settingsVa);
               break;
            case RackAndPinion:
               result = new RackAndPinionConstraintSettings(settingsVa);
               break;
            case SixDof:
               result = new SixDofConstraintSettings(settingsVa);
               break;
            case Slider:
               result = new SliderConstraintSettings(settingsVa);
               break;
            case SwingTwist:
               result = new SwingTwistConstraintSettings(settingsVa);
               break;
            case Vehicle:
               result = new VehicleConstraintSettings(settingsVa);
               break;
            default:
               throw new IllegalArgumentException("subType = " + subType);
         }

         return result;
      }
   }

   public void setConstraintPriority(int level) {
      long settingsVa = this.va();
      setConstraintPriority(settingsVa, level);
   }

   public void setDrawConstraintSize(float size) {
      long settingsVa = this.va();
      setDrawConstraintSize(settingsVa, size);
   }

   public void setEnabled(boolean setting) {
      long settingsVa = this.va();
      setEnabled(settingsVa, setting);
   }

   public void setNumPositionStepsOverride(int setting) {
      long settingsVa = this.va();
      setNumPositionStepsOverride(settingsVa, setting);
   }

   public void setNumVelocityStepsOverride(int setting) {
      long settingsVa = this.va();
      setNumVelocityStepsOverride(settingsVa, setting);
   }

   public static ConstraintResult sRestoreFromBinaryState(StreamIn stream) {
      long streamVa = stream.va();
      long resultVa = sRestoreFromBinaryState(streamVa);
      return new ConstraintResult(resultVa, true);
   }

   protected final void setVirtualAddressAsCoOwner(long settingsVa, EConstraintSubType constraintSubType) {
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> ConstraintSettingsRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
      int ordinal = constraintSubType.ordinal();
      setConstraintSubType(settingsVa, ordinal);
   }

   @Override
   public int getConstraintPriority() {
      long settingsVa = this.va();
      return getConstraintPriority(settingsVa);
   }

   @Override
   public int getControllerType() {
      long settingsVa = this.va();
      return getControllerType(settingsVa);
   }

   @Override
   public float getDrawConstraintSize() {
      long settingsVa = this.va();
      return getDrawConstraintSize(settingsVa);
   }

   @Override
   public boolean getEnabled() {
      long settingsVa = this.va();
      return getEnabled(settingsVa);
   }

   @Override
   public int getNumPositionStepsOverride() {
      long settingsVa = this.va();
      return getNumPositionStepsOverride(settingsVa);
   }

   @Override
   public int getNumVelocityStepsOverride() {
      long settingsVa = this.va();
      return getNumVelocityStepsOverride(settingsVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(settingsVa, streamVa);
   }

   @Override
   public int getRefCount() {
      long settingsVa = this.va();
      return getRefCount(settingsVa);
   }

   @Override
   public void setEmbedded() {
      long settingsVa = this.va();
      setEmbedded(settingsVa);
   }

   @Override
   public Ref toRef() {
      long settingsVa = this.va();
      long refVa = toRef(settingsVa);
      return new ConstraintSettingsRef(refVa, this);
   }

   static native int getConstraintPriority(long var0);

   static native int getConstraintSubType(long var0);

   static native int getControllerType(long var0);

   static native float getDrawConstraintSize(long var0);

   static native boolean getEnabled(long var0);

   static native int getNumPositionStepsOverride(long var0);

   static native int getNumVelocityStepsOverride(long var0);

   private static native int getRefCount(long var0);

   static native void saveBinaryState(long var0, long var2);

   private static native void setConstraintPriority(long var0, int var2);

   private static native void setConstraintSubType(long var0, int var2);

   static native void setControllerType(long var0, int var2);

   private static native void setDrawConstraintSize(long var0, float var2);

   private static native void setEmbedded(long var0);

   private static native void setEnabled(long var0, boolean var2);

   private static native void setNumPositionStepsOverride(long var0, int var2);

   private static native void setNumVelocityStepsOverride(long var0, int var2);

   private static native long sRestoreFromBinaryState(long var0);

   private static native long toRef(long var0);
}
