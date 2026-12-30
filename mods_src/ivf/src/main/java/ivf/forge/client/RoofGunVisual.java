package ivf.forge.client;

import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.humvee.GunLaying;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import ivf.render.scene.RenderAssembly;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class RoofGunVisual {
   private static final Map<String, RoofGunVisual.Part> PARTS = Map.ofEntries(
      Map.entry("cupola_up", new RoofGunVisual.Part(0, false)),
      Map.entry("cupola_spl", new RoofGunVisual.Part(0, true)),
      Map.entry("cupola_belt2", new RoofGunVisual.Part(0, true)),
      Map.entry("cupola_gunmain", new RoofGunVisual.Part(0, true)),
      Map.entry("nsvt_kord2", new RoofGunVisual.Part(0, false)),
      Map.entry("nsvt_kord", new RoofGunVisual.Part(0, true)),
      Map.entry("m2_base", new RoofGunVisual.Part(0, false)),
      Map.entry("m2_mg", new RoofGunVisual.Part(0, true)),
      Map.entry("m240_base", new RoofGunVisual.Part(1, false)),
      Map.entry("m240_mg", new RoofGunVisual.Part(1, true)),
      Map.entry("mg", new RoofGunVisual.Part(0, true))
   );
   private static final double TRAVEL = 0.035;
   private static final double RISE = 0.7;
   private static final double SETTLE = 0.045;
   private static final double FAR = 300.0;
   private static final Map<Bmp2Entity, RoofGunVisual.State> STATES = new WeakHashMap<>();
   private static final GunLaying.Lay LAY = new GunLaying.Lay();

   private RoofGunVisual() {
   }

   private static double rest(TrackedSpec.RoofGun gun) {
      Vec3 d = gun.muzzle().subtract(gun.pivot());
      return Math.toDegrees(Math.atan2(d.x(), d.z()));
   }

   static RenderAssembly.Animation animation(Bmp2Entity entity, String name, Vec3 offset, Quat rotation) {
      RoofGunVisual.Part part = PARTS.get(name);
      List<TrackedSpec.RoofGun> guns = entity.spec().roofGuns();
      if (part != null && part.gun() < guns.size()) {
         TrackedSpec.RoofGun gun = guns.get(part.gun());
         Vec3 pivot = gun.pivot();
         double rest = rest(gun);
         return frame -> {
            RoofGunVisual.State s = state(entity, frame);
            int k = part.gun();
            double back = 0.0;
            double up = 0.0;
            if (part.pitched() && s.shot[k] != 0L) {
               double e = Math.exp(-(System.nanoTime() - s.shot[k]) * 1.0E-9 / 0.045);
               if (e > 0.01) {
                  back = 0.035 * e;
                  up = 0.7 * e;
               }
            }

            Quat lay = Quat.axisAngle(Vec3.Y, Math.toRadians(s.yaw[k]));
            if (part.pitched()) {
               lay = lay.multiply(Quat.axisAngle(Vec3.X, -Math.toRadians(s.pitch[k] + up)));
            }

            Quat turn = lay.multiply(Quat.axisAngle(Vec3.Y, -Math.toRadians(rest)));
            Vec3 at = pivot.add(turn.rotate(offset.subtract(pivot)));
            if (back > 0.0) {
               at = at.subtract(lay.rotate(Vec3.Z).multiply(back));
            }

            return new RenderAssembly.LocalPose(at, turn.multiply(rotation));
         };
      } else {
         return null;
      }
   }

   private static RoofGunVisual.State state(Bmp2Entity entity, RenderAssembly.Frame frame) {
      RoofGunVisual.State s = STATES.computeIfAbsent(entity, e -> new RoofGunVisual.State(e.spec()));
      if (s.frame == frame) {
         return s;
      } else {
         long now = System.nanoTime();
         double dt = s.at == 0L ? 1.0 : Math.min(1.0, (now - s.at) * 1.0E-9);
         s.frame = frame;
         s.at = now;
         BodyState turret = frame.snapshot().bodies().get(entity.rig().turret().id());
         if (turret == null) {
            return s;
         } else {
            List<TrackedSpec.RoofGun> guns = entity.spec().roofGuns();
            Minecraft mc = Minecraft.getInstance();
            float partial = mc.getFrameTime();

            for (int k = 0; k < guns.size(); k++) {
               TrackedSpec.RoofGun gun = guns.get(k);
               Vec3 pivot = turret.worldPoint(gun.pivot());
               LivingEntity man = null;

               for (Entity p : entity.getPassengers()) {
                  if (p instanceof LivingEntity l && entity.seat(l) == gun.seat()) {
                     man = l;
                  }
               }

               if (man != null) {
                  boolean own = man == mc.player;
                  Vec3 target;
                  if (own && GunSight.aimFresh()) {
                     target = new Vec3(GunSight.aimX(), GunSight.aimY(), GunSight.aimZ());
                  } else {
                     double y = Math.toRadians(man.getViewYRot(partial));
                     double x = Math.toRadians(man.getViewXRot(partial));
                     double c = Math.cos(x) * 300.0;
                     net.minecraft.world.phys.Vec3 eye = man.getEyePosition(partial);
                     target = new Vec3(eye.x - Math.sin(y) * c, eye.y - Math.sin(x) * 300.0, eye.z + Math.cos(y) * c);
                  }

                  GunLaying.solveWorld(Vec3.ZERO, Vec3.Z, pivot, turret.rotation(), target, LAY);
                  double take = 1.0 - Math.exp(-dt / (own ? 0.025 : 0.08));
                  double elevation = Math.max(gun.depression(), Math.min(gun.elevation(), LAY.elevation));
                  s.yaw[k] = Mth.wrapDegrees(s.yaw[k] + Mth.wrapDegrees(LAY.yaw - s.yaw[k]) * take);
                  s.pitch[k] = s.pitch[k] + (elevation - s.pitch[k]) * take;
               }

               Vec3 bore = turret.rotation()
                  .rotate(Quat.axisAngle(Vec3.Y, Math.toRadians(s.yaw[k])).multiply(Quat.axisAngle(Vec3.X, -Math.toRadians(s.pitch[k]))).rotate(Vec3.Z));
               s.muzzle[k] = pivot.add(bore.multiply(gun.muzzle().subtract(gun.pivot()).length()));
            }

            return s;
         }
      }
   }

   static void shot(MountedWeapons.Effect effect) {
      if (!effect.impact() && !effect.flight()) {
         for (Entry<Bmp2Entity, RoofGunVisual.State> entry : STATES.entrySet()) {
            Bmp2Entity e = entry.getKey();
            if (!e.isRemoved() && e.getUUID().equals(effect.vehicle())) {
               RoofGunVisual.State s = entry.getValue();
               if (s.frame == null) {
                  return;
               }

               double best = 2.5;
               int gun = -1;

               for (int k = 0; k < s.muzzle.length; k++) {
                  if (s.muzzle[k] != null) {
                     double d = s.muzzle[k].subtract(effect.muzzle()).length();
                     if (d < best) {
                        best = d;
                        gun = k;
                     }
                  }
               }

               BodyState cradle = s.frame.snapshot().bodies().get(e.rig().gun().id());
               TrackedSpec.Turret t = e.spec().turret();
               if (cradle != null) {
                  for (Vec3 bore : new Vec3[]{t.muzzle(), t.coaxMuzzle()}) {
                     if (bore != null && cradle.worldPoint(bore.subtract(t.pivot())).subtract(effect.muzzle()).length() < best) {
                        return;
                     }
                  }
               }

               if (gun >= 0) {
                  s.shot[gun] = System.nanoTime();
               }

               return;
            }
         }
      }
   }

   public static double[] drawn(Bmp2Entity e, int k) {
      RoofGunVisual.State s = STATES.get(e);
      return s != null && k < s.yaw.length
         ? new double[]{s.yaw[k], s.pitch[k], s.shot[k] == 0L ? 0.0 : 0.035 * Math.exp(-(System.nanoTime() - s.shot[k]) * 1.0E-9 / 0.045)}
         : null;
   }

   record Part(int gun, boolean pitched) {
   }

   private static final class State {
      final double[] yaw;
      final double[] pitch;
      final long[] shot;
      final Vec3[] muzzle;
      RenderAssembly.Frame frame;
      long at;

      State(TrackedSpec spec) {
         int n = spec.roofGuns().size();
         this.yaw = new double[n];
         this.pitch = new double[n];
         this.shot = new long[n];
         this.muzzle = new Vec3[n];

         for (int i = 0; i < n; i++) {
            this.yaw[i] = RoofGunVisual.rest(spec.roofGuns().get(i));
         }
      }
   }
}
