package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StreamOut;

public interface ConstGroupFilter extends ConstSerializableObject {
   boolean canCollide(ConstCollisionGroup var1, ConstCollisionGroup var2);

   void saveBinaryState(StreamOut var1);
}
