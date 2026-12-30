package ivf.forge.aircraft.frame.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.client.SeatKeyMapping;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class MouseAim {
   public static final KeyMapping MODE = new SeatKeyMapping(
      "key.ivf_aircraft.flight_mode", AircraftClient.SHARED, Type.KEYSYM, 75, "key.categories.ivf_aircraft"
   );
   private static final double DEGREES_PER_UNIT = 0.15;
   private static final double LOOK_RETURN = 0.2;
   private static Entity aircraft;
   private static double aimYaw;
   private static double aimPitch;
   private static double lookYaw;
   private static double lookPitch;
   private static boolean looking;
   private static Vec3 nose = Vec3.Z;
   private static boolean pullUp;
   private static boolean gLimited;
   private static boolean stall;
   private static double fov = 70.0;
   private static long lookNanos;
   private static double travelX;
   private static double travelY;
   private static final double COCKPIT_CONE = 35.0;
   private static boolean cockpit;
   private static Vec3 flown;
   private static boolean migrated;

   private MouseAim() {
   }

   public static boolean flies(Entity e) {
      return e != null && e == aircraft && on();
   }

   public static boolean on() {
      return mode() == IvfClientConfig.FlightMode.ARCADE;
   }

   private static IvfClientConfig.FlightMode mode() {
      LocalPlayer p = Minecraft.getInstance().player;
      Entity v = p == null ? null : p.getVehicle();
      boolean wings = winged(v);

      try {
         IvfClientConfig.FlightMode m = (IvfClientConfig.FlightMode)IvfClientConfig.flightMode(v, wings).get();
         return m == IvfClientConfig.FlightMode.SUPERB && v instanceof F16Entity ? IvfClientConfig.FlightMode.ARCADE : m;
      } catch (IllegalStateException var4) {
         return !wings && !(v instanceof Mi8Entity) ? IvfClientConfig.FlightMode.SUPERB : IvfClientConfig.FlightMode.ARCADE;
      }
   }

   private static boolean winged(Entity v) {
      return v instanceof Su25Entity || v instanceof F16Entity;
   }

   public static boolean rates(Entity e) {
      return e != null && e == aircraft && superb();
   }

   public static boolean superb() {
      return mode() == IvfClientConfig.FlightMode.SUPERB;
   }

   public static void rate(double yaw, double pitch, boolean freeLook) {
      if (freeLook) {
         looking = true;
         lookYaw = Math.max(-170.0, Math.min(170.0, lookYaw + yaw * 0.15));
         lookPitch = Math.max(-80.0, Math.min(80.0, lookPitch - pitch * 0.15));
      } else {
         travelX += yaw;
         travelY += pitch;
      }
   }

   public static double[] takeTravel() {
      double k = Math.toRadians(0.15) * (Double)IvfClientConfig.SUPERB_MOUSE_SENSITIVITY.get();
      double x = travelX * k;
      double y = -travelY * k;
      travelY = 0.0;
      travelX = 0.0;
      return new double[]{x, y};
   }

   public static float[] freeLookAngles() {
      return new float[]{(float)lookYaw, (float)(-lookPitch)};
   }

   public static void fly(Entity e, Vec3 noseNow) {
      if (e != aircraft) {
         aircraft = e;
         looking = false;
         lookPitch = 0.0;
         lookYaw = 0.0;
         stall = false;
         gLimited = false;
         pullUp = false;
         travelY = 0.0;
         travelX = 0.0;
         aimAt(noseNow);
      }

      nose = noseNow;
   }

   public static void leave(Entity e) {
      if (e == aircraft) {
         aircraft = null;
         stall = false;
         gLimited = false;
         pullUp = false;
      }
   }

   public static void aimAt(Vec3 direction) {
      aimAtRaw(direction);
      flown = null;
   }

   private static void aimAtRaw(Vec3 direction) {
      double h = Math.hypot(direction.x(), direction.z());
      aimYaw = Math.toDegrees(Math.atan2(-direction.x(), direction.z()));
      aimPitch = Math.toDegrees(Math.atan2(direction.y(), Math.max(h, 1.0E-9)));
      aimPitch = Math.max(-85.0, Math.min(85.0, aimPitch));
   }

   public static void mouse(double yaw, double pitch, boolean freeLook) {
      double k = 0.15 * (Double)IvfClientConfig.ARCADE_AIM_SENSITIVITY.get() * (cockpit ? (Double)IvfClientConfig.ARCADE_COCKPIT_SENSITIVITY.get() : 1.0);
      if (freeLook) {
         looking = true;
         lookYaw = Math.max(-170.0, Math.min(170.0, lookYaw + yaw * 0.15));
         lookPitch = Math.max(-80.0, Math.min(80.0, lookPitch - pitch * 0.15));
      } else {
         aimYaw += yaw * k;
         aimYaw = aimYaw - Math.floor((aimYaw + 180.0) / 360.0) * 360.0;
         aimPitch = Math.max(-85.0, Math.min(85.0, aimPitch - pitch * k));
         if (cockpit) {
            Vec3 d = aim();
            double c = d.x() * nose.x() + d.y() * nose.y() + d.z() * nose.z();
            double lim = Math.cos(Math.toRadians(35.0));
            if (c < lim) {
               Vec3 side = d.add(nose.multiply(-c));
               double l = side.length();
               if (l > 1.0E-6) {
                  Vec3 back = nose.multiply(lim).add(side.multiply(Math.sin(Math.toRadians(35.0)) / l));
                  aimAtRaw(back);
               }
            }
         }
      }
   }

   public static void cockpit(boolean inside) {
      cockpit = inside;
   }

   public static float[] cockpitLook(Quat rotation) {
      float[] free = freeLookAngles();
      double k = on() ? AircraftZoom.amount() : 0.0;
      if (k <= 0.0) {
         return free;
      } else {
         float[] head = headLook(rotation);
         return new float[]{(float)(free[0] + (head[0] - free[0]) * k), (float)(free[1] + (head[1] - free[1]) * k)};
      }
   }

   public static Vec3 flownAim(double dt) {
      Vec3 raw = aim();
      double tau = (Double)IvfClientConfig.ARCADE_AIM_SMOOTHING.get();
      if (flown != null && !(tau < 0.001)) {
         double f = -Math.expm1(-Math.max(0.0, dt) / tau);
         Vec3 n = flown.add(raw.add(flown.multiply(-1.0)).multiply(f));
         double l = n.length();
         flown = l < 1.0E-9 ? raw : n.multiply(1.0 / l);
         return flown;
      } else {
         flown = raw;
         return raw;
      }
   }

   public static void carry(Vec3 before, Vec3 now) {
      double dy = Math.toDegrees(Math.atan2(-now.x(), now.z()) - Math.atan2(-before.x(), before.z()));
      dy -= Math.floor((dy + 180.0) / 360.0) * 360.0;
      double dp = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, now.y()))) - Math.asin(Math.max(-1.0, Math.min(1.0, before.y()))));
      aimYaw += dy;
      aimYaw = aimYaw - Math.floor((aimYaw + 180.0) / 360.0) * 360.0;
      aimPitch = Math.max(-85.0, Math.min(85.0, aimPitch + dp));
      if (flown != null) {
         flown = aim();
      }
   }

   public static void turn(double degrees) {
      aimYaw += degrees;
      aimYaw = aimYaw - Math.floor((aimYaw + 180.0) / 360.0) * 360.0;
   }

   public static Vec3 aim() {
      return direction(aimYaw, aimPitch);
   }

   public static Vec3 view() {
      return direction(aimYaw + lookYaw, Math.max(-89.0, Math.min(89.0, aimPitch + lookPitch)));
   }

   private static Vec3 direction(double yawDegrees, double pitchDegrees) {
      double y = Math.toRadians(yawDegrees);
      double p = Math.toRadians(pitchDegrees);
      return new Vec3(-Math.sin(y) * Math.cos(p), Math.sin(p), Math.cos(y) * Math.cos(p));
   }

   public static void freeLook(boolean held) {
      long now = System.nanoTime();
      double dt = lookNanos == 0L ? 0.0 : Math.min(0.1, (now - lookNanos) / 1.0E9);
      lookNanos = now;
      if (!held && looking) {
         double keep = Math.exp(-dt / 0.2);
         lookYaw *= keep;
         lookPitch *= keep;
         if (Math.abs(lookYaw) < 0.05 && Math.abs(lookPitch) < 0.05) {
            lookPitch = 0.0;
            lookYaw = 0.0;
            looking = false;
         }
      }
   }

   public static void status(boolean pulledUp, boolean gLimit, boolean stalled) {
      pullUp = pulledUp;
      gLimited = gLimit;
      stall = stalled;
   }

   public static MouseAim.Chase chase(Vec3 pivot, double distance, double rise, boolean mirrored) {
      Minecraft mc = Minecraft.getInstance();
      Vec3 d = view();
      Quat view = Quat.axisAngle(Vec3.Y, Math.atan2(d.x(), d.z())).multiply(Quat.axisAngle(Vec3.X, -Math.asin(Math.max(-1.0, Math.min(1.0, d.y())))));
      Vec3 from = pivot.add(new Vec3(0.0, rise, 0.0));
      Vec3 back = d.multiply(mirrored ? distance : -distance);
      net.minecraft.world.phys.Vec3 start = new net.minecraft.world.phys.Vec3(from.x(), from.y(), from.z());
      net.minecraft.world.phys.Vec3 end = start.add(back.x(), back.y(), back.z());
      BlockHitResult hit = mc.level.clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, mc.player));
      net.minecraft.world.phys.Vec3 p = hit.getLocation();
      if (mirrored) {
         view = view.multiply(Quat.axisAngle(Vec3.Y, Math.PI));
      }

      return new MouseAim.Chase(view, new Vec3(p.x, p.y, p.z));
   }

   public static float[] headLook(Quat rotation) {
      Vec3 b = rotation.conjugate().rotate(view());
      return new float[]{(float)Math.toDegrees(Math.atan2(-b.x(), b.z())), (float)(-Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, b.y())))))};
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (!migrated && mc.level != null) {
            migrated = true;
            IvfClientConfig.migrateFlight();
         }

         boolean seated = mc.player != null && mc.player.getVehicle() instanceof AircraftEntity;

         while (MODE.consumeClick()) {
            if (seated && mc.screen == null) {
               EnumValue<IvfClientConfig.FlightMode> setting = IvfClientConfig.flightMode(mc.player.getVehicle(), winged(mc.player.getVehicle()));
               IvfClientConfig.FlightMode[] modes = IvfClientConfig.FlightMode.values();
               IvfClientConfig.FlightMode next = modes[(((IvfClientConfig.FlightMode)setting.get()).ordinal() + 1) % modes.length];
               if (mc.player.getVehicle() instanceof F16Entity) {
                  next = on() ? IvfClientConfig.FlightMode.REALISTIC : IvfClientConfig.FlightMode.ARCADE;
               }

               setting.set(next);
               IvfClientConfig.SPEC.save();
               aimAt(nose);
               looking = false;
               lookPitch = 0.0;
               lookYaw = 0.0;
               travelY = 0.0;
               travelX = 0.0;
               mc.gui
                  .setOverlayMessage(
                     Component.translatable(
                        "message.ivf_aircraft.mode_"
                           + next.name().toLowerCase(Locale.ROOT)
                           + (next == IvfClientConfig.FlightMode.ARCADE && mc.player.getVehicle() instanceof Mi8Entity ? "_mi8" : "")
                     ),
                     false
                  );
            }
         }

         if (aircraft != null && (mc.player == null || mc.player.getVehicle() != aircraft)) {
            leave(aircraft);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void fov(ComputeFov event) {
      fov = event.getFOV();
   }

   static void draw(GuiGraphics g) {
      Minecraft mc = Minecraft.getInstance();
      boolean arcade = on();
      if (aircraft != null && (arcade || superb()) && !mc.options.hideGui && mc.player != null && mc.player.getVehicle() == aircraft && mc.screen == null
         )
       {
         if (!(aircraft instanceof AircraftEntity a && AircraftGForce.hidesHud(a))) {
            Camera camera = mc.gameRenderer.getMainCamera();
            int w = g.guiWidth();
            int h = g.guiHeight();
            double f = h / 2.0 / Math.tan(Math.toRadians(fov) / 2.0);
            float[] at = project(camera, aim(), w, h, f);
            if (at != null && arcade) {
               smoothRing(g, at[0], at[1], 7.0F, -520093697);
            }

            float[] cross = project(camera, nose, w, h, f);
            if (cross != null) {
               int x = Math.round(cross[0]);
               int y = Math.round(cross[1]);
               int c = -528622785;
               g.fill(x - 6, y, x - 1, y + 1, c);
               g.fill(x + 2, y, x + 7, y + 1, c);
               g.fill(x, y - 6, x + 1, y - 1, c);
               g.fill(x, y + 2, x + 1, y + 7, c);
            }

            String warn = pullUp ? "hud.ivf_aircraft.pull_up" : (stall ? "hud.ivf_aircraft.stall" : (gLimited ? "hud.ivf_aircraft.g_limit" : null));
            if (warn != null && (!arcade || !winged(aircraft))) {
               MutableComponent text = Component.translatable(warn);
               g.drawString(mc.font, text, (w - mc.font.width(text)) / 2, h / 2 + 48, !pullUp && !stall ? -1007600 : -37024, true);
            }
         }
      }
   }

   public static float[] project(Camera camera, Vec3 d, int w, int h) {
      return project(camera, d, w, h, h / 2.0 / Math.tan(Math.toRadians(fov) / 2.0));
   }

   private static float[] project(Camera camera, Vec3 d, int w, int h, double f) {
      Vector3f look = camera.getLookVector();
      Vector3f up = camera.getUpVector();
      Vector3f left = camera.getLeftVector();
      double z = d.x() * look.x() + d.y() * look.y() + d.z() * look.z();
      if (z < 0.05) {
         return null;
      } else {
         double x = d.x() * left.x() + d.y() * left.y() + d.z() * left.z();
         double y = d.x() * up.x() + d.y() * up.y() + d.z() * up.z();
         double sx = w / 2.0 - x / z * f;
         double sy = h / 2.0 - y / z * f;
         return !(Math.abs(sx) > 4 * w) && !(Math.abs(sy) > 4 * h) ? new float[]{(float)sx, (float)sy} : null;
      }
   }

   public static void smoothRing(GuiGraphics g, float cx, float cy, float r, int color) {
      Minecraft mc = Minecraft.getInstance();
      float px = (float)(1.0 / mc.getWindow().getGuiScale());
      float a = (color >>> 24) / 255.0F;
      float red = (color >> 16 & 0xFF) / 255.0F;
      float gr = (color >> 8 & 0xFF) / 255.0F;
      float bl = (color & 0xFF) / 255.0F;
      float[] radii = new float[]{r - 2.2F * px, r - 1.1F * px, r + 1.1F * px, r + 2.2F * px};
      float[] alpha = new float[]{0.0F, a, a, 0.0F};
      g.flush();
      RenderSystem.disableCull();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      Matrix4f m = g.pose().last().pose();
      Tesselator t = Tesselator.getInstance();

      for (int band = 0; band < 3; band++) {
         BufferBuilder b = t.getBuilder();
         b.begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);

         for (int i = 0; i <= 72; i++) {
            double ang = i * Math.PI * 2.0 / 72.0;
            float c = (float)Math.cos(ang);
            float sn = (float)Math.sin(ang);
            b.vertex(m, cx + c * radii[band], cy + sn * radii[band], 0.0F).color(red, gr, bl, alpha[band]).endVertex();
            b.vertex(m, cx + c * radii[band + 1], cy + sn * radii[band + 1], 0.0F).color(red, gr, bl, alpha[band + 1]).endVertex();
         }

         t.end();
      }

      RenderSystem.disableBlend();
      RenderSystem.enableCull();
   }

   public record Chase(Quat view, Vec3 anchor) {
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   static final class MouseAimSetup {
      @SubscribeEvent
      static void mouseAimKeys(RegisterKeyMappingsEvent event) {
         event.register(MouseAim.MODE);
      }

      @SubscribeEvent
      static void mouseAimOverlay(RegisterGuiOverlaysEvent event) {
         event.registerAboveAll("arcade_aim", (gui, graphics, partial, width, height) -> {
            gui.setupOverlayRenderState(true, false);
            MouseAim.draw(graphics);
         });
      }
   }
}
