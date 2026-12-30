package ivf.forge.aircraft.airfield;

import ivf.aircraft.airfield.AirfieldWind;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class AirfieldWeather {
   static volatile boolean clientWind = true;

   private AirfieldWeather() {
   }

   public static boolean windOn(Level level) {
      if (level.isClientSide) {
         return clientWind;
      } else {
         return level.getServer() instanceof GameTestServer ? false : level instanceof ServerLevel s && s.getGameRules().getBoolean(AirfieldRegistry.WIND_RULE);
      }
   }

   public static AirfieldWind.Conditions conditions(Level level) {
      return windOn(level) && level.dimensionType().hasSkyLight()
         ? new AirfieldWind.Conditions(level.getDayTime(), level.getGameTime(), level.getRainLevel(1.0F), level.getThunderLevel(1.0F), false)
         : AirfieldWind.Conditions.still();
   }

   public static AirfieldWind.Sample windAt(Level level, double x, double y, double z) {
      AirfieldWind.Conditions c = conditions(level);
      if (c.calm()) {
         return AirfieldWind.CALM;
      } else {
         int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(x), (int)Math.floor(z));
         return AirfieldWind.at(c, x, z, y - ground);
      }
   }
}
