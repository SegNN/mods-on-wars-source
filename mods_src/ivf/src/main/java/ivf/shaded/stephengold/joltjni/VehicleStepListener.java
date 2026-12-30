package ivf.shaded.stephengold.joltjni;

public class VehicleStepListener extends JoltPhysicsObject implements PhysicsStepListener {
   VehicleStepListener(VehicleConstraint container, long listenerVa) {
      super(container, listenerVa);
   }

   @Override
   public void onStep(long contextVa) {
      long listenerVa = this.va();
      onStep(listenerVa, contextVa);
   }

   private static native void onStep(long var0, long var2);
}
