package ivf.forge.client.cage;

import ivf.forge.client.ForgePhysicsModelRenderer;
import ivf.forge.client.marking.MarkingClient;
import ivf.forge.client.marking.MarkingSurfaces;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.CageNetwork;
import ivf.forge.vehicle.VehicleCages;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.DoubleConsumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.lwjgl.glfw.GLFW;

public final class CageScreen extends Screen {
   private final Entity vehicle;
   private final Screen previous;
   private final List<VehicleCages.Panel> original;
   private List<VehicleCages.Panel> working;
   private final ArrayDeque<List<VehicleCages.Panel>> undo = new ArrayDeque<>();
   private final ArrayDeque<List<VehicleCages.Panel>> redo = new ArrayDeque<>();
   private VehicleCages.Panel brush = new VehicleCages.Panel(0, VehicleCages.Kind.NET.ordinal(), 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.6F, 1.0F, 0.0F, 0.12F);
   private int selected = -1;
   private int drag = -1;
   private String status = "";
   public static Function<Object[], Object> host;
   private static final int BG = -1509620217;
   private static final int PANEL = -938865650;
   private static final int CARD = -1206906090;
   private static final int HOT = -870504912;
   private static final int EDGE = -13748414;
   private static final int GOLD = -670639;
   private static final int TEXT = -1;
   private static final int GRAY = -7563100;
   private static final int RED = -38050;
   private static final int ORANGE = -103148;
   private static final int OFF = -12958124;
   private static final int TOP = 28;
   private static final int LW = 196;
   private static final int RW = 160;
   private static final int M = 6;
   private static final int DRAG = 4;
   private static final int[] KIND_COLOR = new int[]{-4669272, -8413072, -2509206};
   private final List<CageScreen.Spot> spots = new ArrayList<>();
   private int vmx;
   private int vmy;
   private int held = -1;
   private double pressX;
   private double pressY;
   private double lastX;
   private double lastY;
   private boolean turned;
   private long leaveAsked;
   private final float[][] bounds = new float[2][];
   private boolean boundsTaken;

   public CageScreen(Entity vehicle, List<VehicleCages.Panel> panels, Screen previous) {
      super(Component.translatable("screen.ivf.cages.title"));
      this.vehicle = vehicle;
      this.previous = previous;
      this.original = List.copyOf(panels);
      this.working = List.copyOf(panels);
   }

   Entity vehicle() {
      return this.vehicle;
   }

   List<VehicleCages.Panel> working() {
      return this.working;
   }

   int selected() {
      return this.selected;
   }

   public boolean isPauseScreen() {
      return false;
   }

   private static Object ask(Object... a) {
      Function<Object[], Object> h = host;
      if (h == null) {
         return null;
      } else {
         try {
            return h.apply(a);
         } catch (LinkageError | RuntimeException var3) {
            return null;
         }
      }
   }

   private static long number(String what, long none) {
      return ask(what) instanceof Number n ? n.longValue() : none;
   }

   private float unit() {
      return Math.max(1.5F, Math.round(Minecraft.getInstance().getWindow().getHeight() / 360.0F * 2.0F) / 2.0F);
   }

   private float scale() {
      return (float)(this.unit() / Minecraft.getInstance().getWindow().getGuiScale());
   }

   private int vw() {
      return (int)(this.width / this.scale());
   }

   private int vh() {
      return (int)(this.height / this.scale());
   }

   private int rx() {
      return this.vw() - 160 - 6;
   }

   private boolean inPanels(double x, double y) {
      return y < 29.0 || y >= 34.0 && y < this.vh() - 6 && (x >= 6.0 && x < 202.0 || x >= this.rx() && x < this.rx() + 160);
   }

   private VehicleCages.Panel current() {
      return this.selected >= 0 && this.selected < this.working.size() ? this.working.get(this.selected) : this.brush;
   }

   private static String tr(String key, Object... args) {
      return Component.translatable("screen.ivf.cages." + key, args).getString();
   }

