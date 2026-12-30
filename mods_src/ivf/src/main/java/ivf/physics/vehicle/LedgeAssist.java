package ivf.physics.vehicle;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ShapeProjection;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Mat3;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

public final class LedgeAssist implements AutoCloseable {
   public static final double GENTLE_HEIGHT = 0.6;
   private static final Vec3 DOWN = new Vec3(0.0, -1.0, 0.0);
   private static final int PROBE_INTERVAL = 4;
   private static final int EXPIRY_STEPS = 360;
   private static final double SPEED_CAP = 16.0;
   private static final double CEILING = 0.8;
   private static final double PLATEAU_DEPTH = 0.45;
   private static final double SAMPLE_STEP = 0.5;
   private static final double MAX_HALF_WIDTH = 6.0;
   private static final double SIDE_MARGIN = 0.35;
   private static final double FACE_NORMAL_Y = 0.45;
   private static final double TOP_NORMAL_Y = 0.85;
   private static final double MINIMUM_APPROACH_COS = 0.5;
   public static final double APPROACH_LEANING_COS = 0.35;
   public static final double BAND_UP = 0.8;
   public static final double BAND_UP_LEANING = 0.6;
   private static final double TOUCH = 0.15;
   private static final double TOP_TOLERANCE = 0.004;
   private static final double TOP_MARGIN = 0.012;
   private static final double BRAKING = 10.0;
   private static final double HEADWAY_SHARE = 0.8;
   private static final double HEADWAY_MAX = 2.6;
   private static final double TRACK_HEADWAY_SHARE = 0.6;
   private static final double TRACK_HEADWAY_MAX = 2.0;
   public static final double AGILE_RISE_FACTOR = 3.0;
   public static final double AGILE_HEADWAY_MAX = 3.5;
   private static final double EDGE_CLEARANCE = 0.07;
   private static final double CHAIN_REACH = 6.0;
   private static final double CHAIN_GAP = 0.9;
   private static final double TRAILING_REACH = 2.2;
   private static final double FRONT = 0.5;
   private static final double MIN_RUN = 4.0;
   private static final double MAX_RUN = 16.0;
   private static final double RUN_PER_RISE_SECOND = 1.4;
   private final PhysicsWorld world;
   private final BodyHandle chassis;
   private final Supplier<List<LedgeAssist.Support>> wheels;
   private final List<BodyHandle> owners;
   private final LedgeAssist.Spec spec;
   private PhysicsWorld.GroundProbe probe;
   private final ArrayList<LedgeAssist.Climb> climbs = new ArrayList<>();
   private static final int MAX_CLIMBS = 10;
   private long step;
   private long rejectedUntil;
   private long cooldownUntil;
   private long liftRun;
   private long liftGap;
   private double liftX;
   private double liftZ;
   private double hullFloor = Double.NaN;
   private double hullFloorLow = Double.NaN;
   private int stallSteps;
   private int hopLeft;
   private int hops;
   private double hopX;
   private double hopZ;
   private double stallSign;
   private boolean lastHeld;
   private boolean gradeBlocked;
   private double gradeRun;
   private double gradeRise;
   private double gradeFace;
   private double gradeNext;
   private String lastAbort = "none";
   private static final int STALL_STEPS = 180;
   private static final int HOP_STEPS = 40;
   private static final int HOP_LIFT_STEPS = 10;
   private static final int MAX_HOPS = 3;
   private static final double HOP_RISE = 1.8;
   private static final double HOP_SPEED = 2.0;
   private static final double HOP_PROGRESS = 0.8;
   private long rejectedPlane = Long.MIN_VALUE;
   private double lastIntent;
   private boolean closed;
   private boolean wholeAssembly;
   private double[] cx = new double[8];
   private double[] cy = new double[8];
   private double[] cz = new double[8];
   private double[] cr = new double[8];
   private double water = Double.NaN;
   private static final double FLOAT_DRAUGHT = 0.3;
   private static final int FLOAT_PATIENCE = 300;
   private String lastSeen = "none";
   private double lastSeenValue;
   private String rejectedWhy = "";
   private final WallSlide slide;
   private boolean[] lifted;
   private static final double SLIDE_COS = 0.8;
   private static final double WALL_MARGIN = 0.15;
   private static final double WALL_REACH = 3.6;
   private boolean bandDue;
   private static final boolean HELD_WITHOUT_BAND = !"false".equals(System.getProperty("ivf.restSkip"));
   private static final double WALL_ABOVE_LEDGE = 0.05;
   private static final double WALL_LOOK_MARGIN = 0.5;
   private static final double HULL_BAND_FLOOR = 0.08;
   private boolean bandWalls;
   private boolean depthOpen;
   private int axleStations = -1;
   private static final double AXLE_MATE_ROLL = Math.toRadians(18.0);
   private static final double SHORT_PITCH = Math.toRadians(28.0);
   private double[] wheelGoal;
   private double supportPitch = Double.NaN;
   private double holdYaw = Double.NaN;
   private double lastSteer;
   private static final double HEADING_STIFFNESS = 30.0;
   private static final double HEADING_DAMPING = 9.0;
   private static final double HEADING_LIMIT = 0.12;
   private static final double CARRY_SPEED = 3.0;
   private static final double CARRY_ACCELERATION = 6.0;
   private long momentumProbe = -4L;
   private boolean momentumBlocked;
   private static final double TURN_AWAY_COS = 0.8;
   public static final double ROLL_LIMIT_COS = 0.87;
   public static final double ROLL_LIMIT_LEANING_COS = 0.643;
   private double[] wheelLift;
   private static final double HULL_START = 40.0;
   private static final double HULL_SETTLE = 60.0;
   private static final double HULL_PITCH = 20.0;
   private boolean airborne;
   private static final double AIR_LEVEL = 12.0;
   private static final double AIR_DAMPING = 5.0;
   private static final double AIR_LIMIT = 6.0;
   private static final double BLOW_COS = 0.12;
   private static final double BLOW_SPEED = 3.0;
   private static final double EDGE_SLOP = 0.1;
   private static final double KERB_SHARE = 0.3;
   private double ledgeFloor = Double.NaN;
   private static final double HANGING = 0.3;
   private boolean hanging;

   private double headwayMax() {
      return this.spec.agile() ? 3.5 : (this.wholeAssembly ? 2.0 : 2.6);
   }

   LedgeAssist(PhysicsWorld var1, BodyHandle var2, Supplier<List<WheeledVehicle.Wheel>> var3, Collection<BodyHandle> var4, LedgeAssist.Spec var5) {
      this(var1, var2, var4, var5, contacts(var3));
   }

   private static Supplier<List<LedgeAssist.Support>> contacts(final Supplier<List<WheeledVehicle.Wheel>> var0) {
      return new Supplier<List<LedgeAssist.Support>>() {
         private List<WheeledVehicle.Wheel> previous;
         private List<LedgeAssist.Support> cached;

         public List<LedgeAssist.Support> get() {
            List<WheeledVehicle.Wheel> var1 = var0.get();
            if (var1 != this.previous) {
               this.cached = var1.stream()
                  .map(
                     var0xx -> new LedgeAssist.Support(
                        var0xx.body(), var0xx.definition().hub(), var0xx.definition().radius(), var0xx.definition().width(), var0xx.steering()
                     )
                  )
                  .toList();
               this.previous = var1;
            }

            return this.cached;
         }
      };
   }

   public static LedgeAssist tracked(PhysicsWorld var0, BodyHandle var1, List<LedgeAssist.Support> var2, Collection<BodyHandle> var3, LedgeAssist.Spec var4) {
      List var5 = List.copyOf(var2);
      LedgeAssist var6 = new LedgeAssist(var0, var1, var3, var4, () -> var5);
      var6.wholeAssembly = true;
      return var6;
   }

   private LedgeAssist(PhysicsWorld var1, BodyHandle var2, Collection<BodyHandle> var3, LedgeAssist.Spec var4, Supplier<List<LedgeAssist.Support>> var5) {
      this.world = Objects.requireNonNull(var1);
      this.chassis = Objects.requireNonNull(var2);
      this.wheels = Objects.requireNonNull(var5);
      this.owners = List.copyOf(var3);
      this.spec = Objects.requireNonNull(var4);
      if (this.owners.isEmpty()) {
         throw new IllegalArgumentException("Ledge assist needs the vehicle's bodies");
      } else {
         this.slide = new WallSlide(var1, var2, var4.leaning());
      }
   }

   private PhysicsWorld.GroundProbe probe() {
      if (this.probe == null) {
         this.probe = this.world.groundProbe();
      }

      return this.probe;
   }

   public void afloat(double var1) {
      this.water = var1;
   }

   private boolean floats() {
      return !Double.isNaN(this.water);
   }

   public String debug() {
      StringBuilder var1 = new StringBuilder("climbs=").append(this.climbs.size());

      for (LedgeAssist.Climb var3 : this.climbs) {
         var1.append(
            String.format(
               " [face z=%.2f n=(%.2f,%.2f) top=%.2f run=%.1f lastUse=%d idle=%d]",
               var3.pz,
               var3.nx,
               var3.nz,
               var3.top,
               var3.run,
               this.step - var3.lastUse,
               this.step - var3.idleSince
            )
         );
      }

      var1.append(" lifted=").append(Arrays.toString(this.lifted));
      var1.append(
         String.format(
            " band=[%.2f,%.2f) hop=%d stall=%d held=%s gradeBlocked=%s",
            this.hullFloorLow,
            this.hullFloor,
            this.hopLeft,
            this.stallSteps,
            this.lastHeld,
            this.gradeBlocked
         )
      );
      if (this.gradeBlocked) {
         var1.append(String.format(Locale.ROOT, " grade=%.3f/%.3f faces=%.3f/%.3f", this.gradeRise, this.gradeRun, this.gradeFace, this.gradeNext));
      }

      return var1.append(" abort=")
         .append(this.lastAbort)
         .append(" seen=")
         .append(this.lastSeen)
         .append("rejected".equals(this.lastSeen) ? ":" + this.rejectedWhy : "")
         .append(String.format(Locale.ROOT, "(%.2f)", this.lastSeenValue))
         .toString();
   }

