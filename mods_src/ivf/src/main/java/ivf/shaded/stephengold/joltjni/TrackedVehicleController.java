package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;

public class TrackedVehicleController extends VehicleController {
   TrackedVehicleController(VehicleConstraint constraint, long controllerVa) {
      super(constraint, controllerVa);
   }

   public VehicleEngine getEngine() {
      long controllerVa = this.va();
      long engineVa = getEngine(controllerVa);
      return new VehicleEngine(this, engineVa);
   }

   public void setDriverInput(float forward, float leftRatio, float rightRatio, float brake) {
      long controllerVa = this.va();
      setDriverInput(controllerVa, forward, leftRatio, rightRatio, brake);
   }

   public void setRpmMeter(Vec3Arg location, float size) {
      long controllerVa = this.va();
      float locX = location.getX();
      float locY = location.getY();
      float locZ = location.getZ();
      setRpmMeter(controllerVa, locX, locY, locZ, size);
   }

   private static native long getEngine(long var0);

   private static native void setDriverInput(long var0, float var2, float var3, float var4, float var5);

   private static native void setRpmMeter(long var0, float var2, float var3, float var4, float var5);
}
