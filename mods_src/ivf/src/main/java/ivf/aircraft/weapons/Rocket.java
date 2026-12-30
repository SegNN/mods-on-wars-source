package ivf.aircraft.weapons;

public record Rocket(
   double launchSpeed,
   double boost,
   double burn,
   double drag,
   double turnRate,
   double lifetime,
   double proximity,
   double armTime,
   double spread,
   double maxLoad
) {
   public static final double GRAVITY = 9.80665;

   public Rocket(double launchSpeed, double boost, double burn, double drag, double turnRate, double lifetime, double proximity, double armTime, double spread) {
      this(launchSpeed, boost, burn, drag, turnRate, lifetime, proximity, armTime, spread, 0.0);
   }

   public Rocket(
      double launchSpeed,
      double boost,
      double burn,
      double drag,
      double turnRate,
      double lifetime,
      double proximity,
      double armTime,
      double spread,
      double maxLoad
   ) {
      if (launchSpeed >= 0.0
         && boost >= 0.0
         && burn >= 0.0
         && drag >= 0.0
         && turnRate >= 0.0
         && lifetime > 0.0
         && proximity >= 0.0
         && armTime >= 0.0
         && spread >= 0.0
         && maxLoad >= 0.0) {
         this.launchSpeed = launchSpeed;
         this.boost = boost;
         this.burn = burn;
         this.drag = drag;
         this.turnRate = turnRate;
         this.lifetime = lifetime;
         this.proximity = proximity;
         this.armTime = armTime;
         this.spread = spread;
         this.maxLoad = maxLoad;
      } else {
         throw new IllegalArgumentException("Rocket");
      }
   }

   public boolean guided() {
      return this.turnRate > 0.0;
   }

   public double turn(double speed, double dt) {
      return this.maxLoad > 0.0 && speed > 1.0E-6 ? Math.min(this.turnRate, this.maxLoad * 9.80665 / speed) * dt : this.turnRate * dt;
   }
}
