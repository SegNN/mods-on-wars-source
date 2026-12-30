package ivf.forge.client.marking;

import com.mojang.blaze3d.systems.RenderSystem;
import ivf.forge.client.ForgePhysicsModelRenderer;
import ivf.forge.vehicle.MarkingNetwork;
import ivf.forge.vehicle.VehicleMarkings;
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

public final class MarkingScreen extends Screen {
   private final Entity vehicle;
   private final Screen previous;
   private final List<VehicleMarkings.Marking> original;
   private List<VehicleMarkings.Marking> working;
   private final ArrayDeque<List<VehicleMarkings.Marking>> undo = new ArrayDeque<>();
   private final ArrayDeque<List<VehicleMarkings.Marking>> redo = new ArrayDeque<>();
   private VehicleMarkings.Marking brush = new VehicleMarkings.Marking(
      0, "A", 0, VehicleMarkings.COLORS[0], 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.875F, 0.0F, false
   );
   private int selected = -1;
   private int tab = 0;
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
   private static final int LW = 204;
   private static final int RW = 160;
   private static final int M = 6;
   private static final int DRAG = 4;
   private static final String[] SETS = new String[]{
      "ABCDEFGHIJKLMNOPQRSTUVWXYZ",
      "БГДЖЗИЙЛПУФЦЧШЩЪЫЬЭЮЯ",
      "0123456789",
      "▲▼■●◆✚★⌃⌄→▬▮╱•‖︽⬢⬟◐◉⊕⊗▣✖≡⦀◢✦✳⌖⋈✠",
      VehicleMarkings.PICTOGRAMS,
      VehicleMarkings.EMBLEMS,
      VehicleMarkings.FLAGS
   };
   private static final String[] TABS = new String[]{"ABC", "БГД", "123"};
   private final List<MarkingScreen.Spot> spots = new ArrayList<>();
   private int vmx;
   private int vmy;
   private String tip;
   private int held = -1;
   private double pressX;
   private double pressY;
   private double lastX;
   private double lastY;
   private boolean turned;
   private long leaveAsked;

   public MarkingScreen(Entity vehicle, List<VehicleMarkings.Marking> signs, Screen previous) {
      super(Component.translatable("screen.ivf.markings.title"));
      this.vehicle = vehicle;
      this.previous = previous;
      this.original = List.copyOf(signs);
      this.working = new ArrayList<>(signs);
   }

   Entity vehicle() {
      return this.vehicle;
   }

   List<VehicleMarkings.Marking> working() {
      return this.working;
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
      return y < 29.0 || y >= 34.0 && y < this.vh() - 6 && (x >= 6.0 && x < 210.0 || x >= this.rx() && x < this.rx() + 160);
   }

   private VehicleMarkings.Marking current() {
      return this.selected >= 0 && this.selected < this.working.size() ? this.working.get(this.selected) : this.brush;
   }

   private void change(VehicleMarkings.Marking m) {
      if (this.selected >= 0 && this.selected < this.working.size()) {
         this.push();
         this.working.set(this.selected, m);
      }

      this.brush = m.at(0, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F);
   }

   private void push() {
      this.undo.push(List.copyOf(this.working));
      if (this.undo.size() > 64) {
         this.undo.removeLast();
      }

      this.redo.clear();
   }

   private static String tr(String key, Object... args) {
      return Component.translatable("screen.ivf.markings." + key, args).getString();
   }

   private long price() {
      return Math.max(0L, number("price", 0L));
   }

   private long cost() {
      return this.price() * VehicleMarkings.added(this.original, this.working);
   }

