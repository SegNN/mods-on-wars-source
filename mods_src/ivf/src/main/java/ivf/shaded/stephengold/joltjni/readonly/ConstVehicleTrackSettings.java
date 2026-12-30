package ivf.shaded.stephengold.joltjni.readonly;

public interface ConstVehicleTrackSettings extends ConstJoltPhysicsObject {
   float getAngularDamping();

   float getDifferentialRatio();

   int getDrivenWheel();

   float getInertia();

   int getNumWheels();
}
