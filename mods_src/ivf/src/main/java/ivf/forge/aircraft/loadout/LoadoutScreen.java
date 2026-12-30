package ivf.forge.aircraft.loadout;

import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.Su25Variant;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class LoadoutScreen extends Screen {
   private static final int WIDTH = 360;
   private static final int HEIGHT = 200;
   private static final int PANEL = -1342177280;
   private static final int OUTLINE = -1275068417;
   private static final int TEXT = -1;
   private static final int DIM = -5921371;
   private static final int WARNING = -8090;
   private static final int DANGER = -43691;
   private final LoadoutNetwork.Show show;
   private final Loadout loadout;
   private final Loadout.Report report;

   LoadoutScreen(LoadoutNetwork.Show show) {
      super(Component.translatable("screen.ivf.loadout.title"));
      this.show = show;
      this.loadout = show.loadout();
      this.report = this.loadout.report(show.baseMass(), show.baseCenter());
   }

   private static String tr(String key, Object... args) {
      return Component.translatable(key, args).getString();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      int left = (this.width - 360) / 2;
      int top = (this.height - 200) / 2;
      g.fill(left, top, left + 360, top + 200, -1342177280);
      g.fill(left, top, left + 360, top + 1, -1275068417);
      g.fill(left, top + 200 - 1, left + 360, top + 200, -1275068417);
      g.fill(left, top, left + 1, top + 200, -1275068417);
      g.fill(left + 360 - 1, top, left + 360, top + 200, -1275068417);
      g.drawString(this.font, tr("screen.ivf.loadout.title"), left + 8, top + 7, -1);
      g.drawString(
         this.font,
         tr("screen.ivf.loadout.variant." + this.loadout.variant().packId()),
         left + 360 - 8 - this.font.width(tr("screen.ivf.loadout.variant." + this.loadout.variant().packId())),
         top + 7,
         -5921371
      );
      int y = top + 22;
      g.drawString(this.font, tr("screen.ivf.loadout.station"), left + 8, y, -5921371);
      g.drawString(this.font, tr("screen.ivf.loadout.store"), left + 46, y, -5921371);
      g.drawString(this.font, tr("screen.ivf.loadout.mass"), left + 196 - this.font.width(tr("screen.ivf.loadout.mass")), y, -5921371);

      for (int i = 0; i < 10; i++) {
         y = top + 34 + i * 13;
         Loadout.Slot slot = this.loadout.slot(i);
         g.drawString(this.font, (i < 5 ? "L " : "R ") + Su25Variant.POINTS[i], left + 8, y, -1);
         String name = slot.empty() ? tr("screen.ivf.loadout.none") : tr(StoreItem.key(slot.type()));
         if (!slot.empty() && slot.type().rounds() > 1) {
            name = name + " " + slot.rounds() + "/" + slot.type().rounds();
         }

         g.drawString(this.font, this.font.plainSubstrByWidth(name, 118), left + 46, y, slot.empty() ? -5921371 : -1);
         if (!slot.empty()) {
            String mass = String.format(Locale.ROOT, "%.0f", slot.mass());
            g.drawString(this.font, mass, left + 196 - this.font.width(mass), y, -1);
         }
      }

      int x = left + 212;
      y = top + 34;
      g.drawString(this.font, tr("screen.ivf.loadout.total"), x, y, -5921371);
      g.drawString(
         this.font,
         String.format(Locale.ROOT, "%.0f / %.0f kg", this.report.totalMass(), this.report.maxTakeoff()),
         x,
         y + 11,
         this.report.overweight() ? -43691 : -1
      );
      g.drawString(this.font, tr("screen.ivf.loadout.stores", String.format(Locale.ROOT, "%.0f", this.loadout.storesMass())), x, y + 22, -5921371);
      y += 40;
      g.drawString(this.font, tr("screen.ivf.loadout.cg"), x, y, -5921371);
      g.drawString(this.font, tr("screen.ivf.loadout.forward", String.format(Locale.ROOT, "%+.1f", this.report.forwardShift() * 100.0)), x, y + 11, -1);
      g.drawString(this.font, tr("screen.ivf.loadout.lateral", String.format(Locale.ROOT, "%+.1f", this.report.lateralShift() * 100.0)), x, y + 22, -1);
      y += 40;

      int colour = switch (this.report.asymmetry()) {
         case NONE -> -1;
         case WARNING -> -8090;
         case SEVERE -> -43691;
      };
      g.drawString(this.font, tr("screen.ivf.loadout.roll"), x, y, -5921371);
      g.drawString(
         this.font,
         tr(
            this.report.rollingMoment() >= 0.0 ? "screen.ivf.loadout.roll_left" : "screen.ivf.loadout.roll_right",
            String.format(Locale.ROOT, "%.0f", Math.abs(this.report.rollingMoment()))
         ),
         x,
         y + 11,
         colour
      );
      if (this.report.asymmetry() != Loadout.Severity.NONE) {
         for (FormattedCharSequence line : this.font
            .split(Component.translatable("screen.ivf.loadout.asymmetry." + this.report.asymmetry().name().toLowerCase(Locale.ROOT)), 140)) {
            y += 10;
            g.drawString(this.font, line, x, y + 12, colour);
         }
      }

      if (this.report.overweight()) {
         g.drawString(this.font, tr("screen.ivf.loadout.overweight"), x, top + 200 - 14, -43691);
      }

      g.drawString(this.font, tr("screen.ivf.loadout.help"), left + 8, top + 200 - 14, -5921371);
      super.render(g, mouseX, mouseY, partialTick);
   }

   LoadoutNetwork.Show snapshot() {
      return this.show;
   }

   @EventBusSubscriber(
      modid = "ivf",
      bus = Bus.MOD,
      value = {Dist.CLIENT}
   )
   public static final class ClientSetup {
      private ClientSetup() {
      }

      @SubscribeEvent
      public static void setup(FMLClientSetupEvent event) {
         LoadoutNetwork.clientReceiver = show -> Minecraft.getInstance().setScreen(new LoadoutScreen(show));
      }
   }
}
