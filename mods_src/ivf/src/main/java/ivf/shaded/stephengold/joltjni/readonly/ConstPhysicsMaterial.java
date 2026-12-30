package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Color;
import ivf.shaded.stephengold.joltjni.PhysicsMaterialRefC;
import ivf.shaded.stephengold.joltjni.StreamOut;

public interface ConstPhysicsMaterial extends ConstSerializableObject {
   Color getDebugColor();

   String getDebugName();

   void saveBinaryState(StreamOut var1);

   PhysicsMaterialRefC toRefC();
}
