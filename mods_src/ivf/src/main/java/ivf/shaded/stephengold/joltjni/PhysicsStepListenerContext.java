package ivf.shaded.stephengold.joltjni;

public class PhysicsStepListenerContext extends JoltPhysicsObject {
   public PhysicsStepListenerContext(long contextVa) {
      this.setVirtualAddress(contextVa);
   }

   public float getDeltaTime() {
      long contextVa = this.va();
      return getDeltaTime(contextVa);
   }

   public boolean getIsFirstStep() {
      long contextVa = this.va();
      return getIsFirstStep(contextVa);
   }

   public boolean getIsLastStep() {
      long contextVa = this.va();
      return getIsLastStep(contextVa);
   }

   public PhysicsSystem getPhysicsSystem() {
      long contextVa = this.va();
      long systemVa = getPhysicsSystem(contextVa);
      return PhysicsSystem.find(systemVa);
   }

   private static native float getDeltaTime(long var0);

   private static native boolean getIsFirstStep(long var0);

   private static native boolean getIsLastStep(long var0);

   private static native long getPhysicsSystem(long var0);
}
