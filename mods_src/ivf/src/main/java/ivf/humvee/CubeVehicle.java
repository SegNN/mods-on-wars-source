package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.List;
import java.util.stream.IntStream;

interface CubeVehicle {
   String displayName();

   String model();

   String texture();

   List<VehicleSeat> seatSpecs();

   default List<Vec3> seats() {
      return this.seatSpecs().stream().map(VehicleSeat::anchor).toList();
   }

   default List<Integer> boardingSeats(Vec3 local) {
      return this.panels().isEmpty() ? IntStream.range(0, this.seatSpecs().size()).boxed().toList() : List.of();
   }

   List<HumveeSpec.Panel> panels();

   double curbMass();

   Vec3 targetCg();

   VehicleProfile profile();

   Vec3 enginePoint();

   Vec3 bodyMin();

   Vec3 bodyMax();

   WheeledVehicleDefinition definition(String var1);

   List<RigidPart> panelParts(HumveeSpec.Panel var1);

   List<ShapeChild> hullShapes();

   double seatHalfWidth();

   String seatPanel(int var1);

   default boolean weaponsAllowed(int seat) {
      return false;
   }

   int dismountSide(int var1);

   double dismountZ(int var1);

   HumveeSteeringVisual.Spec steering();

   double thickness(boolean var1, Vec3 var2);

   boolean glass(Vec3 var1);

   default double glassMm() {
      return 6.0;
   }

   default double hullScale() {
      return 1.0;
   }

   int solidCount();

   default String weapon() {
      return "none";
   }

   default Vec3 weaponMount() {
      return Vec3.ZERO;
   }

   default int gunnerSeat() {
      return -1;
   }

   default int secondGunnerSeat() {
      return -1;
   }

   default boolean seatedGunner() {
      return false;
   }

   default int innerSeat() {
      return this.gunnerSeat();
   }

   default boolean aisle() {
      return false;
   }

   default String weaponModel() {
      return null;
   }

   default boolean weaponPitched(String mesh) {
      return false;
   }

   default String weaponTexture(HumveeLivery livery) {
      return null;
   }

   default boolean seatOnGun(int seat) {
      return false;
   }

   default boolean enclosedSeat(int seat) {
      return false;
   }

   default Vec3 eyeShift(int seat) {
      return Vec3.ZERO;
   }

   default String wheelModel() {
      return null;
   }

   default String wheelMesh(String wheelId) {
      return "tire";
   }

   default double wheelScale() {
      return 1.0;
   }

   default String steeringMesh() {
      return "steering_wheel";
   }

   default double[] cargoBed() {
      return null;
   }

   default boolean cargoBlocksSeat(int seat) {
      return false;
   }

   default String extraModel() {
      return null;
   }

   default String extraTexture() {
      return null;
   }
}
