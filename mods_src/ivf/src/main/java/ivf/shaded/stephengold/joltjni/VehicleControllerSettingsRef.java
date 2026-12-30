package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class VehicleControllerSettingsRef extends Ref {
   public VehicleControllerSettingsRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   VehicleControllerSettingsRef(long refVa, VehicleControllerSettings settings) {
      assert settings != null;

      this.ptr = settings;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      this.ptr = VehicleControllerSettings.newSettings(targetVa);
   }

   public VehicleControllerSettings getPtr() {
      return (VehicleControllerSettings)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public VehicleControllerSettingsRef toRef() {
      VehicleControllerSettingsRef result;
      if (this.ptr == null) {
         result = new VehicleControllerSettingsRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         VehicleControllerSettings settings = (VehicleControllerSettings)this.ptr;
         result = new VehicleControllerSettingsRef(copyVa, settings);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   private static native long getPtr(long var0);
}
