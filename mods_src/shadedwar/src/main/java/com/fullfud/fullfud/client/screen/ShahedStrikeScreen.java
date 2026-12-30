package com.fullfud.fullfud.client.screen;

import com.fullfud.fullfud.client.ExploredMapPainter;
import com.fullfud.fullfud.client.ExploredTerrain;
import com.fullfud.fullfud.core.ModLog;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.ShahedStrikePacket;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ShahedStrikeScreen extends Screen {
   private static final int WIDE = 1344;
   private static final int WIDE_SPAN = 21504;
   private static final int DETAIL = 1024;
   private static final int DETAIL_SPAN = 2048;
   private static final double DETAIL_SCALE = 0.06;
   private static final double ZOOM_STEP = 1.35;
   private static final int TOP = 16;
   private static final int SIDE = 116;
   private static final int PANEL_H = 106;
   private static final int FOG = -15723496;
   private static final int BLOCK = -401204448;
   private static final int BLOCK_LIGHT = 956301311;
   private static final int BLOCK_SHADE = 1879048192;
   private static final int EDGE = -16777216;
   private static final int TEXT = -1512209;
   private static final int LABEL = -7695204;
   private static final int FAINT = -10919318;
   private static final int AMBER = -19938;
   private static final int GREEN = -12594066;
   private static final int RED = -1030342;
   private static final int OFF = -8682356;
   private static final int RANGE_COLOUR = -2130706433;
   private static final String[] ICON_BACK = new String[]{"..#....", ".##....", "#######", ".##....", "..#...."};
   private static final String[] ICON_CENTRE = new String[]{"...#...", "...#...", "..###..", "###.###", "..###..", "...#...", "...#..."};
   private static final String[] ICON_PLUS = new String[]{"..#..", "..#..", "#####", "..#..", "..#.."};
   private static final String[] ICON_MINUS = new String[]{"#####"};
   private static final String[] ICON_ROCKET = new String[]{"...#...", "..###..", "..###..", "..###..", ".#####.", "#.###.#", "...#...", "..#.#.."};
   private static final String[] ICON_SHAHED = new String[]{
      "....#....", "....#....", "...###...", "...###...", "..#####..", ".#######.", "#########", "##.###.##", "....#...."
   };
   private static final String[] ICON_TARGET = new String[]{
      "###...###", "#.......#", "#.......#", "....#....", "...###...", "....#....", "#.......#", "#.......#", "###...###"
   };
   private static final String[] ICON_PAD = new String[]{"#####", "#...#", "#.#.#", "#...#", "#####"};
   private static final double LAUNCH_RUN = 65.0;
   private static final double PROP_CRUISE = 45.0;
   private static final double JET_CRUISE = 110.0;
   private static final double ROUTE_BANK = Math.toRadians(40.0);
   private static final double DIVE_ANGLE = Math.toRadians(40.0);
   private static final double PUSH_OVER_SECONDS = 1.5;
   private static final double MAX_SCALE = 6.0;
   private static final int CRUISE_STEP = 10;
   private static final int HOLD_TICKS = 20;
   private final UUID droneId;
   private final Vec3 drone;
   private final boolean jet;
   private final double flightScale;
   private final float yaw;
   private final int originX;
   private final int originZ;
   private DynamicTexture texture;
   private ExploredMapPainter painter;
   private ResourceLocation location;
   private DynamicTexture detail;
   private ExploredMapPainter detailPainter;
   private ResourceLocation detailLocation;
   private int detailX;
   private int detailZ;
   private int composedRevision = Integer.MIN_VALUE;
   private int composeCooldown;
   private Future<ShahedStrikeScreen.Painting> painting;
   private static final ExecutorService PAINTER = Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "ShadedWar strike map painter");
      thread.setDaemon(true);
      thread.setPriority(1);
      return thread;
   });
   private double viewX;
   private double viewZ;
   private double scale;
   private double fitScale;
   private boolean dragging;
   private double dragDistance;
   private final List<Vec3> points = new ArrayList<>();
   private int draggedPoint = -1;
   private int cruise = 80;
   private boolean holding;
   private int held;
   private final List<ShahedStrikeScreen.Hotspot> hotspots = new ArrayList<>();
   private List<double[]> route = List.of();
   private int diveIndex = -1;
   private double routeLength;
   private List<Vec3> routedPoints = List.of();
   private int routedCruise = -1;

   public static void open(UUID droneId, double x, double y, double z, float yaw, boolean jet, double flightScale) {
      Minecraft.getInstance().setScreen(new ShahedStrikeScreen(droneId, new Vec3(x, y, z), yaw, jet, flightScale));
   }

   public ShahedStrikeScreen(UUID droneId, Vec3 drone, float yaw, boolean jet, double flightScale) {
      super(Component.translatable("screen.fullfud.strike.title"));
      this.droneId = droneId;
      this.drone = drone;
      this.jet = jet;
      this.flightScale = flightScale;
      this.yaw = yaw;
      this.originX = (Mth.floor(drone.x) >> 4 << 4) - 10752;
      this.originZ = (Mth.floor(drone.z) >> 4 << 4) - 10752;
      this.viewX = drone.x;
      this.viewZ = drone.z;
   }

   protected void init() {
      this.fitScale = Math.min(this.width, this.height - 16) / 21500.0;
      if (this.scale <= 0.0) {
         this.scale = this.fitScale;
      }
   }

   private double centreX() {
      return this.width / 2.0;
   }

   private double centreY() {
      return 16.0 + (this.height - 16) / 2.0;
   }

   private double toScreenX(double worldX) {
      return this.centreX() + (worldX - this.viewX) * this.scale;
   }

   private double toScreenY(double worldZ) {
      return this.centreY() + (worldZ - this.viewZ) * this.scale;
   }

   private double toWorldX(double screenX) {
      return this.viewX + (screenX - this.centreX()) / this.scale;
   }

   private double toWorldZ(double screenY) {
      return this.viewZ + (screenY - this.centreY()) / this.scale;
   }

   private boolean overMap(double x, double y) {
      return y >= 16.0 && x >= 0.0 && x < this.width && y < this.height;
   }

   private Vec3 target() {
      return this.points.isEmpty() ? null : this.points.get(this.points.size() - 1);
   }

   private boolean allInRange() {
      for (Vec3 point : this.points) {
         if (!this.inRange(point)) {
            return false;
         }
      }

      return true;
   }

   private boolean ready() {
      return !this.points.isEmpty() && this.allInRange();
   }

   public void tick() {
      this.updatePictures();
      if (this.holding && this.ready()) {
         if (++this.held >= 20) {
            this.holding = false;
            this.fire();
         }
      } else {
         this.held = 0;
      }
   }

   private boolean inRange(Vec3 point) {
      return Math.hypot(point.x - this.drone.x, point.z - this.drone.z) <= 10000.0;
   }

   private void updatePictures() {
      if (this.painting != null) {
         if (!this.painting.isDone()) {
            return;
         }

         try {
            this.apply(this.painting.get());
         } catch (Exception var9) {
            ModLog.warn("Could not paint the strike map", var9);
         }

         this.painting = null;
      }

      int revision = ExploredTerrain.revision();
      boolean changed = this.composedRevision != revision && --this.composeCooldown <= 0;
      boolean moveDetail = this.scale >= 0.06
         && (this.detailPainter == null || Math.abs(this.viewX - (this.detailX + 1024.0)) >= 512.0 || Math.abs(this.viewZ - (this.detailZ + 1024.0)) >= 512.0);
      if (this.painter == null || changed || moveDetail) {
         ExploredMapPainter wide = this.painter;
         ExploredMapPainter detailNow = this.detailPainter;
         int since = this.composedRevision;
         int newDetailX = (Mth.floor(this.viewX) >> 4 << 4) - 1024;
         int newDetailZ = (Mth.floor(this.viewZ) >> 4 << 4) - 1024;
         this.composedRevision = revision;
         this.composeCooldown = 20;
         this.painting = PAINTER.submit(() -> {
            ExploredMapPainter w = wide != null ? wide : new ExploredMapPainter(1344, this.originX, this.originZ, true);
            int[] wideRect = w.paint(wide != null ? since : Integer.MIN_VALUE);
            ExploredMapPainter d = detailNow;
            int[] detailRect = null;
            if (moveDetail) {
               d = new ExploredMapPainter(1024, newDetailX, newDetailZ);
               detailRect = d.paint(Integer.MIN_VALUE);
            } else if (detailNow != null) {
               detailRect = detailNow.paint(since);
            }

            return new ShahedStrikeScreen.Painting(w, wideRect, d, detailRect);
         });
      }
   }

   private void apply(ShahedStrikeScreen.Painting done) {
      TextureManager textures = Minecraft.getInstance().getTextureManager();
      if (this.texture == null) {
         this.texture = new DynamicTexture(1344, 1344, false);
         this.location = textures.register("fullfud_strike_map", this.texture);
      }

      this.painter = done.wide();
      upload(this.texture, this.painter, done.wideRect());
      if (done.detail() != null) {
         if (this.detail == null) {
            this.detail = new DynamicTexture(1024, 1024, false);
            this.detailLocation = textures.register("fullfud_strike_detail", this.detail);
         }

         this.detailPainter = done.detail();
         this.detailX = this.detailPainter.originX();
         this.detailZ = this.detailPainter.originZ();
         upload(this.detail, this.detailPainter, done.detailRect());
      }
   }

   private static void upload(DynamicTexture target, ExploredMapPainter from, int[] rect) {
      if (rect != null && target.getPixels() != null) {
         from.copyTo(target.getPixels(), rect);
         target.bind();
         target.getPixels().upload(0, rect[0], rect[1], rect[0], rect[1], rect[2] - rect[0], rect[3] - rect[1], true, true, false, false);
      }
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.hotspots.clear();
      g.fill(0, 0, this.width, this.height, -15723496);
      if (this.location != null) {
         this.picture(g, this.location, this.originX, this.originZ, 1344, 16);
      }

      if (this.detail != null && this.scale >= 0.06) {
         this.picture(g, this.detailLocation, this.detailX, this.detailZ, 1024, 2);
      }

      g.enableScissor(0, 16, this.width, this.height);
      this.drawRange(g);
      this.drawMarkers(g);
      g.disableScissor();
      this.drawTopBar(g, mouseX, mouseY);
      this.drawLeftKeys(g, mouseX, mouseY);
      this.drawPanel(g, mouseX, mouseY);
      this.drawScale(g, mouseX, mouseY);
   }

   private void picture(GuiGraphics g, ResourceLocation picture, int cornerX, int cornerZ, int texels, int blocksPerTexel) {
      g.pose().pushPose();
      g.pose().translate(this.toScreenX(cornerX), this.toScreenY(cornerZ), 0.0);
      float s = (float)(this.scale * blocksPerTexel);
      g.pose().scale(s, s, 1.0F);
      g.blit(picture, 0, 0, 0.0F, 0.0F, texels, texels, texels, texels);
      g.pose().popPose();
   }

   private static String metres(double m) {
      return m < 1000.0 ? (int)Math.round(m) + " m" : String.format(Locale.ROOT, "%.1f km", m / 1000.0);
   }

   private static void block(GuiGraphics g, int x, int y, int w, int h, int body) {
      g.fill(x, y, x + w, y + h, -16777216);
      g.fill(x + 1, y + 1, x + w - 1, y + h - 1, body);
      g.fill(x + 1, y + 1, x + w - 1, y + 2, 956301311);
      g.fill(x + 1, y + 2, x + 2, y + h - 1, 956301311);
      g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 1879048192);
      g.fill(x + w - 2, y + 1, x + w - 1, y + h - 2, 1879048192);
   }

   private static void icon(GuiGraphics g, String[] rows, int x, int y, int colour) {
      for (int pass = 0; pass < 2; pass++) {
         for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
               if (rows[r].charAt(c) == '#') {
                  if (pass == 0) {
                     g.fill(x + c - 1, y + r - 1, x + c + 2, y + r + 2, -16777216);
                  } else {
                     g.fill(x + c, y + r, x + c + 1, y + r + 1, colour);
                  }
               }
            }
         }
      }
   }

   private static int iconWidth(String[] rows) {
      return rows[0].length();
   }

   private static void turnedIcon(GuiGraphics g, String[] rows, double cx, double cy, float degrees, int colour) {
      g.pose().pushPose();
      g.pose().translate((float)Math.round(cx), (float)Math.round(cy), 0.0F);
      g.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
      icon(g, rows, -iconWidth(rows) / 2, -rows.length / 2, colour);
      g.pose().popPose();
   }

   private void key(GuiGraphics g, int x, int y, String[] rows, int mouseX, int mouseY, Runnable action) {
      boolean hover = mouseX >= x && mouseY >= y && mouseX < x + 18 && mouseY < y + 18;
      block(g, x, y, 18, 18, hover ? -265670086 : -401204448);
      icon(g, rows, x + 9 - iconWidth(rows) / 2, y + 9 - rows.length / 2, -1512209);
      this.hotspots.add(new ShahedStrikeScreen.Hotspot(x, y, 18, 18, action));
   }

   private static void pixelLine(GuiGraphics g, double x0, double y0, double x1, double y1, int size, int colour) {
      double margin = 8.0;
      double minX = -8.0;
      double minY = -8.0;
      double maxX = g.guiWidth() + 8.0;
      double maxY = g.guiHeight() + 8.0;
      double t0 = 0.0;
      double t1 = 1.0;
      double dx = x1 - x0;
      double dy = y1 - y0;
      double[] p = new double[]{-dx, dx, -dy, dy};
      double[] q = new double[]{x0 - -8.0, maxX - x0, y0 - -8.0, maxY - y0};

      for (int k = 0; k < 4; k++) {
         if (Math.abs(p[k]) < 1.0E-9) {
            if (q[k] < 0.0) {
               return;
            }
         } else {
            double r = q[k] / p[k];
            if (p[k] < 0.0) {
               t0 = Math.max(t0, r);
            } else {
               t1 = Math.min(t1, r);
            }

            if (t0 > t1) {
               return;
            }
         }
      }

      double ax = x0 + dx * t0;
      double ay = y0 + dy * t0;
      double bx = x0 + dx * t1;
      double by = y0 + dy * t1;
      int steps = (int)Math.max(1.0, Math.ceil(Math.max(Math.abs(bx - ax), Math.abs(by - ay))));
      int half = size / 2;

      for (int i = 0; i <= steps; i++) {
         int x = (int)Math.floor(Mth.lerp((double)i / steps, ax, bx));
         int y = (int)Math.floor(Mth.lerp((double)i / steps, ay, by));
         g.fill(x - half, y - half, x - half + size, y - half + size, colour);
      }
   }

   private static void pixelPath(GuiGraphics g, List<double[]> points, int size, int colour) {
      for (int i = 1; i < points.size(); i++) {
         pixelLine(g, points.get(i - 1)[0], points.get(i - 1)[1], points.get(i)[0], points.get(i)[1], size, colour);
      }
   }

   private void drawTopBar(GuiGraphics g, int mouseX, int mouseY) {
      block(g, -1, -1, this.width + 2, 17, -401204448);
      this.key(g, 0, -1, ICON_BACK, mouseX, mouseY, this::onClose);
      Component status;
      int statusColour;
      if (this.points.isEmpty()) {
         status = Component.translatable("screen.fullfud.strike.status_pick");
         statusColour = -19938;
      } else if (!this.allInRange()) {
         status = Component.translatable("screen.fullfud.strike.status_range");
         statusColour = -1030342;
      } else {
         status = Component.translatable("screen.fullfud.strike.status_ready");
         statusColour = -12594066;
      }

      int sw = this.font.width(status) + 10;
      block(g, 20, 1, sw, 13, statusColour);
      g.drawString(this.font, status, 25, 4, -15723496, false);
      String heading = Component.translatable(this.jet ? "screen.fullfud.strike.craft_238" : "screen.fullfud.strike.craft_136").getString()
         + "  "
         + this.title.getString();
      int hw = this.font.width(heading);
      g.drawString(this.font, heading, Math.max(20 + sw + 8, (this.width - hw) / 2), 4, -1512209, true);
      String where = Mth.floor(this.drone.x) + " / " + Mth.floor(this.drone.z);
      int ww = this.font.width(where);
      icon(g, ICON_PAD, this.width - ww - 14, 5, -19938);
      g.drawString(this.font, where, this.width - ww - 5, 4, -7695204, true);
   }

   private void drawLeftKeys(GuiGraphics g, int mouseX, int mouseY) {
      int y = this.centreY() > 0.0 ? (int)this.centreY() - 31 : 24;
      this.key(g, 5, y, ICON_CENTRE, mouseX, mouseY, () -> {
         this.viewX = this.drone.x;
         this.viewZ = this.drone.z;
      });
      y += 22;
      this.key(g, 5, y, ICON_PLUS, mouseX, mouseY, () -> this.zoom(1.0, this.centreX(), this.centreY()));
      y += 22;
      this.key(g, 5, y, ICON_MINUS, mouseX, mouseY, () -> this.zoom(-1.0, this.centreX(), this.centreY()));
   }

   private int panelX() {
      return this.width - 116 - 5;
   }

   private int launchY() {
      return 131;
   }

   private void drawPanel(GuiGraphics g, int mouseX, int mouseY) {
      int x = this.panelX();
      int top = 21;
      block(g, x, 21, 116, 106, -401204448);
      int left = x + 6;
      int y = 27;
      Vec3 target = this.target();
      if (target != null) {
         double speed = (this.jet ? 110.0 : 45.0) * this.flightScale;
         this.planRoute();
         int seconds = (int)Math.round(this.routeLength / Math.max(1.0, speed));
         this.figure(g, left, y, "DST", metres(this.routeLength), this.allInRange() ? -1512209 : -1030342);
         y += 12;
         this.figure(g, left, y, "PTS", this.points.size() - 1 + " + " + Component.translatable("screen.fullfud.strike.tgt").getString(), -1512209);
         y += 12;
         this.figure(g, left, y, "ETA", seconds / 60 + ":" + String.format("%02d", seconds % 60), -1512209);
         y += 12;
         this.figure(g, left, y, "TGT", Mth.floor(target.x) + " " + Mth.floor(target.y) + " " + Mth.floor(target.z), -19938);
         y += 14;
      } else {
         for (FormattedCharSequence line : this.font.split(Component.translatable("screen.fullfud.strike.pick"), 104)) {
            g.drawString(this.font, line, left, y, -7695204, true);
            y += 10;
         }

         y = 77;
      }

      g.fill(x + 4, y, x + 116 - 4, y + 1, -16777216);
      g.fill(x + 4, y + 1, x + 116 - 4, y + 2, 956301311);
      y += 6;
      g.drawString(this.font, Component.translatable("screen.fullfud.strike.cruise"), left, y, -7695204, true);
      y += 12;
      this.key(g, left - 1, y, ICON_MINUS, mouseX, mouseY, () -> this.cruise = Math.max(30, this.cruise - 10));
      this.key(g, x + 116 - 23, y, ICON_PLUS, mouseX, mouseY, () -> this.cruise = Math.min(250, this.cruise + 10));
      String alt = this.cruise + " m";
      g.drawString(this.font, alt, x + 58 - this.font.width(alt) / 2, y + 5, -1512209, true);
      this.drawLaunchKey(g, mouseX, mouseY);
      if (this.overMap(mouseX, mouseY) && !this.overChrome(mouseX, mouseY)) {
         int cx = Mth.floor(this.toWorldX(mouseX));
         int cz = Mth.floor(this.toWorldZ(mouseY));
         int h = ExploredTerrain.heightAt(cx, cz, Integer.MIN_VALUE);
         String text = cx + " / " + cz + "   H " + (h == Integer.MIN_VALUE ? "?" : String.valueOf(h));
         int tw = this.font.width(text);
         block(g, this.width - tw - 12, this.height - 15, tw + 13, 16, -401204448);
         g.drawString(this.font, text, this.width - tw - 6, this.height - 11, -7695204, true);
      }
   }

   private void figure(GuiGraphics g, int x, int y, String label, String value, int colour) {
      g.drawString(this.font, label, x, y, -10919318, false);
      g.drawString(this.font, value, x + 24, y, colour, true);
   }

   private void drawLaunchKey(GuiGraphics g, int mouseX, int mouseY) {
      int x = this.panelX();
      int y = this.launchY();
      boolean ready = this.ready();
      boolean hover = this.overLaunch(mouseX, mouseY);
      block(g, x, y, 116, 22, ready ? (hover ? -263179758 : -264625140) : -401204448);
      if (ready && this.holding) {
         int fill = Math.round(114 * this.held / 20.0F);
         g.fill(x + 1, y + 1, x + 1 + fill, y + 21, -19938);
      }

      Component label = Component.translatable(ready && this.holding ? "screen.fullfud.strike.hold" : "screen.fullfud.strike.launch");
      int colour = !ready ? -8682356 : (this.holding ? -1512209 : -19938);
      int lw = this.font.width(label) + 12;
      int lx = x + 58 - lw / 2;
      icon(g, ICON_ROCKET, lx, y + 7, ready ? (this.holding ? -1512209 : -19938) : -8682356);
      g.drawString(this.font, label, lx + 12, y + 7, colour, true);
      if (!this.points.isEmpty()) {
         Component clear = Component.translatable("screen.fullfud.strike.clear");
         int cw = this.font.width(clear) + 10;
         int cx = x + 58 - cw / 2;
         int cy = y + 26;
         boolean over = mouseX >= cx && mouseY >= cy && mouseX < cx + cw && mouseY < cy + 14;
         block(g, cx, cy, cw, 14, over ? -265670086 : -401204448);
         g.drawString(this.font, clear, cx + 5, cy + 3, -7695204, true);
         this.hotspots.add(new ShahedStrikeScreen.Hotspot(cx, cy, cw, 14, this.points::clear));
      }
   }

   private void drawScale(GuiGraphics g, int mouseX, int mouseY) {
      int metres = 50;

      while (metres * this.scale < 32.0) {
         metres = metres < 100 ? 100 : (metres < 200 ? 200 : (metres < 250 ? 250 : (metres < 500 ? 500 : metres * 2)));
      }

      int bar = (int)Math.round(metres * this.scale);
      String text = metres >= 1000 ? metres / 1000 + " km" : metres + " m";
      int x = 5;
      int y = this.height - 30;
      block(g, 5, y - 16, 13, 13, -401204448);
      g.drawString(this.font, "N", 9, y - 13, -19938, false);
      int w = bar + this.font.width(text) + 16;
      block(g, 5, y, w, 13, -401204448);
      int bx = 10;
      int by = y + 5;
      g.fill(9, by - 1, 10 + bar + 1, by + 4, -16777216);
      int half = bar / 2;
      g.fill(10, by, 10 + half, by + 3, -1512209);
      g.fill(10 + half, by, 10 + bar, by + 3, -13617347);
      g.drawString(this.font, text, 10 + bar + 5, y + 3, -1512209, true);
      String hint = Component.translatable("screen.fullfud.strike.hint").getString();
      g.drawString(this.font, hint, 6, this.height - 12, -10919318, true);
   }

   private void drawRange(GuiGraphics g) {
      double r = 10000.0;
      int segments = 720;
      double lastX = this.toScreenX(this.drone.x + 10000.0);
      double lastY = this.toScreenY(this.drone.z);

      for (int i = 1; i <= 720; i++) {
         double a = i * Math.PI * 2.0 / 720.0;
         double x = this.toScreenX(this.drone.x + Math.cos(a) * 10000.0);
         double y = this.toScreenY(this.drone.z + Math.sin(a) * 10000.0);
         pixelLine(g, lastX, lastY, x, y, 1, -2130706433);
         lastX = x;
         lastY = y;
      }
   }

   private void drawMarkers(GuiGraphics g) {
      if (!this.points.isEmpty()) {
         this.drawRoute(g);
      }

      double dx = this.toScreenX(this.drone.x);
      double dy = this.toScreenY(this.drone.z);
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player != null) {
         int px = (int)Math.floor(this.toScreenX(minecraft.player.getX()));
         int py = (int)Math.floor(this.toScreenY(minecraft.player.getZ()));
         if (Math.abs(px - dx) > 7.0 || Math.abs(py - dy) > 7.0) {
            g.fill(px - 2, py - 2, px + 3, py + 3, -16777216);
            g.fill(px - 1, py - 1, px + 2, py + 2, -11556609);
         }
      }

      turnedIcon(g, ICON_SHAHED, dx, dy, 180.0F + this.yaw, -19938);

      for (int i = 0; i < this.points.size(); i++) {
         Vec3 point = this.points.get(i);
         int x = (int)Math.floor(this.toScreenX(point.x));
         int y = (int)Math.floor(this.toScreenY(point.z));
         if (i == this.points.size() - 1) {
            icon(g, ICON_TARGET, x - 4, y - 4, this.inRange(point) ? -1030342 : -8682356);
         } else {
            String number = String.valueOf(i + 1);
            int w = this.font.width(number) + 4;
            block(g, x - w / 2 - 1, y - 6, w + 2, 12, this.inRange(point) ? -19938 : -8682356);
            g.drawString(this.font, number, x - w / 2 + 2, y - 4, -15723496, false);
         }
      }
   }

   private void planRoute() {
      if (this.points.isEmpty()) {
         this.route = List.of();
         this.diveIndex = -1;
         this.routeLength = 0.0;
         this.routedPoints = List.of();
      } else if (!this.points.equals(this.routedPoints) || this.cruise != this.routedCruise) {
         this.routedPoints = List.copyOf(this.points);
         this.routedCruise = this.cruise;
         List<double[]> path = new ArrayList<>();
         double hx = -Math.sin(Math.toRadians(this.yaw));
         double hz = Math.cos(Math.toRadians(this.yaw));
         double px = this.drone.x;
         double pz = this.drone.z;
         path.add(new double[]{px, pz});
         double run = 65.0 * this.flightScale;
         px += hx * run;
         pz += hz * run;
         path.add(new double[]{px, pz});
         double speed = this.jet ? 110.0 : 45.0;
         double radius = speed * speed * this.flightScale / (9.81 * Math.tan(ROUTE_BANK));
         double highest = this.drone.y;

         for (Vec3 point : this.points) {
            highest = Math.max(highest, point.y);
         }

         this.diveIndex = -1;

         for (int k = 0; k < this.points.size(); k++) {
            Vec3 aim = this.points.get(k);
            int side = hx * (aim.z - pz) - hz * (aim.x - px) >= 0.0 ? 1 : -1;
            double cx = px - hz * side * radius;
            double cz = pz + hx * side * radius;
            if (Math.hypot(aim.x - cx, aim.z - cz) < radius) {
               side = -side;
            }

            double turn = Math.toRadians(3.0) * side;
            double step = radius * Math.abs(turn);

            for (int i = 0; i < 120; i++) {
               double dx = aim.x - px;
               double dz = aim.z - pz;
               if ((hx * dz - hz * dx) * side <= 0.0 && hx * dx + hz * dz > 0.0) {
                  break;
               }

               double cos = Math.cos(turn);
               double sin = Math.sin(turn);
               double nx = hx * cos - hz * sin;
               hz = hx * sin + hz * cos;
               hx = nx;
               px += nx * step;
               pz += hz * step;
               path.add(new double[]{px, pz});
            }

            double leg = Math.hypot(aim.x - px, aim.z - pz);
            if (k == this.points.size() - 1 && leg > 0.001) {
               double below = highest + this.cruise - aim.y;
               double pushOver = below / Math.tan(DIVE_ANGLE) + speed * this.flightScale * 1.5;
               double t = 1.0 - Math.min(pushOver, leg) / leg;
               path.add(new double[]{px + (aim.x - px) * t, pz + (aim.z - pz) * t});
               this.diveIndex = path.size() - 1;
            }

            if (leg > 0.001) {
               hx = (aim.x - px) / leg;
               hz = (aim.z - pz) / leg;
            }

            px = aim.x;
            pz = aim.z;
            path.add(new double[]{px, pz});
         }

         double length = 0.0;

         for (int i = 1; i < path.size(); i++) {
            length += Math.hypot(path.get(i)[0] - path.get(i - 1)[0], path.get(i)[1] - path.get(i - 1)[1]);
         }

         this.route = path;
         this.routeLength = length;
      }
   }

   private void drawRoute(GuiGraphics g) {
      this.planRoute();
      if (this.route.size() >= 2) {
         boolean reachable = this.allInRange();
         List<double[]> whole = new ArrayList<>(this.route.size());

         for (double[] point : this.route) {
            whole.add(new double[]{this.toScreenX(point[0]), this.toScreenY(point[1])});
         }

         List<double[]> cruisePart = this.diveIndex >= 0 ? whole.subList(0, this.diveIndex + 1) : whole;
         List<double[]> divePart = this.diveIndex >= 0 ? whole.subList(this.diveIndex, whole.size()) : List.of();
         pixelPath(g, whole, 4, -16777216);
         pixelPath(g, cruisePart, 2, reachable ? -19938 : -8682356);
         pixelPath(g, divePart, 2, reachable ? -1030342 : -8682356);
         if (this.diveIndex >= 0) {
            int x = (int)Math.floor(whole.get(this.diveIndex)[0]);
            int y = (int)Math.floor(whole.get(this.diveIndex)[1]);
            g.fill(x - 3, y - 3, x + 4, y + 4, -16777216);
            g.fill(x - 2, y - 2, x + 3, y + 3, -1512209);
            g.fill(x - 1, y - 1, x + 2, y + 2, reachable ? -1030342 : -8682356);
            Component dive = Component.translatable("screen.fullfud.strike.dive");
            int tw = this.font.width(dive);
            double[] end = whole.get(whole.size() - 1);
            double ax = end[0] - x;
            double ay = end[1] - y;
            int lx;
            int ly;
            if (Math.abs(ax) >= Math.abs(ay)) {
               lx = ax > 0.0 ? x - 6 - (tw + 8) : x + 6;
               ly = y - 7;
            } else {
               lx = x - (tw + 8) / 2;
               ly = ay > 0.0 ? y - 20 : y + 7;
            }

            block(g, lx, ly, tw + 8, 13, -401204448);
            g.drawString(this.font, dive, lx + 4, ly + 3, reachable ? -1030342 : -8682356, false);
         }
      }
   }

   public double[] launchKeyCentre() {
      return new double[]{this.panelX() + 58.0, this.launchY() + 11.0};
   }

   private boolean overLaunch(double mx, double my) {
      return mx >= this.panelX() && mx < this.panelX() + 116 && my >= this.launchY() && my < this.launchY() + 22;
   }

   private boolean overChrome(double mx, double my) {
      return my < 16.0 || mx >= this.panelX() && my < this.launchY() + 42;
   }

   private int pointAt(double mouseX, double mouseY) {
      for (int i = this.points.size() - 1; i >= 0; i--) {
         Vec3 point = this.points.get(i);
         if (Math.abs(this.toScreenX(point.x) - mouseX) <= 6.0 && Math.abs(this.toScreenY(point.z) - mouseY) <= 6.0) {
            return i;
         }
      }

      return -1;
   }

   private Vec3 groundAt(double mouseX, double mouseY) {
      int x = Mth.floor(this.toWorldX(mouseX));
      int z = Mth.floor(this.toWorldZ(mouseY));
      int y = ExploredTerrain.heightAt(x, z, Mth.floor(this.drone.y));
      return new Vec3(x + 0.5, y + 1.0, z + 0.5);
   }

   public void addPointWorld(double x, double z) {
      if (this.points.size() < 16) {
         this.points.add(this.groundAt(this.toScreenX(x), this.toScreenY(z)));
      }
   }

   public void addPointAt(double mouseX, double mouseY) {
      if (this.points.size() < 16) {
         this.points.add(this.groundAt(mouseX, mouseY));
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0) {
         if (this.overLaunch(mouseX, mouseY)) {
            this.holding = true;
            this.held = 0;
            return true;
         }

         for (ShahedStrikeScreen.Hotspot hotspot : this.hotspots) {
            if (hotspot.contains(mouseX, mouseY)) {
               hotspot.action().run();
               return true;
            }
         }
      }

      if (this.overChrome(mouseX, mouseY)) {
         return true;
      } else {
         if (this.overMap(mouseX, mouseY)) {
            int hit = this.pointAt(mouseX, mouseY);
            if (button == 1) {
               if (hit >= 0) {
                  this.points.remove(hit);
               } else if (!this.points.isEmpty()) {
                  this.points.remove(this.points.size() - 1);
               }

               return true;
            }

            if (button == 0) {
               this.draggedPoint = hit;
               this.dragging = true;
               this.dragDistance = 0.0;
               return true;
            }
         }

         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
      if (this.dragging && button == 0) {
         this.dragDistance = this.dragDistance + (Math.abs(dx) + Math.abs(dy));
         if (this.draggedPoint >= 0 && this.draggedPoint < this.points.size()) {
            this.points.set(this.draggedPoint, this.groundAt(mouseX, mouseY));
            return true;
         } else {
            this.viewX = this.viewX - dx / this.scale;
            this.viewZ = this.viewZ - dy / this.scale;
            this.clampView();
            return true;
         }
      } else {
         return super.mouseDragged(mouseX, mouseY, button, dx, dy);
      }
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      if (button == 0) {
         this.holding = false;
      }

      if (this.dragging && button == 0) {
         this.dragging = false;
         boolean movedPoint = this.draggedPoint >= 0;
         this.draggedPoint = -1;
         if (!movedPoint && this.dragDistance < 4.0 && this.overMap(mouseX, mouseY)) {
            this.addPointAt(mouseX, mouseY);
         }

         return true;
      } else {
         return super.mouseReleased(mouseX, mouseY, button);
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
      if (!this.overMap(mouseX, mouseY)) {
         return super.mouseScrolled(mouseX, mouseY, delta);
      } else {
         this.zoom(delta, mouseX, mouseY);
         return true;
      }
   }

   private void zoom(double steps, double mouseX, double mouseY) {
      double wx = this.toWorldX(mouseX);
      double wz = this.toWorldZ(mouseY);
      this.scale = Mth.clamp(this.scale * Math.pow(1.35, steps), this.fitScale, 6.0);
      this.viewX = wx - (mouseX - this.centreX()) / this.scale;
      this.viewZ = wz - (mouseY - this.centreY()) / this.scale;
      this.clampView();
   }

   private void clampView() {
      double reach = 10752.0;
      this.viewX = Mth.clamp(this.viewX, this.drone.x - 10752.0, this.drone.x + 10752.0);
      this.viewZ = Mth.clamp(this.viewZ, this.drone.z - 10752.0, this.drone.z + 10752.0);
   }

   private void fire() {
      if (this.ready()) {
         int[] xs = new int[this.points.size()];
         int[] zs = new int[this.points.size()];

         for (int i = 0; i < this.points.size(); i++) {
            xs[i] = Mth.floor(this.points.get(i).x);
            zs[i] = Mth.floor(this.points.get(i).z);
         }

         FullfudNetwork.getChannel().sendToServer(new ShahedStrikePacket(this.droneId, xs, zs, this.cruise));
         this.onClose();
      }
   }

   public void removed() {
      super.removed();
      if (this.texture != null) {
         Minecraft.getInstance().getTextureManager().release(this.location);
         this.texture = null;
      }

      if (this.detail != null) {
         Minecraft.getInstance().getTextureManager().release(this.detailLocation);
         this.detail = null;
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private record Hotspot(int x, int y, int w, int h, Runnable action) {
      boolean contains(double px, double py) {
         return px >= this.x && py >= this.y && px < this.x + this.w && py < this.y + this.h;
      }
   }

   private record Painting(ExploredMapPainter wide, int[] wideRect, ExploredMapPainter detail, int[] detailRect) {
   }
}