   public void render(GuiGraphics g, int mx, int my, float partial) {
      if (this.vehicle.isRemoved()) {
         this.onClose();
      } else {
         this.turning();
         this.spots.clear();
         this.tip = null;
         float s = this.scale();
         this.vmx = (int)(mx / s);
         this.vmy = (int)(my / s);
         g.pose().pushPose();
         g.pose().scale(s, s, 1.0F);
         VehicleMarkings.Marking cur = this.current();
         int w = this.vw();
         int h = this.vh();
         g.fill(0, 0, w, 28, -1509620217);
         g.fill(0, 28, w, 29, -670639);
         this.button(g, 6, 4, 54, 20, "‹ " + tr("back"), false, a -> this.leave());
         this.text(g, tr("title"), 68, 1, 200, 26, -1, 8.0F, -670639);
         long money = number("money", -1L);
         if (money >= 0L) {
            this.text(g, "$ " + dollars(money), w - 210, 1, 200, 26, 1, 7.5F, -1);
         }

         int x = 6;
         int y = 34;
         plate(g, x, y, 204, h - 6 - y, -938865650, -13748414);
         this.text(g, tr(this.selected >= 0 ? "editing" : "brush"), x + 7, y + 3, 150, 14, -1, 6.5F, -670639);
         y += 20;
         g.fill(x + 6, y, x + 204 - 64, y + 20, -536870912);
         outline(g, x + 6, y, 134, 20, -13748414);
         picture(g, cur.text(), cur.frame(), cur.color(), x + 9, y + 2, 128, 16);
         this.button(g, x + 204 - 60, y, 26, 20, "‹", false, a -> this.erase());
         this.button(g, x + 204 - 32, y, 26, 20, "X", false, a -> this.change(this.current().withText("")));
         y += 24;
         int tw = 27;

         for (int i = 0; i < 7; i++) {
            int n = i;
            int tx = x + 6 + i * tw;
            this.button(g, tx, y, tw - 2, 15, i < 3 ? TABS[i] : "", this.tab == i, a -> this.tab = n);
            if (i >= 3) {
               picture(g, SETS[i].substring(i == 3 ? 3 : 0, i == 3 ? 4 : 1), 0, this.tab == i && i < 5 ? 16106577 : 16777215, tx + 4, y + 2, tw - 10, 11);
            }
         }

         y += 18;
         String set = SETS[this.tab];
         int cell = 19;
         int cols = 10;

         for (int ix = 0; ix < set.length(); ix++) {
            char ch = set.charAt(ix);
            int cx = x + 7 + ix % cols * cell;
            int cy = y + ix / cols * cell;
            boolean over = this.hover(cx, cy, cell - 1, cell - 1);
            g.fill(cx, cy, cx + cell - 1, cy + cell - 1, over ? -870504912 : -1206906090);
            if (over) {
               outline(g, cx, cy, cell - 1, cell - 1, -670639);
            }

            picture(g, String.valueOf(ch), 0, VehicleMarkings.COLOURED.indexOf(ch) >= 0 ? 16777215 : readable(cur.color()), cx + 3, cy + 3, cell - 7, cell - 7);
            if (over) {
               String key = VehicleMarkings.nameKey(ch);
               if (key != null) {
                  this.tip = Component.translatable(key).getString();
               }
            }

            this.spots.add(new MarkingScreen.Spot(cx, cy, cell - 1, cell - 1, a -> this.glyph(ch)));
         }

         y += 4 * cell + 5;
         this.label(g, "frame", x, y, 16);

         for (int i = 0; i < 6; i++) {
            int bx = x + 58 + i * 23;
            int frameIdx = i;
            this.button(g, bx, y, 21, 16, i == 0 ? "—" : "", cur.frame() == i, a -> this.change(this.current().withFrame(frameIdx)));
            if (i > 0) {
               picture(g, "", i, 16777215, bx + 4, y + 2, 13, 12);
            }
         }

         y += 20;
         this.label(g, "paint", x, y, 13);

         for (int ixx = 0; ixx < VehicleMarkings.COLORS.length; ixx++) {
            int c = VehicleMarkings.COLORS[ixx];
            int bx = x + 58 + ixx * 14;
            g.fill(bx, y, bx + 12, y + 13, -13748414);
            g.fill(bx + 1, y + 1, bx + 11, y + 12, 0xFF000000 | c);
            if (cur.color() == c || this.hover(bx, y, 12, 13)) {
               outline(g, bx - 1, y - 1, 14, 15, cur.color() == c ? -670639 : -1);
            }

            this.spots.add(new MarkingScreen.Spot(bx, y, 12, 13, a -> this.change(this.current().withColor(c))));
         }

         y += 18;
         this.slider(g, x, y, 0, "size", tr("metres", String.format(Locale.ROOT, "%.2f", cur.size())), (cur.size() - 0.1875F) / 3.8125F);
         y += 17;
         this.slider(g, x, y, 1, "turn", Math.round(cur.rot()) + "°", (cur.rot() + 180.0F) / 360.0F);
         y += 18;
         this.button(
            g,
            x + 6,
            y,
            192,
            17,
            tr(cur.mirrored() ? "mirror.on" : "mirror.off"),
            cur.mirrored(),
            a -> this.change(this.current().withMirrored(!this.current().mirrored()))
         );
         x = this.rx();
         int var38 = 34;
         plate(g, x, var38, 160, h - 6 - var38, -938865650, -13748414);
         this.text(g, tr("sec.on_vehicle"), x + 7, var38 + 3, 110, 14, -1, 6.5F, -670639);
         this.text(g, this.working.size() + " / 16", x + 160 - 57, var38 + 3, 50, 14, 1, 6.0F, -7563100);
         var38 += 20;

         for (int ixx = 0; ixx < 16; ixx++) {
            int n = ixx;
            int cxx = x + 7 + ixx % 8 * 18;
            int cyx = var38 + ixx / 8 * 18;
            boolean has = ixx < this.working.size();
            g.fill(cxx, cyx, cxx + 17, cyx + 17, has && this.hover(cxx, cyx, 17, 17) ? -870504912 : -1206906090);
            outline(g, cxx, cyx, 17, 17, ixx == this.selected ? -670639 : -13748414);
            if (has) {
               VehicleMarkings.Marking m = this.working.get(ixx);
               picture(g, m.text(), m.frame(), readable(m.color()), cxx + 3, cyx + 3, 11, 11);
               this.spots.add(new MarkingScreen.Spot(cxx, cyx, 17, 17, a -> {
                  this.selected = n;
                  this.brush = this.working.get(n).at(0, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F);
               }));
            }
         }

         var38 += 40;
         int bw = 73;
         this.button(g, x + 6, var38, bw, 16, tr("new"), this.selected < 0, a -> this.selected = -1);
         this.button(g, x + 8 + bw, var38, bw, 16, tr("remove"), false, a -> this.remove());
         var38 += 18;
         this.button(g, x + 6, var38, bw, 16, tr("undo.short"), false, a -> this.undo());
         this.button(g, x + 8 + bw, var38, bw, 16, tr("redo.short"), false, a -> this.redo());
         var38 += 18;
         this.button(g, x + 6, var38, 148, 16, tr("clear"), false, a -> {
            if (!this.working.isEmpty()) {
               this.push();
               this.working.clear();
               this.selected = -1;
            }
         });
         var38 += 20;
         this.text(g, tr("sec.auto"), x + 7, var38, 146, 12, -1, 5.5F, -7563100);
         var38 += 13;
         String[] places = new String[]{"left", "right", "front", "rear", "top"};

         for (int ixxx = 0; ixxx < places.length; ixxx++) {
            int n = ixxx;
            this.button(g, x + 6 + ixxx % 2 * (bw + 2), var38 + ixxx / 2 * 18, ixxx == 4 ? 148 : bw, 16, tr("place." + places[ixxx]), false, a -> this.auto(n));
         }

         int by = h - 6 - 32;
         long p = this.price();
         long cost = this.cost();
         boolean enough = money < 0L || money >= cost;
         if (p > 0L) {
            this.row(g, x, by - 30, tr("price"), "$ " + dollars(p), -7563100);
            this.row(g, x, by - 16, tr("total", VehicleMarkings.added(this.original, this.working)), "$ " + dollars(cost), enough ? -1 : -38050);
         }

         boolean overx = this.hover(x + 6, by, 148, 26);
         plate(g, x + 6, by, 148, 26, enough ? (overx ? -30147 : -103148) : -12958124, enough && overx ? -670639 : -13748414);
         this.text(g, enough ? (cost > 0L ? tr("pay", dollars(cost)) : tr("done")) : tr("poor"), x + 6, by, 148, 26, 0, 7.0F, enough ? -15658735 : -7563100);
         this.spots.add(new MarkingScreen.Spot(x + 6, by, 148, 26, a -> this.done()));
         int mid = (210 + x) / 2;
         this.strip(g, tr(this.price() <= 0L && host == null ? "hint.place" : "hint.orbit"), mid, h - 18, 4.8F, -2826520, x - 6 - 204 - 12);
         if (!this.status.isEmpty()) {
            this.strip(g, this.status, mid, h - 32, 5.5F, -670639, x - 6 - 204 - 12);
         }

         if (this.tip != null) {
            int tlw = Math.round(this.font.width(this.tip) * 0.9F) + 10;
            int tx = Math.min(this.vmx + 8, w - tlw);
            plate(g, tx, this.vmy - 18, tlw, 14, -267381994, -670639);
            this.text(g, this.tip, tx, this.vmy - 18, tlw, 14, 0, 5.5F, -1);
         }

         g.pose().popPose();
      }
   }

