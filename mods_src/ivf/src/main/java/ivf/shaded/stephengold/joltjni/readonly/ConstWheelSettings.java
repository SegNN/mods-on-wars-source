package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StreamOut;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstWheelSettings extends ConstSerializableObject {
   boolean getEnableSuspensionForcePoint();

   Vec3 getPosition();

   void getPosition(Vec3 var1);

   float getRadius();

   Vec3 getSteeringAxis();

   void getSteeringAxis(Vec3 var1);

   Vec3 getSuspensionDirection();

   void getSuspensionDirection(Vec3 var1);

   Vec3 getSuspensionForcePoint();

   void getSuspensionForcePoint(Vec3 var1);

   float getSuspensionMaxLength();

   float getSuspensionMinLength();

   float getSuspensionPreloadLength();

   ConstSpringSettings getSuspensionSpring();

   Vec3 getWheelForward();

   void getWheelForward(Vec3 var1);

   Vec3 getWheelUp();

   void getWheelUp(Vec3 var1);

   float getWidth();

   void saveBinaryState(StreamOut var1);
}
