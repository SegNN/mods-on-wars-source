package ivf.shaded.stephengold.joltjni.template;

import ivf.shaded.stephengold.joltjni.JoltPhysicsObject;

public abstract class Ref extends JoltPhysicsObject {
   protected RefTarget ptr;

   protected Ref() {
   }

   public abstract RefTarget getPtr();

   public abstract Ref toRef();

   @Override
   public final long targetVa() {
      assert this.ptr != null;

      long result = this.targetVaOrZero();

      assert result != 0L;

      return result;
   }
}
