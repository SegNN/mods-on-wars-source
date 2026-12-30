package ivf.humvee;

import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.body.RigidPart;
import ivf.physics.bridge.CompoundRaycast;
import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.render.model.ObjModel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class HumveePicker {
   public static final String KIT_LAYER = "kit/";
   private static final double HEAD_ROOM = 0.1;
   private static final double ENTRY_Z = 0.08;
   private static final double OUTBOARD_X = 0.3;
   private static final double SILL = 0.15;
   private static final double DOORWAY_DROP = 0.35;
   private static final double TURRET_MIN = 0.35;
   private static final double TURRET_MAX = 0.75;
   private static final double TURRET_TOP = 1.0;
   private static final String TURRET_ID = "/turret";
   private final List<HumveePicker.Group> groups;
   private final List<HumveePicker.Region> regions;
   private final List<HumveePicker.Region> regionsClear;
   private volatile boolean cargo;
   private final BodyHandle chassis;
   private final HumveePicker.Geometry geometry;
   private final HumveeRig rig;
   private final CompoundRaycast modules;
   private volatile int kitMask;
   private volatile CompoundRaycast kitRays;
   private volatile Map<String, VehicleKit.Protection> kitProtection = Map.of();
   private volatile Object panelStamp;
   private volatile CompoundRaycast panelRays;
   private volatile Map<String, VehicleKit.Protection> panelProtection = Map.of();
   private Map<String, HumveePicker.Frame> frames;
   public static final String GLASS_LAYER = "glass/";
   private static final double WALL = 0.22;
   private static final double SUNK = 0.75;

   public static HumveePicker.SeatBox seatBox(HumveeVariant variant, int i) {
      VehicleSeat spec = variant.seatSpec(i);
      boolean gunner = i == variant.gunnerSeat() && !variant.seatedGunner();
      Vec3 centre;
      Vec3 half;
      if (spec != null) {
         centre = spec.anchor().add(spec.pickCenter());
         half = spec.pickHalf();
      } else {
         centre = variant.seats().get(i).add(new Vec3(0.0, gunner ? 0.75 : 0.3, 0.0));
         half = new Vec3(variant.seatHalfWidth(), gunner ? 0.65 : 0.4, 0.3);
      }

      if (!gunner && (spec == null || !spec.standing())) {
         centre = centre.add(new Vec3(0.0, 0.05, 0.0));
         half = new Vec3(half.x(), half.y() + 0.05, half.z());
         String panel = variant.seatPanel(i);
         if (panel != null && !(Math.abs(centre.x()) < 0.3)) {
            double[] door = doorBounds(variant, panel);
            if (door != null && sideDoorAt(door, variant.seats().get(i).z())) {
               double side = Math.signum(centre.x());
               double inboard = centre.x() - side * half.x();
               double inner = side > 0.0 ? door[0] : door[1];
               if (side * (inner - inboard) <= 0.05) {
                  return new HumveePicker.SeatBox(centre, half);
               } else {
                  double hz = half.z();
                  double ahead = Double.MAX_VALUE;
                  double behind = Double.MAX_VALUE;
                  double z = variant.seats().get(i).z();

                  for (int j = 0; j < variant.seats().size(); j++) {
                     if (j != i) {
                        VehicleSeat other = variant.seatSpec(j);
                        if ((other == null || !other.standing()) && (j != variant.gunnerSeat() || variant.seatedGunner())) {
                           Vec3 oc = variant.seats().get(j);
                           if (Math.signum(oc.x()) == side && !(Math.abs(oc.x()) < 0.3)) {
                              if (oc.z() >= z) {
                                 ahead = Math.min(ahead, oc.z() - z);
                              } else {
                                 behind = Math.min(behind, z - oc.z());
                              }
                           }
                        }
                     }
                  }

                  double capAhead = Math.max(hz, ahead / 2.0 - 0.01);
                  double capBehind = Math.max(hz, behind / 2.0 - 0.01);
                  double z0 = centre.z() - Math.min(capBehind, Math.max(hz + 0.08, centre.z() - door[4]));
                  double z1 = centre.z() + Math.min(capAhead, Math.max(hz + 0.08, door[5] - centre.z()));
                  double y0 = Math.min(centre.y() - half.y(), Math.max(door[2] + 0.15, centre.y() - half.y() - 0.35));
                  double y1 = centre.y() + half.y();
                  double oldOuter = centre.x() + side * half.x();
                  double outer = side > 0.0 ? Math.max(oldOuter, inner) : Math.min(oldOuter, inner);
                  double cx = (inboard + outer) / 2.0;
                  double hx = Math.abs(outer - inboard) / 2.0;
                  return new HumveePicker.SeatBox(new Vec3(cx, (y0 + y1) / 2.0, (z0 + z1) / 2.0), new Vec3(hx, (y1 - y0) / 2.0, (z1 - z0) / 2.0));
               }
            } else {
               return new HumveePicker.SeatBox(centre, half);
            }
         } else {
            return new HumveePicker.SeatBox(centre, half);
         }
      } else {
         return new HumveePicker.SeatBox(centre, half);
      }
   }

   public static HumveePicker.SeatBox turretBox(HumveeVariant variant) {
      int gunner = variant.gunnerSeat();
      if (gunner >= 0 && variant.armed() && !variant.seatedGunner()) {
         ObjModel.Bounds bounds = HumveeArmamentGeometry.group(variant, HumveeDamage.Part.TURRET).bounds();
         Vec3 mount = variant.weaponMount();
         double radius = 0.0;

         for (double x : new double[]{bounds.min().x(), bounds.max().x()}) {
            for (double z : new double[]{bounds.min().z(), bounds.max().z()}) {
               radius = Math.max(radius, Math.hypot(x, z));
            }
         }

         radius = Math.max(0.35, Math.min(0.75, radius * 0.75));
         double y0 = mount.y() + Math.max(-0.3, bounds.min().y());
         double y1 = mount.y() + Math.max(0.35, Math.min(1.0, bounds.max().y()));
         return new HumveePicker.SeatBox(new Vec3(mount.x(), (y0 + y1) / 2.0, mount.z()), new Vec3(radius, (y1 - y0) / 2.0, radius));
      } else {
         return null;
      }
   }

   private static int seatOf(String leaf) {
      int slash = leaf.indexOf(47);
      return Integer.parseInt(slash < 0 ? leaf : leaf.substring(0, slash));
   }

   static boolean sideDoorAt(double[] door, double seatZ) {
      return door[1] - door[0] < door[5] - door[4] && door[1] - door[0] < door[3] - door[2] && seatZ >= door[4] - 0.2 && seatZ <= door[5] + 0.2;
   }

   public static boolean flatPanel(HumveeVariant variant, String mesh) {
      double[] b = doorBounds(variant, mesh);
      return b != null && b[3] - b[2] < 0.25;
   }

   static double[] doorBounds(HumveeVariant variant, String mesh) {
      HumveeSpec.Panel panel = variant.panels().stream().filter(p -> p.mesh().equals(mesh)).findFirst().orElse(null);
      if (panel == null) {
         return null;
      } else {
         double[] b = new double[]{Double.MAX_VALUE, -Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE};

         for (RigidPart part : HumveeSpec.panelParts(panel, variant)) {
            Vec3 base = panel.pivot().add(part.position());
            Quat q = part.rotation();
            ShapeSpec shape = part.geometry();
            if (shape instanceof ShapeSpec.Box box) {
               Vec3 h = box.halfExtents();
               Vec3 ax = q.rotate(Vec3.X);
               Vec3 ay = q.rotate(Vec3.Y);
               Vec3 az = q.rotate(Vec3.Z);
               grow(
                  b,
                  base,
                  new Vec3(
                     Math.abs(ax.x()) * h.x() + Math.abs(ay.x()) * h.y() + Math.abs(az.x()) * h.z(),
                     Math.abs(ax.y()) * h.x() + Math.abs(ay.y()) * h.y() + Math.abs(az.y()) * h.z(),
                     Math.abs(ax.z()) * h.x() + Math.abs(ay.z()) * h.y() + Math.abs(az.z()) * h.z()
                  )
               );
            } else if (shape instanceof ShapeSpec.Sphere sphere) {
               grow(b, base, new Vec3(sphere.radius(), sphere.radius(), sphere.radius()));
            } else if (shape instanceof ShapeSpec.Cylinder cylinder) {
               double r = Math.max(cylinder.radius(), cylinder.halfHeight());
               grow(b, base, new Vec3(r, r, r));
            } else if (shape instanceof ConvexPolyhedron hull) {
               for (Vec3 v : hull.vertices()) {
                  grow(b, base.add(q.rotate(v)), Vec3.ZERO);
               }
            }
         }

         return b[0] > b[1] ? null : b;
      }
   }

   private static void grow(double[] b, Vec3 centre, Vec3 half) {
      b[0] = Math.min(b[0], centre.x() - half.x());
      b[1] = Math.max(b[1], centre.x() + half.x());
      b[2] = Math.min(b[2], centre.y() - half.y());
      b[3] = Math.max(b[3], centre.y() + half.y());
      b[4] = Math.min(b[4], centre.z() - half.z());
      b[5] = Math.max(b[5], centre.z() + half.z());
   }

   static CompoundRaycast hull(HumveeVariant variant) {
      return HumveePicker.Geometry.of(variant).hull;
   }

   public HumveePicker(HumveeRig rig) {
      this.rig = rig;
      this.geometry = HumveePicker.Geometry.of(rig.variant());
      this.chassis = rig.car().chassis();
      ArrayList<HumveePicker.Group> list = new ArrayList<>();
      list.add(new HumveePicker.Group(this.chassis, HumveePicker.Kind.BODY, "body", this.geometry.hull));

      for (HumveeRig.Door door : rig.doors()) {
         list.add(new HumveePicker.Group(door.body(), HumveePicker.Kind.PANEL, door.spec().mesh(), this.geometry.panels.get(door.spec().mesh())));
      }

      for (WheeledVehicle.Wheel wheel : rig.car().wheels()) {
         list.add(new HumveePicker.Group(wheel.body(), HumveePicker.Kind.WHEEL, wheel.definition().id(), this.geometry.tire));
      }

      this.groups = List.copyOf(list);
      ArrayList<HumveePicker.Region> outlines = new ArrayList<>();

      for (HumveePicker.Group group : this.groups) {
         outlines.add(new HumveePicker.Region(group.body(), group.kind(), group.part(), -1, group.geometry().shapes()));
      }

      for (ShapeChild seat : this.geometry.seats.shapes()) {
         outlines.add(new HumveePicker.Region(this.chassis, HumveePicker.Kind.SEAT, "seat", seatOf(seat.elementId()), List.of(seat)));
      }

      this.regions = List.copyOf(outlines);
      this.regionsClear = this.regions.stream().filter(r -> r.kind() != HumveePicker.Kind.SEAT || !rig.variant().cargoBlocksSeat(r.seat())).toList();
      ArrayList<ShapeChild> internal = new ArrayList<>(
         HumveeSpec.definition("modules", rig.variant())
            .fixedParts()
            .stream()
            .filter(p -> p.id().equals("engine") || p.id().equals("transmission") || p.id().equals("fuel-fluids"))
            .map(RigidPart::collision)
            .toList()
      );

      for (HumveeInspectionLayout.Module m : HumveeInspectionLayout.modules(rig.variant())) {
         if (m.part() == HumveeDamage.Part.AMMO) {
            internal.add(new ShapeChild("ammo", m.center(), Quat.IDENTITY, new ShapeSpec.Box(m.half())));
         }
      }

      this.modules = new CompoundRaycast(internal);
   }

   public List<HumveePicker.Region> regions() {
      return this.cargo ? this.regionsClear : this.regions;
   }

   public void cargo(boolean loaded) {
      this.cargo = loaded;
   }

   public void kits(int mask) {
      if (mask != this.kitMask || mask != 0 && this.kitRays == null) {
         HumveeVariant variant = this.rig.variant();
         String family = variant.family();
         KitCoverage.Models models = new KitCoverage.Models(variant.model(), null, Vec3.ZERO);
         ArrayList<ShapeChild> shapes = new ArrayList<>();
         HashMap<String, VehicleKit.Protection> protection = new HashMap<>();

         for (VehicleKit kit : VehicleKit.fromMask(mask)) {
            VehicleKit.Fit fit = kit.fit(family).orElse(null);
            if (fit != null && fit.protection().layer()) {
               int index = 0;
               protection.put(kit.id(), fit.protection());

               for (KitCoverage.Box box : KitCoverage.boxes(family, kit, models)) {
                  shapes.add(new ShapeChild(kit.id() + "/" + index++, box.center(), Quat.IDENTITY, new ShapeSpec.Box(box.half())));
               }
            }
         }

         this.kitProtection = Map.copyOf(protection);
         this.kitRays = shapes.isEmpty() ? null : new CompoundRaycast(shapes);
         this.kitMask = mask;
      }
   }

   public void panels(Object stamp, List<KitCoverage.Box> boxes, List<VehicleKit.Protection> protection) {
      if (stamp != this.panelStamp) {
         ArrayList<ShapeChild> shapes = new ArrayList<>();
         HashMap<String, VehicleKit.Protection> map = new HashMap<>();

         for (int i = 0; i < boxes.size() && i < protection.size(); i++) {
            VehicleKit.Protection p = protection.get(i);
            if (p.layer()) {
               KitCoverage.Box box = boxes.get(i);
               map.put("cage" + i, p);
               shapes.add(new ShapeChild("cage" + i + "/0", box.center(), Quat.IDENTITY, new ShapeSpec.Box(box.half())));
            }
         }

         this.panelProtection = Map.copyOf(map);
         this.panelRays = shapes.isEmpty() ? null : new CompoundRaycast(shapes);
         this.panelStamp = stamp;
      }
   }

   public HumveePicker.Hit cast(Map<String, BodyState> poses, Vec3 start, Vec3 end, boolean includeSeats) {
      HumveePicker.Hit closest = null;

      for (HumveePicker.Group group : this.groups) {
         if ((group.kind() != HumveePicker.Kind.PANEL || !this.rig.detached(group.part()))
            && (
               group.kind() != HumveePicker.Kind.WHEEL
                  || !this.rig.car().wheels().stream().anyMatch(w -> w.definition().id().equals(group.part()) && !this.rig.car().attached(w))
            )) {
            BodyState pose = Objects.requireNonNull(poses.get(group.body().id()), "Missing pick pose");
            CompoundRaycast.Hit hit = group.geometry().cast(pose.position(), pose.rotation(), start, end);
            if (hit != null && (closest == null || hit.fraction() < closest.fraction())) {
               closest = new HumveePicker.Hit(group.kind(), group.part(), -1, hit.fraction(), start.lerp(end, hit.fraction()));
            }
         }
      }

      if (includeSeats) {
         BodyState pose = Objects.requireNonNull(poses.get(this.chassis.id()));
         CompoundRaycast.Hit hit = (this.cargo ? this.geometry.seatsClear : this.geometry.seats).cast(pose.position(), pose.rotation(), start, end);
         if (hit != null && (closest == null || hit.fraction() < closest.fraction())) {
            closest = new HumveePicker.Hit(HumveePicker.Kind.SEAT, "seat", seatOf(hit.elementId()), hit.fraction(), start.lerp(end, hit.fraction()));
         }
      }

      return closest;
   }

   public HumveePicker.SurfaceHit surface(Map<String, BodyState> poses, Vec3 start, Vec3 end) {
      HumveePicker.SurfaceHit closest = null;

      for (HumveePicker.Group group : this.groups) {
         BodyState pose = poses.get(group.body().id());
         if (pose != null) {
            for (CompoundRaycast.Interval hit : group.geometry().intervals(pose.position(), pose.rotation(), start, end)) {
               if (!hit.startedInside() && (closest == null || !(hit.enter() >= closest.fraction()))) {
                  Vec3 point = start.lerp(end, hit.enter());
                  Quat inverse = pose.rotation().conjugate();
                  closest = new HumveePicker.SurfaceHit(
                     group.kind(),
                     group.part(),
                     hit.enter(),
                     point,
                     hit.normal(),
                     inverse.rotate(point.subtract(pose.position())),
                     inverse.rotate(hit.normal())
                  );
               }
            }
         }
      }

      return closest;
   }

   public BodyHandle bodyOf(String part) {
      for (HumveePicker.Group group : this.groups) {
         if (group.part().equals(part)) {
            return group.body();
         }
      }

      return null;
   }

   private HumveePicker.Frame frame(String part) {
      if (this.frames == null) {
         HashMap<String, HumveePicker.Frame> f = new HashMap<>();

         for (HumveeRig.Door d : this.rig.doors()) {
            f.put(d.spec().mesh(), new HumveePicker.Frame(d.body(), d.spec().pivot()));
         }

         this.frames = f;
      }

      return this.frames.getOrDefault(part, new HumveePicker.Frame(this.chassis, Vec3.ZERO));
   }

   public BodyState windowPose(Map<String, BodyState> poses, GlassWindows.Window w) {
      return poses.get(this.frame(w.part()).body().id());
   }

   public Vec3 windowPoint(Map<String, BodyState> poses, GlassWindows.Window w, Vec3 local) {
      HumveePicker.Frame f = this.frame(w.part());
      BodyState pose = poses.get(f.body().id());
      return pose == null ? null : pose.position().add(pose.rotation().rotate(local.subtract(f.pivot())));
   }

   private static Vec3 inFrame(HumveePicker.Frame f, BodyState pose, Vec3 p) {
      return pose.rotation().conjugate().rotate(p.subtract(pose.position())).add(f.pivot());
   }

   public double[] windowPlace(Map<String, BodyState> poses, GlassWindows.Window w, Vec3 point) {
      HumveePicker.Frame f = this.frame(w.part());
      BodyState pose = poses.get(f.body().id());
      if (pose == null) {
         return null;
      } else {
         Vec3 p = inFrame(f, pose, point);
         return new double[]{w.u(p), w.v(p)};
      }
   }

   private List<HumveePicker.BallisticHit> panes(Map<String, BodyState> poses, List<GlassWindows.Window> windows, Vec3 start, Vec3 end, HumveeDamage damage) {
      List<HumveePicker.BallisticHit> out = List.of();
      double mm = VehicleArmor.glassMm(this.rig.variant());

      for (GlassWindows.Window w : windows) {
         HumveePicker.Frame f = this.frame(w.part());
         BodyState pose = poses.get(f.body().id());
         if (pose != null) {
            Vec3 a = inFrame(f, pose, start);
            Vec3 b = inFrame(f, pose, end);
            double d0 = a.subtract(w.centre()).dot(w.normal());
            double d1 = b.subtract(w.centre()).dot(w.normal());
            if (d0 > 0.0 != d1 > 0.0) {
               double t = d0 / (d0 - d1);
               Vec3 p = a.lerp(b, t);
               double u = w.u(p);
               double v = w.v(p);
               if (w.contains(u, v, 0.012)) {
                  Vec3 point = start.lerp(end, t);
                  Vec3 normal = pose.rotation().rotate(d0 > 0.0 ? w.normal() : w.normal().multiply(-1.0));
                  Vec3 velocity = pose.linearVelocity().add(pose.angularVelocity().cross(point.subtract(pose.centerOfMass())));
                  if (out.isEmpty()) {
                     out = new ArrayList<>(2);
                  }

                  out.add(
                     new HumveePicker.BallisticHit(
                        HumveeDamage.Part.named(w.part()),
                        "glass/" + w.index(),
                        t,
                        Math.min(1.0, t + w.depth() / Math.max(w.depth(), Math.abs(d0 - d1))),
                        point,
                        normal,
                        velocity,
                        ArmorBallistics.Material.GLASS,
                        damage.glass().thickness(w.index(), u, v, mm),
                        false,
                        false,
                        w.index()
                     )
                  );
               }
            }
         }
      }

      return out;
   }

   private static boolean behindGlass(List<HumveePicker.BallisticHit> panes, String part, Vec3 point, double exit, Vec3 start, Vec3 end) {
      for (HumveePicker.BallisticHit p : panes) {
         boolean same = p.part() == null ? HumveeDamage.Part.named(part) == null : p.part().id.equals(part) || HumveeDamage.Part.named(part) == null;
         if (same) {
            double before = point.subtract(p.point()).length();
            if (before < 0.22 || before < 0.75 && exit >= p.fraction() - 0.04 / Math.max(1.0E-6, end.subtract(start).length())) {
               return true;
            }
         }
      }

      return false;
   }

   public List<HumveePicker.BallisticHit> ballistic(Map<String, BodyState> poses, Vec3 start, Vec3 end, HumveeDamage damage, HumveeWeaponSystem.Snapshot weapon) {
      ArrayList<HumveePicker.BallisticHit> result = new ArrayList<>();
      BodyState root = poses.get(this.chassis.id());
      List<GlassWindows.Window> windows = GlassWindows.of(this.rig.variant());
      List<HumveePicker.BallisticHit> panes = windows.isEmpty() ? List.of() : this.panes(poses, windows, start, end, damage);

      for (HumveePicker.Group group : this.groups) {
         HumveeDamage.Part part = HumveeDamage.Part.named(group.part());
         BodyState pose = poses.get(group.body().id());

         for (CompoundRaycast.Interval hit : group.geometry().intervals(pose.position(), pose.rotation(), start, end)) {
            Vec3 point = start.lerp(end, hit.enter());
            Vec3 local = root.rotation().conjugate().rotate(point.subtract(root.position()));
            if (panes.isEmpty() || group.kind() == HumveePicker.Kind.WHEEL || !behindGlass(panes, group.part(), point, hit.exit(), start, end)) {
               ArmorBallistics.Material material = group.kind() == HumveePicker.Kind.WHEEL ? ArmorBallistics.Material.RUBBER : ArmorBallistics.Material.STEEL;
               boolean armoured = this.rig.variant().armored();
               double thickness = group.kind() == HumveePicker.Kind.WHEEL ? 24.0 : VehicleArmor.humvee(armoured, false);
               if (this.rig.variant().custom()) {
                  CubeVehicle cube = this.rig.variant().cube();
                  thickness = group.kind() == HumveePicker.Kind.WHEEL ? 24.0 : cube.thickness(group.kind() == HumveePicker.Kind.PANEL, local);
                  if (windows.isEmpty() && group.kind() != HumveePicker.Kind.WHEEL && cube.glass(local)) {
                     material = ArmorBallistics.Material.GLASS;
                     thickness = cube.glassMm();
                  }
               } else {
                  if (windows.isEmpty()
                     && group.kind() != HumveePicker.Kind.WHEEL
                     && local.y() > 1.45
                     && local.y() < 2.0
                     && Math.abs(local.x()) > 0.65
                     && local.z() > -0.9
                     && local.z() < 1.4) {
                     material = ArmorBallistics.Material.GLASS;
                     thickness = VehicleArmor.humveeGlass(armoured);
                  }

                  if (group.kind() == HumveePicker.Kind.BODY && local.y() < 0.65) {
                     thickness = VehicleArmor.humvee(armoured, true);
                  }
               }

               int pane = -1;
               if (material == ArmorBallistics.Material.GLASS) {
                  pane = GlassPanes.paneOf(local, root.rotation().conjugate().rotate(hit.normal()));
                  if (damage.glassBroken(pane)) {
                     thickness = 0.0;
                  }
               }

               Vec3 velocity = pose.linearVelocity().add(pose.angularVelocity().cross(point.subtract(pose.centerOfMass())));
               result.add(
                  new HumveePicker.BallisticHit(
                     part,
                     group.part() + "/" + hit.elementId(),
                     hit.enter(),
                     hit.exit(),
                     point,
                     hit.normal(),
                     velocity,
                     material,
                     thickness,
                     false,
                     hit.startedInside(),
                     pane
                  )
               );
            }
         }
      }

      result.addAll(panes);

      for (CompoundRaycast.Interval hitx : this.modules.intervals(root.position(), root.rotation(), start, end)) {
         String var36 = hitx.elementId();

         HumveeDamage.Part part = switch (var36) {
            case "engine" -> HumveeDamage.Part.ENGINE;
            case "transmission" -> HumveeDamage.Part.TRANSMISSION;
            case "ammo" -> HumveeDamage.Part.AMMO;
            default -> HumveeDamage.Part.FUEL;
         };
         Vec3 point = start.lerp(end, hitx.enter());
         Vec3 velocity = root.linearVelocity().add(root.angularVelocity().cross(point.subtract(root.centerOfMass())));
         result.add(
            new HumveePicker.BallisticHit(
               part,
               "module/" + part.id,
               hitx.enter(),
               hitx.exit(),
               point,
               hitx.normal(),
               velocity,
               part == HumveeDamage.Part.FUEL ? ArmorBallistics.Material.ALUMINUM : ArmorBallistics.Material.STEEL,
               part == HumveeDamage.Part.ENGINE ? 18.0 : (part == HumveeDamage.Part.FUEL ? 3.0 : (part == HumveeDamage.Part.AMMO ? 2.0 : 24.0)),
               true,
               hitx.startedInside()
            )
         );
      }

      CompoundRaycast kitQuery = this.kitRays;
      if (kitQuery != null) {
         for (CompoundRaycast.Interval hitx : kitQuery.intervals(root.position(), root.rotation(), start, end)) {
            VehicleKit.Protection p = this.kitProtection.get(hitx.elementId().substring(0, hitx.elementId().indexOf(47)));
            if (p != null) {
               Vec3 point = start.lerp(end, hitx.enter());
               Vec3 velocity = root.linearVelocity().add(root.angularVelocity().cross(point.subtract(root.centerOfMass())));
               result.add(
                  new HumveePicker.BallisticHit(
                     null,
                     "kit/" + hitx.elementId(),
                     hitx.enter(),
                     hitx.exit(),
                     point,
                     hitx.normal(),
                     velocity,
                     p.material(),
                     p.rawKineticMm(),
                     true,
                     hitx.startedInside(),
                     -1,
                     p.rawHeatMm()
                  )
               );
            }
         }
      }

      CompoundRaycast panelQuery = this.panelRays;
      if (panelQuery != null) {
         for (CompoundRaycast.Interval hitxx : panelQuery.intervals(root.position(), root.rotation(), start, end)) {
            VehicleKit.Protection p = this.panelProtection.get(hitxx.elementId().substring(0, hitxx.elementId().indexOf(47)));
            if (p != null) {
               Vec3 point = start.lerp(end, hitxx.enter());
               Vec3 velocity = root.linearVelocity().add(root.angularVelocity().cross(point.subtract(root.centerOfMass())));
               result.add(
                  new HumveePicker.BallisticHit(
                     null,
                     "kit/" + hitxx.elementId(),
                     hitxx.enter(),
                     hitxx.exit(),
                     point,
                     hitxx.normal(),
                     velocity,
                     p.material(),
                     p.rawKineticMm(),
                     true,
                     hitxx.startedInside(),
                     -1,
                     p.rawHeatMm()
                  )
               );
            }
         }
      }

      if (this.rig.variant().armed()) {
         HumveeWeaponSystem spec = HumveeWeaponSystem.forVariant(this.rig.variant());
         HumveeWeaponSystem.Spec gun = spec.spec(spec.installed());
         Quat yaw = Quat.axisAngle(Vec3.Y, Math.toRadians(weapon.yaw()));

         for (HumveeDamage.Part part : List.of(HumveeDamage.Part.GUN, HumveeDamage.Part.TURRET)) {
            BodyHandle loose = this.rig.detachedWeapon(part);
            if (!damage.broken(part) || loose != null) {
               Quat rotation = part == HumveeDamage.Part.GUN ? HumveeWeaponSystem.aimRotation(weapon.yaw(), weapon.elevation()) : yaw;
               Vec3 offset = part == HumveeDamage.Part.GUN
                  ? this.rig.variant().weaponMount().add(yaw.rotate(gun.pivot())).subtract(rotation.rotate(gun.pivot()))
                  : this.rig.variant().weaponMount();
               BodyState pose = loose == null ? root : poses.get(loose.id());
               Vec3 origin = loose == null ? root.worldPoint(offset) : pose.position();
               Quat orientation = loose == null ? root.rotation().multiply(rotation) : pose.rotation();

               for (CompoundRaycast.Interval hitxxx : HumveeArmamentGeometry.group(this.rig.variant(), part).rays().intervals(origin, orientation, start, end)) {
                  Vec3 point = start.lerp(end, hitxxx.enter());
                  Vec3 velocity = pose.pointVelocity(point);
                  result.add(
                     new HumveePicker.BallisticHit(
                        part,
                        "weapon/" + part.id + "/" + hitxxx.elementId(),
                        hitxxx.enter(),
                        hitxxx.exit(),
                        point,
                        hitxxx.normal(),
                        velocity,
                        ArmorBallistics.Material.STEEL,
                        part == HumveeDamage.Part.GUN ? 12.0 : 18.0,
                        false,
                        hitxxx.startedInside()
                     )
                  );
               }
            }
         }
      }

      result.sort(Comparator.comparingDouble(HumveePicker.BallisticHit::fraction).thenComparing(HumveePicker.BallisticHit::layer));
      return List.copyOf(result);
   }

   public record BallisticHit(
      HumveeDamage.Part part,
      String layer,
      double fraction,
      double exit,
      Vec3 point,
      Vec3 normal,
      Vec3 surfaceVelocity,
      ArmorBallistics.Material material,
      double thicknessMm,
      boolean internal,
      boolean startedInside,
      int glassPane,
      double heatMm
   ) {
      public BallisticHit(
         HumveeDamage.Part part,
         String layer,
         double fraction,
         double exit,
         Vec3 point,
         Vec3 normal,
         Vec3 surfaceVelocity,
         ArmorBallistics.Material material,
         double thicknessMm,
         boolean internal,
         boolean startedInside,
         int glassPane
      ) {
         this(part, layer, fraction, exit, point, normal, surfaceVelocity, material, thicknessMm, internal, startedInside, glassPane, thicknessMm);
      }

      public BallisticHit(
         HumveeDamage.Part part,
         String layer,
         double fraction,
         double exit,
         Vec3 point,
         Vec3 normal,
         Vec3 surfaceVelocity,
         ArmorBallistics.Material material,
         double thicknessMm,
         boolean internal,
         boolean startedInside
      ) {
         this(part, layer, fraction, exit, point, normal, surfaceVelocity, material, thicknessMm, internal, startedInside, -1);
      }

      public double thicknessFor(ArmorBallistics.Kind kind) {
         return kind == ArmorBallistics.Kind.HEAT ? this.heatMm : this.thicknessMm;
      }

      public boolean kit() {
         return this.layer.startsWith("kit/");
      }
   }

   private record Frame(BodyHandle body, Vec3 pivot) {
   }

   private static final class Geometry {
      private static final Map<HumveeVariant, HumveePicker.Geometry> CACHE = new EnumMap<>(HumveeVariant.class);
      private final CompoundRaycast tire;
      private final CompoundRaycast hull;
      private final CompoundRaycast seats;
      private final CompoundRaycast seatsClear;
      private final Map<String, CompoundRaycast> panels;

      private Geometry(HumveeVariant variant) {
         VehicleProfile profile = variant.profile();
         this.tire = new CompoundRaycast(
            List.of(
               new ShapeChild("tire", Vec3.ZERO, Quat.axisAngle(Vec3.Z, Math.PI / 2), new ShapeSpec.Cylinder(profile.wheelRadius(), profile.wheelWidth() / 2.0))
            )
         );
         this.hull = new CompoundRaycast(
            variant.custom()
               ? variant.cube().hullShapes()
               : HumveeSpec.solids(variant)
                  .stream()
                  .filter(s -> variant.panels().stream().noneMatch(p -> p.mesh().equals(s.mesh())))
                  .map(s -> new ShapeChild(s.id(), Vec3.ZERO, Quat.IDENTITY, s.shape()))
                  .toList()
         );
         this.seats = new CompoundRaycast(seatShapes(variant, false));
         this.seatsClear = new CompoundRaycast(seatShapes(variant, true));
         HashMap<String, CompoundRaycast> result = new HashMap<>();

         for (HumveeSpec.Panel panel : variant.panels()) {
            result.put(panel.mesh(), new CompoundRaycast(HumveeSpec.panelParts(panel, variant).stream().map(RigidPart::collision).toList()));
         }

         this.panels = Map.copyOf(result);
      }

      private static synchronized HumveePicker.Geometry of(HumveeVariant variant) {
         return CACHE.computeIfAbsent(variant, HumveePicker.Geometry::new);
      }

      private static List<ShapeChild> seatShapes(HumveeVariant variant, boolean cargo) {
         ArrayList<ShapeChild> shapes = new ArrayList<>();

         for (int i = 0; i < variant.seats().size(); i++) {
            if (!cargo || !variant.cargoBlocksSeat(i)) {
               HumveePicker.SeatBox box = HumveePicker.seatBox(variant, i);
               shapes.add(new ShapeChild(Integer.toString(i), box.centre(), Quat.IDENTITY, new ShapeSpec.Box(box.half())));
               HumveePicker.SeatBox turret = i == variant.gunnerSeat() ? HumveePicker.turretBox(variant) : null;
               if (turret != null) {
                  shapes.add(new ShapeChild(i + "/turret", turret.centre(), Quat.IDENTITY, new ShapeSpec.Box(turret.half())));
               }
            }
         }

         return List.copyOf(shapes);
      }
   }

   private record Group(BodyHandle body, HumveePicker.Kind kind, String part, CompoundRaycast geometry) {
   }

   public record Hit(HumveePicker.Kind kind, String part, int seat, double fraction, Vec3 point) {
   }

   public static enum Kind {
      BODY,
      PANEL,
      SEAT,
      WHEEL;
   }

   public record Region(BodyHandle body, HumveePicker.Kind kind, String part, int seat, List<ShapeChild> shapes) {
      public Region(BodyHandle body, HumveePicker.Kind kind, String part, int seat, List<ShapeChild> shapes) {
         shapes = List.copyOf(shapes);
         this.body = body;
         this.kind = kind;
         this.part = part;
         this.seat = seat;
         this.shapes = shapes;
      }
   }

   public record SeatBox(Vec3 centre, Vec3 half) {
   }

   public record SurfaceHit(HumveePicker.Kind kind, String part, double fraction, Vec3 point, Vec3 normal, Vec3 local, Vec3 localNormal) {
   }
}
