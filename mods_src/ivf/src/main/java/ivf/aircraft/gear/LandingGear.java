package ivf.aircraft.gear;

import ivf.aircraft.AirframeMounts;
import ivf.aircraft.Su25Controls;
import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.body.RigidPart;
import ivf.physics.constraint.HingeDefinition;
import ivf.physics.constraint.SuspensionDefinition;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleUnaryOperator;

public final class LandingGear implements PhysicsWorld.SliceHook, AutoCloseable {
   public static final double UNLOCK_SECONDS = 0.25;
   public static final double TRAVEL_SECONDS = 5.0;
   public static final double ROLLING_RESISTANCE = 0.02;
   public static final double WEIGHT_ON_WHEELS_STROKE = 0.02;
   public static final double TYRE_FRICTION = 0.75;
   public static final double SNUBBER = 40.0;
   private final PhysicsWorld world;
   private final AirframeMounts airframe;
   private final List<LandingGear.Leg> legs;
   private final List<BodyHandle> bodies;
   private final double step;
   private final double upX;
   private final double upY;
   private final double upZ;
   private LandingGear.Phase phase = LandingGear.Phase.DOWN;
   private double progress;
   private double timer;
   private boolean leverDown = true;
   private double brakeLever = 1.0;
   private double pedals;
   private double airDensity = 1.225;
   private boolean closed;
   public static final int ROLLING_VELOCITY_ITERATIONS = 64;
   public static final int RESTING_VELOCITY_ITERATIONS = 160;
   public static final double GROUND_PRECISION_HOLD = 0.5;
   public static final double RESTING_BELOW = 1.0;
   public static final double ROLLING_ABOVE = 1.5;
   private int iterations;
   private boolean resting = true;
   private double sinceLoad = Double.POSITIVE_INFINITY;
   private static final double STEERING_TORQUE = 8000.0;
   private static final double STEERING_STIFFNESS = 150000.0;
   private static final double STEERING_DAMPING = 4000.0;
   private DoubleUnaryOperator steeringLaw = Su25Gear::steeringAngle;
   private volatile boolean nwsEngaged = true;
   private boolean differentialBrakes = true;
   private double airspeedScale = 4.0;
   private static final double CASTOR_STIFFNESS = 300.0;
   private static final double CASTOR_DAMPING = 1500.0;
   private boolean preloadOnGround;

   private LandingGear(PhysicsWorld world, AirframeMounts airframe, List<LandingGear.Leg> legs) {
      this.world = world;
      this.airframe = airframe;
      this.legs = List.copyOf(legs);
      ArrayList<BodyHandle> all = new ArrayList<>();

      for (LandingGear.Leg leg : legs) {
         all.add(leg.strut);
         if (leg.fork != null) {
            all.add(leg.fork);
         }

         all.add(leg.lever);
         all.add(leg.wheel);
      }

      this.bodies = List.copyOf(all);
      this.step = world.config().fixedStep();
      Vec3 g = world.config().gravity();
      double l = g.length();
      this.upX = l > 0.0 ? -g.x() / l : 0.0;
      this.upY = l > 0.0 ? -g.y() / l : 1.0;
      this.upZ = l > 0.0 ? -g.z() / l : 0.0;
      world.addSliceHook(this);
   }

   public static LandingGear install(AirframeMounts airframe, String id, List<GearLegSpec> specs) {
      PhysicsWorld world = airframe.world();
      Vec3 o = airframe.toWorld(Vec3.ZERO);
      Quat frame = Frames.rotation(airframe.toWorld(Vec3.X).subtract(o), airframe.toWorld(Vec3.Y).subtract(o), airframe.toWorld(Vec3.Z).subtract(o));
      ArrayList<LandingGear.Leg> legs = new ArrayList<>();

      try (PhysicsWorld.TopologyBatch batch = world.batchTopology()) {
         for (GearLegSpec spec : specs) {
            legs.add(build(world, airframe, frame, id + "/gear/" + spec.name(), spec));
         }
      }

      return new LandingGear(world, airframe, legs);
   }

