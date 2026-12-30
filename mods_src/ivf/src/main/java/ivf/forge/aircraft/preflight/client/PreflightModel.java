package ivf.forge.aircraft.preflight.client;

import ivf.aircraft.AirframeMounts;
import ivf.aircraft.preflight.BrakeChute;
import ivf.aircraft.preflight.CoverSpot;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.preflight.PreflightState;
import ivf.forge.client.ForgeModelResources;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.util.List;

public final class PreflightModel {
   static final String TEXTURE = "ivf:textures/preflight/preflight.png";
   static final String DIR = "ivf:objmodels/preflight/";
   static final RenderAssembly.Material MATERIAL = new RenderAssembly.Material("ivf:textures/preflight/preflight.png", RenderAssembly.Pass.CUTOUT, false, false);
   private static final RenderAssembly.LocalPose HIDDEN = new RenderAssembly.LocalPose(Vec3.ZERO, Quat.IDENTITY, false);
   private static final Quat INBOARD = Quat.axisAngle(Vec3.Y, -Math.PI / 2);
   private static final Quat SIDEWAYS = Quat.axisAngle(Vec3.Y, Math.PI / 2);
   private static final Vec3 PLUG_RING = new Vec3(0.0, -0.4375, 0.09375);
   private static final Vec3 COVER_RING = new Vec3(0.0, -0.375, 0.09375);
   private static final Vec3 PITOT_RING = new Vec3(0.0, -0.125, 0.03125);
   private static final Vec3 PIN_RING = new Vec3(0.0, -0.121875, 0.09375);
   static final int LINKS = 4;
   static final int PITOT_LINKS = 5;
   static final double LINK = 0.1875;
   private static final double CLIMB = 0.04;

   private PreflightModel() {
   }

   private static Vec3 breeze(double t) {
      double a = 0.6 * Math.sin(t * 0.05) + 0.25 * Math.sin(t * 0.17);
      return new Vec3(3.0 * Math.cos(a), 0.0, 3.0 * Math.sin(a));
   }

   private static PreflightModel.Placed placed(PreflightState.Type type, CoverSpot c) {
      boolean su = type == PreflightState.Type.SU25;

      return switch (c.kind()) {
         case INTAKE -> su
            ? new PreflightModel.Placed("su25_plug", new Vec3(c.point().x(), c.point().y(), 2.31), Quat.IDENTITY, PLUG_RING)
            : new PreflightModel.Placed("f16_cover", new Vec3(0.0, 1.66, 5.78), Quat.IDENTITY, COVER_RING);
         case PITOT -> new PreflightModel.Placed("pitot_cover", su ? c.point() : new Vec3(0.0, 2.16, 11.024), Quat.IDENTITY, PITOT_RING);
         case SEAT_PIN -> new PreflightModel.Placed("pin", c.point(), INBOARD, PIN_RING);
         case PYLON_PIN -> new PreflightModel.Placed("pin", c.point(), SIDEWAYS, PIN_RING);
      };
   }

