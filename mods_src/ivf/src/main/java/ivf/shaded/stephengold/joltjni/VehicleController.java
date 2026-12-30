package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstVehicleController;

public class VehicleController extends NonCopyable implements ConstVehicleController {
   static final int genericType = 1;
   static final int motorcycleType = 2;
   static final int trackedVehicleType = 3;
   static final int wheeledVehicleType = 4;

   VehicleController(VehicleConstraint container, long virtualAddress) {
      super(container, virtualAddress);
   }

   public VehicleConstraint getConstraint() {
      return (VehicleConstraint)this.getContainingObject();
   }

   static VehicleController newController(VehicleConstraint container, long controllerVa) {
      if (controllerVa == 0L) {
         return null;
      } else {
         long constraintVa = getConstraint(controllerVa);
         int ordinal = Constraint.getControllerType(constraintVa);
         VehicleController result;
         switch (ordinal) {
            case 2:
               result = new MotorcycleController(container, controllerVa);
               break;
            case 3:
               result = new TrackedVehicleController(container, controllerVa);
               break;
            case 4:
               result = new WheeledVehicleController(container, controllerVa);
               break;
            default:
               throw new IllegalArgumentException("ordinal = " + ordinal);
         }

         return result;
      }
   }

   @Override
   public VehicleControllerSettings getSettings() {
      long controllerVa = this.va();
      long settingsVa = getSettings(controllerVa);
      return new VehicleControllerSettings(settingsVa);
   }

   private static native long getConstraint(long var0);

   private static native long getSettings(long var0);
}