   private long price() {
      return Math.max(0L, number("price", 0L));
   }

   private long cost() {
      return this.price() * VehicleCages.added(this.original, this.working);
   }

   private void push() {
      this.undo.push(this.working);
      if (this.undo.size() > 64) {
         this.undo.removeLast();
      }

      this.redo.clear();
   }

   private void set(int i, VehicleCages.Panel p) {
      this.push();
      ArrayList<VehicleCages.Panel> next = new ArrayList<>(this.working);
      next.set(i, p);
      this.working = List.copyOf(next);
   }

   private void change(VehicleCages.Panel p) {
      if (this.selected >= 0 && this.selected < this.working.size()) {
         VehicleCages.Panel fitted = this.fit(p);
         if (!fitted.equals(this.working.get(this.selected))) {
            this.set(this.selected, fitted);
         }
      }

      this.brush = p;
   }

   public void render(GuiGraphics g, int mx, int my, float partial) {
      if (this.vehicle.isRemoved()) {
         this.onClose();
      } else {
         this.turning();
         this.spots.clear();
         float s = this.scale();
         this.vmx = (int)(mx / s);
         this.vmy = (int)(my / s);
         g.pose().pushPose();
         g.pose().scale(s, s, 1.0F);
         VehicleCages.Panel cur = this.current();
         int w = this.vw();
         int h = this.vh();
         g.fill(0, 0, w, 28, -1509620217);
         g.fill(0, 28, w, 29, -670639);
         this.button(g, 6, 4, 54, 20, "‹ " + tr("back"), false, a -> this.leave());
         this.text(g, tr("title"), 68, 1, 240, 26, -1, 8.0F, -670639);
         long money = number("money", -1L);
         if (money >= 0L) {
            this.text(g, "$ " + dollars(money), w - 210, 1, 200, 26, 1, 7.5F, -1);
         }

         int x = 6;
         int y = 34;
         plate(g, x, y, 196, h - 6 - y, -938865650, -13748414);
         this.text(g, tr(this.selected >= 0 ? "editing" : "brush"), x + 7, y + 3, 150, 14, -1, 6.5F, -670639);
         y += 20;
         int bw = 60;

         for (VehicleCages.Kind k : VehicleCages.Kind.values()) {
            int n = k.ordinal();
            this.button(g, x + 6 + n * (bw + 2), y, bw, 18, tr("kind." + k.id), cur.kind() == n, a -> this.kind(n));
         }

         y += 21;
         this.text(g, tr("kind." + cur.type().id + ".about"), x + 7, y, 182, 11, -1, 5.0F, -7563100);
         y += 14;
         this.slider(g, x, y, 0, "width", metres(cur.width()), (cur.width() - 0.25F) / 3.25F);
         y += 17;
         this.slider(g, x, y, 1, "height", metres(cur.height()), (cur.height() - 0.25F) / 3.25F);
         y += 17;
         this.slider(g, x, y, 2, "turn", Math.round(cur.rot()) + "°", (cur.rot() + 180.0F) / 360.0F);
         y += 17;
         this.slider(g, x, y, 3, "offset", metres(cur.offset()), (cur.offset() - 0.03F) / 0.77000004F);
         y += 20;
         if (this.selected >= 0) {
            this.button(g, x + 6, y, 184, 17, tr("mirror"), false, a -> this.mirror());
         }

         y += 24;
         VehicleCages.Kind t = cur.type();
         this.text(g, tr("sec.protection"), x + 7, y, 182, 12, -1, 5.5F, -670639);
         y += 13;
         this.text(g, tr("fpv", Math.round(t.fpvCatch * 100.0), Math.round((1.0 - t.left) * 100.0)), x + 7, y, 182, 11, -1, 5.0F, -1);
         y += 12;
         this.text(g, tr("rpg", Math.round(t.rpgCatch * 100.0), Math.round(t.protection.heatMm())), x + 7, y, 182, 11, -1, 5.0F, -1);
         y += 12;
         this.text(g, tr("blast", Math.round((1.0 - t.protection.blastFactor()) * 100.0)), x + 7, y, 182, 11, -1, 5.0F, -1);
         y += 12;
         this.text(g, tr("mass", Math.round(VehicleCages.mass(cur))), x + 7, y, 182, 11, -1, 5.0F, -7563100);
         x = this.rx();
         int var39 = 34;
         plate(g, x, var39, 160, h - 6 - var39, -938865650, -13748414);
         this.text(g, tr("sec.on_vehicle"), x + 7, var39 + 3, 110, 14, -1, 6.5F, -670639);
         this.text(g, this.working.size() + " / 12", x + 160 - 57, var39 + 3, 50, 14, 1, 6.0F, -7563100);
         var39 += 20;

         for (int i = 0; i < 12; i++) {
            int cx = x + 7 + i % 6 * 24;
            int cy = var39 + i / 6 * 24;
            boolean has = i < this.working.size();
            g.fill(cx, cy, cx + 22, cy + 22, has && this.hover(cx, cy, 22, 22) ? -870504912 : -1206906090);
            outline(g, cx, cy, 22, 22, i == this.selected ? -670639 : -13748414);
            if (has) {
               VehicleCages.Panel p = this.working.get(i);
               this.text(g, tr("kind." + p.type().id + ".short"), cx, cy, 22, 22, 0, 6.5F, KIND_COLOR[p.kind()]);
               int slot = i;
               this.spots.add(new CageScreen.Spot(cx, cy, 22, 22, a -> {
                  this.selected = slot;
                  this.brush = this.working.get(slot);
               }));
            }
         }

         var39 += 52;
         int hw2 = 73;
         this.button(g, x + 6, var39, hw2, 16, tr("new"), this.selected < 0, a -> this.selected = -1);
         this.button(g, x + 8 + hw2, var39, hw2, 16, tr("remove"), false, a -> this.remove());
         var39 += 18;
         this.button(g, x + 6, var39, hw2, 16, tr("undo"), false, a -> this.undo());
         this.button(g, x + 8 + hw2, var39, hw2, 16, tr("redo"), false, a -> this.redo());
         var39 += 18;
         this.button(g, x + 6, var39, 148, 16, tr("clear"), false, a -> {
            if (!this.working.isEmpty()) {
               this.push();
               this.working = List.of();
               this.selected = -1;
            }
         });
         var39 += 22;
         double kg = 0.0;

         for (VehicleCages.Panel p : this.working) {
            kg += VehicleCages.mass(p);
         }

         this.row(g, x, var39, tr("total_mass"), Math.round(kg) + " kg", -7563100);
         int by = h - 6 - 32;
         long p = this.price();
         long cost = this.cost();
         boolean enough = money < 0L || money >= cost;
         if (p > 0L) {
            this.row(g, x, by - 30, tr("price"), "$ " + dollars(p), -7563100);
            this.row(g, x, by - 16, tr("total", VehicleCages.added(this.original, this.working)), "$ " + dollars(cost), enough ? -1 : -38050);
         }

         boolean over = this.hover(x + 6, by, 148, 26);
         plate(g, x + 6, by, 148, 26, enough ? (over ? -30147 : -103148) : -12958124, enough && over ? -670639 : -13748414);
         this.text(g, enough ? (cost > 0L ? tr("pay", dollars(cost)) : tr("done")) : tr("poor"), x + 6, by, 148, 26, 0, 7.0F, enough ? -15658735 : -7563100);
         this.spots.add(new CageScreen.Spot(x + 6, by, 148, 26, a -> this.done()));
         int mid = (202 + x) / 2;
         this.strip(g, tr(host != null ? "hint.orbit" : "hint.place"), mid, h - 18, 4.8F, -2826520, x - 6 - 196 - 12);
         if (!this.status.isEmpty()) {
            this.strip(g, this.status, mid, h - 32, 5.5F, -670639, x - 6 - 196 - 12);
         }

         g.pose().popPose();
      }
   }

