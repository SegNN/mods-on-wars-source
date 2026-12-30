package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstConnectedConstraint;

public class ConnectedConstraint extends JoltPhysicsObject implements ConstConnectedConstraint {
   public ConnectedConstraint() {
      long constraintVa = createDefault();
      this.setVirtualAddress(constraintVa, () -> free(constraintVa));
   }

   public ConnectedConstraint(ConstConnectedConstraint original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public ConnectedConstraint(TwoBodyConstraintSettings settings, int body1, int body2) {
      long settingsVa = settings.va();
      long constraintVa = create(settingsVa, body1, body2);
      this.setVirtualAddress(constraintVa, () -> free(constraintVa));
   }

   ConnectedConstraint(JoltPhysicsObject container, long constraintVa) {
      super(container, constraintVa);
   }

   public ConnectedConstraint set(ConstConnectedConstraint source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
      return this;
   }

   public ConnectedConstraint setBody1(int body1) {
      long constraintVa = this.va();
      setBody1(constraintVa, body1);
      return this;
   }

   public ConnectedConstraint setBody2(int body2) {
      long constraintVa = this.va();
      setBody2(constraintVa, body2);
      return this;
   }

   public ConnectedConstraint setSettings(TwoBodyConstraintSettings settings) {
      long constraintVa = this.va();
      long settingsVa = settings.va();
      setSettings(constraintVa, settingsVa);
      return this;
   }

   @Override
   public int getBody1() {
      long constraintVa = this.va();
      return getBody1(constraintVa);
   }

   @Override
   public int getBody2() {
      long constraintVa = this.va();
      return getBody2(constraintVa);
   }

   @Override
   public TwoBodyConstraintSettings getSettings() {
      long constraintVa = this.va();
      long settingsVa = getSettings(constraintVa);
      return (TwoBodyConstraintSettings)TwoBodyConstraintSettings.newConstraintSettings(settingsVa);
   }

   private static native void assign(long var0, long var2);

   private static native long create(long var0, int var2, int var3);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native int getBody1(long var0);

   private static native int getBody2(long var0);

   private static native long getSettings(long var0);

   private static native void setBody1(long var0, int var2);

   private static native void setBody2(long var0, int var2);

   private static native void setSettings(long var0, long var2);
}