   private static LandingGear.Leg build(PhysicsWorld world, AirframeMounts airframe, Quat frame, String id, GearLegSpec spec) {
      BodyHandle carrier = airframe.carrier(spec.wheel());
      BodyState cs = world.state(carrier);
      Vec3 bottom = spec.steerable() ? spec.collar() : spec.leverPivot();
      BodyHandle strut = body(
         world, airframe, frame, cs, id + "/strut", spec.pivot(), List.of(beam("strut", spec.pivot(), bottom, 0.07, spec.strutMass(), spec.pivot())), 0.5
      );
      BodyHandle fork = null;
      BodyHandle parent = strut;
      Vec3 parentOrigin = spec.pivot();
      if (spec.steerable()) {
         fork = body(
            world,
            airframe,
            frame,
            cs,
            id + "/fork",
            spec.collar(),
            List.of(beam("fork", spec.collar(), spec.leverPivot(), 0.06, spec.forkMass(), spec.collar())),
            0.5
         );
         parent = fork;
         parentOrigin = spec.collar();
      }

      Vec3 k = spec.leverPivot();
      Vec3 w = spec.wheel();
      ArrayList<RigidPart> leverParts = new ArrayList<>();
      if (Math.abs(w.x() - k.x()) > 0.05) {
         Vec3 elbow = new Vec3(k.x(), w.y(), w.z());
         leverParts.add(beam("lever", k, elbow, 0.05, spec.leverMass() * 0.75, k));
         leverParts.add(beam("axle", elbow, w, 0.045, spec.leverMass() * 0.25, k));
      } else {
         leverParts.add(beam("lever", k, w, 0.05, spec.leverMass(), k));
      }

      if (spec.mudguardMass() > 0.0) {
         leverParts.add(
            new RigidPart(
               "mudguard",
               new ShapeSpec.Box(new Vec3(spec.wheelHalfWidth() + 0.06, 0.015, 0.36)),
               spec.mudguardMass(),
               w.add(new Vec3(0.0, spec.wheelRadius() + 0.08, 0.05)).subtract(k),
               Quat.IDENTITY
            )
         );
      }

      BodyHandle lever = body(world, airframe, frame, cs, id + "/lever", k, leverParts, 0.5);
      RigidPart tyre = new RigidPart(
         "tyre",
         new ShapeSpec.Cylinder(spec.wheelRadius(), spec.wheelHalfWidth(), Math.min(0.05, spec.wheelHalfWidth() * 0.5)),
         spec.wheelMass(),
         Vec3.ZERO,
         Quat.axisAngle(Vec3.Z, Math.PI / 2)
      );
      BodyHandle wheel = body(world, airframe, frame, cs, id + "/wheel", w, List.of(tyre), 0.75);
      HingeDefinition retract = new HingeDefinition(
         id + "/retract",
         carrier,
         strut,
         local(cs, airframe.toWorld(spec.pivot())),
         Vec3.ZERO,
         cs.rotation().conjugate().rotate(frame.rotate(spec.retractAxis())),
         spec.retractAxis(),
         0.0,
         spec.stowedAngle(),
         0.0
      );
      world.addHinge(retract);
      world.setHingeLimits(retract.id(), 0.0, 0.0);
      HingeDefinition steer = null;
      if (spec.steerable()) {
         Vec3 axis = spec.leverPivot().subtract(spec.collar()).normalized();
         double travel = spec.maxSteer() + Math.toRadians(3.0);
         steer = new HingeDefinition(id + "/steer", strut, fork, spec.collar().subtract(spec.pivot()), Vec3.ZERO, axis, axis, -travel, travel, 0.0);
         world.addHinge(steer);
      }

      HingeDefinition leverHinge = new HingeDefinition(
         id + "/lever", parent, lever, k.subtract(parentOrigin), Vec3.ZERO, Vec3.X, Vec3.X, spec.extendedAngle(), spec.compressedAngle(), 0.0
      );
      world.addHinge(leverHinge);
      String tire = id + "/tyre";
      world.addSuspension(new SuspensionDefinition(tire, lever, wheel, w.subtract(k), Vec3.ZERO, -0.005, spec.tireTravel()));
      world.setSuspensionSpring(tire, 0.0, spec.tireStiffness(), spec.tireDamping());
      PhysicsWorld.HingeSpring actuator = world.hingeSpring(retract.id());
      actuator.limitTorque(spec.actuatorTorque());
      actuator.release();
      PhysicsWorld.HingeSpring steering = null;
      if (steer != null) {
         steering = world.hingeSpring(steer.id());
         steering.limitTorque(8000.0);
         steering.set(0.0, 150000.0, 4000.0);
      }

      return new LandingGear.Leg(spec, strut, fork, lever, wheel, retract, steer, tire, world.hingeSpring(leverHinge.id()), actuator, steering);
   }

