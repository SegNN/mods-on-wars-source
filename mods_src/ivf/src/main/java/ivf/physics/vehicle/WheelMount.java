package ivf.physics.vehicle;

import ivf.physics.math.Vec3;
import java.util.Objects;

public record WheelMount(
   String id,
   Vec3 hub,
   double radius,
   double width,
   double mass,
   double minTravel,
   double maxTravel,
   double springRate,
   double damping,
   double restOffset,
   double friction,
   double restitution,
   SteeringMount steering,
   TireSpec tire,
   double crownRadius
) {
   public WheelMount(
      String id,
      Vec3 hub,
      double radius,
      double width,
      double mass,
      double minTravel,
      double maxTravel,
      double springRate,
      double damping,
      double restOffset,
      double friction,
      double restitution,
      SteeringMount steering,
      TireSpec tire
   ) {
      this(id, hub, radius, width, mass, minTravel, maxTravel, springRate, damping, restOffset, friction, restitution, steering, tire, 0.0);
   }

   public WheelMount(
      String id,
      Vec3 hub,
      double radius,
      double width,
      double mass,
      double minTravel,
      double maxTravel,
      double springRate,
      double damping,
      double restOffset,
      double friction,
      double restitution,
      SteeringMount steering
   ) {
      this(id, hub, radius, width, mass, minTravel, maxTravel, springRate, damping, restOffset, friction, restitution, steering, null);
   }

   public WheelMount(
      String id,
      Vec3 hub,
      double radius,
      double width,
      double mass,
      double minTravel,
      double maxTravel,
      double springRate,
      double damping,
      double restOffset,
      double friction,
      double restitution
   ) {
      this(id, hub, radius, width, mass, minTravel, maxTravel, springRate, damping, restOffset, friction, restitution, null, null);
   }

   public WheelMount(
      String id,
      Vec3 hub,
      double radius,
      double width,
      double mass,
      double minTravel,
      double maxTravel,
      double springRate,
      double damping,
      double restOffset,
      double friction,
      double restitution,
      SteeringMount steering,
      TireSpec tire,
      double crownRadius
   ) {
      Objects.requireNonNull(hub);
      if (id != null && !id.isBlank()) {
         for (double v : new double[]{radius, width, mass, minTravel, maxTravel, springRate, damping, restOffset, friction, restitution, crownRadius}) {
            if (!Double.isFinite(v)) {
               throw new IllegalArgumentException("Non-finite wheel parameter");
            }
         }

         if (!(radius <= 0.0)
            && !(width <= 0.0)
            && !(mass <= 0.0)
            && !(minTravel > 0.0)
            && !(maxTravel < 0.0)
            && !(minTravel >= maxTravel)
            && !(springRate <= 0.0)
            && !(damping < 0.0)
            && !(restOffset < minTravel)
            && !(restOffset > maxTravel)
            && !(friction < 0.0)
            && !(restitution < 0.0)
            && !(restitution > 1.0)
            && !(crownRadius < 0.0)
            && !(crownRadius >= Math.min(radius, width / 2.0))) {
            this.id = id;
            this.hub = hub;
            this.radius = radius;
            this.width = width;
            this.mass = mass;
            this.minTravel = minTravel;
            this.maxTravel = maxTravel;
            this.springRate = springRate;
            this.damping = damping;
            this.restOffset = restOffset;
            this.friction = friction;
            this.restitution = restitution;
            this.steering = steering;
            this.tire = tire;
            this.crownRadius = crownRadius;
         } else {
            throw new IllegalArgumentException("Wheel parameters");
         }
      } else {
         throw new IllegalArgumentException("Wheel ID");
      }
   }

   public WheelMount withTire(TireSpec spec) {
      return new WheelMount(
         this.id,
         this.hub,
         this.radius,
         this.width,
         this.mass,
         this.minTravel,
         this.maxTravel,
         this.springRate,
         this.damping,
         this.restOffset,
         this.friction,
         this.restitution,
         this.steering,
         spec,
         this.crownRadius
      );
   }

   public WheelMount withCrown(double crown) {
      return new WheelMount(
         this.id,
         this.hub,
         this.radius,
         this.width,
         this.mass,
         this.minTravel,
         this.maxTravel,
         this.springRate,
         this.damping,
         this.restOffset,
         this.friction,
         this.restitution,
         this.steering,
         this.tire,
         crown
      );
   }
}
