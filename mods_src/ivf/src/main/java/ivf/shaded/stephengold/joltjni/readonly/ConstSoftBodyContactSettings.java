package ivf.shaded.stephengold.joltjni.readonly;

public interface ConstSoftBodyContactSettings extends ConstJoltPhysicsObject {
   float getInvInertiaScale2();

   float getInvMassScale1();

   float getInvMassScale2();

   boolean getIsSensor();
}
