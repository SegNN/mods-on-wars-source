package ivf.physics.tracks;

import ivf.physics.body.RigidPart;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.Fuel;
import ivf.physics.vehicle.FuelSpec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.IntStream;

public final class TrackedSpec {
   private final String id;
   private final String modelId;
   private final String family;
   private final String paintFamily;
   private final String nameRu;
   private final String nameEn;
   private final String vehicleClass;
   private final String role;
   private final String side;
   private final String entityId;
   private final String icon;
   private final boolean amphibious;
   private final TrackedSpec.RealData real;
   private final double mass;
   private final Supplier<List<QmpBmp2Geometry.Solid>> solidSource;
   private List<QmpBmp2Geometry.Solid> solids;
   private final Vec3 engine;
   private final Vec3 engineHalf;
   private final double engineMass;
   private final Vec3 ballast;
   private final Vec3 ballastHalf;
   private final double ballastMass;
   private final double entryWell;
   private final double hullReserve;
   private final double hullScale;
   private final TrackedSpec.Gear gear;
   private final TrackedSpec.Drive drive;
   private final TrackedSpec.Turret turret;
   private final TrackedSpec.Armour armour;
   private final TrackedSpec.Optics optics;
   private final TrackedSpec.Model model;
   private final List<TrackedSpec.Seat> seats;
   private final List<Bmp2Crew.Hatch> hatches;
   private final List<TrackedSpec.Entry> entries;
   private final List<String> loads;
   private final List<TrackedSpec.RoofGun> roofGuns;
   private final String turretTexture;
   private double[] measured;
   private static final Map<TrackedSpec.Gear, TrackLoop.Layout> LOOPS = new IdentityHashMap<>();
   private static final TrackedSpec.Gear BMP2_GEAR;
   public static final TrackedSpec BMP2;
   public static final TrackedSpec BMP2D;
   private static final TrackedSpec.Gear T72_GEAR;
   private static final List<Bmp2Crew.Hatch> T72_HATCHES;
   private static final List<TrackedSpec.Seat> T72_SEATS;
   private static final Map<String, Double> T72_MESHES;
   public static final TrackedSpec T72A;
   private static final Set<String> KONTAKT;
   public static final TrackedSpec T72AV;
   private static final Vec3 BRADLEY_SHIFT;
   private static final TrackedSpec.Gear BRADLEY_GEAR;
   private static final List<Bmp2Crew.Hatch> BRADLEY_HATCHES;
   private static final Vec3 BRADLEY_RING;
   private static final List<TrackedSpec.Seat> BRADLEY_SEATS;
   private static final Set<String> TOW_LAUNCHER;
   public static final TrackedSpec M2A3;
   private static final Set<String> BRAT;
   public static final TrackedSpec M2A3_BRAT;
   private static final TrackedSpec.Gear ABRAMS_GEAR;
   private static final Vec3 ABRAMS_RING;
   private static final List<Bmp2Crew.Hatch> ABRAMS_HATCHES;
   private static final List<TrackedSpec.Seat> ABRAMS_SEATS;
   private static final Set<String> ARAT;
   public static final TrackedSpec M1A2;
   private static final TrackedSpec.Gear T64_GEAR;
   private static final Vec3 T64_RING;
   private static final List<Bmp2Crew.Hatch> T64_HATCHES;
   private static final List<TrackedSpec.Seat> T64_SEATS;
   private static final Vec3 NSVT_MOUNT;
   private static final Vec3 NSVT_PIVOT;
   private static final Vec3 NSVT_MUZZLE;
   private static final TrackedSpec.Optics T64_OPTICS;
   public static final TrackedSpec T64B;
   private static final Set<String> T64_KONTAKT;
   public static final TrackedSpec T64BV;
   private static final Set<String> NOZH;
   public static final TrackedSpec T64BM2;
   private static final TrackedSpec.Gear T84_GEAR;
   private static final Vec3 T84_RING;
   public static final TrackedSpec T84;
   private static final TrackedSpec.Gear LEOPARD_GEAR;
   private static final Vec3 LEOPARD_RING;
   public static final TrackedSpec LEOPARD2A6;
   private static final TrackedSpec.Gear BMD4_GEAR;
   private static final Vec3 BMD4_RING;
   public static final TrackedSpec BMD4M;
   private static final Vec3 BMP2M_RING;
   public static final TrackedSpec BMP2M;
   public static final TrackedSpec TOS1A;
   private static final TrackedSpec.Gear CV90_GEAR;
   private static final Vec3 CV90_RING;
   private static final Map<String, Double> CV90_MESHES;
   private static final List<TrackedSpec.Seat> CV90_SEATS;
   public static final TrackedSpec CV9035;
   private static final TrackedSpec.Gear LECLERC_GEAR;
   private static final Vec3 LECLERC_RING;
   private static final Map<String, Double> LECLERC_MESHES;
   public static final TrackedSpec LECLERC;
   private static final List<TrackedSpec> ALL;
   private static final Map<String, TrackedSpec> BY_MODEL;

   private TrackedSpec(TrackedSpec.Builder b) {
      this.id = b.id;
      this.family = b.family;
      this.modelId = this.family + ":" + this.id;
      this.paintFamily = b.paintFamily;
      this.nameRu = b.nameRu;
      this.nameEn = b.nameEn;
      this.vehicleClass = b.vehicleClass;
      this.role = b.role;
      this.side = b.side;
      this.entityId = b.entityId;
      this.icon = "ivf:textures/item/" + this.entityId + ".png";
      this.amphibious = b.amphibious;
      this.real = b.real;
      this.mass = b.mass;
      this.solidSource = b.solids;
      this.engine = b.engine;
      this.engineHalf = b.engineHalf;
      this.engineMass = b.engineMass;
      this.hullReserve = b.hullReserve;
      this.hullScale = b.hullScale;
      this.ballast = b.ballast;
      this.ballastHalf = b.ballastHalf;
      this.ballastMass = b.ballastMass;
      this.entryWell = b.entryWell;
      this.gear = b.gear;
      this.drive = b.drive;
      this.turret = b.turret;
      this.armour = b.armour;
      this.optics = b.optics;
      this.model = b.model;
      this.seats = List.copyOf(b.seats);
      this.hatches = List.copyOf(b.hatches);
      this.entries = List.copyOf(b.entries);
      this.loads = List.copyOf(b.loads);
      this.roofGuns = List.copyOf(b.roofGuns);
      this.turretTexture = b.turretTexture;
      if (this.nameRu.length() > 28) {
         throw new IllegalArgumentException("FLPV cuts names longer than 28 characters: " + this.nameRu);
      } else if (this.entries.size() == this.hatches.size()
         && this.hatches.size() <= 31
         && !this.seats.isEmpty()
         && this.seats.get(0).role() == TrackedSpec.SeatRole.DRIVER
         && this.seats.size() <= 16) {
         for (TrackedSpec.Seat s : this.seats) {
            if (s.hatch() < 0 || s.hatch() >= this.hatches.size()) {
               throw new IllegalArgumentException("Seat hatch of " + this.modelId);
            }

            for (int e : s.entries()) {
               if (e < 0 || e >= this.hatches.size() || this.entries.get(e) == TrackedSpec.Entry.NONE) {
                  throw new IllegalArgumentException("Seat entry of " + this.modelId);
               }
            }
         }

         if (this.gunner() < 0) {
            throw new IllegalArgumentException("No gunner in " + this.modelId);
         } else {
            for (Bmp2Crew.Hatch h : this.hatches) {
               if (h.ticks() < 1 || h.ticks() > 120) {
                  throw new IllegalArgumentException("Hatch " + h.mesh() + " of " + this.modelId + " opens in " + h.ticks() + " ticks");
               }
            }
         }
      } else {
         throw new IllegalArgumentException("Tracked crew of " + this.modelId);
      }
   }

   public String modelId() {
      return this.modelId;
   }

   public String id() {
      return this.id;
   }

   public String family() {
      return this.family;
   }

   public String paintFamily() {
      return this.paintFamily;
   }

   public String turretTexture() {
      return this.turretTexture;
   }

   public String turretTexture(boolean winter) {
      return this.turretTexture != null && winter ? this.turretTexture.replace(".png", "_snow.png") : this.turretTexture;
   }

   public String nameRu() {
      return this.nameRu;
   }

   public String nameEn() {
      return this.nameEn;
   }

   public String vehicleClass() {
      return this.vehicleClass;
   }

   public String role() {
      return this.role;
   }

   public String side() {
      return this.side;
   }

   public String entityId() {
      return this.entityId;
   }

   public String itemId() {
      return this.entityId;
   }

   public String icon() {
      return this.icon;
   }

   public boolean amphibious() {
      return this.amphibious;
   }

   public List<TrackedSpec.SeatRole> seatRoles() {
      return this.seats.stream().map(TrackedSpec.Seat::role).toList();
   }

   public TrackedSpec.RealData real() {
      return this.real;
   }

   public synchronized double[] size() {
      if (this.measured == null) {
         this.measured = this.measure();
      }

      return (double[])this.measured.clone();
   }

   public double mass() {
      return this.mass;
   }

   public synchronized List<QmpBmp2Geometry.Solid> solids() {
      if (this.solids == null) {
         this.solids = List.copyOf(this.solidSource.get());
      }

      return this.solids;
   }

   public Vec3 engine() {
      return this.engine;
   }

   public Vec3 engineHalf() {
      return this.engineHalf;
   }

   public double hullReserve() {
      return this.hullReserve;
   }

   public double entryWell() {
      return Math.max(0.45, this.entryWell);
   }

   public double hullScale() {
      return this.hullScale;
   }

   public TrackedSpec.Gear gear() {
      return this.gear;
   }

   public TrackedSpec.Drive drive() {
      return this.drive;
   }

   public TrackedSpec.Turret turret() {
      return this.turret;
   }

   public TrackedSpec.Armour armour() {
      return this.armour;
   }

   public TrackedSpec.Optics optics() {
      return this.optics;
   }

   public TrackedSpec.Model model() {
      return this.model;
   }

   public List<TrackedSpec.Seat> seats() {
      return this.seats;
   }

   public TrackedSpec.Seat seat(int index) {
      return this.seats.get(index);
   }

   public List<Bmp2Crew.Hatch> hatches() {
      return this.hatches;
   }

   public TrackedSpec.Entry entry(int hatch) {
      return this.entries.get(hatch);
   }

   public List<String> loads() {
      return this.loads;
   }

   public List<TrackedSpec.RoofGun> roofGuns() {
      return this.roofGuns;
   }

   public TrackedSpec.RoofGun roofGun(int seat) {
      for (TrackedSpec.RoofGun g : this.roofGuns) {
         if (g.seat() == seat) {
            return g;
         }
      }

      return null;
   }

   public int gunner() {
      return this.seatRoles().indexOf(TrackedSpec.SeatRole.GUNNER);
   }

   public boolean belt() {
      return this.gear == BMP2_GEAR;
   }

   public TrackLoop.Layout loop() {
      synchronized (LOOPS) {
         return LOOPS.computeIfAbsent(
            this.gear,
            g -> g == BMP2_GEAR
               ? Bmp2Spec.loop()
               : (
                  g.links() > 0
                     ? TrackLoop.assemble(g.rollers(), g.idler(), g.pitch(), g.padding(), 0.18, g.links())
                     : TrackLoop.assemble(g.rollers(), g.idler(), g.pitch(), g.padding(), 0.18)
               )
         );
      }
   }

   public double contactRadius(int wheel) {
      return this.gear.tread().radius()[wheel] + this.gear.tread().thickness();
   }

   public double rollerMass(int index) {
      return this.gear.road(index)
         ? this.gear.roadWheelMass()
         : (index == this.gear.rearEnd() ? this.gear.rearEndMass() : (index == this.gear.frontEnd() ? this.gear.frontEndMass() : this.gear.returnMass()));
   }

   public double runningMass() {
      double wheels = 0.0;

      for (int i = 0; i < this.gear.wheels(); i++) {
         wheels += this.rollerMass(i);
      }

      return 2.0 * (this.loop().links().size() * this.gear.linkMass() + wheels);
   }

   public double turretAssemblyMass() {
      return this.turret.turretMass() + this.turret.cradleMass() + this.turret.barrelMass();
   }

   public double damping(int index) {
      return this.gear.damped().contains(index) ? this.gear.strongDamping() : this.gear.weakDamping();
   }

   public Vec3 visualWheel(int index, int side) {
      if (side == 1 && this.gear.visualRight() != null) {
         return this.gear.visualRight().get(index);
      } else {
         Vec3 v = this.gear.visualWheels().get(index);
         return side == 0 ? v : new Vec3(-v.x(), v.y(), v.z());
      }
   }

   public String wheelMesh(int index, int side) {
      return (side == 0 ? this.gear.meshesLeft() : this.gear.meshesRight()).get(index);
   }

   public double springRest(int index) {
      int n = this.gear.roadWheels();
      List<TrackLoop.Roller> rollers = this.gear.rollers();
      ArrayList<RigidPart> sprung = new ArrayList<>(this.parts("hull", this.mass - this.runningMass() - this.turretAssemblyMass(), Vec3.ZERO));
      sprung.addAll(this.parts("turret", this.turret.turretMass(), this.turret.ring()));
      sprung.addAll(this.parts("gun", this.turret.cradleMass() + this.turret.barrelMass(), this.turret.ring()));
      double total = sprung.stream().mapToDouble(RigidPart::mass).sum();
      double moment = MassProperties.from(sprung.stream().map(RigidPart::material).toList()).center().z() * total;

      for (int i = n; i < this.gear.wheels(); i++) {
         total += 2.0 * this.rollerMass(i);
         moment += 2.0 * this.rollerMass(i) * this.loop().rollers().get(i).center().z();
      }

      double mean = rollers.subList(0, n).stream().mapToDouble(r -> r.center().z()).average().orElseThrow();
      double spread = rollers.subList(0, n).stream().mapToDouble(r -> Math.pow(r.center().z() - mean, 2.0)).sum();
      double load = total * 9.80665 / (2 * n) + 9.80665 * (moment - total * mean) * (rollers.get(index).center().z() - mean) / (2.0 * spread);
      return -load / this.gear.springRate();
   }

   public List<RigidPart> parts(String group, double mass, Vec3 offset) {
      return this.parts(group, null, mass, offset);
   }

   public List<RigidPart> parts(String group, String mesh, double mass, Vec3 offset) {
      Set<String> meshes = mesh == null ? null : Set.of(mesh.split("\\|"));
      List<QmpBmp2Geometry.Solid> list = this.solids().stream().filter(s -> s.group().equals(group) && (meshes == null || meshes.contains(s.mesh()))).toList();
      if (list.isEmpty()) {
         throw new IllegalStateException("No solids of " + group + "/" + mesh + " in " + this.modelId);
      } else {
         double volume = list.stream().mapToDouble(s -> s.shape().volume()).sum();
         double remaining = group.equals("hull") ? mass - this.engineMass - this.ballastMass : mass;
         ArrayList<RigidPart> result = new ArrayList<>(
            list.stream().map(s -> new RigidPart(s.id(), s.shape(), remaining * s.shape().volume() / volume, offset, Quat.IDENTITY)).toList()
         );
         if (group.equals("hull")) {
            result.add(new RigidPart("hull/engine-core", new ShapeSpec.Box(this.engineHalf), this.engineMass, this.engine, Quat.IDENTITY));
         }

         if (group.equals("hull") && this.ballastMass > 0.0) {
            result.add(new RigidPart("hull/ballast", new ShapeSpec.Box(this.ballastHalf), this.ballastMass, this.ballast, Quat.IDENTITY));
         }

         return List.copyOf(result);
      }
   }

   public int raisedSeat(int hatch) {
      for (int i = 0; i < this.seats.size(); i++) {
         if (this.seats.get(i).hatch() == hatch && this.seats.get(i).raised()) {
            return i;
         }
      }

      return -1;
   }

