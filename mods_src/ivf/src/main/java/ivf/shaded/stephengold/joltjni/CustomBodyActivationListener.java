package ivf.shaded.stephengold.joltjni;

public class CustomBodyActivationListener extends BodyActivationListener {
   public CustomBodyActivationListener() {
      long listenerVa = this.createCustomBodyActivationListener();
      this.setVirtualAddressAsOwner(listenerVa);
   }

   public void onBodyActivated(int bodyId, long bodyUserData) {
   }

   public void onBodyDeactivated(int bodyId, long bodyUserData) {
   }

   private native long createCustomBodyActivationListener();
}
