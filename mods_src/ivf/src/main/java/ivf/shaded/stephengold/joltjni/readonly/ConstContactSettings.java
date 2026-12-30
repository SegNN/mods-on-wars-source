package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstContactSettings extends ConstJoltPhysicsObject {
   float getCombinedFriction();

   float getCombinedRestitution();

   float getInvInertiaScale1();

   float getInvInertiaScale2();

   float getInvMassScale1();

   float getInvMassScale2();

   boolean getIsSensor();

   Vec3 getRelativeAngularSurfaceVelocity();

   Vec3 getRelativeLinearSurfaceVelocity();
}
