package ivf.forge.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.IvfClientConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class ClientSettingsScreen extends Screen {
   public static final KeyMapping MENU_KEY = new KeyMapping("key.ivf.menu", KeyConflictContext.IN_GAME, Type.KEYSYM, 85, "key.categories.ivf");
   private static final int WIDTH = 360;
   private static final int ROW = 18;
   private static final int TOP = 26;
   private final Screen parent;
   private final List<ClientSettingsScreen.Row> rows = new ArrayList<>();
   private final List<DashboardSettingsScreen.PixelButton> values = new ArrayList<>();

   public ClientSettingsScreen(Screen parent) {
      super(DashboardStyle.translated("screen.ivf.client.title"));
      this.parent = parent;
   }

   public static void registerConfigScreen() {
      ModLoadingContext.get()
         .registerExtensionPoint(ConfigScreenFactory.class, () -> new ConfigScreenFactory((mc, parent) -> new ClientSettingsScreen(parent)));
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();

         while (MENU_KEY.consumeClick()) {
            if (mc.screen == null && mc.player != null) {
               mc.player.connection.sendCommand("ivf mode");
            }
         }
      }
   }

   private static Component onOff(boolean on) {
      return DashboardStyle.translated("screen.ivf.dashboard." + (on ? "on" : "off"));
   }

   private static Component percent(double value) {
      return DashboardStyle.literal(Math.round(value * 100.0) + " %");
   }

   private static double step(double value, double delta, double min, double max) {
      return Math.max(min, Math.min(max, Math.round((value + delta) * 10.0) / 10.0));
   }

   private void toggle(String label, BooleanValue value) {
      this.rows.add(new ClientSettingsScreen.Row(label, () -> onOff((Boolean)value.get()), () -> value.set(!(Boolean)value.get()), null, true));
   }

   private void stepper(String label, DoubleValue value, double delta, double min, double max, Supplier<Component> shown) {
      this.rows
         .add(
            new ClientSettingsScreen.Row(
               label, shown, () -> value.set(step((Double)value.get(), -delta, min, max)), () -> value.set(step((Double)value.get(), delta, min, max)), false
            )
         );
   }

   private int row() {
      return this.rows.isEmpty() ? 18 : Math.max(16, Math.min(18, (this.height - 8 - 26 - 30) / this.rows.size()));
   }

   private int height() {
      return 26 + this.rows.size() * this.row() + 30;
   }

   private int left() {
      return (this.width - 360) / 2;
   }

   private int top() {
      return (this.height - this.height()) / 2;
   }

   protected void init() {
      this.rows.clear();
      this.values.clear();
      this.toggle("hover_hints", IvfClientConfig.HOVER_HINTS);
      this.toggle("boarding_animation", IvfClientConfig.BOARDING_ANIMATION);
      this.rows.add(new ClientSettingsScreen.Row("boarding_help", () -> onOff((Boolean)IvfClientConfig.BOARDING_HELP.get()), () -> {
         boolean on = !(Boolean)IvfClientConfig.BOARDING_HELP.get();
         IvfClientConfig.BOARDING_HELP.set(on);
         if (on) {
            IvfClientConfig.BOARDING_SEEN.set(List.of());
         }
      }, null, true));
      this.toggle("hit_panel", IvfClientConfig.HIT_PANEL_VISIBLE);
      this.stepper("camera_distance", IvfClientConfig.CHASE_DISTANCE, 0.1, 0.5, 2.5, () -> percent((Double)IvfClientConfig.CHASE_DISTANCE.get()));
      this.toggle("camera_recenter", IvfClientConfig.CHASE_RECENTER);
      this.stepper(
         "camera_recenter_delay",
         IvfClientConfig.CHASE_RECENTER_DELAY,
         0.3,
         0.3,
         10.0,
         () -> DashboardStyle.translated("hud.ivf.seconds", String.format(Locale.ROOT, "%.1f", IvfClientConfig.CHASE_RECENTER_DELAY.get()))
      );
      this.toggle("camera_speed_fov", IvfClientConfig.CHASE_FOV_KICK);
      this.stepper(
         "heat_haze",
         IvfClientConfig.HEAT_HAZE,
         0.25,
         0.0,
         2.0,
         () -> IvfClientConfig.HEAT_HAZE.get() <= 0.0 ? onOff(false) : percent((Double)IvfClientConfig.HEAT_HAZE.get())
      );
      this.stepper("engine_volume", IvfClientConfig.ENGINE_VOLUME, 0.1, 0.0, 2.0, () -> percent((Double)IvfClientConfig.ENGINE_VOLUME.get()));
      this.stepper("weapon_volume", IvfClientConfig.WEAPON_VOLUME, 0.1, 0.0, 2.0, () -> percent((Double)IvfClientConfig.WEAPON_VOLUME.get()));
      this.rows.add(new ClientSettingsScreen.Row("aircraft", null, null, null, false));
      this.stepper(
         "aircraft_mouse_sensitivity",
         IvfClientConfig.AIRCRAFT_MOUSE_SENSITIVITY,
         0.1,
         0.25,
         3.0,
         () -> percent((Double)IvfClientConfig.AIRCRAFT_MOUSE_SENSITIVITY.get())
      );
      this.stepper(
         "aircraft_mouse_smoothing",
         IvfClientConfig.AIRCRAFT_MOUSE_SMOOTHING,
         0.1,
         0.0,
         1.0,
         () -> percent((Double)IvfClientConfig.AIRCRAFT_MOUSE_SMOOTHING.get())
      );
      this.rows
         .add(
            new ClientSettingsScreen.Row(
               "aircraft_flight_mode",
               () -> DashboardStyle.translated(
                  "screen.ivf.client.flight_mode." + ((IvfClientConfig.FlightMode)IvfClientConfig.FLIGHT_MODE.get()).name().toLowerCase(Locale.ROOT)
               ),
               () -> {
                  IvfClientConfig.FlightMode[] m = IvfClientConfig.FlightMode.values();
                  IvfClientConfig.FLIGHT_MODE.set(m[(((IvfClientConfig.FlightMode)IvfClientConfig.FLIGHT_MODE.get()).ordinal() + 1) % m.length]);
               },
               null,
               true
            )
         );
      this.rows
         .add(
            new ClientSettingsScreen.Row(
               "helicopter_flight_mode",
               () -> DashboardStyle.translated(
                  "screen.ivf.client.flight_mode." + ((IvfClientConfig.FlightMode)IvfClientConfig.HELICOPTER_FLIGHT_MODE.get()).name().toLowerCase(Locale.ROOT)
               ),
               () -> {
                  IvfClientConfig.FlightMode[] m = IvfClientConfig.FlightMode.values();
                  IvfClientConfig.HELICOPTER_FLIGHT_MODE
                     .set(m[(((IvfClientConfig.FlightMode)IvfClientConfig.HELICOPTER_FLIGHT_MODE.get()).ordinal() + 1) % m.length]);
               },
               null,
               true
            )
         );
      this.rows
         .add(
            new ClientSettingsScreen.Row(
               "mi8_flight_mode",
               () -> DashboardStyle.translated(
                  "screen.ivf.client.flight_mode." + ((IvfClientConfig.FlightMode)IvfClientConfig.MI8_FLIGHT_MODE.get()).name().toLowerCase(Locale.ROOT)
               ),
               () -> {
                  IvfClientConfig.FlightMode[] m = IvfClientConfig.FlightMode.values();
                  IvfClientConfig.MI8_FLIGHT_MODE.set(m[(((IvfClientConfig.FlightMode)IvfClientConfig.MI8_FLIGHT_MODE.get()).ordinal() + 1) % m.length]);
               },
               null,
               true
            )
         );
      this.stepper(
         "aircraft_aim_sensitivity",
         IvfClientConfig.ARCADE_AIM_SENSITIVITY,
         0.1,
         0.25,
         3.0,
         () -> percent((Double)IvfClientConfig.ARCADE_AIM_SENSITIVITY.get())
      );
      this.stepper(
         "aircraft_aim_smoothing",
         IvfClientConfig.ARCADE_AIM_SMOOTHING,
         0.05,
         0.0,
         0.6,
         () -> DashboardStyle.literal(String.format(Locale.ROOT, "%.2f s", IvfClientConfig.ARCADE_AIM_SMOOTHING.get()))
      );
      this.stepper(
         "aircraft_cockpit_sensitivity",
         IvfClientConfig.ARCADE_COCKPIT_SENSITIVITY,
         0.1,
         0.2,
         2.0,
         () -> percent((Double)IvfClientConfig.ARCADE_COCKPIT_SENSITIVITY.get())
      );
      this.stepper(
         "aircraft_superb_sensitivity",
         IvfClientConfig.SUPERB_MOUSE_SENSITIVITY,
         0.1,
         0.25,
         3.0,
         () -> percent((Double)IvfClientConfig.SUPERB_MOUSE_SENSITIVITY.get())
      );
      this.stepper(
         "aircraft_g_limit",
         IvfClientConfig.ARCADE_G_LIMIT,
         0.5,
         3.0,
         8.0,
         () -> DashboardStyle.literal(String.format(Locale.ROOT, "%.1f g", IvfClientConfig.ARCADE_G_LIMIT.get()))
      );
      int x = this.left() + 360 - 12 - 124;
      int y = this.top() + 26;

      for (int i = 0; i < this.rows.size(); i++) {
         ClientSettingsScreen.Row row = this.rows.get(i);
         int ry = y + i * this.row();
         if (row.heading()) {
            this.values.add(null);
         } else if (row.toggle()) {
            this.values.add(this.button(x, ry, 124, 16, row.value().get(), row.less()));
         } else {
            this.button(x, ry, 20, 16, DashboardStyle.literal("-"), row.less());
            DashboardSettingsScreen.PixelButton label = (DashboardSettingsScreen.PixelButton)this.addRenderableWidget(
               new DashboardSettingsScreen.PixelButton(x + 22, ry, 80, 16, row.value().get(), () -> {})
            );
            label.active = false;
            this.values.add(label);
            this.button(x + 104, ry, 20, 16, DashboardStyle.literal("+"), row.more());
         }
      }

      int by = this.top() + this.height() - 24;
      this.button(
         this.left() + 12,
         by,
         124,
         16,
         DashboardStyle.translated("screen.ivf.dashboard.title"),
         () -> this.minecraft.setScreen(new DashboardSettingsScreen(this))
      );
      this.addRenderableWidget(new DashboardSettingsScreen.PixelButton(this.left() + 360 - 12 - 124, by, 124, 16, DashboardStyle.translated("gui.done"), this::onClose));
   }

   private DashboardSettingsScreen.PixelButton button(int x, int y, int w, int h, Component label, Runnable action) {
      return (DashboardSettingsScreen.PixelButton)this.addRenderableWidget(new DashboardSettingsScreen.PixelButton(x, y, w, h, label, () -> {
         action.run();
         IvfClientConfig.SPEC.save();
         this.refresh();
      }));
   }

   private void refresh() {
      for (int i = 0; i < this.rows.size(); i++) {
         if (this.values.get(i) != null) {
            this.values.get(i).setMessage(this.rows.get(i).value().get());
         }
      }
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
      int x = this.left();
      int y = this.top();
      DashboardStyle.plate(g, x, y, 360, this.height(), 4, true);
      DashboardStyle.inBox(g, this.title, x + 12, y + 6, 336, 16, -1776412, 1, true);

      for (int i = 0; i < this.rows.size(); i++) {
         ClientSettingsScreen.Row row = this.rows.get(i);
         DashboardStyle.inBox(
            g,
            DashboardStyle.translated("screen.ivf.client." + row.label()),
            x + 12,
            y + 26 + i * this.row(),
            row.heading() ? 336 : 206,
            16,
            row.heading() ? -1776412 : -7368817,
            1,
            false
         );
      }

      super.render(g, mouseX, mouseY, partial);
   }

   public void onClose() {
      IvfClientConfig.SPEC.save();
      this.minecraft.setScreen(this.parent);
   }

   public boolean isPauseScreen() {
      return this.parent != null && this.minecraft != null && this.minecraft.level == null;
   }

   private record Row(String label, Supplier<Component> value, Runnable less, Runnable more, boolean toggle) {
      boolean heading() {
         return this.value == null;
      }
   }
}
