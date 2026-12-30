package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.IvfClientConfig;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.humvee.light.LightMode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class DriverDashboardSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.dashboardSmoke");
   private static final boolean LIGHTS_FUEL = Boolean.getBoolean("ivf.dashboardSmoke.lightsFuel");
   private static final List<DriverDashboardSmoke.Shot> SHOTS = new ArrayList<>();
   private static int shotIndex;
   private static String pendingShot;
   private static UUID bmp2Id;
   private static final Set<String> captures = new HashSet<>();
   private static final List<String> frames = new ArrayList<>(
      List.of("capture,x_px,y_px,pixel_scale,kmh,rpm,gear,engine,parking,low_range,parking_warning,message,viewport_width,viewport_height,gui_scale")
   );
   private static UUID vehicleId;
   private static CompletableFuture<Void> action;
   private static int ticks;
   private static int stage;
   private static int stageTick;
   private static int grid;
   private static boolean finished;
   private static boolean brightBlink;
   private static boolean darkBlink;

   private DriverDashboardSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.dashboardReport"));
   }

   private static HumveeEntity vehicle() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof HumveeEntity h && h.getUUID().equals(vehicleId)) {
               return h;
            }
         }

         return null;
      }
   }

   private static void next(int s) {
      stage = s;
      stageTick = ticks;
      System.out.println("IVF DASHBOARD stage=" + s);
   }

   private static void key(int code) {
      KeyMapping.click(Type.KEYSYM.getOrCreate(code));
   }

   private static void gridConfig() {
      IvfClientConfig.DASHBOARD_SCALE.set(grid / 4 + 1);
      IvfClientConfig.DASHBOARD_CORNER.set(IvfClientConfig.DashboardCorner.values()[grid % 4]);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > (LIGHTS_FUEL ? 4000 : 1800)) {
               throw new IllegalStateException("Timeout stage=" + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(4);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.options.guiScale().set(2);
               mc.options.languageCode = "ru_ru";
               mc.resizeDisplay();
               mc.getLanguageManager().setSelected("ru_ru");
               mc.reloadResourcePacks();
               IvfClientConfig.DASHBOARD_VISIBLE.set(true);
               IvfClientConfig.DASHBOARD_SCALE.set(2);
               IvfClientConfig.DASHBOARD_CORNER.set(IvfClientConfig.DashboardCorner.BOTTOM_LEFT);
               IvfClientConfig.DASHBOARD_X.set(16);
               IvfClientConfig.DASHBOARD_Y.set(20);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF dashboard acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-dashboard-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1167L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               IntegratedServer server = mc.getSingleplayerServer();
               UUID player = mc.player.getUUID();
               action = CompletableFuture.runAsync(() -> {
                  ServerLevel level = server.overworld();

                  for (int xx = -2; xx <= 2; xx++) {
                     for (int z = -2; z <= 7; z++) {
                        level.getChunk(xx, z);
                     }
                  }

                  int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  HumveeEntity h = HumveeEntity.spawn(level, 0.0, ground + 0.4, 8.0, 0.0F);
                  if (h == null) {
                     throw new IllegalStateException("spawn");
                  } else {
                     vehicleId = h.getUUID();
                     ServerPlayer p = server.getPlayerList().getPlayer(player);
                     p.teleportTo(level, 0.0, ground + 2, 8.0, 0.0F, 0.0F);
                     if (!h.mount(p, 0)) {
                        throw new IllegalStateException("mount driver");
                     }
                  }
               }, server);
               next(2);
            } else if (stage == 2
               && LIGHTS_FUEL
               && vehicle() != null
               && mc.player.getVehicle() == vehicle()
               && vehicle().telemetry != null
               && ticks - stageTick > 50
               && captures.contains("idle")) {
               lightsFuelShots();
               GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1920, 1080);
               next(30);
            } else if (stage == 30 && ticks - stageTick > 10) {
               if (mc.getWindow().getWidth() != 1920 || mc.getWindow().getHeight() != 1080) {
                  throw new IllegalStateException("window " + mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight());
               }

               shotIndex = 0;
               next(31);
            } else if (stage == 31) {
               lightsFuelStep(mc);
            } else if (stage == 2
               && vehicle() != null
               && mc.player.getVehicle() == vehicle()
               && vehicle().telemetry != null
               && ticks - stageTick > 50
               && captures.contains("idle")) {
               mc.setScreen(null);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               mc.options.keyUp.setDown(true);
               next(3);
            } else if (stage == 3 && ticks - stageTick > 110 && captures.contains("driving")) {
               mc.options.keyUp.setDown(false);
               mc.options.keyDown.setDown(true);
               next(4);
            } else if (stage == 4 && Math.abs(vehicle().telemetry.speed()) < 0.35 && ticks - stageTick > 30) {
               mc.options.keyDown.setDown(false);
               key(32);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               next(5);
            } else if (stage == 5 && ticks - stageTick > 25 && vehicle().telemetry.parking()) {
               mc.options.keyUp.setDown(true);
               next(6);
            } else if (stage == 6 && ticks - stageTick > 32 && captures.contains("parking-warning") && brightBlink && darkBlink) {
               mc.options.keyUp.setDown(false);
               key(82);
               next(7);
            } else if (stage == 7 && ticks - stageTick > 30 && captures.contains("reverse")) {
               key(82);
               next(22);
            } else if (stage == 22 && ticks - stageTick > 30 && captures.contains("forward")) {
               key(82);
               key(74);
               next(17);
            } else if (stage == 17 && ticks - stageTick > 50 && captures.contains("reverse-low")) {
               mc.setScreen(new DashboardSettingsScreen(null));
               next(8);
            } else if (stage == 8 && ticks - stageTick > 15 && captures.contains("settings")) {
               Screen screen = mc.screen;
               int x = (screen.width - 270) / 2;
               int y = (screen.height - 148) / 2;
               screen.mouseClicked(x + 248, y + 52, 0);
               if ((Integer)IvfClientConfig.DASHBOARD_SCALE.get() != 3) {
                  throw new IllegalStateException("scale button");
               }

               screen.mouseClicked(x + 202, y + 70, 0);
               if (IvfClientConfig.DASHBOARD_CORNER.get() != IvfClientConfig.DashboardCorner.BOTTOM_RIGHT) {
                  throw new IllegalStateException("corner button");
               }

               mc.screen.onClose();
               next(9);
            } else if (stage == 9 && ticks - stageTick > 15 && captures.contains("scaled-right")) {
               mc.options.guiScale().set(3);
               mc.resizeDisplay();
               next(10);
            } else if (stage == 10 && ticks - stageTick > 15 && captures.contains("gui-scale-3")) {
               DriverDashboard.lastFrame = null;
               mc.options.hideGui = true;
               next(11);
            } else if (stage == 11 && ticks - stageTick > 10) {
               if (DriverDashboard.lastFrame != null) {
                  throw new IllegalStateException("HUD visible with F1");
               }

               mc.options.hideGui = false;
               IvfClientConfig.DASHBOARD_VISIBLE.set(false);
               next(12);
            } else if (stage == 12 && ticks - stageTick > 10) {
               if (DriverDashboard.lastFrame != null) {
                  throw new IllegalStateException("HUD visible when disabled");
               }

               IvfClientConfig.DASHBOARD_VISIBLE.set(true);
               IvfClientConfig.DASHBOARD_SCALE.set(2);
               IvfClientConfig.DASHBOARD_CORNER.set(IvfClientConfig.DashboardCorner.BOTTOM_LEFT);
               mc.options.guiScale().set(2);
               mc.resizeDisplay();
               key(32);
               key(73);
               next(13);
            } else if (stage == 13 && ticks - stageTick > 25 && !vehicle().telemetry.running() && !vehicle().telemetry.parking()) {
               mc.options.keyUp.setDown(true);
               next(14);
            } else if (stage == 14 && ticks - stageTick > 15 && captures.contains("engine-off")) {
               grid = 0;
               gridConfig();
               next(18);
            } else if (stage == 18 && ticks - stageTick > 5 && captures.contains("grid-" + grid)) {
               if (++grid < 16) {
                  gridConfig();
                  next(18);
               } else {
                  mc.options.keyUp.setDown(false);
                  IvfClientConfig.DASHBOARD_SCALE.set(4);
                  IvfClientConfig.DASHBOARD_CORNER.set(IvfClientConfig.DashboardCorner.BOTTOM_RIGHT);
                  GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 640, 480);
                  next(19);
               }
            } else if (stage == 19 && ticks - stageTick > 12 && captures.contains("small-window")) {
               mc.player.connection.sendCommand("ivf mode");
               next(20);
            } else if (stage == 20 && mc.screen instanceof VehicleSettingsScreen && ticks - stageTick > 5) {
               Screen screenx = mc.screen;
               int xx = (screenx.width - 300) / 2;
               int yx = (screenx.height - 194) / 2 + 22;
               screenx.mouseClicked(xx + 45, yx + 35, 0);
               screenx.mouseClicked(xx + 194, yx + 57, 0);
               if (!(mc.screen instanceof DashboardSettingsScreen)) {
                  throw new IllegalStateException("Actual client menu entry failed");
               }

               next(21);
            } else if (stage == 21 && ticks - stageTick > 12 && captures.contains("settings-small")) {
               Screen screenx = mc.screen;
               int xx = (screenx.width - 270) / 2;
               int yx = (screenx.height - 148) / 2;
               GuiEventListener minus = (GuiEventListener)screenx.children().get(1);
               screenx.setFocused(minus);
               screenx.keyPressed(257, 0, 0);
               if ((Integer)IvfClientConfig.DASHBOARD_SCALE.get() == 3 && screenx.getFocused() == minus && screenx.children().get(1) == minus) {
                  screenx.keyPressed(257, 0, 0);
                  if ((Integer)IvfClientConfig.DASHBOARD_SCALE.get() != 2) {
                     throw new IllegalStateException("Repeated keyboard setting change failed");
                  }

                  screenx.mouseClicked(xx + 248, yx + 88, 0);
                  screenx.mouseClicked(xx + 248, yx + 106, 0);
                  if ((Integer)IvfClientConfig.DASHBOARD_X.get() == 24 && (Integer)IvfClientConfig.DASHBOARD_Y.get() == 28) {
                     screenx.mouseClicked(xx + 74, yx + 128, 0);
                     if ((Boolean)IvfClientConfig.DASHBOARD_VISIBLE.get()
                        && (Integer)IvfClientConfig.DASHBOARD_SCALE.get() == 2
                        && IvfClientConfig.DASHBOARD_CORNER.get() == IvfClientConfig.DashboardCorner.BOTTOM_LEFT
                        && (Integer)IvfClientConfig.DASHBOARD_X.get() == 16
                        && (Integer)IvfClientConfig.DASHBOARD_Y.get() == 20) {
                        screenx.onClose();
                        if (!(mc.screen instanceof VehicleSettingsScreen)) {
                           throw new IllegalStateException("Done did not return to client menu");
                        }

                        mc.setScreen(null);
                        IntegratedServer server = mc.getSingleplayerServer();
                        UUID player = mc.player.getUUID();
                        action = CompletableFuture.runAsync(() -> {
                           ServerPlayer p = server.getPlayerList().getPlayer(player);
                           p.stopRiding();
                           HumveeEntity h = (HumveeEntity)server.overworld().getEntity(vehicleId);
                           if (!h.mount(p, 1)) {
                              throw new IllegalStateException("mount passenger");
                           }
                        }, server);
                        next(15);
                        return;
                     }

                     throw new IllegalStateException("Reset failed");
                  }

                  throw new IllegalStateException("Offset controls failed");
               }

               throw new IllegalStateException("Keyboard focus/value lost on setting change");
            } else if (stage == 15 && action.isDone() && vehicle().seat(mc.player) == 1 && ticks - stageTick > 20) {
               if (DriverDashboard.lastFrame != null) {
                  throw new IllegalStateException("Driver HUD shown for passenger");
               }

               key(76);
               next(16);
            } else if (stage == 16 && ticks - stageTick > 10) {
               if (!(mc.screen instanceof AdvancementsScreen)) {
                  throw new IllegalStateException("Vanilla L was suppressed for passenger");
               }

               mc.setScreen(null);
               finish(
                  "PASS: real driving telemetry; parking blink both phases; reverse and forward have no direction banner; reverse/low via native keys; compact native setting buttons + save; GUI scales 2/3; F1, disabled, passenger hidden; stopped engine warning; vanilla L for passenger; all 16 scale/corner combinations; 640x480 fit; actual menu entry/return, keyboard focus, repeated edits, offsets and reset",
                  mc
               );
            }
         } catch (Throwable var8) {
            finish("FAIL: " + var8 + " stage=" + stage, mc);
         }
      }
   }

   private static void lightsFuelShots() {
      LightMode[] modes = LightMode.values();

      for (LightMode mode : modes) {
         for (double fuel : new double[]{1.0, 0.5, 0.14, 0.02}) {
            SHOTS.add(new DriverDashboardSmoke.Shot("lf-" + mode.name().toLowerCase(Locale.ROOT) + "-fuel" + Math.round(fuel * 100.0), 2, 2, mode, fuel, false));
         }
      }

      SHOTS.add(new DriverDashboardSmoke.Shot("lf-off-fuel0", 2, 2, LightMode.OFF, 0.0, false));

      for (int gui = 1; gui <= 4; gui++) {
         for (int scale = 1; scale <= 4; scale++) {
            SHOTS.add(new DriverDashboardSmoke.Shot("lf-gui" + gui + "-dash" + scale, gui, scale, scale % 2 == 0 ? LightMode.HIGH : LightMode.LOW, 0.5, false));
         }
      }

      for (int[] gs : new int[][]{{2, 2}, {4, 4}, {3, 4}, {4, 3}}) {
         SHOTS.add(new DriverDashboardSmoke.Shot("lf-card-gui" + gs[0] + "-dash" + gs[1], gs[0], gs[1], LightMode.LOW, 0.5, false, true));
      }

      SHOTS.add(new DriverDashboardSmoke.Shot("lf-bmp2-fuel60", 2, 2, LightMode.OFF, 0.6, true));
      SHOTS.add(new DriverDashboardSmoke.Shot("lf-bmp2-fuel10", 2, 3, LightMode.OFF, 0.1, true));
   }

   private static void lightsFuelStep(Minecraft mc) {
      if (shotIndex >= SHOTS.size()) {
         finish("PASS: lights/fuel dashboard shots " + SHOTS.size(), mc);
      } else {
         DriverDashboardSmoke.Shot shot = SHOTS.get(shotIndex);
         int t = ticks - stageTick;
         if (t == 1) {
            ControlsHelp.KEY.setDown(shot.card());
            if ((Integer)mc.options.guiScale().get() != shot.gui()) {
               mc.options.guiScale().set(shot.gui());
               mc.resizeDisplay();
            }

            IvfClientConfig.DASHBOARD_SCALE.set(shot.scale());
            IvfClientConfig.DASHBOARD_CORNER.set(IvfClientConfig.DashboardCorner.BOTTOM_LEFT);
            IntegratedServer server = mc.getSingleplayerServer();
            UUID player = mc.player.getUUID();
            boolean tracked = shot.tracked();
            action = CompletableFuture.runAsync(() -> {
               ServerLevel level = server.overworld();
               ServerPlayer p = server.getPlayerList().getPlayer(player);
               if (tracked) {
                  if (bmp2Id == null) {
                     int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 12, 8);
                     Bmp2Entity b = Bmp2Entity.spawn(level, 12.0, ground + 0.6, 8.0, 0.0F);
                     if (b == null) {
                        throw new IllegalStateException("spawn BMP-2");
                     }

                     bmp2Id = b.getUUID();
                  }

                  Bmp2Entity b = (Bmp2Entity)level.getEntity(bmp2Id);
                  if (p.getVehicle() != b) {
                     p.stopRiding();
                     if (!b.mount(p, 0)) {
                        throw new IllegalStateException("mount BMP-2 driver");
                     }
                  }

                  b.setFuelFraction(shot.fuel());
               } else {
                  HumveeEntity h = (HumveeEntity)level.getEntity(vehicleId);
                  h.setFuelFraction(shot.fuel());
                  if (shot.fuel() > 0.0) {
                     h.rig().engine().start();
                  }

                  h.setLightMode(shot.mode());
               }
            }, server);
         } else if (t == 26) {
            mc.setScreen(null);
            pendingShot = shot.name();
         } else {
            if (t > 26 && pendingShot == null) {
               DriverDashboard.Frame f = DriverDashboard.lastFrame;
               if (f == null) {
                  throw new IllegalStateException("no dashboard in " + shot.name());
               }

               if (shot.card() && ControlsHelp.lastCard.isEmpty()) {
                  throw new IllegalStateException("no controls card in " + shot.name());
               }

               ControlsHelp.KEY.setDown(false);
               if (f.lights() != (shot.tracked() ? null : shot.mode())) {
                  throw new IllegalStateException("headlights on the dashboard " + f.lights() + " in " + shot.name());
               }

               if (shot.fuel() > 0.0 && Math.abs(f.fuel() / f.fuelCapacity() - shot.fuel()) > 0.01 || shot.fuel() == 0.0 && f.fuel() >= 1.0E-4) {
                  throw new IllegalStateException("fuel " + f.fuel() + " of " + f.fuelCapacity() + " in " + shot.name());
               }

               Window w = mc.getWindow();
               if (f.x() < 0 || f.y() < 0 || f.x() + 160 * f.scale() > w.getWidth() || f.y() + 74 * f.scale() > w.getHeight()) {
                  throw new IllegalStateException("dashboard outside the window in " + shot.name());
               }

               frames.add(
                  shot.name()
                     + ","
                     + f.x()
                     + ","
                     + f.y()
                     + ","
                     + f.scale()
                     + ","
                     + f.speed()
                     + ","
                     + f.rpm()
                     + ","
                     + f.gear()
                     + ","
                     + f.running()
                     + ","
                     + f.parking()
                     + ","
                     + f.lowRange()
                     + ","
                     + f.parkingWarning()
                     + ","
                     + f.message()
                     + ","
                     + w.getWidth()
                     + ","
                     + w.getHeight()
                     + ","
                     + w.getGuiScale()
               );
               shotIndex++;
               next(31);
            }
         }
      }
   }

   @SubscribeEvent
   public static void lightsFuelFrame(RenderTickEvent e) {
      if (ENABLED && !finished && pendingShot != null && e.phase == Phase.END) {
         try {
            Files.createDirectories(output());
            NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

            try {
               image.writeToFile(output().resolve(pendingShot + ".png"));
            } catch (Throwable var5) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var4) {
                     var5.addSuppressed(var4);
                  }
               }

               throw var5;
            }

            if (image != null) {
               image.close();
            }

            captures.add(pendingShot);
            pendingShot = null;
         } catch (Exception var6) {
            finish("FAIL: " + var6, Minecraft.getInstance());
         }
      }
   }

   @SubscribeEvent
   public static void hiddenFrame(RenderTickEvent e) {
      if (ENABLED && !finished && stage == 11 && ticks - stageTick >= 3 && e.phase == Phase.END && !captures.contains("f1-hidden")) {
         try {
            Files.createDirectories(output());
            NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

            try {
               image.writeToFile(output().resolve("f1-hidden.png"));
            } catch (Throwable var5) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var4) {
                     var5.addSuppressed(var4);
                  }
               }

               throw var5;
            }

            if (image != null) {
               image.close();
            }

            captures.add("f1-hidden");
         } catch (Exception var6) {
            finish("FAIL: " + var6, Minecraft.getInstance());
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void rendered(Post e) {
      if (ENABLED && !finished && Minecraft.getInstance().player != null) {
         DriverDashboard.Frame f = DriverDashboard.lastFrame;
         Minecraft mc = Minecraft.getInstance();

         try {
            if (stage == 2 && ticks - stageTick > 85 && f != null && f.running() && f.speed() == 0) {
               mc.setScreen(null);
               capture("idle", e.getGuiGraphics(), f);
            }

            if (stage == 3 && ticks - stageTick > 90 && f != null && f.speed() > 15 && f.rpm() > 900) {
               capture("driving", e.getGuiGraphics(), f);
            }

            if (stage == 6 && f != null && f.parkingWarning()) {
               if (f.blink()) {
                  brightBlink = true;
               } else {
                  darkBlink = true;
               }

               if (f.blink()) {
                  capture("parking-warning", e.getGuiGraphics(), f);
               }
            }

            if (f != null && (f.message().equals("reverse") || f.message().equals("forward"))) {
               throw new IllegalStateException("Redundant direction banner");
            }

            if (stage == 7 && ticks - stageTick > 12 && f != null && f.gear().equals("R") && !f.lowRange()) {
               if (!f.message().isEmpty()) {
                  throw new IllegalStateException("Reverse created a banner: " + f.message());
               }

               capture("reverse", e.getGuiGraphics(), f);
            }

            if (stage == 22 && ticks - stageTick > 12 && f != null && f.gear().startsWith("D")) {
               if (!f.message().isEmpty()) {
                  throw new IllegalStateException("Forward created a banner: " + f.message());
               }

               capture("forward", e.getGuiGraphics(), f);
            }

            if (stage == 17 && ticks - stageTick > 45 && f != null && f.gear().equals("R") && f.lowRange() && f.message().isEmpty()) {
               capture("reverse-low", e.getGuiGraphics(), f);
            }

            if ((stage == 9 || stage == 10) && ticks - stageTick > 5 && f != null) {
               if (f.scale() != 3) {
                  throw new IllegalStateException("physical pixel scale changed");
               }

               int hotbarLeft = mc.getWindow().getWidth() / 2 - (int)(91.0 * mc.getWindow().getGuiScale());
               if (f.x() < hotbarLeft + 182.0 * mc.getWindow().getGuiScale()
                  && f.x() + 160 * f.scale() > hotbarLeft
                  && f.y() + 74 * f.scale() > mc.getWindow().getHeight() - 44.0 * mc.getWindow().getGuiScale()) {
                  throw new IllegalStateException("hotbar overlap");
               }

               capture(stage == 9 ? "scaled-right" : "gui-scale-3", e.getGuiGraphics(), f);
            }

            if (stage == 14 && f != null && !f.running() && f.rpm() == 0 && f.message().equals("start_engine")) {
               capture("engine-off", e.getGuiGraphics(), f);
            }

            if (stage == 18 && ticks - stageTick > 2 && f != null && f.scale() == grid / 4 + 1) {
               capture("grid-" + grid, e.getGuiGraphics(), f);
            }

            if (stage == 19 && ticks - stageTick > 8 && f != null && mc.getWindow().getWidth() == 640 && mc.getWindow().getHeight() == 480) {
               if (f.scale() != 3 || f.x() < 0 || f.y() < 0 || f.x() + 160 * f.scale() > 640 || f.y() + 74 * f.scale() > 480) {
                  throw new IllegalStateException("Small window overflow");
               }

               capture("small-window", e.getGuiGraphics(), f);
            }
         } catch (Throwable var4) {
            finish("FAIL: " + var4 + " stage=" + stage, mc);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void screen(net.minecraftforge.client.event.ScreenEvent.Render.Post e) {
      if (ENABLED && !finished && (stage == 8 || stage == 21) && e.getScreen() instanceof DashboardSettingsScreen) {
         try {
            capture(stage == 8 ? "settings" : "settings-small", e.getGuiGraphics(), DriverDashboard.lastFrame);
         } catch (Exception var2) {
            finish("FAIL: " + var2, Minecraft.getInstance());
         }
      }
   }

   private static void capture(String name, GuiGraphics g, DriverDashboard.Frame f) throws IOException {
      if (!captures.contains(name)) {
         g.flush();
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

         try {
            image.writeToFile(output().resolve(name + ".png"));
         } catch (Throwable var7) {
            if (image != null) {
               try {
                  image.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }
            }

            throw var7;
         }

         if (image != null) {
            image.close();
         }

         Window w = Minecraft.getInstance().getWindow();
         frames.add(
            name
               + ","
               + f.x()
               + ","
               + f.y()
               + ","
               + f.scale()
               + ","
               + f.speed()
               + ","
               + f.rpm()
               + ","
               + f.gear()
               + ","
               + f.running()
               + ","
               + f.parking()
               + ","
               + f.lowRange()
               + ","
               + f.parkingWarning()
               + ","
               + f.message()
               + ","
               + w.getWidth()
               + ","
               + w.getHeight()
               + ","
               + w.getGuiScale()
         );
         captures.add(name);
      }
   }

   private static void finish(String result, Minecraft mc) {
      finished = true;
      mc.options.keyUp.setDown(false);
      mc.options.keyDown.setDown(false);

      try {
         Files.createDirectories(output());
         Files.writeString(output().resolve("result.txt"), result + "\n");
         Files.write(output().resolve("frames.csv"), frames);
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF DASHBOARD " + result);
      mc.stop();
   }

   private record Shot(String name, int gui, int scale, LightMode mode, double fuel, boolean tracked, boolean card) {
      Shot(String name, int gui, int scale, LightMode mode, double fuel, boolean tracked) {
         this(name, gui, scale, mode, fuel, tracked, false);
      }
   }
}
