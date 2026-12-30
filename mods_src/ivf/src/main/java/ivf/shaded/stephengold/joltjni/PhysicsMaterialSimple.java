package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstColor;

public class PhysicsMaterialSimple extends PhysicsMaterial {
   public PhysicsMaterialSimple() {
      long materialVa = createDefault();
      this.setVirtualAddressAsCoOwner(materialVa);
   }

   public PhysicsMaterialSimple(PhysicsMaterialSimple original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa);
   }

   public PhysicsMaterialSimple(String name, ConstColor color) {
      int colorInt = color.getUInt32();
      long materialVa = create(name, colorInt);
      this.setVirtualAddressAsCoOwner(materialVa);
   }

   public void set(PhysicsMaterialSimple source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   private static native void assign(long var0, long var2);

   private static native long create(String var0, int var1);

   private static native long createCopy(long var0);

   private static native long createDefault();
}
