package ivf.aircraft;

import ivf.aircraft.stores.BombFuze;
import ivf.aircraft.weapons.ReleaseMode;

public record Su25SightPicture(
   Su25SightPicture.Mode mode,
   double gunAzimuth,
   double gunElevation,
   double gunRange,
   double impactAzimuth,
   double impactElevation,
   double impactRange,
   double impactTime,
   double[] fallLine,
   double lockAzimuth,
   double lockElevation,
   double lockRange,
   Su25SightPicture.Lock lock,
   double searchRadius,
   String weapon,
   int count,
   ReleaseMode releaseMode,
   BombFuze.Setting fuze,
   boolean fuzeArms,
   int gunRounds,
   int flares
) {
   public Su25SightPicture(
      Su25SightPicture.Mode mode,
      double gunAzimuth,
      double gunElevation,
      double gunRange,
      double impactAzimuth,
      double impactElevation,
      double impactRange,
      double impactTime,
      double[] fallLine,
      double lockAzimuth,
      double lockElevation,
      double lockRange,
      Su25SightPicture.Lock lock,
      double searchRadius,
      String weapon,
      int count,
      ReleaseMode releaseMode,
      BombFuze.Setting fuze,
      boolean fuzeArms,
      int gunRounds,
      int flares
   ) {
      fallLine = fallLine == null ? new double[0] : (double[])fallLine.clone();
      if (fallLine.length % 2 != 0) {
         throw new IllegalArgumentException("Fall line pairs");
      } else {
         this.mode = mode;
         this.gunAzimuth = gunAzimuth;
         this.gunElevation = gunElevation;
         this.gunRange = gunRange;
         this.impactAzimuth = impactAzimuth;
         this.impactElevation = impactElevation;
         this.impactRange = impactRange;
         this.impactTime = impactTime;
         this.fallLine = fallLine;
         this.lockAzimuth = lockAzimuth;
         this.lockElevation = lockElevation;
         this.lockRange = lockRange;
         this.lock = lock;
         this.searchRadius = searchRadius;
         this.weapon = weapon;
         this.count = count;
         this.releaseMode = releaseMode;
         this.fuze = fuze;
         this.fuzeArms = fuzeArms;
         this.gunRounds = gunRounds;
         this.flares = flares;
      }
   }

   public double[] fallLine() {
      return (double[])this.fallLine.clone();
   }

   public int fallPoints() {
      return this.fallLine.length / 2;
   }

   public boolean hasGunPipper() {
      return !Double.isNaN(this.gunAzimuth);
   }

   public boolean hasImpact() {
      return !Double.isNaN(this.impactAzimuth);
   }

   public boolean hasLockMarker() {
      return !Double.isNaN(this.lockAzimuth);
   }

   public static enum Lock {
      NONE,
      SEARCH,
      GROUND,
      AIR;
   }

   public static enum Mode {
      GUN,
      BOMB,
      ROCKET,
      GUN_POD,
      GUIDED_GROUND,
      GUIDED_AIR;
   }
}