   private static String dollars(long v) {
      return String.format(Locale.US, "%,d", v);
   }

   private static int readable(int color) {
      return color == 1711134 ? 6975608 : color;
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

   private void label(GuiGraphics g, String key, int x, int y, int h) {
      this.text(g, tr(key), x + 7, y, 50, h, -1, 5.5F, -7563100);
   }

   private void slider(GuiGraphics g, int x, int y, int which, String key, String value, float share) {
      this.label(g, key, x, y, 13);
      int sx = x + 58;
      int sw = 100;
      g.fill(sx, y + 5, sx + sw, y + 8, -16052976);
      int k = Math.round(Math.max(0.0F, Math.min(1.0F, share)) * sw);
      g.fill(sx, y + 5, sx + k, y + 8, -670639);
      g.fill(sx + k - 2, y + 1, sx + k + 2, y + 12, this.drag != which && !this.hover(sx - 3, y, sw + 6, 13) ? -670639 : -1);
      this.text(g, value, x + 204 - 46, y, 40, 13, 1, 5.5F, -1);
      this.spots.add(new MarkingScreen.Spot(sx - 3, y, sw + 6, 13, a -> {
         this.drag = which;
         this.slide(a);
      }));
   }

   private void button(GuiGraphics g, int x, int y, int w, int h, String label, boolean on, DoubleConsumer click) {
      boolean over = this.hover(x, y, w, h);
      plate(g, x, y, w, h, !on && !over ? -1206906090 : -870504912, !on && !over ? -13748414 : -670639);
      this.text(g, label, x, y, w, h, 0, 5.5F, on ? -670639 : -1);
      this.spots.add(new MarkingScreen.Spot(x, y, w, h, click));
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

   private static void picture(GuiGraphics g, String text, int frame, int color, int x, int y, int w, int h) {
      if (!text.isBlank() || frame != 0) {
         MarkingTextures.Picture p = MarkingTextures.picture(VehicleMarkings.clean(text), frame, color);
         float k = Math.min((float)w / p.width(), (float)h / p.height());
         int dw = Math.max(1, Math.round(p.width() * k));
         int dh = Math.max(1, Math.round(p.height() * k));
         RenderSystem.enableBlend();
         g.blit(p.texture(), x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, 0.0F, 0.0F, p.width(), p.height(), p.width(), p.height());
         RenderSystem.disableBlend();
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
            for (MarkingScreen.Spot p : this.spots) {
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

   private void glyph(char c) {
      VehicleMarkings.Marking cur = this.current();
      boolean coloured = VehicleMarkings.COLOURED.indexOf(c) >= 0;
      boolean had = false;

      for (char k : cur.text().toCharArray()) {
         had |= VehicleMarkings.COLOURED.indexOf(k) >= 0;
      }

      String t = !coloured && !had && !Screen.hasShiftDown() && cur.text().length() < 4 ? cur.text() + c : String.valueOf(c);
      this.change(cur.withText(t));
   }

   private void erase() {
      String t = this.current().text();
      if (!t.isEmpty()) {
         this.change(this.current().withText(t.substring(0, t.length() - 1)));
      }
   }

   private void remove() {
      if (this.selected >= 0 && this.selected < this.working.size()) {
         this.push();
         this.working.remove(this.selected);
         this.selected = -1;
      }
   }

   private void slide(double x) {
      int sx = 64;
      int sw = 100;
      float share = (float)Math.max(0.0, Math.min(1.0, (x - sx) / sw));
      VehicleMarkings.Marking cur = this.current();
      VehicleMarkings.Marking next = this.drag == 0
         ? cur.withSize(Math.round((0.1875F + share * 3.8125F) / 0.0625F) * 0.0625F)
         : cur.withRot(Math.round((share * 360.0F - 180.0F) / 5.0F) * 5);
      if (!next.equals(cur)) {
         this.change(next);
      }
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (key == 256) {
         this.leave();
         return true;
      } else if (key == 259) {
         this.erase();
         return true;
      } else if (key == 261) {
         this.remove();
         return true;
      } else if (Screen.hasControlDown() && key == 90) {
         this.undo();
         return true;
      } else if (Screen.hasControlDown() && key == 89) {
         this.redo();
         return true;
      } else {
         return super.keyPressed(key, scan, mods);
      }
   }

   public boolean charTyped(char c, int mods) {
      String t = this.current().text();
      String next = VehicleMarkings.clean(t + c);
      if (next.length() > t.length()) {
         this.change(this.current().withText(next));
         return true;
      } else {
         return super.charTyped(c, mods);
      }
   }

   private void undo() {
      if (!this.undo.isEmpty()) {
         this.redo.push(List.copyOf(this.working));
         this.working = new ArrayList<>(this.undo.pop());
         this.selected = -1;
      }
   }

   private void redo() {
      if (!this.redo.isEmpty()) {
         this.undo.push(List.copyOf(this.working));
         this.working = new ArrayList<>(this.redo.pop());
         this.selected = -1;
      }
   }

   private void done() {
      long money = number("money", -1L);
      if (money >= 0L && this.cost() > money) {
         this.status = tr("poor");
      } else {
         if (!this.working.equals(this.original)) {
            MarkingNetwork.CHANNEL.sendToServer(new MarkingNetwork.Set(this.vehicle.getId(), List.copyOf(this.working)));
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

   private MarkingScreen.Scene scene() {
      if (!(this.vehicle instanceof VehicleMarkings.Carrier c)) {
         return null;
      } else if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(this.vehicle) instanceof ForgePhysicsModelRenderer fr)) {
         return null;
      } else {
         ForgePhysicsModelRenderer.View view = fr.view(this.vehicle, Minecraft.getInstance().getFrameTime());
         if (view == null) {
            return null;
         } else {
            MarkingSurfaces surfaces = MarkingSurfaces.of(view.assembly(), view.assembly()::bindings);
            LinkedHashMap<String, Integer> index = new LinkedHashMap<>();

            for (int i = 0; i < 16; i++) {
               String id = c.hitMarkBody(i);
               if (id == null) {
                  break;
               }

               index.putIfAbsent(id, i);
            }

            return new MarkingScreen.Scene(surfaces, view.frame().snapshot().bodies(), index);
         }
      }
   }

   private void placeAt(double mx, double my) {
      double[] ray = MarkingClient.ray(mx / this.width * 2.0 - 1.0, 1.0 - my / this.height * 2.0);
      MarkingScreen.Scene s = this.scene();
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
            this.status = Component.translatable("screen.ivf.markings.miss").getString();
         } else {
            this.put(bestBody, best);
         }
      }
   }

   private void auto(int side) {
      MarkingScreen.Scene s = this.scene();
      if (s != null) {
         String hull = null;

         for (Entry<String, Integer> e : s.index().entrySet()) {
            if (e.getValue() == 0) {
               hull = e.getKey();
            }
         }

         if (hull != null) {
            MarkingSurfaces.Hit hit = s.surfaces().spot(hull, side);
            if (hit == null) {
               this.status = Component.translatable("screen.ivf.markings.auto.none").getString();
            } else {
               this.put(0, hit);
            }
         }
      }
   }

   private void put(int body, MarkingSurfaces.Hit hit) {
      this.status = "";
      if (this.selected >= 0 && this.selected < this.working.size()) {
         this.push();
         this.working.set(this.selected, this.working.get(this.selected).at(body, hit.x(), hit.y(), hit.z(), hit.nx(), hit.ny(), hit.nz()));
      } else if (this.brush.visible()) {
         if (this.working.size() >= 16) {
            this.status = Component.translatable("screen.ivf.markings.full").getString();
         } else {
            this.push();
            this.working.add(this.brush.at(body, hit.x(), hit.y(), hit.z(), hit.nx(), hit.ny(), hit.nz()));
            this.selected = this.working.size() - 1;
         }
      }
   }

   private record Scene(MarkingSurfaces surfaces, Map<String, BodyState> bodies, Map<String, Integer> index) {
   }

   private record Spot(int x, int y, int w, int h, DoubleConsumer click) {
   }
}