   private void seen(String var1, double var2) {
      this.lastSeen = var1;
      this.lastSeenValue = var2;
   }

   public boolean active() {
      return !this.climbs.isEmpty();
   }

   void rest() {
      if (!this.closed) {
         this.step++;
      }
   }

   public void update(double var1, double var3, boolean var5) {
      if (!this.closed) {
         this.slideAlongWalls(var5 ? 0.0 : var1);
         this.step++;
         boolean var6 = this.lastIntent * var1 < 0.0;
         this.lastIntent = var5 ? 0.0 : var1;
         this.lastSteer = var3;
         if (var6) {
            this.end();
            this.hopLeft = 0;
            this.stallSteps = 0;
            this.stallSign = 0.0;
         }

         if (!this.world.frozen(this.chassis) && !var5) {
            if (!this.climbs.isEmpty()) {
               this.carry();
            }

            if (this.step % 4L == 0L || this.bandDue) {
               this.updateHullFloor();
            }

            this.lastHeld = var5;
            if (this.airborne && !this.wholeAssembly && !this.spec.leaning() && !this.spec.gentle() && !this.floats()) {
               this.levelInAir(this.world.state(this.chassis));
            }

            this.unstick(var1, var5);
            if (this.step % 4L == 0L && this.step >= this.cooldownUntil && !this.world.sleeping(this.chassis) && this.climbs.size() < 10) {
               BodyState var7 = this.world.state(this.chassis);
               if (!(var7.rotation().rotate(Vec3.Y).y() < 0.5)) {
                  Vec3 var8 = direction(var7, var1);
                  if (var8 != null) {
                     if (!var5) {
                        this.detect(var8, horizontalSpeed(var7));
                     }
                  }
               }
            }
         } else {
            this.end();
            this.hopLeft = 0;
            this.stallSteps = 0;
            this.stallSign = 0.0;
            this.lastHeld = var5;
            if (HELD_WITHOUT_BAND && this.world.frozen(this.chassis)) {
               this.bandDue = true;
            } else {
               if (this.step % 4L == 0L || this.bandDue) {
                  this.updateHullFloor();
               }
            }
         }
      }
   }

   public Vec3 wallRub() {
      return this.slide.rub();
   }

   private void slideAlongWalls(double var1) {
      if (this.climbs.isEmpty() && this.hopLeft <= 0 && !Double.isNaN(this.hullFloor) && !this.world.frozen(this.chassis) && !this.world.sleeping(this.chassis)
         )
       {
         double var3 = this.wholeAssembly ? this.spec.maxHeight() : 0.6;
         this.slide.update(var1, this.hullFloorLow - 0.08, var3 + 0.05, this.spec.maxHeight() + 0.05, this.wheels.get(), this.owners);
      } else {
         this.slide.forget();
      }
   }

   public double driveBoost(int var1) {
      if (this.hopLeft > 0) {
         return 0.0;
      } else if (!this.climbs.isEmpty() && this.lifted != null) {
         List var2 = this.wheels.get();
         if (var1 >= var2.size()) {
            return 1.0;
         } else {
            double var3 = ((LedgeAssist.Support)var2.get(var1)).hub().z();

            for (int var5 = 0; var5 < this.lifted.length && var5 < var2.size(); var5++) {
               if (this.lifted[var5] && Math.abs(((LedgeAssist.Support)var2.get(var5)).hub().z() - var3) < 0.3) {
                  return 0.0;
               }
            }

            return 1.0;
         }
      } else {
         return 1.0;
      }
   }

   public Optional<LedgeAssist.Lookahead> lookahead() {
      if (this.closed) {
         return Optional.empty();
      } else {
         BodyState var1 = this.world.state(this.chassis);
         Vec3 var2 = direction(var1, this.lastIntent);
         if (var2 != null && !this.world.frozen(this.chassis)) {
            Vec3 var3 = new Vec3(var2.z(), 0.0, -var2.x());
            Vec3 var4 = var1.centerOfMass();
            double var5 = -1.0E9;
            double var7 = 0.0;
            double var9 = 1.0E9;

            for (LedgeAssist.Support var12 : this.wheels.get()) {
               Vec3 var13 = this.world.state(var12.body()).centerOfMass();
               double var14 = var12.radius();
               var5 = Math.max(var5, (var13.x() - var4.x()) * var2.x() + (var13.z() - var4.z()) * var2.z() + var14);
               var7 = Math.max(var7, Math.abs((var13.x() - var4.x()) * var3.x() + (var13.z() - var4.z()) * var3.z()) + var12.width() / 2.0);
               var9 = Math.min(var9, var13.y() - var14);
            }

            if (var5 < -1.0E8) {
               return Optional.empty();
            } else {
               double var31 = this.reach(horizontalSpeed(var1));
               double var32 = var7 + 2.6;
               double var15 = var4.x() + var2.x() * var5;
               double var17 = var4.z() + var2.z() * var5;
               double var19 = var15 + var2.x() * var31;
               double var21 = var17 + var2.z() * var31;
               double var23 = Math.min(
                  Math.min(var15 - var3.x() * var32, var15 + var3.x() * var32), Math.min(var19 - var3.x() * var32, var19 + var3.x() * var32)
               );
               double var25 = Math.max(
                  Math.max(var15 - var3.x() * var32, var15 + var3.x() * var32), Math.max(var19 - var3.x() * var32, var19 + var3.x() * var32)
               );
               double var27 = Math.min(
                  Math.min(var17 - var3.z() * var32, var17 + var3.z() * var32), Math.min(var21 - var3.z() * var32, var21 + var3.z() * var32)
               );
               double var29 = Math.max(
                  Math.max(var17 - var3.z() * var32, var17 + var3.z() * var32), Math.max(var21 - var3.z() * var32, var21 + var3.z() * var32)
               );
               return Optional.of(
                  new LedgeAssist.Lookahead(
                     new Vec3(var23, var9 - 1.0, var27), new Vec3(var25, var9 + 6.0 * this.spec.maxGrade() + this.spec.maxHeight() + 0.8 + 1.2, var29)
                  )
               );
            }
         } else {
            return Optional.empty();
         }
      }
   }

   private double reach(double var1) {
      return 3.6 + 0.14 * Math.min(var1, 16.0);
   }

   private static double horizontalSpeed(BodyState var0) {
      Vec3 var1 = var0.linearVelocity();
      return Math.sqrt(var1.x() * var1.x() + var1.z() * var1.z());
   }

   private static Vec3 direction(BodyState var0, double var1) {
      Vec3 var3 = var0.linearVelocity();
      double var4 = Math.sqrt(var3.x() * var3.x() + var3.z() * var3.z());
      Vec3 var6 = var0.rotation().rotate(Vec3.Z);
      double var7 = Math.sqrt(var6.x() * var6.x() + var6.z() * var6.z());
      if (var7 < 0.2) {
         return var4 > 1.0 ? new Vec3(var3.x() / var4, 0.0, var3.z() / var4) : null;
      } else {
         Vec3 var9 = var1 == 0.0 ? null : new Vec3((var1 > 0.0 ? 1 : -1) * var6.x() / var7, 0.0, (var1 > 0.0 ? 1 : -1) * var6.z() / var7);
         if (var4 > 1.0) {
            Vec3 var10 = new Vec3(var3.x() / var4, 0.0, var3.z() / var4);
            double var11 = Math.abs((var3.x() * var6.x() + var3.z() * var6.z()) / (var4 * var7));
            boolean var13 = var9 == null || var10.x() * var9.x() + var10.z() * var9.z() > 0.0;
            if (var11 > 0.8 && var13) {
               return var10;
            }
         }

         return var9;
      }
   }

   private void engage(LedgeAssist.Candidate var1, double var2, Vec3 var4) {
      double var5 = this.rise(var2);
      double var7 = var1.top() - var1.ground();
      double var9 = Math.max(4.0, Math.min(16.0, var2 * (var7 / var5) * 1.4 + 3.0));
      double var11 = this.wholeAssembly ? 1.0 : Math.min(1.0, Math.max(0.12, -var4.dot(var1.normal())));
      var9 = Math.max(1.5, var9 * var11);
      double var17 = Math.max(1.5, Math.min(var9, var1.depth() + 0.6));
      LedgeAssist.Climb var15 = new LedgeAssist.Climb(
         var1.point(),
         var1.normal(),
         var1.top(),
         var1.low(),
         var1.high(),
         var1.liftLow(),
         var1.liftHigh(),
         var17,
         this.step,
         this.wholeAssembly ? var1.normal().multiply(-1.0) : var4
      );
      var15.approachSpeed = var2;
      var15.depth = var1.depth();
      var15.wanted = var9;
      var15.open = var1.open();
      var15.dx = var4.x();
      var15.dz = var4.z();
      this.climbs.add(var15);
      if (this.lifted == null || this.lifted.length != this.wheels.get().size()) {
         this.lifted = new boolean[this.wheels.get().size()];
      }

      this.applyGhosts();
   }

