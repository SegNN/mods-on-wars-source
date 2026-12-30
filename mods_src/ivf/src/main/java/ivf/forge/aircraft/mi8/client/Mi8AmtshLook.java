package ivf.forge.aircraft.mi8.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.helictl.HelicopterControlState;
import ivf.aircraft.mi8.Mi8Drive;
import ivf.aircraft.mi8.Mi8Stores;
import ivf.aircraft.mi8.Mi8Variant;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.client.Su25EjectionClient;
import ivf.forge.aircraft.helictl.HelicopterControlServer;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.client.IvfClientEvents;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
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
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFWNativeWin32;
import org.lwjgl.system.windows.User32;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Mi8AmtshLook {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.mi8AmtshLook");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID heli;
   private static boolean done;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static final int[] HOME = new int[]{36, 71, 1, 0};
   private static final int[] RCTRL = new int[]{17, 29, 1, 0};
   private static final int[] LCTRL = new int[]{17, 29, 0, 0};
   private static final int[] PGDN = new int[]{34, 81, 1, 0};
   private static final int[] PGUP = new int[]{33, 73, 1, 0};
   private static final int[] SPACE = new int[]{32, 57, 0, 0};
   private static final int[] LALT = new int[]{18, 56, 0, 1};
   private static final int[] DKEY = new int[]{68, 32, 0, 0};
   private static long rocket;
   private static Vec3 rocketFrom;
   private static Vec3 serverAhead;
   private static int flares0;
   private static volatile String keyFail;
   private static IvfClientConfig.FlightMode chosen;

   private Mi8AmtshLook() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("mi8amtsh");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static Mi8Entity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Mi8Entity m && m.getUUID().equals(heli)) {
               return m;
            }
         }

         return null;
      }
   }

   private static Mi8Entity serverHeli(MinecraftServer s) {
      return (Mi8Entity)s.overworld().getEntity(heli);
   }

   private static BodyState root() {
      Mi8Entity a = live();
      return a == null ? null : a.assembly().binding().renderFrame(Minecraft.getInstance().getFrameTime()).snapshot().bodies().get(a.assembly().fuselage().id());
   }

   private static void capture(String name, Minecraft mc) {
      try {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

         try {
            image.writeToFile(output().resolve(name + ".png"));
         } catch (Throwable var6) {
            if (image != null) {
               try {
                  image.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (image != null) {
            image.close();
         }
      } catch (IOException var7) {
         throw new RuntimeException(var7);
      }

      log(name);
   }

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF MI8AMTSH LOOK " + line);
   }

   private static void watch(Vec3 from, Vec3 to) {
      Su25EjectionClient.watch = () -> {
         BodyState r = root();
         return r == null ? null : new Vec3[]{r.worldPoint(from), r.worldPoint(to)};
      };
   }

   private static void shot(String name, Vec3 from, Vec3 to) {
      SCRIPT.add(mc -> {
         watch(from, to);
         wait = ticks + 6;
      });
      SCRIPT.add(mc -> capture(name, mc));
   }

   private static String stores(Mi8Entity e) {
      StringBuilder b = new StringBuilder();

      for (int i = 0; i < e.loadout().stations(); i++) {
         Loadout.Slot s = e.loadout().slot(i);
         b.append(i + 1).append(':').append(s.empty() ? "-" : s.type().id() + "x" + s.rounds()).append(' ');
      }

      return b.toString().trim();
   }

   private static void win(Minecraft mc, int[] k, boolean down) {
      long hwnd = GLFWNativeWin32.glfwGetWin32Window(mc.getWindow().getWindow());
      long l = 1L | (long)k[1] << 16 | (k[2] != 0 ? 16777216L : 0L) | (k[3] != 0 ? 536870912L : 0L) | (down ? 0L : 3221225472L);
      User32.SendMessage(hwnd, (k[3] != 0 ? 260 : 256) + (down ? 0 : 1), k[0], l);
   }

   private static void rebind(Minecraft mc, String name, String key) {
      for (KeyMapping m : mc.options.keyMappings) {
         if (m.getName().equals(name)) {
            m.setKey(InputConstants.getKey(key));
            KeyMapping.resetMapping();
            return;
         }
      }

      throw new IllegalStateException("no key " + name);
   }

   private static double heading(Vec3 d) {
      return Math.toDegrees(Math.atan2(-d.x(), d.z()));
   }

   private static void expect(boolean ok, String what) {
      if (!ok) {
         log("KEY CHECK FAILED: " + what);
         if (keyFail == null) {
            keyFail = what;
         }
      }
   }

   private static String controls(MinecraftServer s) {
      Mi8Entity e = serverHeli(s);
      HelicopterControlState c = HelicopterControlServer.state(e);
      Mi8Drive d = e.drive();
      return String.format(
         Locale.ROOT,
         "engines %s/%s  levers %.2f/%.2f  collective %.2f  cyclic pitch %+.2f roll %+.2f  flares %d",
         d.phase(0),
         d.phase(1),
         c.lever(0),
         c.lever(1),
         c.collective(),
         c.cyclicPitch(),
         c.cyclicRoll(),
         e.weapons().flares()
      );
   }

   private static void build() {
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         server(s -> {
            Mi8Entity e = serverHeli(s);
            e.hang(0, Loadout.Slot.full(StoreCatalog.B_8M1));
            e.hang(1, Loadout.Slot.full(StoreCatalog.B_13L));
            e.hang(2, Loadout.Slot.full(Mi8Stores.UPK_23_250));
            e.hang(3, Loadout.Slot.full(StoreCatalog.FAB_500));
            e.hang(4, Loadout.Slot.full(StoreCatalog.SPPU_22));
            e.hang(5, Loadout.Slot.full(StoreCatalog.B_8M1));
            log("hung: " + stores(e) + String.format(Locale.ROOT, "  mass %.0f kg", e.mass()));
         });
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         Mi8Entity e = live();
         log("client sees: " + (e == null ? "none" : stores(e) + " variant " + e.variant()));
      });
      shot("quarter-left", new Vec3(17.0, 4.5, 15.0), new Vec3(0.0, 2.0, -1.0));
      shot("front", new Vec3(0.0, 3.0, 22.0), new Vec3(0.0, 2.0, -1.0));
      shot("side-left", new Vec3(24.0, 2.5, -1.0), new Vec3(0.0, 2.0, -1.0));
      shot("quarter-right", new Vec3(-17.0, 4.5, 15.0), new Vec3(0.0, 2.0, -1.0));
      shot("rear", new Vec3(-12.0, 6.0, -22.0), new Vec3(0.0, 2.0, -2.0));
      shot("pylons-left", new Vec3(8.0, 1.6, 4.5), new Vec3(3.3, 1.1, -0.7));
      shot("pylons-right", new Vec3(-8.0, 1.6, 4.5), new Vec3(-3.3, 1.1, -0.7));
      shot("pylons-low", new Vec3(6.0, 0.45, 7.0), new Vec3(2.5, 1.2, -0.6));
      SCRIPT.add(mc -> {
         server(s -> {
            ServerPlayer p = (ServerPlayer)s.getPlayerList().getPlayers().get(0);
            if (!serverHeli(s).mount(p, 0)) {
               throw new IllegalStateException("could not take the commander's seat");
            } else {
               serverHeli(s).weapons().select(StoreCatalog.B_8M1);
            }
         });
         Mi8WeaponsClient.scriptedFire = true;
         wait = ticks + 12;
      });
      SCRIPT.add(mc -> {
         Su25EjectionClient.watch = null;
         Mi8Client.inspect = new Vec3[]{new Vec3(14.0, 3.0, -6.0), new Vec3(2.0, 2.0, 12.0)};
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 3;
      });
      SCRIPT.add(mc -> capture("rockets", mc));
      SCRIPT.add(mc -> {
         Mi8WeaponsClient.scriptedFire = false;
         server(s -> log("after the rockets: " + stores(serverHeli(s))));
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> {
         server(s -> serverHeli(s).weapons().select(Mi8Stores.UPK_23_250));
         Mi8WeaponsClient.scriptedFire = true;
         wait = ticks + 8;
      });
      SCRIPT.add(mc -> capture("gun-pod", mc));
      SCRIPT.add(mc -> {
         Mi8WeaponsClient.scriptedFire = false;
         server(s -> log("after the burst: " + stores(serverHeli(s))));
         Mi8Client.inspect = null;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         mc.options.hideGui = false;
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         Mi8Entity e = live();
         log("hud line: " + (e == null ? "none" : String.valueOf(Mi8WeaponsClient.line(e) == null ? "no status" : Mi8WeaponsClient.line(e).getString())));
         capture("commander-hud", mc);
      });
      SCRIPT.add(mc -> server(s -> {
         log("keys before: " + controls(s));
         flares0 = serverHeli(s).weapons().flares();
      }));
      SCRIPT.add(mc -> {
         EnumValue<IvfClientConfig.FlightMode> mode = IvfClientConfig.MI8_FLIGHT_MODE;
         chosen = (IvfClientConfig.FlightMode)mode.get();
         mode.set(IvfClientConfig.FlightMode.REALISTIC);
      });
      SCRIPT.add(mc -> {
         rebind(mc, "key.ivf_helicopter.engine_2", "key.keyboard.home");
         win(mc, HOME, true);
         win(mc, HOME, false);
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> server(s -> {
         log("after Home: " + controls(s));
         Mi8Drive d = serverHeli(s).drive();
         expect(d.phase(0) != Mi8Drive.Phase.OFF, "Home starts the engines (both switches on Home)");
      }));
      SCRIPT.add(mc -> rebind(mc, "key.ivf_helicopter.engine_2", "key.keyboard.end"));
      SCRIPT.add(mc -> {
         win(mc, RCTRL, true);
         expect(Screen.hasControlDown(), "the test holds Ctrl as Windows does");
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> {
         win(mc, RCTRL, false);
         wait = ticks + 10;
      });
      SCRIPT.add(mc -> server(s -> {
         log("after Right Ctrl: " + controls(s));
         expect(serverHeli(s).weapons().flares() < flares0, "Right Ctrl drops flares");
      }));
      SCRIPT.add(mc -> {
         win(mc, LCTRL, true);
         wait = ticks + 15;
      });
      SCRIPT.add(mc -> server(s -> {
         log("Left Ctrl held: " + controls(s));
         expect(HelicopterControlServer.state(serverHeli(s)).collective() < 0.2, "Left Ctrl lowers the collective");
      }));
      SCRIPT.add(mc -> {
         win(mc, LCTRL, false);
         win(mc, PGDN, true);
         wait = ticks + 50;
      });
      SCRIPT.add(mc -> server(s -> {
         log("Page Down held: " + controls(s));
         expect(HelicopterControlServer.state(serverHeli(s)).lever(0) < 0.1, "Page Down takes the levers to idle");
      }));
      SCRIPT.add(mc -> {
         win(mc, PGDN, false);
         win(mc, PGUP, true);
         wait = ticks + 50;
      });
      SCRIPT.add(mc -> server(s -> {
         log("Page Up held: " + controls(s));
         expect(HelicopterControlServer.state(serverHeli(s)).lever(0) > 0.9, "Page Up takes the levers to flight");
      }));
      SCRIPT.add(mc -> {
         win(mc, PGUP, false);
         win(mc, SPACE, true);
         wait = ticks + 15;
      });
      SCRIPT.add(mc -> server(s -> {
         log("Space held: " + controls(s));
         expect(HelicopterControlServer.state(serverHeli(s)).collective() > 0.8, "Space raises the collective");
      }));
      SCRIPT.add(mc -> {
         win(mc, SPACE, false);
         win(mc, LALT, true);
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> {
         for (int n = 0; n < 6; n++) {
            mc.player.turn(0.0, -150.0);
         }

         wait = ticks + 10;
      });
      SCRIPT.add(mc -> server(s -> {
         log("Left Alt held, mouse forward: " + controls(s));
         expect(Math.abs(HelicopterControlServer.state(serverHeli(s)).cyclicPitch()) < 0.1, "Left Alt looks round, the stick stays");
      }));
      SCRIPT.add(mc -> {
         win(mc, LALT, false);
         wait = ticks + 4;
      });
      SCRIPT.add(mc -> {
         for (int n = 0; n < 6; n++) {
            mc.player.turn(0.0, -150.0);
         }

         wait = ticks + 10;
      });
      SCRIPT.add(mc -> server(s -> {
         log("mouse pushed forward 900: " + controls(s));
         expect(HelicopterControlServer.state(serverHeli(s)).cyclicPitch() < -0.9, "the mouse pushes the stick to its stop");
      }));
      SCRIPT.add(mc -> {
         for (int n = 0; n < 12; n++) {
            mc.player.turn(0.0, 150.0);
         }

         wait = ticks + 10;
      });
      SCRIPT.add(mc -> server(s -> log("mouse drawn back 1800: " + controls(s))));
      SCRIPT.add(mc -> {
         if (keyFail != null) {
            throw new IllegalStateException("keys: " + keyFail);
         }
      });
      SCRIPT.add(mc -> {
         win(mc, SPACE, true);
         wait = ticks + 120;
      });
      SCRIPT.add(mc -> {
         win(mc, SPACE, false);
         win(mc, DKEY, true);
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         win(mc, DKEY, false);
         mc.options.hideGui = false;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         server(s -> serverHeli(s).weapons().select(StoreCatalog.B_8M1));
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         Mi8WeaponsClient.scriptedFire = true;
         wait = ticks + 2;
      });
      SCRIPT.add(mc -> {
         server(s -> {
            Mi8Entity e = serverHeli(s);
            rocket = e.weapons().lastLaunch();
            rocketFrom = LaunchedWeapons.position(s.overworld(), rocket);
            BodyState r = e.assembly().owner().physics().state(e.assembly().fuselage());
            serverAhead = r.rotation().rotate(Vec3.Z);
         });
         wait = ticks + 2;
      });
      SCRIPT.add(mc -> {
         Mi8WeaponsClient.scriptedFire = false;
         capture("cockpit-rockets", mc);
         wait = ticks + 8;
      });
      SCRIPT.add(
         mc -> {
            capture("cockpit-rockets-later", mc);
            Mi8Entity e = live();
            Vector3f look = mc.gameRenderer.getMainCamera().getLookVector();
            Vec3 clientAhead = null;

            try {
               BodyState r = e.assembly().owner().physics().state(e.assembly().fuselage());
               clientAhead = r.rotation().rotate(Vec3.Z);
            } catch (RuntimeException var6) {
               log("client fuselage: " + var6);
            }

            Vec3 ca = clientAhead;
            Vec3 lk = new Vec3(look.x(), look.y(), look.z());
            server(
               s -> {
                  Vec3 to = LaunchedWeapons.position(s.overworld(), rocket);
                  Vec3 d = to != null && rocketFrom != null ? to.subtract(rocketFrom) : null;
                  log(
                     String.format(
                        Locale.ROOT,
                        "S-8 in the air: server fuselage heading %.1f, client fuselage heading %s, camera heading %.1f pitch %.1f, rocket heading %s, player yaw %.1f, heli yaw %.1f",
                        heading(serverAhead),
                        ca == null ? "?" : String.format(Locale.ROOT, "%.1f", heading(ca)),
                        heading(lk),
                        Math.toDegrees(Math.asin(lk.y())),
                        d == null
                           ? "?"
                           : String.format(
                              Locale.ROOT, "%.1f (%.0f m, dip %.1f)", heading(d), d.length(), Math.toDegrees(Math.asin(d.y() / Math.max(1.0E-9, d.length())))
                           ),
                        mc.player.getYRot(),
                        e.getYRot()
                     )
                  );
               }
            );
            wait = ticks + 4;
         }
      );
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         server(s -> ((ServerPlayer)s.getPlayerList().getPlayers().get(0)).stopRiding());
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         server(s -> serverHeli(s).wreck().destroy("look", false));
         wait = ticks + 60;
      });
      shot("wreck-burning", new Vec3(17.0, 4.5, 15.0), new Vec3(0.0, 2.0, -1.0));
      SCRIPT.add(mc -> wait = ticks + 500 + 20);
      SCRIPT.add(mc -> {
         server(s -> log("wreck stage: " + serverHeli(s).wreckStage()));
         wait = ticks + 30;
      });
      shot("wreck-blazing", new Vec3(17.0, 4.5, 15.0), new Vec3(0.0, 2.0, -1.0));
      SCRIPT.add(mc -> finish("PASS: Mi-8AMTSh look pictures", mc));
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 6000) {
               throw new IllegalStateException("Mi-8AMTSh look timeout stage " + stage + " step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(10);
               mc.options.simulationDistance().set(8);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(120);
               mc.options.fov().set(70);
               mc.options.bobView().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF Mi-8AMTSh", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-mi8amtsh-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -3; z <= 5; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  Mi8Entity e = Mi8Entity.spawn(level, 0.0, y, 8.0, 180.0F, null, Mi8Variant.AMTSH);
                  if (e == null) {
                     throw new IllegalStateException("Mi-8AMTSh spawn failed");
                  } else {
                     heli = e.getUUID();
                  }
               });
               mc.options.hideGui = true;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 160 && live() != null && root() != null) {
               stage = 3;
            } else if (stage == 3 && ticks >= wait && (action == null || action.isDone())) {
               if (index >= SCRIPT.size()) {
                  return;
               }

               Consumer<Minecraft> step = SCRIPT.get(index++);
               step.accept(mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " step=" + index, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      if (!done) {
         done = true;
         if (chosen != null) {
            IvfClientConfig.MI8_FLIGHT_MODE.set(chosen);
         }

         Su25EjectionClient.watch = null;
         Mi8Client.inspect = null;
         Mi8WeaponsClient.scriptedFire = false;

         try {
            Files.createDirectories(output());
            if (result.startsWith("FAIL")) {
               capture("failure", mc);
            }

            LOG.add(result);
            Files.writeString(output().resolve("log.txt"), String.join("\n", LOG) + "\n");
         } catch (Exception var3) {
            throw new RuntimeException(var3);
         }

         System.out.println("IVF MI8AMTSH LOOK " + result);
         mc.stop();
      }
   }
}
