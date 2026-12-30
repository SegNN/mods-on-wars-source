package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;

public class InvBind extends JoltPhysicsObject {
   public InvBind() {
      long invBindVa = createDefault();
      this.setVirtualAddress(invBindVa, () -> free(invBindVa));
   }

   public InvBind(int jointIndex, Mat44Arg transform) {
      long transformVa = transform.targetVa();
      long invBindVa = create(jointIndex, transformVa);
      this.setVirtualAddress(invBindVa, () -> free(invBindVa));
   }

   public Mat44 getInvBind() {
      long invBindVa = this.va();
      long resultVa = getInvBind(invBindVa);
      return new Mat44(resultVa, true);
   }

   public int getJointIndex() {
      long invBindVa = this.va();
      return getJointIndex(invBindVa);
   }

   private static native long create(int var0, long var1);

   private static native long createDefault();

   private static native void free(long var0);

   private static native long getInvBind(long var0);

   private static native int getJointIndex(long var0);
}
