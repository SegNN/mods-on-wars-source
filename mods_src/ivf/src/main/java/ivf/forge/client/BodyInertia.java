package ivf.forge.client;

import ivf.forge.IvfClientConfig;
import ivf.forge.client.film.FilmDirector;
import ivf.forge.mixin.CameraPositionAccess;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.RiderInertia;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class BodyInertia {
   static final double NOD = Math.toRadians(4.5);
   static final double SLIDE = 0.08;
   static final double DIP = 0.02;
   static final double TRAIL = 0.45;
   private static final RiderInertia HEAD = new RiderInertia();
   private static Entity vehicle;
   private static long nanos;
   private static double clock = Double.NaN;
   private static double nod;
   private static double slide;
   private static double dip;

   private BodyInertia() {
   }

   static double nod() {
      return nod;
   }

   static double slide() {
      return slide;
   }

   static Vec3 eye() {
      return new Vec3(0.0, dip, slide);
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void camera(ComputeCameraAngles event) {
      Minecraft mc = Minecraft.getInstance();
      dip = 0.0;
      slide = 0.0;
      nod = 0.0;
      Entity ride = mc.player != null && mc.getCameraEntity() == mc.player ? mc.player.getVehicle() : null;
      BodyState root = root(ride, mc.player, event.getPartialTick());
      if (root == null) {
         vehicle = null;
      } else {
         long now = System.nanoTime();
         double drawn = VehicleWorld.renderSeconds(mc.level, event.getPartialTick());
         double dt = !Double.isNaN(drawn) && !Double.isNaN(clock) ? drawn - clock : (now - nanos) * 1.0E-9;
         clock = drawn;
         nanos = now;
         if (ride != vehicle) {
            vehicle = ride;
            HEAD.reset();
            dt = 0.0;
         }

         double lean = HEAD.update(root.rotation().conjugate().rotate(root.linearVelocity()).z(), mc.isPaused() ? 0.0 : Math.max(0.0, dt));
         double strength = (Double)IvfClientConfig.BODY_INERTIA.get() * lean;
         if (!(Math.abs(strength) < 1.0E-4) && !FilmDirector.steady() && !laysGun(ride, mc.player)) {
            Camera camera = event.getCamera();
            net.minecraft.world.phys.Vec3 at = camera.getPosition();
            Vec3 ahead = root.rotation().rotate(Vec3.Z);
            CameraPositionAccess position = (CameraPositionAccess)camera;
            if (camera.isDetached()) {
               if (!mc.options.getCameraType().isMirrored()) {
                  Vector3f look = camera.getLookVector();
                  double along = 0.45 * strength * Math.max(0.0, look.x() * ahead.x() + look.y() * ahead.y() + look.z() * ahead.z());
                  net.minecraft.world.phys.Vec3 to = at.add(look.x() * along, look.y() * along, look.z() * along);
                  if (along < 0.0) {
                     net.minecraft.world.phys.Vec3 past = to.add(-look.x() * 0.1, -look.y() * 0.1, -look.z() * 0.1);
                     net.minecraft.world.phys.Vec3 hit = mc.level.clip(new ClipContext(at, past, Block.VISUAL, Fluid.NONE, mc.player)).getLocation();
                     if (hit.distanceToSqr(past) > 1.0E-6) {
                        return;
                     }
                  }

                  position.ivfPosition(to.x, to.y, to.z);
               }
            } else if (!GunScope.active() && Bmp2Optics.mode() < 0) {
               double steady = 1.0 / Math.max(1.0, VehicleZoom.power());
               boolean busy = !drives(ride, mc.player) && (!mc.player.getMainHandItem().isEmpty() || !mc.player.getOffhandItem().isEmpty());
               slide = 0.08 * strength * (busy ? 0.6 : 1.0);
               Vec3 up = root.rotation().rotate(Vec3.Y);
               dip = -0.02 * Math.abs(strength);
               position.ivfPosition(
                  at.x + ahead.x() * slide + up.x() * dip,
                  at.y + ahead.y() * slide + up.y() * dip,
                  at.z + ahead.z() * slide + up.z() * dip
               );
               if (!busy) {
                  double yaw = Math.toRadians(event.getYaw());
                  nod = NOD * strength * steady * (-Math.sin(yaw) * ahead.x() + Math.cos(yaw) * ahead.z());
                  event.setPitch((float)(event.getPitch() + Math.toDegrees(nod)));
                  Quaternionf r = camera.rotation();
                  Quat view = Quat.axisAngle(new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw)), nod).multiply(new Quat(r.x(), r.y(), r.z(), r.w()));
                  Vec3 f = view.rotate(Vec3.Z);
                  Vec3 u = view.rotate(Vec3.Y);
                  Vec3 l = view.rotate(Vec3.X);
                  camera.rotation().set((float)view.x(), (float)view.y(), (float)view.z(), (float)view.w());
                  camera.getLookVector().set((float)f.x(), (float)f.y(), (float)f.z());
                  camera.getUpVector().set((float)u.x(), (float)u.y(), (float)u.z());
                  camera.getLeftVector().set((float)l.x(), (float)l.y(), (float)l.z());
               }
            }
         }
      }
   }

   private static BodyState root(Entity ride, Entity person, double partial) {
      if (ride instanceof HumveeEntity h) {
         return h.seat(person) >= 0 && h.poseBuffer.ready()
            ? VehicleWorld.get(h.level()).rendered(h, partial).snapshot().bodies().get(h.rig().car().chassis().id())
            : null;
      } else {
         return ride instanceof Bmp2Entity b && b.seat(person) >= 0
            ? b.assembly().binding().renderFrame(partial).snapshot().bodies().get(b.rig().hull().id())
            : null;
      }
   }

   private static boolean drives(Entity ride, Entity person) {
      return ride instanceof HumveeEntity h ? h.seat(person) == 0 : ride instanceof Bmp2Entity b && b.seat(person) == 0;
   }

   private static boolean laysGun(Entity ride, Entity person) {
      return ride instanceof HumveeEntity h
         ? h.isGunner(person) && !GradClient.cabView(h)
         : ride instanceof Bmp2Entity b && (b.seat(person) == b.gunnerSeat() || b.spec().roofGun(b.seat(person)) != null);
   }
}
