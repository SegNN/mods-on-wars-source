package ivf.aircraft.frame;

import ivf.aircraft.stores.StoreType;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.List;

public interface AircraftDefinition {
   String id();

   static String bodyKey(String physicsId, String bodyId) {
      return bodyId.startsWith(physicsId) ? bodyId.substring(physicsId.length()) : bodyId;
   }

   default double airspeedScale() {
      return 1.0;
   }

   AircraftDefinition.Region classify(String var1, String var2);

   default List<HitboxSpec> hitboxes() {
      return List.of();
   }

   default List<AnimatedObject> animatedObjects() {
      return List.of();
   }

   default CanopyRule.Spec canopy() {
      return null;
   }

   default List<CanopyRule.Spec> canopies() {
      CanopyRule.Spec c = this.canopy();
      return c == null ? List.of() : List.of(c);
   }

   default CanopyRule.Spec canopyOf(int seat) {
      for (CanopyRule.Spec c : this.canopies()) {
         if (c.seat() == seat) {
            return c;
         }
      }

      return null;
   }

   default List<CrewStation> crew() {
      return List.of();
   }

   default String crashDamage() {
      return "ivf:aircraft_crash";
   }

   default AircraftDefinition.ControlScheme controlScheme() {
      return AircraftDefinition.ControlScheme.OWN;
   }

   default Collimator collimator() {
      return null;
   }

   default boolean helmetDisplay() {
      return false;
   }

   default List<AircraftDefinition.Station> stations() {
      return List.of();
   }

   default HitboxSpec storeHitbox(int station, double length, double diameter, Vec3 hang) {
      AircraftDefinition.Station s = this.stations().get(station);
      return new HitboxSpec(
         "store/" + station,
         HitboxSpec.Kind.STORE,
         s.carrier(),
         List.of(
            new ShapeChild("store/" + station, s.point().add(hang), Quat.IDENTITY, new ShapeSpec.Box(new Vec3(diameter / 2.0, diameter / 2.0, length / 2.0)))
         ),
         null,
         station
      );
   }

   default HitboxSpec storeHitbox(int station, StoreType type, int rounds, double fuel) {
      return this.storeHitbox(station, type.length(), type.diameter(), type.center(rounds, fuel));
   }

   public static enum ControlScheme {
      OWN,
      HELICOPTER;
   }

   public record Region(String id, HitboxSpec.Kind kind) {
   }

   public record Station(Vec3 point, String carrier) {
   }
}
