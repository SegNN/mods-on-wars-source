package ivf.forge.client;

import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.GunLaying;
import ivf.humvee.HumveeTurretAim;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public final class WeaponAimClient {
   private static final Map<HumveeEntity, WeaponAimClient.Aim> AIMS = new WeakHashMap<>();
   private static final GunLaying.Lay LAY = new GunLaying.Lay();

   private WeaponAimClient() {
   }

   public static void receive(HumveeEntity vehicle, WeaponNetwork.State state) {
      WeaponRecoilClient.receipt();
      WeaponAimClient.Aim aim = AIMS.computeIfAbsent(vehicle, WeaponAimClient.Aim::new);
      if (aim.remote.receiveContinuous(state.tick(), WeaponRecoilClient.time(), state.continuousYaw(), state.snapshot().elevation())) {
         aim.authoritativeYaw = state.continuousYaw();
      }
   }

   private static boolean localGunner(HumveeEntity h) {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getVehicle() == h && h.isGunner(mc.player);
   }

   public static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.player.getVehicle() instanceof HumveeEntity h && h.isGunner(mc.player)) {
         AIMS.computeIfAbsent(h, WeaponAimClient.Aim::new);
      }

      AIMS.entrySet().removeIf(e -> e.getKey().isRemoved() || e.getKey().level() != mc.level);
      AIMS.forEach((hx, aim) -> {
         boolean local = localGunner(hx);
         if (local && !aim.local) {
            HumveeTurretAim.Angles from = aim.remote.sample(WeaponRecoilClient.time());
            aim.yaw = aim.authoritativeYaw + HumveeTurretAim.wrap(from.yaw() - HumveeTurretAim.wrap(aim.authoritativeYaw));
            aim.elevation = from.elevation();
            aim.seconds = Double.NaN;
            aim.shown = from;
         }

         aim.local = local;
      });
   }

   static void frame(HumveeEntity h, BodyState root) {
      WeaponAimClient.Aim aim = AIMS.computeIfAbsent(h, WeaponAimClient.Aim::new);
      if (aim.local) {
         double now = WeaponRecoilClient.time();
         double dt = Double.isNaN(aim.seconds) ? 0.0 : Math.max(0.0, Math.min(0.1, now - aim.seconds));
         aim.seconds = now;
         boolean grad = GradClient.launcher(h);
         if ((grad || GunSight.aimFresh()) && h.mainWeaponOperational()) {
            HumveeWeaponSystem system = h.weaponSystem();
            HumveeWeaponSystem.Weapon chosen = h.weaponSnapshot().selected();
            HumveeWeaponSystem.Spec bore = system.spec(
               chosen != HumveeWeaponSystem.Weapon.SMOKE && chosen != HumveeWeaponSystem.Weapon.NONE ? chosen : system.installed()
            );
            Vec3 mount = root.worldPoint(h.variant().weaponMount());
            if (grad) {
               GradClient.want(h, mount, root.rotation(), aim.yaw, aim.elevation, LAY);
            } else {
               GunLaying.solveWorld(
                  bore.pivot(), system.layingPoint(chosen), mount, root.rotation(), new Vec3(GunSight.aimX(), GunSight.aimY(), GunSight.aimZ()), LAY
               );
            }

            HumveeWeaponSystem.Spec spec = aim.spec;
            double targetYaw = HumveeTurretAim.fullYaw(spec)
               ? aim.yaw + HumveeTurretAim.wrap(LAY.yaw - HumveeTurretAim.wrap(aim.yaw))
               : Math.max((double)spec.minYaw(), Math.min((double)spec.maxYaw(), LAY.yaw));
            double targetElevation = Math.max((double)spec.minElevation(), Math.min((double)spec.maxElevation(), LAY.elevation));
            aim.stop = grad ? GradClient.outOfReach(h) : LAY.elevation > spec.maxElevation() + 0.05 || LAY.elevation < spec.minElevation() - 0.05;
            double yawStep = spec.yawSpeed() * 20.0F * dt;
            double pitchStep = spec.pitchSpeed() * 20.0F * dt;
            double step = Math.max(-yawStep, Math.min(yawStep, targetYaw - aim.yaw));
            if (system.cabGuard()) {
               targetElevation = HumveeWeaponSystem.guardedElevation(aim.yaw, targetYaw, targetElevation);
               step = HumveeWeaponSystem.guardedYawStep(aim.yaw, step, aim.elevation);
            }

            aim.yaw += step;
            aim.elevation = aim.elevation + (float)Math.max(-pitchStep, Math.min(pitchStep, targetElevation - aim.elevation));
         }

         float yaw = (float)(HumveeTurretAim.fullYaw(aim.spec) ? HumveeTurretAim.wrap(aim.yaw) : aim.yaw);
         if (aim.shown.yaw() != yaw || aim.shown.elevation() != aim.elevation) {
            aim.shown = new HumveeTurretAim.Angles(yaw, aim.elevation);
         }
      }
   }

   public static HumveeTurretAim.Angles sample(HumveeEntity vehicle) {
      WeaponAimClient.Aim aim = AIMS.get(vehicle);
      if (aim != null) {
         return aim.local ? aim.shown : aim.remote.sample(WeaponRecoilClient.time());
      } else {
         HumveeWeaponSystem.Snapshot state = vehicle.weaponSnapshot();
         return new HumveeTurretAim.Angles(state.yaw(), state.elevation());
      }
   }

   static WeaponAimClient.Laid laid(HumveeEntity vehicle) {
      WeaponAimClient.Aim aim = AIMS.get(vehicle);
      return aim != null && aim.local && !Double.isNaN(aim.seconds) ? new WeaponAimClient.Laid(aim.yaw, aim.elevation) : null;
   }

   static boolean atStop(HumveeEntity vehicle) {
      WeaponAimClient.Aim aim = AIMS.get(vehicle);
      return aim != null && aim.local && aim.stop;
   }

   public static void clear() {
      AIMS.clear();
      VehicleAim.forget();
      GunSight.forgetAim();
   }

   public static void mouseTurn(Entity player, double mouseYaw) {
      VehicleAim.beforeTurn(player);
   }

   public static void constrain(Entity player) {
      VehicleAim.afterTurn(player);
   }

   private static final class Aim {
      final HumveeTurretAim.Interpolation remote;
      final HumveeWeaponSystem.Spec spec;
      double authoritativeYaw;
      boolean local;
      double yaw;
      float elevation;
      double seconds = Double.NaN;
      boolean stop;
      HumveeTurretAim.Angles shown;

      Aim(HumveeEntity h) {
         this.spec = h.weaponSystem().spec(h.weaponSystem().installed());
         this.remote = new HumveeTurretAim.Interpolation(this.spec);
         HumveeWeaponSystem.Snapshot state = h.weaponSnapshot();
         this.authoritativeYaw = state.yaw();
         this.yaw = state.yaw();
         this.elevation = state.elevation();
         this.shown = new HumveeTurretAim.Angles(state.yaw(), state.elevation());
      }
   }

   public record Laid(double yaw, float elevation) {
   }
}
