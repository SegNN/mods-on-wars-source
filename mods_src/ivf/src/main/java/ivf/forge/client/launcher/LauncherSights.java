package ivf.forge.client.launcher;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.client.AtgmClient;
import ivf.forge.client.AtgmScope;
import ivf.forge.client.DashboardStyle;
import ivf.forge.client.GunScope;
import ivf.forge.client.sight.GuiSightPen;
import ivf.forge.client.sight.SightArt;
import ivf.forge.launcher.LauncherRegistry;
import ivf.forge.launcher.LauncherSpec;
import ivf.forge.launcher.RocketEntity;
import ivf.forge.launcher.TowedGunEntity;
import ivf.forge.launcher.Zu23Entity;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class LauncherSights {
   private static final int AMBER = -20416;
   private static final int HOUSING = -233828336;
   private static float fade = 1.0F;
   private static final SightArt.Scene SCENE = new SightArt.Scene();
   private static final int[] NONE = new int[0];
   private static final Map<LauncherSpec, double[]> DROPS = new EnumMap<>(LauncherSpec.class);
   private static final Map<LauncherSpec, int[]> METRES = new EnumMap<>(LauncherSpec.class);
   private static int tableCharge = -1;
   private static float tablePitch = Float.NaN;
   private static double tableRange;

   private LauncherSights() {
   }

   private static int alpha(int color, float a) {
      return (int)((color >>> 24) * Math.max(0.0F, Math.min(1.0F, a))) << 24 | color & 16777215;
   }

   private static void ring(GuiGraphics g, int cx, int cy, int r, int color) {
      int n = Math.max(48, r * 7);

      for (int i = 0; i < n; i++) {
         double t = i * Math.PI * 2.0 / n;
         int x = cx + (int)Math.round(Math.cos(t) * r);
         int y = cy + (int)Math.round(Math.sin(t) * r);
         g.fill(x, y, x + 1, y + 1, color);
      }
   }

   static String clean(String text) {
      return text.replace('«', '"').replace('»', '"').replace("·", "-").replace("—", "-").replace("–", "-").replace('×', 'x').replace("°", "");
   }

   private static void label(GuiGraphics g, String text, int x, int y, int color) {
      DashboardStyle.text(g, DashboardStyle.literal(clean(text)), x, y, color, 1);
   }

   private static int textWidth(String text) {
      return Minecraft.getInstance().font.width(DashboardStyle.literal(clean(text)));
   }

   static void plate(GuiGraphics g, int cx, int y, String title, String state, int stateColor, double bar, int barColor) {
      title = clean(title);
      state = clean(state);
      int width = Math.max(textWidth(title), textWidth(state)) + 16;
      width = Math.max(width, 110);
      int height = bar >= 0.0 ? 34 : 28;
      int x = cx - width / 2;
      DashboardStyle.plate(g, x, y, width, height, 2, true);
      DashboardStyle.inBox(g, DashboardStyle.literal(title), x, y + 3, width, 10, -7368817, 1, true);
      DashboardStyle.inBox(g, DashboardStyle.literal(state), x, y + 14, width, 10, stateColor, 1, true);
      if (bar >= 0.0) {
         int bx = x + 8;
         int bw = width - 16;
         int filled = (int)Math.round(bw * Math.max(0.0, Math.min(1.0, bar)));
         g.fill(bx, y + height - 6, bx + bw, y + height - 4, DashboardStyle.a(-14013910));
         g.fill(bx, y + height - 6, bx + filled, y + height - 4, DashboardStyle.a(barColor));
      }
   }

   private static double pixelsPerRadian(int h, double zoom) {
      double fov = Math.toRadians(((Integer)Minecraft.getInstance().options.fov().get()).intValue() * zoom);
      return h / (2.0 * Math.tan(fov / 2.0));
   }

   static double ppr(int heightPx) {
      return heightPx / (2.0 * Math.tan(Math.toRadians(LauncherClient.worldFov) / 2.0));
   }

   private static int col(int argb) {
      return alpha(argb, fade);
   }

   private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, int argb) {
      vc.vertex(m, x, y, 0.0F).color(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24).endVertex();
   }

   private static void quad(GuiGraphics g, float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int c0, int c1, int c2, int c3) {
      VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
      Matrix4f m = g.pose().last().pose();
      vertex(vc, m, x0, y0, col(c0));
      vertex(vc, m, x1, y1, col(c1));
      vertex(vc, m, x2, y2, col(c2));
      vertex(vc, m, x3, y3, col(c3));
   }

   private static void rect(GuiGraphics g, float x0, float y0, float x1, float y1, int color) {
      quad(g, x0, y0, x0, y1, x1, y1, x1, y0, color, color, color, color);
   }

   private static void seg(GuiGraphics g, float x0, float y0, float x1, float y1, float width, int color) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float len = Mth.sqrt(dx * dx + dy * dy);
      if (!(len < 1.0E-4F)) {
         float nx = -dy / len * width / 2.0F;
         float ny = dx / len * width / 2.0F;
         quad(g, x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1 - nx, y1 - ny, x0 - nx, y0 - ny, color, color, color, color);
      }
   }

   private static void annulus(GuiGraphics g, float cx, float cy, float r0, float r1, int c0, int c1) {
      int n = Mth.clamp((int)(r1 / 3.0F), 64, 256);

      for (int i = 0; i < n; i++) {
         double a0 = i * Math.PI * 2.0 / n;
         double a1 = (i + 1) * Math.PI * 2.0 / n;
         float cs0 = (float)Math.cos(a0);
         float sn0 = (float)Math.sin(a0);
         float cs1 = (float)Math.cos(a1);
         float sn1 = (float)Math.sin(a1);
         quad(g, cx + cs0 * r0, cy + sn0 * r0, cx + cs0 * r1, cy + sn0 * r1, cx + cs1 * r1, cy + sn1 * r1, cx + cs1 * r0, cy + sn1 * r0, c0, c1, c1, c0);
      }
   }

   private static void circle(GuiGraphics g, float cx, float cy, float r, float width, int color) {
      annulus(g, cx, cy, r - width / 2.0F, r + width / 2.0F, color, color);
   }

   private static void dotted(GuiGraphics g, float cx, float cy, float r, float width, int dots, int color) {
      for (int i = 0; i < dots; i++) {
         double t0 = i * Math.PI * 2.0 / dots;
         double t1 = t0 + Math.PI / dots;
         seg(g, cx + (float)Math.cos(t0) * r, cy + (float)Math.sin(t0) * r, cx + (float)Math.cos(t1) * r, cy + (float)Math.sin(t1) * r, width, color);
      }
   }

   private static void outside(GuiGraphics g, float cx, float cy, float r, float soft, int w, int h, int color) {
      float far = (float)Math.hypot(w, h);
      annulus(g, cx, cy, r - 1.5F, far, color, color);
      if (soft > 0.0F) {
         annulus(g, cx, cy, r - soft, r, color & 16777215, color);
      }
   }

   private static void frame(GuiGraphics g, float x0, float y0, float x1, float y1, float t, int color) {
      rect(g, x0, y0, x1, y0 + t, color);
      rect(g, x0, y1 - t, x1, y1, color);
      rect(g, x0, y0 + t, x0 + t, y1 - t, color);
      rect(g, x1 - t, y0 + t, x1, y1 - t, color);
   }

   private static void text(GuiGraphics g, String s, float x, float y, float size, int color) {
      Font font = Minecraft.getInstance().font;
      g.pose().pushPose();
      g.pose().translate(x, y, 0.0F);
      float k = size / 8.0F;
      g.pose().scale(k, k, 1.0F);
      g.drawString(font, DashboardStyle.literal(clean(s)), 0, 0, col(color), false);
      g.pose().popPose();
   }

   private static float textW(String s, float size) {
      return Minecraft.getInstance().font.width(DashboardStyle.literal(clean(s))) * size / 8.0F;
   }

   private static double[] project(Vec3 point, double cx, double cy, double ppr) {
      Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
      Vec3 d = point.subtract(camera.getPosition());
      Vector3f look = camera.getLookVector();
      Vector3f up = camera.getUpVector();
      Vector3f left = camera.getLeftVector();
      double z = d.x * look.x() + d.y * look.y() + d.z * look.z();
      if (z <= 0.1) {
         return null;
      } else {
         double x = d.x * left.x() + d.y * left.y() + d.z * left.z();
         double y = d.x * up.x() + d.y * up.y() + d.z * up.z();
         return new double[]{cx - x / z * ppr, cy - y / z * ppr, ppr / z};
      }
   }

   private static void gates(GuiGraphics g, float x, float y, float half, float arm, float lw, int color) {
      for (int sx = -1; sx <= 1; sx += 2) {
         for (int sy = -1; sy <= 1; sy += 2) {
            float ex = x + sx * half;
            float ey = y + sy * half;
            seg(g, ex, ey, ex - sx * arm, ey, lw, color);
            seg(g, ex, ey, ex, ey - sy * arm, lw, color);
         }
      }
   }

   static void flash(GuiGraphics g, int w, int h, float f) {
      g.fill(0, 0, w, h, alpha(-1056971088, f * 0.7F));
   }

   static void draw(GuiGraphics g, LauncherSpec spec, Entity target, double lock, boolean locked, int w, int h, float a, float time, int mode) {
      Window window = Minecraft.getInstance().getWindow();
      int W = window.getWidth();
      int H = window.getHeight();
      float scale = (float)window.getGuiScale();
      double ppr = ppr(H);
      float cx = W / 2.0F;
      float cy = H / 2.0F;
      fade = a;
      g.flush();
      if (spec.sight() == LauncherSpec.Sight.PGO && a > 0.85F) {
         GuiSightPen p = GuiSightPen.begin(g);

         try {
            SightArt.draw(p, spec == LauncherSpec.MK153 ? SightArt.Look.SMAW : SightArt.Look.PGO, optic(spec, W, H));
         } finally {
            p.end();
         }
      } else if (spec.sight() == LauncherSpec.Sight.STINGER || spec.sight() == LauncherSpec.Sight.IGLA) {
         RenderSystem.disableCull();
         g.pose().pushPose();
         g.pose().scale(1.0F / scale, 1.0F / scale, 1.0F);

         try {
            sam(g, spec, target, locked, W, H, cx, cy, ppr, time);
            g.flush();
         } finally {
            g.pose().popPose();
            RenderSystem.enableCull();
         }
      }

      fade = 1.0F;
   }

   static SightArt.Scene scene(int W, int H) {
      Minecraft mc = Minecraft.getInstance();
      SCENE.w = W;
      SCENE.h = H;
      SCENE.ppr = ppr(H);
      SCENE.mil = 0.0010471975511965976;
      SCENE.tint = 0;
      SCENE.range = -2;
      SCENE.power = 0.0;
      SCENE.load = "";
      SCENE.speed = 0.0;
      SCENE.gunX = SCENE.gunY = Float.NaN;
      double day = mc.level == null ? 1.0 : mc.level.getSkyDarken(mc.getFrameTime());
      SCENE.night = (float)Mth.clamp((0.72 - day) / 0.3, 0.0, 1.0);
      SCENE.metres = NONE;
      SCENE.time = System.nanoTime() / 1.0E9;
      return SCENE;
   }

   private static SightArt.Scene optic(LauncherSpec spec, int W, int H) {
      SightArt.Scene s = scene(W, H);
      s.metres = METRES.computeIfAbsent(
         spec, k -> IntStream.rangeClosed(1, k.sightRange() / 100).map(n -> n * 100).filter(m -> !Double.isNaN(RocketEntity.dropAt(k, m))).toArray()
      );
      s.drops = DROPS.computeIfAbsent(spec, k -> Arrays.stream(METRES.get(k)).mapToDouble(m -> RocketEntity.dropAt(k, m)).toArray());
      s.chosen = LauncherClient.pgoRange;
      return s;
   }

   private static int sam(GuiGraphics g, LauncherSpec spec, Entity target, boolean locked, int W, int H, float cx, float cy, double ppr, float time) {
      float lw = Math.max(1.0F, H / 720.0F);
      int ink = -535555052;
      int sand = -1595354464;
      float ring = H * 0.058F;
      circle(g, cx, cy, ring, lw * 3.2F, ink);
      seg(g, cx, cy - ring, cx, cy - ring * 0.45F, lw * 2.6F, ink);
      annulus(g, cx, cy, 0.0F, lw * 2.2F, ink, ink);
      float seek = (float)(Math.toRadians(spec.seekerDegrees()) * ppr);
      dotted(g, cx, cy, seek, lw * 1.6F, 48, sand);
      boolean blink = (int)(time / 3.0F) % 2 == 0;
      if (LauncherClient.flareBlink > 0 && blink) {
         dotted(g, cx, cy, seek, lw * 2.2F, 48, -788571576);
      }

      if (target != null) {
         AABB box = target.getBoundingBox();
         double[] p = project(box.getCenter(), cx, cy, ppr);
         if (p != null) {
            float half = (float)Math.max((double)(H * 0.022F), Math.min((double)(H * 0.12F), Math.max(box.getXsize(), box.getYsize()) * p[2] * 0.65));
            int gc = locked ? -7353494 : -1003456;
            if (locked || blink) {
               gates(g, (float)p[0], (float)p[1], half, half * 0.45F, lw * 2.0F, gc);
            }

            Minecraft mc = Minecraft.getInstance();
            double d = mc.player.distanceTo(target);
            double tgo = d / (spec.speed / 20.0);
            Vec3 lead = box.getCenter().add(target.getDeltaMovement().scale(Math.min(tgo, 40.0)));
            double[] q = project(lead, cx, cy, ppr);
            if (q != null && Math.hypot(q[0] - p[0], q[1] - p[1]) > H * 0.01F) {
               annulus(g, (float)q[0], (float)q[1], 0.0F, H * 0.007F, -521106896, -521106896);
               circle(g, (float)q[0], (float)q[1], H * 0.011F, lw, -1057977808);
            }
         }
      }

      return -1;
   }

   static void zap23(GuiGraphics g, Zu23Entity gun, int w, int h) {
      zap23(g, gun, w, h, true);
   }

   public static void filmZap23(GuiGraphics g, Zu23Entity gun, int w, int h) {
      zap23(g, gun, w, h, false);
   }

   private static void zap23(GuiGraphics g, Zu23Entity gun, int w, int h, boolean plate) {
      Minecraft mc = Minecraft.getInstance();
      if (plate && GunScope.ENABLED) {
         int ammo = gun.ammo();
         boolean loading = gun.reloadTicks() > 0;
         GunScope.towed(
            g,
            -2,
            String.format(Locale.ROOT, "%+.0f", gun.pitch()),
            null,
            null,
            new SightArt.Load(
               "23 ММ",
               "ЗУ-23-2 · БЗТ/ОФЗТ",
               loading
                  ? String.format("Заряжание %.1f с", gun.reloadTicks() / 20.0)
                  : (ammo == 0 ? "Пусто, R — короб" : "Лев " + (ammo + 1) / 2 + " · Прав " + ammo / 2),
               loading ? 1 : (ammo == 0 ? 2 : 0),
               String.valueOf(ammo),
               String.valueOf(100),
               0.0F,
               0,
               SightArt.Round.HE
            )
         );
      } else {
         int cx = w / 2;
         int cy = h / 2;
         double ppr = pixelsPerRadian(h, 1.0);
         double flight = 1.1111111111111112;
         int c = -654335936;
         int faint = 1895800896;
         int rLast = 0;

         for (int speed : new int[]{50, 100, 200}) {
            int r = (int)Math.round(Math.atan2(speed * flight, 1000.0) * ppr);
            if (r > h / 2 - 16) {
               break;
            }

            ring(g, cx, cy, r, c);
            label(g, String.valueOf(speed), cx + (int)(r * 0.71) + 2, cy - (int)(r * 0.71) - 8, -1056989120);
            rLast = r;
         }

         if (rLast > 0) {
            g.fill(cx - rLast, cy, cx - 4, cy + 1, faint);
            g.fill(cx + 5, cy, cx + rLast + 1, cy + 1, faint);
         }

         g.fill(cx - 1, cy - 1, cx + 2, cy + 2, c);
         int sx = cx + Math.max(rLast, 60) + 30;
         int top = cy - 50;
         int bottom = cy + 50;
         DashboardStyle.plate(g, sx - 4, top - 6, 30, bottom - top + 12, 2, true);

         for (int deg = -5; deg <= 85; deg += 15) {
            int y = bottom - (int)Math.round((deg + 5) / 90.0 * (bottom - top));
            g.fill(sx, y, sx + (deg % 30 == 25 ? 6 : 3), y + 1, -7368817);
         }

         int my = bottom - (int)Math.round((gun.pitch() + 5.0F) / 90.0 * (bottom - top));
         g.fill(sx, my, sx + 8, my + 1, -1007600);
         label(g, String.format("%+.0f", gun.pitch()), sx + 9, my - 4, -1007600);
         if (plate) {
            int ammo = gun.ammo();
            int leftBox = (ammo + 1) / 2;
            int rightBox = ammo / 2;
            String state = gun.reloadTicks() > 0
               ? String.format("Заряжание %.1f с", gun.reloadTicks() / 20.0)
               : (ammo == 0 ? "Нет выстрелов — R (короб 23 мм)" : "Лев " + leftBox + " · Прав " + rightBox);
            plate(
               g,
               cx,
               h - 112,
               "ЗУ-23-2 - ЗАП-23",
               state,
               ammo == 0 ? -37024 : (gun.reloadTicks() > 0 ? -1007600 : -1776412),
               ammo / 100.0,
               ammo < 20 ? -37024 : -8529089
            );
         }
      }
   }

   static void towed(GuiGraphics g, TowedGunEntity gun, int w, int h) {
      if (gun.kind() == TowedGunEntity.Kind.TOW) {
         tow(g, gun, w, h);
      } else {
         mortar(g, gun, w, h);
      }
   }

   private static void tow(GuiGraphics g, TowedGunEntity gun, int w, int h) {
      if (GunScope.ENABLED) {
         Window window = Minecraft.getInstance().getWindow();
         int W = window.getWidth();
         int H = window.getHeight();
         int left = gun.reloadTicks();
         double[] at = project(gun.sightPoint().add(gun.bore().scale(1000.0)), W / 2.0, H / 2.0, ppr(H));
         GunScope.towed(
            g,
            -2,
            "",
            at == null ? null : new int[]{(int)Math.round(at[0]), (int)Math.round(at[1])},
            gun.getUUID(),
            new SightArt.Load(
               "TOW",
               "M220 · BGM-71",
               left > 0 ? String.format("Заряжание %.1f с", left / 20.0) : (gun.ammo() == 0 ? "Пусто, R — ракета" : "Держите метку на цели"),
               left > 0 ? 1 : (gun.ammo() == 0 ? 2 : 0),
               String.valueOf(gun.ammo()),
               null,
               left > 0 ? 1.0F - left / 200.0F : 0.0F,
               -1,
               SightArt.Round.MISSILE
            )
         );
      } else {
         int cx = w / 2;
         int cy = h / 2;
         int arm = Math.min(w, h) / 3;
         int c = -804253680;
         int shade = 1358954495;
         if (AtgmScope.ENABLED) {
            AtgmScope.draw(g, w, h);
         } else {
            g.fill(cx - arm, cy + 1, cx - 6, cy + 2, shade);
            g.fill(cx + 6, cy + 1, cx + arm, cy + 2, shade);
            g.fill(cx - arm, cy, cx - 6, cy + 1, c);
            g.fill(cx + 6, cy, cx + arm, cy + 1, c);
            g.fill(cx, cy + 6, cx + 1, cy + arm, c);
            g.fill(cx, cy - arm / 3, cx + 1, cy - 6, c);
         }

         double[] p = project(gun.sightPoint().add(gun.bore().scale(1000.0)), cx, cy, ppr(h));
         int ax = p == null ? cx : (int)Math.round(p[0]);
         int ay = p == null ? cy : (int)Math.round(p[1]);
         g.fill(ax - 4, ay, ax - 1, ay + 1, -1007600);
         g.fill(ax + 2, ay, ax + 5, ay + 1, -1007600);
         g.fill(ax, ay - 4, ax + 1, ay - 1, -1007600);
         g.fill(ax, ay + 2, ax + 1, ay + 5, -1007600);
         AtgmClient.sight(g, w, h, gun.getUUID(), ax, ay);
         int ammo = gun.ammo();
         int reload = gun.reloadTicks();
         String state = reload > 0
            ? String.format("Заряжание %.1f с", reload / 20.0)
            : (ammo == 0 ? "Нет ракеты - R (ракета TOW)" : "Ракета готова - ЛКМ пуск, держите метку на цели");
         plate(g, cx, h - 112, "BGM-71 TOW - M220 - ПКМ оптика x8", state, ammo == 0 ? -37024 : (reload > 0 ? -1007600 : -1776412), -1.0, 0);
      }
   }

   private static void mortar(GuiGraphics g, TowedGunEntity gun, int w, int h) {
      TowedGunEntity.Kind kind = gun.kind();
      int cx = w / 2;
      int cy = h / 2;
      int faint = -1862295488;
      if (GunScope.ENABLED) {
         if (gun.charge() != tableCharge || gun.pitch() != tablePitch) {
            tableCharge = gun.charge();
            tablePitch = gun.pitch();
            tableRange = gun.tableRange();
         }

         int mils = Math.round(Mth.positiveModulo(gun.turretYaw() + 180.0F, 360.0F) / 360.0F * 6000.0F) % 6000;
         int bombs = bombs(gun);
         boolean light = kind == TowedGunEntity.Kind.MORTAR_82;
         GunScope.towed(
            g,
            (int)Math.round(tableRange),
            String.format(Locale.ROOT, "%.1f", gun.pitch()),
            null,
            null,
            new SightArt.Load(
               light ? "82 ММ" : "120 ММ",
               (light ? "2Б14" : "2Б11") + " · заряд " + gun.charge() + " (R)",
               String.format(Locale.ROOT, "Угломер %02d-%02d", mils / 100, mils % 100),
               bombs == 0 ? 2 : 0,
               String.valueOf(bombs),
               null,
               0.0F,
               0,
               SightArt.Round.BOMB
            )
         );
      } else {
         g.fill(cx - 40, cy, cx - 6, cy + 1, faint);
         g.fill(cx + 7, cy, cx + 41, cy + 1, faint);
         g.fill(cx - 1, cy - 1, cx + 2, cy + 2, -1007600);
         int sx = cx + 70;
         int top = cy - 50;
         int bottom = cy + 50;
         float span = kind.maxPitch - kind.minPitch;
         DashboardStyle.plate(g, sx - 4, top - 6, 34, bottom - top + 12, 2, true);

         for (int deg = (int)kind.minPitch; deg <= kind.maxPitch; deg += 5) {
            int y = bottom - Math.round((deg - kind.minPitch) / span * (bottom - top));
            g.fill(sx, y, sx + (deg % 10 == 5 ? 3 : 6), y + 1, -7368817);
         }

         int my = bottom - Math.round((gun.pitch() - kind.minPitch) / span * (bottom - top));
         g.fill(sx, my, sx + 8, my + 1, -1007600);
         label(g, String.format(Locale.ROOT, "%.1f", gun.pitch()), sx + 9, my - 4, -1007600);
         if (gun.charge() != tableCharge || gun.pitch() != tablePitch) {
            tableCharge = gun.charge();
            tablePitch = gun.pitch();
            tableRange = gun.tableRange();
         }

         double bearing = Mth.positiveModulo(gun.turretYaw() + 180.0F, 360.0F);
         int mils = (int)Math.round(bearing / 360.0 * 6000.0) % 6000;
         int bombs = bombs(gun);
         String title = String.format(
            Locale.ROOT,
            "%s - угломер %02d-%02d - заряд %d (R)",
            kind == TowedGunEntity.Kind.MORTAR_82 ? "2Б14 82 мм" : "2Б11 120 мм",
            mils / 100,
            mils % 100,
            gun.charge()
         );
         String state = String.format(Locale.ROOT, "Дальность по таблице %.0f м - мин %d - ЛКМ выстрел", tableRange, bombs);
         plate(g, cx, h - 112, title, state, bombs == 0 ? -37024 : -1776412, -1.0, 0);
      }
   }

   private static int bombs(TowedGunEntity gun) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player == null) {
         return 0;
      } else {
         Item bomb = gun.kind() == TowedGunEntity.Kind.MORTAR_82 ? (Item)LauncherRegistry.MORTAR_82_BOMB.get() : (Item)LauncherRegistry.MORTAR_120_BOMB.get();
         Item crate = (Item)LauncherRegistry.MORTAR_82_CRATE.get();
         int n = 0;
         Inventory inv = player.getInventory();

         for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(bomb)) {
               n += s.getCount();
            } else if (gun.kind() == TowedGunEntity.Kind.MORTAR_82 && s.is(crate)) {
               n += s.getMaxDamage() - s.getDamageValue();
            }
         }

         return n;
      }
   }
}
