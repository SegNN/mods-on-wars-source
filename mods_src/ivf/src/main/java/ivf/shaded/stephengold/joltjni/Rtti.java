package ivf.shaded.stephengold.joltjni;

public class Rtti extends JoltPhysicsObject {
   Rtti(long rttiVa) {
      this.setVirtualAddress(rttiVa);
   }

   public String getName() {
      long rttiVa = this.va();
      return getName(rttiVa);
   }

   public boolean isEqual(Rtti other) {
      long thisVa = this.va();
      long otherVa = other.targetVa();
      return isEqual(thisVa, otherVa);
   }

   static native String getName(long var0);

   private static native boolean isEqual(long var0, long var2);
}
