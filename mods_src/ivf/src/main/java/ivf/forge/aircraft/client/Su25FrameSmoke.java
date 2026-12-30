package ivf.forge.aircraft.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.forge.ForgeGeometry;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.aircraft.frame.client.AircraftClient;
import ivf.forge.aircraft.frame.client.AircraftHitboxRenderer;
import ivf.forge.aircraft.frame.client.AircraftPicking;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.audio.VehicleAudioClient;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25FrameSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.su25FrameSmoke");
   private static long opened;
   private static long shut;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID aircraft;
   private static boolean done;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();

   private Su25FrameSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("su25-cockpit");
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static Su25Entity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Su25Entity s && s.getUUID().equals(aircraft)) {
               return s;
            }
         }

         return null;
      }
   }

   private static Su25Entity serverAircraft(MinecraftServer s) {
      return (Su25Entity)s.overworld().getEntity(aircraft);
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
   }

   private static void stand(Vec3 eye, Vec3 at) {
      Su25Client.inspect = null;
      UUID uuid = Minecraft.getInstance().player.getUUID();
      server(s -> {
         Su25Entity e = serverAircraft(s);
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
      wait = ticks + 12;
   }

   private static void expect(String what, boolean open) {
      Su25Entity e = live();
      int i = e.animations().index("kabina");
      boolean client = e.animations().target(i);
      double amount = e.animations().amount(i);
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      boolean server = CompletableFuture.<Boolean>supplyAsync(() -> {
         Su25Entity se = serverAircraft(s);
         return se.animations().target(se.animations().index("kabina"));
      }, s).join();
      String line = String.format(Locale.ROOT, "%s: canopy server %s client %s amount %.2f", what, server ? "open" : "shut", client ? "open" : "shut", amount);
      LOG.add(line);
      System.out.println("IVF SU25 FRAME " + line);
      if (server != open || client != open) {
         throw new IllegalStateException("canopy " + what + ": expected " + (open ? "open" : "shut") + ", " + line);
      }
   }

   private static long played(String sound) {
      return VehicleAudioClient.log().stream().filter(l -> l.startsWith("play ") && l.contains(sound)).count();
   }

   private static void click() {
      KeyMapping.click(Minecraft.getInstance().options.keyUse.getKey());
      wait = ticks + 4;
   }

   private static void hovered(String region) {
      AircraftPicking.Selection s = AircraftPicking.selected();
      String got = s == null ? "nothing" : s.hit().region().id();
      LOG.add("crosshair on " + got);
      System.out.println("IVF SU25 FRAME crosshair on " + got);
      if (!got.equals(region)) {
         Minecraft mc = Minecraft.getInstance();
         Su25Entity e = live();
         Map<String, BodyState> poses = e.assembly().binding().renderFrame(1.0).snapshot().bodies();
         BodyState root = poses.get(e.assembly().fuselage().id());
         net.minecraft.world.phys.Vec3 eye = mc.player.getEyePosition(1.0F);
         net.minecraft.world.phys.Vec3 end = eye.add(mc.player.getViewVector(1.0F).scale(mc.player.getEntityReach()));
         Vec3 a = ForgeGeometry.physics(eye);
         Vec3 b = ForgeGeometry.physics(end);
         Quat inverse = root.rotation().conjugate();
         System.out.println("IVF SU25 FRAME ray " + inverse.rotate(a.subtract(root.position())) + " -> " + inverse.rotate(b.subtract(root.position())));

         for (AircraftHitboxes.Hit h : AircraftHitboxes.castAll(e, poses, 1.0, a, b, r -> true)) {
            System.out.println("IVF SU25 FRAME   " + h.region().id() + " " + h.fraction() + " at " + inverse.rotate(h.point().subtract(root.position())));
         }

         throw new IllegalStateException("crosshair on " + got + ", wanted " + region);
      }
   }

   private static void build() {
      System.setProperty("ivf.hoverHints", "true");
      SCRIPT.add(mc -> server(s -> {
         Su25Entity e = serverAircraft(s);
         e.hang(2, Loadout.Slot.full(StoreCatalog.byId("fab500")));
         e.hang(4, Loadout.Slot.full(StoreCatalog.byId("b8m1")));
         e.hang(0, Loadout.Slot.full(StoreCatalog.byId("r60m")));
      }));
      SCRIPT.add(mc -> {
         mc.getEntityRenderDispatcher().setRenderHitBoxes(true);
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> expect("parked, nobody in", true));
      SCRIPT.add(mc -> stand(new Vec3(14.0, 8.0, 15.0), new Vec3(0.0, 1.2, -1.0)));
      SCRIPT.add(mc -> capture("frame-hitboxes-overview", mc));
      SCRIPT.add(mc -> stand(new Vec3(-13.0, 7.0, -15.0), new Vec3(0.0, 1.8, -3.0)));
      SCRIPT.add(mc -> capture("frame-hitboxes-rear", mc));
      SCRIPT.add(mc -> stand(new Vec3(8.5, -0.4, 5.5), new Vec3(4.5, 0.9, -1.0)));
      SCRIPT.add(mc -> capture("frame-hitboxes-pylons", mc));
      SCRIPT.add(mc -> stand(new Vec3(0.0, 9.0, -2.0), new Vec3(0.0, 1.0, 0.0)));
      SCRIPT.add(mc -> capture("frame-hitboxes-top", mc));
      SCRIPT.add(mc -> stand(new Vec3(2.8, 3.3, 5.2), new Vec3(0.0, 1.9, 3.7)));
      SCRIPT.add(mc -> {
         if (AircraftHitboxRenderer.draws() == 0L) {
            throw new IllegalStateException("F3+B never drew the Su-25's hitboxes");
         } else {
            capture("frame-canopy-open", mc);
         }
      });
      SCRIPT.add(mc -> {
         mc.options.hideGui = false;
         stand(new Vec3(-3.3, 2.7, 3.8), new Vec3(-1.0, 2.1, 3.8));
      });
      SCRIPT.add(mc -> {
         hovered("canopy");
         capture("frame-canopy-hover", mc);
         click();
      });
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         expect("clicked open canopy", false);
         wait = ticks + 50;
      });
      SCRIPT.add(mc -> stand(new Vec3(2.8, 3.3, 5.2), new Vec3(0.0, 1.9, 3.7)));
      SCRIPT.add(mc -> capture("frame-canopy-closed", mc));
      SCRIPT.add(mc -> stand(new Vec3(2.6, 2.5, 3.8), new Vec3(0.0, 2.1, 3.8)));
      SCRIPT.add(mc -> {
         hovered("canopy");
         click();
      });
      SCRIPT.add(mc -> {
         expect("clicked shut canopy", true);
         wait = ticks + 50;
      });
      SCRIPT.add(mc -> {
         hovered("seat/0");
         capture("frame-seat-hover", mc);
      });
      SCRIPT.add(mc -> {
         UUID uuid = mc.player.getUUID();
         server(s -> {
            if (!serverAircraft(s).mount(s.getPlayerList().getPlayer(uuid))) {
               throw new IllegalStateException("mount");
            }
         });
         wait = ticks + 5;
      });
      SCRIPT.add(mc -> {
         expect("pilot climbing in", true);
         Su25Client.inspect = new Vec3[]{new Vec3(3.2, 3.4, 5.6), new Vec3(0.0, 1.8, 3.7)};
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         expect("pilot seated", false);
         capture("frame-boarding-closing", mc);
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> capture("frame-seated-closed", mc));
      SCRIPT.add(mc -> {
         opened = played("su25.canopy_open");
         shut = played("su25.canopy_close");
         KeyMapping.click(AircraftClient.CANOPY.getKey());
         wait = ticks + 5;
      });
      SCRIPT.add(mc -> {
         expect("canopy key: opened from the seat", true);
         wait = ticks + 50;
      });
      SCRIPT.add(mc -> {
         if (played("su25.canopy_open") != opened + 1L) {
            throw new IllegalStateException("no canopy-open sound cue heard after the key: " + played("su25.canopy_open") + " vs " + opened);
         } else {
            capture("frame-key-open", mc);
            KeyMapping.click(AircraftClient.CANOPY.getKey());
            wait = ticks + 5;
         }
      });
      SCRIPT.add(mc -> {
         expect("canopy key: shut from the seat", false);
         wait = ticks + 100;
      });
      SCRIPT.add(mc -> {
         expect("canopy key: still shut well after the delay", false);
         if (played("su25.canopy_close") != shut + 1L) {
            throw new IllegalStateException("no canopy-close sound cue heard after the key: " + played("su25.canopy_close") + " vs " + shut);
         } else {
            LOG.add("canopy sound cues heard: open +" + (played("su25.canopy_open") - opened) + ", close +" + (played("su25.canopy_close") - shut));
            capture("frame-key-closed", mc);
         }
      });
      SCRIPT.add(mc -> {
         UUID uuid = mc.player.getUUID();
         Su25Client.inspect = null;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         server(s -> s.getPlayerList().getPlayer(uuid).stopRiding());
         wait = ticks + 5;
      });
      SCRIPT.add(mc -> {
         expect("pilot got out", true);
         wait = ticks + 45;
      });
      SCRIPT.add(mc -> stand(new Vec3(2.8, 3.3, 5.2), new Vec3(0.0, 1.9, 3.7)));
      SCRIPT.add(mc -> capture("frame-exit-open", mc));
      SCRIPT.add(
         mc -> finish(
            "PASS: Su-25 hitboxes drawn "
               + AircraftHitboxRenderer.draws()
               + " times, canopy by clicks and by the pilot's key with its sound, boarding and exit",
            mc
         )
      );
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
               throw new IllegalStateException("Su-25 frame smoke timeout stage " + stage + " step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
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
                  "IVF Su-25 frame", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-su25-frame-" + System.currentTimeMillis(),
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
                     for (int z = -2; z <= 5; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  Su25Entity vehicle = Su25Entity.spawn(level, 0.0, y, 8.0, 0.0F);
                  if (vehicle == null) {
                     throw new IllegalStateException("Su-25 spawn failed");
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
      Su25Client.inspect = null;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("frame-failure", mc);
         }

         LOG.add(result);
         Files.writeString(output().resolve("frame-result.txt"), String.join("\n", LOG) + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF SU25 FRAME " + result);
      Su25AudioSmoke.flush();
      mc.stop();
   }
}
