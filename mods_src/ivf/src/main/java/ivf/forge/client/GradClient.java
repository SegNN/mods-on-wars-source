package ivf.forge.client;

import com.mojang.blaze3d.platform.Window;
import ivf.forge.client.sight.GuiSightPen;
import ivf.forge.client.sight.SightArt;
import ivf.forge.client.sight.SightPen;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.GradLaying;
import ivf.humvee.GradPackage;
import ivf.humvee.GunLaying;
import ivf.humvee.HumveeTurretAim;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.RocketTruck;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

final class GradClient {
   static final double LOOK_DOWN = 30.0;
   private static final long SOLVE_NANOS = 40000000L;
   private static final GradLaying GRAD = new GradLaying();
   private static final GradLaying HIMARS = new GradLaying(RocketTruck.HIMARS);
   private static GradLaying LAYING = GRAD;
   private static final GunLaying.Lay LOOK = new GunLaying.Lay();
   private static final double[] DIRECTION = new double[3];
   private static HumveeEntity solvedFor;
   private static long solvedAt;
   private static final int[] MARK = new int[2];

   private GradClient() {
   }

   static boolean launcher(HumveeEntity h) {
      return h != null && RocketTruck.of(h.weaponSystem().installed()) != null;
   }

   static boolean cabView(HumveeEntity h) {
      return launcher(h) && Minecraft.getInstance().options.getCameraType().isFirstPerson() && !GunScope.wheeledActive();
   }

   static boolean rolling(HumveeEntity h) {
      return Math.hypot(h.getX() - h.xo, h.getZ() - h.zo) * 20.0 > 1.2;
   }

   static boolean laying(HumveeEntity h) {
      return launcher(h) && !rolling(h) && !cabView(h);
   }

   static void unseen(Vec3 mount, Vec3 forward) {
      double flat = Math.hypot(forward.x(), forward.z());
      if (GunSight.aimFresh() && !(GunSight.aimDistance() < 1023.0) && !(flat < 1.0E-6)) {
         double range = GradPackage.indirectRange(Math.toDegrees(Math.atan2(forward.y(), flat)), Minecraft.getInstance().options.getEffectiveRenderDistance() * 16);
         GunSight.aimAt(mount.x() + forward.x() / flat * range, mount.y(), mount.z() + forward.z() / flat * range, range);
      }
   }

   static void want(HumveeEntity h, Vec3 mount, Quat hull, double yaw, double elevation, GunLaying.Lay out) {
      if (rolling(h)) {
         out.yaw = 0.0;
         out.elevation = 0.0;
      } else if (laying(h) && GunSight.aimFresh()) {
         long now = System.nanoTime();
         if (solvedFor != h || now - solvedAt > 40000000L) {
            solvedFor = h;
            solvedAt = now;
            LAYING = RocketTruck.of(h.weaponSystem().installed()) == RocketTruck.HIMARS ? HIMARS : GRAD;
            LAYING.solve(mount, hull, new Vec3(GunSight.aimX(), GunSight.aimY(), GunSight.aimZ()));
         }

         out.yaw = LAYING.yaw;
         out.elevation = LAYING.elevation;
      } else {
         out.yaw = HumveeTurretAim.wrap(yaw);
         out.elevation = elevation;
      }
   }

   private static boolean solved(HumveeEntity h) {
      return solvedFor == h && laying(h) && System.nanoTime() - solvedAt < 500000000L;
   }

   private static boolean behind(HumveeEntity h) {
      HumveeWeaponSystem.Spec spec = h.weaponSystem().spec(h.weaponSystem().installed());
      return LAYING.yaw > spec.maxYaw() || LAYING.yaw < spec.minYaw();
   }

   static boolean outOfReach(HumveeEntity h) {
      return solved(h) && (!LAYING.flight.reachable || behind(h));
   }

   static int range(HumveeEntity h) {
      return solved(h) ? (int)Math.min(9990L, Math.round(LAYING.distance)) : -1;
   }

   static String note(HumveeEntity h) {
      if (!solved(h)) {
         return rolling(h) ? "НА ХОДУ" : "";
      } else {
         return behind(h)
            ? "НЕ ДОВЕРНУТЬ"
            : (LAYING.flight.reachable ? String.format(Locale.ROOT, "%.1f С", LAYING.flight.time) : (LAYING.flight.close ? "БЛИЗКО" : "ДАЛЕКО"));
      }
   }

   static boolean mark(HumveeEntity h, int width, int height, int[] out) {
      if (!solved(h)) {
         return false;
      } else {
         Minecraft mc = Minecraft.getInstance();
         float partial = mc.getFrameTime();
         BodyState root = VehicleWorld.get(mc.level).rendered(h, partial).snapshot().bodies().get(h.rig().car().chassis().id());
         HumveeTurretAim.Angles gun = WeaponAimClient.sample(h);
         VehicleAim.local(root.rotation(), VehicleAim.lookYaw(mc.player, partial), VehicleAim.lookPitch(mc.player, partial), LOOK);
         GunLaying.worldDirection(
            root.rotation(),
            LOOK.yaw + HumveeTurretAim.wrap(gun.yaw() - LAYING.yaw),
            Math.max(-85.0, Math.min(85.0, LOOK.elevation + gun.elevation() - LAYING.elevation)),
            DIRECTION
         );
         Camera camera = mc.gameRenderer.getMainCamera();
         net.minecraft.world.phys.Vec3 at = camera.getPosition();
         return GunSight.project(
            camera,
            GunSight.fov(),
            width,
            height,
            at.x + DIRECTION[0] * 100.0,
            at.y + DIRECTION[1] * 100.0,
            at.z + DIRECTION[2] * 100.0,
            out
         );
      }
   }

   static void sight(GuiGraphics graphics, int width, int height, HumveeEntity h) {
      if (!cabView(h)) {
         GunSight.aimMark(graphics, width, height);
         if (mark(h, width, height, MARK)) {
            GunSight.gunMark(graphics, MARK[0], MARK[1], outOfReach(h));
         }

         String text = note(h);
         if (solved(h)) {
            text = range(h) + " М  " + text;
         }

         if (!text.isEmpty()) {
            caption(graphics, text, outOfReach(h) ? -20416 : -725020);
         }
      }
   }

   private static void caption(GuiGraphics graphics, String text, int colour) {
      Window window = Minecraft.getInstance().getWindow();
      int w = window.getWidth();
      int v = window.getHeight();
      int unit = SightArt.unit(w, v);
      int cell = Math.max(1, Math.round(unit * 0.8F));
      GuiSightPen pen = GuiSightPen.begin(graphics);

      try {
         pen.bold(text, (w - SightPen.boldWidth(text, cell)) / 2.0F, v / 2.0F + 20 * unit, cell, colour, true);
      } finally {
         pen.end();
      }
   }
}
