package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstVehicleControllerSettings;

public class VehicleControllerSettings extends SerializableObject implements ConstVehicleControllerSettings {
   VehicleControllerSettings() {
   }

   VehicleControllerSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa);
   }

   int controllerTypeOrdinal() {
      return 1;
   }

   static VehicleControllerSettings newSettings(long settingsVa) {
      if (settingsVa == 0L) {
         return null;
      } else {
         long rttiVa = SerializableObject.getRtti(settingsVa);
         String typeName = Rtti.getName(rttiVa);
         VehicleControllerSettings result;
         switch (typeName) {
            case "MotorcycleControllerSettings":
               result = new MotorcycleControllerSettings(settingsVa);
               break;
            case "TrackedVehicleControllerSettings":
               result = new TrackedVehicleControllerSettings(settingsVa);
               break;
            case "WheeledVehicleControllerSettings":
               result = new WheeledVehicleControllerSettings(settingsVa);
               break;
            default:
               throw new RuntimeException("typeName = " + typeName);
         }

         assert result instanceof SerializableObject;

         return result;
      }
   }

   public void restoreBinaryState(StreamIn stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      restoreBinaryState(settingsVa, streamVa);
   }

   protected final void setVirtualAddressAsCoOwner(long settingsVa) {
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> VehicleControllerSettingsRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(settingsVa, streamVa);
   }

   @Override
   public int getRefCount() {
      long settingsVa = this.va();
      return getRefCount(settingsVa);
   }

   @Override
   public void setEmbedded() {
      long settingsVa = this.va();
      setEmbedded(settingsVa);
   }

   public VehicleControllerSettingsRef toRef() {
      long settingsVa = this.va();
      long refVa = toRef(settingsVa);
      return new VehicleControllerSettingsRef(refVa, this);
   }

   private static native int getRefCount(long var0);

   private static native void restoreBinaryState(long var0, long var2);

   private static native void saveBinaryState(long var0, long var2);

   private static native void setEmbedded(long var0);

   private static native long toRef(long var0);
}
