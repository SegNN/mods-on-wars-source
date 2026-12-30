package ivf.shaded.stephengold.joltjni;

public class BodyActivationListener extends JoltPhysicsObject {
   BodyActivationListener() {
   }

   BodyActivationListener(long listenerVa) {
      this.setVirtualAddress(listenerVa);
   }

   final void setVirtualAddressAsOwner(long listenerVa) {
      Runnable freeingAction = () -> free(listenerVa);
      this.setVirtualAddress(listenerVa, freeingAction);
   }

   private static native void free(long var0);
}
