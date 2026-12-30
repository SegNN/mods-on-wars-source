package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstJoint;

public class Joint extends JoltPhysicsObject implements ConstJoint {
   public Joint() {
      long jointVa = createDefault();
      this.setVirtualAddress(jointVa, () -> free(jointVa));
   }

   Joint(JoltPhysicsObject container, long jointVa) {
      super(container, jointVa);
   }

   @Override
   public String getName() {
      long jointVa = this.va();
      return getName(jointVa);
   }

   @Override
   public int getParentJointIndex() {
      long jointVa = this.va();
      return getParentJointIndex(jointVa);
   }

   @Override
   public String getParentName() {
      long jointVa = this.va();
      return getParentName(jointVa);
   }

   private static native long createDefault();

   private static native void free(long var0);

   private static native String getName(long var0);

   private static native int getParentJointIndex(long var0);

   private static native String getParentName(long var0);
}
