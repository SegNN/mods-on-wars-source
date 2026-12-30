package ivf.shaded.stephengold.joltjni;

public class VehicleCollisionTesterCastCylinder extends VehicleCollisionTester {
   public VehicleCollisionTesterCastCylinder(int objectLayer) {
      this(objectLayer, 0.1F);
   }

   public VehicleCollisionTesterCastCylinder(int objectLayer, float convexRadiusFraction) {
      long testerVa = createTester(objectLayer, convexRadiusFraction);
      this.setVirtualAddressAsCoOwner(testerVa);
   }

   public VehicleCollisionTesterCastCylinderRef toRef() {
      long testerVa = this.va();
      long refVa = VehicleCollisionTester.toRef(testerVa);
      return new VehicleCollisionTesterCastCylinderRef(refVa, this);
   }

   private static native long createTester(int var0, float var1);
}
