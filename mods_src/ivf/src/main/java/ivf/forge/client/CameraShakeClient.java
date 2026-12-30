package ivf.forge.client;

import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.ah1z.client.Ah1zTssClient;
import ivf.forge.client.film.FilmDirector;
import ivf.forge.client.particle.GunClass;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.humvee.HumveeWeaponSystem;
import ivf.render.CameraImpulse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class CameraShakeClient {
   private static final CameraImpulse IMPULSE = new CameraImpulse();
   private static ClientLevel level;
   private static double seconds;
   private static long nanos;

   private CameraShakeClient() {
   }

   private static void clock() {
      Minecraft mc = Minecraft.getInstance();
      long now = System.nanoTime();
      if (level != mc.level) {
         level = mc.level;
         IMPULSE.clear();
         seconds = 0.0;
         nanos = now;
      }

      if (nanos != 0L && !mc.isPaused()) {
         seconds = seconds + Math.max(0.0, (now - nanos) * 1.0E-9);
      }

      nanos = now;
   }

   public static double level() {
      clock();
      return IMPULSE.amplitude(seconds);
   }

   public static void push(double degrees) {
      clock();
      if (level != null && !Minecraft.getInstance().isPaused()) {
         IMPULSE.push(seconds, degrees);
      }
   }

   public static void nearby(double x, double y, double z, double degrees, double range) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.level != null) {
         double distance = mc.gameRenderer.getMainCamera().getPosition().distanceTo(new Vec3(x, y, z));
         push(CameraImpulse.atDistance(degrees, distance, range));
      }
   }

   public static void effect(MountedWeapons.Effect e) {
      if (!e.flight()) {
         HumveeWeaponSystem.Weapon weapon = HumveeWeaponSystem.Weapon.byId(e.weapon());
         if (weapon != HumveeWeaponSystem.Weapon.SMOKE && weapon != HumveeWeaponSystem.Weapon.NONE) {
            ivf.physics.math.Vec3 at = e.impact() ? e.hit() : e.muzzle();
            if (at != null) {
               if (e.impact()) {
                  FilmDirector.burst(at.x(), at.y(), at.z());
               }

               Minecraft mc = Minecraft.getInstance();
               if (e.impact() || mc.player == null || !(mc.player.getVehicle() instanceof HumveeEntity h && h.getUUID().equals(e.vehicle()))) {
                  if (e.impact()) {
                     if (e.cookOff() && e.hitKind() == 3) {
                        ivf.physics.math.Vec3 c = e.muzzle();
                        nearby(c.x(), c.y(), c.z(), 1.6 + e.cookOffRadius() * 0.15, e.cookOffRadius() * 30.0);
                     } else {
                        if (e.explosive() || e.hitKind() == 3) {
                           nearby(
                              at.x(),
                              at.y(),
                              at.z(),
                              e.hitKind() == 3 || e.heavy()
                                 ? 1.6
                                 : (
                                    weapon != HumveeWeaponSystem.Weapon.TOW
                                          && weapon != HumveeWeaponSystem.Weapon.GRAD
                                          && weapon != HumveeWeaponSystem.Weapon.TURNTABLE
                                       ? 0.65
                                       : 1.2
                                 ),
                              e.heavy() ? 192.0 : 128.0
                           );
                        }
                     }
                  } else {
                     GunClass.Kind gun = GunClass.of(e);
                     if (gun == GunClass.Kind.TANK_GUN) {
                        nearby(at.x(), at.y(), at.z(), 1.5, 160.0);
                     } else if (gun == GunClass.Kind.ZU23) {
                        nearby(at.x(), at.y(), at.z(), 0.14, 48.0);
                     } else {
                        nearby(at.x(), at.y(), at.z(), switch (weapon) {
                           case TOW, GRAD, TURNTABLE -> 0.45;
                           case MK19 -> 0.55;
                           default -> 0.16;
                        }, 64.0);
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         clock();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void camera(ComputeCameraAngles event) {
      Minecraft mc = Minecraft.getInstance();
      clock();
      if (mc.player != null && mc.getCameraEntity() == mc.player && !mc.isPaused()) {
         double strength = (Double)IvfClientConfig.WEAPON_SHAKE.get() * (event.getCamera().isDetached() ? 0.25 : 1.0);
         if (!Ah1zTssClient.viewing() && !FilmDirector.steady()) {
            if (strength != 0.0 && !(IMPULSE.amplitude(seconds) < 0.001)) {
               event.setPitch((float)(event.getPitch() + IMPULSE.pitch(seconds) * strength));
               event.setYaw((float)(event.getYaw() + IMPULSE.yaw(seconds) * strength));
               event.setRoll((float)(event.getRoll() + IMPULSE.roll(seconds) * strength));
            }
         }
      }
   }
}
