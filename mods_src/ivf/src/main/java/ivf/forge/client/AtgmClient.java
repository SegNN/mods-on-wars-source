package ivf.forge.client;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.client.sight.SightPen;
import ivf.physics.math.Vec3;
import ivf.render.projectile.ProjectilePath;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class AtgmClient {
   static final ResourceLocation GLOW_TEXTURE = new ResourceLocation("ivf", "textures/effect/atgm_glow.png");
   static final double AMPLITUDE = 1.2;
   static final double RISE = 0.35;
   static final double CLOSE = 40.0;
   static final double TAIL = 0.42;
   static final int MAX = 8;
   static final int SEGMENTS = 24;
   static final double FADE = 2.5;
   private static final double TAU = Math.PI * 2;
   private static final AtgmClient.Trace[] TRACES = new AtgmClient.Trace[8];
   private static long frame;
   private static final long FRESH = 100000000L;
   private static final long[] TRACERS;
   private static ClientLevel level;
   private static double fov;
   private static final double[] WOBBLE;
   private static final int[] SCREEN;
   private static final double[] SHIFT;
   private static final int RING = -1;
   private static final int SHADOW = -1728053248;
   private static final int DOT = -54758;
   private static float shown;
   private static long shownFor;

   private AtgmClient() {
   }

   private static double smooth(double x) {
      x = Math.max(0.0, Math.min(1.0, x));
      return x * x * (3.0 - 2.0 * x);
   }

   static double envelope(double flown, double remaining) {
      return !(flown > 0.0) ? 0.0 : 1.2 * smooth(flown / 0.35) * (0.3 + 0.7 * Math.exp(-flown / 1.4)) * smooth((remaining - 2.0) / 40.0);
   }

   static void wobble(long id, double flown, double[] out) {
      long h = id * -7046029254386353131L;
      h ^= h >>> 29;
      double p1 = (h & 65535L) / 65536.0 * (Math.PI * 2);
      double p2 = (h >>> 16 & 65535L) / 65536.0 * (Math.PI * 2);
      double p3 = (h >>> 32 & 65535L) / 65536.0 * (Math.PI * 2);
      double turn = (h >>> 48 & 1L) == 0L ? 1.0 : -1.0;
      double a = turn * (Math.PI * 2) * 1.5 * flown + p1;
      out[0] = 0.78 * Math.cos(a) + 0.3 * Math.sin(2.9530970943744053 * flown + p2);
      out[1] = 0.78 * Math.sin(a) + 0.26 * Math.cos(13.194689145077131 * flown + p3);
   }

   private static void offset(long id, double flown, double reach, double dx, double dy, double dz, double[] out3) {
      wobble(id, flown, WOBBLE);
      double h = Math.hypot(dx, dz);
      double ux;
      double uy;
      double uz;
      if (h > 0.2) {
         ux = -dz / h;
         uy = 0.0;
         uz = dx / h;
      } else {
         double l = Math.hypot(dy, dz);
         ux = 0.0;
         uy = dz / l;
         uz = -dy / l;
      }

      double vx = uy * dz - uz * dy;
      double vy = uz * dx - ux * dz;
      double vz = ux * dy - uy * dx;
      out3[0] = (ux * WOBBLE[0] + vx * WOBBLE[1]) * reach;
      out3[1] = (uy * WOBBLE[0] + vy * WOBBLE[1]) * reach;
      out3[2] = (uz * WOBBLE[0] + vz * WOBBLE[1]) * reach;
   }

   private static AtgmClient.Trace find(long id) {
      for (AtgmClient.Trace t : TRACES) {
         if (t.id == id) {
            return t;
         }
      }

      return null;
   }

   private static AtgmClient.Trace claim(long id) {
      AtgmClient.Trace t = find(id);
      if (t != null) {
         return t;
      } else {
         AtgmClient.Trace pick = null;

         for (AtgmClient.Trace c : TRACES) {
            if (c.id < 0L) {
               pick = c;
               break;
            }

            if (pick == null || pick.alive && !c.alive || pick.alive == c.alive && (c.alive ? c.id < pick.id : c.ended < pick.ended)) {
               pick = c;
            }
         }

         pick.id = id;
         pick.wire = false;
         pick.alive = true;
         pick.ended = 0L;
         pick.envelope = 0.0;
         return pick;
      }
   }

   static ProjectilePath.Pose drawn(long id, UUID vehicle, Vec3 start, ProjectilePath.Pose line, double flown, double remaining) {
      checkLevel();
      AtgmClient.Trace t = claim(id);
      Vec3 p = line.point();
      Vec3 d = line.direction();
      double reach = envelope(flown, remaining);
      offset(id, flown, reach, d.x(), d.y(), d.z(), SHIFT);
      t.vehicle = vehicle;
      t.alive = true;
      t.frame = frame;
      t.updated = System.nanoTime();
      t.envelope = reach;
      t.lx = p.x();
      t.ly = p.y();
      t.lz = p.z();
      t.x = p.x() + SHIFT[0];
      t.y = p.y() + SHIFT[1];
      t.z = p.z() + SHIFT[2];
      t.dx = d.x();
      t.dy = d.y();
      t.dz = d.z();
      if (start != null) {
         t.wire = true;
         t.sx = start.x();
         t.sy = start.y();
         t.sz = start.z();
      }

      return reach > 0.0 ? new ProjectilePath.Pose(new Vec3(t.x, t.y, t.z), d, line.visible()) : line;
   }

   static void ended(long id, Vec3 at) {
      AtgmClient.Trace t = find(id);
      if (t != null && t.alive) {
         t.alive = false;
         t.ended = System.nanoTime();
         if (at != null) {
            t.x = at.x();
            t.y = at.y();
            t.z = at.z();
            t.envelope = 0.0;
         }
      }
   }

   public static Vec3 trailShift(long id, double flown, Vec3 direction) {
      AtgmClient.Trace t = find(id);
      if (t != null && t.alive && direction != null) {
         offset(id, flown, t.envelope, direction.x(), direction.y(), direction.z(), SHIFT);
         return new Vec3(SHIFT[0], SHIFT[1], SHIFT[2]);
      } else {
         return null;
      }
   }

   private static void checkLevel() {
      ClientLevel current = Minecraft.getInstance().level;
      if (current != level) {
         level = current;

         for (AtgmClient.Trace t : TRACES) {
            t.id = -1L;
            t.alive = false;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void fov(ComputeFov event) {
      if (event.usedConfiguredFov()) {
         fov = event.getFOV();
      }
   }

   static double pixel() {
      Window window = Minecraft.getInstance().getWindow();
      return 2.0 * Math.tan(Math.toRadians(Math.max(1.0, Math.min(170.0, fov))) / 2.0) / Math.max(1, window.getHeight());
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void render(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES) {
         TRACERS[2]++;

         try {
            draw(event);
         } finally {
            frame++;
         }
      }
   }

   private static void draw(RenderLevelStageEvent event) {
      checkLevel();
      if (level != null) {
         long now = System.nanoTime();
         boolean any = false;

         for (AtgmClient.Trace t : TRACES) {
            if (t.id >= 0L) {
               if (t.alive && now - t.updated > 200000000L) {
                  t.alive = false;
                  t.ended = t.updated;
               }

               if (!t.alive && (!t.wire || !(now - t.ended < 2.5E9))) {
                  if (!t.alive) {
                     t.id = -1L;
                  }
               } else {
                  any = true;
               }
            }
         }

         if (any) {
            Minecraft mc = Minecraft.getInstance();
            net.minecraft.world.phys.Vec3 camera = event.getCamera().getPosition();
            PoseStack stack = event.getPoseStack();
            Matrix4f pose = stack.last().pose();
            Matrix3f normal = stack.last().normal();
            double pixel = pixel();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            RenderType wireType = ProjectileRenderTypes.wire();
            RenderType glowType = ProjectileRenderTypes.glow();
            VertexConsumer wire = null;

            for (AtgmClient.Trace tx : TRACES) {
               if (tx.id >= 0L && tx.wire) {
                  double fade;
                  if (tx.alive) {
                     if (now - tx.updated > 100000000L) {
                        continue;
                     }

                     fade = 0.0;
                  } else {
                     fade = (now - tx.ended) / 1.0E9 / 2.5;
                     if (fade >= 1.0) {
                        continue;
                     }
                  }

                  if (wire == null) {
                     wire = buffers.getBuffer(wireType);
                  }

                  TRACERS[1]++;
                  ribbon(wire, pose, camera.x, camera.y, camera.z, tx, fade, pixel);
               }
            }

            if (wire != null) {
               buffers.endBatch(wireType);
            }

            VertexConsumer glow = null;

            for (AtgmClient.Trace txx : TRACES) {
               if (txx.id >= 0L && txx.alive && now - txx.updated <= 100000000L) {
                  if (glow == null) {
                     glow = buffers.getBuffer(glowType);
                  }

                  TRACERS[0]++;
                  double txxx = txx.x - txx.dx * 0.42;
                  double ty = txx.y - txx.dy * 0.42;
                  double tz = txx.z - txx.dz * 0.42;
                  tracer(glow, pose, normal, txxx - camera.x, ty - camera.y, tz - camera.z, pixel, txx.id, now);
               }
            }

            if (glow != null) {
               buffers.endBatch(glowType);
            }
         }
      }
   }

   private static void ribbon(VertexConsumer buffer, Matrix4f pose, double cx, double cy, double cz, AtgmClient.Trace t, double fade, double pixel) {
      double ex = t.x - t.dx * 0.42;
      double ey = t.y - t.dy * 0.42;
      double ez = t.z - t.dz * 0.42;
      if (!t.alive) {
         ex = t.x;
         ey = t.y;
         ez = t.z;
      }

      double ax = ex - t.sx;
      double ay = ey - t.sy;
      double az = ez - t.sz;
      double length = Math.sqrt(ax * ax + ay * ay + az * az);
      if (!(length < 0.5)) {
         double sag = Math.min(0.15 + 0.006 * length, 2.5) * (1.0 + 2.5 * fade);
         int alpha = (int)(215.0 * (1.0 - fade) * (1.0 - fade));
         if (alpha >= 4) {
            double lx = 0.0;
            double ly = 0.0;
            double lz = 0.0;
            double rx = 0.0;
            double ry = 0.0;
            double rz = 0.0;

            for (int i = 0; i <= 24; i++) {
               double s = i / 24.0;
               double drop = sag * 4.0 * s * (1.0 - s);
               double x = t.sx + ax * s - cx;
               double y = t.sy + ay * s - drop - cy;
               double z = t.sz + az * s - cz;
               double gy = ay - sag * 4.0 * (1.0 - 2.0 * s);
               double sx = gy * z - az * y;
               double sy = az * x - ax * z;
               double sz = ax * y - gy * x;
               double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
               double distance = Math.sqrt(x * x + y * y + z * z);
               double half = Math.max(6.0E-4, distance * pixel * 0.55);
               if (sl < 1.0E-9) {
                  sx = 0.0;
                  sy = 1.0;
                  sz = 0.0;
                  sl = 1.0;
               }

               sx *= half / sl;
               sy *= half / sl;
               sz *= half / sl;
               if (i > 0) {
                  vertex(buffer, pose, lx, ly, lz, alpha);
                  vertex(buffer, pose, rx, ry, rz, alpha);
                  vertex(buffer, pose, x - sx, y - sy, z - sz, alpha);
                  vertex(buffer, pose, x + sx, y + sy, z + sz, alpha);
               }

               lx = x + sx;
               ly = y + sy;
               lz = z + sz;
               rx = x - sx;
               ry = y - sy;
               rz = z - sz;
            }
         }
      }
   }

   private static void vertex(VertexConsumer buffer, Matrix4f pose, double x, double y, double z, int alpha) {
      buffer.vertex(pose, (float)x, (float)y, (float)z).color(30, 30, 27, alpha).endVertex();
   }

   private static void tracer(VertexConsumer buffer, Matrix4f pose, Matrix3f normal, double x, double y, double z, double pixel, long seed, long now) {
      double distance = Math.sqrt(x * x + y * y + z * z);
      if (!(distance < 0.05)) {
         double flicker = 0.86 + 0.14 * Math.sin(now * 1.0E-9 * 37.0 + seed * 1.7);
         double halo = Math.max(0.55, distance * pixel * 7.0);
         double core = Math.max(0.16, distance * pixel * 2.4);
         boolean pack = IrisCompat.shaderPackInUse();
         if (!pack) {
            quad(buffer, pose, normal, x, y, z, distance, halo, 255, 34, 18, (int)(150.0 * flicker));
         }

         quad(buffer, pose, normal, x, y, z, distance, core, 255, 70, 46, (int)(255.0 * flicker));
         double near = pack ? Math.max(0.9, 1.0 - 0.03 / distance) : 1.0;
         quad(buffer, pose, normal, x * near, y * near, z * near, distance * near, core * 0.45, 255, 215, 190, 255);
      }
   }

   private static void quad(
      VertexConsumer buffer, Matrix4f pose, Matrix3f normal, double x, double y, double z, double distance, double r, int red, int green, int blue, int alpha
   ) {
      double fx = x / distance;
      double fy = y / distance;
      double fz = z / distance;
      double h = Math.hypot(fx, fz);
      double ux;
      double uy;
      double uz;
      if (h > 0.001) {
         ux = -fz / h;
         uy = 0.0;
         uz = fx / h;
      } else {
         ux = 1.0;
         uy = 0.0;
         uz = 0.0;
      }

      double vx = uy * fz - uz * fy;
      double vy = uz * fx - ux * fz;
      double vz = ux * fy - uy * fx;
      ux *= r;
      uy *= r;
      uz *= r;
      vx *= r;
      vy *= r;
      vz *= r;
      glowVertex(buffer, pose, normal, x - ux - vx, y - uy - vy, z - uz - vz, 0.0F, 1.0F, red, green, blue, alpha);
      glowVertex(buffer, pose, normal, x - ux + vx, y - uy + vy, z - uz + vz, 0.0F, 0.0F, red, green, blue, alpha);
      glowVertex(buffer, pose, normal, x + ux + vx, y + uy + vy, z + uz + vz, 1.0F, 0.0F, red, green, blue, alpha);
      glowVertex(buffer, pose, normal, x + ux - vx, y + uy - vy, z + uz - vz, 1.0F, 1.0F, red, green, blue, alpha);
   }

   private static void glowVertex(
      VertexConsumer buffer, Matrix4f pose, Matrix3f normal, double x, double y, double z, float u, float v, int red, int green, int blue, int alpha
   ) {
      buffer.vertex(pose, (float)x, (float)y, (float)z)
         .color(red, green, blue, alpha)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(normal, 0.0F, 1.0F, 0.0F)
         .endVertex();
   }

   public static void entityGlow(PoseStack pose, MultiBufferSource buffers, double rx, double ry, double rz, double ox, double oy, double oz, long seed) {
      pose.pushPose();
      pose.translate(-rx, -ry, -rz);
      tracer(
         buffers.getBuffer(ProjectileRenderTypes.glow()),
         pose.last().pose(),
         pose.last().normal(),
         rx + ox,
         ry + oy,
         rz + oz,
         pixel(),
         seed,
         System.nanoTime()
      );
      pose.popPose();
   }

   public static void sight(GuiGraphics g, int width, int height, UUID vehicle, int cx, int cy) {
      AtgmClient.Trace best = null;
      long now = System.nanoTime();

      for (AtgmClient.Trace t : TRACES) {
         if (t.id >= 0L && t.alive && now - t.updated < 150000000L && vehicle.equals(t.vehicle) && (best == null || t.id > best.id)) {
            best = t;
         }
      }

      if (best == null) {
         shownFor = -1L;
      } else {
         Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
         double view = GunSight.fov();
         net.minecraft.world.phys.Vec3 at = camera.getPosition();
         double focal = height / (2.0 * Math.tan(Math.toRadians(view) / 2.0));
         boolean front = GunSight.project(camera, view, width, height, best.lx, best.ly, best.lz, SCREEN);
         double distance = Math.max(
            1.0,
            Math.sqrt(
               (best.lx - at.x) * (best.lx - at.x)
                  + (best.ly - at.y) * (best.ly - at.y)
                  + (best.lz - at.z) * (best.lz - at.z)
            )
         );
         double off = front ? Math.hypot(SCREEN[0] - cx, SCREEN[1] - cy) : Math.min(width, height);
         float r = (float)Math.max(6.0, Math.min(Math.min(width, height) * 0.42, off + focal * best.envelope * 1.15 / distance + 4.0));
         if (shownFor == best.id && !(shown < 0.0F)) {
            shown = Math.max(r, shown + (r - shown) * 0.25F);
         } else {
            shownFor = best.id;
            shown = r;
         }

         TRACERS[3]++;
         g.flush();
         RenderSystem.disableCull();
         circle(g, cx + 1, cy + 1, shown, -1728053248);
         circle(g, cx, cy, shown, -1);
         g.flush();
         RenderSystem.enableCull();
         if (GunSight.project(camera, view, width, height, best.x, best.y, best.z, SCREEN)) {
            int x = SCREEN[0];
            int y = SCREEN[1];
            g.fill(x - 1, y - 1, x + 2, y + 2, -1728053248);
            g.fill(x - 1, y - 1, x + 1, y + 1, -54758);
         }
      }
   }

   static void scope(SightPen p, int width, int height, UUID vehicle, float cx, float cy) {
      AtgmClient.Trace best = null;
      long now = System.nanoTime();

      for (AtgmClient.Trace t : TRACES) {
         if (t.id >= 0L && t.alive && now - t.updated < 150000000L && vehicle.equals(t.vehicle) && (best == null || t.id > best.id)) {
            best = t;
         }
      }

      if (best == null) {
         shownFor = -1L;
      } else {
         Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
         double view = GunSight.fov();
         net.minecraft.world.phys.Vec3 at = camera.getPosition();
         double focal = height / (2.0 * Math.tan(Math.toRadians(view) / 2.0));
         float u = Math.max(1.0F, height / 720.0F);
         float least = Math.min(width, height);
         boolean front = GunSight.project(camera, view, width, height, best.lx, best.ly, best.lz, SCREEN);
         double distance = Math.max(
            1.0,
            Math.sqrt(
               (best.lx - at.x) * (best.lx - at.x)
                  + (best.ly - at.y) * (best.ly - at.y)
                  + (best.lz - at.z) * (best.lz - at.z)
            )
         );
         double off = front ? Math.hypot(SCREEN[0] - cx, SCREEN[1] - cy) : least;
         float r = (float)Math.max((double)(12.0F * u), Math.min(least * 0.42, off + focal * best.envelope * 1.15 / distance + 8.0F * u));
         if (shownFor == best.id && !(shown < 0.0F)) {
            shown = Math.max(r, shown + (r - shown) * 0.25F);
         } else {
            shownFor = best.id;
            shown = r;
         }

         TRACERS[3]++;
         p.circle(cx, cy, shown, 3.6F * u, 1879048192);
         p.circle(cx, cy, shown, 1.6F * u, -251658241);
         if (GunSight.project(camera, view, width, height, best.x, best.y, best.z, SCREEN)) {
            p.dot(SCREEN[0], SCREEN[1], 6.0F * u, 1358903840);
            p.dot(SCREEN[0], SCREEN[1], 2.6F * u, -46544);
         }
      }
   }

   private static void circle(GuiGraphics g, float cx, float cy, float r, int color) {
      VertexConsumer buffer = g.bufferSource().getBuffer(RenderType.gui());
      Matrix4f m = g.pose().last().pose();
      int n = Math.max(32, Math.min(160, (int)(r / 1.5F)));
      float r0 = r - 0.5F;
      float r1 = r + 0.5F;
      int a = color >>> 24;
      int red = color >> 16 & 0xFF;
      int green = color >> 8 & 0xFF;
      int blue = color & 0xFF;

      for (int i = 0; i < n; i++) {
         double t0 = i * (Math.PI * 2) / n;
         double t1 = (i + 1) * (Math.PI * 2) / n;
         float c0 = (float)Math.cos(t0);
         float s0 = (float)Math.sin(t0);
         float c1 = (float)Math.cos(t1);
         float s1 = (float)Math.sin(t1);
         buffer.vertex(m, cx + c0 * r0, cy + s0 * r0, 0.0F).color(red, green, blue, a).endVertex();
         buffer.vertex(m, cx + c0 * r1, cy + s0 * r1, 0.0F).color(red, green, blue, a).endVertex();
         buffer.vertex(m, cx + c1 * r1, cy + s1 * r1, 0.0F).color(red, green, blue, a).endVertex();
         buffer.vertex(m, cx + c1 * r0, cy + s1 * r0, 0.0F).color(red, green, blue, a).endVertex();
      }
   }

   static int flying() {
      int n = 0;

      for (AtgmClient.Trace t : TRACES) {
         if (t.id >= 0L && t.alive && frame - t.frame <= 2L) {
            n++;
         }
      }

      return n;
   }

   static double flown() {
      AtgmClient.Trace best = null;

      for (AtgmClient.Trace t : TRACES) {
         if (t.id >= 0L && t.alive && t.wire && (best == null || t.id > best.id)) {
            best = t;
         }
      }

      return best == null
         ? -1.0
         : Math.sqrt((best.x - best.sx) * (best.x - best.sx) + (best.y - best.sy) * (best.y - best.sy) + (best.z - best.sz) * (best.z - best.sz));
   }

   static String diagnostics() {
      int alive = 0;
      int wires = 0;
      long now = System.nanoTime();
      StringBuilder detail = new StringBuilder();

      for (AtgmClient.Trace t : TRACES) {
         if (t.id >= 0L) {
            if (t.alive) {
               alive++;
               detail.append(
                  String.format(
                     Locale.ROOT,
                     " [#%d reach %.2f m, off its line %.2f m, wire %s from %.1f %.1f %.1f to %.1f %.1f %.1f]",
                     t.id,
                     t.envelope,
                     Math.sqrt((t.x - t.lx) * (t.x - t.lx) + (t.y - t.ly) * (t.y - t.ly) + (t.z - t.lz) * (t.z - t.lz)),
                     t.wire,
                     t.sx,
                     t.sy,
                     t.sz,
                     t.x,
                     t.y,
                     t.z
                  )
               );
            }

            if (t.wire && (t.alive || now - t.ended < 2.5E9)) {
               wires++;
            }
         }
      }

      return "atgm alive "
         + alive
         + ", wires "
         + wires
         + detail
         + " (drawn: tracers "
         + TRACERS[0]
         + ", wires "
         + TRACERS[1]
         + ", passes "
         + TRACERS[2]
         + ", rings "
         + TRACERS[3]
         + ")";
   }

   static {
      for (int i = 0; i < 8; i++) {
         TRACES[i] = new AtgmClient.Trace();
      }

      TRACERS = new long[4];
      fov = 70.0;
      WOBBLE = new double[2];
      SCREEN = new int[2];
      SHIFT = new double[3];
      shown = -1.0F;
      shownFor = -1L;
   }

   private static final class Trace {
      long id = -1L;
      UUID vehicle;
      boolean wire;
      boolean alive;
      double sx;
      double sy;
      double sz;
      double x;
      double y;
      double z;
      double lx;
      double ly;
      double lz;
      double dx;
      double dy;
      double dz = 1.0;
      double envelope;
      long frame;
      long updated;
      long ended;
   }
}