   public boolean panel(String group, String element) {
      for (Bmp2Crew.Hatch h : this.hatches) {
         if (h.turret() == group.equals("turret") && element.startsWith(group + "/" + h.mesh() + "/")) {
            return true;
         }
      }

      return false;
   }

   public int hatchIndex(String mesh) {
      for (int i = 0; i < this.hatches.size(); i++) {
         if (this.hatches.get(i).mesh().equals(mesh)) {
            return i;
         }
      }

      return -1;
   }

   private double[] measure() {
      double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
      double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

      for (QmpBmp2Geometry.Solid s : this.solids()) {
         if (!s.group().equals("gun") && !(s.shape().volume() < 0.001)) {
            Vec3 offset = s.group().equals("turret") ? this.turret.ring() : Vec3.ZERO;

            for (Vec3 p : s.shape().vertices()) {
               grow(lo, hi, p.add(offset));
            }
         }
      }

      double ground = 1.0E9;
      double outer = this.gear.trackX() + this.gear.shoeHalfWidth();

      for (int i = 0; i < this.gear.wheels(); i++) {
         TrackLoop.Roller r = this.gear.rollers().get(i);
         double radius = this.contactRadius(i);
         if (this.gear.road(i)) {
            ground = Math.min(ground, r.center().y() - radius);
         }

         for (int sx = -1; sx <= 1; sx += 2) {
            grow(lo, hi, new Vec3(sx * outer, r.center().y() + radius, r.center().z() + radius));
            grow(lo, hi, new Vec3(sx * outer, r.center().y() - radius, r.center().z() - radius));
         }
      }

      return new double[]{round(hi[0] - lo[0]), round(hi[1] - ground), round(hi[2] - lo[2])};
   }

   private static void grow(double[] lo, double[] hi, Vec3 p) {
      lo[0] = Math.min(lo[0], p.x());
      lo[1] = Math.min(lo[1], p.y());
      lo[2] = Math.min(lo[2], p.z());
      hi[0] = Math.max(hi[0], p.x());
      hi[1] = Math.max(hi[1], p.y());
      hi[2] = Math.max(hi[2], p.z());
   }

   private static double round(double x) {
      return Math.round(x * 100.0) / 100.0;
   }

   @Override
   public String toString() {
      return this.modelId;
   }

   public TrackedSpec.Builder toBuilder() {
      TrackedSpec.Builder b = new TrackedSpec.Builder();
      b.id = this.id;
      b.family = this.family;
      b.paintFamily = this.paintFamily;
      b.nameRu = this.nameRu;
      b.nameEn = this.nameEn;
      b.vehicleClass = this.vehicleClass;
      b.role = this.role;
      b.side = this.side;
      b.entityId = this.entityId;
      b.amphibious = this.amphibious;
      b.real = this.real;
      b.mass = this.mass;
      b.solids = this.solidSource;
      b.engine = this.engine;
      b.engineHalf = this.engineHalf;
      b.engineMass = this.engineMass;
      b.hullReserve = this.hullReserve;
      b.hullScale = this.hullScale;
      b.ballast = this.ballast;
      b.ballastHalf = this.ballastHalf;
      b.ballastMass = this.ballastMass;
      b.entryWell = this.entryWell;
      b.gear = this.gear;
      b.drive = this.drive;
      b.turret = this.turret;
      b.armour = this.armour;
      b.optics = this.optics;
      b.model = this.model;
      b.seats = new ArrayList<>(this.seats);
      b.hatches = new ArrayList<>(this.hatches);
      b.entries = new ArrayList<>(this.entries);
      b.loads = new ArrayList<>(this.loads);
      b.roofGuns = new ArrayList<>(this.roofGuns);
      b.turretTexture = this.turretTexture;
      return b;
   }

   private static TrackedSpec.Gear gear(
      List<TrackedSpec.Wheel> wheels,
      int roads,
      boolean frontSprocket,
      double rollerX,
      double trackX,
      double pitch,
      double linkMass,
      double shoeHalfWidth,
      double linkThickness,
      double linkLength,
      double spacing,
      double droop,
      double roadMass,
      double rearMass,
      double frontMass,
      double returnMass,
      double springRate,
      double travel,
      double strong,
      double weak,
      Set<Integer> damped,
      List<String> left,
      List<String> right
   ) {
      ArrayList<TrackLoop.Roller> rollers = new ArrayList<>();
      ArrayList<Vec3> visual = new ArrayList<>();
      ArrayList<Vec3> visualRight = new ArrayList<>();
      boolean own = false;
      int n = wheels.size();
      double[] y = new double[n];
      double[] z = new double[n];
      double[] r = new double[n];

      for (int i = 0; i < n; i++) {
         TrackedSpec.Wheel w = wheels.get(i);
         rollers.add(new TrackLoop.Roller(new Vec3(0.0, w.y(), w.z()), w.radius()));
         visual.add(new Vec3(rollerX, w.y(), w.z()));
         y[i] = w.y();
         z[i] = w.z();
         r[i] = w.swept();
         own |= !Double.isNaN(w.zRight());
         visualRight.add(new Vec3(-rollerX, w.y(), Double.isNaN(w.zRight()) ? w.z() : w.zRight()));
      }

      QmpTread.Spec tread = new QmpTread.Spec(y, z, r, spacing, linkThickness, shoeHalfWidth, linkLength, droop, roads, Math.min(2, roads - 1));
      return new TrackedSpec.Gear(
         rollers,
         roads,
         frontSprocket,
         rollerX,
         trackX,
         pitch,
         linkThickness * 0.5,
         0,
         linkMass,
         shoeHalfWidth,
         linkThickness * 0.5,
         roadMass,
         rearMass,
         frontMass,
         returnMass,
         springRate,
         travel,
         strong,
         weak,
         damped,
         visual,
         left,
         right,
         tread,
         false,
         own ? visualRight : null
      );
   }

   private static List<String> names(String format, int... numbers) {
      ArrayList<String> list = new ArrayList<>();

      for (int n : numbers) {
         list.add(format.formatted(n));
      }

      return list;
   }

   private static Map<String, Double> each(Set<String> meshes, double value, Map<String, Double> more) {
      HashMap<String, Double> map = new HashMap<>(more);

      for (String m : meshes) {
         map.put(m, value);
      }

      return Map.copyOf(map);
   }

   private static TrackedSpec.Armour bradleyArmour(Map<String, Double> meshes, Map<String, Double> heat) {
      return new TrackedSpec.Armour(45.0, 30.0, 25.0, 20.0, 20.0, 50.0, 30.0, 20.0, 15.0, 25.0, 15.0, 60.0, 60.0, each(TOW_LAUNCHER, 3.0, meshes), heat, false);
   }

   private static TrackedSpec.Model t64Model(String id) {
      return new TrackedSpec.Model(
         "ivf:objmodels/bb/t64/" + id + "-body.obj",
         "ivf:objmodels/bb/t64/" + id + "-turret.obj",
         "ivf:objmodels/bb/t64/t64-link.obj",
         "ivf:textures/bb/t64/t64-link.png",
         null,
         List.of("#", "ww"),
         Set.of(),
         List.of(new TrackedSpec.Extra("ivf:objmodels/bb/t64/t64-nsvt.obj", NSVT_MOUNT, "nsvt_")),
         "t72"
      );
   }

   private static TrackedSpec.Turret t64Turret(double turretMass, double depression, double elevation, double traverse) {
      return new TrackedSpec.Turret(
         T64_RING,
         new Vec3(0.0201, 0.20839, 1.47646),
         turretMass,
         1300.0,
         1200.0,
         "hu",
         "gun",
         depression,
         elevation,
         traverse,
         3.5,
         20000.0,
         0.05,
         0.3,
         new Vec3(0.0, 0.282, 7.66),
         new Vec3(-0.43305, 0.23084, 1.65689),
         null,
         new double[]{500000.0, 200000.0, 150000.0},
         new double[]{2000000.0, 200000.0, 120000.0}
      );
   }

   public static List<TrackedSpec> all() {
      return ALL;
   }

   public static List<String> modelIds() {
      return List.copyOf(BY_MODEL.keySet());
   }

   public static Optional<TrackedSpec> byModelId(String modelId) {
      return Optional.ofNullable(modelId == null ? null : BY_MODEL.get(modelId));
   }

   public static Optional<TrackedSpec> byEntityId(String entityId) {
      return ALL.stream().filter(s -> s.entityId.equals(entityId)).findFirst();
   }

