package ivf.shaded.stephengold.joltjni;

public class CustomPhysicsStepListener extends JoltPhysicsObject implements PhysicsStepListener {
   public CustomPhysicsStepListener() {
      long listenerVa = this.createDefault();
      this.setVirtualAddress(listenerVa, () -> free(listenerVa));
   }

   @Override
   public void onStep(long contextVa) {
   }

   private native long createDefault();

   private static native void free(long var0);
}
