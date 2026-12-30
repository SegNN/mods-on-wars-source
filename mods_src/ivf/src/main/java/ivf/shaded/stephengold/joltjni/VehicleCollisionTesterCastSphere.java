package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;

public class VehicleCollisionTesterCastSphere extends VehicleCollisionTester {
   public VehicleCollisionTesterCastSphere(int objectLayer, float radius) {
      this(objectLayer, radius, Vec3.sAxisY());
   }

   public VehicleCollisionTesterCastSphere(int objectLayer, float radius, Vec3Arg up) {
      this(objectLayer, radius, up, JphMath.degreesToRadians(80.0F));
   }

   public VehicleCollisionTesterCastSphere(int objectLayer, float radius, Vec3Arg up, float maxSlopeAngle) {
      float upX = up.getX();
      float upY = up.getY();
      float upZ = up.getZ();
      long testerVa = createTester(objectLayer, radius, upX, upY, upZ, maxSlopeAngle);
      this.setVirtualAddressAsCoOwner(testerVa);
   }

   public VehicleCollisionTesterCastSphereRef toRef() {
      long testerVa = this.va();
      long refVa = VehicleCollisionTester.toRef(testerVa);
      return new VehicleCollisionTesterCastSphereRef(refVa, this);
   }

   private static native long createTester(int var0, float var1, float var2, float var3, float var4, float var5);
}
