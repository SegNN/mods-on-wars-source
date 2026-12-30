package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.ESpringMode;
import ivf.shaded.stephengold.joltjni.readonly.ConstSpringSettings;
import ivf.shaded.stephengold.joltjni.template.Ref;
import ivf.shaded.stephengold.joltjni.template.RefTarget;

public final class SpringSettings extends JoltPhysicsObject implements ConstSpringSettings {
   public SpringSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   public SpringSettings(ConstSpringSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   SpringSettings(JoltPhysicsObject container, long settingsVa) {
      super(container, settingsVa);
   }

   public void restoreBinaryState(StreamIn stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      restoreBinaryState(settingsVa, streamVa);
   }

   public SpringSettings set(ConstSpringSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
      return this;
   }

   public SpringSettings setDamping(float damping) {
      long settingsVa = this.va();
      setDamping(settingsVa, damping);
      return this;
   }

   public SpringSettings setFrequency(float frequency) {
      long settingsVa = this.va();
      setFrequency(settingsVa, frequency);
      return this;
   }

   public SpringSettings setMode(ESpringMode mode) {
      long settingsVa = this.va();
      int ordinal = mode.ordinal();
      setMode(settingsVa, ordinal);
      return this;
   }

   public SpringSettings setStiffness(float stiffness) {
      long settingsVa = this.va();
      setStiffness(settingsVa, stiffness);
      return this;
   }

   public Constraint getConstraint() {
      JoltPhysicsObject container = this.getContainingObject();
      RefTarget result;
      if (!(container instanceof Ref)) {
         result = null;
      } else {
         result = ((Ref)container).getPtr();
         if (!(result instanceof Constraint)) {
            result = null;
         }
      }

      return (Constraint)result;
   }

   public ConstraintSettings getConstraintSettings() {
      JoltPhysicsObject container = this.getContainingObject();
      RefTarget result;
      if (!(container instanceof Ref)) {
         result = null;
      } else {
         result = ((Ref)container).getPtr();
         if (!(result instanceof ConstraintSettings)) {
            result = null;
         }
      }

      return (ConstraintSettings)result;
   }

   @Override
   public float getDamping() {
      long settingsVa = this.va();
      return getDamping(settingsVa);
   }

   @Override
   public float getFrequency() {
      long settingsVa = this.va();
      return getFrequency(settingsVa);
   }

   @Override
   public ESpringMode getMode() {
      long settingsVa = this.va();
      int ordinal = getMode(settingsVa);
      return ESpringMode.values()[ordinal];
   }

   @Override
   public float getStiffness() {
      long settingsVa = this.va();
      return getStiffness(settingsVa);
   }

   @Override
   public boolean hasStiffness() {
      long settingsVa = this.va();
      return hasStiffness(settingsVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(settingsVa, streamVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getDamping(long var0);

   private static native float getFrequency(long var0);

   private static native int getMode(long var0);

   private static native float getStiffness(long var0);

   private static native boolean hasStiffness(long var0);

   private static native void restoreBinaryState(long var0, long var2);

   private static native void saveBinaryState(long var0, long var2);

   private static native void setDamping(long var0, float var2);

   private static native void setFrequency(long var0, float var2);

   private static native void setMode(long var0, int var2);

   private static native void setStiffness(long var0, float var2);
}