   private void steering(LandingGear.Leg leg, boolean engaged) {
      if (leg.steer != null && !leg.collapsed && leg.steerHeld == engaged) {
         leg.steerHeld = !engaged;
         double travel = leg.spec.maxSteer() + Math.toRadians(3.0);
         double at = this.world.hingeAngle(leg.steer.id());
         if (engaged) {
            this.world.setHingeLimits(leg.steer.id(), -travel, travel);
         } else {
            this.world.setHingeLimits(leg.steer.id(), at, at);
         }
      }
   }

   private static Vec3 local(BodyState s, Vec3 world) {
      return s.rotation().conjugate().rotate(world.subtract(s.position()));
   }

   private static BodyHandle body(
      PhysicsWorld world, AirframeMounts airframe, Quat frame, BodyState carrier, String id, Vec3 origin, List<RigidPart> parts, double friction
   ) {
      Vec3 position = airframe.toWorld(origin);
      BodyDefinition definition = BodyDefinition.assembled(id, parts, position, frame, Vec3.ZERO, Vec3.ZERO, friction, 0.0);
      Vec3 com = position.add(frame.rotate(definition.mass().center()));
      Vec3 velocity = carrier.pointVelocity(com);
      return world.addBody(BodyDefinition.assembled(id, parts, position, frame, velocity, carrier.angularVelocity(), friction, 0.0));
   }

   private static RigidPart beam(String id, Vec3 a, Vec3 b, double half, double mass, Vec3 origin) {
      Vec3 d = b.subtract(a);
      double length = d.length();
      return new RigidPart(id, new ShapeSpec.Box(new Vec3(half, length / 2.0, half)), mass, a.add(b).multiply(0.5).subtract(origin), Frames.alignY(d));
   }

   public List<LandingGear.Leg> legs() {
      return this.legs;
   }

   public List<BodyHandle> bodies() {
      return this.bodies;
   }

   public AirframeMounts airframe() {
      return this.airframe;
   }

   public LandingGear.Phase phase() {
      return this.phase;
   }

   public double progress() {
      return this.progress;
   }

   public boolean downLocked() {
      return this.phase == LandingGear.Phase.DOWN;
   }

   public double tyreLoad(LandingGear.Leg leg) {
      BodyState l = this.world.state(leg.lever);
      BodyState w = this.world.state(leg.wheel);
      double deflection = l.rotation().conjugate().rotate(w.position().subtract(l.position())).y() - (leg.spec.wheel().y() - leg.spec.leverPivot().y());
      return Math.max(0.0, deflection * leg.spec.tireStiffness());
   }

   public boolean groundPrecision() {
      return this.iterations > 0;
   }

   public int solverIterations() {
      return this.iterations;
   }

   public boolean weightOnWheels() {
      for (LandingGear.Leg leg : this.legs) {
         if (leg.spec.side() != 0 && !leg.collapsed && leg.stroke > 0.02) {
            return true;
         }
      }

      return false;
   }

   public void jam(LandingGear.Leg leg) {
      if (!this.closed && !leg.jammed) {
         leg.jammed = true;
         double angle = Math.max(0.0, Math.min(leg.spec.stowedAngle(), this.world.hingeAngle(leg.retract.id())));
         leg.actuator.release();
         this.world.setHingeLimits(leg.retract.id(), angle, angle);
      }
   }

