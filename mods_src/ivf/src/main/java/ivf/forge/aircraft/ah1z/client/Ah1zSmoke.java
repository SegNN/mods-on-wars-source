package ivf.forge.aircraft.ah1z.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.ah1z.Ah1zStores;
import ivf.aircraft.stores.Loadout;
import ivf.forge.aircraft.ah1z.Ah1zAssembly;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.frame.client.AircraftHitboxRenderer;
import ivf.forge.aircraft.frame.client.AircraftPicking;
import ivf.forge.aircraft.frame.client.MouseAim;
import ivf.forge.aircraft.helictl.client.HelicopterClient;
import ivf.forge.client.CoplanarCullProbe;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.QmpHandheldProbe;
import ivf.humvee.bike.BikeHeadLook;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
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
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Ah1zSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.ah1zSmoke") && !Boolean.getBoolean("ivf.ah1zWeaponsSmoke");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID aircraft;
   private static boolean done;
   private static boolean cullingVerified;
   private static CompletableFuture<Void> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static double angle;

   private Ah1zSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("ah1z");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static Ah1zEntity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Ah1zEntity s && s.getUUID().equals(aircraft)) {
               return s;
            }
         }

         return null;
      }
   }

   private static Ah1zEntity serverAircraft(MinecraftServer s) {
      return (Ah1zEntity)s.overworld().getEntity(aircraft);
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

      LOG.add("picture " + name + ".png");
   }

   private static void stand(Vec3 eye, Vec3 at) {
      Ah1zClient.inspect = null;
      UUID uuid = Minecraft.getInstance().player.getUUID();
      server(s -> {
         Ah1zEntity e = serverAircraft(s);
         BodyState root = e.assembly().owner().physics().state(e.assembly().fuselage());
         Vec3 p = root.worldPoint(eye);
         Vec3 d = root.worldPoint(at).subtract(p).normalized();
         ServerPlayer player = s.getPlayerList().getPlayer(uuid);
         player.getAbilities().flying = true;
         player.onUpdateAbilities();
         float yaw = (float)Math.toDegrees(Math.atan2(-d.x(), d.z()));
         float pitch = (float)Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, d.y()))));
         player.connection.teleport(p.x(), p.y() - player.getEyeHeight(), p.z(), yaw, pitch);
      });
      wait = ticks + 14;
   }

   private static void view(Minecraft mc, Vec3 from, Vec3 to) {
      Ah1zClient.inspect = from == null ? null : new Vec3[]{from, to};
      mc.options.setCameraType(from == null ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
      wait = ticks + 10;
   }

   private static void expect(String what, String door, boolean open) {
      Ah1zEntity e = live();
      int i = e.animations().index(door);
      boolean client = e.animations().target(i);
      double amount = e.animations().amount(i);
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      boolean server = CompletableFuture.<Boolean>supplyAsync(() -> {
         Ah1zEntity se = serverAircraft(s);
         return se.animations().target(se.animations().index(door));
      }, s).join();
      String line = String.format(Locale.ROOT, "%s: %s server %s client %s amount %.2f", what, door, server ? "open" : "shut", client ? "open" : "shut", amount);
      LOG.add(line);
      System.out.println("IVF AH1Z " + line);
      if (server != open || client != open) {
         throw new IllegalStateException(line + ", expected " + (open ? "open" : "shut"));
      }
   }

   private static void hovered(String region) {
      AircraftPicking.Selection s = AircraftPicking.selected();
      String got = s == null ? "nothing" : s.hit().region().id();
      LOG.add("crosshair on " + got);
      System.out.println("IVF AH1Z crosshair on " + got);
      if (!got.equals(region)) {
         throw new IllegalStateException("crosshair on " + got + ", wanted " + region);
      }
   }

   private static void click() {
      KeyMapping.click(Minecraft.getInstance().options.keyUse.getKey());
      wait = ticks + 4;
   }

   private static void mount(int station) {
      SCRIPT.add(mc -> {
         UUID uuid = mc.player.getUUID();
         server(s -> {
            ServerPlayer p = s.getPlayerList().getPlayer(uuid);
            if (p.getVehicle() != null) {
               p.stopRiding();
            }

            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            if (!serverAircraft(s).mount(p, station)) {
               throw new IllegalStateException("mount " + station);
            }
         });
         wait = ticks + 50;
      });
   }

   private static void build() {
      SCRIPT.add(mc -> server(s -> {
         Ah1zEntity e = serverAircraft(s);
         e.hang(0, new Loadout.Slot(Ah1zStores.AIM9, 1, 0.0));
         e.hang(1, new Loadout.Slot(Ah1zStores.HELLFIRE_X4, 4, 0.0));
         e.hang(4, new Loadout.Slot(Ah1zStores.HELLFIRE_X2, 2, 0.0));
         e.hang(5, new Loadout.Slot(Ah1zStores.AIM9, 1, 0.0));
      }));
      SCRIPT.add(mc -> wait = ticks + 20);
      SCRIPT.add(mc -> {
         expect("parked, nobody in", "hatch1", true);
         expect("parked, nobody in", "hatch2", true);
      });
      SCRIPT.add(mc -> stand(new Vec3(20.0, 4.0, -2.0), new Vec3(0.0, 2.6, -2.5)));
      SCRIPT.add(mc -> capture("parked-left", mc));
      SCRIPT.add(mc -> stand(new Vec3(-20.0, 4.0, -2.0), new Vec3(0.0, 2.6, -2.5)));
      SCRIPT.add(mc -> capture("parked-right", mc));
      SCRIPT.add(mc -> stand(new Vec3(1.5, 3.5, 17.0), new Vec3(0.0, 2.4, 0.0)));
      SCRIPT.add(mc -> capture("parked-front", mc));
      SCRIPT.add(mc -> stand(new Vec3(-1.5, 5.0, -28.0), new Vec3(0.0, 3.0, -4.0)));
      SCRIPT.add(mc -> capture("parked-rear", mc));
      SCRIPT.add(mc -> stand(new Vec3(14.0, 9.0, 13.0), new Vec3(0.0, 2.5, -1.5)));
      SCRIPT.add(mc -> capture("parked-overview", mc));
      SCRIPT.add(mc -> stand(new Vec3(4.0, 7.5, 7.5), new Vec3(0.0, 2.6, 3.0)));
      SCRIPT.add(mc -> capture("doors-open", mc));
      SCRIPT.add(mc -> {
         mc.getEntityRenderDispatcher().setRenderHitBoxes(true);
         stand(new Vec3(14.0, 9.0, 13.0), new Vec3(0.0, 2.5, -1.5));
      });
      SCRIPT.add(mc -> capture("f3b-overview", mc));
      SCRIPT.add(mc -> stand(new Vec3(1.0, 22.0, -2.0), new Vec3(0.0, 2.0, -2.2)));
      SCRIPT.add(mc -> capture("f3b-top", mc));
      SCRIPT.add(mc -> stand(new Vec3(6.0, 5.0, -9.0), new Vec3(0.5, 3.8, -12.0)));
      SCRIPT.add(mc -> capture("f3b-tail", mc));
      SCRIPT.add(mc -> stand(new Vec3(-4.5, 3.5, 4.5), new Vec3(0.0, 2.6, 2.6)));
      SCRIPT.add(mc -> {
         if (AircraftHitboxRenderer.draws() == 0L) {
            throw new IllegalStateException("F3+B never drew the AH-1Z's hitboxes");
         } else {
            capture("f3b-cockpits", mc);
            mc.getEntityRenderDispatcher().setRenderHitBoxes(false);
         }
      });
      SCRIPT.add(mc -> {
         mc.options.hideGui = false;
         stand(new Vec3(-2.6, 4.6, 2.4), new Vec3(-0.9, 3.5, 2.4));
      });
      SCRIPT.add(mc -> {
         hovered("canopy/rear");
         capture("door-rear-hover", mc);
         click();
      });
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         expect("clicked the open rear door", "hatch2", false);
         expect("the front door untouched", "hatch1", true);
         wait = ticks + 50;
      });
      SCRIPT.add(mc -> stand(new Vec3(-4.5, 3.5, 4.5), new Vec3(0.0, 2.6, 2.6)));
      SCRIPT.add(mc -> capture("door-rear-shut", mc));
      SCRIPT.add(mc -> stand(new Vec3(-2.6, 3.4, 2.4), new Vec3(-0.4, 3.0, 2.4)));
      SCRIPT.add(mc -> {
         hovered("canopy/rear");
         click();
      });
      SCRIPT.add(mc -> {
         expect("clicked the shut rear door", "hatch2", true);
         wait = ticks + 50;
      });
      if (!Boolean.getBoolean("ivf.qmpHandheldSmoke") && !Boolean.getBoolean("ivf.qmpTextureSmoke")) {
         mount(0);
         SCRIPT.add(mc -> {
            expect("pilot seated", "hatch2", false);
            expect("the gunner's door stays open", "hatch1", true);
            view(mc, null, null);
         });
         SCRIPT.add(mc -> capture("cockpit-pilot", mc));
         SCRIPT.add(mc -> {
            HelicopterClient.freeLook(true);
            mc.player.turn(0.0, 300.0);
            wait = ticks + 10;
         });
         SCRIPT.add(mc -> {
            capture("cockpit-pilot-down", mc);
            mc.player.turn(0.0, -300.0);
            mc.player.turn(-600.0, 0.0);
            wait = ticks + 10;
         });
         SCRIPT.add(mc -> {
            capture("cockpit-pilot-left", mc);

            for (int i = 0; i < 8; i++) {
               mc.player.turn(-400.0, 0.0);
            }

            wait = ticks + 30;
         });
         SCRIPT.add(mc -> {
            BikeHeadLook.Angles h = Ah1zClient.headView();
            String line = String.format(Locale.ROOT, "pilot's head pushed far left: yaw %.1f pitch %.1f (state %.1f)", h.yaw(), h.pitch(), Ah1zClient.lookYaw);
            LOG.add(line);
            System.out.println("IVF AH1Z " + line);
            if (!(Math.abs(h.yaw() + 120.0) > 0.5) && (MouseAim.on() || MouseAim.superb() || Ah1zClient.lookYaw == -120.0F)) {
               capture("cockpit-pilot-left-stop", mc);
               mc.player.turn(800.0, 0.0);
               wait = ticks + 30;
            } else {
               throw new IllegalStateException(line);
            }
         });
         SCRIPT.add(mc -> HelicopterClient.freeLook(false));
         SCRIPT.add(mc -> view(mc, new Vec3(-3.0, 3.6, 2.6), new Vec3(0.0, 2.6, 2.3)));
         SCRIPT.add(mc -> capture("pilot-seated-right", mc));
         mount(1);
         SCRIPT.add(mc -> {
            expect("gunner seated", "hatch1", false);
            expect("pilot out: his door open", "hatch2", true);
            view(mc, null, null);
         });
         SCRIPT.add(mc -> capture("cockpit-gunner", mc));
         SCRIPT.add(mc -> {
            mc.player.turn(0.0, 300.0);
            wait = ticks + 10;
         });
         SCRIPT.add(mc -> {
            capture("cockpit-gunner-down", mc);
            mc.player.turn(0.0, -300.0);
            wait = ticks + 5;
         });
         SCRIPT.add(mc -> {
            mc.player.turn(-400.0, 133.33333333333334);
            wait = ticks + 40;
         });
         SCRIPT.add(mc -> {
            Ah1zAssembly a = live().assembly();
            String line = String.format(Locale.ROOT, "turret after the gunner's look: azimuth %.1f elevation %.1f", a.turretAzimuth(), a.turretElevation());
            LOG.add(line);
            System.out.println("IVF AH1Z " + line);
            if (!(a.turretAzimuth() < 40.0) && !(a.turretElevation() > -10.0)) {
               view(mc, new Vec3(4.0, 1.6, 10.0), new Vec3(0.0, 1.1, 4.3));
            } else {
               throw new IllegalStateException(line);
            }
         });
         SCRIPT.add(mc -> capture("turret-aimed", mc));
         SCRIPT.add(mc -> view(mc, new Vec3(3.0, 3.4, 4.6), new Vec3(0.0, 2.5, 3.6)));
         SCRIPT.add(mc -> capture("gunner-seated-left", mc));
         SCRIPT.add(mc -> server(s -> serverAircraft(s).drive().hold(0.12)));
         SCRIPT.add(mc -> {
            view(mc, new Vec3(16.0, 8.0, 12.0), new Vec3(0.0, 3.0, -1.5));
            wait = ticks + 40;
         });
         SCRIPT.add(mc -> {
            angle = Ah1zModel.rotorAngle(live());
            capture("rotor-slow", mc);
            wait = ticks + 3;
         });
         SCRIPT.add(mc -> {
            double now = Ah1zModel.rotorAngle(live());
            if (Math.abs(now - angle) < 0.001) {
               throw new IllegalStateException("the rotor does not turn at " + live().drive().rotorRpm() + " rpm");
            } else {
               LOG.add(String.format(Locale.ROOT, "rotor at %.0f rpm on the client: turned %.2f rad in 3 ticks", live().drive().rotorRpm(), now - angle));
               server(s -> serverAircraft(s).drive().hold(1.0));
               wait = ticks + 40;
            }
         });
         SCRIPT.add(mc -> {
            if (live().drive().rotorRpm() < 290.0) {
               throw new IllegalStateException("the client's rotor: " + live().drive().rotorRpm());
            } else {
               capture("rotor-full-overview", mc);
               view(mc, new Vec3(-18.0, 4.0, -2.0), new Vec3(0.0, 4.5, -2.0));
            }
         });
         SCRIPT.add(mc -> capture("rotor-full-side", mc));
         SCRIPT.add(mc -> view(mc, new Vec3(5.0, 4.6, -14.0), new Vec3(0.6, 3.96, -12.07)));
         SCRIPT.add(mc -> capture("tail-rotor-spinning", mc));
         SCRIPT.add(mc -> {
            view(mc, null, null);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            wait = ticks + 20;
         });
         SCRIPT.add(mc -> capture("rotor-full-chase", mc));
         SCRIPT.add(mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            wait = ticks + 10;
         });
         SCRIPT.add(mc -> capture("cockpit-gunner-rotor", mc));
         SCRIPT.add(mc -> server(s -> serverAircraft(s).drive().hold(Double.NaN)));
         SCRIPT.add(
            mc -> {
               if (!cullingVerified) {
                  throw new IllegalStateException("door GPU culling probe did not run");
               } else {
                  finish(
                     "PASS: AH-1Z parked, F3+B drawn "
                        + AircraftHitboxRenderer.draws()
                        + " times, doors by clicks, both seats, turret aimed, rotor turning and blurred, door GPU culling regression",
                     mc
                  );
               }
            }
         );
      } else {
         buildQmpTextures();
      }
   }

   private static void buildQmpTextures() {
      mount(0);
      SCRIPT.add(mc -> {
         view(mc, null, null);
         expect("pilot seated", "hatch2", false);
      });
      SCRIPT.add(mc -> capture("cockpit-pilot", mc));
      SCRIPT.add(mc -> view(mc, new Vec3(-3.0, 3.6, 2.6), new Vec3(0.0, 2.6, 2.3)));
      SCRIPT.add(mc -> capture("pilot-seated-right", mc));
      mount(1);
      SCRIPT.add(mc -> {
         view(mc, null, null);
         expect("gunner seated", "hatch1", false);
      });
      SCRIPT.add(mc -> capture("cockpit-gunner", mc));
      SCRIPT.add(mc -> server(s -> serverAircraft(s).drive().hold(0.12)));
      SCRIPT.add(mc -> {
         view(mc, new Vec3(16.0, 8.0, 12.0), new Vec3(0.0, 3.0, -1.5));
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> capture("rotor-slow", mc));
      SCRIPT.add(mc -> {
         server(s -> serverAircraft(s).drive().hold(1.0));
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> capture("rotor-full-overview", mc));
      SCRIPT.add(mc -> server(s -> serverAircraft(s).drive().hold(Double.NaN)));
      if (Boolean.getBoolean("ivf.qmpHandheldSmoke")) {
         SCRIPT.add(mc -> server(s -> {
            ServerPlayer p = s.getPlayerList().getPlayer(mc.player.getUUID());
            p.stopRiding();
         }));
         SCRIPT.add(mc -> {
            view(mc, null, null);
            stand(new Vec3(6.0, 2.5, 10.0), new Vec3(6.0, 2.5, 20.0));
         });

         for (String gun : QmpHandheldProbe.HANDHELDS) {
            SCRIPT.add(mc -> {
               server(s -> s.getPlayerList().getPlayer(mc.player.getUUID()).setItemInHand(InteractionHand.MAIN_HAND, QmpHandheldProbe.item(gun)));
               wait = ticks + 40;
            });
            SCRIPT.add(mc -> {
               try {
                  QmpHandheldProbe.verifyHeld(gun);
               } catch (Exception var3) {
                  throw new IllegalStateException(var3);
               }

               capture("handheld-" + gun, mc);
            });
            SCRIPT.add(mc -> {
               mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               wait = ticks + 12;
            });
            SCRIPT.add(mc -> capture("handheld-" + gun + "-third", mc));
            SCRIPT.add(mc -> {
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               wait = ticks + 12;
            });
         }
      }

      SCRIPT.add(
         mc -> {
            if (!cullingVerified) {
               throw new IllegalStateException("door GPU culling probe did not run");
            } else {
               finish(
                  "PASS: QMP textures, Viper exterior/open and closed doors/both cockpits/rotor, GPU culling negative control"
                     + (
                        Boolean.getBoolean("ivf.qmpHandheldSmoke")
                           ? ", MTS 24: 11 handhelds through the real parser and held first/third person renderer"
                           : ", standalone without MTS"
                     ),
                  mc
               );
            }
         }
      );
   }

   @SubscribeEvent
   public static void rendered(Post event) {
      if (ENABLED && !done && !cullingVerified && stage == 3 && live() != null) {
         try {
            event.getGuiGraphics().flush();
            List<RenderAssembly.Binding> bindings = Ah1zModel.assembly(live()).bindings();
            HashSet<String> doors = new HashSet<>();

            for (RenderAssembly.Binding binding : bindings) {
               String name = binding.model().meshes().get(binding.mesh()).name();
               if (name.equals("hatch1") || name.equals("hatch2")) {
                  if (binding.material().doubleSided()) {
                     throw new IllegalStateException("unculled paired door faces: " + name);
                  }

                  if (doors.isEmpty()) {
                     CoplanarCullProbe.verify(binding.material(), output().resolve("door-culling"));
                  }

                  doors.add(name);
               }
            }

            if (doors.size() != 2) {
               throw new IllegalStateException("expected both door bindings, found " + doors);
            }

            cullingVerified = true;
         } catch (Exception var6) {
            finish("FAIL: " + var6, Minecraft.getInstance());
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;
         Ah1zTssClient.view(false);

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 6000) {
               throw new IllegalStateException("AH-1Z smoke timeout stage " + stage + " step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               if (Boolean.getBoolean("ivf.qmpHandheldSmoke")) {
                  QmpHandheldProbe.verifyModels();
               }

               mc.options.renderDistance().set(5);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF AH-1Z", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-ah1z-" + System.currentTimeMillis(),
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
                     for (int z = -3; z <= 4; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  Ah1zEntity vehicle = Ah1zEntity.spawn(level, 0.0, y, 8.0, 0.0F);
                  if (vehicle == null) {
                     throw new IllegalStateException("AH-1Z spawn failed");
                  } else {
                     aircraft = vehicle.getUUID();
                  }
               });
               mc.options.hideGui = true;
               stage = 2;
               since = ticks;
            } else if (stage == 2 && action.isDone() && ticks - since > 80 && live() != null) {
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
      done = true;
      Ah1zClient.inspect = null;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF AH1Z SMOKE " + result);
      mc.stop();
   }
}