   private void unstick(double var1, boolean var3) {
      double var4 = Math.signum(var1);
      if (var4 != 0.0 && !var3 && !this.gradeBlocked && !this.spec.gentle()) {
         if (var1 != 0.0) {
            if (this.stallSign != 0.0 && var4 != this.stallSign) {
               this.stallSteps = 0;
               this.hops = 0;
               this.hopLeft = 0;
            }

            this.stallSign = var4;
         }

         if (this.hopLeft == 0) {
            BodyState var6 = this.world.state(this.chassis);
            boolean var7 = var1 != 0.0
               && !var3
               && !this.world.sleeping(this.chassis)
               && horizontalSpeed(var6) < 0.3
               && var6.rotation().rotate(Vec3.Y).y() > 0.45;
            this.stallSteps = var7 ? this.stallSteps + 1 : 0;
            if (this.stallSteps < 180) {
               return;
            }

            this.stallSteps = 0;
            if (this.wallAhead(var6, var1, this.spec.maxHeight() + 0.15) || !this.wallAhead(var6, var1, this.ledgeFloor()) && !this.bellyObstructed(var6)) {
               return;
            }

            Vec3 var8 = var6.position();
            if (this.hops > 0 && Math.hypot(var8.x() - this.hopX, var8.z() - this.hopZ) > 0.8) {
               this.hops = 0;
            }

            if (this.hops >= 3) {
               return;
            }

            if (this.hops == 0) {
               this.hopX = var8.x();
               this.hopZ = var8.z();
            }

            this.hops++;
            this.hopLeft = 40;
         }

         BodyState var23 = this.world.state(this.chassis);
         if (var23.rotation().rotate(Vec3.Y).y() <= 0.3) {
            this.hopLeft = 0;
         } else {
            List<BodyHandle> var24 = this.movingBodies();
            boolean var25 = this.hopLeft > 30;
            if (var25) {
               for (BodyHandle var10 : var24) {
                  this.raise(var10, 1.8);
               }
            } else {
               for (BodyHandle var28 : var24) {
                  if (this.world.state(var28).linearVelocity().y() > 1.8) {
                     this.raise(var28, 1.8);
                  }
               }
            }

            Vec3 var27 = var23.rotation().rotate(Vec3.Z);
            double var29 = Math.hypot(var27.x(), var27.z());
            if (!var25 && var29 > 0.2) {
               double var12 = var4 * var27.x() / var29;
               double var14 = var4 * var27.z() / var29;
               Vec3 var16 = var23.linearVelocity();
               double var17 = Math.min(6.0 * this.world.config().fixedStep(), 2.0 - (var16.x() * var12 + var16.z() * var14));
               if (var17 > 0.0) {
                  for (BodyHandle var20 : var24) {
                     double var21 = var17 * this.world.aggregateMass(var20).mass();
                     this.world.addImpulse(var20, new Vec3(var12 * var21, 0.0, var14 * var21), this.world.state(var20).centerOfMass());
                  }
               }
            }

            Vec3 var30 = var23.angularVelocity();
            this.world.addAngularImpulse(this.chassis, this.world.aggregateMass(this.chassis).inertia().multiply(var30).multiply(-0.5));
            this.hopLeft--;
         }
      } else {
         this.hops = 0;
         this.hopLeft = 0;
         this.stallSteps = 0;
         this.stallSign = 0.0;
      }
   }

   public boolean obstacleAhead(Vec3 var1, double var2) {
      if (this.closed) {
         return false;
      } else {
         double var4 = Math.hypot(var1.x(), var1.z());
         if (var4 > 0.5 && var2 > 0.0) {
            Vec3 var6 = new Vec3(var1.x() / var4, 0.0, var1.z() / var4);
            List<LedgeAssist.Support> var7 = this.wheels.get();
            double var8 = -Double.MAX_VALUE;

            for (LedgeAssist.Support var11 : var7) {
               Vec3 var12 = this.world.state(var11.body()).centerOfMass();
               var8 = Math.max(var8, var12.x() * var6.x() + var12.z() * var6.z());
            }

            for (LedgeAssist.Support var18 : var7) {
               Vec3 var19 = this.world.state(var18.body()).centerOfMass();
               double var13 = var18.radius();
               if (!(var19.x() * var6.x() + var19.z() * var6.z() < var8 - 0.6)) {
                  PhysicsWorld.GroundHit var15 = this.probe()
                     .castTerrain(new Vec3(var19.x(), var19.y() - var13 + this.spec.maxHeight() + 0.15, var19.z()), var6, var13 + var2);
                  if (var15 != null && !var15.dynamic() && Math.abs(var15.normal().y()) <= 0.45) {
                     return true;
                  }

                  PhysicsWorld.GroundHit var16 = this.probe().cast(var19, var6, var13 + var2, this.owners);
                  if (var16 != null && var16.dynamic()) {
                     return true;
                  }
               }
            }

            return false;
         } else {
            return false;
         }
      }
   }

