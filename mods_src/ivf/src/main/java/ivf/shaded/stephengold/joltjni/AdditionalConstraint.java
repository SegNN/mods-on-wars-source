package ivf.shaded.stephengold.joltjni;

public class AdditionalConstraint extends JoltPhysicsObject {
   public AdditionalConstraint(int bodyIndex1, int bodyIndex2, TwoBodyConstraintSettings settings) {
      long settingsVa = settings.va();
      long constraintVa = create(bodyIndex1, bodyIndex2, settingsVa);
      this.setVirtualAddress(constraintVa, () -> free(constraintVa));
   }

   private static native long create(int var0, int var1, long var2);

   private static native void free(long var0);
}