   private static String metres(float m) {
      return tr("metres", String.format(Locale.ROOT, "%.2f", m));
   }

   private static String dollars(long v) {
      return String.format(Locale.US, "%,d", v);
   }

   private void strip(GuiGraphics g, String t, int mid, int y, float size, int color, int max) {
      int w = Math.min(max, Math.round(this.font.width(t) * size / 6.0F) + 12);
      g.fill(mid - w / 2, y, mid - w / 2 + w, y + 11, -1341848057);
      this.text(g, t, mid - w / 2, y, w, 11, 0, size, color);
   }

   private void row(GuiGraphics g, int x, int y, String a, String b, int color) {
      this.text(g, a, x + 8, y, 100, 12, -1, 5.5F, -7563100);
      this.text(g, b, x + 160 - 78, y, 70, 12, 1, 6.0F, color);
   }

   private void slider(GuiGraphics g, int x, int y, int which, String key, String value, float share) {
      this.text(g, tr(key), x + 7, y, 50, 13, -1, 5.5F, -7563100);
      int sx = x + 58;
      int sw = 92;
      g.fill(sx, y + 5, sx + sw, y + 8, -16052976);
      int k = Math.round(Math.max(0.0F, Math.min(1.0F, share)) * sw);
      g.fill(sx, y + 5, sx + k, y + 8, -670639);
      g.fill(sx + k - 2, y + 1, sx + k + 2, y + 12, this.drag != which && !this.hover(sx - 3, y, sw + 6, 13) ? -670639 : -1);
      this.text(g, value, x + 196 - 46, y, 40, 13, 1, 5.5F, -1);
      this.spots.add(new CageScreen.Spot(sx - 3, y, sw + 6, 13, a -> {
         this.drag = which;
         this.slide(a);
      }));
   }

