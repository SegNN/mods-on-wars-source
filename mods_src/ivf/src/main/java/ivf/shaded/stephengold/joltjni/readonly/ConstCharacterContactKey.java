package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StateRecorder;

public interface ConstCharacterContactKey extends ConstJoltPhysicsObject {
   int getBodyB();

   int getCharacterIdB();

   int getSubShapeIdB();

   boolean isEqual(ConstCharacterContactKey var1);

   boolean isNotEqual(ConstCharacterContactKey var1);

   void saveState(StateRecorder var1);
}
