package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintType;
import ivf.shaded.stephengold.joltjni.readonly.ConstConstraint;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.Ref;
import ivf.shaded.stephengold.joltjni.template.RefTarget;

public abstract class Constraint extends NonCopyable implements ConstConstraint, RefTarget {
   Constraint() {
   }

   static Constraint newConstraint(long constraintVa) {
      if (constraintVa == 0L) {
         return null;
      } else {
         int ordinal = getSubType(constraintVa);
         EConstraintSubType subType = EConstraintSubType.values()[ordinal];
         Constraint result;
         switch (subType) {
            case Cone:
               result = new ConeConstraint(constraintVa);
               break;
            case Distance:
               result = new DistanceConstraint(constraintVa);
               break;
            case Fixed:
               result = new FixedConstraint(constraintVa);
               break;
            case Gear:
               result = new GearConstraint(constraintVa);
               break;
            case Hinge:
               result = new HingeConstraint(constraintVa);
               break;
            case Path:
               result = new PathConstraint(constraintVa);
               break;
            case Point:
               result = new PointConstraint(constraintVa);
               break;
            case Pulley:
               result = new PulleyConstraint(constraintVa);
               break;
            case RackAndPinion:
               result = new RackAndPinionConstraint(constraintVa);
               break;
            case SixDof:
               result = new SixDofConstraint(constraintVa);
               break;
            case Slider:
               result = new SliderConstraint(constraintVa);
               break;
            case SwingTwist:
               result = new SwingTwistConstraint(constraintVa);
               break;
            case Vehicle:
               result = new VehicleConstraint(constraintVa);
               break;
            default:
               throw new IllegalArgumentException("subType = " + subType);
         }

         return result;
      }
   }

   public void notifyShapeChanged(int bodyId, Vec3Arg deltaCom) {
      long constraintVa = this.va();
      float dx = deltaCom.getX();
      float dy = deltaCom.getY();
      float dz = deltaCom.getZ();
      notifyShapeChanged(constraintVa, bodyId, dx, dy, dz);
   }

   public void restoreState(StateRecorder recorder) {
      long constraintVa = this.va();
      long recorderVa = recorder.va();
      restoreState(constraintVa, recorderVa);
   }

   public void setConstraintPriority(int level) {
      long constraintVa = this.va();
      setConstraintPriority(constraintVa, level);
   }

   public void setEnabled(boolean setting) {
      long constraintVa = this.va();
      setEnabled(constraintVa, setting);
   }

   public void setNumPositionStepsOverride(int setting) {
      long constraintVa = this.va();
      setNumPositionStepsOverride(constraintVa, setting);
   }

   public void setNumVelocityStepsOverride(int setting) {
      long constraintVa = this.va();
      setNumVelocityStepsOverride(constraintVa, setting);
   }

   protected final void setVirtualAddressAsCoOwner(long constraintVa) {
      long refVa = toRef(constraintVa);
      Runnable freeingAction = () -> ConstraintRef.free(refVa);
      this.setVirtualAddress(constraintVa, freeingAction);
   }

   @Override
   public int getConstraintPriority() {
      long constraintVa = this.va();
      return getConstraintPriority(constraintVa);
   }

   @Override
   public ConstraintSettingsRef getConstraintSettings() {
      long constraintVa = this.va();
      long settingsRefVa = getConstraintSettings(constraintVa);
      long settingsVa = ConstraintSettingsRef.getPtr(settingsRefVa);
      ConstraintSettings settings = ConstraintSettings.newConstraintSettings(settingsVa);
      return new ConstraintSettingsRef(settingsRefVa, settings);
   }

   @Override
   public boolean getEnabled() {
      long constraintVa = this.va();
      return getEnabled(constraintVa);
   }

   @Override
   public int getNumPositionStepsOverride() {
      long constraintVa = this.va();
      return getNumPositionStepsOverride(constraintVa);
   }

   @Override
   public int getNumVelocityStepsOverride() {
      long constraintVa = this.va();
      return getNumVelocityStepsOverride(constraintVa);
   }

   @Override
   public EConstraintSubType getSubType() {
      long constraintVa = this.va();
      int ordinal = getSubType(constraintVa);
      return EConstraintSubType.values()[ordinal];
   }

   @Override
   public EConstraintType getType() {
      long constraintVa = this.va();
      int ordinal = getType(constraintVa);
      return EConstraintType.values()[ordinal];
   }

   @Override
   public boolean isActive() {
      long constraintVa = this.va();
      return isActive(constraintVa);
   }

   @Override
   public void saveState(StateRecorder recorder) {
      long constraintVa = this.va();
      long recorderVa = recorder.va();
      saveState(constraintVa, recorderVa);
   }

   @Override
   public int getRefCount() {
      long constraintVa = this.va();
      return getRefCount(constraintVa);
   }

   @Override
   public void setEmbedded() {
      long constraintVa = this.va();
      setEmbedded(constraintVa);
   }

   @Override
   public Ref toRef() {
      long constraintVa = this.va();
      long refVa = toRef(constraintVa);
      return new ConstraintRef(refVa, this);
   }

   static native int getConstraintPriority(long var0);

   static native long getConstraintSettings(long var0);

   static native int getControllerType(long var0);

   static native boolean getEnabled(long var0);

   static native int getNumPositionStepsOverride(long var0);

   static native int getNumVelocityStepsOverride(long var0);

   private static native int getRefCount(long var0);

   static native int getSubType(long var0);

   static native int getType(long var0);

   static native boolean isActive(long var0);

   static native void notifyShapeChanged(long var0, int var2, float var3, float var4, float var5);

   static native void restoreState(long var0, long var2);

   static native void saveState(long var0, long var2);

   private static native void setConstraintPriority(long var0, int var2);

   private static native void setEmbedded(long var0);

   private static native void setEnabled(long var0, boolean var2);

   private static native void setNumPositionStepsOverride(long var0, int var2);

   private static native void setNumVelocityStepsOverride(long var0, int var2);

   private static native long toRef(long var0);
}