   private void button(GuiGraphics g, int x, int y, int w, int h, String label, boolean on, DoubleConsumer click) {
      boolean over = this.hover(x, y, w, h);
      plate(g, x, y, w, h, !on && !over ? -1206906090 : -870504912, !on && !over ? -13748414 : -670639);
      this.text(g, label, x, y, w, h, 0, 5.5F, on ? -670639 : -1);
      this.spots.add(new CageScreen.Spot(x, y, w, h, click));
   }

   private boolean hover(int x, int y, int w, int h) {
      return in(this.vmx, this.vmy, x, y, w, h);
   }

   private static void plate(GuiGraphics g, int x, int y, int w, int h, int fill, int edge) {
      g.fill(x + 1, y, x + w - 1, y + 1, edge);
      g.fill(x + 1, y + h - 1, x + w - 1, y + h, edge);
      g.fill(x, y + 1, x + 1, y + h - 1, edge);
      g.fill(x + w - 1, y + 1, x + w, y + h - 1, edge);
      g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
   }

   private static void outline(GuiGraphics g, int x, int y, int w, int h, int c) {
      g.fill(x, y, x + w, y + 1, c);
      g.fill(x, y + h - 1, x + w, y + h, c);
      g.fill(x, y + 1, x + 1, y + h - 1, c);
      g.fill(x + w - 1, y + 1, x + w, y + h - 1, c);
   }

