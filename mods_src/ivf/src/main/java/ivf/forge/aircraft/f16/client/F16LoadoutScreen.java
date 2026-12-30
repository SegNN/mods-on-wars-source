package ivf.forge.aircraft.f16.client;

import ivf.aircraft.f16.F16Aircraft;
import ivf.aircraft.f16.F16Loadout;
import ivf.aircraft.preflight.F16StoresCategory;
import ivf.aircraft.stores.Loadout;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.forge.aircraft.loadout.StoreItem;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public final class F16LoadoutScreen extends Screen {
   private static final int WIDTH = 420;
   private static final int HEIGHT = 214;
   private static final int NAME = 34;
   private static final int MASS = 220;
   private static final int RIGHT = 232;
   private static final int RIGHT_WIDTH = 180;
   private static final int PANEL = -1342177280;
   private static final int OUTLINE = -1275068417;
   private static final int TEXT = -1;
   private static final int DIM = -5921371;
   private static final int WARNING = -8090;
   private static final int DANGER = -43691;
   private final F16Entity entity;

   F16LoadoutScreen(F16Entity entity) {
      super(Component.translatable("screen.ivf_f16.loadout.title"));
      this.entity = entity;
   }

   private static String tr(String key, Object... args) {
      return Component.translatable(key, args).getString();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void tick() {
      if (this.entity.isRemoved()) {
         this.onClose();
      }
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      F16Loadout loadout = this.entity.loadout();
      F16Aircraft aircraft = this.entity.assembly().aircraft();
      double base = aircraft.totalMass() - loadout.storesMass();
      BodyState root = this.entity.assembly().fuselagePose();
      Vec3 c = root.rotation().conjugate().rotate(aircraft.centerOfMass().subtract(root.position()));
      double m = aircraft.totalMass();
      double st = loadout.storesMass();
      Vec3 baseCentre = c.multiply(m).subtract(loadout.firstMoment()).multiply(1.0 / (m - st));
      F16Loadout.Report report = loadout.report(base, baseCentre);
      int left = (this.width - 420) / 2;
      int top = (this.height - 214) / 2;
      g.fill(left, top, left + 420, top + 214, -1342177280);
      g.fill(left, top, left + 420, top + 1, -1275068417);
      g.fill(left, top + 214 - 1, left + 420, top + 214, -1275068417);
      g.fill(left, top, left + 1, top + 214, -1275068417);
      g.fill(left + 420 - 1, top, left + 420, top + 214, -1275068417);
      g.drawString(this.font, tr("screen.ivf_f16.loadout.title"), left + 8, top + 7, -1);
      int y = top + 22;
      int nameX = left + Math.max(34, 8 + this.font.width(tr("screen.ivf.loadout.station")) + 6);
      g.drawString(this.font, tr("screen.ivf.loadout.station"), left + 8, y, -5921371);
      g.drawString(this.font, tr("screen.ivf.loadout.store"), nameX, y, -5921371);
      g.drawString(this.font, tr("screen.ivf.loadout.mass"), left + 220 - this.font.width(tr("screen.ivf.loadout.mass")), y, -5921371);

      for (int i = 0; i < 9; i++) {
         y = top + 34 + i * 13;
         Loadout.Slot slot = loadout.slot(i);
         g.drawString(this.font, Integer.toString(i + 1), left + 12, y, -1);
         String name = slot.empty() ? tr("screen.ivf.loadout.none") : tr(StoreItem.key(slot.type()));
         if (!slot.empty() && slot.type().rounds() >= 1 && slot.rounds() == 0) {
            name = tr("screen.ivf_f16.loadout.empty_rail", name);
         }

         String mass = slot.empty() ? "" : String.format(Locale.ROOT, "%.0f", loadout.stationMass(i));
         String fuel = !slot.empty() && slot.type().fuelLitres() > 0.0 ? String.format(Locale.ROOT, " %.0f", slot.fuel()) : "";
         int room = left + 220 - nameX - this.font.width(mass) - 6;
         g.drawString(this.font, this.font.plainSubstrByWidth(name, room - this.font.width(fuel)) + fuel, nameX, y, slot.empty() ? -5921371 : -1);
         if (!slot.empty()) {
            g.drawString(this.font, mass, left + 220 - this.font.width(mass), y, -1);
         }
      }

      int x = left + 232;
      y = top + 22;
      y = this.lines(g, tr("screen.ivf.loadout.total"), x, y, -5921371);
      y = this.lines(g, String.format(Locale.ROOT, "%.0f / %.0f kg", report.totalMass(), 19187.0), x, y, report.overweight() ? -43691 : -1);
      y = this.lines(g, tr("screen.ivf.loadout.stores", String.format(Locale.ROOT, "%.0f", st)), x, y, -5921371) + 4;
      y = this.lines(g, tr("screen.ivf.loadout.cg"), x, y, -5921371);
      y = this.lines(g, tr("screen.ivf.loadout.forward", String.format(Locale.ROOT, "%+.1f", report.forwardShift() * 100.0)), x, y, -1);
      y = this.lines(g, tr("screen.ivf.loadout.lateral", String.format(Locale.ROOT, "%+.1f", report.lateralShift() * 100.0)), x, y, -1) + 4;

      int colour = switch (report.asymmetry()) {
         case NONE -> -1;
         case WARNING -> -8090;
         case SEVERE -> -43691;
      };
      y = this.lines(g, tr("screen.ivf.loadout.roll"), x, y, -5921371);
      y = this.lines(
            g,
            tr(
               report.rollingMoment() >= 0.0 ? "screen.ivf.loadout.roll_left" : "screen.ivf.loadout.roll_right",
               String.format(Locale.ROOT, "%.0f", Math.abs(report.rollingMoment()))
            ),
            x,
            y,
            colour
         )
         + 4;
      F16Network.State shown = this.entity.shown();
      double internal = shown == null ? this.entity.fuel() : shown.fuel();
      y = this.lines(
         g,
         tr("screen.ivf_f16.loadout.fuel", String.format(Locale.ROOT, "%.0f", internal), String.format(Locale.ROOT, "%.0f", report.externalFuel())),
         x,
         y,
         -1
      );
      y = this.lines(g, tr("screen.ivf_f16.loadout.gun", aircraft.gunRounds()), x, y, -1) + 2;
      boolean cat3 = F16StoresCategory.catIII(loadout);
      y = this.lines(g, tr(cat3 ? "cat.ivf.f16.loadout_cat3" : "cat.ivf.f16.loadout_cat1"), x, y, cat3 ? -8090 : -1) + 2;
      if (report.asymmetry() != Loadout.Severity.NONE) {
         y = this.lines(g, tr("screen.ivf.loadout.asymmetry." + report.asymmetry().name().toLowerCase(Locale.ROOT)), x, y, colour);
      }

      if (report.overweight()) {
         this.lines(g, tr("screen.ivf.loadout.overweight"), x, y, -43691);
      }

      List<FormattedCharSequence> help = this.font.split(Component.literal(tr("screen.ivf_f16.loadout.help")), 404);
      int hy = top + 214 - 4 - 10 * help.size();

      for (FormattedCharSequence line : help) {
         g.drawString(this.font, line, left + 8, hy, -5921371);
         hy += 10;
      }

      super.render(g, mouseX, mouseY, partialTick);
   }

   private int lines(GuiGraphics g, String text, int x, int y, int colour) {
      for (FormattedCharSequence line : this.font.split(Component.literal(text), 180)) {
         g.drawString(this.font, line, x, y, colour);
         y += 10;
      }

      return y;
   }
}
