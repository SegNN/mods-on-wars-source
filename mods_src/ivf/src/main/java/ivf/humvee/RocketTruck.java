package ivf.humvee;

import ivf.physics.math.Vec3;

public enum RocketTruck {
   GRAD(HumveeWeaponSystem.Weapon.GRAD, 40, GradPackage.MUZZLE, -1.675, GradPackage.SIGHT, 34.0, 11.0, 1.0, 0.6) {
      @Override
      public Vec3 muzzle(int tube) {
         return GradPackage.muzzle(tube);
      }

      @Override
      public int mesh(String name) {
         return GradPackage.tube(name);
      }
   },
   HIMARS(HumveeWeaponSystem.Weapon.TURNTABLE, 6, new Vec3(0.0, 0.855, 3.12), -1.9, new Vec3(0.0, 2.25, 6.2), 40.0, 18.0, 0.5, 0.95) {
      @Override
      public Vec3 muzzle(int tube) {
         int i = this.clamp(tube) - 1;
         return new Vec3(new double[]{0.0, -0.415, 0.415}[i % 3], i < 3 ? 0.645 : 1.065, 3.12);
      }

      @Override
      public int mesh(String name) {
         return name.length() == 6 && name.startsWith("cover") && name.charAt(5) >= 49 && name.charAt(5) <= 54 ? name.charAt(5) - 48 : 0;
      }
   };

   public final HumveeWeaponSystem.Weapon weapon;
   public final int tubes;
   public final Vec3 middle;
   public final Vec3 sight;
   public final double breechZ;
   public final double cabSector;
   public final double cabMinElevation;
   public final double scatter;
   public final double size;

   private RocketTruck(
      HumveeWeaponSystem.Weapon weapon,
      int tubes,
      Vec3 middle,
      double breechZ,
      Vec3 sight,
      double cabSector,
      double cabMinElevation,
      double scatter,
      double size
   ) {
      this.weapon = weapon;
      this.tubes = tubes;
      this.middle = middle;
      this.breechZ = breechZ;
      this.sight = sight;
      this.cabSector = cabSector;
      this.cabMinElevation = cabMinElevation;
      this.scatter = scatter;
      this.size = size;
   }

   int clamp(int tube) {
      return Math.max(1, Math.min(this.tubes, tube));
   }

   public abstract Vec3 muzzle(int var1);

   public abstract int mesh(String var1);

   public boolean overCab(double yaw) {
      return Math.abs(HumveeTurretAim.wrap(yaw)) <= this.cabSector;
   }

   public double leastElevation(double yaw) {
      return this.overCab(yaw) ? this.cabMinElevation : 0.0;
   }

   public static RocketTruck of(HumveeWeaponSystem.Weapon weapon) {
      return weapon == HumveeWeaponSystem.Weapon.GRAD ? GRAD : (weapon == HumveeWeaponSystem.Weapon.TURNTABLE ? HIMARS : null);
   }
}
