package ivf.shaded.stephengold.joltjni.readonly;

public interface ConstVehicleDifferentialSettings extends ConstJoltPhysicsObject {
   float getDifferentialRatio();

   float getEngineTorqueRatio();

   float getLeftRightSplit();

   int getLeftWheel();

   float getLimitedSlipRatio();

   int getRightWheel();
}
