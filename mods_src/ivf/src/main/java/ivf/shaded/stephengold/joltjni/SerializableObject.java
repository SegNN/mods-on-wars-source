package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstSerializableObject;
import ivf.shaded.stephengold.joltjni.template.RefTarget;

public abstract class SerializableObject extends JoltPhysicsObject implements ConstSerializableObject, RefTarget {
   SerializableObject() {
   }

   @Override
   public Rtti getRtti() {
      long jpoVa = this.va();
      long resultVa = getRtti(jpoVa);
      return new Rtti(resultVa);
   }

   static native long getRtti(long var0);
}
