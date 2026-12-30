package ivf.forge.vehicle;

import ivf.aircraft.ah1z.Ah1zPart;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.gear.LandingGear;
import ivf.aircraft.mi8.Mi8Airframe;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zAssembly;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.mi8.Mi8Assembly;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.humvee.PressPoint;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.vehicle.WheelMount;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;

public final class WheelContact {
   private static final double STILL = 0.002;
   private static final double JUMP = 9.0;
   private static final double TICK = 0.055;
   private static final Map<Entity, WheelContact.Trail> TRAILS = new WeakHashMap<>();

   private WheelContact() {
   }

   public static boolean over(Entity vehicle, Vec3 at, double size, double height) {
      if (vehicle != null && !vehicle.isRemoved() && !vehicle.level().isClientSide()) {
         WheelContact.Trail trail = trail(vehicle);

         for (int i = 0; i < trail.now().size(); i++) {
            PressPoint p = trail.now().get(i);
            Vec3 from = trail.before().get(i);
            Vec3 way = p.centre().subtract(from);
            if (way.lengthSquared() > 4.0E-6 && p.over(from, at, size, height)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static WheelContact.Trail trail(Entity vehicle) {
      long tick = vehicle.level().getGameTime();
      WheelContact.Trail old = TRAILS.get(vehicle);
      if (old != null && old.tick() == tick) {
         return old;
      } else {
         ArrayList<Vec3> speeds = new ArrayList<>();
         List<PressPoint> now = points(vehicle, speeds);
         ArrayList<Vec3> before = new ArrayList<>(now.size());
         boolean known = old != null && tick - old.tick() <= 2L && old.now().size() == now.size();

         for (int i = 0; i < now.size(); i++) {
            Vec3 here = now.get(i).centre();
            Vec3 from = known ? old.now().get(i).centre() : here.subtract(speeds.get(i).multiply(0.055));
            before.add(from.subtract(here).lengthSquared() > 81.0 ? here : from);
         }

         WheelContact.Trail trail = new WheelContact.Trail(tick, now, before);
         TRAILS.put(vehicle, trail);
         return trail;
      }
   }

   static List<PressPoint> points(Entity vehicle, List<Vec3> speeds) {
      ArrayList<PressPoint> out = new ArrayList<>();
      if (vehicle instanceof HumveeEntity h) {
         VehicleWorld world = VehicleWorld.get(h.level());
         if (!world.contains(h)) {
            return out;
         }

         WheeledVehicle car = h.rig().car();

         for (WheeledVehicle.Wheel wheel : car.wheels()) {
            if (car.attached(wheel)) {
               BodyState s = world.physics().state(wheel.body());
               WheelMount w = wheel.definition();
               out.add(PressPoint.wheel(s.position(), s.rotation().rotate(Vec3.X), w.radius(), w.width()));
               speeds.add(s.linearVelocity());
            }
         }
      } else if (vehicle instanceof Bmp2Entity b) {
         BodyState hull = b.hullPose();

         for (int side = 1; side >= -1; side -= 2) {
            PressPoint run = run(b, side);
            add(out, speeds, hull, run.centre(), run.radius(), run.width(), run.half());
         }
      } else if (vehicle instanceof Su25Entity s) {
         gear(s.assembly().gear(), s.assembly().owner().physics(), out, speeds);
      } else if (vehicle instanceof F16Entity f) {
         gear(f.assembly().gear(), f.assembly().owner().physics(), out, speeds);
      } else if (vehicle instanceof Mi8Entity m) {
         Mi8Assembly a = m.assembly();
         BodyState root = a.owner().physics().state(a.fuselage());

         for (Mi8Airframe.Wheel w : Mi8Airframe.WHEELS) {
            if (a.airframe().attached(w.leg())) {
               add(out, speeds, root, w.centre(), w.radius(), 0.14, 0.0);
            }
         }
      } else if (vehicle instanceof Ah1zEntity z) {
         Ah1zAssembly a = z.assembly();
         BodyState root = a.owner().physics().state(a.fuselage());

         for (Ah1zPart part : List.of(Ah1zPart.SKID_LEFT, Ah1zPart.SKID_RIGHT)) {
            if (a.airframe().attached(part)) {
               add(out, speeds, root, new Vec3((part == Ah1zPart.SKID_LEFT ? 1 : -1) * Ah1zPoints.SKID_LEFT.x(), 0.362, -0.7), 0.1, 0.05, 1.9);
            }
         }
      }

      return out;
   }

   static PressPoint run(Bmp2Entity vehicle, int side) {
      TrackedSpec.Gear gear = vehicle.spec().gear();
      double front = -1.0E9;
      double rear = 1.0E9;
      double ground = 1.0E9;

      for (int i = 0; i < gear.roadWheels(); i++) {
         Vec3 c = gear.rollers().get(i).center();
         front = Math.max(front, c.z());
         rear = Math.min(rear, c.z());
         ground = Math.min(ground, c.y() - vehicle.spec().contactRadius(i));
      }

      return new PressPoint(new Vec3(side * gear.trackX(), ground + 0.3, (front + rear) / 2.0), Vec3.X, Vec3.Z, 0.3, gear.shoeHalfWidth(), (front - rear) / 2.0);
   }

   private static void add(List<PressPoint> out, List<Vec3> speeds, BodyState root, Vec3 local, double radius, double width, double half) {
      Vec3 at = root.worldPoint(local);
      out.add(new PressPoint(at, root.rotation().rotate(Vec3.X), root.rotation().rotate(Vec3.Z), radius, width, half));
      speeds.add(root.pointVelocity(at));
   }

   private static void gear(LandingGear gear, PhysicsWorld world, List<PressPoint> out, List<Vec3> speeds) {
      for (LandingGear.Leg leg : gear.legs()) {
         if (!leg.collapsed()) {
            BodyState s = world.state(leg.wheel());
            out.add(PressPoint.wheel(s.position(), s.rotation().rotate(Vec3.X), leg.spec().wheelRadius(), 2.0 * leg.spec().wheelHalfWidth()));
            speeds.add(s.linearVelocity());
         }
      }
   }

   private record Trail(long tick, List<PressPoint> now, List<Vec3> before) {
   }
}
