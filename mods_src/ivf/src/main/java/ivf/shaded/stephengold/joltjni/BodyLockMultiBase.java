package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstBody;
import ivf.shaded.stephengold.joltjni.readonly.ConstBodyIdArray;
import ivf.shaded.stephengold.joltjni.readonly.ConstBodyLockInterface;

public abstract class BodyLockMultiBase extends NonCopyable {
   protected ConstBodyIdArray idArray;
   protected final ConstBodyLockInterface bli;

   BodyLockMultiBase(ConstBodyLockInterface bli) {
      assert bli != null;

      this.bli = bli;
   }

   public abstract ConstBody[] getBodies();

   public abstract ConstBody getBody(int var1);

   public ConstBodyIdArray getBodyIdArray() {
      return this.idArray;
   }

   public abstract int getNumBodies();

   public abstract void releaseLocks();
}
