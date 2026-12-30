package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.readonly.ConstConstraintSettings;

public class Part extends BodyCreationSettings {
   Part(JoltPhysicsObject container, long partVa) {
      super(container, partVa);
   }

   public Part(Part original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsOwner(copyVa);
   }

   public ConstraintSettings getToParent(EConstraintSubType subType) {
      long partVa = this.va();
      int ordinal = subType.ordinal();
      long settingsVa = getToParent(partVa, ordinal);
      return ConstraintSettings.newConstraintSettings(settingsVa);
   }

   public void setToParent(ConstConstraintSettings settings) {
      long partVa = this.va();
      long settingsVa = settings.targetVa();
      setToParent(partVa, settingsVa);
   }

   private static native long createCopy(long var0);

   private static native long getToParent(long var0, int var2);

   private static native void setToParent(long var0, long var2);
}
