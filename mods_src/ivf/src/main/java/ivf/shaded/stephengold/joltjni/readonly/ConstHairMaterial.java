package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Float4;

public interface ConstHairMaterial extends ConstJoltPhysicsObject {
   float getAngularDamping();

   float getBendCompliance();

   Float4 getBendComplianceMultiplier();

   boolean getEnableCollision();

   boolean getEnableLra();

   float getFriction();

   ConstGradient getGlobalPose();

   ConstGradient getGravityFactor();

   float getGravityPreloadFactor();

   float getGridDensityForceFactor();

   ConstGradient getGridVelocityFactor();

   ConstGradient getHairRadius();

   float getInertiaMultiplier();

   float getLinearDamping();

   float getMaxAngularVelocity();

   float getMaxLinearVelocity();

   float getSimulationStrandsFraction();

   ConstGradient getSkinGlobalPose();

   float getStretchCompliance();

   ConstGradient getWorldTransformInfluence();
}
