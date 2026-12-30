package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.SoftBodyValidateResult;

public class CustomSoftBodyContactListener extends SoftBodyContactListener {
   public CustomSoftBodyContactListener() {
      long listenerVa = this.createDefault();
      this.setVirtualAddressAsOwner(listenerVa);
   }

   public void onSoftBodyContactAdded(long bodyVa, long manifoldVa) {
   }

   public int onSoftBodyContactValidate(long softBodyVa, long otherBodyVa, long settingsVa) {
      return SoftBodyValidateResult.AcceptContact.ordinal();
   }

   private native long createDefault();
}
