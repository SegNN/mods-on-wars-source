package ivf.forge.aircraft.airfield.client;

import ivf.aircraft.frame.AnimationState;
import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class CockpitWeather {
   public static final double SHELTER = 2.5;
   public static final float MUFFLE = 0.35F;
   private static boolean sheltered;
   private static double eyeX;
   private static double eyeZ;

   private CockpitWeather() {
   }

   public static void update() {
      Minecraft mc = Minecraft.getInstance();
      sheltered = false;
      if (mc.player != null && mc.level != null && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
         if (mc.player.getVehicle() instanceof AircraftEntity e) {
            if (VehicleWorld.find(e.level()) != null && closed(e)) {
               Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
               sheltered = true;
               eyeX = cam.x;
               eyeZ = cam.z;
            }
         }
      }
   }

   public static boolean closed(AircraftEntity e) {
      CockpitGlazing.Spec spec = CockpitGlazing.spec(e);
      if (spec == null) {
         return false;
      } else if (spec.shelter().isEmpty()) {
         return true;
      } else {
         int seat = 0;
         BodyState root = spec.eyes().size() < 2 ? null : root(e, 1.0);
         if (root != null) {
            Vec3 cam = Minecraft.getInstance().player.getEyePosition();
            double best = Double.MAX_VALUE;

            for (int i = 0; i < spec.eyes().size(); i++) {
               ivf.physics.math.Vec3 p = root.worldPoint(spec.eyes().get(i));
               double d = cam.distanceToSqr(p.x(), p.y(), p.z());
               if (d < best) {
                  best = d;
                  seat = i;
               }
            }
         }

         AnimationState a = e.animations();
         int ix = a.index(spec.shelter().get(Math.min(seat, spec.shelter().size() - 1)));
         return ix < 0 || !a.gone(ix) && a.amount(ix, Minecraft.getInstance().getFrameTime()) < 0.05;
      }
   }

   public static boolean sheltered() {
      return sheltered;
   }

   public static boolean covers(int x, int z) {
      double dx = x + 0.5 - eyeX;
      double dz = z + 0.5 - eyeZ;
      return sheltered && dx * dx + dz * dz < 6.25;
   }

   static BodyState root(AircraftEntity e, double partial) {
      if (VehicleWorld.find(e.level()) == null) {
         return null;
      } else {
         ForgeAssemblyBinding binding = e.assembly().binding();
         return binding.renderFrame(partial).snapshot().bodies().get(binding.root().id());
      }
   }

   static ivf.physics.math.Vec3 velocity(AircraftEntity e) {
      if (e instanceof Su25Entity s) {
         return s.assembly().owner().physics().state(s.assembly().fuselage()).linearVelocity();
      } else if (e instanceof F16Entity f) {
         return f.assembly().owner().physics().state(f.assembly().fuselage()).linearVelocity();
      } else {
         BodyState body = root(e, 1.0);
         return body == null ? ivf.physics.math.Vec3.ZERO : body.linearVelocity();
      }
   }
}