   public static void add(List<RenderAssembly.Binding> bindings, AircraftEntity entity, AirframeMounts airframe, ForgeModelResources resources) throws IOException {
      PreflightState s = Preflight.state(entity);
      if (s != null) {
         List<CoverSpot> spots = s.covers.spots();
         ObjModel ribbon = resources.model("ivf:objmodels/preflight/ribbon.obj");

         for (int i = 0; i < spots.size(); i++) {
            CoverSpot c = spots.get(i);
            PreflightModel.Placed p = placed(s.type, c);
            ObjModel model = resources.model("ivf:objmodels/preflight/" + p.model() + ".obj");
            BodyHandle body = airframe.carrier(c.point());
            int spot = i;
            RenderAssembly.LocalPose pose = new RenderAssembly.LocalPose(p.origin(), p.turn());

            for (ObjModel.Mesh mesh : model.meshes()) {
               bindings.add(
                  new RenderAssembly.Binding(model, mesh.id(), body, p.origin(), p.turn(), 1.0, MATERIAL, frame -> s.covers.installed(spot) ? pose : HIDDEN)
               );
            }

            Vec3 top = p.origin().add(p.turn().rotate(p.ring()));
            double phase = i * 1.7;
            int links = c.kind() == CoverSpot.Kind.PITOT ? 5 : 4;

            for (int k = 0; k < links; k++) {
               int link = k;

               for (ObjModel.Mesh mesh : ribbon.meshes()) {
                  bindings.add(
                     new RenderAssembly.Binding(
                        ribbon,
                        mesh.id(),
                        body,
                        top,
                        Quat.IDENTITY,
                        1.0,
                        MATERIAL,
                        frame -> s.covers.installed(spot) ? streamer(frame, body, top, phase, link, links) : HIDDEN
                     )
                  );
               }
            }
         }

         if (s.type == PreflightState.Type.SU25) {
            ObjModel riser = resources.model("ivf:objmodels/preflight/chute_riser.obj");
            ObjModel canopy = resources.model("ivf:objmodels/preflight/chute_canopy.obj");
            BodyHandle body = airframe.carrier(BrakeChute.CONTAINER);

            for (ObjModel.Mesh mesh : riser.meshes()) {
               bindings.add(
                  new RenderAssembly.Binding(riser, mesh.id(), body, BrakeChute.CONTAINER, Quat.IDENTITY, 1.0, MATERIAL, frame -> riser(frame, body, s))
               );
            }

            for (int k = -1; k <= 1; k += 2) {
               double spread = k * Math.toRadians(27.0);

               for (ObjModel.Mesh mesh : canopy.meshes()) {
                  bindings.add(
                     new RenderAssembly.Binding(
                        canopy, mesh.id(), body, BrakeChute.CONTAINER, Quat.IDENTITY, 1.0, MATERIAL, frame -> canopy(frame, body, s, spread)
                     )
                  );
               }
            }
         }
      }
   }

   private static RenderAssembly.LocalPose streamer(RenderAssembly.Frame frame, BodyHandle body, Vec3 top, double phase, int link, int links) {
      BodyState state = frame.snapshot().bodies().get(body.id());
      if (state == null) {
         return HIDDEN;
      } else {
         double t = System.nanoTime() * 1.0E-9;
         Quat inv = state.rotation().conjugate();
         Vec3 g = inv.rotate(new Vec3(0.0, -1.0, 0.0));
         Vec3 air = inv.rotate(breeze(t).subtract(state.pointVelocity(state.worldPoint(top))));
         Vec3 flat = air.subtract(g.multiply(air.dot(g)));
         double w = flat.length();
         Vec3 a = w > 0.001 ? flat.multiply(1.0 / w) : g.cross(Math.abs(g.x()) < 0.9 ? Vec3.X : Vec3.Z).normalized();
         Vec3 u = g.cross(a).normalized();
         double tilt = Math.atan(w / 4.0 * (w / 4.0));
         double omega = 5.0 + 0.9 * Math.min(w, 60.0);
         double amp = Math.min(0.55, 0.12 + 0.04 * w);
         Vec3 at = top;
         Vec3 d = g;

         for (int j = 0; j <= link; j++) {
            double share = links < 2 ? 1.0 : 0.55 + 0.45 * j / (links - 1.0);
            double th = tilt * share;
            Vec3 lift = g.multiply(-Math.sin(th)).add(a.multiply(Math.cos(th)));
            double grow = (j + 1.0) / links;
            double wave = Math.sin(omega * t - j * 1.1 + phase);
            double flap = Math.sin(1.3 * omega * t - j * 0.9 + phase * 1.7);
            d = g.multiply(Math.cos(th))
               .add(a.multiply(Math.sin(th)))
               .add(u.multiply(amp * grow * wave))
               .add(lift.multiply(0.6 * amp * grow * flap))
               .normalized();
            if (j < link) {
               at = at.add(d.multiply(0.1875));
            }
         }

         Quat q = Quat.axisAngle(d, 0.5 * amp * Math.sin(omega * 0.8 * t - link + phase)).multiply(between(new Vec3(0.0, -1.0, 0.0), d));
         return new RenderAssembly.LocalPose(at, q);
      }
   }