   public void collapse(LandingGear.Leg leg) {
      if (!this.closed && !leg.collapsed) {
         leg.jammed = true;
         leg.collapsed = true;
         if (leg.steering != null) {
            leg.steering.release();
         }

         leg.actuator.release();
         this.world.removeJoint(leg.retract.id());
      }
   }

   public void airDensity(double density) {
      if (density >= 0.0 && Double.isFinite(density)) {
         this.airDensity = density;
      } else {
         throw new IllegalArgumentException("Air density");
      }
   }

   public void controls(Su25Controls controls) {
      this.controls(controls.gearDown(), controls.wheelBrakes(), controls.pedals());
   }

   public void controls(boolean gearDown, double brakes, double pedals) {
      if (brakes >= 0.0 && brakes <= 1.0 && Math.abs(pedals) <= 1.0) {
         this.leverDown = gearDown;
         this.brakeLever = brakes;
         this.pedals = pedals;
      } else {
         throw new IllegalArgumentException("Gear controls");
      }
   }

   public void locked(boolean down) {
      LandingGear.Phase at = down ? LandingGear.Phase.DOWN : LandingGear.Phase.UP;
      if (!this.closed && this.phase != at) {
         this.phase = at;
         this.progress = down ? 0.0 : 1.0;
         this.timer = 0.0;
         this.leverDown = down;

         for (LandingGear.Leg leg : this.legs) {
            if (!leg.jammed) {
               double angle = down ? 0.0 : leg.spec.stowedAngle();
               leg.actuator.release();
               this.world.setHingeLimits(leg.retract.id(), angle, angle);
               this.steering(leg, down);
            }
         }
      }
   }

