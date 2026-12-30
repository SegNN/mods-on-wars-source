package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StreamOut;
import ivf.shaded.stephengold.joltjni.enumerate.ESpringMode;

public interface ConstSpringSettings extends ConstJoltPhysicsObject {
   ConstConstraint getConstraint();

   ConstConstraintSettings getConstraintSettings();

   float getDamping();

   float getFrequency();

   ESpringMode getMode();

   float getStiffness();

   boolean hasStiffness();

   void saveBinaryState(StreamOut var1);
}
