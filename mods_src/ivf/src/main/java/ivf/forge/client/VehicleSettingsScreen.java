package ivf.forge.client;

import ivf.forge.IvfClientConfig;
import ivf.forge.vehicle.TrackMode;
import ivf.forge.vehicle.VehicleMode;
import ivf.forge.vehicle.VehicleNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class VehicleSettingsScreen extends Screen {
   private static final int WIDTH = 300;
   private static final int HEIGHT = 172;
   private static final int TAB_HEIGHT = 20;
   private static final int TAB_GAP = 2;
   private static final int CORNER = 4;
   private static final int NAV_X = 10;
   private static final int NAV_Y = 26;
   private static final int NAV_WIDTH = 76;
   private static final int NAV_HEIGHT = 18;
   private static final int NAV_SPACING = 23;
   private static final int DIVIDER_X = 96;
   private static final int LIST_X = 106;
   private static final int LIST_TOP = 26;
   private static final int ROW = 18;
   private static final int CONTROL_WIDTH = 76;
   private static final int CONTROL_HEIGHT = 14;
   private static final float SMALL = 0.85F;
   private static final float TINY = 0.75F;
   private static final int HINTS_Y = 68;
   private static final int SWITCH_WIDTH = 40;
   private VehicleMode saved;
   private TrackMode savedTracks;
   private boolean canEdit;
   private VehicleSettingsScreen.Tab tab = VehicleSettingsScreen.Tab.GENERAL;
   private VehicleSettingsScreen.Page page = VehicleSettingsScreen.Page.SERVER;
   private IvfUiButton generalTab;
   private IvfUiButton guideTab;
   private IvfUiButton clientNav;
   private IvfUiButton serverNav;
   private IvfUiButton mode;
   private IvfUiButton tracks;
   private IvfUiButton hints;
   private DashboardSettingsScreen.PixelButton dashboard;
   private DashboardSettingsScreen.PixelButton client;

   VehicleSettingsScreen(VehicleMode mode, TrackMode tracks, boolean canEdit) {
      super(Component.translatable("screen.ivf.settings.title"));
      this.saved = mode;
      this.savedTracks = tracks;
      this.canEdit = canEdit;
   }

   void update(VehicleMode mode, TrackMode tracks, boolean canEdit) {
      this.saved = mode;
      this.savedTracks = tracks;
      this.canEdit = canEdit;
      this.refresh();
   }

   private int left() {
      return (this.width - 300) / 2;
   }

   private int top() {
      return (this.height - 172 - 20 - 2) / 2 + 20 + 2;
   }

   private static String tr(String key, Object... args) {
      return Component.translatable(key, args).getString();
   }

   private static String name(VehicleMode mode) {
      return tr("screen.ivf.settings.mode." + mode.id());
   }

   private static String description(VehicleMode mode) {
      return tr("screen.ivf.settings.mode." + mode.id() + ".description");
   }

   private static String name(TrackMode mode) {
      return tr("screen.ivf.settings.tracks." + mode.id());
   }

   private static String description(TrackMode mode) {
      return tr("screen.ivf.settings.tracks." + mode.id() + ".description");
   }

   protected void init() {
      int left = this.left();
      int top = this.top();
      int tabWidth = 149;
      this.generalTab = (IvfUiButton)this.addRenderableWidget(new IvfUiButton(left, top - 20 - 2, tabWidth, 20, tr("screen.ivf.settings.tab.general"), true, () -> {
         this.tab = VehicleSettingsScreen.Tab.GENERAL;
         this.refresh();
      }));
      this.guideTab = (IvfUiButton)this.addRenderableWidget(
         new IvfUiButton(left + tabWidth + 2, top - 20 - 2, tabWidth, 20, tr("screen.ivf.settings.tab.guide"), true, () -> {
            this.tab = VehicleSettingsScreen.Tab.GUIDE;
            this.refresh();
         })
      );
      this.clientNav = (IvfUiButton)this.addRenderableWidget(new IvfUiButton(left + 10, top + 26, 76, 18, tr("screen.ivf.settings.client"), true, () -> {
         this.page = VehicleSettingsScreen.Page.CLIENT;
         this.refresh();
      }));
      this.serverNav = (IvfUiButton)this.addRenderableWidget(new IvfUiButton(left + 10, top + 26 + 23, 76, 18, tr("screen.ivf.settings.server"), true, () -> {
         this.page = VehicleSettingsScreen.Page.SERVER;
         this.refresh();
      }));
      int controlX = left + 300 - 12 - 8 - 76;
      this.mode = (IvfUiButton)this.addRenderableWidget(new IvfUiButton(controlX, top + 26 + 2, 76, 14, "", true, this::next));
      this.tracks = (IvfUiButton)this.addRenderableWidget(new IvfUiButton(controlX, top + 26 + 18 + 2, 76, 14, "", true, this::nextTracks));
      this.dashboard = (DashboardSettingsScreen.PixelButton)this.addRenderableWidget(
         new DashboardSettingsScreen.PixelButton(
            left + 106,
            top + 26 + 22,
            176,
            18,
            DashboardStyle.translated("screen.ivf.dashboard.title"),
            () -> this.minecraft.setScreen(new DashboardSettingsScreen(this))
         )
      );
      this.client = (DashboardSettingsScreen.PixelButton)this.addRenderableWidget(
         new DashboardSettingsScreen.PixelButton(
            left + 106,
            top + 26 + 44,
            176,
            18,
            DashboardStyle.translated("screen.ivf.client.title"),
            () -> this.minecraft.setScreen(new ClientSettingsScreen(this))
         )
      );
      this.hints = (IvfUiButton)this.addRenderableWidget(new IvfUiButton(controlX + 76 - 40, top + 26 + 68 + 2, 40, 14, "", true, () -> {
         IvfClientConfig.HOVER_HINTS.set(!(Boolean)IvfClientConfig.HOVER_HINTS.get());
         this.refresh();
      }));
      this.refresh();
   }

   private void next() {
      if (this.canEdit) {
         VehicleMode other = this.saved == VehicleMode.ARCADE ? VehicleMode.REALISTIC : VehicleMode.ARCADE;
         VehicleNetwork.CHANNEL.sendToServer(new VehicleNetwork.SetMode(other.ordinal()));
      }
   }

   private void nextTracks() {
      if (this.canEdit) {
         VehicleNetwork.CHANNEL.sendToServer(new VehicleNetwork.SetTracks(this.savedTracks.chain() ? TrackMode.SIMPLE.ordinal() : TrackMode.CHAIN.ordinal()));
      }
   }

   private void refresh() {
      if (this.mode != null) {
         this.generalTab.setChosen(this.tab == VehicleSettingsScreen.Tab.GENERAL);
         this.guideTab.setChosen(this.tab == VehicleSettingsScreen.Tab.GUIDE);
         this.clientNav.visible = this.serverNav.visible = this.tab == VehicleSettingsScreen.Tab.GENERAL;
         this.clientNav.setChosen(this.page == VehicleSettingsScreen.Page.CLIENT);
         this.serverNav.setChosen(this.page == VehicleSettingsScreen.Page.SERVER);
         this.mode.visible = this.tracks.visible = this.tab == VehicleSettingsScreen.Tab.GENERAL && this.page == VehicleSettingsScreen.Page.SERVER;
         this.dashboard.visible = this.client.visible = this.hints.visible = this.tab == VehicleSettingsScreen.Tab.GENERAL
            && this.page == VehicleSettingsScreen.Page.CLIENT;
         this.hints.setLabel(tr("screen.ivf.settings.switch." + (IvfClientConfig.HOVER_HINTS.get() ? "on" : "off")));
         this.mode.active = this.canEdit;
         this.mode.setLabel(name(this.saved));
         this.mode.setTooltip(Tooltip.create(Component.literal(description(this.saved))));
         this.tracks.active = this.canEdit;
         this.tracks.setLabel(name(this.savedTracks));
         this.tracks.setTooltip(Tooltip.create(Component.literal(description(this.savedTracks))));
      }
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      int left = this.left();
      int top = this.top();
      boolean arcadeMode = this.saved == VehicleMode.ARCADE;
      IvfUi.panel(g, left, top, 300, 172, 4, -1728053248, -1275068417);
      int right = left + 300 - 12 - 8;
      if (this.tab == VehicleSettingsScreen.Tab.GENERAL) {
         g.fill(left + 96, top + 22, left + 96 + 1, top + 172 - 22, -1);
         int listWidth = 182;
         if (this.page == VehicleSettingsScreen.Page.SERVER) {
            for (int i = 0; i < 4; i++) {
               IvfUi.pixelPanel(g, left + 106 - 4, top + 26 + 18 * i, listWidth + 8, 16, 2, 1493172224);
            }

            this.row(g, tr("screen.ivf.settings.row.mode"), left, top, 0);
            this.row(g, tr("screen.ivf.settings.row.tracks"), left, top, 1);
            this.row(g, tr("screen.ivf.settings.row.climb"), left, top, 2);
            IvfUi.textRight(
               g,
               this.font,
               tr(arcadeMode ? "screen.ivf.settings.climb.arcade" : "screen.ivf.settings.climb.realistic"),
               right,
               top + 26 + 36 + 5,
               -1,
               0.85F
            );
            this.row(g, tr("screen.ivf.settings.row.speed"), left, top, 3);
            IvfUi.textRight(
               g,
               this.font,
               tr(arcadeMode ? "screen.ivf.settings.speed.arcade" : "screen.ivf.settings.speed.realistic"),
               right,
               top + 26 + 54 + 5,
               -1,
               0.85F
            );
            IvfUi.paragraph(g, this.font, description(this.saved), left + 106, top + 26 + 72 + 4, listWidth, 3, -5921371, 0.75F);
            IvfUi.paragraph(
               g,
               this.font,
               description(this.savedTracks),
               left + 106,
               top + 26 + 72 + 32,
               listWidth,
               3,
               this.savedTracks.chain() ? -8090 : -5921371,
               0.75F
            );
         } else {
            IvfUi.text(g, this.font, tr("screen.ivf.settings.client.heading"), left + 106, top + 26 + 4, -1, 0.85F);
            IvfUi.pixelPanel(g, left + 106 - 4, top + 26 + 68, listWidth + 8, 16, 2, 1493172224);
            IvfUi.text(g, this.font, IvfUi.fit(this.font, tr("screen.ivf.client.hover_hints"), 126, 0.85F), left + 106, top + 26 + 68 + 5, -1, 0.85F);
            IvfUi.paragraph(g, this.font, tr("screen.ivf.settings.client.note"), left + 106, top + 26 + 68 + 18 + 4, listWidth, 3, -5921371, 0.75F);
         }
      } else {
         int x = left + 24;
         int w = 252;
         this.preview(g, x, top + 26, w, 92, arcadeMode);
         IvfUi.text(g, this.font, tr(arcadeMode ? "screen.ivf.settings.guide.arcade" : "screen.ivf.settings.guide.realistic"), x, top + 124, -1, 0.75F);
      }

      boolean local = this.tab == VehicleSettingsScreen.Tab.GENERAL && this.page == VehicleSettingsScreen.Page.CLIENT;
      IvfUi.text(
         g,
         this.font,
         tr(local ? "screen.ivf.settings.footer.client" : (this.canEdit ? "screen.ivf.settings.footer.saved" : "screen.ivf.settings.footer.operator")),
         left + 12,
         top + 172 - 14,
         !local && !this.canEdit ? -8090 : -5921371,
         0.75F
      );
      super.render(g, mouseX, mouseY, partialTick);
   }

   private void row(GuiGraphics g, String name, int left, int top, int index) {
      IvfUi.text(g, this.font, IvfUi.fit(this.font, name, 90, 0.85F), left + 106, top + 26 + 18 * index + 5, -1, 0.85F);
   }

   private void preview(GuiGraphics g, int x, int y, int w, int h, boolean arcadeMode) {
      IvfUi.panel(g, x, y, w, h, 3, -1291845632, 1509949439);
      int radius = 11;
      int rise = 32;
      int ground = y + h - 14;
      int face = x + w / 2;
      int top = ground - rise;
      g.fill(x + 8, ground, x + w - 8, ground + 1, -7566196);
      g.fill(face, top, x + w - 8, ground, -10855846);
      g.fill(face, top, x + w - 8, top + 1, -7566196);
      if (!arcadeMode) {
         for (int px = x + 14; px < face - radius * 2 - 4; px += 7) {
            g.fill(px, ground - radius, px + 2, ground - radius + 2, -7566196);
         }

         this.wheel(g, face - radius, ground - radius, radius, -1);
      } else {
         int endX = face + 28;
         int endY = ground - radius - rise;

         for (int i = 0; i <= 18; i++) {
            double t = i / 18.0;
            double s = smooth((t - 0.3) / 0.7);
            int px = (int)Math.round(x + 14 + t * (endX - (x + 14)));
            int py = (int)Math.round(ground - radius - rise * s);
            g.fill(px, py, px + 2, py + 2, -7566196);
         }

         double t = 0.62;
         double s = smooth((t - 0.3) / 0.7);
         this.wheel(g, (int)Math.round(x + 14 + t * (endX - (x + 14))), (int)Math.round(ground - radius - rise * s), radius, 1728053247);
         this.wheel(g, endX, endY, radius, -1);
      }
   }

   private void wheel(GuiGraphics g, int cx, int cy, int radius, int color) {
      IvfUi.disc(g, cx, cy, radius, color);
      IvfUi.disc(g, cx, cy, 4, -16777216);
   }

   private static double smooth(double t) {
      double c = Math.max(0.0, Math.min(1.0, t));
      return c * c * (3.0 - 2.0 * c);
   }

   public boolean isPauseScreen() {
      return false;
   }

   private static enum Page {
      CLIENT,
      SERVER;
   }

   private static enum Tab {
      GENERAL,
      GUIDE;
   }
}
