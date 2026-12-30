package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.ValidateResult;

public class CustomContactListener extends ContactListener {
   public CustomContactListener() {
      long listenerVa = this.createCustomContactListener();
      this.setVirtualAddressAsOwner(listenerVa);
   }

   public void onContactAdded(long body1Va, long body2Va, long manifoldVa, long settingsVa) {
   }

   public void onContactPersisted(long body1Va, long body2Va, long manifoldVa, long settingsVa) {
   }

   public void onContactRemoved(long pairVa) {
   }

   public int onContactValidate(long body1Va, long body2Va, double baseOffsetX, double baseOffsetY, double baseOffsetZ, long collisionResultVa) {
      return ValidateResult.AcceptAllContactsForThisBodyPair.ordinal();
   }

   private native long createCustomContactListener();
}
