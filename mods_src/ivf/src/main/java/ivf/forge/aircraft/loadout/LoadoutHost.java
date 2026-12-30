package ivf.forge.aircraft.loadout;

import ivf.aircraft.stores.Loadout;
import ivf.physics.math.Quat;
import net.minecraft.world.phys.Vec3;

public interface LoadoutHost {
   Loadout loadout();

   Vec3 stationPosition(int var1);

   default LoadoutHost.StationPose stationPose(int station, double partial) {
      Vec3 p = this.stationPosition(station);
      return new LoadoutHost.StationPose(new ivf.physics.math.Vec3(p.x, p.y, p.z), Quat.IDENTITY);
   }

   boolean standsOnWheels();

   double groundSpeed();

   double baseMass();

   ivf.physics.math.Vec3 baseCenter();

   void hang(int var1, Loadout.Slot var2);

   Loadout.Slot unhang(int var1);

   int hostId();

   public record StationPose(ivf.physics.math.Vec3 point, Quat rotation) {
   }
}