   static {
      List<TrackLoop.Roller> rollers = Bmp2Spec.rollers();
      ArrayList<String> left = new ArrayList<>();
      ArrayList<String> right = new ArrayList<>();
      ArrayList<Vec3> visual = new ArrayList<>();

      for (int i = 0; i < rollers.size(); i++) {
         left.add("w" + (i + 1) + "l");
         right.add("w" + (i + 1) + "r");
         visual.add(Bmp2Spec.visualWheel(i, 0));
      }

      BMP2_GEAR = new TrackedSpec.Gear(
         rollers,
         6,
         true,
         1.63295,
         1.69459,
         0.175,
         0.038,
         85,
         7.108235294117647,
         0.176343,
         0.033,
         60.0,
         125.0,
         100.0,
         12.0,
         130000.0,
         0.15,
         18000.0,
         1000.0,
         Set.of(0, 1, 5),
         visual,
         left,
         right,
         QmpTread.BMP2,
         true
      );
      ArrayList<TrackedSpec.Seat> seats = new ArrayList<>();

      for (int i = 0; i < Bmp2Spec.SEATS.size(); i++) {
         TrackedSpec.SeatRole role = i == 0
            ? TrackedSpec.SeatRole.DRIVER
            : (i == 1 ? TrackedSpec.SeatRole.GUNNER : (i == 2 ? TrackedSpec.SeatRole.COMMANDER : TrackedSpec.SeatRole.PASSENGER));
         int hatch = i < 4 ? i : (i % 2 == 0 ? 4 : 5);
         List<Integer> entries = i < 4 ? List.of(i) : (i % 2 == 0 ? List.of(4, 6) : List.of(5, 7));
         seats.add(
            new TrackedSpec.Seat(
               Bmp2Spec.SEATS.get(i),
               role,
               i == 1 || i == 2,
               hatch,
               i < 4 ? 0.0 : (i % 2 == 0 ? -90.0 : 90.0),
               i < 4 ? (i != 1 && i != 2 ? 0.55 : 0.8) : 0.0,
               i == 2 ? -0.1 : 0.0,
               entries
            )
         );
      }

      ArrayList<TrackedSpec.Entry> entries = new ArrayList<>();

      for (int i = 0; i < Bmp2Crew.HATCHES.size(); i++) {
         entries.add(i < 6 ? TrackedSpec.Entry.ROOF : (i < 8 ? TrackedSpec.Entry.REAR : TrackedSpec.Entry.NONE));
      }

      BMP2 = new TrackedSpec.Builder()
         .identity("bmp2", "bmp2", "bmp2", "bmp2", "БМП-2 (обр. 1980)", "BMP-2 (1980)", "IFV", "red")
         .amphibious(true)
         .real(
            new TrackedSpec.RealData(
               14300.0, 221.0, "UTD-20 (V6 diesel, 300 hp at 2600 rpm)", 65.0, 10.6, 7.0, 462.0, 3, 7, "docs/tracked-real-specs.md#bmp-2-1980--bmp2bmp2"
            )
         )
         .mass(14300.0)
         .solids(Bmp2Spec::solids)
         .engine(new Vec3(-0.27963, 1.33862, 2.88356), new Vec3(0.5, 0.38, 0.56), 700.0)
         .hull(400.0, 0.7)
         .gear(BMP2_GEAR)
         .drive(
            new TrackedSpec.Drive(18.055555555555554, 2.944444444444444, 221000.0, 0.8, 45000.0, 7.063, 4.0, 0.4, Bmp2Drive.FUEL, 800.0, 2800.0, 18.0, 0.045)
         )
         .turret(
            new TrackedSpec.Turret(
               Bmp2Spec.TURRET,
               Bmp2Spec.GUN_PIVOT,
               900.0,
               80.0,
               40.0,
               "g2t",
               "barr2t",
               -5.0,
               74.0,
               35.0,
               6.0,
               450.0,
               0.045,
               0.035,
               new Vec3(-0.05886, 0.35147, 3.86639),
               new Vec3(0.2, 0.34, 1.8),
               new Vec3(0.0, 1.02, 0.25),
               new double[]{25000.0, 10000.0, 6500.0},
               new double[]{60000.0, 6000.0, 5000.0}
            )
         )
         .armour(new TrackedSpec.Armour(19.0, 16.0, 16.0, 7.0, 7.0, 23.0, 16.0, 10.0, 8.0, 15.0, 12.0, 19.0, 23.0, Map.of("nullnude", 2.0), Map.of(), false))
         .optics(
            new TrackedSpec.Optics(
               Map.of(0, new Vec3(0.90525, 2.36, 3.04), 3, new Vec3(0.90525, 2.36, 1.98)),
               new Vec3(0.61, 0.62, 0.51),
               new Vec3(0.6099, 0.62, 0.43),
               new Vec3(0.64, 0.8, 0.42)
            )
         )
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/bmp2/bmp2-body.obj",
               "ivf:objmodels/bb/bmp2/bmp2-turret.obj",
               "ivf:objmodels/bb/bmp2/bmp2-link.obj",
               "ivf:textures/bb/bmp2/bmp2-link.png",
               List.of("ivf:objmodels/bb/bmp2/steel-pad-0.obj", "ivf:objmodels/bb/bmp2/steel-pad-1.obj"),
               List.of("#"),
               "bmp2"
            )
         )
         .crew(seats, Bmp2Crew.HATCHES, entries)
         .loads("AP", "HE", "PKT", "SMOKE", "ATGM")
         .build();
      BMP2D = BMP2.toBuilder()
         .identity("bmp2", "bmp2d", "bmp2d", "bmp2d", "БМП-2Д (обр. 1981)", "BMP-2D (1981)", "IFV", "red")
         .amphibious(false)
         .real(
            new TrackedSpec.RealData(
               14600.0, 221.0, "UTD-20 (V6 diesel, 300 hp at 2600 rpm)", 65.0, 10.6, 0.0, 462.0, 3, 7, "docs/tracked-real-specs.md#bmp-2d-198182--bmp2bmp2d"
            )
         )
         .mass(14600.0)
         .solids(() -> TrackedGeometry.load("bmp2d"))
         .armour(
            new TrackedSpec.Armour(
               19.0,
               16.0,
               16.0,
               7.0,
               12.0,
               23.0,
               16.0,
               10.0,
               8.0,
               15.0,
               12.0,
               19.0,
               23.0,
               Map.of("bmp_d", 10.0, "bmp2d", 6.0, "nullnude", 2.0),
               Map.of(),
               false
            )
         )
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/bmp2/bmp2d-body.obj",
               "ivf:objmodels/bb/bmp2/bmp2d-turret.obj",
               "ivf:objmodels/bb/bmp2/bmp2-link.obj",
               "ivf:textures/bb/bmp2/bmp2-link.png",
               List.of("ivf:objmodels/bb/bmp2/steel-pad-0.obj", "ivf:objmodels/bb/bmp2/steel-pad-1.obj"),
               List.of("#"),
               "bmp2"
            )
         )
         .build();
      ArrayList<TrackedSpec.Wheel> w = new ArrayList<>();

      for (double z : new double[]{2.65625, 1.5625, 0.54688, -0.46875, -1.48438, -2.5}) {
         w.add(new TrackedSpec.Wheel(0.46875, z, 0.46875, 0.50676));
      }

      w.add(new TrackedSpec.Wheel(0.85938, -3.51562, 0.23438, 0.33146));

      for (double z : new double[]{-2.07031, 0.03906, 2.07031}) {
         w.add(new TrackedSpec.Wheel(1.13281, z, 0.11719, 0.16573));
      }

      w.add(new TrackedSpec.Wheel(0.9375, 3.51562, 0.23438, 0.33146));
      List<String> leftx = names("wheell%d", 2, 3, 4, 5, 6, 7);
      leftx.add("wheell8|wh8");
      leftx.addAll(names("wheell%d", 9, 10, 11, 1));
      List<String> rightx = names("wheelr%d", 2, 3, 4, 5, 6, 7);
      rightx.add("wheelr8|w8");
      rightx.addAll(names("wheelr%d", 9, 10, 11, 1));
      T72_GEAR = gear(
         w,
         6,
         false,
         1.71875,
         1.72166,
         0.235,
         25.0,
         0.312,
         0.078,
         0.234,
         0.235,
         70.0,
         150.0,
         260.0,
         190.0,
         35.0,
         330000.0,
         0.18,
         52000.0,
         3000.0,
         Set.of(0, 1, 5),
         leftx,
         rightx
      );
      T72_HATCHES = List.of(
         Bmp2Crew.hatch("hatchdriver", false, new Vec3(-0.32136, 1.70549, 1.55652), new Vec3(0.0, -89.0, 0.0), 20),
         Bmp2Crew.hatch("hatchl", true, new Vec3(0.67942, 0.74565, -0.33304), new Vec3(90.0, -33.0, 0.0), 22),
         Bmp2Crew.hatch("cupola_hatchcom", true, new Vec3(-0.78684, 0.99272, -0.30542), new Vec3(90.0, 0.0, 0.0), 30),
         Bmp2Crew.hatch("hood", false, new Vec3(0.03762, 1.69002, -3.03115), new Vec3(-85.0, 0.0, 0.0), 20),
         Bmp2Crew.hatch("ohld", false, new Vec3(0.03762, 1.66475, -3.11998), new Vec3(45.0, 0.0, 0.0), 20)
      );
      T72_SEATS = List.of(
         new TrackedSpec.Seat(new Vec3(0.0, 0.72502, 1.50001), TrackedSpec.SeatRole.DRIVER, false, 0, 0.0, 0.65, 0.0, List.of(0)),
         new TrackedSpec.Seat(new Vec3(0.74641, 1.39892, -0.83297), TrackedSpec.SeatRole.GUNNER, true, 1, 0.0, 0.95, 0.0, List.of(1)),
         new TrackedSpec.Seat(new Vec3(-0.71916, 1.61614, -0.83297), TrackedSpec.SeatRole.COMMANDER, true, 2, 0.0, 1.0, 0.0, List.of(2))
      );
      T72_MESHES = Map.of("#box1", 5.0, "#box2", 5.0, "#box3", 5.0, "#frontl", 5.0, "#frontr", 5.0, "#rubberl", 3.0, "#rubberr", 3.0, "#log", 20.0);
      T72A = new TrackedSpec.Builder()
         .identity("t72", "t72a", "t72a", "t72", "Т-72А (обр. 1983)", "T-72A (1983)", "MBT", "red")
         .amphibious(false)
         .real(
            new TrackedSpec.RealData(
               41500.0,
               574.0,
               "V-46-6 (V12 diesel, 780 hp at 2000 rpm)",
               60.0,
               4.0,
               0.0,
               1200.0,
               3,
               0,
               "docs/tracked-real-specs.md#t-72a-1983--t72t72a-and-t-72av-1985--t72t72av"
            )
         )
         .mass(41500.0)
         .solids(() -> TrackedGeometry.load("t72a"))
         .engine(new Vec3(-0.24, 1.0, -2.45), new Vec3(0.85, 0.35, 0.7), 1000.0)
         .hull(900.0, 0.6)
         .gear(T72_GEAR)
         .drive(
            new TrackedSpec.Drive(
               16.666666666666668,
               1.1111111111111112,
               574000.0,
               0.78,
               130000.0,
               9.0,
               3.5,
               0.3,
               new FuelSpec(Fuel.DIESEL, 1200.0, 0.38, 10.0, 73.30382858376183, 0.0),
               700.0,
               2000.0,
               16.666666666666668,
               0.05
            )
         )
         .turret(
            new TrackedSpec.Turret(
               new Vec3(0.0, 1.79, -0.31),
               new Vec3(0.0, 0.23077, 1.48598),
               10500.0,
               1300.0,
               1200.0,
               "breech|breech2|breech3|az1|az2|az3|az4",
               "gun",
               -6.0,
               14.0,
               20.0,
               3.5,
               20000.0,
               0.05,
               0.3,
               new Vec3(0.0, 0.23077, 7.36015),
               new Vec3(-0.39158, 0.11383, 1.75),
               null,
               new double[]{500000.0, 200000.0, 150000.0},
               new double[]{2000000.0, 200000.0, 120000.0}
            )
         )
         .armour(new TrackedSpec.Armour(380.0, 80.0, 40.0, 20.0, 20.0, 450.0, 220.0, 70.0, 40.0, 60.0, 30.0, 490.0, 530.0, T72_MESHES, Map.of(), true))
         .optics(
            new TrackedSpec.Optics(
               Map.of(0, new Vec3(0.0, 1.8, 1.85)), new Vec3(0.0, 0.23077, 1.48598), new Vec3(0.2899, 0.24, 1.7), new Vec3(-0.78684, 1.45702, 0.28139)
            )
         )
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/t72/t72a-body.obj",
               "ivf:objmodels/bb/t72/t72a-turret.obj",
               "ivf:objmodels/bb/t72/t72-link.obj",
               "ivf:textures/bb/t72/t72-link.png",
               null,
               List.of("#"),
               Set.of("#frontl", "#frontr", "#log", "#rubberl", "#rubberr", "#box1", "#box2", "#box3"),
               List.of(new TrackedSpec.Extra("ivf:objmodels/bb/t72/t72-cupola.obj", new Vec3(-0.78684, 0.7679, -0.38513), "cupola_")),
               "t72"
            )
         )
         .crew(
            T72_SEATS,
            T72_HATCHES,
            List.of(TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF, TrackedSpec.Entry.NONE, TrackedSpec.Entry.NONE)
         )
         .loads("APFSDS_125", "HEAT_125", "HE_125", "PKT", "SMOKE:12")
         .roofGuns(new TrackedSpec.RoofGun(2, new Vec3(-0.72272, 1.26887, 0.25291), new Vec3(-0.71486, 1.26887, 2.229), -5.0, 75.0, "NSVT"))
         .build();
      KONTAKT = Set.of(
         "#k1front", "#k1L1", "#k1L2", "#k1L4", "#k1R1", "#k1R2", "#k1R3", "#fronterab", "#fronterab1", "#eratopb", "#eratopb1", "#eratopb2", "#eramaskb"
      );
      T72AV = T72A.toBuilder()
         .identity("t72", "t72av", "t72av", "t72av", "Т-72АВ (обр. 1985)", "T-72AV (1985)", "MBT", "red")
         .real(
            new TrackedSpec.RealData(
               42700.0,
               574.0,
               "V-46-6 (V12 diesel, 780 hp at 2000 rpm)",
               60.0,
               4.0,
               0.0,
               1200.0,
               3,
               0,
               "docs/tracked-real-specs.md#t-72a-1983--t72t72a-and-t-72av-1985--t72t72av"
            )
         )
         .mass(42700.0)
         .solids(() -> TrackedGeometry.load("t72av"))
         .armour(
            new TrackedSpec.Armour(
               380.0,
               80.0,
               40.0,
               20.0,
               20.0,
               450.0,
               220.0,
               70.0,
               40.0,
               60.0,
               30.0,
               490.0,
               530.0,
               each(KONTAKT, 15.0, T72_MESHES),
               each(KONTAKT, 280.0, Map.of()),
               true
            )
         )
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/t72/t72av-body.obj",
               "ivf:objmodels/bb/t72/t72av-turret.obj",
               "ivf:objmodels/bb/t72/t72-link.obj",
               "ivf:textures/bb/t72/t72-link.png",
               null,
               List.of("#"),
               each(
                     KONTAKT,
                     0.0,
                     Map.of("#frontl", 0.0, "#frontr", 0.0, "#log", 0.0, "#rubberl", 0.0, "#rubberr", 0.0, "#box1", 0.0, "#box2", 0.0, "#box3", 0.0)
                  )
                  .keySet(),
               List.of(new TrackedSpec.Extra("ivf:objmodels/bb/t72/t72-cupola.obj", new Vec3(-0.78684, 0.7679, -0.38513), "cupola_")),
               "t72"
            )
         )
         .loads("APFSDS_125", "HEAT_125", "HE_125", "PKT", "SMOKE:8")
         .build();
      BRADLEY_SHIFT = new Vec3(-0.39225, 0.0, 0.0);
      ArrayList<TrackedSpec.Wheel> wx = new ArrayList<>();
      double[] leftxx = new double[]{3.24395, 2.37208, 1.38395, 0.22145, -0.70855, -1.63855};
      double[] rightxx = new double[]{3.30208, 2.4302, 1.5002, 0.27958, -0.5923, -1.46417};

      for (int i = 0; i < 6; i++) {
         wx.add(new TrackedSpec.Wheel(0.47994, leftxx[i], 0.34887, 0.37, rightxx[i]));
      }

      wx.add(new TrackedSpec.Wheel(0.88682, -2.4523, 0.34903, 0.37));

      for (double z : new double[]{-0.91198, 0.54114, 2.34302}) {
         wx.add(new TrackedSpec.Wheel(1.09025, z, 0.20344, 0.21));
      }

      wx.add(new TrackedSpec.Wheel(0.94494, 4.2902, 0.34875, 0.36));
      List<String> l = names("wheel%dl", 1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
      l.add("wheell|wheel_l");
      List<String> r = names("wheel%dr", 1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
      r.add("wheelr|wheel_r");
      BRADLEY_GEAR = gear(
         wx,
         6,
         true,
         1.5982,
         1.5982,
         0.235,
         12.0,
         0.378,
         0.051,
         0.349,
         0.235,
         70.0,
         70.0,
         120.0,
         200.0,
         20.0,
         240000.0,
         0.2,
         38000.0,
         2200.0,
         Set.of(0, 1, 5),
         l,
         r
      );
      BRADLEY_HATCHES = List.of(
         Bmp2Crew.hatch("mehvod", false, new Vec3(1.10474, 2.56141, 1.95888).add(BRADLEY_SHIFT), new Vec3(-100.0, 0.0, 0.0), 20),
         Bmp2Crew.hatch("hatch_com", true, new Vec3(0.59634, 0.7679, -0.67354), new Vec3(-87.0, 0.0, 0.0), 11),
         Bmp2Crew.hatch("hatch_gun", true, new Vec3(-0.39877, 0.7679, -0.62364), new Vec3(-87.0, 0.0, 0.0), 11),
         Bmp2Crew.hatch("hatchdesant", false, new Vec3(0.40046, 0.70182, -2.57878).add(BRADLEY_SHIFT), new Vec3(-90.0, 0.0, 0.0), 60),
         Bmp2Crew.hatch("hatchdesant2", false, new Vec3(0.40046, 2.54433, -2.62126).add(BRADLEY_SHIFT), new Vec3(-90.0, 0.0, 0.0), 30),
         Bmp2Crew.hatch("dvig_hatch", false, new Vec3(-0.03756, 2.23446, 3.29647).add(BRADLEY_SHIFT), new Vec3(-90.0, 0.0, 0.0), 30)
      );
      BRADLEY_RING = new Vec3(0.11208, 2.64649, 0.14401).add(BRADLEY_SHIFT);
      ArrayList<TrackedSpec.Seat> seatsx = new ArrayList<>();
      seatsx.add(new TrackedSpec.Seat(new Vec3(1.19559, 1.3655, 2.28665).add(BRADLEY_SHIFT), TrackedSpec.SeatRole.DRIVER, false, 0, 0.0, 0.5, 0.0, List.of(0)));
      seatsx.add(
         new TrackedSpec.Seat(BRADLEY_RING.add(new Vec3(0.51639, -0.55531, -0.31815)), TrackedSpec.SeatRole.GUNNER, true, 1, 0.0, 0.65, 0.0, List.of(1))
      );
      seatsx.add(
         new TrackedSpec.Seat(BRADLEY_RING.add(new Vec3(-0.35959, -0.55531, -0.31815)), TrackedSpec.SeatRole.COMMANDER, true, 2, 0.0, 0.65, 0.0, List.of(2))
      );

      for (double z : new double[]{-0.98794, -1.56471, -2.17148}) {
         seatsx.add(
            new TrackedSpec.Seat(new Vec3(1.20278, 1.17762, z).add(BRADLEY_SHIFT), TrackedSpec.SeatRole.PASSENGER, false, 3, -90.0, 0.0, 0.0, List.of(3, 4))
         );
         seatsx.add(
            new TrackedSpec.Seat(new Vec3(-0.60278, 1.17762, z).add(BRADLEY_SHIFT), TrackedSpec.SeatRole.PASSENGER, false, 3, 90.0, 0.0, 0.0, List.of(3, 4))
         );
      }

      BRADLEY_SEATS = List.copyOf(seatsx);
      TOW_LAUNCHER = Set.of("tow_turr_bgm", "tow_tow", "tow_tow2", "tow_shit_bgm", "tow_turret");
      M2A3 = new TrackedSpec.Builder()
         .identity("bradley", "m2a3", "m2a3", "bradley", "M2A3 Брэдли (обр. 2000)", "M2A3 Bradley (2000)", "IFV", "blue")
         .amphibious(false)
         .real(
            new TrackedSpec.RealData(
               30400.0,
               447.0,
               "Cummins VTA-903T (V8 diesel, 600 hp at 2600 rpm)",
               61.0,
               20.0,
               0.0,
               587.0,
               3,
               6,
               "docs/tracked-real-specs.md#m2a3-bradley-2000--bradleym2a3-m2a3-brat--bradleym2a3_brat"
            )
         )
         .mass(30400.0)
         .solids(() -> TrackedGeometry.load("m2a3"))
         .engine(new Vec3(-0.11513, 1.56298, 2.52547).add(BRADLEY_SHIFT), new Vec3(0.55, 0.45, 0.6), 1400.0)
         .hull(600.0, 0.65)
         .gear(BRADLEY_GEAR)
         .drive(
            new TrackedSpec.Drive(
               16.944444444444443,
               5.555555555555555,
               447000.0,
               0.75,
               95000.0,
               7.0,
               3.5,
               0.45,
               new FuelSpec(Fuel.DIESEL, 587.0, 0.36, 6.0, 73.30382858376183, 0.0),
               700.0,
               2600.0,
               16.944444444444443,
               0.05
            )
         )
         .turret(
            new TrackedSpec.Turret(
               BRADLEY_RING,
               new Vec3(0.00623, 0.40552, 1.08604),
               3600.0,
               300.0,
               60.0,
               "base_canon",
               "canon",
               -9.0,
               57.0,
               60.0,
               30.0,
               300.0,
               0.03,
               0.05,
               new Vec3(0.0, 0.41, 3.45),
               new Vec3(-0.56604, 0.57177, 1.632),
               new Vec3(1.42, 1.02, 0.96),
               new double[]{200000.0, 80000.0, 60000.0},
               new double[]{150000.0, 15000.0, 12000.0}
            )
         )
         .armour(bradleyArmour(Map.of(), Map.of()))
         .optics(
            new TrackedSpec.Optics(
               Map.of(0, new Vec3(1.19, 2.52, 3.06).add(BRADLEY_SHIFT)),
               new Vec3(0.00623, 0.40552, 1.08604),
               new Vec3(0.58591, 0.89168, 0.94567),
               new Vec3(-0.4, 1.05, -0.1)
            )
         )
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/bradley/m2a3-body.obj",
               "ivf:objmodels/bb/bradley/m2a3-turret.obj",
               "ivf:objmodels/bb/bradley/m2a3-link.obj",
               "ivf:textures/bb/bradley/m2a3-link.png",
               null,
               List.of("#"),
               Set.of(),
               List.of(new TrackedSpec.Extra("ivf:objmodels/bb/bradley/m2a3-tow.obj", new Vec3(1.11238, 0.69991, 0.5821), "tow_")),
               "bradley",
               BRADLEY_SHIFT
            )
         )
         .crew(
            BRADLEY_SEATS,
            BRADLEY_HATCHES,
            List.of(
               TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF, TrackedSpec.Entry.REAR, TrackedSpec.Entry.ROOF, TrackedSpec.Entry.NONE
            )
         )
         .loads("AP_25", "HE_25", "TOW", "M240", "SMOKE:8")
         .build();
      BRAT = Set.of("bart_left", "bart_lob", "bart_ritg", "bart_turret");
      M2A3_BRAT = M2A3.toBuilder()
         .identity("bradley", "m2a3_brat", "m2a3_brat", "bradley", "M2A3 Брэдли BRAT", "M2A3 Bradley BRAT", "IFV", "blue")
         .real(
            new TrackedSpec.RealData(
               33500.0,
               447.0,
               "Cummins VTA-903T (V8 diesel, 600 hp at 2600 rpm)",
               61.0,
               20.0,
               0.0,
               587.0,
               3,
               6,
               "docs/tracked-real-specs.md#m2a3-bradley-2000--bradleym2a3-m2a3-brat--bradleym2a3_brat"
            )
         )
         .mass(33500.0)
         .solids(() -> TrackedGeometry.load("m2a3_brat"))
         .armour(bradleyArmour(each(BRAT, 10.0, Map.of()), each(BRAT, 300.0, Map.of())))
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/bradley/m2a3_brat-body.obj",
               "ivf:objmodels/bb/bradley/m2a3_brat-turret.obj",
               "ivf:objmodels/bb/bradley/m2a3-link.obj",
               "ivf:textures/bb/bradley/m2a3-link.png",
               null,
               List.of("#"),
               Set.of(),
               List.of(new TrackedSpec.Extra("ivf:objmodels/bb/bradley/m2a3-tow.obj", new Vec3(1.11238, 0.69991, 0.5821), "tow_")),
               "bradley",
               BRADLEY_SHIFT
            )
         )
         .build();
      ArrayList<TrackedSpec.Wheel> wxx = new ArrayList<>();

      for (double z : new double[]{2.38303, 1.28303, 0.34553, -0.59197, -1.50447, -2.41697, -3.36072}) {
         wxx.add(new TrackedSpec.Wheel(0.50406, z, 0.41494, 0.43));
      }

      wxx.add(new TrackedSpec.Wheel(1.12281, -4.37775, 0.46787, 0.47));
      wxx.add(new TrackedSpec.Wheel(1.06895, 3.57594, 0.43569, 0.45));
      List<String> lx = names("lroller_%02d", 2, 3, 4, 5, 6, 7, 8, 9, 1);
      List<String> rx = names("rroller_%02d", 2, 3, 4, 5, 6, 7, 8, 9, 1);
      ABRAMS_GEAR = gear(
         wxx,
         7,
         false,
         1.72389,
         1.72389,
         0.31,
         36.0,
         0.356,
         0.047,
         0.3125,
         0.31,
         64.0,
         110.0,
         300.0,
         250.0,
         30.0,
         514000.0,
         0.25,
         81000.0,
         4700.0,
         Set.of(0, 1, 6),
         lx,
         rx
      );
      ABRAMS_RING = new Vec3(-0.001886, 1.03501, 0.012012);
      ABRAMS_HATCHES = List.of(
         Bmp2Crew.hatch("hatch_driver", false, new Vec3(-0.453125, 1.70443, 2.02279), new Vec3(-3.707, -125.755, -6.795), 20),
         Bmp2Crew.hatch("hatch_commander", true, new Vec3(-0.638739, 2.31499, -1.30576), new Vec3(-100.0, 0.0, 0.0), 40),
         Bmp2Crew.hatch("hatch_gunner", true, new Vec3(0.273761, 1.99624, -0.937012), new Vec3(0.0, 0.0, 105.0), 40),
         Bmp2Crew.hatch("hatch_engine_top", false, new Vec3(0.0, 2.16875, -3.25), new Vec3(115.5, 0.0, 0.0), 40)
      );
      ABRAMS_SEATS = List.of(
         new TrackedSpec.Seat(new Vec3(0.0, 0.82, 2.33291), TrackedSpec.SeatRole.DRIVER, false, 0, 0.0, 0.26, 0.033, List.of(0)),
         new TrackedSpec.Seat(ABRAMS_RING.add(new Vec3(-0.62, 0.55, 0.05)), TrackedSpec.SeatRole.GUNNER, true, 1, 0.0, 0.0, 0.0, List.of(1)),
         new TrackedSpec.Seat(ABRAMS_RING.add(new Vec3(-0.657373, 0.982649, -0.8)), TrackedSpec.SeatRole.COMMANDER, true, 1, 0.0, 1.1, -0.33, List.of(1)),
         new TrackedSpec.Seat(ABRAMS_RING.add(new Vec3(0.569046, 0.421211, -0.610082)), TrackedSpec.SeatRole.LOADER, true, 2, 0.0, 1.33, -0.33, List.of(2))
      );
      HashSet<String> s = new HashSet<>();

      for (int i = 1; i <= 8; i++) {
         s.add("era_l_0" + i);
         s.add("era_r_0" + i);
      }

      for (int i = 1; i <= 3; i++) {
         s.add("era_l_" + i);
         s.add("era_r_" + i);
      }

      ARAT = Set.copyOf(s);
      M1A2 = new TrackedSpec.Builder()
         .identity("abrams", "m1a2", "m1a2", "abrams", "M1A2 SEP v2 Абрамс", "M1A2 SEP v2 Abrams", "MBT", "blue")
         .amphibious(false)
         .real(
            new TrackedSpec.RealData(
               64600.0,
               1120.0,
               "Honeywell AGT1500 (gas turbine, 1500 hp)",
               67.0,
               30.0,
               0.0,
               1909.0,
               4,
               0,
               "docs/tracked-real-specs.md#m1a2-sep-v2-abrams--abramsm1a2"
            )
         )
         .mass(64600.0)
         .solids(() -> TrackedGeometry.load("m1a2"))
         .engine(new Vec3(-0.06059, 1.38281, -3.71258), new Vec3(0.9, 0.5, 0.9), 3000.0)
         .hull(1400.0, 0.55)
         .gear(ABRAMS_GEAR)
         .drive(
            new TrackedSpec.Drive(
               18.61111111111111,
               8.333333333333334,
               1120000.0,
               0.7,
               200000.0,
               9.0,
               3.5,
               0.35,
               new FuelSpec(Fuel.DIESEL, 1909.0, 0.22, 38.0, 104.71975511965977, 0.0),
               1000.0,
               3000.0,
               18.61111111111111,
               0.05
            )
         )
         .turret(
            new TrackedSpec.Turret(
               ABRAMS_RING,
               new Vec3(0.023143, 1.35174, 1.51611),
               18000.0,
               2000.0,
               1200.0,
               "gun_mantlet|gun_breech",
               "gun_barrel",
               -10.0,
               20.0,
               40.0,
               25.0,
               25000.0,
               0.05,
               0.3,
               new Vec3(-0.02, 1.37, 6.8),
               new Vec3(-0.42, 1.515, 3.116),
               null,
               new double[]{900000.0, 350000.0, 300000.0},
               new double[]{3000000.0, 300000.0, 200000.0}
            )
         )
         .armour(
            new TrackedSpec.Armour(
               580.0,
               70.0,
               40.0,
               40.0,
               30.0,
               950.0,
               300.0,
               60.0,
               40.0,
               100.0,
               40.0,
               750.0,
               1400.0,
               each(ARAT, 15.0, Map.of("side_plate_l", 30.0, "side_plate_r", 30.0)),
               each(ARAT, 300.0, Map.of("side_plate_l", 60.0, "side_plate_r", 60.0)),
               true
            )
         )
         .optics(
            new TrackedSpec.Optics(
               Map.of(0, new Vec3(0.0, 1.85, 2.3)), new Vec3(0.023143, 1.35174, 1.51611), new Vec3(-1.05891, 2.03058, 1.35028), new Vec3(-0.89, 3.06, 0.4)
            )
         )
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/abrams/m1a2-body.obj",
               "ivf:objmodels/bb/abrams/m1a2-turret.obj",
               "ivf:objmodels/bb/abrams/m1a2-link.obj",
               "ivf:textures/bb/abrams/m1a2-link.png",
               null,
               List.of("#"),
               Set.of(),
               List.of(),
               "abrams"
            )
         )
         .crew(ABRAMS_SEATS, ABRAMS_HATCHES, List.of(TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF, TrackedSpec.Entry.NONE))
         .loads("APFSDS_120", "HEAT_120", "M240:10000", "SMOKE:12")
         .roofGuns(
            new TrackedSpec.RoofGun(2, new Vec3(-0.891864, 3.00874, 0.307988), new Vec3(-0.890191, 2.982066, 2.050488), -20.0, 60.0, "M2HB", true),
            new TrackedSpec.RoofGun(3, new Vec3(0.97464, 2.34942, -0.59624), new Vec3(1.6484, 2.3676, 0.0885), -10.0, 45.0, "M240_LOADER")
         )
         .build();
      ArrayList<TrackedSpec.Wheel> wxxx = new ArrayList<>();

      for (double z : new double[]{2.85954, 1.85954, 0.73454, -0.26546, -1.26546, -2.26546}) {
         wxxx.add(new TrackedSpec.Wheel(0.40625, z, 0.34375, 0.37774));
      }

      wxxx.add(new TrackedSpec.Wheel(1.03125, -3.03125, 0.28125, 0.39775));
      wxxx.add(new TrackedSpec.Wheel(0.96875, 3.85954, 0.34375, 0.37774));
      T64_GEAR = gear(
         wxxx,
         6,
         false,
         1.71875,
         1.72166,
         0.235,
         25.0,
         0.312,
         0.078,
         0.234,
         0.235,
         70.0,
         80.0,
         230.0,
         170.0,
         35.0,
         330000.0,
         0.18,
         52000.0,
         3000.0,
         Set.of(0, 1, 5),
         names("w%d", 1, 2, 3, 4, 5, 6, 7, 8),
         names("wr%d", 1, 2, 3, 4, 5, 6, 7, 8)
      );
      T64_RING = new Vec3(0.0, 1.77993, 0.0);
      T64_HATCHES = List.of(
         Bmp2Crew.hatch("h1", false, new Vec3(-0.4258, 1.77087, 1.94143), new Vec3(0.0, -89.0, 0.0), 20),
         Bmp2Crew.hatch("h2", true, new Vec3(0.62124, 0.77831, -0.17833), new Vec3(90.0, -33.0, 0.0), 22),
         Bmp2Crew.hatch("h3", true, new Vec3(-0.74001, 0.96508, -0.2137), new Vec3(90.0, 0.0, 0.0), 22)
      );
      T64_SEATS = List.of(
         new TrackedSpec.Seat(new Vec3(-0.01555, 0.75636, 1.7565), TrackedSpec.SeatRole.DRIVER, false, 0, 0.0, 0.68, 0.0, List.of(0)),
         new TrackedSpec.Seat(T64_RING.add(new Vec3(0.62604, -0.31808, -0.33048)), TrackedSpec.SeatRole.GUNNER, true, 1, 0.0, 0.85, 0.0, List.of(1)),
         new TrackedSpec.Seat(T64_RING.add(new Vec3(-0.62691, -0.31808, -0.33048)), TrackedSpec.SeatRole.COMMANDER, true, 2, 0.0, 1.03, 0.0, List.of(2))
      );
      NSVT_MOUNT = new Vec3(-0.70001, 0.96131, 0.0);
      NSVT_PIVOT = NSVT_MOUNT.add(new Vec3(0.0202, 0.43612, 0.33309));
      NSVT_MUZZLE = NSVT_MOUNT.add(new Vec3(0.0202, 0.43612, 1.82195));
      T64_OPTICS = new TrackedSpec.Optics(
         Map.of(0, new Vec3(0.0, 1.85, 2.2)), new Vec3(0.0201, 0.20839, 1.47646), new Vec3(0.5, 0.95, 0.75), new Vec3(-0.5, 1.15, -0.05)
      );
      T64B = new TrackedSpec.Builder()
         .identity("t64", "t64b", "t64b", "t64", "Т-64Б (обр. 1981)", "T-64B (1981)", "MBT", "blue")
         .amphibious(false)
         .real(
            new TrackedSpec.RealData(
               39500.0,
               515.0,
               "5TDF (5-cylinder two-stroke opposed-piston diesel, 700 hp at 2800 rpm)",
               60.5,
               4.4,
               0.0,
               1270.0,
               3,
               0,
               "docs/R145-QMP-PORT-PROGRESS.md#t-64b-1981--t64t64b"
            )
         )
         .mass(39500.0)
         .solids(() -> TrackedGeometry.load("t64b"))
         .engine(new Vec3(0.0, 1.0, -2.6), new Vec3(0.85, 0.35, 0.7), 1040.0)
         .hull(900.0, 0.6)
         .gear(T64_GEAR)
         .drive(
            new TrackedSpec.Drive(
               16.805555555555554,
               1.2222222222222223,
               515000.0,
               0.78,
               124000.0,
               9.0,
               3.5,
               0.3,
               new FuelSpec(Fuel.DIESEL, 1270.0, 0.37, 9.0, 83.77580409572782, 0.0),
               800.0,
               2800.0,
               16.805555555555554,
               0.05
            )
         )
         .turret(t64Turret(9500.0, -6.0, 14.0, 20.0))
         .armour(new TrackedSpec.Armour(305.0, 80.0, 45.0, 20.0, 20.0, 400.0, 200.0, 70.0, 40.0, 60.0, 30.0, 450.0, 500.0, Map.of(), Map.of(), true))
         .optics(T64_OPTICS)
         .model(t64Model("t64b"))
         .crew(T64_SEATS, T64_HATCHES, List.of(TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF))
         .loads("APFSDS_125:10", "HEAT_125:8", "HE_125:14", "KOBRA:4", "PKT:1250", "SMOKE:8")
         .roofGuns(new TrackedSpec.RoofGun(2, NSVT_PIVOT, NSVT_MUZZLE, -5.0, 75.0, "NSVT", true))
         .build();
      T64_KONTAKT = Set.of("k1", "k2", "kontakt2", "fronterab1", "k2r", "k3r", "k4r");
      T64BV = T64B.toBuilder()
         .identity("t64", "t64bv", "t64bv", "t64", "Т-64БВ (обр. 2017)", "T-64BV (2017)", "MBT", "blue")
         .real(
            new TrackedSpec.RealData(
               42400.0,
               515.0,
               "5TDF (5-cylinder two-stroke opposed-piston diesel, 700 hp at 2800 rpm)",
               60.5,
               4.4,
               0.0,
               1270.0,
               3,
               0,
               "docs/R145-QMP-PORT-PROGRESS.md#t-64bv-2017--t64t64bv"
            )
         )
         .mass(42400.0)
         .solids(() -> TrackedGeometry.load("t64bv"))
         .drive(
            new TrackedSpec.Drive(
               16.805555555555554,
               1.2222222222222223,
               515000.0,
               0.78,
               133000.0,
               9.0,
               3.5,
               0.3,
               new FuelSpec(Fuel.DIESEL, 1270.0, 0.37, 9.0, 83.77580409572782, 0.0),
               800.0,
               2800.0,
               16.805555555555554,
               0.05
            )
         )
         .turret(t64Turret(10000.0, -5.0, 15.0, 20.0))
         .armour(
            new TrackedSpec.Armour(
               385.0,
               80.0,
               45.0,
               20.0,
               20.0,
               450.0,
               200.0,
               70.0,
               40.0,
               60.0,
               30.0,
               530.0,
               520.0,
               each(T64_KONTAKT, 15.0, Map.of()),
               each(T64_KONTAKT, 280.0, Map.of()),
               true
            )
         )
         .model(t64Model("t64bv"))
         .build();
      NOZH = Set.of("nozh", "nozhl", "nozhR", "er2", "er3", "eratopb");
      T64BM2 = T64B.toBuilder()
         .identity("t64", "t64bm2", "t64bm2", "t64", "Т-64БМ2 «Булат» (обр. 2021)", "T-64BM2 Bulat (2021)", "MBT", "blue")
         .real(
            new TrackedSpec.RealData(
               45000.0,
               735.0,
               "6TD-1 (6-cylinder two-stroke opposed-piston diesel, 1000 hp at 2600 rpm)",
               65.0,
               4.4,
               0.0,
               1270.0,
               3,
               0,
               "docs/R145-QMP-PORT-PROGRESS.md#t-64bm2-bulat-2021--t64t64bm2"
            )
         )
         .mass(45000.0)
         .solids(() -> TrackedGeometry.load("t64bm2"))
         .engine(new Vec3(0.0, 1.0, -2.6), new Vec3(0.85, 0.35, 0.7), 1180.0)
         .drive(
            new TrackedSpec.Drive(
               18.055555555555554,
               1.2222222222222223,
               735000.0,
               0.78,
               141000.0,
               9.0,
               3.5,
               0.3,
               new FuelSpec(Fuel.DIESEL, 1270.0, 0.37, 10.0, 83.77580409572782, 0.0),
               800.0,
               2600.0,
               18.055555555555554,
               0.05
            )
         )
         .turret(t64Turret(11000.0, -5.0, 15.0, 20.0))
         .armour(
            new TrackedSpec.Armour(
               385.0,
               80.0,
               45.0,
               20.0,
               20.0,
               450.0,
               200.0,
               70.0,
               40.0,
               60.0,
               30.0,
               530.0,
               520.0,
               each(NOZH, 120.0, Map.of("resh1", 4.0, "resh2", 4.0)),
               each(NOZH, 450.0, Map.of("resh1", 250.0, "resh2", 250.0)),
               true
            )
         )
         .model(t64Model("t64bm2"))
         .loads("APFSDS_125:12", "HEAT_125:6", "HE_125:14", "KOMBAT:4", "PKT:1250", "SMOKE:8")
         .build();
      ArrayList<TrackedSpec.Wheel> wxxxx = new ArrayList<>();

      for (double z : new double[]{2.70625, 1.71875, 0.68125, -0.2875, -1.3375, -2.4}) {
         wxxxx.add(new TrackedSpec.Wheel(0.28125, z, 0.46875, 0.50676));
      }

      wxxxx.add(new TrackedSpec.Wheel(0.69688, -3.15625, 0.23438, 0.34268));

      for (double z : new double[]{-1.87, 0.2, 2.21}) {
         wxxxx.add(new TrackedSpec.Wheel(1.03, z, 0.08, 0.11));
      }

      wxxxx.add(new TrackedSpec.Wheel(0.725, 3.68125, 0.25, 0.35355));
      List<String> lxx = names("w%d", 1, 2, 3, 4, 5, 6, 7);
      lxx.addAll(List.of("", "", ""));
      lxx.add("w8");
      List<String> rxx = names("wr%d", 1, 2, 3, 4, 5, 6, 7);
      rxx.addAll(List.of("", "", ""));
      rxx.add("wr8");
      T84_GEAR = gear(
         wxxxx,
         6,
         false,
         1.75,
         1.72166,
         0.235,
         25.0,
         0.312,
         0.078,
         0.234,
         0.235,
         70.0,
         150.0,
         260.0,
         190.0,
         35.0,
         400000.0,
         0.2,
         64000.0,
         3700.0,
         Set.of(0, 1, 5),
         lxx,
         rxx
      );
      T84_RING = new Vec3(-0.06655, 1.69625, 0.0);
      T84 = new TrackedSpec.Builder()
         .identity("t84", "t84oplot", "t84oplot", "t84", "Т-84 «Оплот» (обр. 2009)", "BM Oplot T-84 (2009)", "MBT", "blue")
         .amphibious(false)
         .real(
            new TrackedSpec.RealData(
               51000.0,
               882.0,
               "6TD-2E (6-cylinder two-stroke opposed-piston diesel, 1200 hp at 2600 rpm)",
               70.0,
               31.0,
               0.0,
               1145.0,
               3,
               0,
               "docs/R145-QMP-PORT-PROGRESS.md#bm-oplot-t-84-2009--t84t84oplot"
            )
         )
         .mass(51000.0)
         .solids(() -> TrackedGeometry.load("t84oplot"))
         .engine(new Vec3(0.0, 0.95, -3.3), new Vec3(0.95, 0.35, 0.8), 1200.0)
         .hull(1100.0, 0.58)
         .gear(T84_GEAR)
         .drive(
            new TrackedSpec.Drive(
               19.444444444444443,
               8.61111111111111,
               882000.0,
               0.75,
               160000.0,
               9.0,
               3.5,
               0.35,
               new FuelSpec(Fuel.DIESEL, 1145.0, 0.37, 12.0, 83.77580409572782, 0.0),
               800.0,
               2600.0,
               19.444444444444443,
               0.05
            )
         )
         .turret(
            new TrackedSpec.Turret(
               T84_RING,
               new Vec3(0.0201, 0.20839, 1.47646),
               12500.0,
               1300.0,
               1200.0,
               "hu",
               "gun",
               -4.0,
               15.0,
               40.0,
               4.0,
               20000.0,
               0.05,
               0.3,
               new Vec3(0.006, 0.29, 7.74),
               new Vec3(-0.43305, 0.23084, 1.65689),
               null,
               new double[]{600000.0, 240000.0, 180000.0},
               new double[]{2000000.0, 200000.0, 120000.0}
            )
         )
         .armour(new TrackedSpec.Armour(600.0, 80.0, 45.0, 25.0, 20.0, 750.0, 250.0, 70.0, 45.0, 60.0, 30.0, 1000.0, 1150.0, Map.of(), Map.of(), true))
         .optics(
            new TrackedSpec.Optics(
               Map.of(0, new Vec3(0.0, 1.6, 2.25)), new Vec3(0.0201, 0.20839, 1.47646), new Vec3(0.45, 1.0, 0.65), new Vec3(-0.5, 1.25, 0.0)
            )
         )
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/t84/t84oplot-body.obj",
               "ivf:objmodels/bb/t84/t84oplot-turret.obj",
               "ivf:objmodels/bb/t84/t84-link.obj",
               "ivf:textures/bb/t84/t84-link.png",
               null,
               List.of("#", "ww"),
               Set.of(),
               List.of(new TrackedSpec.Extra("ivf:objmodels/bb/t84/t84oplot-nsvt.obj", NSVT_MOUNT, "nsvt_")),
               "t72"
            )
         )
         .crew(
            List.of(
               new TrackedSpec.Seat(new Vec3(0.0, 0.43753, 1.81881), TrackedSpec.SeatRole.DRIVER, false, 0, 0.0, 0.72, 0.0, List.of(0)),
               new TrackedSpec.Seat(T84_RING.add(new Vec3(0.62604, -0.31808, -0.33048)), TrackedSpec.SeatRole.GUNNER, true, 1, 0.0, 0.9, 0.0, List.of(1)),
               new TrackedSpec.Seat(T84_RING.add(new Vec3(-0.62691, -0.31808, -0.33048)), TrackedSpec.SeatRole.COMMANDER, true, 2, 0.0, 1.03, 0.0, List.of(2))
            ),
            List.of(
               Bmp2Crew.hatch("h3", false, new Vec3(-0.33946, 1.50051, 1.79836), new Vec3(0.0, -89.0, 0.0), 20),
               Bmp2Crew.hatch("h2", true, new Vec3(0.58095, 0.83527, -0.28638), new Vec3(90.0, 0.0, 0.0), 22),
               Bmp2Crew.hatch("h1", true, new Vec3(-0.74001, 0.96508, -0.2137), new Vec3(90.0, 0.0, 0.0), 22)
            ),
            List.of(TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF)
         )
         .entryWell(0.8)
         .loads("APFSDS_125:18", "HEAT_125:8", "HE_125:16", "KOMBAT:4", "PKT:1250", "SMOKE:12")
         .roofGuns(new TrackedSpec.RoofGun(2, NSVT_PIVOT, NSVT_MUZZLE, -3.0, 60.0, "NSVT:450", true))
         .build();
      ArrayList<TrackedSpec.Wheel> wxxxxx = new ArrayList<>();

      for (double z : new double[]{2.73235, 1.66985, 0.66985, -0.26765, -1.33015, -2.39265, -3.45515}) {
         wxxxxx.add(new TrackedSpec.Wheel(0.43261, z, 0.40659, 0.43575));
      }

      wxxxxx.add(new TrackedSpec.Wheel(1.02636, -4.42373, 0.3125, 0.44194));
      wxxxxx.add(new TrackedSpec.Wheel(0.99511, 3.54502, 0.34375, 0.48614));
      left = new ArrayList<>(List.of("w2", "w3", "w4", "w5", "w6", "ww6", "w7", "w8", "w1"));
      List<String> rxxx = names("wr%d", 2, 3, 4, 5, 6, 7, 8, 9, 1);
      LEOPARD_GEAR = gear(
         wxxxxx,
         7,
         false,
         1.65,
         1.65642,
         0.31,
         36.0,
         0.356,
         0.047,
         0.3125,
         0.31,
         70.0,
         110.0,
         300.0,
         250.0,
         30.0,
         495000.0,
         0.25,
         78000.0,
         4500.0,
         Set.of(0, 1, 2, 5, 6),
         left,
         rxxx
      );
      LEOPARD_RING = new Vec3(0.0, 1.8608, 0.0);
      LEOPARD2A6 = new TrackedSpec.Builder()
         .identity("leopard", "leopard2a6", "leopard2a6", "leopard", "Леопард 2A6", "Leopard 2A6", "MBT", "blue")
         .amphibious(false)
         .real(
            new TrackedSpec.RealData(
               62300.0,
               1100.0,
               "MTU MB 873 Ka-501 (V12 diesel, 1500 hp at 2600 rpm)",
               68.0,
               31.0,
               0.0,
               1160.0,
               4,
               0,
               "docs/R145-QMP-PORT-PROGRESS.md#leopard-2a6-2001--leopardleopard2a6"
            )
         )
         .mass(62300.0)
         .solids(() -> TrackedGeometry.load("leopard2a6"))
         .engine(new Vec3(0.0, 1.25, -4.0), new Vec3(0.9, 0.45, 0.9), 3000.0)
         .hull(1400.0, 0.55)
         .ballast(new Vec3(0.0, 0.62, 1.5), new Vec3(1.0, 0.16, 1.1), 9000.0)
         .gear(LEOPARD_GEAR)
         .drive(
            new TrackedSpec.Drive(
               18.88888888888889,
               8.61111111111111,
               1100000.0,
               0.7,
               193000.0,
               9.0,
               3.5,
               0.35,
               new FuelSpec(Fuel.DIESEL, 1160.0, 0.36, 14.0, 94.24777960769379, 0.0),
               900.0,
               2600.0,
               18.88888888888889,
               0.05
            )
         )
         .turret(
            new TrackedSpec.Turret(
               LEOPARD_RING,
               new Vec3(0.03261, 0.52287, 1.30416),
               19000.0,
               2000.0,
               1400.0,
               "main_gun",
               "turr_2a5",
               -9.0,
               20.0,
               40.0,
               25.0,
               26000.0,
               0.05,
               0.34,
               new Vec3(0.03261, 0.52287, 8.37),
               new Vec3(0.2884, 0.61736, 3.08252),
               null,
               new double[]{900000.0, 350000.0, 300000.0},
               new double[]{3000000.0, 300000.0, 200000.0}
            )
         )
         .armour(new TrackedSpec.Armour(620.0, 80.0, 40.0, 40.0, 30.0, 900.0, 250.0, 60.0, 40.0, 100.0, 40.0, 700.0, 1200.0, Map.of(), Map.of(), true))
         .optics(
            new TrackedSpec.Optics(
               Map.of(0, new Vec3(-0.72, 1.95, 2.55)), new Vec3(0.03261, 0.52287, 1.30416), new Vec3(-0.7, 1.36, 1.8), new Vec3(-0.55, 1.62, 0.2)
            )
         )
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/leopard/leopard2a6-body.obj",
               "ivf:objmodels/bb/leopard/leopard2a6-turret.obj",
               "ivf:objmodels/bb/leopard/leopard2a6-link.obj",
               "ivf:textures/bb/leopard/leopard2a6-link.png",
               null,
               List.of("#"),
               Set.of(),
               List.of(),
               "leopard"
            )
         )
         .crew(
            List.of(
               new TrackedSpec.Seat(new Vec3(-0.72053, 0.86166, 1.85677), TrackedSpec.SeatRole.DRIVER, false, 0, 0.0, 0.7, 0.0, List.of(0)),
               new TrackedSpec.Seat(LEOPARD_RING.add(new Vec3(-0.67693, -0.34245, 0.29451)), TrackedSpec.SeatRole.GUNNER, true, 1, 0.0, 0.0, 0.0, List.of(1)),
               new TrackedSpec.Seat(
                  LEOPARD_RING.add(new Vec3(-0.67693, -0.27976, -0.40183)), TrackedSpec.SeatRole.COMMANDER, true, 1, 0.0, 1.3, -0.2, List.of(1)
               ),
               new TrackedSpec.Seat(LEOPARD_RING.add(new Vec3(0.59089, -0.76893, -0.58722)), TrackedSpec.SeatRole.LOADER, true, 2, 0.0, 1.75, -0.15, List.of(2))
            ),
            List.of(
               Bmp2Crew.hatch("heth_meh", false, new Vec3(-1.375, 1.91, 1.762), new Vec3(0.0, -90.0, 0.0), 20),
               Bmp2Crew.hatch("com_2a6", true, new Vec3(-0.75777, 1.31342, -0.92883), new Vec3(-90.0, 0.0, 0.0), 22),
               Bmp2Crew.hatch("gun_2a6", true, new Vec3(0.75743, 1.31342, -0.92883), new Vec3(-90.0, 0.0, 0.0), 22)
            ),
            List.of(TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF)
         )
         .loads("DM53:24", "DM12:10", "DM11:8", "M240:4750", "SMOKE:16")
         .build();
      ArrayList<TrackedSpec.Wheel> wxxxxxx = new ArrayList<>();

      for (double z : new double[]{1.52599, 0.43224, -0.58339, -1.52089, -2.45839}) {
         wxxxxxx.add(new TrackedSpec.Wheel(0.30469, z, 0.39062, 0.44194));
      }

      wxxxxxx.add(new TrackedSpec.Wheel(0.77344, -3.08339, 0.19531, 0.27621));

      for (double z : new double[]{-1.98964, -1.05214, -0.03651, 0.97911}) {
         wxxxxxx.add(new TrackedSpec.Wheel(1.08594, z, 0.11719, 0.16573));
      }

      wxxxxxx.add(new TrackedSpec.Wheel(0.85156, 2.30724, 0.39062, 0.44194));
      List<String> lxxx = List.of("wheel12", "wheel13", "wheel14", "wheel15", "wheel16", "wheelr2", "wr1", "wr2", "wr4", "wr3", "wheel11");
      List<String> rxxxx = List.of("wheelr12", "wheelr13", "wheelr16", "wheelr15", "wheelr17", "wheel2", "w1", "w2", "w3", "w4", "wheel11r");
      BMD4_GEAR = gear(
         wxxxxxx,
         5,
         false,
         1.71875,
         1.69459,
         0.2,
         7.0,
         0.176343,
         0.078125,
         0.3125,
         0.285,
         70.0,
         50.0,
         110.0,
         90.0,
         10.0,
         140000.0,
         0.15,
         18000.0,
         1000.0,
         Set.of(0, 1, 4),
         lxxx,
         rxxxx
      );
      BMD4_RING = new Vec3(0.0, 1.96766, 0.221);
      BMD4M = new TrackedSpec.Builder()
         .identity("bmd4", "bmd4m", "bmd4m", "bmd4", "БМД-4М (обр. 2015)", "BMD-4M (2015)", "IFV", "red")
         .amphibious(true)
         .real(
            new TrackedSpec.RealData(
               13500.0,
               368.0,
               "2V-06-2S (6-cylinder opposed-piston diesel, 500 hp)",
               70.0,
               20.0,
               10.0,
               450.0,
               3,
               5,
               "docs/R145-QMP-PORT-PROGRESS.md#bmd-4m-2015--bmd4bmd4m"
            )
         )
         .mass(13500.0)
         .solids(() -> TrackedGeometry.load("bmd4m"))
         .engine(new Vec3(0.0, 1.05, -2.6), new Vec3(0.75, 0.35, 0.6), 900.0)
         .hull(450.0, 0.7)
         .gear(BMD4_GEAR)
         .drive(
            new TrackedSpec.Drive(
               19.444444444444443,
               5.555555555555555,
               368000.0,
               0.8,
               55000.0,
               7.0,
               4.0,
               0.4,
               new FuelSpec(Fuel.DIESEL, 450.0, 0.4, 6.0, 83.77580409572782, 0.0),
               800.0,
               2600.0,
               19.444444444444443,
               0.045
            )
         )
         .turret(
            new TrackedSpec.Turret(
               BMD4_RING,
               new Vec3(-0.02606, 0.35147, 0.92878),
               2200.0,
               450.0,
               60.0,
               "bazeturr",
               "autocanon",
               -6.0,
               60.0,
               30.0,
               10.0,
               5000.0,
               0.05,
               0.05,
               new Vec3(0.17688, 0.31617, 4.38906),
               new Vec3(0.36699, 0.36687, 1.32757),
               null,
               new double[]{60000.0, 24000.0, 16000.0},
               new double[]{240000.0, 24000.0, 20000.0},
               new Vec3(-0.02209, 0.28348, 3.88287),
               false
            )
         )
         .armour(new TrackedSpec.Armour(20.0, 12.0, 10.0, 7.0, 7.0, 23.0, 14.0, 10.0, 8.0, 15.0, 12.0, 20.0, 23.0, Map.of(), Map.of(), false))
         .optics(
            new TrackedSpec.Optics(Map.of(0, new Vec3(0.035, 2.02, 2.1)), new Vec3(0.42, 0.62, 0.75), new Vec3(0.42, 0.62, 0.67), new Vec3(-0.5, 1.0, -0.1))
         )
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/bmd4/bmd4m-body.obj",
               "ivf:objmodels/bb/bmd4/bmd4m-turret.obj",
               "ivf:objmodels/bb/bmd4/bmd4m-link.obj",
               "ivf:textures/bb/bmd4/bmd4m-link.png",
               null,
               List.of("#"),
               Set.of(),
               List.of(),
               "bmp2"
            )
         )
         .crew(
            List.of(
               new TrackedSpec.Seat(new Vec3(0.03484, 0.89607, 1.5726), TrackedSpec.SeatRole.DRIVER, false, 0, 0.0, 0.6, 0.0, List.of(0)),
               new TrackedSpec.Seat(BMD4_RING.add(new Vec3(0.72487, -0.45686, -0.39176)), TrackedSpec.SeatRole.GUNNER, true, 1, 0.0, 0.8, 0.0, List.of(1)),
               new TrackedSpec.Seat(BMD4_RING.add(new Vec3(-0.53563, -0.45686, -0.39176)), TrackedSpec.SeatRole.COMMANDER, true, 2, 0.0, 0.8, 0.0, List.of(2)),
               new TrackedSpec.Seat(new Vec3(1.02226, 0.89607, 1.51783), TrackedSpec.SeatRole.PASSENGER, false, 4, 0.0, 0.6, 0.0, List.of(4)),
               new TrackedSpec.Seat(new Vec3(-1.02226, 0.89607, 1.51783), TrackedSpec.SeatRole.PASSENGER, false, 3, 0.0, 0.6, 0.0, List.of(3)),
               new TrackedSpec.Seat(new Vec3(0.4569, 0.91513, -1.45439), TrackedSpec.SeatRole.PASSENGER, false, 5, 0.0, 0.0, 0.0, List.of(5)),
               new TrackedSpec.Seat(new Vec3(-0.42167, 0.91513, -1.45439), TrackedSpec.SeatRole.PASSENGER, false, 5, 0.0, 0.0, 0.0, List.of(5)),
               new TrackedSpec.Seat(new Vec3(1.01033, 0.91513, -1.17795), TrackedSpec.SeatRole.PASSENGER, false, 5, 0.0, 0.0, 0.0, List.of(5)),
               new TrackedSpec.Seat(new Vec3(-1.01033, 0.91513, -1.17795), TrackedSpec.SeatRole.PASSENGER, false, 5, 0.0, 0.0, 0.0, List.of(5))
            ),
            List.of(
               Bmp2Crew.hatch("hatch_mex", false, new Vec3(-0.4347, 1.96546, 1.94149), new Vec3(0.0, -90.0, 0.0), 10),
               Bmp2Crew.hatch("hatch1", true, new Vec3(0.67898, 0.71037, -0.12022), new Vec3(100.0, 0.0, 0.0), 20),
               Bmp2Crew.hatch("hatch2", true, new Vec3(-0.66212, 0.71037, -0.12022), new Vec3(100.0, 0.0, 0.0), 20),
               Bmp2Crew.hatch("hatch_1", false, new Vec3(-1.00156, 1.96546, 1.41846), new Vec3(-90.0, 0.0, 0.0), 10),
               Bmp2Crew.hatch("hatch_2", false, new Vec3(1.00156, 1.96546, 1.41846), new Vec3(-90.0, 0.0, 0.0), 10),
               Bmp2Crew.hatch("hatch_des", false, new Vec3(0.0, 1.91541, -1.09033), new Vec3(100.0, 0.0, 0.0), 10),
               Bmp2Crew.hatch("dvigun", false, new Vec3(0.0, 1.16419, -3.64883), new Vec3(-160.0, 0.0, 0.0), 20)
            ),
            List.of(
               TrackedSpec.Entry.ROOF,
               TrackedSpec.Entry.ROOF,
               TrackedSpec.Entry.ROOF,
               TrackedSpec.Entry.ROOF,
               TrackedSpec.Entry.ROOF,
               TrackedSpec.Entry.ROOF,
               TrackedSpec.Entry.NONE
            )
         )
         .loads("OF_100:34", "ARKAN:4", "AP_2A72:150", "HE_2A72:350", "PKT:2000", "SMOKE:6")
         .build();
      BMP2M_RING = new Vec3(0.0, 2.19151, -0.08813);
      TrackedSpec.Turret t = BMP2.turret();
      Vec3 shift = BMP2M_RING.subtract(t.ring());
      List<TrackedSpec.Seat> seatsxx = BMP2.seats()
         .stream()
         .map(
            sx -> sx.turret() ? new TrackedSpec.Seat(sx.position().add(shift), sx.role(), true, sx.hatch(), sx.yaw(), sx.lift(), sx.shift(), sx.entries()) : sx
         )
         .toList();
      List<TrackedSpec.Entry> entriesx = IntStream.range(0, BMP2.hatches().size()).mapToObj(BMP2::entry).toList();
      BMP2M = BMP2.toBuilder()
         .identity("bmp2", "bmp2m", "bmp2m", "bmp2m", "БМП-2М «Бережок»", "BMP-2M Berezhok", "IFV", "red")
         .amphibious(true)
         .real(
            new TrackedSpec.RealData(
               14700.0,
               221.0,
               "UTD-20S1 (V6 diesel, 300 hp at 2600 rpm)",
               65.0,
               10.6,
               7.0,
               462.0,
               3,
               7,
               "docs/R145-QMP-PORT-PROGRESS.md#bmp-2m-berezhok--bmp2bmp2m"
            )
         )
         .mass(14700.0)
         .solids(() -> TrackedGeometry.load("bmp2m"))
         .turret(
            new TrackedSpec.Turret(
               BMP2M_RING,
               t.pivot(),
               1150.0,
               t.cradleMass(),
               t.barrelMass(),
               t.cradleMesh(),
               t.barrelMesh(),
               t.depression(),
               t.elevation(),
               t.traverseRate(),
               t.elevationRate(),
               t.recoilImpulse(),
               t.recoilTime(),
               t.recoilTravel(),
               t.muzzle(),
               t.coaxMuzzle(),
               new Vec3(1.40368, 0.49681, 0.80614),
               t.yawServo(),
               t.pitchServo(),
               new Vec3(0.19946, 0.78097, 0.07241),
               true
            )
         )
         .armour(
            new TrackedSpec.Armour(
               19.0,
               16.0,
               16.0,
               7.0,
               7.0,
               23.0,
               16.0,
               10.0,
               8.0,
               15.0,
               12.0,
               19.0,
               23.0,
               Map.of("nullnude", 2.0, "nullnude_1", 2.0, "kornet_konkurs", 3.0, "ags_ags", 5.0),
               Map.of(),
               false
            )
         )
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/bmp2/bmp2m-body.obj",
               "ivf:objmodels/bb/bmp2/bmp2m-turret.obj",
               "ivf:objmodels/bb/bmp2/bmp2-link.obj",
               "ivf:textures/bb/bmp2/bmp2-link.png",
               List.of("ivf:objmodels/bb/bmp2/steel-pad-0.obj", "ivf:objmodels/bb/bmp2/steel-pad-1.obj"),
               List.of("#"),
               Set.of(),
               List.of(
                  new TrackedSpec.Extra("ivf:objmodels/bb/bmp2/bmp2m-kornet.obj", new Vec3(0.0, 0.36354, 0.21538), "kornet_"),
                  new TrackedSpec.Extra("ivf:objmodels/bb/bmp2/bmp2m-ags.obj", new Vec3(0.19946, 0.78097, -0.86357), "ags_")
               ),
               "bmp2"
            )
         )
         .crew(seatsxx, BMP2.hatches(), entriesx)
         .loads("AP", "HE", "AGS30:300", "PKT", "SMOKE", "KORNET:4")
         .build();
      TOS1A = new TrackedSpec.Builder()
         .identity("t72", "tos1a", "tos1a", "tos1a", "ТОС-1А «Солнцепёк»", "TOS-1A Solntsepyok", "MLRS", "red")
         .amphibious(false)
         .real(
            new TrackedSpec.RealData(
               45300.0,
               618.0,
               "V-84MS (V12 diesel, 840 hp at 2000 rpm)",
               60.0,
               4.0,
               0.0,
               1200.0,
               3,
               0,
               "docs/R145-QMP-PORT-PROGRESS.md#round-145g-2a45m-sprut-b-and-tos-1a-solntsepyok"
            )
         )
         .mass(45300.0)
         .solids(() -> TrackedGeometry.load("tos1a"))
         .engine(new Vec3(-0.24, 1.0, -2.45), new Vec3(0.85, 0.35, 0.7), 1000.0)
         .hull(900.0, 0.6)
         .gear(T72_GEAR)
         .drive(
            new TrackedSpec.Drive(
               16.666666666666668,
               1.1111111111111112,
               618000.0,
               0.78,
               130000.0,
               9.0,
               3.5,
               0.3,
               new FuelSpec(Fuel.DIESEL, 1200.0, 0.38, 10.0, 73.30382858376183, 0.0),
               700.0,
               2000.0,
               16.666666666666668,
               0.05
            )
         )
         .turret(
            new TrackedSpec.Turret(
               new Vec3(0.0, 1.85002, -0.39305),
               new Vec3(0.0, 0.25149, -3.09775),
               4000.0,
               3000.0,
               4150.0,
               "turr",
               "r1|r2|r3|r4|r5|r6|r7|r8|l1|l2|l3|l4|l5|l6|l7|l8|km1|km2|km3|km4|km5|km6|km7|km8",
               -5.0,
               45.0,
               46.0,
               46.0,
               500.0,
               0.05,
               0.0,
               TosPackage.muzzle(0),
               TosPackage.muzzle(0),
               null,
               new double[]{500000.0, 200000.0, 150000.0},
               new double[]{3.0E7, 3000000.0, 1000000.0}
            )
         )
         .armour(
            new TrackedSpec.Armour(
               380.0,
               80.0,
               40.0,
               20.0,
               20.0,
               20.0,
               15.0,
               10.0,
               10.0,
               10.0,
               30.0,
               490.0,
               20.0,
               each(KONTAKT, 15.0, T72_MESHES),
               each(KONTAKT, 280.0, Map.of()),
               true
            )
         )
         .optics(
            new TrackedSpec.Optics(Map.of(0, new Vec3(0.0, 1.8, 1.85)), new Vec3(0.0, 0.25149, -3.09775), new Vec3(1.6, 0.4, 0.6), new Vec3(-0.573, 0.75, -0.3))
         )
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/tos1a/tos1a-body.obj",
               "ivf:objmodels/bb/tos1a/tos1a-turret.obj",
               "ivf:objmodels/bb/tos1a/tos1a-link.obj",
               "ivf:textures/bb/tos1a/tos1a-link.png",
               null,
               List.of("#"),
               Set.of("#frontl", "#frontr", "#k1L1", "#k1L2", "#k1L4", "#k1R1", "#k1R2", "#k1R3", "#k1front"),
               List.of(),
               "t72"
            )
         )
         .crew(
            List.of(
               new TrackedSpec.Seat(new Vec3(0.0, 0.72502, 1.50001), TrackedSpec.SeatRole.DRIVER, false, 0, 0.0, 0.65, 0.0, List.of(0)),
               new TrackedSpec.Seat(new Vec3(0.59334, 0.82898, -0.89121), TrackedSpec.SeatRole.GUNNER, true, 1, 0.0, 0.0, 0.0, List.of(0)),
               new TrackedSpec.Seat(new Vec3(-0.59334, 0.82898, -0.89121), TrackedSpec.SeatRole.COMMANDER, true, 1, 0.0, 0.0, 0.0, List.of(0))
            ),
            List.of(
               T72_HATCHES.get(0),
               Bmp2Crew.hatch("hatchtui", true, new Vec3(-0.1804, 0.34613, -0.28793), new Vec3(0.0, 0.0, -70.0), 20),
               T72_HATCHES.get(3),
               T72_HATCHES.get(4)
            ),
            List.of(TrackedSpec.Entry.ROOF, TrackedSpec.Entry.NONE, TrackedSpec.Entry.NONE, TrackedSpec.Entry.NONE)
         )
         .loads("TOS_220:24")
         .build();
      ArrayList<TrackedSpec.Wheel> wxxxxxxx = new ArrayList<>();

      for (double z : new double[]{2.535, 1.76775, 1.0005, 0.23325, -0.534, -1.30125, -2.0685}) {
         wxxxxxxx.add(new TrackedSpec.Wheel(0.46125, z, 0.37125, 0.386));
      }

      wxxxxxxx.add(new TrackedSpec.Wheel(0.72, -3.03, 0.3075, 0.32));
      wxxxxxxx.add(new TrackedSpec.Wheel(0.7875, 3.57, 0.315, 0.328));
      List<String> lxxxx = names("wheel%dl", 1, 2, 3, 4, 5, 6, 7);
      lxxxx.add("idlerl");
      lxxxx.add("sprocketl");
      List<String> rxxxxx = names("wheel%dr", 1, 2, 3, 4, 5, 6, 7);
      rxxxxx.add("idlerr");
      rxxxxx.add("sprocketr");
      CV90_GEAR = gear(
         wxxxxxxx,
         7,
         true,
         1.5225,
         1.5,
         0.17612,
         9.0,
         0.345,
         0.09,
         0.2175,
         0.17612,
         60.0,
         60.0,
         120.0,
         180.0,
         20.0,
         262000.0,
         0.2,
         40000.0,
         2300.0,
         Set.of(0, 1, 5, 6),
         lxxxx,
         rxxxxx
      );
      CV90_RING = new Vec3(0.0, 2.025, -0.3);
      HashMap<String, Double> m = new HashMap<>();

      for (String sx : List.of("side_l", "side_r")) {
         m.put(sx, 15.0);
      }

      for (String sx : List.of("stowage_l", "stowage_r", "tail", "lights_l", "lights_r")) {
         m.put(sx, 4.0);
      }

      for (String sx : List.of("mudflap_l", "mudflap_r", "rear_rack")) {
         m.put(sx, 2.0);
      }

      for (String sx : List.of("smoke_l", "smoke_r")) {
         m.put(sx, 4.0);
      }

      for (String sx : List.of("driver_periscopes", "coax_and_lamp", "sight_com", "sight_gun")) {
         m.put(sx, 8.0);
      }

      for (String sx : List.of("hatch_rim_com", "hatch_rim_gun")) {
         m.put(sx, 12.0);
      }

      m.put("spare_tracks", 20.0);
      CV90_MESHES = Map.copyOf(m);
      ArrayList<TrackedSpec.Seat> seatsxxx = new ArrayList<>();
      seatsxxx.add(new TrackedSpec.Seat(new Vec3(0.7125, 1.05, 1.24), TrackedSpec.SeatRole.DRIVER, false, 0, 0.0, 0.5, 0.24, List.of(0)));
      seatsxxx.add(new TrackedSpec.Seat(CV90_RING.add(new Vec3(0.5775, -0.525, -0.2)), TrackedSpec.SeatRole.GUNNER, true, 1, 0.0, 1.0, 0.0, List.of(1)));
      seatsxxx.add(new TrackedSpec.Seat(CV90_RING.add(new Vec3(-0.5775, -0.525, -0.2)), TrackedSpec.SeatRole.COMMANDER, true, 2, 0.0, 1.0, 0.0, List.of(2)));

      for (double z : new double[]{-1.68, -2.1, -2.52, -2.94}) {
         seatsxxx.add(new TrackedSpec.Seat(new Vec3(0.92, 1.215, z), TrackedSpec.SeatRole.PASSENGER, false, 3, -90.0, 0.0, 0.0, List.of(3)));
      }

      for (double z : new double[]{-1.8, -2.34, -2.88}) {
         seatsxxx.add(new TrackedSpec.Seat(new Vec3(-0.92, 1.215, z), TrackedSpec.SeatRole.PASSENGER, false, 3, 90.0, 0.0, 0.0, List.of(3)));
      }

      CV90_SEATS = List.copyOf(seatsxxx);
      CV9035 = new TrackedSpec.Builder()
         .identity("cv90", "cv9035", "cv9035", "cv90", "CV9035NL", "CV9035NL", "IFV", "blue")
         .amphibious(false)
         .real(
            new TrackedSpec.RealData(
               35000.0, 595.0, "Scania 16 l V8 (diesel, 810 hp)", 70.0, 43.0, 0.0, 940.0, 3, 7, "docs/R186-CV90-LECLERC-TRUCKS.md#cv9035nl"
            )
         )
         .mass(35000.0)
         .solids(() -> TrackedGeometry.load("cv9035"))
         .engine(new Vec3(-0.45, 1.05, 2.6), new Vec3(0.55, 0.4, 0.6), 1900.0)
         .hull(700.0, 0.62)
         .ballast(new Vec3(0.0, 0.7, -0.6), new Vec3(1.0, 0.12, 1.8), 5000.0)
         .gear(CV90_GEAR)
         .drive(
            new TrackedSpec.Drive(
               19.444444444444443,
               11.944444444444445,
               595000.0,
               0.75,
               112000.0,
               7.0,
               3.5,
               0.45,
               new FuelSpec(Fuel.DIESEL, 940.0, 0.36, 7.0, 73.30382858376183, 0.0),
               700.0,
               2200.0,
               19.444444444444443,
               0.05
            )
         )
         .turret(
            new TrackedSpec.Turret(
               CV90_RING,
               new Vec3(0.075, 0.45, 0.42),
               4500.0,
               450.0,
               220.0,
               "mantlet|gun_sight",
               "barrel",
               -8.0,
               37.0,
               50.0,
               40.0,
               700.0,
               0.05,
               0.07,
               new Vec3(0.075, 0.45, 4.27),
               new Vec3(0.6, 0.48, 1.3),
               null,
               new double[]{260000.0, 100000.0, 80000.0},
               new double[]{900000.0, 60000.0, 45000.0}
            )
         )
         .armour(
            new TrackedSpec.Armour(
               100.0, 35.0, 25.0, 20.0, 25.0, 80.0, 40.0, 25.0, 18.0, 30.0, 15.0, 150.0, 130.0, CV90_MESHES, Map.of("side_l", 25.0, "side_r", 25.0), false
            )
         )
         .optics(
            new TrackedSpec.Optics(
               Map.of(0, new Vec3(0.7125, 1.99, 2.23)), new Vec3(0.075, 0.45, 0.42), new Vec3(0.7125, 1.0, 0.42), new Vec3(-0.555, 1.11, 0.64)
            )
         )
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/cv90/cv9035-body.obj",
               "ivf:objmodels/bb/cv90/cv9035-turret.obj",
               "ivf:objmodels/bb/cv90/cv9035-link.obj",
               "ivf:textures/bb/cv90/cv9035-link.png",
               null,
               List.of("#"),
               Set.of(),
               List.of(),
               "bradley"
            )
         )
         .crew(
            CV90_SEATS,
            List.of(
               Bmp2Crew.hatch("hatch_driver", false, new Vec3(0.7125, 2.0475, 1.215), new Vec3(-85.0, 0.0, 0.0), 20),
               Bmp2Crew.hatch("hatch_gun", true, new Vec3(0.5625, 1.0125, -0.555), new Vec3(-90.0, 0.0, 0.0), 14),
               Bmp2Crew.hatch("hatch_com", true, new Vec3(-0.5625, 1.0125, -0.555), new Vec3(-90.0, 0.0, 0.0), 14),
               Bmp2Crew.hatch("ramp", false, new Vec3(0.0, 0.8025, -3.2475), new Vec3(-118.0, 0.0, 0.0), 60)
            ),
            List.of(TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF, TrackedSpec.Entry.REAR)
         )
         .loads("AP_35:80", "HE_35:120", "M240:460", "SMOKE:8")
         .build();
      ArrayList<TrackedSpec.Wheel> wxxxxxxxx = new ArrayList<>();

      for (double z : new double[]{2.5575, 1.5375, 0.525, -0.4875, -1.5, -2.55}) {
         wxxxxxxxx.add(new TrackedSpec.Wheel(0.5775, z, 0.4425, 0.46));
      }

      wxxxxxxxx.add(new TrackedSpec.Wheel(1.05, -3.42, 0.375, 0.385));
      wxxxxxxxx.add(new TrackedSpec.Wheel(0.99, 3.435, 0.33, 0.343));
      List<String> lxxxxx = names("wheel%dl", 1, 2, 3, 4, 5, 6);
      lxxxxx.add("sprocketl");
      lxxxxx.add("idlerl");
      List<String> rxxxxxx = names("wheel%dr", 1, 2, 3, 4, 5, 6);
      rxxxxxx.add("sprocketr");
      rxxxxxx.add("idlerr");
      LECLERC_GEAR = gear(
         wxxxxxxxx,
         6,
         false,
         1.59,
         1.575,
         0.19187,
         22.0,
         0.375,
         0.13875,
         0.2325,
         0.19187,
         60.0,
         120.0,
         300.0,
         250.0,
         30.0,
         540000.0,
         0.25,
         92000.0,
         9000.0,
         Set.of(0, 1, 4, 5),
         lxxxxx,
         rxxxxxx
      );
      LECLERC_RING = new Vec3(0.0, 2.025, 0.3375);
      HashMap<String, Double> mx = new HashMap<>();

      for (String sx : List.of("modules_l", "modules_r")) {
         mx.put(sx, 80.0);
      }

      for (String sx : List.of("skirt_l", "skirt_r")) {
         mx.put(sx, 20.0);
      }

      for (String sx : List.of(
         "rear_flap_l",
         "rear_flap_r",
         "lamps_l",
         "lamps_r",
         "nose_l",
         "nose_r",
         "exhaust",
         "tank_brackets",
         "tow_hitch",
         "tow_bar",
         "stowage_box",
         "cooler",
         "mast",
         "mg",
         "galix_l",
         "galix_r"
      )) {
         mx.put(sx, 5.0);
      }

      for (String sx : List.of("pano", "pano_base", "sight_gun")) {
         mx.put(sx, 20.0);
      }

      LECLERC_MESHES = Map.copyOf(mx);
      LECLERC = new TrackedSpec.Builder()
         .identity("leclerc", "leclerc", "leclerc", "leclerc", "AMX-56 Леклерк", "AMX-56 Leclerc", "MBT", "blue")
         .amphibious(false)
         .real(
            new TrackedSpec.RealData(
               56300.0,
               1100.0,
               "SACM V8X-1500 Hyperbar (V8 diesel, 1500 hp at 2500 rpm)",
               71.0,
               38.0,
               0.0,
               1300.0,
               3,
               0,
               "docs/R186-CV90-LECLERC-TRUCKS.md#amx-56-leclerc"
            )
         )
         .mass(56300.0)
         .solids(() -> TrackedGeometry.load("leclerc"))
         .engine(new Vec3(0.0, 1.2, -2.7), new Vec3(0.9, 0.5, 0.9), 2900.0)
         .hull(1300.0, 0.55)
         .ballast(new Vec3(0.0, 0.7, 1.6), new Vec3(1.0, 0.16, 1.3), 10000.0)
         .gear(LECLERC_GEAR)
         .drive(
            new TrackedSpec.Drive(
               19.72222222222222,
               10.555555555555555,
               1100000.0,
               0.72,
               185000.0,
               9.0,
               3.5,
               0.4,
               new FuelSpec(Fuel.DIESEL, 1300.0, 0.36, 14.0, 94.24777960769379, 0.0),
               900.0,
               2500.0,
               19.72222222222222,
               0.05
            )
         )
         .turret(
            new TrackedSpec.Turret(
               LECLERC_RING,
               new Vec3(-0.03, 0.5025, 0.8625),
               15500.0,
               1900.0,
               1300.0,
               "mantlet|cradle_box|mantlet_sleeve|coax",
               "barrel",
               -8.0,
               20.0,
               40.0,
               30.0,
               25000.0,
               0.05,
               0.34,
               new Vec3(-0.03, 0.5025, 7.08),
               new Vec3(0.345, 0.3, 2.22),
               null,
               new double[]{900000.0, 350000.0, 300000.0},
               new double[]{3000000.0, 300000.0, 200000.0}
            )
         )
         .armour(
            new TrackedSpec.Armour(
               600.0,
               60.0,
               40.0,
               30.0,
               30.0,
               850.0,
               250.0,
               50.0,
               40.0,
               100.0,
               40.0,
               750.0,
               1150.0,
               LECLERC_MESHES,
               Map.of("modules_l", 250.0, "modules_r", 250.0, "skirt_l", 50.0, "skirt_r", 50.0),
               true
            )
         )
         .optics(
            new TrackedSpec.Optics(
               Map.of(0, new Vec3(0.615, 1.98, 2.64)), new Vec3(-0.03, 0.5025, 0.8625), new Vec3(-0.61, 0.85, 1.86), new Vec3(0.63, 1.45, 0.72)
            )
         )
         .model(
            new TrackedSpec.Model(
               "ivf:objmodels/bb/leclerc/leclerc-body.obj",
               "ivf:objmodels/bb/leclerc/leclerc-turret.obj",
               "ivf:objmodels/bb/leclerc/leclerc-link.obj",
               "ivf:textures/bb/leclerc/leclerc-link.png",
               null,
               List.of("#"),
               Set.of(),
               List.of(),
               "leopard"
            )
         )
         .crew(
            List.of(
               new TrackedSpec.Seat(new Vec3(0.615, 0.99, 1.93), TrackedSpec.SeatRole.DRIVER, false, 0, 0.0, 0.55, 0.26, List.of(0)),
               new TrackedSpec.Seat(LECLERC_RING.add(new Vec3(-0.68, -0.5625, -0.34)), TrackedSpec.SeatRole.GUNNER, true, 1, 0.0, 1.05, 0.06, List.of(1)),
               new TrackedSpec.Seat(LECLERC_RING.add(new Vec3(0.74, -0.5625, -0.34)), TrackedSpec.SeatRole.COMMANDER, true, 2, 0.0, 1.05, 0.06, List.of(2))
            ),
            List.of(
               Bmp2Crew.hatch("hatch_driver", false, new Vec3(1.08, 2.04, 1.98), new Vec3(0.0, 90.0, 0.0), 20),
               Bmp2Crew.hatch("hatch_gun", true, new Vec3(-0.6975, 0.99, -0.63), new Vec3(-95.0, 0.0, 0.0), 20),
               Bmp2Crew.hatch("hatch_com", true, new Vec3(0.8925, 1.0125, -0.63), new Vec3(-95.0, 0.0, 0.0), 20)
            ),
            List.of(TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF, TrackedSpec.Entry.ROOF)
         )
         .loads("OFL_120:20", "OECC_120:10", "OE_120:10", "M2_COAX:1100", "SMOKE:14")
         .roofGuns(new TrackedSpec.RoofGun(2, new Vec3(-1.095, 1.23, -0.6675), new Vec3(-1.095, 1.305, 0.55), -10.0, 45.0, "ANF1:3000", true))
         .build();
      ALL = List.of(BMP2, BMP2D, T72A, T72AV, M2A3, M2A3_BRAT, M1A2, LEOPARD2A6, T84, T64B, T64BV, T64BM2, BMD4M, BMP2M, TOS1A, CV9035, LECLERC);
      BY_MODEL = new LinkedHashMap<>();

      for (TrackedSpec sx : ALL) {
         if (BY_MODEL.put(sx.modelId, sx) != null) {
            throw new IllegalStateException("Duplicate tracked model id " + sx.modelId);
         }
      }
   }

   public record Armour(
      double hullFront,
      double hullSide,
      double hullRear,
      double hullRoof,
      double hullFloor,
      double turretFront,
      double turretSide,
      double turretRear,
      double turretRoof,
      double gun,
      double link,
      double heatHullFront,
      double heatTurretFront,
      Map<String, Double> meshes,
      Map<String, Double> heatMeshes,
      boolean lineOfSight
   ) {
      public Armour(
         double hullFront,
         double hullSide,
         double hullRear,
         double hullRoof,
         double hullFloor,
         double turretFront,
         double turretSide,
         double turretRear,
         double turretRoof,
         double gun,
         double link,
         double heatHullFront,
         double heatTurretFront,
         Map<String, Double> meshes,
         Map<String, Double> heatMeshes,
         boolean lineOfSight
      ) {
         meshes = Map.copyOf(meshes);
         heatMeshes = Map.copyOf(heatMeshes);
         this.hullFront = hullFront;
         this.hullSide = hullSide;
         this.hullRear = hullRear;
         this.hullRoof = hullRoof;
         this.hullFloor = hullFloor;
         this.turretFront = turretFront;
         this.turretSide = turretSide;
         this.turretRear = turretRear;
         this.turretRoof = turretRoof;
         this.gun = gun;
         this.link = link;
         this.heatHullFront = heatHullFront;
         this.heatTurretFront = heatTurretFront;
         this.meshes = meshes;
         this.heatMeshes = heatMeshes;
         this.lineOfSight = lineOfSight;
      }
   }

   public static final class Builder {
      String id;
      String family;
      String paintFamily;
      String nameRu;
      String nameEn;
      String vehicleClass = "APC";
      String role;
      String side;
      String entityId;
      boolean amphibious;
      TrackedSpec.RealData real;
      double mass;
      Supplier<List<QmpBmp2Geometry.Solid>> solids;
      Vec3 engine;
      Vec3 engineHalf;
      Vec3 ballast;
      Vec3 ballastHalf;
      double engineMass;
      double ballastMass;
      double entryWell;
      double hullReserve = 400.0;
      double hullScale = 0.7;
      TrackedSpec.Gear gear;
      TrackedSpec.Drive drive;
      TrackedSpec.Turret turret;
      TrackedSpec.Armour armour;
      TrackedSpec.Optics optics;
      TrackedSpec.Model model;
      List<TrackedSpec.Seat> seats = new ArrayList<>();
      List<Bmp2Crew.Hatch> hatches = new ArrayList<>();
      List<TrackedSpec.Entry> entries = new ArrayList<>();
      List<String> loads = new ArrayList<>();
      List<TrackedSpec.RoofGun> roofGuns = new ArrayList<>();
      String turretTexture;

      public TrackedSpec.Builder turretTexture(String value) {
         this.turretTexture = value;
         return this;
      }

      public TrackedSpec.Builder identity(String family, String id, String entityId, String paintFamily, String nameRu, String nameEn, String role, String side) {
         this.family = family;
         this.id = id;
         this.entityId = entityId;
         this.paintFamily = paintFamily;
         this.nameRu = nameRu;
         this.nameEn = nameEn;
         this.role = role;
         this.side = side;
         return this;
      }

      public TrackedSpec.Builder amphibious(boolean value) {
         this.amphibious = value;
         return this;
      }

      public TrackedSpec.Builder real(TrackedSpec.RealData value) {
         this.real = value;
         return this;
      }

      public TrackedSpec.Builder mass(double value) {
         this.mass = value;
         return this;
      }

      public TrackedSpec.Builder solids(Supplier<List<QmpBmp2Geometry.Solid>> value) {
         this.solids = value;
         return this;
      }

      public TrackedSpec.Builder engine(Vec3 center, Vec3 half, double engineMass) {
         this.engine = center;
         this.engineHalf = half;
         this.engineMass = engineMass;
         return this;
      }

      public TrackedSpec.Builder ballast(Vec3 center, Vec3 half, double mass) {
         this.ballast = center;
         this.ballastHalf = half;
         this.ballastMass = mass;
         return this;
      }

      public TrackedSpec.Builder hull(double reserve, double scale) {
         this.hullReserve = reserve;
         this.hullScale = scale;
         return this;
      }

      public TrackedSpec.Builder entryWell(double depth) {
         this.entryWell = depth;
         return this;
      }

      public TrackedSpec.Builder gear(TrackedSpec.Gear value) {
         this.gear = value;
         return this;
      }

      public TrackedSpec.Builder drive(TrackedSpec.Drive value) {
         this.drive = value;
         return this;
      }

      public TrackedSpec.Builder turret(TrackedSpec.Turret value) {
         this.turret = value;
         return this;
      }

      public TrackedSpec.Builder armour(TrackedSpec.Armour value) {
         this.armour = value;
         return this;
      }

      public TrackedSpec.Builder optics(TrackedSpec.Optics value) {
         this.optics = value;
         return this;
      }

      public TrackedSpec.Builder model(TrackedSpec.Model value) {
         this.model = value;
         return this;
      }

      public TrackedSpec.Builder crew(List<TrackedSpec.Seat> seats, List<Bmp2Crew.Hatch> hatches, List<TrackedSpec.Entry> entries) {
         this.seats = new ArrayList<>(seats);
         this.hatches = new ArrayList<>(hatches);
         this.entries = new ArrayList<>(entries);
         return this;
      }

      public TrackedSpec.Builder loads(String... names) {
         this.loads = new ArrayList<>(List.of(names));
         return this;
      }

      public TrackedSpec.Builder roofGuns(TrackedSpec.RoofGun... guns) {
         this.roofGuns = new ArrayList<>(List.of(guns));
         return this;
      }

      public TrackedSpec build() {
         return new TrackedSpec(this);
      }
   }

   public record Drive(
      double forward,
      double reverse,
      double enginePower,
      double efficiency,
      double launchForce,
      double turnRadius,
      double lateralAccel,
      double pivotRate,
      FuelSpec fuel,
      double idleRpm,
      double maxRpm,
      double maxRpmSpeed,
      double rolling
   ) {
      public double power() {
         return this.enginePower * this.efficiency;
      }

      public double yawLimit(double speed, boolean driving) {
         return !driving
            ? Math.min(this.pivotRate, this.lateralAccel / Math.max(1.0, Math.abs(speed)))
            : Math.min(Math.abs(speed) / this.turnRadius, this.lateralAccel / Math.max(1.0, Math.abs(speed)));
      }

      public double target(double throttle, double steer, double speedLimit, double rollerX) {
         return Math.abs(throttle) < 0.05
            ? Math.abs(steer) * this.pivotRate * rollerX
            : throttle * (throttle > 0.0 ? Math.min(this.forward, speedLimit) : this.reverse);
      }

      public double engineRpm(double speed) {
         return this.idleRpm + Math.min(1.0, Math.abs(speed) / this.maxRpmSpeed) * (this.maxRpm - this.idleRpm);
      }

      public double trackLoss(double speed, double mass) {
         return this.rolling * mass * 9.81 * Math.abs(speed);
      }
   }

   public static enum Entry {
      NONE,
      ROOF,
      REAR;
   }

   public record Extra(String model, Vec3 offset, String prefix, double yaw) {
      public Extra(String model, Vec3 offset, String prefix) {
         this(model, offset, prefix, 0.0);
      }

      public Quat rotation() {
         return Quat.axisAngle(Vec3.Y, Math.toRadians(this.yaw));
      }
   }

   public record Gear(
      List<TrackLoop.Roller> rollers,
      int roadWheels,
      boolean frontSprocket,
      double rollerX,
      double trackX,
      double pitch,
      double padding,
      int links,
      double linkMass,
      double shoeHalfWidth,
      double shoeHalfThickness,
      double roadWheelMass,
      double rearEndMass,
      double frontEndMass,
      double returnMass,
      double springRate,
      double travel,
      double strongDamping,
      double weakDamping,
      Set<Integer> damped,
      List<Vec3> visualWheels,
      List<String> meshesLeft,
      List<String> meshesRight,
      QmpTread.Spec tread,
      boolean chain,
      List<Vec3> visualRight
   ) {
      public Gear(
         List<TrackLoop.Roller> rollers,
         int roadWheels,
         boolean frontSprocket,
         double rollerX,
         double trackX,
         double pitch,
         double padding,
         int links,
         double linkMass,
         double shoeHalfWidth,
         double shoeHalfThickness,
         double roadWheelMass,
         double rearEndMass,
         double frontEndMass,
         double returnMass,
         double springRate,
         double travel,
         double strongDamping,
         double weakDamping,
         Set<Integer> damped,
         List<Vec3> visualWheels,
         List<String> meshesLeft,
         List<String> meshesRight,
         QmpTread.Spec tread,
         boolean chain,
         List<Vec3> visualRight
      ) {
         rollers = List.copyOf(rollers);
         damped = Set.copyOf(damped);
         visualWheels = List.copyOf(visualWheels);
         meshesLeft = List.copyOf(meshesLeft);
         meshesRight = List.copyOf(meshesRight);
         visualRight = visualRight == null ? null : List.copyOf(visualRight);
         if (roadWheels >= 2
            && rollers.size() >= roadWheels + 2
            && visualWheels.size() == rollers.size()
            && meshesLeft.size() == rollers.size()
            && meshesRight.size() == rollers.size()
            && tread.wheels() == rollers.size()
            && (visualRight == null || visualRight.size() == rollers.size())) {
            this.rollers = rollers;
            this.roadWheels = roadWheels;
            this.frontSprocket = frontSprocket;
            this.rollerX = rollerX;
            this.trackX = trackX;
            this.pitch = pitch;
            this.padding = padding;
            this.links = links;
            this.linkMass = linkMass;
            this.shoeHalfWidth = shoeHalfWidth;
            this.shoeHalfThickness = shoeHalfThickness;
            this.roadWheelMass = roadWheelMass;
            this.rearEndMass = rearEndMass;
            this.frontEndMass = frontEndMass;
            this.returnMass = returnMass;
            this.springRate = springRate;
            this.travel = travel;
            this.strongDamping = strongDamping;
            this.weakDamping = weakDamping;
            this.damped = damped;
            this.visualWheels = visualWheels;
            this.meshesLeft = meshesLeft;
            this.meshesRight = meshesRight;
            this.tread = tread;
            this.chain = chain;
            this.visualRight = visualRight;
         } else {
            throw new IllegalArgumentException("Tracked gear");
         }
      }

      public Gear(
         List<TrackLoop.Roller> rollers,
         int roadWheels,
         boolean frontSprocket,
         double rollerX,
         double trackX,
         double pitch,
         double padding,
         int links,
         double linkMass,
         double shoeHalfWidth,
         double shoeHalfThickness,
         double roadWheelMass,
         double rearEndMass,
         double frontEndMass,
         double returnMass,
         double springRate,
         double travel,
         double strongDamping,
         double weakDamping,
         Set<Integer> damped,
         List<Vec3> visualWheels,
         List<String> meshesLeft,
         List<String> meshesRight,
         QmpTread.Spec tread,
         boolean chain
      ) {
         this(
            rollers,
            roadWheels,
            frontSprocket,
            rollerX,
            trackX,
            pitch,
            padding,
            links,
            linkMass,
            shoeHalfWidth,
            shoeHalfThickness,
            roadWheelMass,
            rearEndMass,
            frontEndMass,
            returnMass,
            springRate,
            travel,
            strongDamping,
            weakDamping,
            damped,
            visualWheels,
            meshesLeft,
            meshesRight,
            tread,
            chain,
            null
         );
      }

      public int wheels() {
         return this.rollers.size();
      }

      public int rearEnd() {
         return this.roadWheels;
      }

      public int frontEnd() {
         return this.rollers.size() - 1;
      }

      public int sprocket() {
         return this.frontSprocket ? this.frontEnd() : this.rearEnd();
      }

      public int idler() {
         return this.frontSprocket ? this.rearEnd() : this.frontEnd();
      }

      public boolean road(int index) {
         return index < this.roadWheels;
      }

      public boolean support(int index) {
         return index > this.roadWheels && index < this.rollers.size() - 1;
      }
   }

   public record Model(
      String body,
      String turret,
      String link,
      String linkTexture,
      List<String> chainPads,
      List<String> hidden,
      Set<String> shown,
      List<TrackedSpec.Extra> extras,
      String sounds,
      Vec3 bodyOffset
   ) {
      public Model(
         String body,
         String turret,
         String link,
         String linkTexture,
         List<String> chainPads,
         List<String> hidden,
         Set<String> shown,
         List<TrackedSpec.Extra> extras,
         String sounds,
         Vec3 bodyOffset
      ) {
         hidden = List.copyOf(hidden);
         shown = Set.copyOf(shown);
         extras = List.copyOf(extras);
         chainPads = chainPads == null ? null : List.copyOf(chainPads);
         this.body = body;
         this.turret = turret;
         this.link = link;
         this.linkTexture = linkTexture;
         this.chainPads = chainPads;
         this.hidden = hidden;
         this.shown = shown;
         this.extras = extras;
         this.sounds = sounds;
         this.bodyOffset = bodyOffset;
      }

      public Model(
         String body,
         String turret,
         String link,
         String linkTexture,
         List<String> chainPads,
         List<String> hidden,
         Set<String> shown,
         List<TrackedSpec.Extra> extras,
         String sounds
      ) {
         this(body, turret, link, linkTexture, chainPads, hidden, shown, extras, sounds, Vec3.ZERO);
      }

      public Model(String body, String turret, String link, String linkTexture, List<String> chainPads, List<String> hidden, String sounds) {
         this(body, turret, link, linkTexture, chainPads, hidden, Set.of(), List.of(), sounds, Vec3.ZERO);
      }

      public boolean hides(String mesh) {
         if (this.shown.contains(mesh)) {
            return false;
         } else {
            for (String prefix : this.hidden) {
               if (mesh.startsWith(prefix)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   public record Optics(Map<Integer, Vec3> periscopes, Vec3 gunnerPivot, Vec3 gunnerEye, Vec3 commanderEye) {
      public Optics(Map<Integer, Vec3> periscopes, Vec3 gunnerPivot, Vec3 gunnerEye, Vec3 commanderEye) {
         periscopes = Map.copyOf(periscopes);
         this.periscopes = periscopes;
         this.gunnerPivot = gunnerPivot;
         this.gunnerEye = gunnerEye;
         this.commanderEye = commanderEye;
      }
   }

   public record RealData(
      double combatMassKg,
      double enginePowerKw,
      String engine,
      double roadSpeedKmh,
      double reverseSpeedKmh,
      double waterSpeedKmh,
      double fuelLitres,
      int crew,
      int dismounts,
      String sources
   ) {
   }

   public record RoofGun(int seat, Vec3 pivot, Vec3 muzzle, double depression, double elevation, String load, boolean remote) {
      public RoofGun(int seat, Vec3 pivot, Vec3 muzzle, double depression, double elevation, String load) {
         this(seat, pivot, muzzle, depression, elevation, load, false);
      }
   }

   public record Seat(Vec3 position, TrackedSpec.SeatRole role, boolean turret, int hatch, double yaw, double lift, double shift, List<Integer> entries) {
      public Seat(Vec3 position, TrackedSpec.SeatRole role, boolean turret, int hatch, double yaw, double lift, double shift, List<Integer> entries) {
         entries = List.copyOf(entries);
         this.position = position;
         this.role = role;
         this.turret = turret;
         this.hatch = hatch;
         this.yaw = yaw;
         this.lift = lift;
         this.shift = shift;
         this.entries = entries;
      }

      public boolean raised() {
         return this.lift > 0.0;
      }
   }

   public static enum SeatRole {
      DRIVER,
      GUNNER,
      COMMANDER,
      LOADER,
      PASSENGER;
   }

   public record Turret(
      Vec3 ring,
      Vec3 pivot,
      double turretMass,
      double cradleMass,
      double barrelMass,
      String cradleMesh,
      String barrelMesh,
      double depression,
      double elevation,
      double traverseRate,
      double elevationRate,
      double recoilImpulse,
      double recoilTime,
      double recoilTravel,
      Vec3 muzzle,
      Vec3 coaxMuzzle,
      Vec3 launcher,
      double[] yawServo,
      double[] pitchServo,
      Vec3 second,
      boolean secondFixed
   ) {
      public Turret(
         Vec3 ring,
         Vec3 pivot,
         double turretMass,
         double cradleMass,
         double barrelMass,
         String cradleMesh,
         String barrelMesh,
         double depression,
         double elevation,
         double traverseRate,
         double elevationRate,
         double recoilImpulse,
         double recoilTime,
         double recoilTravel,
         Vec3 muzzle,
         Vec3 coaxMuzzle,
         Vec3 launcher,
         double[] yawServo,
         double[] pitchServo
      ) {
         this(
            ring,
            pivot,
            turretMass,
            cradleMass,
            barrelMass,
            cradleMesh,
            barrelMesh,
            depression,
            elevation,
            traverseRate,
            elevationRate,
            recoilImpulse,
            recoilTime,
            recoilTravel,
            muzzle,
            coaxMuzzle,
            launcher,
            yawServo,
            pitchServo,
            null,
            false
         );
      }
   }

   private record Wheel(double y, double z, double radius, double swept, double zRight) {
      Wheel(double y, double z, double radius, double swept) {
         this(y, z, radius, swept, Double.NaN);
      }
   }
}
