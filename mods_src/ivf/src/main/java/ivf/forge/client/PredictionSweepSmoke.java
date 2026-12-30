package ivf.forge.client;

import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.helictl.Helicopters;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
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
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class PredictionSweepSmoke {
   public static final boolean ENABLED = Boolean.getBoolean("ivf.predictionSweep");
   private static final String WANTED = System.getProperty("ivf.sweepSubjects", "all");
   private static final int DRIVE_TICKS = Integer.getInteger("ivf.sweepSeconds", 14) * 20;
   private static final double START_Z = 8.0;
   private static final int CORRIDOR = !WANTED.contains("su25") && !WANTED.contains("ah1z") && !WANTED.equals("all") && !WANTED.contains("air") ? 8 : 130;
   private static final List<PredictionSweepSmoke.Subject> SUBJECTS = new ArrayList<>();
   private static int index = -1;
   private static CompletableFuture<Void> action;
   private static boolean opened;
   private static boolean finished;
   private static int phase;
   private static int phaseTick;
   private static int ticks;
   private static volatile UUID entityId;
   private static double ground;
   private static volatile PredictionSweepSmoke.Subject subject;
   private static volatile PredictionSweepSmoke.ServerView serverView;
   private static int driverTicks;
   private static int predictedTicks;
   private static int followedTicks;
   private static int serverTicks;
   private static double maxJump;
   private static double maxGap;
   private static double maxSpeed;
   private static double finalGap = Double.NaN;
   private static int jumps;
   private static double serverLurchMax;
   private static int serverLurches;
   private static int serverStops;
   private static int serverMeasured;
   private static BodyState previousServer;
   private static Vec3 previousMoved;
   private static long previousServerTick;
   private static Vec3 previousPosition;
   private static Vec3 previousVelocity;
   private static double headingBefore = Double.NaN;
   private static long pressNanos;
   private static double steerResponseMs = Double.NaN;
   private static boolean lostDriver;
   private static boolean gearRequested;
   private static int rotateAt = -1;
   private static String restDetail = "";
   private static final List<String> jumpAges = new ArrayList<>();
   private static final List<String> SUMMARY = new ArrayList<>();
   private static final List<String> FAILS = new ArrayList<>();

   private static KeyMapping pilotKey(Minecraft mc, String name) {
      for (KeyMapping k : mc.options.keyMappings) {
         if (k.getName().equals("key.ivf_su25." + name)) {
            return k;
         }
      }

      throw new IllegalStateException("No key " + name);
   }

   private static void hold(Minecraft mc, String name, boolean down) {
      KeyMapping.set(pilotKey(mc, name).getKey(), down);
   }

   private static void heli(Minecraft mc, String name, boolean down) {
      for (KeyMapping k : mc.options.keyMappings) {
         if (k.getName().equals("key.ivf_helicopter." + name)) {
            KeyMapping.set(k.getKey(), down);
            return;
         }
      }

      throw new IllegalStateException("No key " + name);
   }

   private PredictionSweepSmoke() {
   }

   private static void subjects() {
      String w = WANTED.toLowerCase(Locale.ROOT);
      List<String> ids = Arrays.asList(w.split("[,\\s]+"));
      boolean all = w.equals("all");
      if (!all && !ids.contains("wheeled")) {
         for (HumveeVariant v : HumveeVariant.values()) {
            if (ids.contains(v.id())) {
               SUBJECTS.add(new PredictionSweepSmoke.Wheeled(v));
            }
         }
      } else {
         for (HumveeVariant vx : HumveeVariant.values()) {
            SUBJECTS.add(new PredictionSweepSmoke.Wheeled(vx));
         }
      }

      if (!all && !ids.contains("tracked")) {
         for (TrackedSpec spec : TrackedSpec.all()) {
            if (ids.contains(spec.entityId())) {
               SUBJECTS.add(new PredictionSweepSmoke.Tracked(spec));
            }
         }
      } else {
         for (TrackedSpec specx : TrackedSpec.all()) {
            SUBJECTS.add(new PredictionSweepSmoke.Tracked(specx));
         }
      }

      if (all || ids.contains("air") || ids.contains("su25")) {
         SUBJECTS.add(new PredictionSweepSmoke.Su25Run(""));
      }

      if (all || ids.contains("air") || ids.contains("su25_takeoff")) {
         SUBJECTS.add(new PredictionSweepSmoke.Su25Run("takeoff"));
      }

      if (all || ids.contains("air") || ids.contains("ah1z")) {
         SUBJECTS.add(new PredictionSweepSmoke.Ah1zRun());
      }

      if (SUBJECTS.isEmpty()) {
         throw new IllegalStateException("Prediction sweep: nothing named " + WANTED);
      }
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.sweepReport"));
   }

   @SubscribeEvent
   public static void server(ServerTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END && subject != null && entityId != null) {
         Minecraft mc = Minecraft.getInstance();
         IntegratedServer server = mc.getSingleplayerServer();
         if (server != null) {
            Entity entity = server.overworld().getEntity(entityId);
            if (entity == null) {
               serverView = null;
            } else {
               try {
                  serverView = new PredictionSweepSmoke.ServerView(subject.serverRoot(entity), subject.clientDriven(entity), server.overworld().getGameTime());
               } catch (RuntimeException var10) {
                  serverView = null;
               }

               PredictionSweepSmoke.ServerView view = serverView;
               if (view != null && view.root() != null && view.clientDriven() && phase == 5) {
                  BodyState now = view.root();
                  if (previousServer != null && view.tick() == previousServerTick + 1L) {
                     Vec3 expected = previousServer.linearVelocity().add(now.linearVelocity()).multiply(0.025);
                     Vec3 moved = now.position().subtract(previousServer.position());
                     if (previousMoved != null) {
                        double lurch = moved.subtract(previousMoved)
                           .subtract(now.linearVelocity().subtract(previousServer.linearVelocity()).multiply(0.05))
                           .length();
                        serverLurchMax = Math.max(serverLurchMax, lurch);
                        if (lurch > 0.1) {
                           serverLurches++;
                        }

                        serverMeasured++;
                     }

                     if (expected.length() > 0.15 && moved.length() < expected.length() * 0.3) {
                        serverStops++;
                     }

                     previousMoved = moved;
                  } else {
                     previousMoved = null;
                  }

                  previousServer = now;
                  previousServerTick = view.tick();
               } else {
                  previousServer = null;
                  previousMoved = null;
               }
            }
         }
      }
   }

   private static Entity vehicle(Minecraft mc) {
      if (mc.level != null && entityId != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e.getUUID().equals(entityId)) {
               return e;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static double heading(BodyState s) {
      Vec3 f = s.rotation().rotate(Vec3.Z);
      return Math.atan2(f.x(), f.z());
   }

   private static void keys(Minecraft mc, boolean up, boolean down, boolean left, boolean right) {
      mc.options.keyUp.setDown(up);
      mc.options.keyDown.setDown(down);
      mc.options.keyLeft.setDown(left);
      mc.options.keyRight.setDown(right);
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !finished && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (!opened) {
               if (mc.getOverlay() == null && IvfClientEvents.shader() != null) {
                  subjects();
                  mc.options.renderDistance().set(CORRIDOR > 8 ? 10 : 5);
                  mc.options.simulationDistance().set(CORRIDOR > 8 ? 10 : 6);
                  mc.options.enableVsync().set(false);
                  GameRules rules = new GameRules();
                  ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
                  ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
                  LevelSettings settings = new LevelSettings(
                     "IVF prediction sweep", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
                  );
                  mc.createWorldOpenFlows()
                     .createFreshLevel(
                        "ivf-sweep-" + System.currentTimeMillis(),
                        settings,
                        new WorldOptions(1167L, false, false),
                        access -> ((WorldPreset)access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                     );
                  opened = true;
                  phase = 0;
                  phaseTick = ticks;
                  return;
               }

               return;
            }

            if (mc.player == null || !mc.hasSingleplayerServer() || mc.level == null) {
               return;
            }

            if (mc.screen instanceof PauseScreen) {
               mc.setScreen(null);
            }

            IntegratedServer server = mc.getSingleplayerServer();
            UUID playerId = mc.player.getUUID();
            switch (phase) {
               case 0:
                  if (ticks - phaseTick < 60) {
                     return;
                  }

                  action = CompletableFuture.runAsync(() -> {
                     ServerLevel level = server.overworld();

                     for (int x = -(CORRIDOR > 8 ? 8 : 3); x <= (CORRIDOR > 8 ? 8 : 3); x++) {
                        for (int z = -2; z <= CORRIDOR; z++) {
                           level.getChunk(x, z);
                           if (CORRIDOR > 8) {
                              level.setChunkForced(x, z, true);
                           }
                        }
                     }

                     ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                     level.setDayTime(6000L);
                     ServerPlayer p = server.getPlayerList().getPlayer(playerId);
                     p.teleportTo(level, 8.0, ground + 2.3, 2.0, 60.0F, 10.0F);
                     p.getAbilities().flying = true;
                     p.onUpdateAbilities();
                  }, server);
                  phase = 1;
                  phaseTick = ticks;
                  break;
               case 1:
                  if (!action.isDone()) {
                     return;
                  }

                  if (++index >= SUBJECTS.size()) {
                     finish(
                        mc,
                        FAILS.isEmpty() ? "PASS: " + SUBJECTS.size() + " vehicles" : "FAIL: " + FAILS.size() + " of " + SUBJECTS.size() + " vehicles: " + FAILS
                     );
                     return;
                  }

                  subject = SUBJECTS.get(index);
                  entityId = null;
                  serverView = null;
                  reset();
                  PredictionSweepSmoke.Subject chosen = subject;
                  action = CompletableFuture.runAsync(() -> {
                     ServerLevel level = server.overworld();
                     ServerPlayer p = server.getPlayerList().getPlayer(playerId);
                     p.stopRiding();
                     p.teleportTo(level, 8.0, ground + 2.3, 2.0, 60.0F, 10.0F);
                     Entity e = chosen.spawn(level, 0.0, ground, 8.0);
                     if (e == null) {
                        throw new IllegalStateException("Cannot spawn " + chosen.id());
                     } else {
                        entityId = e.getUUID();
                     }
                  }, server);
                  phase = 2;
                  phaseTick = ticks;
                  break;
               case 2:
                  if (!action.isDone()) {
                     return;
                  }

                  Entity ex = vehicle(mc);
                  if (ex != null && subject.ready(ex)) {
                     if (ticks - phaseTick < 60) {
                        return;
                     }

                     PredictionSweepSmoke.Subject chosenSubject = subject;
                     UUID id = entityId;
                     action = CompletableFuture.runAsync(() -> {
                        ServerLevel level = server.overworld();
                        Entity entity = level.getEntity(id);
                        ServerPlayer p = server.getPlayerList().getPlayer(playerId);
                        if (!chosenSubject.mount(entity, p)) {
                           throw new IllegalStateException(chosenSubject.id() + ": cannot seat the driver");
                        }
                     }, server);
                     phase = 3;
                     phaseTick = ticks;
                     break;
                  }

                  if (ticks - phaseTick > 600) {
                     throw new IllegalStateException(subject.id() + ": never got its poses");
                  }

                  return;
               case 3: {
                  if (!action.isDone()) {
                     return;
                  }

                  Entity ex2 = vehicle(mc);
                  if (ex2 != null && subject.driverSeated(ex2, mc.player)) {
                     mc.setScreen(null);
                     mc.options.setCameraType(CameraType.FIRST_PERSON);
                     phase = 4;
                     phaseTick = ticks;
                  } else if (ticks - phaseTick > 200) {
                     throw new IllegalStateException(subject.id() + ": the driver never sat down");
                  }
                  break;
               }
               case 4:
                  if (ticks - phaseTick > 30) {
                     phase = 5;
                     phaseTick = ticks;
                     subject.drive(mc, 0, false, false);
                  }
                  break;
               case 5:
                  drive(mc);
                  break;
               case 6:
                  Entity e = vehicle(mc);
                  subject.stop(mc);
                  BodyState root = e == null ? null : subject.root(e);
                  PredictionSweepSmoke.ServerView view = serverView;
                  if (!subject.settles()) {
                     if (ticks - phaseTick > 20) {
                        verdict(mc);
                     }

                     return;
                  }

                  boolean fresh = view != null && view.tick() >= server.overworld().getGameTime() - 3L;
                  boolean stopped = fresh
                     && root != null
                     && root.linearVelocity().length() < 0.05
                     && (view == null || view.root() == null || view.root().linearVelocity().length() < 0.05);
                  if (stopped && ticks - phaseTick > 60 || ticks - phaseTick > subject.restTicks()) {
                     if (root != null && view != null && view.root() != null) {
                        finalGap = root.position().subtract(view.root().position()).length();
                        restDetail = String.format(
                           Locale.ROOT,
                           "here %s v %.3f, server %s v %.3f",
                           root.position(),
                           root.linearVelocity().length(),
                           view.root().position(),
                           view.root().linearVelocity().length()
                        );
                     }

                     verdict(mc);
                  }
                  break;
               case 7: {
                  subject.release(mc);
                  if (ticks - phaseTick < 5) {
                     return;
                  }

                  UUID id = entityId;
                  action = CompletableFuture.runAsync(() -> {
                     ServerLevel level = server.overworld();
                     ServerPlayer p = server.getPlayerList().getPlayer(playerId);
                     p.stopRiding();
                     Entity e2 = level.getEntity(id);
                     if (e2 != null) {
                        e2.discard();
                     }
                  }, server);
                  entityId = null;
                  subject = null;
                  phase = 1;
                  phaseTick = ticks;
               }
            }
         } catch (Exception var9) {
            var9.printStackTrace();
            finish(mc, "FAIL: " + var9);
         }
      }
   }

   private static void reset() {
      serverLurchMax = 0.0;
      serverMeasured = 0;
      serverStops = 0;
      serverLurches = 0;
      previousServer = null;
      jumps = 0;
      serverTicks = 0;
      followedTicks = 0;
      predictedTicks = 0;
      driverTicks = 0;
      maxSpeed = 0.0;
      maxGap = 0.0;
      maxJump = 0.0;
      finalGap = Double.NaN;
      previousVelocity = null;
      previousPosition = null;
      headingBefore = Double.NaN;
      pressNanos = 0L;
      steerResponseMs = Double.NaN;
      lostDriver = false;
      gearRequested = false;
      rotateAt = -1;
      restDetail = "";
      jumpAges.clear();
   }

   private static void drive(Minecraft mc) {
      int age = ticks - phaseTick;
      Entity e = vehicle(mc);
      if (e == null) {
         throw new IllegalStateException(subject.id() + ": vehicle gone");
      } else if (!subject.driverSeated(e, mc.player)) {
         lostDriver = true;
         phase = 6;
         phaseTick = ticks;
         subject.release(mc);
      } else {
         boolean left = age >= 80 && age < 92;
         boolean right = age >= 140 && age < 152;
         subject.drive(mc, age, left, right);
         BodyState root = subject.root(e);
         if (root != null) {
            driverTicks++;
            if (subject.predicting(e)) {
               predictedTicks++;
            }

            PredictionSweepSmoke.ServerView view = serverView;
            if (view != null) {
               serverTicks++;
               if (view.clientDriven()) {
                  followedTicks++;
               }
            }

            if (age == 79) {
               headingBefore = heading(root);
               pressNanos = System.nanoTime();
            }

            if (age >= 80
               && Double.isNaN(steerResponseMs)
               && !Double.isNaN(headingBefore)
               && Math.abs(angle(heading(root) - headingBefore)) > Math.toRadians(0.6)) {
               steerResponseMs = (System.nanoTime() - pressNanos) / 1000000.0;
            }

            Vec3 position = root.position();
            Vec3 velocity = root.linearVelocity();
            if (previousPosition != null) {
               Vec3 expected = previousVelocity.add(velocity).multiply(0.025);
               double error = position.subtract(previousPosition).subtract(expected).length();
               if (error > maxJump) {
                  maxJump = error;
               }

               if (error > 0.35) {
                  jumps++;
                  if (jumpAges.size() < 8) {
                     jumpAges.add(String.format(Locale.ROOT, "%d:%.1fm@%.0fm/s%s", age, error, velocity.length(), subject.predicting(e) ? "" : " replica"));
                  }
               }
            }

            previousPosition = position;
            previousVelocity = velocity;
            maxSpeed = Math.max(maxSpeed, velocity.length());
            if (view != null && view.root() != null) {
               maxGap = Math.max(maxGap, position.subtract(view.root().position()).length());
            }

            if (age >= subject.driveTicks()) {
               phase = 6;
               phaseTick = ticks;
            }
         }
      }
   }

   private static double angle(double a) {
      while (a > Math.PI) {
         a -= Math.PI * 2;
      }

      while (a < -Math.PI) {
         a += Math.PI * 2;
      }

      return a;
   }

   private static void verdict(Minecraft mc) {
      double predicted = driverTicks == 0 ? 0.0 : 100.0 * predictedTicks / driverTicks;
      double followed = serverTicks == 0 ? 0.0 : 100.0 * followedTicks / serverTicks;
      ArrayList<String> why = new ArrayList<>();
      boolean prediction = !"false".equals(System.getProperty("ivf.clientPrediction"));
      if (driverTicks < subject.driveTicks() / 2) {
         why.add("drove only " + driverTicks + " ticks" + (lostDriver ? " (driver thrown out)" : ""));
      }

      if (prediction && predicted < 80.0) {
         why.add(String.format(Locale.ROOT, "stepped here %.0f%% of the drive", predicted));
      }

      if (prediction && followed < 80.0) {
         why.add(String.format(Locale.ROOT, "server followed %.0f%%", followed));
      }

      if (jumps > 0) {
         why.add(jumps + " jumps over 0.35 m (largest " + String.format(Locale.ROOT, "%.2f", maxJump) + " m)");
      }

      if (subject.settles() && (Double.isNaN(finalGap) || finalGap > 0.6)) {
         why.add("at rest the two differ by " + (Double.isNaN(finalGap) ? "?" : String.format(Locale.ROOT, "%.2f", finalGap)) + " m");
      }

      String line = String.format(
         Locale.ROOT,
         "IVF SWEEP %s: %s | stepped here %.0f%%, server followed %.0f%%, steer on screen after %s ms, largest jump %.3f m (%d over 0.35), gap in motion up to %.1f m, at rest %s m, top speed %.1f m/s, drove %d ticks%s",
         subject.id(),
         why.isEmpty() ? "ok" : "FAIL " + why,
         predicted,
         followed,
         Double.isNaN(steerResponseMs) ? "-" : String.format(Locale.ROOT, "%.0f", steerResponseMs),
         maxJump,
         jumps,
         maxGap,
         Double.isNaN(finalGap) ? "?" : String.format(Locale.ROOT, "%.3f", finalGap),
         maxSpeed,
         driverTicks,
         lostDriver ? ", driver lost" : ""
      );
      line = line
         + String.format(
            Locale.ROOT,
            " | server's copy over %d ticks: largest lurch %.3f m, %d over 0.1 m, %d stood",
            serverMeasured,
            serverLurchMax,
            serverLurches,
            serverStops
         );
      if (finalGap > 0.05) {
         line = line + " [" + restDetail + "]";
      }

      if (!jumpAges.isEmpty()) {
         line = line + " jumps at tick:size@speed " + jumpAges;
      }

      System.out.println(line);
      SUMMARY.add(line);
      if (!why.isEmpty()) {
         FAILS.add(subject.id());
      }

      phase = 7;
      phaseTick = ticks;
   }

   private static void finish(Minecraft mc, String result) {
      if (!finished) {
         finished = true;

         try {
            Files.createDirectories(output());
            Files.writeString(output().resolve("result.txt"), result + System.lineSeparator());
            Files.writeString(output().resolve("summary.txt"), String.join(System.lineSeparator(), SUMMARY) + System.lineSeparator());
         } catch (Exception var3) {
         }

         System.out.println("IVF SWEEP " + result);
         mc.execute(mc::stop);
      }
   }

   private record Ah1zRun() implements PredictionSweepSmoke.Subject {
      @Override
      public String id() {
         return "ah1z";
      }

      @Override
      public int driveTicks() {
         return 440;
      }

      @Override
      public boolean settles() {
         return false;
      }

      @Override
      public Entity spawn(ServerLevel level, double x, double ground, double z) {
         return Ah1zEntity.spawn(level, x, ground, z, 0.0F);
      }

      @Override
      public boolean mount(Entity entity, ServerPlayer player) {
         Ah1zEntity h = (Ah1zEntity)entity;
         h.assembly().startEnginesForTest();
         return h.mount(player, 0);
      }

      @Override
      public BodyState root(Entity entity) {
         Ah1zEntity h = (Ah1zEntity)entity;
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w != null && w.hasAuxiliary(h) ? w.physics().state(h.assembly().fuselage()) : null;
      }

      @Override
      public boolean predicting(Entity entity) {
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w != null && w.predicting(entity);
      }

      @Override
      public boolean clientDriven(Entity entity) {
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w != null && w.clientDriven(entity);
      }

      @Override
      public BodyState serverRoot(Entity entity) {
         return this.root(entity);
      }

      @Override
      public boolean driverSeated(Entity entity, Player player) {
         return player.getVehicle() == entity && Helicopters.pilot((AircraftEntity)entity) == player;
      }

      @Override
      public boolean ready(Entity entity) {
         VehicleWorld.Drivable d = ((Ah1zEntity)entity).assembly().drivable();
         return d == null || d.ready();
      }

      @Override
      public void drive(Minecraft mc, int age, boolean left, boolean right) {
         PredictionSweepSmoke.heli(mc, "collective_up", age >= 20 && age < 100);
         PredictionSweepSmoke.heli(mc, "cyclic_forward", age >= 100 && age < 360);
         PredictionSweepSmoke.heli(mc, "pedal_left", left);
         PredictionSweepSmoke.heli(mc, "pedal_right", right);
         PredictionSweepSmoke.heli(mc, "cyclic_left", age >= 380 && age < 410);
      }

      @Override
      public void stop(Minecraft mc) {
         this.release(mc);
         PredictionSweepSmoke.heli(mc, "cyclic_aft", true);
      }

      @Override
      public void release(Minecraft mc) {
         for (String name : List.of(
            "collective_up", "collective_down", "cyclic_forward", "cyclic_aft", "cyclic_left", "cyclic_right", "pedal_left", "pedal_right"
         )) {
            PredictionSweepSmoke.heli(mc, name, false);
         }
      }
   }

   private record ServerView(BodyState root, boolean clientDriven, long tick) {
   }

   private record Su25Run(String mode) implements PredictionSweepSmoke.Subject {
      @Override
      public String id() {
         return this.mode.isEmpty() ? "su25" : "su25_" + this.mode;
      }

      @Override
      public int driveTicks() {
         String var1 = this.mode;
         byte var2 = -1;
         switch (var1.hashCode()) {
            case -1544792184:
               if (var1.equals("takeoff")) {
                  var2 = 0;
               }
            default:
               return switch (var2) {
                  case 0 -> 680;
                  default -> 180;
               };
         }
      }

      @Override
      public int restTicks() {
         return 600;
      }

      @Override
      public boolean settles() {
         return this.mode.isEmpty();
      }

      @Override
      public Entity spawn(ServerLevel level, double x, double ground, double z) {
         return Su25Entity.spawn(level, x, ground, z, 0.0F);
      }

      @Override
      public boolean mount(Entity entity, ServerPlayer player) {
         Su25Entity s = (Su25Entity)entity;
         s.assembly().startEnginesForTest();
         if (!s.mount(player)) {
            return false;
         } else {
            s.control(player, new Su25Network.Controls(s.getId(), 0L, 0.0F, 0.0F, 0.0F, 0.0F, true, 0.0F, false, true, 0.0F, 0.0F));
            return true;
         }
      }

      @Override
      public BodyState root(Entity entity) {
         Su25Entity s = (Su25Entity)entity;
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w != null && w.hasAuxiliary(s) ? s.assembly().fuselagePose() : null;
      }

      @Override
      public boolean predicting(Entity entity) {
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w != null && w.predicting(entity);
      }

      @Override
      public boolean clientDriven(Entity entity) {
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w != null && w.clientDriven(entity);
      }

      @Override
      public BodyState serverRoot(Entity entity) {
         return this.root(entity);
      }

      @Override
      public boolean driverSeated(Entity entity, Player player) {
         return player.getVehicle() == entity && ((Su25Entity)entity).getControllingPassenger() == player;
      }

      @Override
      public boolean ready(Entity entity) {
         VehicleWorld.Drivable d = ((Su25Entity)entity).assembly().drivable();
         return d == null || d.ready();
      }

      @Override
      public void drive(Minecraft mc, int age, boolean left, boolean right) {
         PredictionSweepSmoke.hold(mc, "throttle_up", true);
         PredictionSweepSmoke.hold(mc, "throttle_down", false);
         PredictionSweepSmoke.hold(mc, "brakes", false);
         PredictionSweepSmoke.hold(mc, "pedal_left", left);
         PredictionSweepSmoke.hold(mc, "pedal_right", right);
         if (!this.mode.isEmpty()) {
            Entity e = PredictionSweepSmoke.vehicle(mc);
            BodyState root = e == null ? null : this.root(e);
            if (root != null && age >= 160) {
               double u = PredictionSweepSmoke.heading(root) + 0.8 * root.angularVelocity().y();
               PredictionSweepSmoke.hold(mc, "pedal_right", u > 0.04);
               PredictionSweepSmoke.hold(mc, "pedal_left", u < -0.04);
            }

            if (root != null && PredictionSweepSmoke.rotateAt < 0 && age >= 100 && root.linearVelocity().length() > 56.0) {
               PredictionSweepSmoke.rotateAt = age;
            }

            int since = PredictionSweepSmoke.rotateAt < 0 ? -1 : age - PredictionSweepSmoke.rotateAt;
            PredictionSweepSmoke.hold(mc, "stick_back", since >= 0 && since < 8);
            if (since >= 40 && !PredictionSweepSmoke.gearRequested && root != null && root.position().y() - PredictionSweepSmoke.ground > 8.0) {
               KeyMapping.click(PredictionSweepSmoke.pilotKey(mc, "gear").getKey());
               PredictionSweepSmoke.gearRequested = true;
            }
         }
      }

      @Override
      public void stop(Minecraft mc) {
         this.release(mc);
         PredictionSweepSmoke.hold(mc, "throttle_down", true);
         PredictionSweepSmoke.hold(mc, "brakes", true);
      }

      @Override
      public void release(Minecraft mc) {
         for (String name : List.of("throttle_up", "throttle_down", "brakes", "pedal_left", "pedal_right", "stick_back", "stick_left", "stick_right")) {
            PredictionSweepSmoke.hold(mc, name, false);
         }
      }
   }

   private interface Subject {
      String id();

      Entity spawn(ServerLevel var1, double var2, double var4, double var6);

      boolean mount(Entity var1, ServerPlayer var2);

      BodyState root(Entity var1);

      boolean predicting(Entity var1);

      boolean clientDriven(Entity var1);

      BodyState serverRoot(Entity var1);

      boolean driverSeated(Entity var1, Player var2);

      boolean ready(Entity var1);

      default int driveTicks() {
         return PredictionSweepSmoke.DRIVE_TICKS;
      }

      default int restTicks() {
         return 240;
      }

      default boolean settles() {
         return true;
      }

      default void drive(Minecraft mc, int age, boolean left, boolean right) {
         PredictionSweepSmoke.keys(mc, true, false, left, right);
      }

      default void stop(Minecraft mc) {
         PredictionSweepSmoke.keys(mc, false, true, false, false);
      }

      default void release(Minecraft mc) {
         PredictionSweepSmoke.keys(mc, false, false, false, false);
      }
   }

   private record Tracked(TrackedSpec spec) implements PredictionSweepSmoke.Subject {
      @Override
      public String id() {
         return this.spec.entityId();
      }

      @Override
      public Entity spawn(ServerLevel level, double x, double ground, double z) {
         return Bmp2Entity.spawn(level, x, ground + 0.3, z, 0.0F, this.spec, false);
      }

      @Override
      public boolean mount(Entity entity, ServerPlayer player) {
         return ((Bmp2Entity)entity).mount(player, 0);
      }

      @Override
      public BodyState root(Entity entity) {
         Bmp2Entity b = (Bmp2Entity)entity;
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w != null && w.hasAuxiliary(b) ? b.hullPose() : null;
      }

      @Override
      public boolean predicting(Entity entity) {
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w != null && w.predicting(entity);
      }

      @Override
      public boolean clientDriven(Entity entity) {
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w != null && w.clientDriven(entity);
      }

      @Override
      public BodyState serverRoot(Entity entity) {
         Bmp2Entity b = (Bmp2Entity)entity;
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w != null && w.hasAuxiliary(b) ? b.hullPose() : null;
      }

      @Override
      public boolean driverSeated(Entity entity, Player player) {
         return player.getVehicle() == entity && ((Bmp2Entity)entity).seat(player) == 0;
      }

      @Override
      public boolean ready(Entity entity) {
         VehicleWorld.Drivable d = ((Bmp2Entity)entity).assembly().drivable();
         return d == null || d.ready();
      }

      @Override
      public void stop(Minecraft mc) {
         PredictionSweepSmoke.keys(mc, false, false, false, false);
         mc.options.keyJump.setDown(true);
      }

      @Override
      public void release(Minecraft mc) {
         PredictionSweepSmoke.keys(mc, false, false, false, false);
         mc.options.keyJump.setDown(false);
      }
   }

   private record Wheeled(HumveeVariant variant) implements PredictionSweepSmoke.Subject {
      @Override
      public String id() {
         return this.variant.id();
      }

      @Override
      public Entity spawn(ServerLevel level, double x, double ground, double z) {
         return HumveeEntity.spawn(level, x, ground + Math.max(0.25, this.variant.rootGround() + 0.1), z, 0.0F, this.variant, HumveeLivery.GREEN);
      }

      @Override
      public boolean mount(Entity entity, ServerPlayer player) {
         return ((HumveeEntity)entity).mount(player, 0);
      }

      @Override
      public BodyState root(Entity entity) {
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w == null ? null : w.root((HumveeEntity)entity);
      }

      @Override
      public boolean predicting(Entity entity) {
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w != null && w.predicting((HumveeEntity)entity);
      }

      @Override
      public boolean clientDriven(Entity entity) {
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w != null && w.clientDriven((HumveeEntity)entity);
      }

      @Override
      public BodyState serverRoot(Entity entity) {
         VehicleWorld w = VehicleWorld.find(entity.level());
         return w == null ? null : w.root((HumveeEntity)entity);
      }

      @Override
      public boolean driverSeated(Entity entity, Player player) {
         return player.getVehicle() == entity && ((HumveeEntity)entity).seat(player) == 0;
      }

      @Override
      public boolean ready(Entity entity) {
         HumveeEntity h = (HumveeEntity)entity;
         return h.poseBuffer.ready() && h.telemetry != null;
      }
   }
}
