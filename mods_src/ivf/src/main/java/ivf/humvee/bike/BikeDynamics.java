package ivf.humvee.bike;

import ivf.humvee.HumveePowertrain;
import ivf.humvee.HumveeRig;
import ivf.humvee.PitBikeSpec;
import ivf.humvee.VehicleProfile;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Mat3;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.ForceGenerator;
import ivf.physics.world.PhysicsWorld;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class BikeDynamics implements AutoCloseable {
   public static final double MAX_LEAN = Math.toRadians(45.0);
   public static final double V_LOW = 1.5;
   public static final double V_HIGH = 4.0;
   public static final double ROLL_FREQUENCY = 7.0;
   public static final double ROLL_DAMPING = 1.0;
   public static final double MAX_ROLL_MOMENT = 1.25;
   public static final double STEER_INPUT_RATE = 4.0;
   public static final double THROTTLE_RATE = 4.0;
   public static final double STEER_RATE = 3.0;
   public static final double STAND_PUSH = Math.toRadians(-5.0);
   public static final double STAND_REST = Math.toRadians(-2.6);
   public static final double STAND_RELEASE = Math.toRadians(-0.25);
   public static final double STAND_FROM = Math.toRadians(-30.0);
   public static final double STAND_TO = Math.toRadians(25.0);
   public static final double STAND_MOMENT = 0.3;
   public static final double STAND_RATE = -0.2;
   public static final double STAND_GAIN = 8.0;
   public static final double STAND_STILL_SECONDS = 0.6;
   public static final double PARK_STILL_SPEED = 0.12;
   public static final double PARK_STILL_SPIN = 0.4;
   public static final double PARK_SLEEP_SECONDS = 1.0;
   public static final double STAND_SPEED = 1.2;
   public static final double FALLEN_LEAN = Math.toRadians(50.0);
   public static final double RECOVERED_LEAN = Math.toRadians(20.0);
   public static final double PROPPED_SECONDS = 3.0;
   public static final double CRASH_LEAN = Math.toRadians(72.0);
   public static final double CRASH_LEAN_ERROR = Math.toRadians(42.0);
   public static final double CRASH_ERROR_SECONDS = 0.5;
   public static final double WHEELIE_START = Math.toRadians(10.0);
   public static final double WHEELIE_CUT = Math.toRadians(25.0);
   public static final double WHEELIE_BRAKE = Math.toRadians(28.0);
   public static final double WHEELIE_CRASH = Math.toRadians(60.0);
   public static final double STOPPIE_START = Math.toRadians(5.0);
   public static final double STOPPIE_RANGE = Math.toRadians(10.0);
   public static final double STOPPIE_CRASH = Math.toRadians(45.0);
   public static final double IMPACT_DV = 4.0;
   public static final double IMPACT_SPEED = 8.0;
   private static final int IMPACT_STEPS = 6;
   public static final double IMPACT_REACH = 0.8;
   public static final double CLIMB_GRACE = 0.5;
   public static final double CLIMB_WHEELIE_START = Math.toRadians(42.0);
   public static final double CLIMB_WHEELIE_CUT = Math.toRadians(52.0);
   public static final double CLIMB_WHEELIE_BRAKE = Math.toRadians(50.0);
   public static final double REVERSE_SPEED = 1.6;
   public static final double FRONT_BRAKE_SHARE = 0.72;
   public static final double HOLD_BRAKE = 60.0;
   public static final double ABS_SHARE = 0.85;
   public static final double CORNERING_FLOOR = 0.15;
   public static final double BRAKE_YAW_START = 0.3;
   public static final double BRAKE_YAW_RANGE = 0.3;
   public static final double LIFT_MARGIN = 0.8;
   public static final double REAR_LIFT_LOAD = 0.3;
   public static final double ENGINE_BRAKE = 70.0;
   public static final double REAR_BRAKE_GRIP = 0.4;
   public static final double YAW_GAIN = 1.5;
   public static final double YAW_STEER_LIMIT = Math.toRadians(15.0);
   public static final double YAW_FILTER = 0.12;
   public static final double YAW_DEADBAND = 0.15;
   public static final double SLIDE_ANGLE = Math.toRadians(50.0);
   public static final double SPIN_RATE = 3.0;
   public static final double SLIDE_SPEED = 4.0;
   public static final double SLIDE_SECONDS = 0.45;
   public static final double AIR_ROLL_FREQUENCY = 4.0;
   public static final double AIR_PITCH_FREQUENCY = 2.5;
   public static final double AIR_MOMENT = 0.3;
   public static final double STUNT_PITCH = Math.toRadians(15.0);
   public static final double STUNT_RISE = Math.toRadians(40.0);
   public static final double STUNT_FALL = Math.toRadians(70.0);
   public static final double STUNT_MIN_SPEED = 2.5;
   public static final double STUNT_KEEP_SPEED = 1.5;
   public static final double STUNT_MAX_LEAN = Math.toRadians(20.0);
   public static final double STUNT_FEED = 1.0;
   public static final double STUNT_FREQUENCY = 5.0;
   public static final double STUNT_DAMPING = 0.9;
   public static final double STUNT_MOMENT = 2.2;
   public static final double ARCADE_TURN = 0.95;
   public static final double ARCADE_YAW = 1.9;
   public static final double ARCADE_YAW_GAIN = 14.0;
   public static final double ARCADE_YAW_LIMIT = 25.0;
   public static final double ARCADE_GRIP_GAIN = 9.0;
   public static final double ARCADE_GRIP = 1.25;
   public static final double ARCADE_LEAN = 0.7;
   public static final double ARCADE_ROLL_FREQUENCY = 11.0;
   public static final double ARCADE_ROLL_MOMENT = 3.0;
   public static final double ARCADE_PITCH = Math.toRadians(33.0);
   public static final double ARCADE_PITCH_FREQUENCY = 9.0;
   public static final double ARCADE_PITCH_DAMPING = 4.0;
   public static final double ARCADE_PITCH_MOMENT = 3.0;
   public static final double ARCADE_AIR_PITCH = Math.toRadians(12.0);
   public static final double ARCADE_IMPACT_SPEED = 14.0;
   public static final double ARCADE_IMPACT_DV = 8.0;
   public static final double ARCADE_OVER_SECONDS = 0.7;
   public static final double ARCADE_REVERSE_SPEED = 3.0;
   public static final double ARCADE_PULL = 0.45;
   public static final double PULL_FULL = 7.0;
   public static final double PULL_FADE = 13.0;
   public static final double PUSH_AFTER = 0.35;
   public static final double PUSH_SPEED = 1.2;
   public static final double PUSH_FORWARD = 0.45;
   public static final double PUSH_UP = 0.7;
   private double stuckSeconds;
   private boolean arcade;
   private double overSeconds;
   private double arcadeYaw;
   private double rolling;
   public static final double DISPLAY_FREQUENCY = 6.0;
   public static final double DISPLAY_MOMENT = 4.0;
   private boolean display;
   private final PhysicsWorld world;
   private final WheeledVehicle car;
   private final HumveePowertrain engine;
   private final VehicleProfile profile;
   private final BodyHandle chassis;
   private final WheeledVehicle.Wheel front;
   private final WheeledVehicle.Wheel rear;
   private final int frontIndex;
   private final int rearIndex;
   private final double mass;
   private final double height;
   private final double rollInertia;
   private final double cgRollInertia;
   private final double pitchInertia;
   private final double yawInertia;
   private final double staticFront;
   private final double staticRear;
   private final double wheelbase;
   private final double radius;
   private final double liftDeceleration;
   private final double cgLever;
   private final BikeDynamics.Balance balance = new BikeDynamics.Balance();
   private double rearDrive;
   private int gearNow;
   private double climbGrace;
   private double slideSeconds;
   private double stunt;
   private double standStill;
   private double standLean = Double.NaN;
   private double steerInput;
   private double throttle;
   private double knuckle;
   private double leanFiltered;
   private double groundPitch;
   private double errorSeconds;
   private double restingSeconds;
   private double recoverSeconds;
   private double lastLean;
   private double lastWanted;
   private double lateralAcceleration;
   private double parkedSeconds;
   private double yawError;
   private Vec3 lastVelocity;
   private List<BodyState> parkedPose;
   private int airborneSteps;
   private boolean crashed;
   private boolean closed;
   private boolean generatorAdded;
   private boolean standDown;
   private boolean standLatched;
   private boolean session;
   private BikeDynamics.Crash crash;
   private BikeDynamics.Crash lastCrash;
   private BikeDynamics.Mode mode = BikeDynamics.Mode.OFF;
   private final double[] historyX = new double[6];
   private final double[] historyZ = new double[6];
   private int historySize;
   private int historyNext;
   private int walkSteps;

   public boolean arcade() {
      return this.arcade;
   }

   public void display(boolean on) {
      this.display = on;
   }

   public boolean display() {
      return this.display;
   }

   public BikeDynamics(PhysicsWorld world, WheeledVehicle car, HumveePowertrain engine, VehicleProfile profile) {
      this.world = Objects.requireNonNull(world);
      this.car = Objects.requireNonNull(car);
      this.engine = Objects.requireNonNull(engine);
      this.profile = Objects.requireNonNull(profile);
      this.chassis = car.chassis();
      List<WheeledVehicle.Wheel> wheels = car.wheels();
      int f = wheels.get(0).definition().hub().z() > wheels.get(1).definition().hub().z() ? 0 : 1;
      this.frontIndex = f;
      this.rearIndex = 1 - f;
      this.front = wheels.get(f);
      this.rear = wheels.get(1 - f);
      this.wheelbase = this.front.definition().hub().z() - this.rear.definition().hub().z();
      this.radius = this.rear.definition().radius();
      BodyState root = world.state(this.chassis);
      double m = 0.0;
      Vec3 moment = Vec3.ZERO;

      for (BodyHandle body : car.bodies()) {
         double bm = world.definition(body).mass().mass();
         m += bm;
         moment = moment.add(world.state(body).centerOfMass().multiply(bm));
      }

      this.mass = m;
      Vec3 cg = root.rotation().conjugate().rotate(moment.multiply(1.0 / m).subtract(root.position()));
      double contact = this.front.definition().hub().y() - this.front.definition().radius();
      this.height = cg.y() - contact - this.front.definition().crownRadius();
      Mat3 inertia = world.aggregateMass(this.chassis).inertia();
      this.cgRollInertia = inertia.zz();
      this.pitchInertia = inertia.xx();
      this.yawInertia = inertia.yy() + 12.0 * this.wheelbase * this.wheelbase / 4.0;
      this.rollInertia = this.cgRollInertia + this.mass * this.height * this.height;
      double g = 9.80665;
      double frontShare = (cg.z() - this.rear.definition().hub().z()) / this.wheelbase;
      this.staticFront = this.mass * g * frontShare;
      this.staticRear = this.mass * g * (1.0 - frontShare);
      this.cgLever = frontShare * this.wheelbase;
      this.liftDeceleration = g * (this.front.definition().hub().z() - cg.z()) / (cg.y() - contact);
   }

   private void ensureGenerator() {
      if (!this.generatorAdded) {
         this.world.addGenerator(this.balance);
         this.generatorAdded = true;
      }
   }

   public BikeDynamics.Mode mode() {
      return this.mode;
   }

   public boolean fallen() {
      return this.crashed;
   }

   public BikeDynamics.Crash takeCrash() {
      BikeDynamics.Crash c = this.crash;
      this.crash = null;
      return c;
   }

   public BikeDynamics.Crash lastCrash() {
      return this.lastCrash;
   }

   public boolean acceptsRider() {
      return !this.crashed;
   }

   public void boarded() {
      this.crashed = false;
      this.crash = null;
      this.session = true;
      this.errorSeconds = 0.0;
      this.slideSeconds = 0.0;
      this.recoverSeconds = 0.0;
      this.historySize = 0;
      this.historyNext = 0;
      this.standDown = false;
      this.standLatched = false;
      this.standStill = 0.0;
      this.standLean = Double.NaN;
      this.parkedSeconds = 0.0;
      this.parkedPose = null;
      this.yawError = 0.0;
      this.stunt = 0.0;
      this.lateralAcceleration = 0.0;
      this.lastVelocity = null;
      this.airborneSteps = 0;
      this.climbGrace = 0.0;
      this.overSeconds = 0.0;
   }

   public void walk(int steps) {
      this.walkSteps = Math.max(this.walkSteps, steps);
   }

   public boolean idle() {
      return (this.mode == BikeDynamics.Mode.OFF || this.mode == BikeDynamics.Mode.STAND) && this.walkSteps == 0;
   }

   public boolean standWanted() {
      return this.standDown;
   }

   public double liftDeceleration() {
      return this.liftDeceleration;
   }

   public double lean() {
      return this.lastLean;
   }

   public double wantedLean() {
      return this.lastWanted;
   }

   public double mass() {
      return this.mass;
   }

   public double centreHeight() {
      return this.height;
   }

   public double knuckleCommand() {
      return this.knuckle;
   }

   public double stuntPitch() {
      return this.stunt;
   }

   public String describe() {
      BodyState hull = this.world.state(this.chassis);
      return String.format(
         Locale.ROOT,
         "mode=%s fallen=%s lean=%.1f wanted=%.1f knuckle=%.1f steerIn=%.2f throttle=%.2f groundPitch=%.1f air=%d err=%.2f stand=%s parked=%.2f still=%s stunt=%.1f standQuiet=%.3f standRef=%.2f hullV=%.4f hullW=%.4f",
         this.mode,
         this.crashed,
         Math.toDegrees(this.lastLean),
         Math.toDegrees(this.lastWanted),
         Math.toDegrees(this.knuckle),
         this.steerInput,
         this.throttle,
         Math.toDegrees(this.groundPitch),
         this.airborneSteps,
         this.errorSeconds,
         this.standDown,
         this.parkedSeconds,
         this.still(),
         Math.toDegrees(this.stunt),
         this.standStill,
         Math.toDegrees(this.standLean),
         hull.linearVelocity().length(),
         hull.angularVelocity().length()
      );
   }

   public HumveePowertrain.Output beforeStep(HumveeRig.Input input, boolean rider, boolean powerCut, boolean righting) {
      if (this.closed) {
         return new HumveePowertrain.Output(0.0, 0.0, 1, false);
      } else {
         this.ensureGenerator();
         double dt = this.world.config().fixedStep();
         BodyState hull = this.world.state(this.chassis);
         BikeDynamics.Attitude a = BikeDynamics.Attitude.of(hull);
         this.lastLean = a.lean();
         if (this.session) {
            this.session = false;
            this.leanFiltered = a.lean();
            this.groundPitch = a.pitch();
         }

         boolean lostWheel = !this.car.attached(this.front) || !this.car.attached(this.rear);
         double frontLoad = this.car.attached(this.front) ? this.car.normalLoad(this.front) : 0.0;
         double rearLoad = this.car.attached(this.rear) ? this.car.normalLoad(this.rear) : 0.0;
         boolean frontOn = frontLoad > 0.08 * this.staticFront;
         boolean rearOn = rearLoad > 0.08 * this.staticRear;
         this.airborneSteps = !frontOn && !rearOn ? this.airborneSteps + 1 : 0;
         boolean climbing = this.car.ledgeClimbing();
         this.climbGrace = climbing ? 0.5 : Math.max(0.0, this.climbGrace - dt);
         boolean assisted = climbing || this.climbGrace > 0.0;
         if (frontOn && rearOn) {
            this.groundPitch = this.groundPitch + (a.pitch() - this.groundPitch) * Math.min(1.0, dt / 0.15);
         }

         this.arcade = this.car.ledgeAssistEnabled();
         double pitchRel = a.pitch() - this.groundPitch;
         this.recordVelocity(hull.linearVelocity());
         Vec3 velocityNow = hull.linearVelocity();
         if (this.lastVelocity != null && a.level()) {
            Vec3 dv = velocityNow.subtract(this.lastVelocity).multiply(1.0 / dt);
            double left = -(dv.x() * a.right().x() + dv.z() * a.right().z());
            this.lateralAcceleration = this.lateralAcceleration + (left - this.lateralAcceleration) * Math.min(1.0, dt / 0.05);
         } else {
            this.lateralAcceleration = 0.0;
         }

         this.lastVelocity = velocityNow;
         boolean frozen = this.world.frozen(this.chassis);
         boolean walked = this.walkSteps > 0 && !rider && !this.crashed && !lostWheel;
         if (this.walkSteps > 0) {
            this.walkSteps--;
         }

         if (righting || frozen) {
            this.mode = BikeDynamics.Mode.OFF;
            this.errorSeconds = 0.0;
            this.slideSeconds = 0.0;
            this.historySize = 0;
            this.standDown = false;
         } else if (this.display && !lostWheel) {
            this.mode = BikeDynamics.Mode.HOLD;
            this.crashed = false;
            this.errorSeconds = 0.0;
            this.slideSeconds = 0.0;
            this.recoverSeconds = 0.0;
            this.standDown = false;
            this.standLatched = false;
         } else if (walked) {
            this.mode = BikeDynamics.Mode.HOLD;
            this.errorSeconds = 0.0;
            this.slideSeconds = 0.0;
            this.standDown = false;
            this.standLatched = false;
         } else if (this.crashed) {
            this.mode = BikeDynamics.Mode.OFF;
            boolean still = hull.linearVelocity().length() < 0.3 && hull.angularVelocity().length() < 0.3;
            boolean upright = Math.abs(a.lean()) < RECOVERED_LEAN && a.level() && still;
            boolean propped = Math.abs(a.lean()) < FALLEN_LEAN - Math.toRadians(5.0) && a.level() && still;
            this.recoverSeconds = (upright || propped) && !rider && !lostWheel ? this.recoverSeconds + dt : 0.0;
            if (this.recoverSeconds >= (upright ? 0.25 : 3.0)) {
               this.crashed = false;
               this.recoverSeconds = 0.0;
            }

            this.standDown = false;
         } else if (rider) {
            this.standDown = false;
            this.mode = this.airborneSteps >= 3 && !assisted ? BikeDynamics.Mode.AIR : BikeDynamics.Mode.RIDE;
            Vec3 velocity = hull.linearVelocity();
            double ground = Math.hypot(velocity.x(), velocity.z());
            boolean sliding = ground > 4.0
               && a.level()
               && Math.abs(
                     Math.atan2(
                        velocity.x() * a.right().x() + velocity.z() * a.right().z(), Math.abs(velocity.x() * a.forward().x() + velocity.z() * a.forward().z())
                     )
                  )
                  > SLIDE_ANGLE;
            this.slideSeconds = assisted || !sliding && (!(ground > 4.0) || !(Math.abs(a.yawRate()) > 3.0)) ? 0.0 : this.slideSeconds + dt;
            boolean over = !a.level() || hull.rotation().rotate(Vec3.Y).y() < 0.25;
            this.overSeconds = over ? this.overSeconds + dt : 0.0;
            String cause = this.arcade
               ? (lostWheel ? "wheel" : (this.overSeconds > 0.7 ? "overturned" : (this.impact(14.0, 8.0) ? "impact" : null)))
               : (
                  lostWheel
                     ? "wheel"
                     : (
                        !a.level() || hull.rotation().rotate(Vec3.Y).y() < 0.3
                           ? "overturned"
                           : (
                              Math.abs(a.lean()) > CRASH_LEAN
                                 ? "lean"
                                 : (
                                    assisted
                                       ? null
                                       : (
                                          pitchRel > WHEELIE_CRASH && !frontOn
                                             ? "wheelie"
                                             : (
                                                pitchRel < -STOPPIE_CRASH && !rearOn
                                                   ? "stoppie"
                                                   : (this.impact(8.0, 4.0) ? "impact" : (this.slideSeconds >= 0.45 ? "slide" : null))
                                             )
                                       )
                                 )
                           )
                     )
               );
            double balanceError = a.lean() - this.lastWanted;
            double recoveryRate = Math.max(0.0, -Math.signum(balanceError) * a.leanRate());
            double unrecovered = Math.max(0.0, Math.abs(balanceError) - 2.0 * recoveryRate / 7.0);
            this.errorSeconds = !this.arcade && this.mode == BikeDynamics.Mode.RIDE && !assisted && unrecovered > CRASH_LEAN_ERROR
               ? this.errorSeconds + dt
               : 0.0;
            if (cause == null && this.errorSeconds > 0.5) {
               cause = "balance";
            }

            if (cause != null) {
               this.fall(cause, a);
            }
         } else {
            if (Math.abs(a.lean()) > FALLEN_LEAN || lostWheel) {
               this.crashed = true;
            }

            this.standDown = !this.crashed && Math.abs(a.speed()) < 1.2 && a.lean() > STAND_FROM && a.lean() < STAND_TO && a.level();
            if (!this.standDown || a.lean() > STAND_RELEASE) {
               this.standLatched = false;
               this.standStill = 0.0;
               this.standLean = Double.NaN;
            } else if (a.lean() < STAND_REST) {
               this.standLatched = true;
            } else {
               if (!(hull.linearVelocity().length() > 0.2) && !Double.isNaN(this.standLean) && !(Math.abs(a.lean() - this.standLean) > Math.toRadians(0.75))) {
                  this.standStill += dt;
               } else {
                  this.standLean = a.lean();
                  this.standStill = 0.0;
               }

               if (this.standStill >= 0.6) {
                  this.standLatched = true;
               }
            }

            this.mode = this.standDown && !this.standLatched ? BikeDynamics.Mode.STAND : BikeDynamics.Mode.OFF;
         }

         if (this.crashed && this.mode != BikeDynamics.Mode.OFF) {
            this.mode = BikeDynamics.Mode.OFF;
         }

         double v = a.speed();
         double speed = Math.abs(v);
         double wantedSteer = rider && !this.crashed ? input.steering() : 0.0;
         this.steerInput = this.steerInput + BikeMath.clamp(wantedSteer - this.steerInput, 4.0 * dt);
         boolean backwards = this.engine.reverse() || v < -0.2;
         double blend = backwards ? 0.0 : BikeMath.smoothstep((speed - 1.5) / 2.5);
         double lock = 0.588;
         double maxLean = BikeMath.maxLean(speed, lock, this.wheelbase, MAX_LEAN);
         double steerLow = this.steerInput * lock;
         double leanLow = backwards ? 0.0 : BikeMath.leanForSteer(speed, steerLow, this.wheelbase);
         double wanted = blend * (-this.steerInput * maxLean) + (1.0 - blend) * leanLow;
         this.leanFiltered = this.leanFiltered + (a.lean() - this.leanFiltered) * Math.min(1.0, dt / 0.03);
         double groundSteer = blend * BikeMath.steerForLean(speed, this.leanFiltered, this.wheelbase, lock) + (1.0 - blend) * steerLow;
         if (!this.arcade || this.mode != BikeDynamics.Mode.RIDE && this.mode != BikeDynamics.Mode.AIR) {
            if (blend > 0.0 && this.mode == BikeDynamics.Mode.RIDE) {
               double intendedYaw = 9.80665 * Math.tan(-this.leanFiltered) / Math.max(speed, 1.0);
               this.yawError = this.yawError + (intendedYaw - a.yawRate() - this.yawError) * Math.min(1.0, dt / 0.12);
               double beyond = this.yawError - BikeMath.clamp(this.yawError, 0.15);
               groundSteer += blend * BikeMath.clamp(1.5 * beyond * this.wheelbase / Math.max(speed, 1.0), YAW_STEER_LIMIT);
            } else {
               this.yawError = 0.0;
            }
         } else {
            double turning = Math.min(1.9, Math.min(speed * Math.tan(lock) / this.wheelbase, 9.316317499999998 / Math.max(speed, 0.1)));
            this.arcadeYaw = this.steerInput * turning * Math.signum(v);
            groundSteer = BikeMath.clamp(Math.atan(this.wheelbase * this.arcadeYaw / (Math.max(speed, 0.8) * (v < 0.0 ? -1 : 1))), lock);
            if (speed < 0.8) {
               groundSteer = steerLow;
            }

            wanted = BikeMath.leanForAcceleration(0.7 * this.arcadeYaw * v);
            this.yawError = 0.0;
         }

         double knuckleWanted = this.mode == BikeDynamics.Mode.RIDE && rider && !this.engine.running() && speed < 1.5
            ? this.knuckle
            : (
               this.mode == BikeDynamics.Mode.RIDE
                  ? BikeMath.clamp(BikeMath.knuckleForGround(groundSteer, a.lean()), lock)
                  : (this.mode != BikeDynamics.Mode.AIR && this.mode != BikeDynamics.Mode.HOLD ? this.knuckle : 0.0)
            );
         this.knuckle = this.knuckle + BikeMath.clamp(knuckleWanted - this.knuckle, 3.0 * dt);
         this.knuckle = BikeMath.clamp(this.knuckle, Math.min(lock, this.car.maximumSteeringAngle()));
         if (rider || !this.world.sleeping(this.chassis)) {
            this.car.steer(this.knuckle);
         }

         this.lastWanted = this.mode == BikeDynamics.Mode.STAND ? STAND_PUSH : (this.mode == BikeDynamics.Mode.RIDE ? wanted : 0.0);
         this.balance.set(this.mode, this.lastWanted, this.lateralAcceleration);
         this.rolling = this.rolling + (speed - this.rolling) * Math.min(1.0, dt / 0.12);
         this.balance
            .arcade(
               this.arcade && (this.mode == BikeDynamics.Mode.RIDE || this.mode == BikeDynamics.Mode.AIR),
               this.arcadeYaw,
               frontOn || rearOn || climbing,
               0.12 + 0.88 * BikeMath.smoothstep(this.rolling / 2.5)
            );
         boolean stunting = rider
            && !this.crashed
            && this.mode == BikeDynamics.Mode.RIDE
            && input.stunt()
            && this.engine.running()
            && !this.engine.reverse()
            && rearOn
            && input.brake() < 0.05
            && !input.parking()
            && Math.abs(a.lean()) < STUNT_MAX_LEAN
            && speed >= (this.stunt > 0.0 ? 1.5 : 2.5);
         double stuntWanted = stunting ? STUNT_PITCH : 0.0;
         this.stunt = Math.max(
            0.0, Math.min(STUNT_PITCH, this.stunt + BikeMath.clamp(stuntWanted - this.stunt, (stuntWanted > this.stunt ? STUNT_RISE : STUNT_FALL) * dt))
         );
         if (this.mode != BikeDynamics.Mode.RIDE || this.crashed) {
            this.stunt = 0.0;
         }

         this.balance.stunt(this.stunt > 0.0 ? this.groundPitch : Double.NaN, this.stunt);
         double lateralShare = Math.tan(Math.min(Math.abs(a.lean()), Math.toRadians(60.0))) / PitBikeSpec.GRIP;
         double cornering = Math.max(0.15, Math.sqrt(Math.max(0.0, 1.0 - lateralShare * lateralShare)));
         boolean ridden = rider && !this.crashed && this.mode != BikeDynamics.Mode.OFF;
         boolean heldRide = frozen && rider && !this.crashed && !righting && !this.display;
         this.throttle = this.throttle + BikeMath.clamp((!ridden && !heldRide ? 0.0 : input.throttle()) - this.throttle, 4.0 * dt);
         if (input.brake() > 0.0) {
            this.throttle = 0.0;
         }

         BodyState rearState = this.world.state(this.rear.body());
         double wheelOmega = this.car.attached(this.rear)
            ? rearState.angularVelocity().subtract(hull.angularVelocity()).dot(hull.rotation().rotate(Vec3.X))
            : 0.0;
         HumveePowertrain.Output output = this.engine.step(dt, this.throttle, wheelOmega, v, !ridden && !heldRide || input.parking());
         if (powerCut) {
            this.engine.stop();
         }

         double torque = powerCut ? 0.0 : output.torquePerWheel();
         if (torque > 0.0 || this.engine.reverse()) {
            if (!this.engine.reverse()) {
               torque *= assisted
                  ? 1.0 - BikeMath.smoothstep((pitchRel - CLIMB_WHEELIE_START) / (CLIMB_WHEELIE_CUT - CLIMB_WHEELIE_START))
                  : 1.0 - BikeMath.smoothstep((pitchRel - this.stunt - WHEELIE_START) / (WHEELIE_CUT - WHEELIE_START));
            }

            if (rearOn) {
               torque = BikeMath.clamp(torque, 1.15 * PitBikeSpec.GRIP * rearLoad * this.radius * cornering);
            }

            if (this.engine.reverse()) {
               torque *= Math.max(0.0, Math.min(1.0, ((this.arcade ? 3.0 : 1.6) - speed) / 0.5));
            }
         }

         double[] drive = new double[2];
         drive[this.rearIndex] = torque;
         drive[this.frontIndex] = 0.0;
         this.car.driveWheels(drive);
         this.rearDrive = torque;
         this.gearNow = output.gear();
         double fixed = this.profile.fixedBrake();
         boolean engineOffHold = !this.engine.running() && speed < 1.5;
         double frontBrake;
         double rearBrake;
         if (ridden && !input.parking() && !engineOffHold) {
            double steady = 1.0 - BikeMath.smoothstep((Math.abs(a.yawRate()) - 0.3) / 0.3);
            double pedal = Math.min(input.brake() * this.profile.pedalBrake(), 0.8 * this.liftDeceleration * this.mass * this.radius) * cornering * steady;
            frontBrake = pedal * 0.72;
            rearBrake = pedal * 0.28;
            double rearShare = rearLoad / this.staticRear;
            if (rearShare < 0.3) {
               frontBrake *= Math.max(0.2, (rearShare - 0.05) / 0.25);
            }

            if (!rearOn && pitchRel < -STOPPIE_START) {
               frontBrake *= Math.max(0.15, 1.0 - BikeMath.smoothstep((-pitchRel - STOPPIE_START) / STOPPIE_RANGE));
            }

            if (frontOn) {
               frontBrake = Math.min(frontBrake, 0.85 * PitBikeSpec.GRIP * frontLoad * this.radius * cornering);
            }

            if (rearOn) {
               rearBrake = Math.min(rearBrake, 0.4 * PitBikeSpec.GRIP * rearLoad * this.radius * cornering);
            }

            double rearFree = (1.0 - BikeMath.smoothstep((Math.abs(a.lean()) - Math.toRadians(5.0)) / Math.toRadians(15.0)))
               * (1.0 - BikeMath.smoothstep((Math.abs(a.yawRate()) - 0.25) / 0.4));
            rearBrake *= rearFree;
            if (input.throttle() == 0.0 && input.brake() <= 0.05 && !this.engine.reverse()) {
               double drag = 70.0 * BikeMath.smoothstep(speed / 3.0) * rearFree;
               rearBrake = Math.max(rearBrake, rearOn ? Math.min(drag, 0.4 * PitBikeSpec.GRIP * rearLoad * this.radius * cornering) : drag);
            }

            double tap = assisted ? pitchRel - CLIMB_WHEELIE_BRAKE : pitchRel - this.stunt - WHEELIE_BRAKE;
            if (tap > 0.0 && !frontOn) {
               rearBrake = Math.max(rearBrake, 150.0 * BikeMath.smoothstep(tap / Math.toRadians(10.0)));
            }

            if (input.throttle() == 0.0 && speed < 0.3) {
               frontBrake = Math.max(frontBrake, 60.0);
               rearBrake = Math.max(rearBrake, 60.0);
            }

            frontBrake += fixed;
            rearBrake += fixed;
         } else {
            frontBrake = rearBrake = fixed + (walked ? 0.0 : this.profile.parkingBrake());
         }

         this.car.brakeWheel(this.front, frontBrake);
         this.car.brakeWheel(this.rear, rearBrake);
         this.car.setDriverBraking(input.brake() > 0.05 || input.parking() || !rider || this.crashed);
         if (this.arcade && ridden && !this.engine.reverse() && torque > 0.0 && input.brake() <= 0.05 && (frontOn || rearOn)) {
            double pull = this.throttle * 0.45 * (1.0 - BikeMath.smoothstep((speed - 7.0) / 6.0));
            if (pull > 0.0) {
               this.world.addForce(this.chassis, a.forward().multiply(pull * this.mass * 9.80665));
            }
         }

         if (this.arcade) {
            int way = ridden && input.throttle() > 0.5 && !input.parking() ? (this.engine.reverse() ? -1 : 1) : 0;
            this.stuckSeconds = way != 0 && !(speed > 1.2) ? Math.min(0.7, this.stuckSeconds + dt) : Math.max(0.0, this.stuckSeconds - 4.0 * dt);
            if (way != 0 && this.stuckSeconds > 0.35) {
               this.world.addForce(this.chassis, new Vec3(a.forward().x() * way * 0.45, 0.7, a.forward().z() * way * 0.45).multiply(this.mass * 9.80665));
            }
         }

         this.car.updateLedgeAssist(rider && !this.crashed && this.engine.running() ? input.throttle() * (this.engine.reverse() ? -1 : 1) : 0.0);
         Vec3 velocityx = hull.linearVelocity();
         double s = velocityx.length();
         if (s > 0.01) {
            this.world.addForce(this.chassis, velocityx.multiply(-this.profile.dragCoefficient() * s));
         }

         boolean quiet = !ridden && s < 0.2 && hull.angularVelocity().length() < 0.2;
         this.restingSeconds = quiet ? this.restingSeconds + dt : 0.0;
         int iterations = this.restingSeconds >= 0.9 ? 96 : (this.restingSeconds >= 0.5 ? 64 : 32);
         this.car.setRestingPrecision(quiet && this.restingSeconds >= 0.25, iterations, iterations / 2);
         boolean parked = !ridden
            && !this.crashed
            && this.standDown
            && this.mode == BikeDynamics.Mode.OFF
            && s < 0.3
            && hull.angularVelocity().length() < 0.3
            && !this.world.sleeping(this.chassis);
         if (!parked) {
            this.parkedPose = null;
            this.parkedSeconds = 0.0;
         } else if (this.parkPoseStable()) {
            this.parkedSeconds += dt;
         } else {
            this.parkedPose = this.car.bodies().stream().map(this.world::state).toList();
            this.parkedSeconds = 0.0;
         }

         if (this.parkedSeconds >= 1.0) {
            this.parkedSeconds = 0.0;

            for (BodyHandle body : this.car.bodies()) {
               if (!this.world.welded(body)) {
                  BodyState s0 = this.world.state(body);
                  this.world.restoreLoosePose(body, new BodyState(s0.position(), s0.rotation(), s0.centerOfMass(), Vec3.ZERO, Vec3.ZERO, false));
               }
            }
         }

         return output;
      }
   }

   private boolean parkPoseStable() {
      List<BodyHandle> bodies = this.car.bodies();
      if (this.parkedPose != null && this.parkedPose.size() == bodies.size()) {
         for (int i = 0; i < bodies.size(); i++) {
            if (!this.world.welded(bodies.get(i))) {
               BodyState a = this.world.state(bodies.get(i));
               BodyState b = this.parkedPose.get(i);
               Quat q = a.rotation();
               Quat r = b.rotation();
               double dot = Math.abs(q.x() * r.x() + q.y() * r.y() + q.z() * r.z() + q.w() * r.w());
               if (a.position().subtract(b.position()).lengthSquared() > 1.0E-4 || dot < Math.cos(Math.toRadians(1.5) / 2.0)) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private void fall(String cause, BikeDynamics.Attitude a) {
      double before = this.historySize < 6
         ? Math.hypot(this.historyX[(this.historyNext + 6 - 1) % 6], this.historyZ[(this.historyNext + 6 - 1) % 6])
         : Math.hypot(this.historyX[this.historyNext], this.historyZ[this.historyNext]);
      this.crashed = true;
      this.crash = this.lastCrash = new BikeDynamics.Crash(cause, before);
      this.mode = BikeDynamics.Mode.OFF;
      this.errorSeconds = 0.0;
      this.slideSeconds = 0.0;
      this.recoverSeconds = 0.0;
      this.engine.stop();
      if (a.level() && !this.world.sleeping(this.chassis)) {
         double side = Math.abs(a.lean()) > Math.toRadians(3.0) ? Math.signum(a.lean()) : -1.0;
         this.world.addAngularImpulse(this.chassis, a.forward().multiply(side * 0.6 * this.rollInertia));
      }
   }

   private boolean still() {
      for (BodyHandle body : this.car.bodies()) {
         if (!this.world.welded(body)) {
            BodyState s0 = this.world.state(body);
            if (s0.linearVelocity().length() > 0.12 || s0.angularVelocity().length() > 0.4) {
               return false;
            }
         }
      }

      return true;
   }

   private boolean impact(double from, double lost) {
      if (this.historySize < 6) {
         return false;
      } else {
         int oldest = this.historyNext;
         int newest = (this.historyNext + 6 - 1) % 6;
         double bx = this.historyX[oldest];
         double bz = this.historyZ[oldest];
         double before = Math.hypot(bx, bz);
         if (before < from) {
            return false;
         } else {
            return ((bx - this.historyX[newest]) * bx + (bz - this.historyZ[newest]) * bz) / before <= lost
               ? false
               : this.car.obstacleAhead(new Vec3(bx, 0.0, bz), 0.8);
         }
      }
   }

   private void recordVelocity(Vec3 v) {
      this.historyX[this.historyNext] = v.x();
      this.historyZ[this.historyNext] = v.z();
      this.historyNext = (this.historyNext + 1) % 6;
      this.historySize = Math.min(6, this.historySize + 1);
   }

   public void release() {
      this.throttle = 0.0;
      this.steerInput = 0.0;
      this.car.driveWheels(0.0, 0.0);
      double parked = this.profile.fixedBrake() + this.profile.parkingBrake();
      this.car.brakeWheel(this.front, parked);
      this.car.brakeWheel(this.rear, parked);
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         if (this.generatorAdded) {
            try {
               this.world.removeGenerator(this.balance);
            } catch (RuntimeException var2) {
            }
         }
      }
   }

   private record Attitude(Vec3 forward, Vec3 right, double lean, double pitch, double leanRate, double pitchRate, double speed, double yawRate, boolean level) {
      static BikeDynamics.Attitude of(BodyState s) {
         Quat q = s.rotation();
         Vec3 f = q.rotate(Vec3.Z);
         Vec3 u = q.rotate(Vec3.Y);
         double fh = Math.hypot(f.x(), f.z());
         if (fh < 0.2) {
            return new BikeDynamics.Attitude(f, Vec3.ZERO, 0.0, Math.asin(Math.max(-1.0, Math.min(1.0, f.y()))), 0.0, 0.0, 0.0, 0.0, false);
         } else {
            Vec3 right = new Vec3(-f.z() / fh, 0.0, f.x() / fh);
            Vec3 upRef = Vec3.Y.subtract(f.multiply(f.y())).normalized();
            double lean = Math.atan2(u.dot(right), u.dot(upRef));
            Vec3 w = s.angularVelocity();
            Vec3 v = s.linearVelocity();
            double speed = (v.x() * f.x() + v.z() * f.z()) / fh;
            return new BikeDynamics.Attitude(f, right, lean, Math.asin(Math.max(-1.0, Math.min(1.0, f.y()))), w.dot(f), w.dot(right), speed, w.y(), true);
         }
      }
   }

   private final class Balance implements ForceGenerator {
      private BikeDynamics.Mode mode = BikeDynamics.Mode.OFF;
      private double target;
      private double centripetal;
      private double stuntGround = Double.NaN;
      private double stuntLift;
      private boolean arcade;
      private boolean grounded;
      private double yaw;
      private double hold;

      void set(BikeDynamics.Mode mode, double target, double centripetal) {
         this.mode = mode;
         this.target = target;
         this.centripetal = centripetal;
      }

      void stunt(double ground, double lift) {
         this.stuntGround = ground;
         this.stuntLift = lift;
      }

      void arcade(boolean on, double yaw, boolean grounded, double hold) {
         this.arcade = on;
         this.yaw = yaw;
         this.grounded = grounded;
         this.hold = hold;
      }

      private void ride(PhysicsWorld w, BodyState s, BikeDynamics.Attitude a) {
         double mgh = BikeDynamics.this.mass * 9.80665 * BikeDynamics.this.height;
         double k = 121.0;
         double c = 22.0;
         double roll = -mgh * Math.sin(a.lean()) + BikeDynamics.this.rollInertia * (k * (this.target - a.lean()) - c * a.leanRate());
         double unload = BikeDynamics.this.mass * 9.80665 * BikeDynamics.this.wheelbase / 2.0;
         double inertia = BikeDynamics.this.pitchInertia
            + (this.grounded ? BikeDynamics.this.mass * BikeDynamics.this.cgLever * BikeDynamics.this.cgLever : 0.0);
         double low = this.grounded ? -BikeDynamics.ARCADE_PITCH : -BikeDynamics.ARCADE_AIR_PITCH;
         double high = (this.grounded ? BikeDynamics.ARCADE_PITCH : BikeDynamics.ARCADE_AIR_PITCH) + this.stuntLift;
         double beyond = a.pitch() > high ? high - a.pitch() : (a.pitch() < low ? low - a.pitch() : 0.0);
         double pitch = inertia * (81.0 * beyond - 4.0 * a.pitchRate());
         w.addTorque(
            BikeDynamics.this.chassis, a.forward().multiply(BikeMath.clamp(roll, 3.0 * mgh)).add(a.right().multiply(BikeMath.clamp(pitch, 3.0 * unload)))
         );
         double turn = BikeMath.clamp(14.0 * (this.yaw - a.yawRate()), 25.0) * (this.grounded ? this.hold : 0.3);
         w.addTorque(BikeDynamics.this.chassis, new Vec3(0.0, BikeDynamics.this.yawInertia * turn, 0.0));
         if (this.grounded) {
            Vec3 v = s.linearVelocity();
            double aside = v.x() * a.right().x() + v.z() * a.right().z();
            w.addForce(
               BikeDynamics.this.chassis,
               a.right().multiply(BikeDynamics.this.mass * BikeMath.clamp((-9.0 * aside - 0.5 * a.speed() * a.yawRate()) * this.hold, 12.258312499999999))
            );
         }
      }

      @Override
      public void apply(PhysicsWorld w) {
         if (!BikeDynamics.this.closed && this.mode != BikeDynamics.Mode.OFF && !w.sleeping(BikeDynamics.this.chassis) && !w.frozen(BikeDynamics.this.chassis)) {
            BodyState s = w.state(BikeDynamics.this.chassis);
            BikeDynamics.Attitude a = BikeDynamics.Attitude.of(s);
            if (a.level()) {
               double mgh = BikeDynamics.this.mass * 9.80665 * BikeDynamics.this.height;
               if (this.arcade) {
                  this.ride(w, s, a);
               }

               switch (this.mode) {
                  case RIDE: {
                     double k = 49.0;
                     double c = 14.0;
                     double moment = -BikeDynamics.this.mass * BikeDynamics.this.height * BikeMath.tippingAcceleration(a.lean(), this.centripetal)
                        + BikeDynamics.this.rollInertia * (k * (this.target - a.lean()) - c * a.leanRate());
                     if (!this.arcade) {
                        w.addTorque(BikeDynamics.this.chassis, a.forward().multiply(BikeMath.clamp(moment, 1.25 * mgh)));
                     }

                     if (!Double.isNaN(this.stuntGround) && this.stuntLift > 0.0) {
                        double unload = BikeDynamics.this.staticFront * BikeDynamics.this.wheelbase;
                        double inertia = BikeDynamics.this.pitchInertia + BikeDynamics.this.mass * BikeDynamics.this.cgLever * BikeDynamics.this.cgLever;
                        double t = BikeMath.clamp(a.pitch() - this.stuntGround, Math.toRadians(45.0));
                        double ramp = Math.min(1.0, this.stuntLift / Math.toRadians(3.0));
                        double feed = 1.0 * unload * Math.max(0.0, Math.cos(t) - BikeDynamics.this.height / BikeDynamics.this.cgLever * Math.sin(t)) * ramp;
                        double kp = 25.0;
                        double cp = 9.0;
                        double pull = feed + inertia * (kp * (this.stuntGround + this.stuntLift - a.pitch()) - cp * a.pitchRate());
                        w.addTorque(BikeDynamics.this.chassis, a.right().multiply(BikeMath.clamp(pull, 2.2 * unload)));
                     }
                     break;
                  }
                  case HOLD: {
                     double k = 36.0;
                     double c = 12.0;
                     double moment = -mgh * Math.sin(a.lean()) + BikeDynamics.this.rollInertia * (k * (0.0 - a.lean()) - c * a.leanRate());
                     w.addTorque(BikeDynamics.this.chassis, a.forward().multiply(BikeMath.clamp(moment, 4.0 * mgh)));
                     break;
                  }
                  case STAND: {
                     double moment = -mgh * Math.sin(a.lean()) + BikeDynamics.this.rollInertia * 8.0 * (-0.2 - a.leanRate());
                     w.addTorque(BikeDynamics.this.chassis, a.forward().multiply(BikeMath.clamp(moment, 0.3 * mgh)));
                     break;
                  }
                  case AIR:
                     if (this.arcade) {
                        return;
                     }

                     double kr = 16.0;
                     double cr = 8.0;
                     double kp = 6.25;
                     double cp = 5.0;
                     double roll = BikeMath.clamp(BikeDynamics.this.cgRollInertia * (kr * (this.target - a.lean()) - cr * a.leanRate()), 0.3 * mgh);
                     double pitch = BikeMath.clamp(BikeDynamics.this.pitchInertia * (kp * (0.0 - a.pitch()) - cp * a.pitchRate()), 0.3 * mgh);
                     w.addTorque(BikeDynamics.this.chassis, a.forward().multiply(roll).add(a.right().multiply(pitch)));
               }
            }
         }
      }
   }

   public record Crash(String cause, double speed) {
   }

   public static enum Mode {
      RIDE,
      AIR,
      STAND,
      OFF,
      HOLD;
   }
}
