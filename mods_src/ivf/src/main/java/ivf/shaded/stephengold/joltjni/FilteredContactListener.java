package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EFilterMode;
import ivf.shaded.stephengold.joltjni.enumerate.ValidateResult;

public class FilteredContactListener extends ContactListener {
   private BodyFilter bodyFilter;
   private BroadPhaseLayerFilter bplFilter;
   private ObjectLayerPairFilter olpFilter;

   public FilteredContactListener() {
      long listenerVa = this.createDefault();
      this.setVirtualAddressAsOwner(listenerVa);
   }

   public BodyFilter getBodyFilter() {
      return this.bodyFilter;
   }

   public EFilterMode getBodyFilterMode() {
      long listenerVa = this.va();
      int ordinal = getBodyFilterMode(listenerVa);
      return EFilterMode.values()[ordinal];
   }

   public BroadPhaseLayerFilter getBroadPhaseLayerFilter() {
      return this.bplFilter;
   }

   public EFilterMode getBroadPhaseLayerFilterMode() {
      long listenerVa = this.va();
      int ordinal = getBroadPhaseLayerFilterMode(listenerVa);
      return EFilterMode.values()[ordinal];
   }

   public boolean getEnableAdded() {
      long listenerVa = this.va();
      return getEnableAdded(listenerVa);
   }

   public boolean getEnablePersisted() {
      long listenerVa = this.va();
      return getEnablePersisted(listenerVa);
   }

   public boolean getEnableRemoved() {
      long listenerVa = this.va();
      return getEnableRemoved(listenerVa);
   }

   public boolean getEnableValidate() {
      long listenerVa = this.va();
      return getEnableValidate(listenerVa);
   }

   public ObjectLayerPairFilter getObjectLayerPairFilter() {
      return this.olpFilter;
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

   public FilteredContactListener setBodyFilter(BodyFilter bodyFilter) {
      this.bodyFilter = bodyFilter;
      long listenerVa = this.va();
      long bodyFilterVa = bodyFilter.va();
      setBodyFilter(listenerVa, bodyFilterVa);
      return this;
   }

   public FilteredContactListener setBodyFilterMode(EFilterMode mode) {
      long listenerVa = this.va();
      int ordinal = mode.ordinal();
      setBodyFilterMode(listenerVa, ordinal);
      return this;
   }

   public FilteredContactListener setBroadPhaseLayerFilter(BroadPhaseLayerFilter bplFilter) {
      this.bplFilter = bplFilter;
      long listenerVa = this.va();
      long bplFilterVa = bplFilter.va();
      setBroadPhaseLayerFilter(listenerVa, bplFilterVa);
      return this;
   }

   public FilteredContactListener setBroadPhaseLayerFilterMode(EFilterMode mode) {
      long listenerVa = this.va();
      int ordinal = mode.ordinal();
      setBroadPhaseLayerFilterMode(listenerVa, ordinal);
      return this;
   }

   public void setEnableAdded(boolean enable) {
      long listenerVa = this.va();
      setEnableAdded(listenerVa, enable);
   }

   public void setEnablePersisted(boolean enable) {
      long listenerVa = this.va();
      setEnablePersisted(listenerVa, enable);
   }

   public void setEnableRemoved(boolean enable) {
      long listenerVa = this.va();
      setEnableRemoved(listenerVa, enable);
   }

   public void setEnableValidate(boolean enable) {
      long listenerVa = this.va();
      setEnableValidate(listenerVa, enable);
   }

   public FilteredContactListener setObjectLayerPairFilter(ObjectLayerPairFilter olpFilter) {
      this.olpFilter = olpFilter;
      long listenerVa = this.va();
      long olpFilterVa = olpFilter.va();
      setObjectLayerPairFilter(listenerVa, olpFilterVa);
      return this;
   }

   private native long createDefault();

   private static native int getBodyFilterMode(long var0);

   private static native int getBroadPhaseLayerFilterMode(long var0);

   private static native boolean getEnableAdded(long var0);

   private static native boolean getEnablePersisted(long var0);

   private static native boolean getEnableRemoved(long var0);

   private static native boolean getEnableValidate(long var0);

   private static native void setBodyFilter(long var0, long var2);

   private static native void setBodyFilterMode(long var0, int var2);

   private static native void setBroadPhaseLayerFilter(long var0, long var2);

   private static native void setBroadPhaseLayerFilterMode(long var0, int var2);

   private static native void setEnableAdded(long var0, boolean var2);

   private static native void setEnablePersisted(long var0, boolean var2);

   private static native void setEnableRemoved(long var0, boolean var2);

   private static native void setEnableValidate(long var0, boolean var2);

   private static native void setObjectLayerPairFilter(long var0, long var2);
}