   public void beforeStep() {
      if (!this.closed) {
         boolean wow = this.weightOnWheels();
         boolean loaded = wow;

         for (LandingGear.Leg leg : this.legs) {
            loaded |= leg.wheelLoad > 0.0;
         }

         this.sinceLoad = loaded ? 0.0 : this.sinceLoad + this.step;
         int wanted = 0;
         if (this.sinceLoad <= 0.5) {
            Vec3 v = this.world.state(this.legs.get(0).strut).linearVelocity();
            double speed = v.length();
            this.resting = this.resting ? speed < 1.5 : speed < 1.0;
            wanted = this.resting ? 160 : 64;
         }

         if (wanted != this.iterations) {
            this.iterations = wanted;

            for (LandingGear.Leg leg : this.legs) {
               if (!leg.collapsed) {
                  this.world.setJointIterations(leg.retract.id(), this.iterations, 0);
               }

               this.world.setJointIterations(leg.spring.id(), this.iterations, 0);
               this.world.setJointIterations(leg.tire, this.iterations, 0);
               if (leg.steer != null) {
                  this.world.setJointIterations(leg.steer.id(), this.iterations, 0);
               }
            }
         }

         switch (this.phase) {
            case DOWN:
               if (!this.leverDown && !wow) {
                  this.phase = LandingGear.Phase.RETRACTING;
                  this.timer = 0.0;

                  for (LandingGear.Leg legxx : this.legs) {
                     if (!legxx.jammed) {
                        this.world.setHingeLimits(legxx.retract.id(), 0.0, legxx.spec.stowedAngle());
                        this.steering(legxx, false);
                     }
                  }
               }
               break;
            case RETRACTING:
               if (this.leverDown) {
                  this.phase = LandingGear.Phase.EXTENDING;
               }
               break;
            case UP:
               if (this.leverDown) {
                  this.phase = LandingGear.Phase.EXTENDING;
                  this.timer = 0.0;

                  for (LandingGear.Leg legx : this.legs) {
                     if (!legx.jammed) {
                        this.world.setHingeLimits(legx.retract.id(), 0.0, legx.spec.stowedAngle());
                     }
                  }
               }
               break;
            case EXTENDING:
               if (!this.leverDown && !wow) {
                  this.phase = LandingGear.Phase.RETRACTING;

                  for (LandingGear.Leg leg : this.legs) {
                     if (!leg.jammed) {
                        this.steering(leg, false);
                     }
                  }
               }
         }

         if (this.phase == LandingGear.Phase.RETRACTING || this.phase == LandingGear.Phase.EXTENDING) {
            this.timer = this.timer + this.step;
            if (this.timer > 0.25) {
               this.progress = Math.max(0.0, Math.min(1.0, this.progress + (this.phase == LandingGear.Phase.RETRACTING ? this.step : -this.step) / 5.0));
            }

            boolean arrived = true;

            for (LandingGear.Leg legxxx : this.legs) {
               if (!legxxx.jammed) {
                  double target = this.progress * legxxx.spec.stowedAngle();
                  legxxx.actuator.set(target, legxxx.spec.actuatorStiffness(), legxxx.spec.actuatorDamping());
                  if (Math.abs(this.world.hingeAngle(legxxx.retract.id()) - target) > Math.toRadians(1.0)) {
                     arrived = false;
                  }

                  if (this.phase == LandingGear.Phase.EXTENDING && this.progress <= 0.0) {
                     this.steering(legxxx, true);
                  }
               }
            }

            if (this.phase == LandingGear.Phase.RETRACTING && this.progress >= 1.0 && arrived) {
               this.phase = LandingGear.Phase.UP;

               for (LandingGear.Leg legxxxx : this.legs) {
                  if (!legxxxx.jammed) {
                     legxxxx.actuator.release();
                     this.world.setHingeLimits(legxxxx.retract.id(), legxxxx.spec.stowedAngle(), legxxxx.spec.stowedAngle());
                  }
               }
            }

            if (this.phase == LandingGear.Phase.EXTENDING && this.progress <= 0.0 && arrived) {
               this.phase = LandingGear.Phase.DOWN;

               for (LandingGear.Leg legxxxxx : this.legs) {
                  if (!legxxxxx.jammed) {
                     legxxxxx.actuator.release();
                     this.world.setHingeLimits(legxxxxx.retract.id(), 0.0, 0.0);
                     this.steering(legxxxxx, true);
                  }
               }
            }
         }

         for (LandingGear.Leg legxxxxxx : this.legs) {
            if (!legxxxxxx.collapsed) {
               legxxxxxx.extension = !legxxxxxx.jammed && this.phase == LandingGear.Phase.DOWN
                  ? 1.0
                  : (
                     !legxxxxxx.jammed && this.phase == LandingGear.Phase.UP
                        ? 0.0
                        : Math.max(0.0, Math.min(1.0, 1.0 - this.world.hingeAngle(legxxxxxx.retract.id()) / legxxxxxx.spec.stowedAngle()))
                  );
            }

            double torque;
            if (legxxxxxx.spec.brakeTorque() > 0.0) {
               double share = this.phase == LandingGear.Phase.RETRACTING || this.phase == LandingGear.Phase.UP
                  ? 1.0
                  : (this.differentialBrakes ? this.brakeLever * Math.max(0.0, Math.min(1.0, 1.0 + legxxxxxx.spec.side() * this.pedals)) : this.brakeLever);
               torque = legxxxxxx.spec.brakeTorque() * share;
            } else {
               torque = this.phase == LandingGear.Phase.DOWN ? 0.0 : 40.0;
            }

            if (legxxxxxx.appliedBrake < 0.0
               || Math.abs(torque - legxxxxxx.appliedBrake) > 0.01 * Math.max(1.0, legxxxxxx.spec.brakeTorque())
               || torque == 0.0 != (legxxxxxx.appliedBrake == 0.0)) {
               this.world.setSuspensionBrake(legxxxxxx.tire, torque);
               legxxxxxx.appliedBrake = torque;
            }

            if (legxxxxxx.steer != null && !legxxxxxx.collapsed) {
               if (this.phase == LandingGear.Phase.DOWN && !this.nwsEngaged) {
                  if (!Double.isNaN(legxxxxxx.steerTarget)) {
                     legxxxxxx.steering.set(0.0, 300.0, 1500.0);
                     legxxxxxx.steerTarget = Double.NaN;
                  }
               } else {
                  double targetx = this.phase == LandingGear.Phase.DOWN ? this.steeringLaw.applyAsDouble(this.pedals) : 0.0;
                  if (legxxxxxx.steerTarget != targetx) {
                     legxxxxxx.steering.set(targetx, 150000.0, 4000.0);
                     legxxxxxx.steerTarget = targetx;
                  }
               }
            }
         }
      }
   }

