package ivf.forge.client;

import ivf.forge.IvfClientConfig;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class DashboardSettingsScreen extends Screen {
   private static final int WIDTH = 270;
   private static final int HEIGHT = 148;
   private static final Component[] LABELS = new Component[]{
      DashboardStyle.translated("screen.ivf.dashboard.visible"),
      DashboardStyle.translated("screen.ivf.dashboard.scale"),
      DashboardStyle.translated("screen.ivf.dashboard.corner"),
      DashboardStyle.translated("screen.ivf.dashboard.offset_x"),
      DashboardStyle.translated("screen.ivf.dashboard.offset_y")
   };
   private final Screen parent;
   private DashboardSettingsScreen.PixelButton visibility;
   private DashboardSettingsScreen.PixelButton corner;
   private DashboardSettingsScreen.PixelButton scale;
   private DashboardSettingsScreen.PixelButton xOffset;
   private DashboardSettingsScreen.PixelButton yOffset;

   DashboardSettingsScreen(Screen parent) {
      super(DashboardStyle.translated("screen.ivf.dashboard.title"));
      this.parent = parent;
   }

   private int left() {
      return (this.width - 270) / 2;
   }

   private int top() {
      return (this.height - 148) / 2;
   }

   protected void init() {
      int x = this.left() + 146;
      int y = this.top() + 26;
      this.visibility = this.button(
         x,
         y,
         112,
         16,
         DashboardStyle.translated("screen.ivf.dashboard." + (IvfClientConfig.DASHBOARD_VISIBLE.get() ? "on" : "off")),
         () -> IvfClientConfig.DASHBOARD_VISIBLE.set(!(Boolean)IvfClientConfig.DASHBOARD_VISIBLE.get())
      );
      this.scale = this.stepper(
         x,
         y + 18,
         IvfClientConfig.DASHBOARD_SCALE.get() + "x",
         () -> IvfClientConfig.DASHBOARD_SCALE.set(Math.max(1, (Integer)IvfClientConfig.DASHBOARD_SCALE.get() - 1)),
         () -> IvfClientConfig.DASHBOARD_SCALE.set(Math.min(4, (Integer)IvfClientConfig.DASHBOARD_SCALE.get() + 1))
      );
      this.corner = this.button(
         x,
         y + 36,
         112,
         16,
         DashboardStyle.translated(
            "screen.ivf.dashboard.corner." + ((IvfClientConfig.DashboardCorner)IvfClientConfig.DASHBOARD_CORNER.get()).name().toLowerCase(Locale.ROOT)
         ),
         () -> {
            IvfClientConfig.DashboardCorner[] corners = IvfClientConfig.DashboardCorner.values();
            IvfClientConfig.DASHBOARD_CORNER
               .set(corners[(((IvfClientConfig.DashboardCorner)IvfClientConfig.DASHBOARD_CORNER.get()).ordinal() + 1) % corners.length]);
         }
      );
      this.xOffset = this.stepper(
         x,
         y + 54,
         Integer.toString((Integer)IvfClientConfig.DASHBOARD_X.get()),
         () -> IvfClientConfig.DASHBOARD_X.set(Math.max(0, (Integer)IvfClientConfig.DASHBOARD_X.get() - 8)),
         () -> IvfClientConfig.DASHBOARD_X.set(Math.min(2048, (Integer)IvfClientConfig.DASHBOARD_X.get() + 8))
      );
      this.yOffset = this.stepper(
         x,
         y + 72,
         Integer.toString((Integer)IvfClientConfig.DASHBOARD_Y.get()),
         () -> IvfClientConfig.DASHBOARD_Y.set(Math.max(0, (Integer)IvfClientConfig.DASHBOARD_Y.get() - 8)),
         () -> IvfClientConfig.DASHBOARD_Y.set(Math.min(2048, (Integer)IvfClientConfig.DASHBOARD_Y.get() + 8))
      );
      this.button(this.left() + 12, this.top() + 120, 124, 16, DashboardStyle.translated("screen.ivf.dashboard.reset"), () -> {
         IvfClientConfig.DASHBOARD_VISIBLE.set(true);
         IvfClientConfig.DASHBOARD_SCALE.set(2);
         IvfClientConfig.DASHBOARD_CORNER.set(IvfClientConfig.DashboardCorner.BOTTOM_LEFT);
         IvfClientConfig.DASHBOARD_X.set(16);
         IvfClientConfig.DASHBOARD_Y.set(20);
      });
      this.addRenderableWidget(
         new DashboardSettingsScreen.PixelButton(this.left() + 146, this.top() + 120, 112, 16, DashboardStyle.translated("gui.done"), this::onClose)
      );
   }

   private DashboardSettingsScreen.PixelButton stepper(int x, int y, String value, Runnable less, Runnable more) {
      this.button(x, y, 20, 16, DashboardStyle.literal("-"), less);
      DashboardSettingsScreen.PixelButton label = (DashboardSettingsScreen.PixelButton)this.addRenderableWidget(
         new DashboardSettingsScreen.PixelButton(x + 22, y, 68, 16, DashboardStyle.literal(value), () -> {})
      );
      label.active = false;
      this.button(x + 92, y, 20, 16, DashboardStyle.literal("+"), more);
      return label;
   }

   private DashboardSettingsScreen.PixelButton button(int x, int y, int w, int h, Component label, Runnable action) {
      return (DashboardSettingsScreen.PixelButton)this.addRenderableWidget(new DashboardSettingsScreen.PixelButton(x, y, w, h, label, () -> {
         action.run();
         IvfClientConfig.SPEC.save();
         this.refresh();
      }));
   }

   private void refresh() {
      this.visibility.setMessage(DashboardStyle.translated("screen.ivf.dashboard." + (IvfClientConfig.DASHBOARD_VISIBLE.get() ? "on" : "off")));
      this.scale.setMessage(DashboardStyle.literal(IvfClientConfig.DASHBOARD_SCALE.get() + "x"));
      this.corner
         .setMessage(
            DashboardStyle.translated(
               "screen.ivf.dashboard.corner." + ((IvfClientConfig.DashboardCorner)IvfClientConfig.DASHBOARD_CORNER.get()).name().toLowerCase(Locale.ROOT)
            )
         );
      this.xOffset.setMessage(DashboardStyle.literal(Integer.toString((Integer)IvfClientConfig.DASHBOARD_X.get())));
      this.yOffset.setMessage(DashboardStyle.literal(Integer.toString((Integer)IvfClientConfig.DASHBOARD_Y.get())));
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
      int x = this.left();
      int y = this.top();
      DashboardStyle.plate(g, x, y, 270, 148, 4, true);
      DashboardStyle.inBox(g, this.title, x + 12, y + 6, 246, 16, -1776412, 1, true);

      for (int i = 0; i < LABELS.length; i++) {
         DashboardStyle.inBox(g, LABELS[i], x + 12, y + 26 + i * 18, 124, 16, -7368817, 1, false);
      }

      super.render(g, mouseX, mouseY, partial);
   }

   public void onClose() {
      IvfClientConfig.SPEC.save();
      this.minecraft.setScreen(this.parent);
   }

   public boolean isPauseScreen() {
      return false;
   }

   static final class PixelButton extends AbstractButton {
      private final Runnable action;

      PixelButton(int x, int y, int w, int h, Component label, Runnable action) {
         super(x, y, w, h, label);
         this.action = action;
      }

      public void onPress() {
         this.action.run();
      }

      protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
         boolean hover = this.active && this.isHoveredOrFocused();
         DashboardStyle.plate(
            g,
            this.getX(),
            this.getY(),
            this.width,
            this.height,
            3,
            hover ? -9803158 : -11908534,
            hover ? -12698050 : -13619152,
            hover ? -11513776 : -12698050,
            -14277082,
            false
         );
         DashboardStyle.inBox(g, this.getMessage(), this.getX(), this.getY(), this.width, this.height, this.active ? -1776412 : -7368817, 1, true);
      }

      protected void updateWidgetNarration(NarrationElementOutput output) {
         this.defaultButtonNarrationText(output);
      }
   }
}