   private boolean wallAhead(BodyState var1, double var2, double var4) {
      Vec3 var6 = direction(var1, var2);
      if (var6 == null) {
         return false;
      } else {
         List<LedgeAssist.Support> var7 = this.wheels.get();
         double var8 = -Double.MAX_VALUE;

         for (LedgeAssist.Support var11 : var7) {
            Vec3 var12 = this.world.state(var11.body()).centerOfMass();
            var8 = Math.max(var8, var12.x() * var6.x() + var12.z() * var6.z());
         }

         for (LedgeAssist.Support var17 : var7) {
            Vec3 var18 = this.world.state(var17.body()).centerOfMass();
            double var13 = var17.radius();
            if (!(var18.x() * var6.x() + var18.z() * var6.z() < var8 - 0.6)) {
               PhysicsWorld.GroundHit var15 = this.probe().castTerrain(new Vec3(var18.x(), var18.y() - var13 + var4, var18.z()), var6, var13 + 3.6);
               if (var15 != null && !var15.dynamic() && Math.abs(var15.normal().y()) <= 0.45) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private boolean bellyObstructed(BodyState var1) {
      double var2 = Double.POSITIVE_INFINITY;
      double var4 = Double.NEGATIVE_INFINITY;

      for (LedgeAssist.Support var7 : this.wheels.get()) {
         Vec3 var8 = this.world.state(var7.body()).centerOfMass();
         if (!this.probe().insideTerrain(var8)) {
            PhysicsWorld.GroundHit var9 = this.probe().castTerrain(var8, DOWN, var7.radius() + this.spec.maxHeight() + 0.5);
            if (var9 != null && !var9.dynamic() && var9.normal().y() > 0.5) {
               var2 = Math.min(var2, var9.point().y());
               var4 = Math.max(var4, var9.point().y());
            }
         }
      }

      if (!Double.isFinite(var2)) {
         return false;
      } else if (var4 - var2 >= this.spec.minHeight() && var4 - var2 <= this.spec.maxHeight()) {
         return true;
      } else {
         Vec3 var10 = var1.centerOfMass();
         PhysicsWorld.GroundHit var11 = this.probe()
            .castTerrain(new Vec3(var10.x(), var10.y() + this.spec.maxHeight() + 1.0, var10.z()), DOWN, var10.y() + this.spec.maxHeight() + 1.0 - var2 + 0.1);
         return var11 != null
            && !var11.dynamic()
            && var11.normal().y() > 0.5
            && var11.point().y() > var2 + this.spec.minHeight()
            && var11.point().y() <= var2 + this.spec.maxHeight();
      }
   }

   private List<BodyHandle> hullBodies() {
      ArrayList var1 = new ArrayList();

      for (LedgeAssist.Support var3 : this.wheels.get()) {
         var1.add(var3.body());
      }

      ArrayList var4 = new ArrayList<>(this.owners);
      var4.removeAll(var1);
      return var4;
   }

   private void updateHullFloor() {
      this.bandDue = false;
      this.airborne = false;
      double var1 = Double.NaN;
      double var3 = Double.NaN;
      if (!this.world.sleeping(this.chassis)) {
         BodyState var5 = this.world.state(this.chassis);
         if (var5.rotation().rotate(Vec3.Y).y() > (this.spec.leaning() ? 0.6 : 0.8)) {
            int var6 = 0;
            double var7 = Double.MAX_VALUE;
            this.airborne = true;

            for (LedgeAssist.Support var10 : this.wheels.get()) {
               Vec3 var11 = this.world.state(var10.body()).centerOfMass();
               double var12 = var10.radius();
               PhysicsWorld.GroundHit var14 = this.probe().castTerrain(var11, DOWN, var12 + this.spec.maxHeight() + 0.2);
               if (var14 != null && !var14.dynamic() && var14.normal().y() > 0.5) {
                  var6++;
                  var7 = Math.min(var7, var14.point().y());
                  if (var11.y() - var14.point().y() < var12 + 0.1) {
                     this.airborne = false;
                  }
               }
            }

            double var19 = var7;

            for (LedgeAssist.Climb var21 : this.climbs) {
               var19 = Math.max(var19, var21.top);
            }

            if (var6 >= 2) {
               var1 = var7 + 0.08;
               var3 = var19 + this.spec.maxHeight() + 0.1;
            }
         }
      }

      boolean var17 = Double.isNaN(var3)
         ? Double.isNaN(this.hullFloor)
         : !Double.isNaN(this.hullFloor) && Math.abs(var3 - this.hullFloor) < 0.03 && Math.abs(var1 - this.hullFloorLow) < 0.03;
      if (!var17) {
         this.hullFloor = var3;
         this.hullFloorLow = var1;

         try {
            this.world.ghostBand(this.hullBodies(), var1, var3);
         } catch (IllegalStateException | IllegalArgumentException var16) {
            this.hullFloor = Double.NaN;
            this.hullFloorLow = Double.NaN;
         }
      }

      if (!Double.isNaN(this.hullFloor) || this.bandWalls) {
         try {
            if (Double.isNaN(this.hullFloor)) {
               this.world.ghostBandWalls(this.hullBodies(), Double.NaN, 0.0);
               this.bandWalls = false;
               return;
            }

            double var18 = horizontalSpeed(this.world.state(this.chassis)) * 4.0 * this.world.config().fixedStep() + 0.5;
            this.world.ghostBandWalls(this.hullBodies(), this.hullFloor - 0.1 + 0.05, var18);
            this.bandWalls = true;
         } catch (IllegalStateException | IllegalArgumentException var15) {
            this.bandWalls = false;
         }
      }
   }

   private void applyGhosts() {
      if (this.climbs.isEmpty()) {
         try {
            this.world.ghostWallRegions(this.owners, List.of());
         } catch (IllegalStateException | IllegalArgumentException var7) {
         }
      } else {
         ArrayList var1 = new ArrayList();

         for (LedgeAssist.Support var3 : this.wheels.get()) {
            var1.add(var3.body());
         }

         ArrayList var8 = new ArrayList<>(this.owners);
         var8.removeAll(var1);
         ArrayList var9 = new ArrayList();
         ArrayList var4 = new ArrayList();

         for (LedgeAssist.Climb var6 : this.climbs) {
            var9.add(var6.wheelRegion);
            var4.add(var6.hullRegion);
         }

         this.world.ghostWallRegions(var1, var9);
         this.world.ghostWallRegions(var8, var4);
      }
   }

   private void abort(String var1) {
      this.lastAbort = var1;
      this.liftRun = 0L;
      this.liftGap = 0L;
      this.cooldownUntil = this.step + 240L;
      this.end();
   }

   private void end() {
      if (!this.climbs.isEmpty()) {
         this.climbs.clear();
         this.lifted = null;
         this.holdYaw = Double.NaN;
         this.supportPitch = Double.NaN;
         this.liftRun = 0L;
         this.liftGap = 0L;
         this.applyGhosts();
      }
   }

   private double rise(double var1) {
      return this.spec.riseSpeed() * Math.max(1.0, Math.min(this.spec.agile() ? 3.0 : 2.0, var1 / 6.0));
   }

   private void lengthen() {
      boolean var1 = false;

      for (LedgeAssist.Climb var3 : this.climbs) {
         if (var3.open && !(var3.run >= var3.wanted)) {
            double var4 = this.depthBehind(
               new Vec3(var3.px, var3.top, var3.pz),
               new Vec3(var3.nx, 0.0, var3.nz),
               new Vec3(var3.tx, 0.0, var3.tz),
               (var3.low + var3.high) / 2.0,
               var3.top,
               var3.top - 1.0,
               var3.depth,
               new Vec3(var3.dx, 0.0, var3.dz)
            );
            var3.open = this.depthOpen;
            var3.depth = Math.max(var3.depth, var4);
            double var6 = Math.max(1.5, Math.min(var3.wanted, var3.depth + 0.6));
            if (var6 > var3.run + 0.05) {
               var3.run(var6);
               var1 = true;
            }
         }
      }

      if (var1) {
         this.applyGhosts();
      }
   }

   private void carry() {
      if (this.step % 4L == 0L) {
         this.lengthen();
      }

      List var1 = this.wheels.get();
      int var2 = var1.size();
      if (this.lifted == null || this.lifted.length != var2) {
         this.lifted = new boolean[var2];
      }

      Arrays.fill(this.lifted, false);
      BodyState var3 = this.world.state(this.chassis);
      double var4 = horizontalSpeed(var3);
      double var6 = this.rise(var4);
      double var8 = Math.min(var4, 16.0) / this.flightRatio();
      var6 = Math.max(var6, var8 * 1.1);
      double var10 = 0.0;
      LedgeAssist.Climb var12 = null;
      if (this.wheelLift == null || this.wheelLift.length != var2) {
         this.wheelLift = new double[var2];
         this.wheelGoal = new double[var2];
      }

      Arrays.fill(this.wheelLift, 0.0);
      Arrays.fill(this.wheelGoal, Double.NaN);
      ArrayList var13 = null;
      Vec3 var14 = var3.rotation().rotate(Vec3.Z);
      double var15 = Math.hypot(var14.x(), var14.z());

      for (LedgeAssist.Climb var18 : this.climbs) {
         if (var15 > 0.2 && Math.abs((var14.x() * var18.dx + var14.z() * var18.dz) / var15) < 0.8) {
            if (var13 == null) {
               var13 = new ArrayList();
            }

            var13.add(var18);
         } else {
            boolean var19 = false;
            boolean var20 = false;
            boolean var21 = false;
            double var22 = Double.MAX_VALUE;
            double var24 = -Double.MAX_VALUE;

            for (int var26 = 0; var26 < var2; var26++) {
               LedgeAssist.Support var27 = (LedgeAssist.Support)var1.get(var26);
               BodyState var28 = this.world.state(var27.body());
               Vec3 var29 = var28.centerOfMass();
               double var30 = var27.radius();
               double var32 = var18.along(var29.x(), var29.z());
               double var34 = var18.crossing(var29.x(), var29.z());
               double var36 = var29.y() - var30;
               boolean var38 = var34 > var18.liftLow - 0.1 && var34 < var18.liftHigh + 0.1;
               if (var32 < var30 + 1.5 && var32 > -(var30 + var18.run)) {
                  var19 = true;
               }

               var24 = Math.max(var24, var32);
               if (var38) {
                  var22 = Math.min(var22, var32);
                  boolean var39 = var32 > -0.3 * var30;
                  double var40 = var18.top + (var39 ? 0.07 : -0.004);
                  if (var36 < var18.top - 0.004 || var39 && var32 < var30 + 0.15 && var36 < var40) {
                     var20 = true;
                  }

                  double var42 = var32 > 0.0
                     ? Math.min(this.headwayMax(), var4 * Math.max(0.0, var40 + 0.012 - var36) / Math.max(var6, 1.0) * (this.wholeAssembly ? 0.6 : 0.8))
                     : 0.0;
                  if (var32 < var30 + 0.15 + var42 && var32 > -(var30 + var18.run) && var36 < var40) {
                     this.lifted[var26] = true;
                     var21 = true;
                     var20 = true;
                     double var44 = var40;
                     if (var8 > 0.1) {
                        for (LedgeAssist.Climb var47 : this.climbs) {
                           double var48 = var47.along(var29.x(), var29.z());
                           double var50 = var47.crossing(var29.x(), var29.z());
                           if (var48 < var30 + 0.15 + this.headwayMax()
                              && var48 > -(var30 + var47.run)
                              && var50 > var47.liftLow - 0.1
                              && var50 < var47.liftHigh + 0.1) {
                              var44 = Math.max(var44, var47.top + 0.07);
                           }
                        }
                     }

                     double var56 = Math.min(var6, Math.sqrt(20.0 * Math.max(0.0, var44 + 0.012 - var36)));
                     if (var56 > var10) {
                        var10 = var56;
                        var12 = var18;
                     }

                     if (var56 > this.wheelLift[var26]) {
                        this.wheelLift[var26] = var56;
                     }

                     if (!(this.wheelGoal[var26] >= var40)) {
                        this.wheelGoal[var26] = var40;
                     }
                  }
               }
            }

            if (var19) {
               var18.lastUse = this.step;
            }

            if (var21) {
               var18.idleSince = this.step;
            }

            boolean var55 = !var20 && var22 < -0.3 && this.step % 4L == 0L && this.tailBeyond(var18)
               || this.step - var18.lastUse > 360L
               || !var21 && this.step - var18.idleSince > 360L
               || var24 > this.reach(var4) + 6.0;
            if (var55) {
               if (var13 == null) {
                  var13 = new ArrayList();
               }

               var13.add(var18);
            }
         }
      }

      if (var10 > 0.0 && !this.wholeAssembly) {
         this.liftAxleMates(var1, var3, var6);
      }

      if (var10 > 0.0 && var12 != null) {
         if (this.liftRun == 0L || this.liftGap > 3L) {
            this.liftRun = 0L;
            this.liftX = var3.position().x();
            this.liftZ = var3.position().z();
         }

         this.liftRun++;
         this.liftGap = 0L;
         double var53 = Math.hypot(var3.position().x() - this.liftX, var3.position().z() - this.liftZ);
         Vec3 var54 = var3.rotation().rotate(Vec3.Z);
         if (this.liftRun > (this.floats() ? 300 : 90) && var53 < 0.5) {
            this.abort("progress");
            return;
         }

         if (Math.abs(var54.y()) > Math.sin(Math.atan(this.spec.maxGrade()) + Math.toRadians(12.0))) {
            this.abort("pitch");
            return;
         }

         if (var3.rotation().rotate(Vec3.Y).y() / Math.sqrt(Math.max(0.01, 1.0 - var54.y() * var54.y())) < (this.spec.leaning() ? 0.643 : 0.87)) {
            this.abort("roll");
            return;
         }

         this.liftWheels(this.wheelLift);
         if (this.followsSupports()) {
            this.followSupportPitch(var3);
         }
      } else if (this.liftRun > 0L && ++this.liftGap > 3L) {
         this.liftRun = 0L;
      }

      if (var13 != null) {
         this.climbs.removeAll(var13);
         if (this.climbs.isEmpty()) {
            this.lifted = null;
         }

         this.applyGhosts();
      }

      if (!this.climbs.isEmpty() && this.lastIntent != 0.0) {
         this.carryMomentum(var10 > 0.0);
      }

      if (this.climbs.isEmpty()) {
         this.holdYaw = Double.NaN;
      } else {
         this.holdHeading(var3);
      }
   }

   private boolean followsSupports() {
      if (this.wholeAssembly) {
         return true;
      } else {
         if (this.axleStations < 0) {
            int var1 = 0;
            double[] var2 = new double[this.wheels.get().size()];

            for (LedgeAssist.Support var4 : this.wheels.get()) {
               boolean var5 = false;

               for (int var6 = 0; var6 < var1; var6++) {
                  var5 |= Math.abs(var2[var6] - var4.hub().z()) < 0.3;
               }

               if (!var5) {
                  var2[var1++] = var4.hub().z();
               }
            }

            this.axleStations = var1;
         }

         return this.axleStations > 2;
      }
   }

   private void liftAxleMates(List<LedgeAssist.Support> var1, BodyState var2, double var3) {
      double var5 = Math.tan(AXLE_MATE_ROLL);
      double var7 = Math.tan(SHORT_PITCH);

      for (int var9 = 0; var9 < var1.size(); var9++) {
         if (!(this.wheelLift[var9] > 0.0)) {
            Vec3 var10 = ((LedgeAssist.Support)var1.get(var9)).hub();
            double var11 = Double.NaN;

            for (int var13 = 0; var13 < var1.size(); var13++) {
               if (this.wheelLift[var13] > 0.0 && !Double.isNaN(this.wheelGoal[var13])) {
                  double var14 = Math.abs(((LedgeAssist.Support)var1.get(var13)).hub().x() - var10.x());
                  double var16 = Math.abs(((LedgeAssist.Support)var1.get(var13)).hub().z() - var10.z());
                  double var18;
                  if (var16 <= 0.3) {
                     var18 = this.wheelGoal[var13] - var14 * var5;
                  } else {
                     if (!(var14 <= 0.3)) {
                        continue;
                     }

                     var18 = this.wheelGoal[var13] - var16 * var7;
                  }

                  if (!(var11 >= var18)) {
                     var11 = var18;
                  }
               }
            }

            if (!Double.isNaN(var11)) {
               BodyState var20 = this.world.state(((LedgeAssist.Support)var1.get(var9)).body());
               double var21 = var20.centerOfMass().y() - ((LedgeAssist.Support)var1.get(var9)).radius();
               if (!(var21 >= var11)) {
                  this.wheelLift[var9] = Math.min(var3, Math.sqrt(20.0 * Math.max(0.0, var11 + 0.012 - var21)));
                  this.lifted[var9] = true;
               }
            }
         }
      }
   }

   private void followSupportPitch(BodyState var1) {
      Vec3 var2 = var1.rotation().rotate(Vec3.Z);
      double var3 = Math.hypot(var2.x(), var2.z());
      if (!(var3 < 0.2)) {
         Vec3 var5 = new Vec3(var2.x() / var3, 0.0, var2.z() / var3);
         Vec3 var6 = new Vec3(-var5.z(), 0.0, var5.x());
         if (this.step % 4L == 0L || !Double.isFinite(this.supportPitch)) {
            double var7 = var1.position().y() + 2.0;

            for (LedgeAssist.Climb var10 : this.climbs) {
               var7 = Math.max(var7, var10.top + 0.8);
            }

            double var32 = 0.0;
            double var11 = 0.0;
            double var13 = 0.0;
            double var15 = 0.0;
            int var17 = 0;
            List var18 = this.wheels.get();

            for (int var19 = 0; var19 < var18.size(); var19++) {
               LedgeAssist.Support var20 = (LedgeAssist.Support)var18.get(var19);
               Vec3 var21 = this.world.state(var20.body()).position();
               PhysicsWorld.GroundHit var22 = this.probe()
                  .castTerrain(new Vec3(var21.x(), var7, var21.z()), DOWN, var7 - var21.y() + var20.radius() + this.spec.maxHeight() + 1.0);
               if (this.floats() || var22 != null && !var22.dynamic() && !(var22.normal().y() < 0.85)) {
                  double var23 = var22 == null ? -Double.MAX_VALUE : var22.point().y();
                  if (this.floats()) {
                     var23 = Math.max(var23, var21.y() - var20.radius());
                  }

                  if (this.wheelLift[var19] > 0.0) {
                     for (LedgeAssist.Climb var26 : this.climbs) {
                        double var27 = var26.along(var21.x(), var21.z());
                        double var29 = var26.crossing(var21.x(), var21.z());
                        if (var27 < var20.radius() + 0.15 + this.headwayMax()
                           && var27 > -(var20.radius() + var26.run)
                           && var29 > var26.liftLow - 0.1
                           && var29 < var26.liftHigh + 0.1) {
                           var23 = Math.max(var23, var26.top);
                        }
                     }
                  }

                  double var37 = var21.subtract(var1.position()).dot(var5);
                  var32 += var37;
                  var11 += var23;
                  var13 += var37 * var37;
                  var15 += var37 * var23;
                  var17++;
               }
            }

            double var36 = var17 * var13 - var32 * var32;
            if (var17 >= 2 && var36 > 0.1) {
               this.supportPitch = Math.atan((var17 * var15 - var32 * var11) / var36);
            }
         }

         if (Double.isFinite(this.supportPitch)) {
            double var31 = Math.asin(Math.max(-1.0, Math.min(1.0, var2.y()))) - this.supportPitch;
            double var33 = Math.copySign(Math.max(0.0, Math.abs(var31) - Math.toRadians(5.0)), var31);
            double var34 = Math.max(-6.0, Math.min(6.0, -16.0 * var33 - 8.0 * var1.angularVelocity().dot(var6))) * this.world.config().fixedStep();
            Mat3 var35 = this.world.aggregateMass(this.chassis).inertia().rotated(var1.rotation());
            this.world.addAngularImpulse(this.chassis, var35.multiply(var6.multiply(var34)));
         }
      }
   }

   private void holdHeading(BodyState var1) {
      Vec3 var2 = var1.rotation().rotate(Vec3.Z);
      double var3 = Math.atan2(var2.x(), var2.z());
      if (Double.isNaN(this.holdYaw)) {
         this.holdYaw = var3;
      } else {
         double var5 = var1.linearVelocity().x() * var2.x() + var1.linearVelocity().z() * var2.z();
         double var7 = Math.hypot(var2.x(), var2.z());
         if (var7 > 0.2 && Math.abs(this.lastSteer) > 0.01) {
            this.holdYaw = this.holdYaw + var5 / var7 * Math.tan(this.lastSteer) / this.wheelbase() * this.world.config().fixedStep();
         }

         double var9 = var3 - this.holdYaw;

         while (var9 > Math.PI) {
            var9 -= Math.PI * 2;
         }

         while (var9 < -Math.PI) {
            var9 += Math.PI * 2;
         }

         double var11 = var1.angularVelocity().y();
         double var13 = -(30.0 * var9 + 9.0 * var11) * this.world.config().fixedStep();
         var13 = Math.max(-0.12, Math.min(0.12, var13));
         this.world.addAngularImpulse(this.chassis, this.world.aggregateMass(this.chassis).inertia().multiply(new Vec3(0.0, var13, 0.0)));
      }
   }

   private double wheelbase() {
      double var1 = Double.POSITIVE_INFINITY;
      double var3 = Double.NEGATIVE_INFINITY;

      for (LedgeAssist.Support var6 : this.wheels.get()) {
         double var7 = var6.hub().z();
         var1 = Math.min(var1, var7);
         var3 = Math.max(var3, var7);
      }

      return var3 - var1 > 0.5 ? var3 - var1 : 2.5;
   }

   private double flightRatio() {
      int var1 = this.climbs.size();
      if (var1 < 2) {
         return Double.MAX_VALUE;
      } else {
         LedgeAssist.Climb var2 = this.climbs.get(0);
         double[][] var3 = new double[var1][2];
         int var4 = 0;

         for (LedgeAssist.Climb var6 : this.climbs) {
            var3[var4][0] = var6.px * var2.dx + var6.pz * var2.dz;
            var3[var4][1] = var6.top;
            var4++;
         }

         Arrays.sort(var3, Comparator.comparingDouble(var0 -> var0[0]));
         double var12 = Double.MAX_VALUE;

         for (int var7 = 1; var7 < var1; var7++) {
            double var8 = var3[var7][0] - var3[var7 - 1][0];
            double var10 = var3[var7][1] - var3[var7 - 1][1];
            if (var10 > 0.2 && var8 > 0.05) {
               var12 = Math.min(var12, var8 / var10);
            }
         }

         return var12;
      }
   }

   private boolean tailBeyond(LedgeAssist.Climb var1) {
      BodyState var2 = this.world.state(this.chassis);
      ShapeProjection.Range var3 = ShapeProjection.range(this.world.definition(this.chassis), var2, new Vec3(var1.nx, 0.0, var1.nz));
      return var3.maximum() - (var1.px * var1.nx + var1.pz * var1.nz) < -0.15;
   }

   private void carryMomentum(boolean var1) {
      LedgeAssist.Climb var2 = this.climbs.get(0);
      if (this.step - this.momentumProbe >= 4L) {
         this.momentumProbe = this.step;
         this.momentumBlocked = this.obstacleAhead(new Vec3(var2.dx, 0.0, var2.dz), 0.25);
      }

      if (!this.momentumBlocked) {
         BodyState var3 = this.world.state(this.chassis);
         double var4 = Math.max(var2.approachSpeed, var1 ? 3.0 : 0.0);
         double var6 = var3.linearVelocity().x() * var2.dx + var3.linearVelocity().z() * var2.dz;
         double var8 = Math.min(6.0 * this.world.config().fixedStep(), var4 - var6);
         if (!(var8 <= 0.0)) {
            for (BodyHandle var11 : this.movingBodies()) {
               double var12 = var8 * this.world.aggregateMass(var11).mass();
               this.world.addImpulse(var11, new Vec3(var2.dx * var12, 0.0, var2.dz * var12), this.world.state(var11).centerOfMass());
            }
         }
      }
   }

   private void liftWheels(double[] var1) {
      List var2 = this.wheels.get();
      double var3 = 0.0;

      for (int var5 = 0; var5 < var2.size(); var5++) {
         LedgeAssist.Support var6 = (LedgeAssist.Support)var2.get(var5);
         if (!(var1[var5] <= 0.0)) {
            var3 += var1[var5];
            this.raise(var6.body(), var1[var5]);
            if (var6.steering() != null) {
               this.raise(var6.steering().carriage(), var1[var5]);
               this.raise(var6.steering().knuckle(), var1[var5]);
            }
         }
      }

      BodyState var24 = this.world.state(this.chassis);
      double var25 = var3 / var2.size();
      double var8 = this.world.config().fixedStep();
      double var10 = var24.linearVelocity().y();
      if (this.wholeAssembly) {
         if (var10 < var25) {
            this.raise(this.chassis, var25);
         }
      } else {
         if (var10 < var25) {
            this.raise(this.chassis, Math.min(var25, var10 + 40.0 * var8));
         } else if (var10 > var25) {
            this.raise(this.chassis, Math.max(var25, var10 - 60.0 * var8));
         }

         if (!this.followsSupports()) {
            Vec3 var12 = var24.rotation().rotate(Vec3.Z);
            double var13 = Math.hypot(var12.x(), var12.z());
            if (!(var13 < 0.2)) {
               double var15 = 0.0;
               double var17 = 0.0;
               double var19 = 0.0;

               for (LedgeAssist.Support var22 : (List<LedgeAssist.Support>)var2) {
                  var15 += var22.hub().z() / var2.size();
               }

               for (int var26 = 0; var26 < var2.size(); var26++) {
                  double var28 = ((LedgeAssist.Support)var2.get(var26)).hub().z() - var15;
                  var17 += var28 * var28;
                  var19 += var28 * var1[var26];
               }

               if (!(var17 < 0.1)) {
                  Vec3 var27 = new Vec3(-var12.z() / var13, 0.0, var12.x() / var13);
                  double var29 = Math.max(-20.0 * var8, Math.min(20.0 * var8, var19 / var17 - var24.angularVelocity().dot(var27)));
                  this.world
                     .addAngularImpulse(
                        this.chassis, this.world.aggregateMass(this.chassis).inertia().rotated(var24.rotation()).multiply(var27.multiply(var29))
                     );
               }
            }
         }
      }
   }

   private void levelInAir(BodyState var1) {
      double var2 = this.world.config().fixedStep();
      Vec3 var4 = var1.rotation().rotate(Vec3.Z);
      double var5 = Math.hypot(var4.x(), var4.z());
      if (!(var5 < 0.2)) {
         Vec3 var7 = new Vec3(-var4.z() / var5, 0.0, var4.x() / var5);
         double var8 = Math.atan2(var4.y(), var5);
         double var10 = -(12.0 * var8 + 5.0 * var1.angularVelocity().dot(var7)) * var2;
         var10 = Math.max(-6.0 * var2, Math.min(6.0 * var2, var10));
         this.world.addAngularImpulse(this.chassis, this.world.aggregateMass(this.chassis).inertia().rotated(var1.rotation()).multiply(var7.multiply(var10)));
      }
   }

   private List<BodyHandle> movingBodies() {
      if (this.wholeAssembly) {
         return this.owners.stream().filter(var1x -> !this.world.welded(var1x)).toList();
      } else {
         LinkedHashSet<BodyHandle> var1 = new LinkedHashSet<>();
         var1.add(this.chassis);

         for (LedgeAssist.Support var3 : this.wheels.get()) {
            var1.add(var3.body());
            if (var3.steering() != null) {
               var1.add(var3.steering().carriage());
               var1.add(var3.steering().knuckle());
            }
         }

         return var1.stream().filter(var1x -> !this.world.welded(var1x)).toList();
      }
   }

   private void raise(BodyHandle var1, double var2) {
      BodyState var4 = this.world.state(var1);
      double var5 = var2 - var4.linearVelocity().y();
      if (var5 != 0.0) {
         this.world.addImpulse(var1, new Vec3(0.0, var5 * this.world.aggregateMass(var1).mass(), 0.0), var4.centerOfMass());
      }
   }

   private double effectiveMass(BodyState var1, Vec3 var2) {
      MassProperties var3 = this.world.aggregateMass(this.chassis);
      Vec3 var4 = var2.subtract(var1.centerOfMass());
      Vec3 var5 = new Vec3(-var4.z(), 0.0, var4.x());
      Mat3 var6 = var3.inertia().inverse().rotated(var1.rotation());
      double var7 = var5.dot(var6.multiply(var5));
      return 1.0 / (1.0 / var3.mass() + var7);
   }

   private void detect(Vec3 var1, double var2) {
      List var4 = this.wheels.get();
      int var5 = var4.size();
      if (var5 != 0) {
         this.ledgeFloor = this.ledgeFloor();
         if (this.cx.length < var5) {
            this.cx = new double[var5];
            this.cy = new double[var5];
            this.cz = new double[var5];
            this.cr = new double[var5];
         }

         double var6 = -Double.MAX_VALUE;

         for (int var8 = 0; var8 < var5; var8++) {
            Vec3 var9 = this.world.state(((LedgeAssist.Support)var4.get(var8)).body()).centerOfMass();
            this.cx[var8] = var9.x();
            this.cy[var8] = var9.y();
            this.cz[var8] = var9.z();
            this.cr[var8] = ((LedgeAssist.Support)var4.get(var8)).radius();
            var6 = Math.max(var6, this.cx[var8] * var1.x() + this.cz[var8] * var1.z());
         }

         double var46 = this.reach(var2);
         this.seen("none", 0.0);
         double var10 = Double.MAX_VALUE;
         PhysicsWorld.GroundHit var12 = null;
         double var13 = Double.NaN;

         for (int var15 = 0; var15 < var5; var15++) {
            boolean var16 = this.cx[var15] * var1.x() + this.cz[var15] * var1.z() >= var6 - 0.6;
            Vec3 var17 = new Vec3(
               this.cx[var15] + var1.x() * this.cr[var15], this.cy[var15] - this.cr[var15] + 0.08, this.cz[var15] + var1.z() * this.cr[var15]
            );
            PhysicsWorld.GroundHit var18 = this.probe().castTerrain(var17, var1, var16 ? var46 : Math.min(var46, 2.2));
            if (!this.wholeAssembly
               && var18 != null
               && (var18.dynamic() || Math.abs(var18.normal().y()) > 0.45 || !this.exposed(var18) || this.covered(var18) || !this.meets(var18, var1))) {
               var18 = null;
            }

            if (var16 || this.wholeAssembly) {
               double var19 = ((LedgeAssist.Support)var4.get(var15)).width() / 2.0 + (this.wholeAssembly ? -0.03 : 0.02);

               for (byte var21 = -1; var21 <= 1; var21 += 2) {
                  PhysicsWorld.GroundHit var22 = this.probe()
                     .castTerrain(
                        new Vec3(var17.x() + var21 * var19 * var1.z(), var17.y(), var17.z() - var21 * var19 * var1.x()),
                        var1,
                        var16 ? var46 : Math.min(var46, 2.2)
                     );
                  if (var22 != null
                     && !var22.dynamic()
                     && Math.abs(var22.normal().y()) <= 0.45
                     && this.exposed(var22)
                     && (var18 == null || var22.distance() < var18.distance() - 0.05)
                     && (this.wholeAssembly || !this.covered(var22) && this.meets(var22, var1))) {
                     var18 = var22;
                  }
               }
            }

            if (var18 != null
               && !var18.dynamic()
               && Math.abs(var18.normal().y()) <= 0.45
               && this.exposed(var18)
               && var18.distance() < var10
               && !this.covered(var18)
               && this.meets(var18, var1)) {
               var10 = var18.distance();
               var12 = var18;
               var13 = Double.NaN;
            }

            if (var16) {
               for (LedgeAssist.Climb var20 : this.climbs) {
                  PhysicsWorld.GroundHit var53 = this.probe().castTerrain(new Vec3(var17.x(), var20.top + this.spec.minHeight(), var17.z()), var1, var46);
                  if (var53 != null
                     && !var53.dynamic()
                     && !(Math.abs(var53.normal().y()) > 0.45)
                     && this.exposed(var53)
                     && !(var53.distance() >= var10)
                     && !(var53.distance() > 6.0)
                     && !this.covered(var53)
                     && !this.tooClose(var53)
                     && this.meets(var53, var1)) {
                     var10 = var53.distance();
                     var12 = var53;
                     var13 = var20.top;
                  }
               }
            }
         }

         BodyState var47 = this.world.state(this.chassis);
         Vec3 var48 = var47.centerOfMass();
         double var49 = Double.MAX_VALUE;

         for (int var51 = 0; var51 < var5; var51++) {
            if (this.cx[var51] * var1.x() + this.cz[var51] * var1.z() >= var6 - 0.6) {
               var49 = Math.min(var49, this.cy[var51] - this.cr[var51]);
            }
         }

         double var52 = var6 - var48.dot(var1);
         PhysicsWorld.GroundHit var54 = this.probe()
            .castTerrain(new Vec3(var48.x() + var1.x() * var52, var49 + 0.08, var48.z() + var1.z() * var52), var1, var46);
         if (var54 != null
            && !var54.dynamic()
            && Math.abs(var54.normal().y()) <= 0.45
            && this.exposed(var54)
            && var54.distance() < var10
            && !this.covered(var54)
            && this.meets(var54, var1)) {
            var12 = var54;
            var13 = Double.NaN;
         }

         if (var12 == null) {
            this.gradeBlocked = false;
         } else {
            double var55 = Math.hypot(var12.normal().x(), var12.normal().z());
            Vec3 var24 = new Vec3(var12.normal().x() / var55, 0.0, var12.normal().z() / var55);
            double var25 = -(var1.x() * var24.x() + var1.z() * var24.z());
            Vec3 var27 = var12.point();
            long var28 = plane(var27, var24);
            this.seen("measure", var12.distance());

            LedgeAssist.Candidate var30;
            try {
               var30 = this.measure(var27, var24, var1, var25, var5, var6, var13);
            } catch (IllegalArgumentException var45) {
               var30 = null;
            }

            if (var30 == null) {
               if (!"airborne".equals(this.lastSeen) && !"inside".equals(this.lastSeen)) {
                  this.rejectedPlane = var28;
                  this.rejectedUntil = this.step + 45L;
                  this.rejectedWhy = this.lastSeen;
               }
            } else {
               this.seen("ledge", var30.top() - var30.ground());
               Vec3 var31 = var30.point().subtract(var30.normal().multiply(0.3));
               PhysicsWorld.GroundHit var32 = this.probe().castTerrain(new Vec3(var31.x(), var30.top() + this.spec.minHeight(), var31.z()), var1, 6.0);
               this.gradeBlocked = false;
               if (var32 != null
                  && !var32.dynamic()
                  && Math.abs(var32.normal().y()) <= 0.45
                  && var32.normal().dot(var30.normal()) > 0.9
                  && !this.probe().insideTerrain(var32.point().add(var30.normal().multiply(0.03)))) {
                  double var33 = this.surfaceBelow(var32.point().x() - var30.normal().x() * 0.3, var32.point().z() - var30.normal().z() * 0.3, var30.top());
                  double var35 = var32.point().subtract(var30.point()).dot(var1);
                  double var37 = var33 - var30.top();
                  this.gradeRun = var35;
                  this.gradeRise = var37;
                  this.gradeFace = var30.point().z();
                  this.gradeNext = var32.point().z();
                  this.gradeBlocked = Double.isFinite(var33) && var37 > 0.2 && var35 > 0.05 && var37 / var35 > this.spec.maxGrade() + 0.02;
                  if (this.gradeBlocked && var33 - var30.ground() <= this.spec.maxHeight() && !this.steepBeyond(var32, var30.normal(), var33, var1)) {
                     this.gradeBlocked = false;
                     Vec3 var39 = var30.normal();
                     Vec3 var40 = new Vec3(var39.z(), 0.0, -var39.x());
                     double var41 = var30.point().subtract(var32.point()).dot(var39);
                     double var43 = this.depthBehind(
                        var30.point(), var39, var40, (var30.low() + var30.high()) / 2.0, var33, var30.ground(), Math.max(0.0, var41), var1
                     );
                     var30 = new LedgeAssist.Candidate(
                        var30.point(), var39, var30.ground(), var33, var30.low(), var30.high(), var30.liftLow(), var30.liftHigh(), var43, this.depthOpen
                     );
                  }
               }

               if (this.gradeBlocked) {
                  this.seen("grade", this.gradeRise / Math.max(1.0E-9, this.gradeRun));
                  this.end();
                  this.hopLeft = 0;
                  this.stallSteps = 0;
               } else {
                  this.engage(var30, var2, var1);
               }
            }
         }
      }
   }

   private boolean meets(PhysicsWorld.GroundHit var1, Vec3 var2) {
      double var3 = Math.hypot(var1.normal().x(), var1.normal().z());
      if (var3 < 0.5) {
         this.seen("flat", var3);
         return false;
      } else {
         double var5 = var1.normal().x() / var3;
         double var7 = var1.normal().z() / var3;
         double var9 = -(var2.x() * var5 + var2.z() * var7);
         if (!(var9 < (this.spec.leaning() ? 0.35 : 0.5))
            || !this.wholeAssembly && !(var9 < 0.12) && !(var9 * horizontalSpeed(this.world.state(this.chassis)) < 3.0)) {
            if (this.step < this.rejectedUntil && plane(var1.point(), new Vec3(var5, 0.0, var7)) == this.rejectedPlane) {
               this.seen("rejected", var1.distance());
               return false;
            } else {
               return true;
            }
         } else {
            this.seen("grazing", var9);
            return false;
         }
      }
   }

   private static long plane(Vec3 var0, Vec3 var1) {
      return Math.round((var0.x() * var1.x() + var0.z() * var1.z()) * 4.0) * 131L + Math.round(var1.x() * 2.0) * 17L + Math.round(var1.z() * 2.0);
   }

   private double depthBehind(Vec3 var1, Vec3 var2, Vec3 var3, double var4, double var6, double var8, double var10, Vec3 var12) {
      double var13 = this.depthBehind(var1, var2, var3, var4, var6, var8, var10);
      double var15 = -var12.dot(var2);
      if (!(var15 > 0.95) && !(var15 < 0.12)) {
         boolean var17 = this.depthOpen;
         double var18 = var15 * this.depthBehind(var1, var12.multiply(-1.0), var3, var4, var6, var8, var10 / var15);
         this.depthOpen |= var17;
         return Math.max(var13, var18);
      } else {
         return var13;
      }
   }

   private double depthBehind(Vec3 var1, Vec3 var2, Vec3 var3, double var4, double var6, double var8, double var10) {
      double var12 = var10;
      this.depthOpen = false;

      for (int var14 = 0; var14 < 32; var14++) {
         double var15 = var10 + var14 * 0.5 + 0.25;
         double var17 = var1.x() - var2.x() * var15 + var3.x() * var4;
         double var19 = var1.z() - var2.z() * var15 + var3.z() * var4;
         double var21 = this.surfaceBelow(var17, var19, var8);
         if (Double.isNaN(var21) || Math.abs(var21 - var6) > 0.25) {
            this.depthOpen = Double.isNaN(var21);
            break;
         }

         var12 = var10 + (var14 + 1) * 0.5;
      }

      return var12;
   }

   private boolean steepBeyond(PhysicsWorld.GroundHit var1, Vec3 var2, double var3, Vec3 var5) {
      Vec3 var6 = var1.point().subtract(var2.multiply(0.3));
      PhysicsWorld.GroundHit var7 = this.probe().castTerrain(new Vec3(var6.x(), var3 + this.spec.minHeight(), var6.z()), var5, 6.0);
      if (var7 != null
         && !var7.dynamic()
         && !(Math.abs(var7.normal().y()) > 0.45)
         && !(var7.normal().dot(var2) <= 0.9)
         && !this.probe().insideTerrain(var7.point().add(var2.multiply(0.03)))) {
         double var8 = this.surfaceBelow(var7.point().x() - var2.x() * 0.3, var7.point().z() - var2.z() * 0.3, var3);
         double var10 = var7.point().subtract(var1.point()).dot(var5);
         double var12 = var8 - var3;
         return Double.isFinite(var8) && var12 > 0.2 && var10 > 0.05 && var12 / var10 > this.spec.maxGrade() + 0.02;
      } else {
         return false;
      }
   }

   private double ledgeFloor() {
      double var1 = Double.MAX_VALUE;

      for (LedgeAssist.Support var4 : this.wheels.get()) {
         var1 = Math.min(var1, var4.radius());
      }

      return Math.min(this.spec.minHeight(), Math.max(0.1, 0.3 * var1));
   }

   private boolean tooClose(PhysicsWorld.GroundHit var1) {
      double var2 = Math.hypot(var1.normal().x(), var1.normal().z());
      if (var2 < 0.5) {
         return false;
      } else {
         double var4 = var1.normal().x() / var2;
         double var6 = var1.normal().z() / var2;

         for (LedgeAssist.Climb var9 : this.climbs) {
            if (var9.nx * var4 + var9.nz * var6 > 0.9 && Math.abs(var9.along(var1.point().x(), var1.point().z())) < 0.9 && across(var9, var1.point())) {
               return true;
            }
         }

         return false;
      }
   }

   private boolean exposed(PhysicsWorld.GroundHit var1) {
      return !this.probe().insideTerrain(var1.point().add(var1.normal().multiply(0.03)));
   }

   private static boolean across(LedgeAssist.Climb var0, Vec3 var1) {
      double var2 = var0.across(var1.x(), var1.z());
      return var2 >= var0.low - 0.35 && var2 <= var0.high + 0.35;
   }

   private boolean covered(PhysicsWorld.GroundHit var1) {
      double var2 = Math.hypot(var1.normal().x(), var1.normal().z());
      if (var2 < 0.5) {
         return false;
      } else {
         double var4 = var1.normal().x() / var2;
         double var6 = var1.normal().z() / var2;

         for (LedgeAssist.Climb var9 : this.climbs) {
            if (var9.nx * var4 + var9.nz * var6 > 0.9 && Math.abs(var9.along(var1.point().x(), var1.point().z())) < 0.45 && across(var9, var1.point())) {
               return true;
            }
         }

         return false;
      }
   }

   private double surfaceBelow(double var1, double var3, double var5) {
      double var7 = var5 + this.spec.maxHeight() + 0.8;
      PhysicsWorld.GroundHit var9 = this.probe().castTerrain(new Vec3(var1, var7, var3), DOWN, var7 - (var5 - 0.6));
      if (var9 != null && !var9.dynamic() && !(var9.normal().y() < 0.85)) {
         return this.probe().insideTerrain(new Vec3(var1, var9.point().y() + 0.03, var3)) ? Double.NaN : var9.point().y();
      } else {
         return Double.NaN;
      }
   }

   private boolean ledgeAt(Vec3 var1, Vec3 var2, Vec3 var3, double var4, double var6, double var8) {
      double var10 = var1.x() + var3.x() * var4;
      double var12 = var1.z() + var3.z() * var4;
      double var14 = this.surfaceBelow(var10 - var2.x() * 0.3, var12 - var2.z() * 0.3, var6);
      if (!Double.isNaN(var14) && !(Math.abs(var14 - var8) > 0.1)) {
         double var16 = this.surfaceBelow(var10 + var2.x() * 0.7, var12 + var2.z() * 0.7, var6);
         return !this.floats() && !this.hanging || !Double.isNaN(var16) && !(var16 <= var6) ? !Double.isNaN(var16) && Math.abs(var16 - var6) <= 0.25 : true;
      } else {
         return false;
      }
   }

   private double floorBefore(Vec3 var1, Vec3 var2) {
      PhysicsWorld.GroundHit var3 = this.probe()
         .castTerrain(new Vec3(var1.x() + var2.x() * 0.35, var1.y() + 0.05, var1.z() + var2.z() * 0.35), DOWN, this.spec.maxHeight());
      return var3 != null && !var3.dynamic() && !(var3.normal().y() < 0.85) ? var3.point().y() : Double.NaN;
   }

   private LedgeAssist.Candidate measure(Vec3 var1, Vec3 var2, Vec3 var3, double var4, int var6, double var7, double var9) {
      Vec3 var11 = new Vec3(var2.z(), 0.0, -var2.x());
      int var12 = -1;
      double var13 = Double.MAX_VALUE;

      for (int var15 = 0; var15 < var6; var15++) {
         double var16 = (this.cx[var15] - var1.x()) * var2.x() + (this.cz[var15] - var1.z()) * var2.z();
         if (var16 < var13) {
            var13 = var16;
            var12 = var15;
         }
      }

      if (var12 < 0) {
         return null;
      } else {
         this.hanging = false;
         double var42;
         if (Double.isNaN(var9) && this.floats()) {
            var42 = this.water - 0.3;
         } else if (Double.isNaN(var9)) {
            boolean var17 = this.probe().insideTerrain(new Vec3(this.cx[var12], this.cy[var12], this.cz[var12]));
            PhysicsWorld.GroundHit var18 = this.probe().castTerrain(new Vec3(this.cx[var12], this.cy[var12], this.cz[var12]), DOWN, this.cr[var12] + 0.9);
            if (var17 || var18 == null || var18.dynamic() || this.climbs.isEmpty() && this.cy[var12] - var18.point().y() > this.cr[var12] + 0.3) {
               var42 = this.wholeAssembly && Double.isNaN(this.hullFloor) ? Double.NaN : this.floorBefore(var1, var2);
               if (Double.isNaN(var42)) {
                  this.seen(var17 ? "inside" : "airborne", var18 == null ? -1.0 : this.cy[var12] - var18.point().y());
                  return null;
               }
            } else {
               var42 = var18.point().y();
               double var19 = this.cy[var12] - this.cr[var12];
               if (!this.wholeAssembly && !Double.isNaN(this.hullFloor) && var19 - var42 > 0.3) {
                  var42 = var19;
                  this.hanging = true;
               }
            }
         } else {
            var42 = var9;
         }

         double var43 = this.surfaceBelow(var1.x() - var2.x() * 0.3, var1.z() - var2.z() * 0.3, var42);
         if (Double.isNaN(var43)) {
            this.seen("no-top", 0.0);
            return null;
         } else {
            if (var43 - var42 < this.ledgeFloor) {
               double var44 = var1.x() + var2.x() * 0.7;
               double var21 = var1.z() + var2.z() * 0.7;
               PhysicsWorld.GroundHit var23 = this.probe().castTerrain(new Vec3(var44, var43 + 0.8, var21), DOWN, this.spec.maxHeight() + 0.9);
               if (var23 != null && !var23.dynamic() && var23.normal().y() > 0.85) {
                  var42 = Math.min(var42, var23.point().y());
               }
            }

            double var45 = var43 - var42;
            if (!(var45 < this.ledgeFloor) && !(var45 > this.spec.maxHeight())) {
               double var46 = this.surfaceBelow(var1.x() - var2.x() * 0.45, var1.z() - var2.z() * 0.45, var42);
               if (!Double.isNaN(var46) && !(var46 < var43 - 0.2)) {
                  double var47 = 0.0;
                  double var25 = 0.0;

                  for (byte var27 = 1; var27 >= -1; var27 -= 2) {
                     double var28 = 0.0;
                     boolean var30 = false;

                     for (int var31 = 1; var31 <= 12; var31++) {
                        double var32 = var27 * var31 * 0.5;
                        if (!this.ledgeAt(var1, var2, var11, var32, var42, var43)) {
                           var30 = true;
                           break;
                        }

                        var28 = var32;
                     }

                     if (var30) {
                        double var52 = var28;
                        double var33 = var28 + var27 * 0.5;

                        for (int var35 = 0; var35 < 3; var35++) {
                           double var36 = (var52 + var33) / 2.0;
                           if (this.ledgeAt(var1, var2, var11, var36, var42, var43)) {
                              var52 = var36;
                           } else {
                              var33 = var36;
                           }
                        }

                        var28 = (var52 + var33) / 2.0;
                     }

                     if (var27 > 0) {
                        var25 = var28 + 0.1;
                     } else {
                        var47 = var28 - 0.1;
                     }
                  }

                  List var48 = this.wheels.get();
                  double var49 = 0.0;

                  for (int var50 = 0; var50 < var6 && var50 < var48.size(); var50++) {
                     var49 = Math.max(var49, ((LedgeAssist.Support)var48.get(var50)).width() / 2.0);
                  }

                  boolean var51 = false;
                  double var53 = Double.MAX_VALUE;
                  double var54 = -Double.MAX_VALUE;

                  for (int var55 = 0; var55 < var6; var55++) {
                     double var57 = (this.cx[var55] - var1.x()) * var2.x() + (this.cz[var55] - var1.z()) * var2.z();
                     if (!(var57 < -0.3)) {
                        double var38 = var57 / var4;
                        double var40 = (this.cx[var55] + var3.x() * var38 - var1.x()) * var11.x() + (this.cz[var55] + var3.z() * var38 - var1.z()) * var11.z();
                        var53 = Math.min(var53, var40);
                        var54 = Math.max(var54, var40);
                        if (var40 > var47 - var49 && var40 < var25 + var49) {
                           var51 = true;
                        }
                     }
                  }

                  double var56 = var47 - var49;
                  double var37 = var25 + var49;
                  if (!var51) {
                     if (this.wholeAssembly || var53 > var54 || var25 < var53 || var47 > var54) {
                        this.seen("no-wheel", 0.0);
                        return null;
                     }

                     var56 = Math.min(var47, var53 - 0.3);
                     var37 = Math.max(var25, var54 + 0.3);
                  }

                  double var39 = this.depthBehind(var1, var2, var11, (var47 + var25) / 2.0, var43, var42, 0.0, var3);
                  return new LedgeAssist.Candidate(new Vec3(var1.x(), var42, var1.z()), var2, var42, var43, var47, var25, var56, var37, var39, this.depthOpen);
               } else {
                  this.seen("thin", var46);
                  return null;
               }
            } else {
               this.seen("height", var45);
               return null;
            }
         }
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.end();
         if (!Double.isNaN(this.hullFloor) || this.bandWalls) {
            try {
               this.world.ghostBand(this.hullBodies(), Double.NaN, Double.NaN);
               this.world.ghostBandWalls(this.hullBodies(), Double.NaN, 0.0);
            } catch (IllegalStateException | IllegalArgumentException var2) {
            }

            this.hullFloor = Double.NaN;
            this.hullFloorLow = Double.NaN;
            this.bandWalls = false;
         }

         this.closed = true;
         if (this.probe != null) {
            this.probe.close();
         }
      }
   }

   private record Candidate(
      Vec3 point, Vec3 normal, double ground, double top, double low, double high, double liftLow, double liftHigh, double depth, boolean open
   ) {
   }

   private static final class Climb {
      final double px;
      final double pz;
      final double nx;
      final double nz;
      final double tx;
      final double tz;
      final double top;
      final double low;
      final double high;
      final double liftLow;
      final double liftHigh;
      double run;
      double dx;
      double dz;
      double approachSpeed;
      PhysicsWorld.GhostRegion hullRegion;
      PhysicsWorld.GhostRegion wheelRegion;
      long lastUse;
      long idleSince;
      double depth;
      double wanted;
      boolean open;
      final double slant;
      static final double MAX_ASIDE = 12.0;

      Climb(Vec3 var1, Vec3 var2, double var3, double var5, double var7, double var9, double var11, double var13, long var15, Vec3 var17) {
         double var18 = -(var17.x() * var2.x() + var17.z() * var2.z());
         this.slant = var18 > 0.05 ? (var17.x() * var2.z() - var17.z() * var2.x()) / var18 : 0.0;
         this.px = var1.x();
         this.pz = var1.z();
         this.nx = var2.x();
         this.nz = var2.z();
         this.tx = var2.z();
         this.tz = -var2.x();
         this.top = var3;
         this.low = var5;
         this.high = var7;
         this.liftLow = var9;
         this.liftHigh = var11;
         this.run = var13;
         this.lastUse = var15;
         this.idleSince = var15;
         this.run(var13);
      }

      void run(double var1) {
         this.run = var1;
         double var3 = Math.max(-12.0, Math.min(12.0, this.run * this.slant));
         this.hullRegion = new PhysicsWorld.GhostRegion(
            this.px, this.pz, this.nx, this.nz, this.run, 0.5, this.low - 0.35 + Math.min(0.0, var3), this.high + 0.35 + Math.max(0.0, var3), this.top, false
         );
         this.wheelRegion = new PhysicsWorld.GhostRegion(
            this.px, this.pz, this.nx, this.nz, this.run, 0.5, this.low - 0.35 + Math.min(0.0, var3), this.high + 0.35 + Math.max(0.0, var3), this.top, true
         );
      }

      double crossing(double var1, double var3) {
         double var5 = this.across(var1, var3);
         double var7 = Math.min(0.0, this.along(var1, var3)) * this.slant;
         return var5 + Math.max(-12.0, Math.min(12.0, var7));
      }

      double along(double var1, double var3) {
         return (var1 - this.px) * this.nx + (var3 - this.pz) * this.nz;
      }

      double across(double var1, double var3) {
         return (var1 - this.px) * this.tx + (var3 - this.pz) * this.tz;
      }
   }

   public record Lookahead(Vec3 minimum, Vec3 maximum) {
   }

   public record Spec(double minHeight, double maxHeight, double riseSpeed, double maxGrade, boolean leaning, boolean agile, boolean gentle) {
      public Spec(double var1, double var3, double var5) {
         this(var1, var3, var5, 0.6);
      }

      public Spec(double var1, double var3, double var5, double var7) {
         this(var1, var3, var5, var7, false);
      }

      public Spec(double var1, double var3, double var5, double var7, boolean var9) {
         this(var1, var3, var5, var7, var9, false);
      }

      public Spec(double var1, double var3, double var5, double var7, boolean var9, boolean var10) {
         this(var1, var3, var5, var7, var9, var10, false);
      }

      public Spec(double minHeight, double maxHeight, double riseSpeed, double maxGrade, boolean leaning, boolean agile, boolean gentle) {
         for (double var15 : new double[]{minHeight, maxHeight, riseSpeed, maxGrade}) {
            if (!Double.isFinite(var15)) {
               throw new IllegalArgumentException("Non-finite ledge assist parameter");
            }
         }

         if (!(minHeight <= 0.0)
            && !(maxHeight <= minHeight)
            && !(maxHeight > 3.0)
            && !(riseSpeed < 0.5)
            && !(riseSpeed > 8.0)
            && !(maxGrade <= 0.0)
            && !(maxGrade > 1.0)) {
            this.minHeight = minHeight;
            this.maxHeight = maxHeight;
            this.riseSpeed = riseSpeed;
            this.maxGrade = maxGrade;
            this.leaning = leaning;
            this.agile = agile;
            this.gentle = gentle;
         } else {
            throw new IllegalArgumentException("Ledge assist parameters");
         }
      }

      public static LedgeAssist.Spec truck() {
         return new LedgeAssist.Spec(0.28, 1.1, 2.5);
      }

      public LedgeAssist.Spec asLeaning() {
         return new LedgeAssist.Spec(this.minHeight, this.maxHeight, this.riseSpeed, this.maxGrade, true, this.agile, this.gentle);
      }

      public LedgeAssist.Spec asAgile() {
         return new LedgeAssist.Spec(this.minHeight, this.maxHeight, this.riseSpeed, this.maxGrade, this.leaning, true, this.gentle);
      }

      public LedgeAssist.Spec asGentle() {
         return new LedgeAssist.Spec(this.minHeight, this.maxHeight, this.riseSpeed, this.maxGrade, this.leaning, this.agile, true);
      }
   }

   public record Support(BodyHandle body, Vec3 hub, double radius, double width, WheeledVehicle.SteeredAxle steering) {
   }
}
