package ivf.forge.aircraft.ah1z.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.aircraft.ah1z.Ah1zHelmetSight;
import ivf.aircraft.ah1z.Ah1zHmd;
import ivf.aircraft.helictl.HelicopterCautions;
import ivf.aircraft.helictl.HelicopterInstruments;
import ivf.aircraft.helictl.HelicopterLimits;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.ah1z.Ah1zWeaponNetwork;
import ivf.forge.aircraft.frame.client.AircraftGForce;
import ivf.forge.aircraft.helictl.Helicopters;
import ivf.forge.aircraft.helictl.client.HelicopterClient;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class Ah1zHelmetDisplay {
   private static final int W = 640;
   private static final int H = 360;
   private static final int CX = 320;
   private static final int CY = 180;
   private static final int GREEN = 9240432;
   private static final int LEFT = 211;
   private static final int RIGHT = 429;
   private static final int TOP = 100;
   private static final int BOTTOM = 248;
   private static double fov = 70.0;
   private static long frames;
   private static boolean enabled = true;
   private static boolean hover = true;
   private static UUID aircraft;

   private Ah1zHelmetDisplay() {
   }

   static void register() {
      MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, Ah1zHelmetDisplay::fov);
   }

   public static void overlays(RegisterGuiOverlaysEvent event) {
      event.registerAboveAll("ah1z_helmet", (gui, g, partial, width, height) -> {
         gui.setupOverlayRenderState(true, false);
         render(g, partial);
         g.flush();
      });
   }

   private static void fov(ComputeFov event) {
      if (event.usedConfiguredFov()) {
         fov = event.getFOV();
      }
   }

   static void enabled(boolean value) {
      enabled = value;
   }

   static long frames() {
      return frames;
   }

   static boolean hover() {
      return hover;
   }

   private static double[] screen(Quat view, Vec3 direction, double focal) {
      double[] p = Ah1zHelmetSight.project(view, direction);
      return p == null ? null : new double[]{320.0 + p[0] * focal, 180.0 - p[1] * focal};
   }

   private static int bottom() {
      return hover ? 210 : 248;
   }

   private static boolean inside(double[] p) {
      return p != null && p[0] > 211.0 && p[0] < 429.0 && p[1] > 100.0 && p[1] < bottom();
   }

   private static double heading(Vec3 direction) {
      return (Math.toDegrees(Math.atan2(direction.x(), -direction.z())) + 360.0) % 360.0;
   }

   private static void render(GuiGraphics g, float partial) {
      Minecraft mc = Minecraft.getInstance();
      Ah1zEntity e = Ah1zClient.ridden();
      if (enabled
         && e != null
         && !mc.options.hideGui
         && mc.options.getCameraType().isFirstPerson()
         && Ah1zClient.inspect == null
         && !Ah1zTssClient.viewing()
         && !AircraftGForce.hidesHud(e)) {
         BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
         if (root != null) {
            HelicopterInstruments i = HelicopterClient.instruments(e);
            HelicopterLimits limits = Helicopters.spec(e).limits();
            if (!e.getUUID().equals(aircraft)) {
               aircraft = e.getUUID();
               hover = true;
            }

            if (i != null) {
               hover = Ah1zHmd.hover(hover, i.groundSpeed());
            }

            Camera camera = mc.gameRenderer.getMainCamera();
            Quaternionf q = camera.rotation();
            Quat view = new Quat(q.x(), q.y(), q.z(), q.w());
            Vec3 nose = root.rotation().rotate(Vec3.Z);
            Vec3 looking = view.rotate(Vec3.Z);
            double focal = 360.0 / (2.0 * Math.tan(Math.toRadians(Math.max(10.0, Math.min(150.0, fov))) / 2.0));
            double k = Math.min(g.guiWidth() / 640.0, g.guiHeight() / 360.0);
            double ox = (g.guiWidth() - 640.0 * k) / 2.0;
            double oy = (g.guiHeight() - 360.0 * k) / 2.0;
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(ox, oy, 0.0);
            pose.scale((float)k, (float)k, 1.0F);
            boolean clipped = false;

            try {
               frames++;
               Ah1zHelmetDisplay.Pen p = new Ah1zHelmetDisplay.Pen(g);
               heading(p, heading(looking), heading(nose));
               p.small(hover ? "HOV" : "FLT", 156.0, 86.0);
               p.small("HMSD", 462.0, 86.0);
               airData(p, i, limits.radarMax());
               if (i != null) {
                  power(p, i);
                  bank(p, i.roll());
                  cautions(p, HelicopterCautions.evaluate(i, limits), mc.level.getGameTime());
               } else {
                  p.centre("DATA", 320.0, 274.0);
               }

               Ah1zWeaponNetwork.State crew = Ah1zTssClient.state(e);
               if (crew != null) {
                  p.small("FLR " + crew.flares(), 156.0, 279.0);
               }

               g.enableScissor((int)(ox + 211.0 * k), (int)(oy + 100.0 * k), (int)(ox + 429.0 * k), (int)(oy + bottom() * k));
               clipped = true;
               horizon(p, view, looking, focal);
               double[] axis = screen(view, nose, focal);
               if (inside(axis)) {
                  datum(p, axis[0], axis[1]);
               }

               double[] path = i != null && !i.onGround() && !hover ? screen(view, root.linearVelocity(), focal) : null;
               if (inside(path)) {
                  flightPath(p, path[0], path[1]);
               }

               p.line(313.0, 180.0, 317.0, 180.0);
               p.line(323.0, 180.0, 327.0, 180.0);
               p.line(320.0, 173.0, 320.0, 177.0);
               p.line(320.0, 183.0, 320.0, 187.0);
               double az = Math.toRadians(e.assembly().turretAzimuth());
               double el = Math.toRadians(e.assembly().turretElevation());
               double[] gun = screen(view, root.rotation().rotate(new Vec3(Math.sin(az) * Math.cos(el), Math.sin(el), Math.cos(az) * Math.cos(el))), focal);
               if (inside(gun)) {
                  p.circle(gun[0], gun[1], 6.0);
               }

               Ah1zWeaponNetwork.State target = Ah1zTssClient.state(e);
               if (target != null && target.tracked() && target.point() != null) {
                  double[] cue = screen(view, target.point().subtract(root.position()), focal);
                  if (inside(cue)) {
                     p.diamond(cue[0], cue[1], 9.0);
                     p.small(target.visible() ? "CPG TGT" : "CPG COAST", cue[0] + 12.0, cue[1]);
                  }
               }

               g.disableScissor();
               clipped = false;
               if (path != null && !inside(path)) {
                  double[] cage = Ah1zHmd.edge(path[0] - 320.0, path[1] - 180.0, 99.0, 68.0);
                  flightPath(p, 320.0 + cage[0], 180.0 + cage[1]);
                  p.line(320.0 + cage[0] - 3.0, 180.0 + cage[1] + 3.0, 320.0 + cage[0] + 3.0, 180.0 + cage[1] - 3.0);
               }

               if (!inside(axis)) {
                  offAxis(p, view, nose);
               }

               if (i != null && hover) {
                  drift(p, i, heading(looking) - heading(nose));
               }

               p.centre("GUN LOS", 320.0, 279.0);
               double[] aim = Ah1zHelmetSight.turretLook(root.rotation(), mc.player.getYRot(), mc.player.getXRot());
               boolean controls = e.crewMember(1) == null || Ah1zClient.station() == 1;
               boolean limit = controls && (Math.abs(aim[0]) > 110.0 || aim[1] < -50.0 || aim[1] > 20.9);
               if (limit && mc.level.getGameTime() / 5L % 2L == 0L) {
                  p.centre("LIMIT", 320.0, 294.0);
               } else if (!controls) {
                  p.centre("CPG", 320.0, 294.0);
               }

               if (gun != null && !inside(gun)) {
                  p.small("GUN", gun[0] < 320.0 ? 212.0 : 407.0, 265.0);
               }
            } finally {
               if (clipped) {
                  g.disableScissor();
               }

               pose.popPose();
            }
         }
      }
   }

   private static void airData(Ah1zHelmetDisplay.Pen p, HelicopterInstruments i, double radarMax) {
      p.small("IAS KT", 156.0, 120.0);
      p.box(151.0, 135.0, 45.0, 18.0);
      p.centre(i == null ? "---" : Ah1zHmd.number(Math.max(0.0, Ah1zHmd.knots(i.indicatedAirspeed()))), 174.0, 140.0);
      p.small("GS " + (i == null ? "---" : Ah1zHmd.number(Ah1zHmd.knots(i.groundSpeed()))), 156.0, 164.0);
      p.small("RALT FT", 449.0, 120.0);
      p.box(444.0, 135.0, 53.0, 18.0);
      p.centre(i == null ? "---" : Ah1zHmd.radar(i.radarAltitude(), radarMax), 470.0, 140.0);
      p.small("BARO FT", 449.0, 164.0);
      p.text(i == null ? "---" : Ah1zHmd.number(Ah1zHmd.feet(i.baroAltitude())), 449.0, 177.0);
      p.small("VSI", 509.0, 120.0);
      p.line(516.0, 140.0, 516.0, 220.0);

      for (int n = -2; n <= 2; n++) {
         int y = 180 - n * 20;
         p.line(512.0, y, 516.0, y);
         if (n != 0) {
            p.small((n > 0 ? "+" : "-") + Math.abs(n), 520.0, y - 3);
         }
      }

      if (i != null) {
         double y = 180.0 - Math.max(-2000.0, Math.min(2000.0, Ah1zHmd.feetPerMinute(i.verticalSpeed()))) / 50.0;
         p.line(506.0, y - 3.0, 511.0, y);
         p.line(511.0, y, 506.0, y + 3.0);
      }

      p.small(i == null ? "---" : Ah1zHmd.climb(i.verticalSpeed()), 499.0, 232.0);
      p.small("FT/MIN", 499.0, 245.0);
   }

   private static void power(Ah1zHelmetDisplay.Pen p, HelicopterInstruments i) {
      p.small("TQ", 156.0, 197.0);

      for (int n = 0; n < Math.min(2, i.engineCount()); n++) {
         int x = 156 + n * 25;
         p.text(Ah1zHmd.number(i.torque(n)), x, 211.0);
         p.line(x, 226.0, x + 18, 226.0);
         double end = x + Math.max(0.0F, Math.min(120.0F, i.torque(n))) * 18.0F / 120.0F;
         p.line(x, 223.0, end, 223.0);
         p.line(x + 15, 221.0, x + 15, 228.0);
      }

      p.small("NR", 156.0, 238.0);
      p.text(Ah1zHmd.number(i.rotorRpm()), 177.0, 238.0);
      p.small("FUEL " + Ah1zHmd.number(i.fuel() / 0.45359237) + " LB", 432.0, 279.0);
   }

   private static void heading(Ah1zHelmetDisplay.Pen p, double head, double body) {
      for (int a = (int)Math.floor((head - 30.0) / 5.0) * 5; a <= head + 30.0; a += 5) {
         double x = 320.0 + (a - head) * 2.6;
         p.line(x, 71.0, x, a % 10 == 0 ? 77.0 : 74.0);
         if (a % 10 == 0) {
            p.centre(Integer.toString(Math.floorMod(a, 360) / 10), x, 58.0);
         }
      }

      p.line(316.0, 81.0, 320.0, 77.0);
      p.line(320.0, 77.0, 324.0, 81.0);
      p.box(305.0, 39.0, 30.0, 15.0);
      p.centre(Ah1zHmd.heading(head), 320.0, 43.0);
      double delta = Math.IEEEremainder(body - head, 360.0);
      if (Math.abs(delta) <= 30.0) {
         double x = 320.0 + delta * 2.6;
         p.line(x - 3.0, 85.0, x, 81.0);
         p.line(x, 81.0, x + 3.0, 85.0);
         p.line(x + 3.0, 85.0, x - 3.0, 85.0);
      }
   }

   private static void bank(Ah1zHelmetDisplay.Pen p, double roll) {
      for (int angle : new int[]{-60, -30, -20, -10, 0, 10, 20, 30, 60}) {
         double a = Math.toRadians(angle);
         int r = Math.abs(angle) % 30 == 0 ? 39 : 36;
         p.line(320.0 + 33.0 * Math.sin(a), 135.0 - 33.0 * Math.cos(a), 320.0 + r * Math.sin(a), 135.0 - r * Math.cos(a));
      }

      double a = Math.toRadians(Math.max(-70.0, Math.min(70.0, -roll)));
      double x = 320.0 + 29.0 * Math.sin(a);
      double y = 135.0 - 29.0 * Math.cos(a);
      p.line(x - 3.0, y + 4.0, x, y);
      p.line(x, y, x + 3.0, y + 4.0);
   }

   private static void horizon(Ah1zHelmetDisplay.Pen p, Quat view, Vec3 looking, double focal) {
      double azimuth = Math.atan2(looking.x(), looking.z());
      double centre = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, looking.y()))));
      int low = Math.max(-80, (int)Math.floor((centre - fov / 2.0 - 10.0) / 10.0) * 10);
      int high = Math.min(80, (int)Math.ceil((centre + fov / 2.0 + 10.0) / 10.0) * 10);

      for (int pitch = low; pitch <= high; pitch += 10) {
         double elevation = Math.toRadians(pitch);
         int span = pitch == 0 ? 60 : 10;
         double[] prev = null;

         for (int a = -span; a <= span; a++) {
            double az = azimuth + Math.toRadians(a);
            double[] at = screen(view, new Vec3(Math.sin(az) * Math.cos(elevation), Math.sin(elevation), Math.cos(az) * Math.cos(elevation)), focal);
            boolean gap = Math.abs(a) < 3;
            boolean dash = pitch < 0 && Math.floorMod(a, 4) >= 2;
            if (inside(at) && inside(prev) && !gap && !dash) {
               p.line(prev[0], prev[1], at[0], at[1]);
            }

            prev = at;
         }

         if (pitch != 0) {
            for (int side : new int[]{-1, 1}) {
               double az = azimuth + Math.toRadians(side * 11);
               double[] at = screen(view, new Vec3(Math.sin(az) * Math.cos(elevation), Math.sin(elevation), Math.cos(az) * Math.cos(elevation)), focal);
               if (inside(at)) {
                  String s = Integer.toString(Math.abs(pitch));
                  p.small(s, at[0] + (side < 0 ? -Ah1zHmdFont.width(s, 0.8) : 1.0), at[1] - 3.0);
               }
            }
         }
      }
   }

   private static void datum(Ah1zHelmetDisplay.Pen p, double x, double y) {
      p.line(x - 18.0, y, x - 6.0, y);
      p.line(x - 6.0, y, x - 3.0, y + 3.0);
      p.line(x - 3.0, y + 3.0, x, y);
      p.line(x, y, x + 3.0, y + 3.0);
      p.line(x + 3.0, y + 3.0, x + 6.0, y);
      p.line(x + 6.0, y, x + 18.0, y);
   }

   private static void flightPath(Ah1zHelmetDisplay.Pen p, double x, double y) {
      p.circle(x, y, 4.0);
      p.line(x - 12.0, y, x - 4.0, y);
      p.line(x + 4.0, y, x + 12.0, y);
      p.line(x, y - 4.0, x, y - 10.0);
   }

   private static void offAxis(Ah1zHelmetDisplay.Pen p, Quat view, Vec3 nose) {
      Vec3 local = view.conjugate().rotate(nose);
      double x = -local.x();
      double y = -local.y();
      if (Math.hypot(x, y) < 1.0E-6) {
         x = 1.0;
         y = 0.0;
      }

      double scale = Math.max(Math.abs(x) / 99.0, Math.abs(y) / (hover && y > 0.0 ? 24 : 64));
      x /= scale;
      y /= scale;
      double a = Math.atan2(y, x);
      double dx = 5.0 * Math.cos(a);
      double dy = 5.0 * Math.sin(a);
      p.line(320.0 + x - dx - dy * 0.7, 180.0 + y - dy + dx * 0.7, 320.0 + x, 180.0 + y);
      p.line(320.0 + x, 180.0 + y, 320.0 + x - dx + dy * 0.7, 180.0 + y - dy - dx * 0.7);
      p.small("FRL", 320.0 + x - 9.0, 180.0 + y + 8.0);
   }

   private static void drift(Ah1zHelmetDisplay.Pen p, HelicopterInstruments i, double headDelta) {
      int y = 239;
      double a = Math.toRadians(headDelta);
      double right = i.groundRight() * Math.cos(a) - i.groundForward() * Math.sin(a);
      double forward = i.groundForward() * Math.cos(a) + i.groundRight() * Math.sin(a);
      p.circle(320.0, y, 22.0);
      p.line(317.0, y, 323.0, y);
      p.line(320.0, y - 3, 320.0, y + 3);
      double[] end = Ah1zHmd.edge(Ah1zHmd.knots(right) * 2.2, -Ah1zHmd.knots(forward) * 2.2, 30.0, 25.0);
      if (i.groundSpeed() > 0.1) {
         p.line(320.0, y, 320.0 + end[0], y + end[1]);
      }

      p.diamond(320.0 + end[0], y + end[1], 2.0);
      p.small("10 KT", 348.0, y - 3);
   }

   private static void cautions(Ah1zHelmetDisplay.Pen p, int bits, long ticks) {
      String warning = null;
      if ((bits & 61440) != 0) {
         warning = "ENG FIRE";
      } else if ((bits & 1) != 0) {
         warning = "LOW ROTOR";
      } else if ((bits & 2) != 0) {
         warning = "HIGH ROTOR";
      } else if ((bits & 3840) != 0) {
         warning = "ENG OUT";
      } else if ((bits & 8) != 0) {
         warning = "TQ LIMIT";
      } else if ((bits & 16) != 0) {
         warning = "TGT LIMIT";
      } else if ((bits & 4) != 0) {
         warning = "SINK RATE";
      }

      if (warning != null && ticks / 5L % 2L == 0L) {
         p.centre(warning, 320.0, 310.0);
      }

      String caution = (bits & 262144) != 0
         ? "FUEL LOW"
         : ((bits & 65536) != 0 ? "TQ HIGH" : ((bits & 131072) != 0 ? "TGT HIGH" : ((bits & 1048576) != 0 ? "ROTOR BRK" : null)));
      if (caution != null) {
         p.centre(caution, 320.0, 324.0);
      }
   }

   private static final class Pen implements Ah1zHmdFont.Stroke {
      private final GuiGraphics g;

      Pen(GuiGraphics g) {
         this.g = g;
      }

      @Override
      public void line(double x1, double y1, double x2, double y2) {
         double dx = x2 - x1;
         double dy = y2 - y1;
         double length = Math.hypot(dx, dy);
         if (!(length < 0.01) && !(length > 1200.0) && Double.isFinite(length)) {
            double nx = -dy / length * 0.325;
            double ny = dx / length * 0.325;
            VertexConsumer vertices = this.g.bufferSource().getBuffer(RenderType.gui());
            Matrix4f matrix = this.g.pose().last().pose();
            vertices.vertex(matrix, (float)(x1 + nx), (float)(y1 + ny), 0.0F).color(140, 255, 112, 255).endVertex();
            vertices.vertex(matrix, (float)(x2 + nx), (float)(y2 + ny), 0.0F).color(140, 255, 112, 255).endVertex();
            vertices.vertex(matrix, (float)(x2 - nx), (float)(y2 - ny), 0.0F).color(140, 255, 112, 255).endVertex();
            vertices.vertex(matrix, (float)(x1 - nx), (float)(y1 - ny), 0.0F).color(140, 255, 112, 255).endVertex();
         }
      }

      void text(String s, double x, double y) {
         Ah1zHmdFont.draw(this, s, x, y, 1.0);
      }

      void small(String s, double x, double y) {
         Ah1zHmdFont.draw(this, s, x, y, 0.8);
      }

      void centre(String s, double x, double y) {
         this.text(s, x - Ah1zHmdFont.width(s, 1.0) / 2.0, y);
      }

      void box(double x, double y, double w, double h) {
         this.line(x, y, x + w, y);
         this.line(x + w, y, x + w, y + h);
         this.line(x + w, y + h, x, y + h);
         this.line(x, y + h, x, y);
      }

      void circle(double x, double y, double r) {
         for (int j = 0; j < 24; j++) {
            double a = j * Math.PI / 12.0;
            double b = (j + 1) * Math.PI / 12.0;
            this.line(x + r * Math.cos(a), y + r * Math.sin(a), x + r * Math.cos(b), y + r * Math.sin(b));
         }
      }

      void diamond(double x, double y, double r) {
         this.line(x - r, y, x, y - r);
         this.line(x, y - r, x + r, y);
         this.line(x + r, y, x, y + r);
         this.line(x, y + r, x - r, y);
      }
   }
}