   private static boolean in(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   private void text(GuiGraphics g, String t, int x, int y, int w, int h, int align, float size, int color) {
      if (!t.isEmpty()) {
         g.pose().popPose();

         Object drawn;
         try {
            drawn = ask("text", g, t, x, y, w, h, align, size, color, this.unit());
         } finally {
            g.pose().pushPose();
            g.pose().scale(this.scale(), this.scale(), 1.0F);
         }

         if (drawn == null) {
            int tw = this.font.width(t);
            float k = Math.min(Math.min(1.0F, size / 6.5F), (float)w / tw);
            float dx = align < 0 ? 0.0F : (align == 0 ? (w - tw * k) / 2.0F : w - tw * k);
            g.pose().pushPose();
            g.pose().translate(x + dx, y + (h - 8.0F * k) / 2.0F, 0.0F);
            g.pose().scale(k, k, 1.0F);
            g.drawString(this.font, t, 0, 0, color, false);
            g.pose().popPose();
         }
      }
   }

   private double cursorX() {
      Minecraft mc = Minecraft.getInstance();
      return mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / Math.max(1, mc.getWindow().getScreenWidth());
   }

   private double cursorY() {
      Minecraft mc = Minecraft.getInstance();
      return mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / Math.max(1, mc.getWindow().getScreenHeight());
   }

   private void turning() {
      if (this.held >= 0) {
         if (GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().getWindow(), this.held) != 1) {
            this.release();
         } else {
            double x = this.cursorX();
            double y = this.cursorY();
            if (!this.turned && Math.abs(x - this.pressX) + Math.abs(y - this.pressY) > 4.0) {
               this.turned = true;
            }

            if (this.turned && (x != this.lastX || y != this.lastY)) {
               ask("orbit", x - this.lastX, y - this.lastY);
            }

            this.lastX = x;
            this.lastY = y;
         }
      }
   }

   private void release() {
      if (this.held >= 0 && this.turned) {
         ask("release");
      }

      this.held = -1;
   }

   public boolean mouseClicked(double mx, double my, int button) {
      float s = this.scale();
      double x = mx / s;
      double y = my / s;
      if (!this.inPanels(x, y)) {
         if (this.held < 0) {
            this.held = button;
            this.turned = false;
            this.pressX = this.lastX = this.cursorX();
            this.pressY = this.lastY = this.cursorY();
         }

         return true;
      } else {
         if (button == 0) {
            for (CageScreen.Spot p : this.spots) {
               if (in(x, y, p.x(), p.y(), p.w(), p.h())) {
                  p.click().accept(x);
                  return true;
               }
            }
         }

         return true;
      }
   }

   public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
      if (this.drag >= 0) {
         this.slide(mx / this.scale());
      }

