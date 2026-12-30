package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstSoftBodyManifold extends ConstJoltPhysicsObject {
   int getContactBodyId(ConstSoftBodyVertex var1);

   Vec3 getContactNormal(ConstSoftBodyVertex var1);

   Vec3 getLocalContactPoint(ConstSoftBodyVertex var1);

   int getNumSensorContacts();

   int getSensorContactBodyId(int var1);

   ConstSoftBodyVertex[] getVertices();

   boolean hasContact(ConstSoftBodyVertex var1);
}
