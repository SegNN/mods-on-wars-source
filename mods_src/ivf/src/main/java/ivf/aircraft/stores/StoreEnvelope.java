package ivf.aircraft.stores;

import ivf.aircraft.Su25Points;
import ivf.physics.math.Vec3;

public record StoreEnvelope(Vec3 center, Vec3 half) {
   public static StoreEnvelope of(int station, StoreType type) {
      Vec3 centre = Su25Points.PYLONS.get(station).add(type.center(type.rounds(), type.fuelLitres() * 0.78));
      return new StoreEnvelope(centre, new Vec3(type.diameter() / 2.0, type.diameter() / 2.0, type.length() / 2.0));
   }
}
