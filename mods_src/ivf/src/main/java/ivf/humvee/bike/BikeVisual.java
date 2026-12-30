package ivf.humvee.bike;

import ivf.humvee.HumveeRig;
import ivf.humvee.PitBikeSpec;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.WorldSnapshot;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class BikeVisual {
   private BikeVisual() {
   }

   public static List<RenderAssembly.Binding> bindings(ObjModel model, HumveeRig rig, RenderAssembly.Material material) {
      WheeledVehicle car = rig.car();
      BodyHandle chassis = car.chassis();
      List<WheeledVehicle.Wheel> wheels = car.wheels();
      WheeledVehicle.Wheel front = wheels.stream().filter(w -> w.steering() != null).findFirst().orElseThrow();
      WheeledVehicle.Wheel rear = wheels.stream().filter(w -> w.steering() == null).findFirst().orElseThrow();
      boolean frontOn = car.attached(front);
      String root = chassis.id();
      String knuckle = front.steering().knuckle().id();
      String frontBody = front.body().id();
      String rearBody = rear.body().id();
      Vec3 frontHub = front.definition().hub();
      Vec3 rearHub = rear.definition().hub();
      ArrayList<RenderAssembly.Binding> result = new ArrayList<>();

      for (ObjModel.Mesh mesh : model.meshes()) {
         String name = mesh.name();
         if (!name.startsWith("#")) {
            switch (name) {
               case "fork":
                  result.add(
                     new RenderAssembly.Binding(
                        model, mesh.id(), chassis, Vec3.ZERO, Quat.IDENTITY, 1.0, material, frame -> fork(frame.snapshot(), root, knuckle)
                     )
                  );
                  break;
               case "fork_lower":
                  result.add(
                     new RenderAssembly.Binding(
                        model,
                        mesh.id(),
                        chassis,
                        Vec3.ZERO,
                        Quat.IDENTITY,
                        1.0,
                        material,
                        frame -> lower(frame.snapshot(), root, knuckle, frontOn ? frontBody : null, frontHub, Vec3.ZERO, false)
                     )
                  );
                  break;
               case "wheel_left_front":
                  if (frontOn) {
                     result.add(
                        new RenderAssembly.Binding(
                           model,
                           mesh.id(),
                           chassis,
                           Vec3.ZERO,
                           Quat.IDENTITY,
                           1.0,
                           material,
                           frame -> lower(frame.snapshot(), root, knuckle, frontBody, frontHub, frontHub, true)
                        )
                     );
                  } else {
                     result.add(new RenderAssembly.Binding(model, mesh.id(), front.body(), Vec3.ZERO, Quat.IDENTITY, 1.0, material));
                  }
                  break;
               case "wheel_left_rear":
                  result.add(new RenderAssembly.Binding(model, mesh.id(), rear.body(), Vec3.ZERO, Quat.IDENTITY, 1.0, material));
                  break;
               case "stand":
                  rig.doors()
                     .stream()
                     .filter(d -> d.spec().mesh().equals("stand"))
                     .findFirst()
                     .ifPresent(
                        d -> result.add(new RenderAssembly.Binding(model, mesh.id(), d.body(), d.spec().pivot().multiply(-1.0), Quat.IDENTITY, 1.0, material))
                     );
                  break;
               case "swingarm":
                  result.add(
                     new RenderAssembly.Binding(
                        model,
                        mesh.id(),
                        chassis,
                        Vec3.ZERO,
                        Quat.IDENTITY,
                        1.0,
                        material,
                        frame -> swingArm(frame.snapshot(), root, car.attached(rear) ? rearBody : null, rearHub)
                     )
                  );
                  break;
               default:
                  result.add(new RenderAssembly.Binding(model, mesh.id(), chassis, Vec3.ZERO, Quat.IDENTITY, 1.0, material));
            }
         }
      }

      return result;
   }

   public static Quat forkRotation(Map<String, BodyState> bodies, String root, String knuckle) {
      BodyState hull = bodies.get(root);
      BodyState k = bodies.get(knuckle);
      if (hull != null && k != null) {
         Vec3 forward = hull.rotation().conjugate().multiply(k.rotation()).rotate(Vec3.Z);
         double heading = Math.atan2(forward.x(), forward.z());
         return Quat.axisAngle(PitBikeSpec.STEERING_AXIS, BikeMath.forkForHeading(heading, PitBikeSpec.RAKE));
      } else {
         return Quat.IDENTITY;
      }
   }

   static RenderAssembly.LocalPose fork(WorldSnapshot frame, String root, String knuckle) {
      Quat q = forkRotation(frame.bodies(), root, knuckle);
      Vec3 p = PitBikeSpec.STEERING_PIVOT;
      return new RenderAssembly.LocalPose(p.subtract(q.rotate(p)), q);
   }

   static RenderAssembly.LocalPose lower(WorldSnapshot frame, String root, String knuckle, String wheel, Vec3 hub, Vec3 anchor, boolean spin) {
      Map<String, BodyState> bodies = frame.bodies();
      BodyState hull = bodies.get(root);
      Quat q = forkRotation(bodies, root, knuckle);
      Vec3 p = PitBikeSpec.STEERING_PIVOT;
      double travel = 0.0;
      Quat turn = Quat.IDENTITY;
      BodyState w = wheel == null ? null : bodies.get(wheel);
      if (hull != null && w != null) {
         travel = hull.rotation().conjugate().rotate(w.position().subtract(hull.worldPoint(hub))).y();
         travel = Math.max(-0.2, Math.min(0.2, travel));
         BodyState k = bodies.get(knuckle);
         if (spin && k != null) {
            turn = k.rotation().conjugate().multiply(w.rotation());
         }
      }

      Vec3 slide = PitBikeSpec.STEERING_AXIS.multiply(travel / PitBikeSpec.STEERING_AXIS.y());
      Vec3 offset = p.add(q.rotate(anchor.add(slide).subtract(p)));
      return new RenderAssembly.LocalPose(offset, spin ? q.multiply(turn) : q);
   }

   static RenderAssembly.LocalPose swingArm(WorldSnapshot frame, String root, String wheel, Vec3 hub) {
      Map<String, BodyState> bodies = frame.bodies();
      BodyState hull = bodies.get(root);
      BodyState w = wheel == null ? null : bodies.get(wheel);
      double travel = 0.0;
      if (hull != null && w != null) {
         travel = Math.max(-0.2, Math.min(0.2, hull.rotation().conjugate().rotate(w.position().subtract(hull.worldPoint(hub))).y()));
      }

      Vec3 pivot = PitBikeSpec.SWINGARM_PIVOT;
      double angle = BikeMath.swingArmAngle(hub.y() - pivot.y(), hub.z() - pivot.z(), travel);
      Quat q = Quat.axisAngle(Vec3.X, angle);
      return new RenderAssembly.LocalPose(pivot.subtract(q.rotate(pivot)), q);
   }
}
