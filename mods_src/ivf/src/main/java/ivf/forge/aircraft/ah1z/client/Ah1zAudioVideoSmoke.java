package ivf.forge.aircraft.ah1z.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.aircraft.helictl.HelicopterAfcs;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.helictl.client.HelicopterClient;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.audio.GameAudioCapture;
import ivf.forge.client.audio.VehicleAudioClient;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Ah1zAudioVideoSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.ah1zAudioVideo");
   private static final boolean DRY = Boolean.getBoolean("ivf.ah1zAudioVideoDry");
   private static final boolean WASH = Boolean.getBoolean("ivf.ah1zWashVideo");
   private static int stage;
   private static int ticks;
   private static int since;
   private static int frames;
   private static int phaseTick;
   private static boolean done;
   private static boolean recording;
   private static long start;
   private static UUID aircraft;
   private static UUID second;
   private static Ah1zAudioVideoSmoke.Phase phase = Ah1zAudioVideoSmoke.Phase.COLD;
   private static double parkedY;
   private static double peakSpeed;
   private static double touchSink;
   private static double maxHeight;
   private static int touches;
   private static boolean wasGround = true;
   private static CompletableFuture<Void> action;
   private static Path root;
   private static final List<String> FRAMES = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static final ExecutorService WRITER = Executors.newFixedThreadPool(8, r -> {
      Thread t = new Thread(r, "ivf-ah1z-video-png");
      t.setDaemon(true);
      return t;
   });
   private static final Semaphore SLOTS = new Semaphore(16);
   private static final List<Future<?>> WRITES = new ArrayList<>();
   private static final double FLYBY_SPEED = 60.0;
   private static final double FLYBY_SIDE = 36.0;
   private static final double FLYBY_HEIGHT = 20.0;
   private static final double LINE_X = -35.0;
   private static final double START_Z = -170.0;
   private static double groundY;
   private static int lost = -1;

   private Ah1zAudioVideoSmoke() {
   }

   private static Ah1zEntity live() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && aircraft != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Ah1zEntity s && s.getUUID().equals(aircraft)) {
               return s;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static <T> T read(Function<Ah1zEntity, T> what) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      return CompletableFuture.<T>supplyAsync(() -> what.apply((Ah1zEntity)s.overworld().getEntity(aircraft)), s).join();
   }

   private static void note(String line) {
      LOG.add(line);
      System.out.println("IVF AH1Z AUDIO VIDEO " + line);
   }

   private static String f(String pattern, Object... values) {
      return String.format(Locale.ROOT, pattern, values);
   }

   private static double seconds() {
      return (Util.getNanos() - start) / 1.0E9;
   }

   private static KeyMapping key(Minecraft mc, String name) {
      for (KeyMapping k : mc.options.keyMappings) {
         if (k.getName().equals("key.ivf_helicopter." + name)) {
            return k;
         }
      }

      throw new IllegalStateException("no key " + name);
   }

   private static void press(Minecraft mc, String name) {
      KeyMapping.click(key(mc, name).getKey());
   }

   private static void hold(Minecraft mc, String name, boolean down) {
      key(mc, name).setDown(down);
   }

   private static double[] state() {
      return read(
         e -> {
            HelicopterAfcs.Sensors s = e.assembly().flightModel().sensors();
            return new double[]{
               e.getX(),
               e.getY(),
               e.getZ(),
               s.velForward,
               s.velRight,
               s.velUp,
               s.heading,
               s.pitch,
               s.roll,
               e.assembly().flightModel().model().rotorSpeed(),
               e.wrecked() ? 1.0 : 0.0,
               e.standsOnWheels() ? 1.0 : 0.0
            };
         }
      );
   }

   private static void surface(Block block) {
      int y = (int)groundY - 1;
      server(s -> {
         ServerLevel level = s.overworld();
         BlockState state = block.defaultBlockState();

         for (int x = -45; x <= 45; x++) {
            for (int z = -45; z <= 45; z++) {
               level.setBlock(new BlockPos(x, y, z), state, 2);
            }
         }
      });
   }

   private static void to(Ah1zAudioVideoSmoke.Phase next) {
      phase = next;
      phaseTick = ticks;
      note(f("t=%.1f s: %s", seconds(), next));
   }

   private static int in() {
      return ticks - phaseTick;
   }

   private static void flyby(Minecraft mc) {
      ClientLevel mcl = mc.level;
      Ah1zEntity e = null;
      if (mcl != null && second != null) {
         for (Entity x : mcl.entitiesForRendering()) {
            if (x instanceof Ah1zEntity h && h.getUUID().equals(second)) {
               e = h;
            }
         }
      }

      if (phase == Ah1zAudioVideoSmoke.Phase.FLYSET) {
         if (action.isDone() && e != null && in() >= 40) {
            to(Ah1zAudioVideoSmoke.Phase.FLYPASS);
         }
      } else if (e == null && phase == Ah1zAudioVideoSmoke.Phase.FLYPASS && in() > 40) {
         if (lost < 0) {
            lost = ticks;
         }

         if (ticks - lost >= 80) {
            to(Ah1zAudioVideoSmoke.Phase.END);
         }
      } else if (e == null) {
         IntegratedServer srv = Minecraft.getInstance().getSingleplayerServer();
         String where = CompletableFuture.<String>supplyAsync(
               () -> {
                  Entity xx = srv.overworld().getEntity(second);
                  return xx == null
                     ? "gone on the server too"
                     : f(
                        "on the server at %.0f %.0f %.0f, removed=%s, wrecked=%s, loaded chunk=%s",
                        xx.getX(),
                        xx.getY(),
                        xx.getZ(),
                        xx.isRemoved(),
                        ((Ah1zEntity)xx).wrecked(),
                        srv.overworld().hasChunk(xx.blockPosition().getX() >> 4, xx.blockPosition().getZ() >> 4)
                     );
               },
               srv
            )
            .join();
         throw new IllegalStateException("the second helicopter is gone from the client (" + where + "); the player is at " + mc.player.position());
      } else {
         Vec3 eye = mc.player.getEyePosition();
         Vec3 at = e.position().add(0.0, 2.0, 0.0);
         Vec3 d = at.subtract(eye);
         float yaw = (float)Math.toDegrees(Math.atan2(-d.x, d.z));
         float pitch = (float)(-Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
         mc.player.setYRot(Mth.rotLerp(0.35F, mc.player.getYRot(), yaw));
         mc.player.setXRot(Mth.lerp(0.35F, mc.player.getXRot(), pitch));
         if (ticks % 10 == 0) {
            Vec3 v = e.getDeltaMovement();
            StringBuilder line = new StringBuilder(
               f(
                  "t=%.1f flyby distance %.0f m, z %.0f, along %.1f m/s, voices=%d",
                  seconds(),
                  d.length(),
                  e.getZ(),
                  v.z * 20.0,
                  VehicleAudioClient.engineReport().size()
               )
            );
            if (ticks % 20 == 0) {
               for (String voice : VehicleAudioClient.engineReport()) {
                  if (voice.contains("rotor_chop") || voice.contains("tail") || voice.contains("ah1z.engine")) {
                     line.append("\n    ").append(voice);
                  }
               }

               LOG.add(line.toString());
            }
         }

         if (in() >= 220) {
            to(Ah1zAudioVideoSmoke.Phase.END);
         }
      }
   }

   private static void fly(Minecraft mc) {
      if (phase != Ah1zAudioVideoSmoke.Phase.FLYSET && phase != Ah1zAudioVideoSmoke.Phase.FLYPASS) {
         double[] a = state();
         double h = a[1] - parkedY;
         double speed = Math.hypot(a[3], a[4]);
         peakSpeed = Math.max(peakSpeed, speed);
         maxHeight = Math.max(maxHeight, h);
         boolean ground = a[11] > 0.0;
         if (ground && !wasGround) {
            touches++;
            touchSink = -a[5];
            note(f("t=%.2f s: skids down, vertical speed %.2f m/s, forward %.1f m/s", seconds(), a[5], a[3]));
         }

         if (!ground && wasGround) {
            note(f("t=%.2f s: skids up", seconds()));
         }

         wasGround = ground;
         if (a[10] > 0.0) {
            throw new IllegalStateException("the helicopter was wrecked in " + phase);
         } else {
            switch (phase) {
               case COLD:
                  if (in() >= 20) {
                     press(mc, "engine_1");
                     to(Ah1zAudioVideoSmoke.Phase.START);
                  }
                  break;
               case START:
                  if (in() >= 120) {
                     hold(mc, "collective_up", true);
                     to(Ah1zAudioVideoSmoke.Phase.LIFT);
                  }
                  break;
               case LIFT:
                  if (h > (WASH ? 3.5 : 7.0) || in() > 140) {
                     hold(mc, "collective_up", false);
                     to(Ah1zAudioVideoSmoke.Phase.HOVER);
                  }
                  break;
               case HOVER:
                  if (WASH) {
                     if (in() == 1) {
                        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                     }

                     if (in() == 330) {
                        mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                     }

                     if (in() == 150) {
                        surface(Blocks.DIRT);
                     }

                     if (in() == 290) {
                        surface(Blocks.SAND);
                     }

                     if (in() == 430) {
                        surface(Blocks.SNOW_BLOCK);
                     }

                     if (in() == 570) {
                        surface(Blocks.WATER);
                     }

                     if (in() == 690) {
                        surface(Blocks.GRASS_BLOCK);
                     }

                     if (in() >= 780) {
                        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                        to(Ah1zAudioVideoSmoke.Phase.DESCEND);
                     }
                  } else if (in() >= 90) {
                     mc.player.turn(0.0, -300.0);
                     to(Ah1zAudioVideoSmoke.Phase.PITCH);
                  }
                  break;
               case PITCH:
                  if (speed > 24.0 || in() > 400) {
                     mc.player.turn(0.0, 300.0);
                     mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                     to(Ah1zAudioVideoSmoke.Phase.LEVEL);
                  }
                  break;
               case LEVEL:
                  if (in() >= 70) {
                     mc.player.turn(300.0, 0.0);
                     to(Ah1zAudioVideoSmoke.Phase.BANK);
                  }
                  break;
               case BANK:
                  if (in() >= 70) {
                     mc.player.turn(-300.0, 0.0);
                     to(Ah1zAudioVideoSmoke.Phase.UNBANK);
                  }
                  break;
               case UNBANK:
                  if (in() >= 80) {
                     mc.options.setCameraType(CameraType.FIRST_PERSON);
                     mc.player.turn(0.0, 300.0);
                     to(Ah1zAudioVideoSmoke.Phase.BRAKE);
                  }
                  break;
               case BRAKE:
                  if (speed < 9.0 || in() > 180) {
                     press(mc, "trim_reset");
                     to(Ah1zAudioVideoSmoke.Phase.COAST);
                  }
                  break;
               case COAST:
                  if (in() >= 20) {
                     to(Ah1zAudioVideoSmoke.Phase.DESCEND);
                  }
                  break;
               case DESCEND:
                  double want = Math.max(0.9, Math.min(4.0, 0.55 * (h - 0.5)));
                  hold(mc, "collective_down", -a[5] < want);
                  if (ground) {
                     hold(mc, "collective_down", true);
                     to(Ah1zAudioVideoSmoke.Phase.SLIDE);
                  }
                  break;
               case SLIDE:
                  if (speed < 0.25 && in() >= 30 || in() > 180) {
                     to(WASH ? Ah1zAudioVideoSmoke.Phase.END : Ah1zAudioVideoSmoke.Phase.REST);
                  }
                  break;
               case REST:
                  if (in() >= 60) {
                     hold(mc, "collective_down", false);
                     hold(mc, "collective_up", true);
                     to(Ah1zAudioVideoSmoke.Phase.HOP);
                  }
                  break;
               case HOP:
                  if (h > 5.5 || in() > 120) {
                     hold(mc, "collective_up", false);
                     to(Ah1zAudioVideoSmoke.Phase.DROP);
                  }
                  break;
               case DROP:
                  hold(mc, "collective_down", true);
                  if (ground) {
                     to(Ah1zAudioVideoSmoke.Phase.SETTLE);
                  }
                  break;
               case SETTLE:
                  if (in() >= 70) {
                     press(mc, "engine_1");
                     to(Ah1zAudioVideoSmoke.Phase.STOP);
                  }
                  break;
               case STOP:
                  if (in() >= 220) {
                     hold(mc, "collective_down", false);
                     to(Ah1zAudioVideoSmoke.Phase.TAIL);
                  }
                  break;
               case TAIL:
                  if (in() >= 40) {
                     UUID uuid = mc.player.getUUID();
                     mc.options.hideGui = true;
                     mc.options.setCameraType(CameraType.FIRST_PERSON);
                     server(s -> {
                        ServerLevel level = s.overworld();
                        ServerPlayer p = s.getPlayerList().getPlayer(uuid);
                        p.stopRiding();
                        p.getAbilities().flying = false;
                        p.onUpdateAbilities();

                        for (int cx = -8; cx <= 4; cx++) {
                           for (int cz = -13; cz <= 13; cz++) {
                              level.getChunk(cx, cz);
                           }
                        }

                        p.connection.teleport(-71.0, groundY, 0.0, -90.0F, 0.0F);
                        Ah1zEntity heli = Ah1zEntity.spawn(level, -35.0, groundY + 20.0, -170.0, 0.0F);
                        if (heli == null) {
                           throw new IllegalStateException("flyby spawn");
                        } else {
                           second = heli.getUUID();
                           heli.assembly().launch(new ivf.physics.math.Vec3(0.0, 0.0, 60.0));
                        }
                     });
                     to(Ah1zAudioVideoSmoke.Phase.FLYSET);
                  }
            }

            if (ticks % 10 == 0) {
               List<String> voices = VehicleAudioClient.engineReport();
               StringBuilder line = new StringBuilder(
                  f(
                     "t=%.1f %s h=%.1f speed=%.1f up=%.1f nr=%.2f cabin=%.2f voices=%d",
                     seconds(),
                     phase,
                     h,
                     speed,
                     a[5],
                     a[9],
                     VehicleAudioClient.cabin(),
                     voices.size()
                  )
               );

               for (String v : voices) {
                  line.append("\n    ").append(v);
               }

               if (ticks % 20 == 0) {
                  LOG.add(line.toString());
               }
            }
         }
      } else {
         flyby(mc);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == net.minecraftforge.event.TickEvent.Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (GameAudioCapture.failure() != null) {
               throw new IllegalStateException(GameAudioCapture.failure());
            }

            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 7200) {
               throw new IllegalStateException("AH-1Z audio video timeout in stage " + stage + " " + phase);
            }

            switch (stage) {
               case 0:
                  if (mc.getOverlay() == null && IvfClientEvents.shader() != null) {
                     root = Path.of(System.getProperty("ivf.ah1zAudioVideoReport")).resolve("capture-" + System.currentTimeMillis());
                     Files.createDirectories(root);
                     mc.options.renderDistance().set(16);
                     mc.options.simulationDistance().set(14);
                     mc.options.pauseOnLostFocus = false;
                     mc.options.framerateLimit().set(30);
                     mc.options.enableVsync().set(false);
                     mc.options.fov().set(75);
                     mc.options.bobView().set(false);
                     mc.getTutorial().setStep(TutorialSteps.NONE);
                     mc.getToasts().clear();
                     mc.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(0.0);
                     mc.options.languageCode = "ru_ru";
                     mc.getLanguageManager().setSelected("ru_ru");
                     mc.reloadResourcePacks();
                     GameRules rules = new GameRules();
                     ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
                     ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
                     ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
                     LevelSettings settings = new LevelSettings(
                        "IVF AH-1Z audio video", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
                     );
                     mc.createWorldOpenFlows()
                        .createFreshLevel(
                           "ivf-ah1z-audio-video-" + System.currentTimeMillis(),
                           settings,
                           new WorldOptions(675L, false, false),
                           r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                        );
                     stage = 1;
                     since = ticks;
                  }
                  break;
               case 1:
                  if (mc.player != null && mc.hasSingleplayerServer()) {
                     server(s -> {
                        ServerLevel level = s.overworld();

                        for (int xx = -6; xx <= 6; xx++) {
                           for (int zz = -6; zz <= 6; zz++) {
                              level.getChunk(xx, zz);
                           }
                        }

                        int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                        level.setDayTime(6000L);
                        level.setWeatherParameters(12000, 0, false, false);
                        Ah1zEntity vehicle = Ah1zEntity.spawn(level, 0.0, y, 8.0, 0.0F);
                        if (vehicle == null) {
                           throw new IllegalStateException("spawn");
                        } else {
                           aircraft = vehicle.getUUID();
                        }
                     });
                     stage = 2;
                     since = ticks;
                  }
                  break;
               case 2:
                  if (action.isDone() && ticks - since > 80 && live() != null) {
                     UUID uuid = mc.player.getUUID();
                     server(s -> {
                        ServerPlayer p = s.getPlayerList().getPlayer(uuid);
                        p.getAbilities().flying = false;
                        p.onUpdateAbilities();
                        groundY = s.overworld().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                        if (!((Ah1zEntity)s.overworld().getEntity(aircraft)).mount(p, 0)) {
                           throw new IllegalStateException("mount pilot");
                        }
                     });
                     stage = 3;
                     since = ticks;
                  }
                  break;
               case 3:
                  if (!action.isDone() || ticks - since <= 60) {
                     break;
                  }

                  if (HelicopterClient.active() == live() && HelicopterClient.input() != null) {
                     mc.options.hideGui = WASH;
                     mc.options.setCameraType(CameraType.FIRST_PERSON);
                     mc.setScreen(null);
                     parkedY = state()[1];
                     Files.createDirectories(root);
                     FRAMES.clear();
                     FRAMES.add("frame,seconds");
                     frames = 0;
                     start = Util.getNanos();
                     if (!DRY) {
                        GameAudioCapture.begin(root.resolve("audio.wav"));
                     }

                     recording = true;
                     phase = Ah1zAudioVideoSmoke.Phase.COLD;
                     phaseTick = ticks;
                     stage = 4;
                     since = ticks;
                     note("recording from the cold cockpit");
                     break;
                  }

                  throw new IllegalStateException("pilot input");
               case 4:
                  fly(mc);
                  if (phase == Ah1zAudioVideoSmoke.Phase.END) {
                     recording = false;

                     for (String k : new String[]{"collective_up", "collective_down"}) {
                        hold(mc, k, false);
                     }

                     double audio = DRY ? 0.0 : GameAudioCapture.end();

                     for (Future<?> w : WRITES) {
                        w.get();
                     }

                     WRITES.clear();
                     Files.write(root.resolve("frames.csv"), FRAMES);
                     note(
                        f(
                           "%d frames, %.1f s of sound, peak speed %.1f m/s, peak height %.1f m, %d touchdowns, the last at %.2f m/s",
                           frames,
                           audio,
                           peakSpeed,
                           maxHeight,
                           touches,
                           touchSink
                        )
                     );
                     if (touches < (WASH ? 1 : 2)) {
                        throw new IllegalStateException("too few touchdowns: " + touches);
                     }

                     finish(
                        "PASS: engines, lift-off, hover, transition, bank from the chase camera, braking, soft and firm touchdowns, shutdown, a flyby past a standing listener",
                        mc
                     );
                  }
            }
         } catch (Throwable var6) {
            var6.printStackTrace();
            finish("FAIL: " + var6 + " stage=" + stage + " phase=" + phase, mc);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done && recording && !DRY && event.phase == net.minecraftforge.event.TickEvent.Phase.END) {
         Minecraft mc = Minecraft.getInstance();

         try {
            if (!SLOTS.tryAcquire()) {
               return;
            }

            NativeImage picture = Screenshot.takeScreenshot(mc.getMainRenderTarget());
            Path file = root.resolve(f("frame-%05d.png", frames));
            WRITES.add(WRITER.submit(() -> {
               try {
                  NativeImage ex = picture;

                  try {
                     picture.writeToFile(file);
                  } catch (Throwable var11) {
                     if (picture != null) {
                        try {
                           ex.close();
                        } catch (Throwable var10) {
                           var11.addSuppressed(var10);
                        }
                     }

                     throw var11;
                  }

                  if (picture != null) {
                     picture.close();
                  }
               } catch (IOException var12) {
                  throw new UncheckedIOException(var12);
               } finally {
                  SLOTS.release();
               }
            }));
            FRAMES.add(f("%d,%.6f", frames++, seconds()));
         } catch (Throwable var4) {
            finish("FAIL: framebuffer " + var4, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      if (!done) {
         done = true;
         recording = false;

         try {
            for (String k : new String[]{"collective_up", "collective_down"}) {
               hold(mc, k, false);
            }
         } catch (RuntimeException var7) {
         }

         try {
            if (root != null) {
               LOG.add("LOG");
               LOG.addAll(VehicleAudioClient.log());
               LOG.add(result);
               Files.write(root.resolve("result.txt"), LOG);
               Files.writeString(root.getParent().resolve("latest.txt"), root.toString());
            }
         } catch (IOException var6) {
            throw new UncheckedIOException(var6);
         }

         WRITER.shutdown();
         System.out.println("IVF AH1Z AUDIO VIDEO " + result);
         mc.stop();
      }
   }

   private static enum Phase {
      COLD,
      START,
      LIFT,
      HOVER,
      PITCH,
      LEVEL,
      BANK,
      UNBANK,
      BRAKE,
      COAST,
      DESCEND,
      SLIDE,
      REST,
      HOP,
      DROP,
      SETTLE,
      STOP,
      TAIL,
      FLYSET,
      FLYPASS,
      END;
   }
}
