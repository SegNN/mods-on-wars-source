package com.fullfud.fullfud.core;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class Wind {
   private static final double REFERENCE_HEIGHT = 10.0;
   private static final double SHEAR_EXPONENT = 0.16;
   private static final double MIN_HEIGHT = 1.0;
   private static final double MAX_HEIGHT_FACTOR = 1.9;
   private static final double FAIR_MIN = 0.5;
   private static final double FAIR_MAX = 7.0;
   private static final double RAIN_GAIN = 0.6;
   private static final double THUNDER_GAIN = 0.9;
   private static final double GUST_ALONG = 0.35;
   private static final double GUST_ACROSS = 0.2;
   private static final double GUST_VERTICAL = 0.12;
   private static final double GUST_LENGTH = 60.0;

   private Wind() {
   }

   public static Vec3 at(Level level, Vec3 position) {
      if (level != null && position != null && hasWeather(level)) {
         int x = Mth.floor(position.x);
         int z = Mth.floor(position.z);
         double ground = level.hasChunkAt(new BlockPos(x, 0, z)) ? level.getHeight(Types.MOTION_BLOCKING, x, z) : level.getSeaLevel();
         return at(level.getGameTime(), position, position.y - ground, level.getRainLevel(1.0F), level.getThunderLevel(1.0F));
      } else {
         return Vec3.ZERO;
      }
   }

   public static Vec3 at(long gameTime, Vec3 position, double height, float rain, float thunder) {
      double seconds = gameTime / 20.0;
      double mean = meanSpeed(seconds, rain, thunder) * heightFactor(height);
      double heading = meanHeading(seconds);
      double alongX = Math.cos(heading);
      double alongZ = Math.sin(heading);
      double drift = mean * seconds;
      double u = (position.x * alongX + position.z * alongZ - drift) / 60.0;
      double v = (-position.x * alongZ + position.z * alongX) / 60.0;
      double gustAlong = field(u, v, seconds * 0.11, 0.0);
      double gustAcross = field(u * 1.3, v * 1.3, seconds * 0.13, 2.1);
      double gustUp = field(u * 1.7, v * 1.7, seconds * 0.17, 4.7);
      double along = mean * (1.0 + 0.35 * gustAlong);
      double across = mean * 0.2 * gustAcross;
      return new Vec3(alongX * along - alongZ * across, mean * 0.12 * gustUp, alongZ * along + alongX * across);
   }

   public static double meanSpeed(double seconds, float rain, float thunder) {
      double swell = 0.5 + 0.32 * Math.sin(seconds / 220.0 + 0.7) + 0.18 * Math.sin(seconds / 583.0 + 2.3);
      double fair = Mth.lerp(Mth.clamp(swell, 0.0, 1.0), 0.5, 7.0);
      return fair * (1.0 + 0.6 * Mth.clamp(rain, 0.0F, 1.0F) + 0.9 * Mth.clamp(thunder, 0.0F, 1.0F));
   }

   public static double meanHeading(double seconds) {
      return seconds / 1500.0 + 0.6 * Math.sin(seconds / 410.0 + 1.1);
   }

   public static double heightFactor(double height) {
      double h = Math.max(1.0, height);
      return Math.min(1.9, Math.pow(h / 10.0, 0.16));
   }

   private static boolean hasWeather(Level level) {
      return level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling();
   }

   private static double field(double u, double v, double t, double phase) {
      return 0.45 * Math.sin(u * 1.0 + t * 1.0 + phase)
         + 0.3 * Math.sin(u * 0.53 - v * 0.81 + t * 1.7 + phase * 1.3)
         + 0.25 * Math.sin(v * 1.27 + u * 0.37 - t * 2.3 + phase * 0.7);
   }
}