      return true;
   }

   public boolean mouseReleased(double mx, double my, int button) {
      this.drag = -1;
      if (this.held == button) {
         boolean click = !this.turned && Math.abs(this.cursorX() - this.pressX) + Math.abs(this.cursorY() - this.pressY) <= 4.0;
         this.release();
         if (click && button == 0) {
            this.placeAt(mx, my);
         } else if (click && button == 1) {
            this.selected = -1;
         }
      }

      return true;
   }

   public boolean mouseScrolled(double mx, double my, double delta) {
      if (!this.inPanels(mx / this.scale(), my / this.scale())) {
         ask("zoom", delta);
      }

      return true;
   }

   private void slide(double x) {
      int sx = 64;
      int sw = 92;
      float share = (float)Math.max(0.0, Math.min(1.0, (x - sx) / sw));
      VehicleCages.Panel cur = this.current();
      float size = 0.25F + share * 3.25F;

      VehicleCages.Panel next = switch (this.drag) {
         case 0 -> cur.withSize(Math.round(size * 20.0F) / 20.0F, cur.height());
         case 1 -> cur.withSize(cur.width(), Math.round(size * 20.0F) / 20.0F);
         case 2 -> cur.withRot(Math.round((share * 360.0F - 180.0F) / 5.0F) * 5);
         default -> cur.withOffset(Math.round((0.03F + share * 0.77000004F) * 100.0F) / 100.0F);
      };
      if (!next.equals(cur)) {
         this.change(next);
      }
   }

   private void kind(int k) {
      VehicleCages.Panel cur = this.current();
      if (cur.kind() != k) {
         VehicleCages.Panel next = cur.withKind(k);
         if (this.selected < 0) {
            next = next.withOffset(k == VehicleCages.Kind.ROOF.ordinal() ? 0.35F : 0.12F);
         }

         this.change(next);
      }
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (key == 256) {
         this.leave();
         return true;
      } else if (key == 261 || key == 259) {
         this.remove();
         return true;
      } else if (Screen.hasControlDown() && key == 90) {
         this.undo();
         return true;
      } else if (Screen.hasControlDown() && key == 89) {
         this.redo();
         return true;
      } else {
         if (this.selected >= 0 && this.selected < this.working.size()) {
            float step = Screen.hasShiftDown() ? 0.25F : 0.05F;
            switch (key) {
               case 262:
                  this.nudge(step, 0.0F);
                  return true;
               case 263:
                  this.nudge(-step, 0.0F);
                  return true;
               case 264:
                  this.nudge(0.0F, -step);
                  return true;
               case 265:
                  this.nudge(0.0F, step);
                  return true;
               case 266:
                  this.change(this.current().withOffset(this.current().offset() + 0.02F));
                  return true;
               case 267:
                  this.change(this.current().withOffset(this.current().offset() - 0.02F));
                  return true;
            }
         }

         return super.keyPressed(key, scan, mods);
      }
   }

   private void nudge(float ds, float dt) {
      VehicleCages.Panel p = this.current();
      VehicleCages.Frame f = VehicleCages.frame(p);
      this.change(
         new VehicleCages.Panel(
            p.body(),
            p.kind(),
            p.x() + f.rx() * ds + f.ux() * dt,
            p.y() + f.ry() * ds + f.uy() * dt,
            p.z() + f.rz() * ds + f.uz() * dt,
            p.nx(),
            p.ny(),
            p.nz(),
            p.width(),
            p.height(),
            p.rot(),
            p.offset()
         )
      );
   }

   private void remove() {
      if (this.selected >= 0 && this.selected < this.working.size()) {
         this.push();
         ArrayList<VehicleCages.Panel> next = new ArrayList<>(this.working);
         next.remove(this.selected);
         this.working = List.copyOf(next);
         this.selected = -1;
      }
   }

   private void mirror() {
      if (this.selected >= 0 && this.selected < this.working.size()) {
         if (this.working.size() >= 12) {
            this.status = tr("full");
         } else {
            this.push();
            ArrayList<VehicleCages.Panel> next = new ArrayList<>(this.working);
            next.add(this.fit(this.working.get(this.selected).twin()));
            this.working = List.copyOf(next);
            this.selected = this.working.size() - 1;
         }
      }
   }

   private void undo() {
      if (!this.undo.isEmpty()) {
         this.redo.push(this.working);
         this.working = this.undo.pop();
         this.selected = -1;
      }
   }

   private void redo() {
      if (!this.redo.isEmpty()) {
         this.undo.push(this.working);
         this.working = this.redo.pop();
         this.selected = -1;
      }
   }

   private void done() {
      long money = number("money", -1L);
      if (money >= 0L && this.cost() > money) {
         this.status = tr("poor");
      } else {
         if (!this.working.equals(this.original)) {
            CageNetwork.CHANNEL.sendToServer(new CageNetwork.Set(this.vehicle.getId(), this.working));
         }

         this.onClose();
      }
   }

   private void leave() {
      if (!this.working.equals(this.original) && System.currentTimeMillis() - this.leaveAsked > 4000L) {
         this.leaveAsked = System.currentTimeMillis();
         this.status = tr("unsaved");
      } else {
         this.onClose();
      }
   }

   public void onClose() {
      Minecraft.getInstance().setScreen(this.previous);
   }

   private CageScreen.Scene scene() {
      if (this.vehicle instanceof VehicleCages.Carrier c) {
         if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(this.vehicle) instanceof ForgePhysicsModelRenderer fr) {
            ForgePhysicsModelRenderer.View view = fr.view(this.vehicle, Minecraft.getInstance().getFrameTime());
            if (view == null) {
               return null;
            } else {
               MarkingSurfaces surfaces = MarkingSurfaces.of(view.assembly(), view.assembly()::bindings);
               LinkedHashMap<String, Integer> index = new LinkedHashMap<>();
               index.put(c.hitMarkBody(0), 0);
               if (this.vehicle instanceof Bmp2Entity) {
                  String turret = c.hitMarkBody(1);
                  if (turret != null) {
                     index.putIfAbsent(turret, 1);
                  }
               }

               return new CageScreen.Scene(surfaces, view.frame().snapshot().bodies(), index);
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private VehicleCages.Panel fit(VehicleCages.Panel p) {
      if (!this.boundsTaken) {
         CageScreen.Scene s = this.scene();
         if (s != null) {
            this.boundsTaken = true;

            for (Entry<String, Integer> e : s.index().entrySet()) {
               this.bounds[e.getValue()] = s.surfaces().bounds(e.getKey());
            }
         }
      }

      return VehicleCages.fit(p, this.bounds[p.body() == 1 ? 1 : 0]);
   }

   private void placeAt(double mx, double my) {
      double[] ray = MarkingClient.ray(mx / this.width * 2.0 - 1.0, 1.0 - my / this.height * 2.0);
      CageScreen.Scene s = this.scene();
      if (ray != null && s != null) {
         MarkingSurfaces.Hit best = null;
         int bestBody = -1;

         for (Entry<String, Integer> e : s.index().entrySet()) {
            BodyState pose = s.bodies().get(e.getKey());
            if (pose != null) {
               Quat inv = pose.rotation().conjugate();
               Vec3 o = inv.rotate(new Vec3(ray[0], ray[1], ray[2]).subtract(pose.position()));
               Vec3 d = inv.rotate(new Vec3(ray[3], ray[4], ray[5]));
               MarkingSurfaces.Hit hit = s.surfaces().pick(e.getKey(), o.x(), o.y(), o.z(), d.x(), d.y(), d.z());
               if (hit != null && (best == null || hit.t() < best.t())) {
                  best = hit;
                  bestBody = e.getValue();
               }
            }
         }

         if (best == null) {
            this.status = tr("miss");
         } else {
            this.status = "";
            VehicleCages.Panel base = this.selected >= 0 && this.selected < this.working.size() ? this.working.get(this.selected) : this.brush;
            float nx;
            float ny;
            float nz;
            if (base.kind() == VehicleCages.Kind.ROOF.ordinal()) {
               nx = 0.0F;
               ny = 1.0F;
               nz = 0.0F;
            } else {
               nx = best.nx();
               nz = best.nz();
               ny = 0.0F;
               if (nx * nx + nz * nz < 0.09F) {
                  float[] b = s.surfaces().bounds(best.body());
                  nx = b == null ? 0.0F : best.x() - (b[0] + b[3]) / 2.0F;
                  nz = b == null ? 1.0F : best.z() - (b[2] + b[5]) / 2.0F;
               }

               float l = (float)Math.sqrt(nx * nx + nz * nz);
               if (l < 1.0E-4F) {
                  nx = 0.0F;
                  nz = 1.0F;
               } else {
                  nx /= l;
                  nz /= l;
               }
            }

            VehicleCages.Panel placed = this.fit(base.at(bestBody, best.x(), best.y(), best.z(), nx, ny, nz));
            if (this.selected >= 0 && this.selected < this.working.size()) {
               this.set(this.selected, placed);
            } else if (this.working.size() >= 12) {
               this.status = tr("full");
            } else {
               this.push();
               ArrayList<VehicleCages.Panel> next = new ArrayList<>(this.working);
               next.add(placed);
               this.working = List.copyOf(next);
               this.selected = this.working.size() - 1;
            }
         }
      }
   }

   private record Scene(MarkingSurfaces surfaces, Map<String, BodyState> bodies, Map<String, Integer> index) {
   }

   private record Spot(int x, int y, int w, int h, DoubleConsumer click) {
   }
}