   @Override
   public void beforeUpdate(PhysicsWorld w, double dt) {
      if (!this.closed) {
         for (int i = 0; i < this.legs.size(); i++) {
            LandingGear.Leg leg = this.legs.get(i);
            GearLegSpec spec = leg.spec;
            OleoStrut oleo = spec.oleo();
            if (!w.sleeping(leg.lever)) {
               double theta = leg.spring.angle();
               double omega = leg.spring.rate();
               double arm = spec.strokePerAngle(theta);
               double extended = spec.extendedAngle();
               leg.loaded = theta - extended > Math.toRadians(0.5);
               double applied = -(leg.k * (leg.rest - theta) - leg.c * omega + leg.extra);
               leg.wheelLoad = leg.loaded ? Math.max(0.0, applied) / (spec.leverLength() * Math.cos(spec.staticLever() - theta)) : 0.0;
               double s = spec.stroke(theta);
               double rate = arm * omega;
               double n = OleoStrut.index(rate);
               double force = oleo.gasForce(s, n);
               double torque = force * arm;
               double stiffness = Math.max(1.0, oleo.gasStiffness(s, n) * arm * arm + force * spec.strokeCurvature(theta));
               double rest = theta - torque / stiffness;
               double extra = 0.0;
               if (rest < extended) {
                  extra = stiffness * (theta - extended) - torque;
                  if (!this.preloadOnGround || !this.tyreFree(w, leg)) {
                     leg.spring.torqueInSlice(extra, dt);
                  }

                  rest = extended;
               }

               double damping = oleo.damping(s, rate, n) * arm * arm;
               leg.spring.set(rest, stiffness, damping);
               leg.k = stiffness;
               leg.rest = rest;
               leg.c = damping;
               leg.extra = extra;
               leg.stroke = s;
               leg.rate = rate;
               leg.gasForce = force;
            }
         }

         for (int ix = 0; ix < this.legs.size(); ix++) {
            LandingGear.Leg leg = this.legs.get(ix);
            if (!w.sleeping(leg.wheel)) {
               BodyState state = w.state(leg.wheel);
               Vec3 v = state.linearVelocity();
               Vec3 c = state.centerOfMass();
               double vx = v.x();
               double vy = v.y();
               double vz = v.z();
               double speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
               double k = this.airspeedScale;
               double drag = 0.5 * this.airDensity * speed * k * k * leg.spec.dragArea() * leg.extension * dt;
               if (drag * speed > 1.0E-9) {
                  w.impulseInSlice(leg.wheel, -drag * vx, -drag * vy, -drag * vz, c.x(), c.y(), c.z());
               }

               if (leg.wheelLoad > 0.0) {
                  Quat q = state.rotation();
                  double qx = q.x();
                  double qy = q.y();
                  double qz = q.z();
                  double qw = q.w();
                  double ax = 1.0 - 2.0 * (qy * qy + qz * qz);
                  double ay = 2.0 * (qx * qy + qz * qw);
                  double az = 2.0 * (qx * qz - qy * qw);
                  double along = vx * ax + vy * ay + vz * az;
                  double up = vx * this.upX + vy * this.upY + vz * this.upZ;
                  double fx = vx - along * ax - up * this.upX;
                  double fy = vy - along * ay - up * this.upY;
                  double fz = vz - along * az - up * this.upZ;
                  double f = Math.sqrt(fx * fx + fy * fy + fz * fz);
                  if (f > 1.0E-6) {
                     double impulse = 0.02 * leg.wheelLoad * Math.tanh(f / 0.3) * dt / f;
                     double r = leg.spec.wheelRadius();
                     w.impulseInSlice(leg.wheel, -impulse * fx, -impulse * fy, -impulse * fz, c.x() - this.upX * r, c.y() - this.upY * r, c.z() - this.upZ * r);
                  }
               }
            }
         }
      }
   }

