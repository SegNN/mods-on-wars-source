package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;

public class EmptyShapeSettings extends ShapeSettings {
   public EmptyShapeSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Empty);
   }

   public EmptyShapeSettings(EmptyShapeSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EShapeSubType.Empty);
   }

   EmptyShapeSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Empty);
   }

   private static native long createCopy(long var0);

   private static native long createDefault();
}
