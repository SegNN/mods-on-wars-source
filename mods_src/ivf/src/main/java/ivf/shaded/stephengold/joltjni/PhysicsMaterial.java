package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;

public class PhysicsMaterial extends SerializableObject implements ConstPhysicsMaterial {
   PhysicsMaterial() {
   }

   public PhysicsMaterial(long materialVa) {
      this.setVirtualAddressAsCoOwner(materialVa);
   }

   public static ConstPhysicsMaterial sDefault() {
      long materialVa = sDefault(true);
      ConstPhysicsMaterial result = new PhysicsMaterial(materialVa);
      return result;
   }

   public static PhysicsMaterialResult sRestoreFromBinaryState(StreamIn stream) {
      long streamVa = stream.va();
      long resultVa = sRestoreFromBinaryState(streamVa);
      return new PhysicsMaterialResult(resultVa, true);
   }

   protected final void setVirtualAddressAsCoOwner(long materialVa) {
      long refVa = toRef(materialVa);
      Runnable freeingAction = () -> PhysicsMaterialRef.free(refVa);
      this.setVirtualAddress(materialVa, freeingAction);
   }

   @Override
   public Color getDebugColor() {
      long materialVa = this.va();
      int intColor = getDebugColor(materialVa);
      return new Color(intColor);
   }

   @Override
   public String getDebugName() {
      long materialVa = this.va();
      return getDebugName(materialVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long materialVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(materialVa, streamVa);
   }

   @Override
   public PhysicsMaterialRefC toRefC() {
      long materialVa = this.va();
      long refVa = toRefC(materialVa);
      return new PhysicsMaterialRefC(refVa, this);
   }

   @Override
   public int getRefCount() {
      long materialVa = this.va();
      return getRefCount(materialVa);
   }

   @Override
   public void setEmbedded() {
      long materialVa = this.va();
      setEmbedded(materialVa);
   }

   public PhysicsMaterialRef toRef() {
      long materialVa = this.va();
      long refVa = toRef(materialVa);
      return new PhysicsMaterialRef(refVa, this);
   }

   private static native int getDebugColor(long var0);

   private static native String getDebugName(long var0);

   private static native int getRefCount(long var0);

   private static native void saveBinaryState(long var0, long var2);

   private static native long sDefault(boolean var0);

   private static native void setEmbedded(long var0);

   private static native long sRestoreFromBinaryState(long var0);

   private static native long toRef(long var0);

   private static native long toRefC(long var0);
}