   private static Vec3 trail(RenderAssembly.Frame frame, BodyHandle body) {
      BodyState state = frame.snapshot().bodies().get(body.id());
      if (state == null) {
         return null;
      } else {
         Quat inv = state.rotation().conjugate();
         Vec3 v = inv.rotate(state.pointVelocity(state.worldPoint(BrakeChute.CONTAINER))).multiply(4.0);
         Vec3 d = v.multiply(-1.0).add(inv.rotate(new Vec3(0.0, -6.0, 0.0)));
         if (d.length() < 1.0E-6) {
            return new Vec3(0.0, 0.0, -1.0);
         } else {
            d = d.normalized();
            Vec3 world = state.rotation().rotate(d);
            if (v.length() > 20.0 && world.y() < 0.04) {
               double h = Math.sqrt(Math.max(0.0, 0.9984));
               double f = Math.hypot(world.x(), world.z());
               if (f > 1.0E-6) {
                  world = new Vec3(world.x() * h / f, 0.04, world.z() * h / f);
               }
            }

            return inv.rotate(world);
         }
      }
   }

   private static RenderAssembly.LocalPose riser(RenderAssembly.Frame frame, BodyHandle body, PreflightState s) {
      if (s.chute.stage() != BrakeChute.Stage.TOWED) {
         return HIDDEN;
      } else {
         Vec3 d = trail(frame, body);
         if (d == null) {
            return HIDDEN;
         } else {
            double out = Math.min(1.0, s.chuteClock / 0.4);
            return new RenderAssembly.LocalPose(
               BrakeChute.CONTAINER.subtract(between(new Vec3(0.0, 0.0, -1.0), d).rotate(new Vec3(0.0, 0.0, -9.0 * (1.0 - out)))),
               between(new Vec3(0.0, 0.0, -1.0), d)
            );
         }
      }
   }

   private static RenderAssembly.LocalPose canopy(RenderAssembly.Frame frame, BodyHandle body, PreflightState s, double spread) {
      if (s.chute.stage() != BrakeChute.Stage.TOWED) {
         return HIDDEN;
      } else {
         Vec3 d = trail(frame, body);
         if (d == null) {
            return HIDDEN;
         } else {
            double out = Math.min(1.0, s.chuteClock / 0.4);
            Quat turn = between(new Vec3(0.0, 0.0, -1.0), d);
            double t = System.nanoTime() * 1.0E-9;
            Quat q = turn.multiply(Quat.axisAngle(Vec3.Y, spread + 0.04 * Math.sin(t * 3.1 + spread * 9.0)))
               .multiply(Quat.axisAngle(Vec3.Z, 0.05 * Math.sin(t * 2.3 + spread)));
            Vec3 at = BrakeChute.CONTAINER.add(d.multiply(9.0 * out));
            return new RenderAssembly.LocalPose(at, q);
         }
      }
   }

   static Quat between(Vec3 from, Vec3 to) {
      Vec3 axis = from.cross(to);
      double s = axis.length();
      double c = from.dot(to);
      if (s < 1.0E-9) {
         return c > 0.0 ? Quat.IDENTITY : Quat.axisAngle(Math.abs(from.x()) < 0.9 ? Vec3.X : Vec3.Z, Math.PI);
      } else {
         return Quat.axisAngle(axis.multiply(1.0 / s), Math.atan2(s, c));
      }
   }

   static ObjModel lying(ForgeModelResources resources) throws IOException {
      return resources.model("ivf:objmodels/preflight/chute_lying.obj");
   }

   private record Placed(String model, Vec3 origin, Quat turn, Vec3 ring) {
   }
}
