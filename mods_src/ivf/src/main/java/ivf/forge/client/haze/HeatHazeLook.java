package ivf.forge.client.haze;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import ivf.aircraft.ah1z.Ah1zFlight;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.client.Su25EjectionClient;
import ivf.forge.client.IvfClientEvents;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehicleExhaust;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class HeatHazeLook {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.heatHazeSmoke");
   static volatile double forcedSpool = Double.NaN;
   static volatile double forcedWarmth = Double.NaN;
   static volatile double forcedNg = Double.NaN;
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static UUID aircraft;
   private static UUID humvee;
   private static UUID heli;
   private static boolean done;
   private static CompletableFuture<?> action;
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> LOG = new ArrayList<>();
   private static Vec3 home;
   private static String timing;
   private static long lastFrame;
   private static final List<Double> FRAMES = new ArrayList<>();
   private static final List<Double> GPU = new ArrayList<>();
   private static final List<Double> CPU = new ArrayList<>();
   private static final boolean FLEET = Boolean.getBoolean("ivf.heatHazeFleet");
   private static UUID current;
   private static final String STRESS = System.getenv("IVF_HAZE_STRESS");
   private static final boolean LAG = System.getenv("IVF_HAZE_LAG") != null;
   private static final List<Vec3> FIRE_POINTS = new ArrayList<>();
   private static final List<UUID> CROWD = new ArrayList<>();

   private HeatHazeLook() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.trackedReport")).resolve("heat-haze");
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

      log(name + ": sources " + HeatHaze.lastSources());
   }

   private static void log(String line) {
      LOG.add(line);
      System.out.println("IVF HEAT HAZE " + line);
   }

   private static void pair(String name) {
      SCRIPT.add(mc -> {
         HeatHaze.debugNow = true;
         wait = ticks + 1;
      });
      SCRIPT.add(mc -> {
         capture(name + "-debug", mc);
         HeatHaze.debugNow = false;
         wait = ticks + 1;
      });
      SCRIPT.add(mc -> capture(name, mc));
      SCRIPT.add(mc -> {
         IvfClientConfig.HEAT_HAZE.set(0.0);
         wait = ticks + 1;
      });
      SCRIPT.add(mc -> {
         capture(name + "-off", mc);
         IvfClientConfig.HEAT_HAZE.set(1.0);
         wait = ticks + 1;
      });
   }

   private static void time(String name) {
      SCRIPT.add(mc -> {
         timing = name;
         lastFrame = 0L;
         FRAMES.clear();
         GPU.clear();
         wait = ticks + 100;
      });
      SCRIPT.add(
         mc -> {
            ArrayList<Double> f = new ArrayList<>(FRAMES);
            Collections.sort(f);
            double mean = f.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
            double p95 = f.isEmpty() ? Double.NaN : f.get((int)Math.min((double)(f.size() - 1), f.size() * 0.95));
            double gpu = GPU.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
            log(
               String.format(
                  Locale.ROOT,
                  "%-24s frames %4d  frame ms mean %6.2f p95 %6.2f  haze GPU ms %5.3f  sources %d",
                  timing,
                  f.size(),
                  mean,
                  p95,
                  gpu,
                  HeatHaze.lastSources()
               )
            );
            timing = null;
         }
      );
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && timing != null) {
         if (event.phase == Phase.START) {
            long now = System.nanoTime();
            if (lastFrame != 0L) {
               FRAMES.add((now - lastFrame) / 1000000.0);
               CPU.add(HeatHaze.lastCpuNanos() / 1000000.0);
            }

            lastFrame = now;
         } else if (HeatHaze.lastGpuNanos() >= 0L && HeatHaze.lastSources() > 0) {
            GPU.add(HeatHaze.lastGpuNanos() / 1000000.0);
         }
      }
   }

   private static BodyState suRoot() {
      Su25Entity a = live();
      return a == null ? null : a.assembly().binding().renderFrame(Minecraft.getInstance().getFrameTime()).snapshot().bodies().get(a.assembly().fuselage().id());
   }

   private static Ah1zEntity liveAh1z() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Ah1zEntity a && a.getUUID().equals(heli)) {
               return a;
            }
         }

         return null;
      }
   }

   private static BodyState heliRoot() {
      Ah1zEntity a = liveAh1z();
      return a == null ? null : a.assembly().binding().renderFrame(Minecraft.getInstance().getFrameTime()).snapshot().bodies().get(a.assembly().binding().root().id());
   }

   private static String heliState() {
      Ah1zEntity a = liveAh1z();
      if (a == null) {
         return "none";
      } else {
         Ah1zFlight fm = a.assembly().flightModel();
         return "running "
            + a.drive().running(0)
            + "/"
            + a.drive().running(1)
            + " ng "
            + (fm == null ? "no client model" : String.format(Locale.ROOT, "%.2f/%.2f", fm.model().engine(0).ng(), fm.model().engine(1).ng()));
      }
   }

   private static HumveeEntity liveHumvee() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof HumveeEntity h && h.getUUID().equals(humvee)) {
               return h;
            }
         }

         return null;
      }
   }

   private static BodyState humveeRoot() {
      HumveeEntity h = liveHumvee();
      if (h == null) {
         return null;
      } else {
         VehicleWorld w = VehicleWorld.find(h.level());
         return w == null ? null : w.rendered(h, Minecraft.getInstance().getFrameTime()).snapshot().bodies().get(h.physicsId() + "/chassis");
      }
   }

   private static void watch(Supplier<BodyState> frame, Vec3 from, Vec3 to) {
      Su25EjectionClient.watch = () -> {
         BodyState r = frame.get();
         return r == null ? null : new Vec3[]{r.worldPoint(from), r.worldPoint(to)};
      };
   }

   private static void wall(Supplier<BodyState> frame, Vec3 from, Vec3 to, int height) {
      BodyState r = frame.get();
      if (r == null) {
         throw new IllegalStateException("no frame for the wall");
      } else {
         Vec3 a = r.worldPoint(from);
         Vec3 b = r.worldPoint(to);
         LinkedHashSet<Long> columns = new LinkedHashSet<>();
         int n = (int)Math.ceil(b.subtract(a).length() * 2.0);

         for (int i = 0; i <= n; i++) {
            Vec3 p = a.add(b.subtract(a).multiply((double)i / n));
            columns.add(BlockPos.asLong((int)Math.floor(p.x()), 0, (int)Math.floor(p.z())));
         }

         server(s -> {
            ServerLevel level = s.overworld();

            for (long c : columns) {
               int x = BlockPos.getX(c);
               int z = BlockPos.getZ(c);
               int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);

               for (int h = 0; h < height; h++) {
                  level.setBlockAndUpdate(new BlockPos(x, y + h, z), (x + z + h & 1) == 0 ? Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState());
               }
            }
         });
      }
   }

   private static BodyState fleetRoot() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && current != null) {
         float partial = mc.getFrameTime();

         for (Entity e : mc.level.entitiesForRendering()) {
            if (e.getUUID().equals(current)) {
               if (e instanceof HumveeEntity h) {
                  VehicleWorld w = VehicleWorld.find(h.level());
                  return w == null ? null : w.rendered(h, partial).snapshot().bodies().get(h.physicsId() + "/chassis");
               }

               if (e instanceof Bmp2Entity b) {
                  return b.assembly().binding().renderFrame(partial).snapshot().bodies().get(b.rig().hull().id());
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static Entity fleetEntity() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e.getUUID().equals(current)) {
               return e;
            }
         }

         return null;
      }
   }

   private static Vec3[] exhaustView(Vec3 e, Vec3 out) {
      Vec3 flat = new Vec3(out.x(), 0.0, out.z());
      Vec3 perp = flat.length() < 0.3 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(-flat.z(), 0.0, flat.x()).normalized();
      Vec3 side = new Vec3(e.x(), 0.0, e.z());
      if (perp.dot(side) < 0.0) {
         perp = perp.multiply(-1.0);
      }

      if (flat.length() < 0.3 && Math.abs(e.x()) < 0.3) {
         perp = new Vec3(1.0, 0.0, 0.0);
      }

      Vec3 lead = flat.length() < 0.3 ? Vec3.ZERO : flat.normalized();
      Vec3 plume = e.add(out.multiply(0.7)).add(new Vec3(0.0, 0.35, 0.0));
      return new Vec3[]{plume.add(perp.multiply(5.5)).add(lead.multiply(0.8)).add(new Vec3(0.0, 0.25, 0.0)), plume.subtract(perp.multiply(4.0))};
   }

   private static void buildFleet() {
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         home = suRoot().position();
         server(s -> serverAircraft(s).discard());
         wait = ticks + 20;
      });
      LinkedHashMap<String, Object> bodies = new LinkedHashMap<>();

      for (HumveeVariant v : HumveeVariant.values()) {
         bodies.putIfAbsent(v.model(), v);
      }

      for (TrackedSpec t : TrackedSpec.all()) {
         bodies.putIfAbsent("tracked:" + t.modelId(), t);
      }

      for (Object body : bodies.values()) {
         String name = body instanceof HumveeVariant v ? v.id() : ((TrackedSpec)body).modelId().replace(":", "_");
         SCRIPT.add(
            mc -> {
               forcedWarmth = Double.NaN;
               Vec3 pad = home.add(new Vec3(0.0, 0.0, 30.0));
               server(
                  s -> {
                     ServerLevel level = s.overworld();
                     if (current != null) {
                        Entity old = level.getEntity(current);
                        if (old != null) {
                           old.discard();
                        }
                     }

                     int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(pad.x()), (int)Math.floor(pad.z()));
                     Entity e = (Entity)(body instanceof HumveeVariant vx
                        ? HumveeEntity.spawn(level, pad.x(), y, pad.z(), 0.0F, vx, HumveeLivery.GREEN)
                        : Bmp2Entity.spawn(level, pad.x(), y + 0.2, pad.z(), 0.0F, (TrackedSpec)body));
                     if (e == null) {
                        throw new IllegalStateException("spawn failed: " + name);
                     } else {
                        current = e.getUUID();
                     }
                  }
               );
               wait = ticks + 70;
            }
         );
         SCRIPT.add(mc -> {
            server(s -> {
               Entity e = s.overworld().getEntity(current);

               try {
                  if (e instanceof HumveeEntity h) {
                     h.rig().engine().start();
                  } else {
                     Method m = Bmp2Entity.class.getDeclaredMethod("setRunning", boolean.class);
                     m.setAccessible(true);
                     m.invoke(e, true);
                  }
               } catch (ReflectiveOperationException var4x) {
                  throw new IllegalStateException(var4x);
               }
            });
            forcedWarmth = 1.0;
            wait = ticks + 50;
         });
         SCRIPT.add(mc -> {
            wall(HeatHazeLook::fleetRoot, new Vec3(9.0, -3.0, -15.0), new Vec3(9.0, -3.0, 15.0), 7);
            wall(HeatHazeLook::fleetRoot, new Vec3(-9.0, -3.0, -15.0), new Vec3(-9.0, -3.0, 15.0), 7);
            wall(HeatHazeLook::fleetRoot, new Vec3(-9.0, -3.0, 16.0), new Vec3(9.0, -3.0, 16.0), 7);
            wall(HeatHazeLook::fleetRoot, new Vec3(-9.0, -3.0, -16.0), new Vec3(9.0, -3.0, -16.0), 7);
            wait = ticks + 10;
         });
         SCRIPT.add(mc -> {
            Entity e = fleetEntity();
            boolean running = e instanceof HumveeEntity h ? h.telemetry != null && h.telemetry.running() : e instanceof Bmp2Entity b && b.running();
            Vec3 point;
            Vec3 out;
            if (e instanceof HumveeEntity hx) {
               VehicleExhaust.Pipe p = VehicleExhaust.of(hx.variant()).get(0);
               point = p.point();
               out = p.out();
            } else {
               HeatHazeSources.TrackedPipe p = HeatHazeSources.trackedPipes(((Bmp2Entity)e).spec()).get(0);
               point = p.point();
               out = p.out();
            }

            log(name + ": running " + running + " pipe " + point + " out " + out);
            Vec3[] view = exhaustView(point, out);
            watch(HeatHazeLook::fleetRoot, view[0], view[1]);
            wait = ticks + 12;
         });
         pair(name + "-exhaust");
         SCRIPT.add(mc -> {
            Entity e = fleetEntity();
            BodyState root = fleetRoot();
            Vec3 deck;
            if (e instanceof HumveeEntity h) {
               deck = VehicleParticleClient.engineDeck(h, root);
            } else {
               TrackedSpec spec = ((Bmp2Entity)e).spec();
               deck = spec.engine().add(new Vec3(0.0, spec.engineHalf().y() + 0.05, 0.0));
            }

            if (deck == null) {
               deck = new Vec3(0.0, 1.5, 1.5);
            }

            watch(HeatHazeLook::fleetRoot, deck.add(new Vec3(-6.5, 0.18, 0.0)), deck.add(new Vec3(8.0, 0.0, 0.0)));
            wait = ticks + 8;
         });
         pair(name + "-deck");
      }

      SCRIPT.add(mc -> {
         forcedWarmth = Double.NaN;
         finish("PASS: heat haze fleet pictures", mc);
      });
   }

   private static void buildStress() {
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         home = suRoot().position();
         server(s -> serverAircraft(s).discard());
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         Vec3 at = home.add(new Vec3(0.0, 0.0, 20.0));
         server(s -> {
            ServerLevel level = s.overworld();
            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(at.x()), (int)Math.floor(at.z()));
            Ah1zEntity e = Ah1zEntity.spawn(level, at.x(), y, at.z(), 0.0F);
            if (e == null) {
               throw new IllegalStateException("AH-1Z spawn failed");
            } else {
               heli = e.getUUID();
            }
         });
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> wall(HeatHazeLook::heliRoot, new Vec3(-12.0, -4.0, 8.0), new Vec3(-12.0, -4.0, -22.0), 9));
      SCRIPT.add(mc -> {
         forcedNg = 1.0;
         watch(HeatHazeLook::heliRoot, new Vec3(10.0, 3.4, -6.0), new Vec3(-12.0, 3.6, -5.0));
         wait = ticks + 40;
      });

      for (int i = 0; i < 150; i++) {
         int k = i;
         SCRIPT.add(mc -> {
            HeatHaze.debugNow = k % 2 == 0;
            forcedNg = k % 3 == 0 ? 0.7 : 1.0;
            if (k % 5 == 0) {
               watch(HeatHazeLook::heliRoot, new Vec3(5.0, 5.5, -17.0), new Vec3(0.0, 3.0, -4.0));
            } else if (k % 5 == 2) {
               watch(HeatHazeLook::heliRoot, new Vec3(10.0, 3.4, -6.0), new Vec3(-12.0, 3.6, -5.0));
            }

            wait = ticks + 2;
         });
         SCRIPT.add(mc -> capture("stress-" + k % 4, mc));
      }

      SCRIPT.add(mc -> {
         HeatHaze.debugNow = false;
         forcedNg = Double.NaN;
         finish("PASS: AH-1Z stress " + STRESS, mc);
      });
   }

   private static void lag(String name, int seconds) {
      SCRIPT.add(mc -> {
         timing = name;
         lastFrame = 0L;
         FRAMES.clear();
         CPU.clear();
         wait = ticks + 20 * seconds;
      });
      SCRIPT.add(
         mc -> {
            ArrayList<Double> f = new ArrayList<>(FRAMES);
            ArrayList<Double> c = new ArrayList<>(CPU);
            timing = null;
            if (f.isEmpty()) {
               log(name + ": no frames");
            } else {
               ArrayList<Double> sorted = new ArrayList<>(f);
               Collections.sort(sorted);
               int n = sorted.size();
               double p50 = sorted.get(n / 2);
               double mean = f.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
               int spikes = 0;
               int big = 0;

               for (double x : f) {
                  if (x > Math.max(2.0 * p50, p50 + 4.0)) {
                     spikes++;
                  }

                  if (x > 33.0) {
                     big++;
                  }
               }

               double cMean = c.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
               double cMax = c.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
               log(
                  String.format(
                     Locale.ROOT,
                     "%-34s frames %5d  ms mean %5.2f p50 %5.2f p99 %6.2f p99.9 %6.2f max %6.2f  spikes(>2x p50) %3d  >33ms %2d  haze CPU mean %.3f max %.3f  sources %d",
                     name,
                     n,
                     mean,
                     p50,
                     sorted.get(Math.min(n - 1, (int)(n * 0.99))),
                     sorted.get(Math.min(n - 1, (int)(n * 0.999))),
                     sorted.get(n - 1),
                     spikes,
                     big,
                     cMean,
                     cMax,
                     HeatHaze.lastSources()
                  )
               );
            }
         }
      );
   }

   private static void lagPair(String view) {
      for (int round = 0; round < 3; round++) {
         SCRIPT.add(mc -> {
            IvfClientConfig.HEAT_HAZE.set(1.0);
            wait = ticks + 10;
         });
         lag(view + " on #" + round, 6);
         SCRIPT.add(mc -> {
            IvfClientConfig.HEAT_HAZE.set(0.0);
            wait = ticks + 10;
         });
         lag(view + " off #" + round, 6);
      }

      SCRIPT.add(mc -> IvfClientConfig.HEAT_HAZE.set(1.0));
   }

   private static void buildLag() {
      SCRIPT.add(mc -> {
         System.clearProperty("ivf.haze.timer");
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         home = suRoot().position();
         forcedSpool = 1.0;
         forcedNg = 1.0;
         forcedWarmth = 1.0;
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         Vec3 atx = suRoot().worldPoint(new Vec3(40.0, 0.0, 0.0));
         server(s -> {
            ServerLevel level = s.overworld();
            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(atx.x()), (int)Math.floor(atx.z()));
            Ah1zEntity e = Ah1zEntity.spawn(level, atx.x(), y, atx.z(), 0.0F);
            if (e == null) {
               throw new IllegalStateException("AH-1Z spawn failed");
            } else {
               heli = e.getUUID();
            }
         });
         wait = ticks + 40;
      });
      ArrayList<Object> bodies = new ArrayList<>();

      for (HumveeVariant v : new HumveeVariant[]{HumveeVariant.values()[0]}) {
         bodies.add(v);
      }

      HashSet<String> seen = new HashSet<>();

      for (HumveeVariant v : HumveeVariant.values()) {
         if (seen.add(v.model()) && bodies.size() < 9 && v != bodies.get(0)) {
            bodies.add(v);
         }
      }

      for (TrackedSpec t : TrackedSpec.all()) {
         if (bodies.size() < 13) {
            bodies.add(t);
         }
      }

      for (int i = 0; i < bodies.size(); i++) {
         Object body = bodies.get(i);
         Vec3 at = new Vec3((i % 7 - 3) * 7.5, 0.0, 32 + i / 7 * 14);
         SCRIPT.add(
            mc -> {
               Vec3 p = suRoot().worldPoint(at);
               server(
                  s -> {
                     ServerLevel level = s.overworld();
                     int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(p.x()), (int)Math.floor(p.z()));
                     Entity e = (Entity)(body instanceof HumveeVariant vx
                        ? HumveeEntity.spawn(level, p.x(), y, p.z(), 0.0F, vx, HumveeLivery.GREEN)
                        : Bmp2Entity.spawn(level, p.x(), y + 0.2, p.z(), 0.0F, (TrackedSpec)body));
                     if (e != null) {
                        CROWD.add(e.getUUID());
                     }
                  }
               );
               wait = ticks + 8;
            }
         );
      }

      SCRIPT.add(mc -> wait = ticks + 60);
      SCRIPT.add(mc -> {
         server(s -> {
            for (UUID id : CROWD) {
               Entity e = s.overworld().getEntity(id);

               try {
                  if (e instanceof HumveeEntity h) {
                     h.rig().engine().start();
                     if (humvee == null) {
                        humvee = h.getUUID();
                     }
                  } else if (e != null) {
                     Method m = Bmp2Entity.class.getDeclaredMethod("setRunning", boolean.class);
                     m.setAccessible(true);
                     m.invoke(e, true);
                  }
               } catch (ReflectiveOperationException var6x) {
                  throw new IllegalStateException(var6x);
               }
            }
         });
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         for (int i = 0; i < 4; i++) {
            FIRE_POINTS.add(suRoot().worldPoint(new Vec3(-12 + i * 8, 0.3, 22.0)));
         }

         log("crowd " + CROWD.size() + " vehicles, 4 fires");
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> {
         watch(HeatHazeLook::suRoot, new Vec3(0.0, 14.0, -40.0), new Vec3(0.0, 0.0, 30.0));
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> log("overview sources " + HeatHaze.lastSources()));
      lagPair("overview");
      SCRIPT.add(mc -> {
         watch(HeatHazeLook::humveeRoot, new Vec3(0.45, 1.75, -0.3), new Vec3(0.45, 1.4, 12.0));
         wait = ticks + 20;
      });
      lagPair("humvee seat");
      SCRIPT.add(mc -> {
         watch(HeatHazeLook::suRoot, new Vec3(1.5, 1.3, -9.0), new Vec3(-1.0, 1.0, -40.0));
         wait = ticks + 20;
      });
      lagPair("su25 wake");

      for (int i = 0; i < 3; i++) {
         SCRIPT.add(mc -> {
            watch(HeatHazeLook::suRoot, new Vec3(0.0, 14.0, -40.0), new Vec3(0.0, 0.0, 30.0));
            RenderSystem_release();
            wait = ticks + 1;
         });
         lag("after buffers freed #" + i, 2);
      }

      SCRIPT.add(mc -> {
         forcedSpool = Double.NaN;
         forcedNg = Double.NaN;
         forcedWarmth = Double.NaN;
         FIRE_POINTS.clear();
         finish("PASS: heat haze lag", mc);
      });
   }

   private static void RenderSystem_release() {
      RenderSystem.recordRenderCall(HeatHaze::release);
   }

   private static void build() {
      SCRIPT.add(mc -> {
         mc.options.hideGui = true;
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         home = suRoot().position();
         wait = ticks + 20;
      });
      SCRIPT.add(mc -> wall(HeatHazeLook::suRoot, new Vec3(-13.0, -3.0, 6.0), new Vec3(-13.0, -3.0, -42.0), 7));
      SCRIPT.add(mc -> wall(HeatHazeLook::suRoot, new Vec3(-16.0, -3.0, -48.0), new Vec3(16.0, -3.0, -48.0), 7));
      SCRIPT.add(mc -> {
         watch(HeatHazeLook::suRoot, new Vec3(12.0, 0.9, -15.0), new Vec3(-13.0, 0.6, -17.0));
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> {
         forcedSpool = 0.33;
         wait = ticks + 4;
      });
      pair("su25-idle-side");
      SCRIPT.add(mc -> {
         forcedSpool = 1.0;
         wait = ticks + 4;
      });
      pair("su25-full-side");
      SCRIPT.add(mc -> {
         watch(HeatHazeLook::suRoot, new Vec3(4.0, 1.8, -38.0), new Vec3(0.0, 1.0, -6.0));
         wait = ticks + 4;
      });
      pair("su25-full-behind");
      time("su25 full, haze on");
      SCRIPT.add(mc -> IvfClientConfig.HEAT_HAZE.set(0.0));
      time("su25 full, haze off");
      SCRIPT.add(mc -> IvfClientConfig.HEAT_HAZE.set(1.0));
      SCRIPT.add(mc -> {
         forcedSpool = 0.33;
         wait = ticks + 4;
      });
      pair("su25-idle-behind");
      SCRIPT.add(mc -> {
         forcedSpool = Double.NaN;
         wait = ticks + 2;
      });
      SCRIPT.add(mc -> {
         Vec3 at = suRoot().worldPoint(new Vec3(0.0, 0.0, 35.0));
         server(s -> {
            ServerLevel level = s.overworld();
            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(at.x()), (int)Math.floor(at.z()));
            HumveeEntity h = HumveeEntity.spawn(level, at.x(), y, at.z(), 0.0F);
            if (h == null) {
               throw new IllegalStateException("Humvee spawn failed");
            } else {
               humvee = h.getUUID();
            }
         });
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> {
         server(s -> ((HumveeEntity)s.overworld().getEntity(humvee)).rig().engine().start());
         wait = ticks + 40;
      });
      SCRIPT.add(mc -> wall(HeatHazeLook::humveeRoot, new Vec3(6.0, -1.0, -9.0), new Vec3(6.0, -1.0, 10.0), 5));
      SCRIPT.add(mc -> {
         watch(HeatHazeLook::humveeRoot, new Vec3(4.2, 0.7, -6.5), new Vec3(1.2, 1.0, -0.2));
         wait = ticks + 40;
      });
      pair("humvee-exhaust");
      SCRIPT.add(mc -> {
         Vec3 deck = VehicleParticleClient.engineDeck(liveHumvee(), humveeRoot());
         log("humvee deck (frame) " + deck);
         watch(HeatHazeLook::humveeRoot, deck.add(new Vec3(-5.0, 0.12, 0.0)), deck.add(new Vec3(6.0, 0.0, 0.0)));
         wait = ticks + 10;
      });
      pair("humvee-bonnet-idle");
      SCRIPT.add(mc -> {
         forcedWarmth = 1.0;
         wait = ticks + 4;
      });
      pair("humvee-bonnet-hot");
      SCRIPT.add(mc -> {
         forcedWarmth = Double.NaN;
         wait = ticks + 2;
      });
      SCRIPT.add(mc -> {
         Vec3 at = suRoot().worldPoint(new Vec3(40.0, 0.0, 0.0));
         server(s -> {
            ServerLevel level = s.overworld();
            int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(at.x()), (int)Math.floor(at.z()));
            Ah1zEntity e = Ah1zEntity.spawn(level, at.x(), y, at.z(), 0.0F);
            if (e == null) {
               throw new IllegalStateException("AH-1Z spawn failed");
            } else {
               heli = e.getUUID();
            }
         });
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> wall(HeatHazeLook::heliRoot, new Vec3(-12.0, -4.0, 8.0), new Vec3(-12.0, -4.0, -22.0), 9));
      SCRIPT.add(mc -> wall(HeatHazeLook::heliRoot, new Vec3(-14.0, -4.0, -24.0), new Vec3(14.0, -4.0, -24.0), 9));
      SCRIPT.add(mc -> {
         forcedNg = 0.7;
         watch(HeatHazeLook::heliRoot, new Vec3(10.0, 3.4, -6.0), new Vec3(-12.0, 3.6, -5.0));
         wait = ticks + 60;
      });
      SCRIPT.add(mc -> log("AH-1Z: " + heliState()));
      pair("ah1z-idle-side");
      SCRIPT.add(mc -> {
         watch(HeatHazeLook::heliRoot, new Vec3(5.0, 5.5, -17.0), new Vec3(0.0, 3.0, -4.0));
         wait = ticks + 4;
      });
      pair("ah1z-idle-behind");
      SCRIPT.add(mc -> {
         forcedNg = 1.0;
         wait = ticks + 4;
      });
      pair("ah1z-full-behind");
      SCRIPT.add(mc -> {
         watch(HeatHazeLook::heliRoot, new Vec3(10.0, 3.4, -6.0), new Vec3(-12.0, 3.6, -5.0));
         wait = ticks + 4;
      });
      pair("ah1z-full-side");
      SCRIPT.add(mc -> {
         forcedNg = Double.NaN;
         wait = ticks + 2;
      });
      SCRIPT.add(mc -> {
         watch(HeatHazeLook::suRoot, new Vec3(14.0, 2.5, -2.0), new Vec3(-13.0, 2.5, -4.0));
         server(s -> serverAircraft(s).wreck().destroy("heat haze test", false));
         wait = ticks + 80;
      });
      pair("su25-wreck-fire");
      SCRIPT.add(mc -> finish("PASS: heat haze pictures", mc));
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

            if (ticks > 12000) {
               throw new IllegalStateException("heat haze look timeout stage " + stage + " step " + index);
            }

            if (stage == 3) {
               for (Vec3 f : FIRE_POINTS) {
                  HeatHaze.fire(f, 1.6);
               }
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               System.setProperty("ivf.haze.timer", "true");
               mc.options.renderDistance().set(12);
               mc.options.simulationDistance().set(8);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(260);
               mc.options.enableVsync().set(false);
               mc.options.fov().set(70);
               mc.options.bobView().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_WEATHER_CYCLE)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF heat haze", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-heat-haze-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(675L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
               if (STRESS != null) {
                  buildStress();
               } else if (LAG) {
                  buildLag();
               } else if (FLEET) {
                  buildFleet();
               } else {
                  build();
               }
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
            } else if (stage == 2 && action.isDone() && ticks - since > 200 && live() != null) {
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
         Su25EjectionClient.watch = null;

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

         System.out.println("IVF HEAT HAZE " + result);
         mc.stop();
      }
   }
}