   public LandingGear steeringLaw(DoubleUnaryOperator law) {
      this.steeringLaw = Objects.requireNonNull(law);
      return this;
   }

   public void nwsEngaged(boolean engaged) {
      this.nwsEngaged = engaged;
   }

   public boolean nwsEngaged() {
      return this.nwsEngaged;
   }

   public LandingGear differentialBrakes(boolean differential) {
      this.differentialBrakes = differential;
      return this;
   }

   public LandingGear preloadOnGround(boolean onGround) {
      this.preloadOnGround = onGround;
      return this;
   }

   private boolean tyreFree(PhysicsWorld w, LandingGear.Leg leg) {
      BodyState l = w.state(leg.lever);
      Vec3 p = w.state(leg.wheel).position();
      double deflection = l.rotation().conjugate().rotate(p.subtract(l.position())).y() - (leg.spec.wheel().y() - leg.spec.leverPivot().y());
      return deflection < 0.002;
   }

   public LandingGear airspeedScale(double scale) {
      if (scale > 0.0 && Double.isFinite(scale)) {
         this.airspeedScale = scale;
         return this;
      } else {
         throw new IllegalArgumentException("Airspeed scale");
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         if (!this.world.faulted()) {
            this.world.removeSliceHook(this);

            for (BodyHandle body : this.bodies) {
               if (this.world.containsBody(body.id())) {
                  this.world.removeBody(body);
               }
            }
         }
      }
   }

   public static final class Leg {
      private final GearLegSpec spec;
      private final BodyHandle strut;
      private final BodyHandle fork;
      private final BodyHandle lever;
      private final BodyHandle wheel;
      private final HingeDefinition retract;
      private final HingeDefinition steer;
      private final String tire;
      private final PhysicsWorld.HingeSpring spring;
      private final PhysicsWorld.HingeSpring actuator;
      private final PhysicsWorld.HingeSpring steering;
      private double stroke;
      private double rate;
      private double gasForce;
      private double wheelLoad;
      private double extension = 1.0;
      private double appliedBrake = -1.0;
      private double steerTarget = 0.0;
      private boolean loaded;
      private boolean steerHeld;
      private double k;
      private double rest;
      private double c;
      private double extra;
      private volatile boolean jammed;
      private volatile boolean collapsed;

      private Leg(
         GearLegSpec spec,
         BodyHandle strut,
         BodyHandle fork,
         BodyHandle lever,
         BodyHandle wheel,
         HingeDefinition retract,
         HingeDefinition steer,
         String tire,
         PhysicsWorld.HingeSpring spring,
         PhysicsWorld.HingeSpring actuator,
         PhysicsWorld.HingeSpring steering
      ) {
         this.spec = spec;
         this.strut = strut;
         this.fork = fork;
         this.lever = lever;
         this.wheel = wheel;
         this.retract = retract;
         this.steer = steer;
         this.tire = tire;
         this.spring = spring;
         this.actuator = actuator;
         this.steering = steering;
      }

      public GearLegSpec spec() {
         return this.spec;
      }

      public BodyHandle strut() {
         return this.strut;
      }

      public BodyHandle fork() {
         return this.fork;
      }

      public BodyHandle lever() {
         return this.lever;
      }

      public BodyHandle wheel() {
         return this.wheel;
      }

      public String retractHinge() {
         return this.retract.id();
      }

      public String leverHinge() {
         return this.spring.id();
      }

      public double stroke() {
         return this.stroke;
      }

      public double strokeRate() {
         return this.rate;
      }

      public double gasForce() {
         return this.gasForce;
      }

      public double wheelLoad() {
         return this.wheelLoad;
      }

      public double extension() {
         return this.extension;
      }

      public boolean jammed() {
         return this.jammed;
      }

      public boolean collapsed() {
         return this.collapsed;
      }
   }

   public static enum Phase {
      DOWN,
      RETRACTING,
      UP,
      EXTENDING;
   }
}
