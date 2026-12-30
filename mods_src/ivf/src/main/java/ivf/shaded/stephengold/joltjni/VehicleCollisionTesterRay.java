package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;

public class VehicleCollisionTesterRay extends VehicleCollisionTester {
   public VehicleCollisionTesterRay(int objectLayer) {
      this(objectLayer, Vec3.sAxisY());
   }

   public VehicleCollisionTesterRay(int objectLayer, Vec3Arg up) {
      this(objectLayer, up, JphMath.degreesToRadians(80.0F));
   }

   public VehicleCollisionTesterRay(int objectLayer, Vec3Arg up, float maxSlopeAngle) {
      float ux = up.getX();
      float uy = up.getY();
      float uz = up.getZ();
      long testerVa = createTester(objectLayer, ux, uy, uz, maxSlopeAngle);
      this.setVirtualAddressAsCoOwner(testerVa);
   }

   public VehicleCollisionTesterRayRef toRef() {
      long testerVa = this.va();
      long refVa = VehicleCollisionTester.toRef(testerVa);
      return new VehicleCollisionTesterRayRef(refVa, this);
   }

   private static native long createTester(int var0, float var1, float var2, float var3, float var4);
}
