package ivf.forge.aircraft.frame.client;

import ivf.aircraft.frame.TakeoffAssist;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Locale;
import java.util.function.DoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class MouseAimClient {
   private static final boolean SMOKE = Boolean.getBoolean("ivf.clientSmoke");
   public static final boolean ARCADE = !SMOKE || Boolean.getBoolean("ivf.mouseAimSmoke") || Boolean.getBoolean("ivf.su25ArcadeSmoke");
   private static MouseAimClient.Mode mode = MouseAimClient.Mode.LOOK;
   private static volatile MouseAimClient.Aim shown;
   private static volatile AircraftEntity shownOn;
   private static volatile DoubleFunction<BodyState> fuselage;
   private static final int WHITE = -385875969;
   private static final int SHADOW = -1879048192;
   private static final int NOSE = -520105920;

   public static void boarded() {
      mode = SMOKE ? MouseAimClient.Mode.LOOK : MouseAimClient.Mode.values()[IvfClientConfig.PLANE_MOUSE_MODE.get()];
   }

   public static boolean guided() {
      return mode == MouseAimClient.Mode.AIM || mode == MouseAimClient.Mode.CURSOR;
   }

   public static void set(MouseAimClient.Mode m) {
      mode = m;
   }

   private MouseAimClient() {
   }

   public static MouseAimClient.Mode mode() {
      return mode;
   }

   public static MouseAimClient.Mode cycle() {
      mode = MouseAimClient.Mode.values()[(mode.ordinal() + 1) % MouseAimClient.Mode.values().length];
      if (!SMOKE) {
         IvfClientConfig.PLANE_MOUSE_MODE.set(mode.ordinal());
         IvfClientConfig.SPEC.save();
      }

      Minecraft.getInstance().gui.setOverlayMessage(Component.translatable("message.ivf_aircraft.mouse_mode." + mode.name().toLowerCase(Locale.ROOT)), false);
      return mode;
   }

   public static void show(AircraftEntity e, MouseAimClient.Aim aim, DoubleFunction<BodyState> drawn) {
      shownOn = e;
      shown = aim;
      fuselage = drawn;
   }

   public static void hide(MouseAimClient.Aim aim) {
      if (shown == aim) {
         shown = null;
         shownOn = null;
         fuselage = null;
      }
   }

   @SubscribeEvent
   public static void overlays(RegisterGuiOverlaysEvent event) {
      event.registerAboveAll(
         "aircraft_mouse_aim",
         (gui, g, partial, width, height) -> {
            Minecraft mc = Minecraft.getInstance();
            MouseAimClient.Aim aim = shown;
            AircraftEntity e = shownOn;
            if (aim != null
               && e != null
               && guided()
               && !mc.options.hideGui
               && mc.player != null
               && mc.player.getVehicle() == e
               && !AircraftGForce.hidesHud(e)) {
               draw(g, mc, aim, partial);
            }
         }
      );
   }

   private static void draw(GuiGraphics g, Minecraft mc, MouseAimClient.Aim aim, float partial) {
      Quaternionf cam = mc.gameRenderer.getMainCamera().rotation();
      Quat camera = new Quat(cam.x(), cam.y(), cam.z(), cam.w());
      double tan = Math.tan(Math.toRadians(CollimatorZoom.fieldOfView()) / 2.0);
      int w = g.guiWidth();
      int h = g.guiHeight();
      if (mode == MouseAimClient.Mode.CURSOR) {
         cursor(g, aim, w, h);
         nose(g, camera, tan, w, h, partial);
      } else {
         int[] a = project(camera, aim.direction(), tan, w, h);
         if (a != null && a[0] >= 8 && a[1] >= 8 && a[0] <= w - 8 && a[1] <= h - 8) {
            ring(g, a[0], a[1], 7, -1879048192, 1);
            ring(g, a[0], a[1], 6, -385875969, 0);
         } else {
            Vec3 c = camera.conjugate().rotate(aim.direction());
            double ax = -c.x();
            double ay = c.y();
            double l = Math.hypot(ax, ay);
            if (l < 1.0E-6) {
               ax = 0.0;
               ay = -1.0;
               l = 1.0;
            }

            int x = (int)Math.round(w / 2.0 + ax / l * (Math.min(w, h) / 2.0 - 14.0));
            int y = (int)Math.round(h / 2.0 - ay / l * (Math.min(w, h) / 2.0 - 14.0));
            g.fill(x - 3, y - 3, x + 4, y + 4, -1879048192);
            g.fill(x - 2, y - 2, x + 3, y + 3, -385875969);
         }

         nose(g, camera, tan, w, h, partial);
      }
   }

   private static void cursor(GuiGraphics g, MouseAimClient.Aim aim, int w, int h) {
      int r = (int)(h * 0.3);
      int cx = w / 2;
      int cy = h / 2;
      int x = cx + (int)Math.round(aim.cursorX() * r);
      int y = cy + (int)Math.round(aim.cursorY() * r);
      ring(g, cx, cy, Math.max(3, (int)(r * 0.07)), -1879048192, 1);
      ring(g, cx, cy, Math.max(3, (int)(r * 0.07)), -385875969, 0);
      double l = Math.hypot(x - cx, y - cy);

      for (double d = 8.0; d < l - 7.0; d += 5.0) {
         int px = cx + (int)Math.round((x - cx) * d / l);
         int py = cy + (int)Math.round((y - cy) * d / l);
         g.fill(px, py, px + 1, py + 1, -385875969);
      }

      ring(g, x, y, 6, -1879048192, 1);
      ring(g, x, y, 5, -385875969, 0);
   }

   private static void nose(GuiGraphics g, Quat camera, double tan, int w, int h, float partial) {
      DoubleFunction<BodyState> drawn = fuselage;
      BodyState body = drawn == null ? null : drawn.apply(partial);
      if (body != null) {
         int[] n = project(camera, body.rotation().rotate(Vec3.Z), tan, w, h);
         if (n != null) {
            g.fill(n[0] - 5, n[1], n[0] + 6, n[1] + 1, -520105920);
            g.fill(n[0], n[1] - 5, n[0] + 1, n[1] + 6, -520105920);
         }
      }
   }

   private static int[] project(Quat camera, Vec3 direction, double tan, int w, int h) {
      Vec3 c = camera.conjugate().rotate(direction);
      if (c.z() <= 0.001) {
         return null;
      } else {
         double x = -c.x() / c.z() / tan;
         double y = c.y() / c.z() / tan;
         int sx = (int)Math.round(w / 2.0 + x * h / 2.0);
         int sy = (int)Math.round(h / 2.0 - y * h / 2.0);
         return sx >= -50 && sy >= -50 && sx <= w + 50 && sy <= h + 50 ? new int[]{sx, sy} : null;
      }
   }

   private static void ring(GuiGraphics g, int x, int y, int r, int c, int thick) {
      int n = Math.max(16, r * 6);

      for (int i = 0; i < n; i++) {
         double t = (Math.PI * 2) * i / n;
         int px = x + (int)Math.round(r * Math.cos(t));
         int py = y + (int)Math.round(r * Math.sin(t));
         g.fill(px - thick, py - thick, px + 1 + thick, py + 1 + thick, c);
      }
   }

   public static final class Aim {
      public final ivf.aircraft.frame.MouseAim law;
      public final TakeoffAssist takeoff = new TakeoffAssist();
      private double yaw;
      private double pitch;
      private double cursorX;
      private double cursorY;
      private double held = Double.NaN;
      private static final double CURSOR_TRAVEL = 45.0;
      private static final double CURSOR_DEAD = 0.07;
      private static final double CURSOR_LEAD = 60.0;
      private static final double CURSOR_CLIMB = 55.0;
      private static final double RAISE = 12.0;
      private static final double RUN_STEADY = 0.3;

      public Aim(ivf.aircraft.frame.MouseAim.Tuning tuning) {
         this.law = new ivf.aircraft.frame.MouseAim(tuning);
      }

      public void reset(Quat attitude) {
         Vec3 n = attitude.rotate(Vec3.Z);
         this.yaw = Math.toDegrees(Math.atan2(-n.x(), n.z()));
         this.pitch = Math.max(-60.0, Math.min(60.0, -Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, n.y()))))));
         this.law.reset();
         this.cursorX = this.cursorY = 0.0;
         this.held = Double.NaN;
      }

      public void turn(double dYaw, double dPitch) {
         double k = 0.15 * CollimatorZoom.sensitivity();
         if (MouseAimClient.mode == MouseAimClient.Mode.CURSOR) {
            this.cursorX += dYaw * k / 45.0;
            this.cursorY += dPitch * k / 45.0;
            double l = Math.hypot(this.cursorX, this.cursorY);
            if (l > 1.0) {
               this.cursorX /= l;
               this.cursorY /= l;
            }
         } else {
            this.yaw = this.yaw + dYaw * k * (this.takeoff.rolling() ? 0.3 : 1.0);
            this.pitch = Math.max(-89.0, Math.min(89.0, this.pitch + dPitch * k));
         }
      }

      private static double dead(double v) {
         double a = Math.abs(v);
         return a < 0.07 ? 0.0 : Math.signum(v) * (a - 0.07) / 0.9299999999999999;
      }

      private void follow(Vec3 nose) {
         double heading = Math.toDegrees(Math.atan2(-nose.x(), nose.z()));
         double x = dead(this.cursorX);
         if (x != 0.0) {
            this.yaw = heading + x * 60.0;
            this.held = Double.NaN;
         } else {
            if (Double.isNaN(this.held)) {
               this.held = heading;
            }

            this.yaw = this.held;
         }

         this.pitch = dead(this.cursorY) * 55.0;
      }

      public void steerByHand(Quat attitude) {
         Vec3 n = attitude.rotate(Vec3.Z);
         this.yaw = this.held = Math.toDegrees(Math.atan2(-n.x(), n.z()));
      }

      double cursorX() {
         return this.cursorX;
      }

      double cursorY() {
         return this.cursorY;
      }

      public Vec3 direction() {
         double y = Math.toRadians(this.yaw);
         double p = Math.toRadians(this.pitch);
         return new Vec3(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
      }

      public float[] look(Quat attitude) {
         Vec3 d = attitude.conjugate().rotate(this.direction());
         return new float[]{(float)Math.toDegrees(Math.atan2(-d.x(), d.z())), (float)(-Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, d.y())))))};
      }

      public ivf.aircraft.frame.MouseAim.Output step(
         BodyState root, double scale, boolean ground, boolean gearDown, double flaps, boolean flapsUp, double throttle, double dt
      ) {
         double airspeed = root.linearVelocity().length() * scale;
         this.takeoff.step(ground, throttle, airspeed, this.law.tuning().rotateSpeed(), root.position().y(), flapsUp);
         if (MouseAimClient.mode == MouseAimClient.Mode.CURSOR) {
            this.follow(root.rotation().rotate(Vec3.Z));
         }

         double floor = -Math.toDegrees(this.takeoff.floor());
         if (!Double.isNaN(floor) && this.pitch > floor) {
            this.pitch = MouseAimClient.mode == MouseAimClient.Mode.CURSOR ? floor : Math.max(floor, this.pitch - 12.0 * dt);
         }

         return this.law
            .step(
               new ivf.aircraft.frame.MouseAim.State(root.rotation(), root.linearVelocity(), root.angularVelocity(), airspeed, ground, gearDown, flaps),
               this.direction(),
               dt
            );
      }
   }

   public static enum Mode {
      AIM,
      CURSOR,
      LOOK,
      STICK;
   }
}
