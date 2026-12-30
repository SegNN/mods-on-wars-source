package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class RayInvDirection extends JoltPhysicsObject {
   public RayInvDirection() {
      long dirVa = createDefault();
      this.setVirtualAddress(dirVa, () -> free(dirVa));
   }

   public RayInvDirection(Vec3Arg direction) {
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      long dirVa = create(dx, dy, dz);
      this.setVirtualAddress(dirVa, () -> free(dirVa));
   }

   public Vec3 getInvDirection() {
      long dirVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getInvDirection(dirVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void set(Vec3Arg direction) {
      long dirVa = this.va();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      set(dirVa, dx, dy, dz);
   }

   public void setInvDirection(Vec3Arg invDirection) {
      long dirVa = this.va();
      float ix = invDirection.getX();
      float iy = invDirection.getY();
      float iz = invDirection.getZ();
      setInvDirection(dirVa, ix, iy, iz);
   }

   private static native long create(float var0, float var1, float var2);

   private static native long createDefault();

   private static native void free(long var0);

   private static native void getInvDirection(long var0, FloatBuffer var2);

   private static native void set(long var0, float var2, float var3, float var4);

   private static native void setInvDirection(long var0, float var2, float var3, float var4);
}
