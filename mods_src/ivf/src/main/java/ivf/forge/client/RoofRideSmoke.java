package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import ivf.forge.ForgeCollisionScene;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.SurfaceAttachment;
import ivf.physics.math.Vec3;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class RoofRideSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.roofRideSmoke");
   private static final double HUMVEE_SPEED = 10.0;
   private static final double BMP2_SPEED = 7.0;
   private static final double DRIFT = 0.05;
   private static final double STEP = 0.05;
   private static final double SERVER_DRIFT = 0.1;
   private static int stage;
   private static int ticks;
   private static int since;
   private static boolean done;
   private static UUID humvee;
   private static UUID tank;
   private static UUID stand;
   private static CompletableFuture<Void> action;
   private static final List<String> notes = new ArrayList<>();
   private static final StringBuilder start = new StringBuilder("vehicle,tick,speed,dx,dy,dz,vx,vy,vz,ground,support\n");
   private static final StringBuilder trace = new StringBuilder(
      "vehicle,frame,clock,speed,player_x,player_y,player_z,observer_x,observer_y,observer_z,attach_x,attach_y,attach_z\n"
   );
   private static RoofRideSmoke.Driving driving;
   private static volatile boolean serverMeasuring;
   private static long sequence;
   private static Vec3 playerRest;
   private static Vec3 observerRest;
   private static Vec3 serverRest;
   private static final List<Vec3> restPlayer = new ArrayList<>();
   private static final List<Vec3> restObserver = new ArrayList<>();
   private static final List<Vec3> restServer = Collections.synchronizedList(new ArrayList<>());
   private static volatile boolean resting;
   private static volatile boolean measuring;
   private static int samples;
   private static int offGround;
   private static int frames;
   private static int restTicks;
   private static int restOffGround;
   private static double speed;
   private static double playerDrift;
   private static double playerJump;
   private static double observerDrift;
   private static double observerJump;
   private static double attachError;
   private static double forwardSum;
   private static double observerForwardSum;
   private static volatile double serverDrift;
   private static volatile int serverSamples;
   private static volatile int serverOffGround;
   private static Vec3 lastPlayer;
   private static Vec3 lastObserver;

   private RoofRideSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.roofRideReport"));
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static ServerPlayer player(MinecraftServer s) {
      return s.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
   }

   private static void next(int s) {
      stage = s;
      since = ticks;
      System.out.println("IVF ROOF stage=" + s);
   }

   private static Vec3 local(BodyState body, Vec3 point) {
      return body.rotation().conjugate().rotate(point.subtract(body.position()));
   }

   private static Vec3 vec(net.minecraft.world.phys.Vec3 v) {
      return new Vec3(v.x, v.y, v.z);
   }

   private static BodyState drawn(Entity vehicle, String body, double partial) {
      if (vehicle instanceof HumveeEntity h) {
         return VehicleWorld.get(h.level()).rendered(h, partial).snapshot().bodies().get(body == null ? h.rig().car().chassis().id() : body);
      } else {
         return vehicle instanceof Bmp2Entity b
            ? b.assembly().binding().renderFrame(partial).snapshot().bodies().get(body == null ? b.rig().hull().id() : body)
            : null;
      }
   }

   private static BodyState serverRoot(Entity vehicle) {
      if (vehicle instanceof HumveeEntity h) {
         return VehicleWorld.get(h.level()).root(h);
      } else {
         return vehicle instanceof Bmp2Entity b ? b.assembly().owner().physics().state(b.rig().hull()) : null;
      }
   }

   private static double serverSpeed(Entity vehicle) {
      return vehicle instanceof HumveeEntity h ? Math.abs(h.rig().speed()) : (vehicle instanceof Bmp2Entity b ? Math.abs(b.rig().speed()) : 0.0);
   }

   private static Entity vehicle(Level level, UUID id) {
      if (level instanceof ServerLevel server) {
         return server.getEntity(id);
      } else {
         for (Entity e : ((ClientLevel)level).entitiesForRendering()) {
            if (e.getUUID().equals(id)) {
               return e;
            }
         }

         return null;
      }
   }

   private static Vec3 mean(List<Vec3> points) {
      Vec3 sum = Vec3.ZERO;

      for (Vec3 p : points) {
         sum = sum.add(p);
      }

      return sum.multiply(1.0 / points.size());
   }

   @SubscribeEvent
   public static void serverTick(ServerTickEvent event) {
      RoofRideSmoke.Driving d = driving;
      if (ENABLED && !done && d != null) {
         MinecraftServer s = event.getServer();
         Entity vehicle = s.overworld().getEntity(d.vehicle());
         if (vehicle != null) {
            if (event.phase == Phase.START) {
               double v = serverSpeed(vehicle);
               float throttle = (float)Math.max(0.0, Math.min(1.0, (d.speed() - v) * 0.5));
               boolean stop = d.speed() <= 0.0;
               if (vehicle instanceof HumveeEntity h) {
                  h.control(
                     d.driver(),
                     new VehicleNetwork.Controls(h.getId(), ++sequence, stop ? 0.0F : throttle, stop ? 1.0F : 0.0F, 0.0F, false, false, false, false, false)
                  );
               } else if (vehicle instanceof Bmp2Entity b) {
                  b.control(
                     d.driver(),
                     new TrackedNetwork.Controls(b.getId(), ++sequence, stop ? 0.0F : throttle, 0.0F, stop, false, false, 0.0F, 0.0F, false, -1, false)
                  );
               }
            } else {
               ServerPlayer p = player(s);
               if (p != null) {
                  Vec3 feet = local(serverRoot(vehicle), vec(p.position()));
                  if (!serverMeasuring) {
                     if (resting) {
                        restServer.add(feet);
                     }
                  } else if (serverRest != null && !(serverSpeed(vehicle) < d.speed() * 0.85)) {
                     serverDrift = Math.max(serverDrift, feet.subtract(serverRest).length());
                     serverSamples++;
                     if (!p.onGround()) {
                        serverOffGround++;
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderLevelStageEvent event) {
      if (ENABLED && !done && event.getStage() == Stage.AFTER_ENTITIES && (resting || measuring)) {
         Minecraft mc = Minecraft.getInstance();
         double partial = event.getPartialTick();
         Entity vehicle = vehicle(mc.level, stage < 20 ? humvee : tank);
         if (vehicle != null && mc.player != null) {
            BodyState root = drawn(vehicle, null, partial);
            if (root != null) {
               Vec3 player = local(root, vec(mc.player.getPosition((float)partial)));
               Entity standEntity = null;

               for (Entity e : mc.level.entitiesForRendering()) {
                  if (e.getUUID().equals(stand)) {
                     standEntity = e;
                  }
               }

               Vec3 observer = standEntity == null ? null : local(root, vec(standEntity.getPosition((float)partial)));
               if (resting) {
                  restPlayer.add(player);
                  if (observer != null) {
                     restObserver.add(observer);
                  }
               } else if (playerRest != null && !(speed < (stage < 20 ? 10.0 : 7.0) * 0.85)) {
                  frames++;
                  Vec3 drift = player.subtract(playerRest);
                  playerDrift = Math.max(playerDrift, drift.length());
                  forwardSum = forwardSum + drift.z();
                  if (lastPlayer != null) {
                     playerJump = Math.max(playerJump, player.subtract(lastPlayer).length());
                  }

                  lastPlayer = player;
                  Vec3 attach = null;
                  SurfaceAttachment support = ForgeCollisionScene.standingOn(mc.player);
                  if (support != null) {
                     BodyState body = drawn(vehicle, support.body().id(), partial);
                     if (body != null) {
                        attach = body.worldPoint(support.localFeet());
                        attachError = Math.max(attachError, attach.subtract(vec(mc.player.getPosition((float)partial))).length());
                        attach = local(root, attach);
                     }
                  }

                  if (observer != null && observerRest != null) {
                     Vec3 o = observer.subtract(observerRest);
                     observerDrift = Math.max(observerDrift, o.length());
                     observerForwardSum = observerForwardSum + o.z();
                     if (lastObserver != null) {
                        observerJump = Math.max(observerJump, observer.subtract(lastObserver).length());
                     }

                     lastObserver = observer;
                  }

                  samples++;
                  if (trace.length() < 4000000) {
                     trace.append(
                        String.format(
                           Locale.ROOT,
                           "%s,%d,%.4f,%.3f,%.4f,%.4f,%.4f,%s,%s\n",
                           stage < 20 ? "humvee" : "bmp2",
                           frames,
                           VehicleWorld.get(mc.level).clientPresentationTick() + partial,
                           speed,
                           drift.x(),
                           drift.y(),
                           drift.z(),
                           observer != null && observerRest != null
                              ? String.format(
                                 Locale.ROOT,
                                 "%.4f,%.4f,%.4f",
                                 observer.subtract(observerRest).x(),
                                 observer.subtract(observerRest).y(),
                                 observer.subtract(observerRest).z()
                              )
                              : ",,",
                           attach == null
                              ? ",,"
                              : String.format(
                                 Locale.ROOT,
                                 "%.4f,%.4f,%.4f",
                                 attach.subtract(playerRest).x(),
                                 attach.subtract(playerRest).y(),
                                 attach.subtract(playerRest).z()
                              )
                        )
                     );
                  }
               } else {
                  lastObserver = null;
                  lastPlayer = null;
               }
            }
         }
      }
   }

   private static void reset() {
      restPlayer.clear();
      restObserver.clear();
      restServer.clear();
      serverRest = null;
      observerRest = null;
      playerRest = null;
      lastObserver = null;
      lastPlayer = null;
      restOffGround = 0;
      restTicks = 0;
      frames = 0;
      offGround = 0;
      samples = 0;
      observerForwardSum = 0.0;
      forwardSum = 0.0;
      attachError = 0.0;
      observerJump = 0.0;
      observerDrift = 0.0;
      playerJump = 0.0;
      playerDrift = 0.0;
      serverDrift = 0.0;
      serverOffGround = 0;
      serverSamples = 0;
   }

   private static void verify(String name) {
      notes.add(
         String.format(
            Locale.ROOT,
            "%s: %d frames at speed; player drawn on the drawn vehicle drifts up to %.3f m from where he stood (mean along the vehicle %+.3f m), frame step up to %.3f m, drawn attachment %.3f m off; %d client ticks off the ground",
            name,
            samples,
            playerDrift,
            forwardSum / Math.max(1, samples),
            playerJump,
            attachError,
            offGround
         )
      );
      notes.add(
         String.format(
            Locale.ROOT,
            "%s: observer (armour stand on the hood, placed by the server) drifts up to %.3f m (mean along %+.3f m), frame step up to %.3f m",
            name,
            observerDrift,
            observerForwardSum / Math.max(1, samples),
            observerJump
         )
      );
      notes.add(
         String.format(
            Locale.ROOT,
            "%s: server player on the server vehicle drifts up to %.3f m over %d ticks, %d ticks off the ground",
            name,
            serverDrift,
            serverSamples,
            serverOffGround
         )
      );
      if (samples < 120) {
         throw new IllegalStateException(name + ": only " + samples + " frames at speed");
      } else if (offGround > 0) {
         throw new IllegalStateException(name + ": the player lost his footing on the moving vehicle for " + offGround + " ticks");
      } else if (playerDrift > 0.05 || playerJump > 0.05) {
         throw new IllegalStateException(name + ": the drawn player slides on the drawn vehicle by " + playerDrift + " m (frame step " + playerJump + " m)");
      } else if (observerDrift > 0.05 || observerJump > 0.05) {
         throw new IllegalStateException(
            name + ": a standing armour stand seen by the client slides on the drawn vehicle by " + observerDrift + " m (frame step " + observerJump + " m)"
         );
      } else if (serverDrift > 0.1) {
         throw new IllegalStateException(name + ": on the server the player is " + serverDrift + " m off where he stands on the server's vehicle");
      }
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

            if (resting && mc.player != null) {
               restTicks++;
               if (!mc.player.onGround()) {
                  restOffGround++;
               }
            }

            if (mc.player != null && (stage == 6 || stage == 26) && samples == 0 && playerRest != null && start.length() < 60000) {
               Entity vehicle = vehicle(mc.level, stage < 20 ? humvee : tank);
               BodyState root = vehicle == null ? null : drawn(vehicle, null, 1.0);
               if (root != null) {
                  SurfaceAttachment support = ForgeCollisionScene.standingOn(mc.player);
                  Vec3 l = local(root, vec(mc.player.position())).subtract(playerRest);
                  net.minecraft.world.phys.Vec3 d = mc.player.getDeltaMovement();
                  start.append(
                     String.format(
                        Locale.ROOT,
                        "%s,%d,%.3f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%s,%s\n",
                        stage < 20 ? "humvee" : "bmp2",
                        ticks - since,
                        serverSpeedClient(vehicle),
                        l.x(),
                        l.y(),
                        l.z(),
                        d.x,
                        d.y,
                        d.z,
                        mc.player.onGround(),
                        support == null ? "-" : support.body().id().substring(support.body().id().lastIndexOf(47) + 1)
                     )
                  );
               }
            }

            if (mc.player != null && mc.level != null && (stage == 6 || stage == 26)) {
               Entity vehicle = vehicle(mc.level, stage < 20 ? humvee : tank);
               speed = vehicle == null ? 0.0 : serverSpeedClient(vehicle);
               if (speed >= (stage < 20 ? 10.0 : 7.0) * 0.85 && !mc.player.onGround()) {
                  offGround++;
               }

               if ((ticks - since) % 40 == 0) {
                  System.out
                     .println(
                        String.format(
                           Locale.ROOT,
                           "IVF ROOF progress stage=%d speed=%.2f samples=%d drift=%.3f jump=%.3f observer=%.3f server=%.3f",
                           stage,
                           speed,
                           samples,
                           playerDrift,
                           playerJump,
                           observerDrift,
                           serverDrift
                        )
                     );
               }
            }

            if (stage >= 2 && mc.level == null) {
               throw new IllegalStateException(
                  "The player left the world: " + (mc.screen instanceof DisconnectedScreen d ? d.getTitle().getString() + " / " + d.children() : mc.screen)
               );
            }

            if (ticks > 9000 || stage > 0 && ticks - since > 1600) {
               throw new IllegalStateException("Roof ride smoke timeout, stage " + stage);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(6);
               mc.options.simulationDistance().set(6);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF roof ride", GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-roof-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(2207L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  s.setFlightAllowed(false);
                  ServerLevel level = s.overworld();

                  for (int x = -3; x <= 3; x++) {
                     for (int z = -2; z <= 5; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  HumveeEntity h = HumveeEntity.spawn(level, 0.0, ground + 0.4, 8.0, 0.0F, HumveeVariant.M1167, HumveeLivery.GREEN);
                  if (h == null) {
                     throw new IllegalStateException("Humvee spawn");
                  } else {
                     humvee = h.getUUID();
                     FakePlayer bot = FakePlayerFactory.get(level, new GameProfile(new UUID(1167L, 77L), "IVFRoofDriver"));
                     if (!h.mount(bot, 0)) {
                        throw new IllegalStateException("bot driver mount");
                     } else {
                        driving = new RoofRideSmoke.Driving(humvee, bot, 0.0);
                        player(s).teleportTo(level, 4.0, ground, 2.0, 0.0F, 0.0F);
                     }
                  }
               });
               next(2);
            } else if (stage == 2 && action.isDone() && ticks - since > 60) {
               board(mc, humvee, new Vec3(0.0, 3.2, -0.5), new Vec3(0.0, 3.2, 1.75));
               next(3);
            } else if (stage == 3 && action.isDone() && ticks - since > 60) {
               reset();
               resting = true;
               serverMeasuring = false;
               next(4);
            } else if (stage == 4 && ticks - since > 30) {
               rest(mc, "Humvee");
               next(5);
            } else if (stage == 5 && action.isDone()) {
               measuring = true;
               serverMeasuring = true;
               driving = new RoofRideSmoke.Driving(humvee, driving.driver(), 10.0);
               next(6);
            } else if (stage == 6 && samples >= 240) {
               measuring = false;
               serverMeasuring = false;
               driving = new RoofRideSmoke.Driving(humvee, driving.driver(), 0.0);
               verify("Humvee");
               next(7);
            } else if (stage == 7 && ticks - since > 60) {
               server(
                  s -> {
                     ServerLevel level = s.overworld();
                     HumveeEntity h = (HumveeEntity)level.getEntity(humvee);
                     BodyState root = VehicleWorld.get(level).root(h);
                     Vec3 at = root.worldPoint(new Vec3(14.0, 0.0, 10.0));
                     Vec3 f = root.rotation().rotate(Vec3.Z);

                     for (int x = -2; x <= 2; x++) {
                        for (int z = -2; z <= 2; z++) {
                           level.getChunk(((int)Math.floor(at.x()) >> 4) + x, ((int)Math.floor(at.z()) >> 4) + z);
                        }
                     }

                     Entity v = level.getEntity(stand);
                     if (v != null) {
                        v.discard();
                     }

                     ServerPlayer p = player(s);
                     p.teleportTo(
                        level,
                        at.x() - 4.0,
                        level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(at.x() - 4.0), (int)Math.floor(at.z())),
                        at.z(),
                        0.0F,
                        0.0F
                     );
                     int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(at.x()), (int)Math.floor(at.z()));
                     Bmp2Entity b = Bmp2Entity.spawn(level, at.x(), y + 0.05, at.z(), (float)(-Math.toDegrees(Math.atan2(f.x(), f.z()))));
                     if (b == null) {
                        throw new IllegalStateException("BMP-2 spawn");
                     } else {
                        tank = b.getUUID();
                        FakePlayer bot = FakePlayerFactory.get(level, new GameProfile(new UUID(1167L, 78L), "IVFRoofTankDriver"));
                        if (!b.mount(bot, 0)) {
                           throw new IllegalStateException("bot BMP-2 driver mount");
                        } else {
                           driving = new RoofRideSmoke.Driving(tank, bot, 0.0);
                        }
                     }
                  }
               );
               next(22);
            } else if (stage == 22 && action.isDone() && ticks - since > 60) {
               board(mc, tank, new Vec3(0.55, 3.2, -2.3), new Vec3(-0.55, 3.2, -2.3));
               next(23);
            } else if (stage == 23 && action.isDone() && ticks - since > 80) {
               reset();
               resting = true;
               next(24);
            } else if (stage == 24 && ticks - since > 30) {
               rest(mc, "BMP-2");
               next(25);
            } else if (stage == 25 && action.isDone()) {
               measuring = true;
               serverMeasuring = true;
               driving = new RoofRideSmoke.Driving(tank, driving.driver(), 7.0);
               next(26);
            } else if (stage == 26 && samples >= 240) {
               measuring = false;
               serverMeasuring = false;
               driving = new RoofRideSmoke.Driving(tank, driving.driver(), 0.0);
               verify("BMP-2");
               next(27);
            } else if (stage == 27 && ticks - since > 80) {
               boolean forward = (ticks - since) / 3 % 2 == 0;
               mc.options.keyUp.setDown(forward);
               mc.options.keyDown.setDown(!forward);
               if (ticks - since > 220) {
                  mc.options.keyUp.setDown(false);
                  mc.options.keyDown.setDown(false);
                  if (ForgeCollisionScene.standingOn(mc.player) == null) {
                     throw new IllegalStateException("BMP-2: after walking on the parked deck the player is off it, at " + mc.player.position());
                  }

                  notes.add("BMP-2 parked: walked to and fro on the deck for 7 s, still connected and on the vehicle");
                  finish("PASS", mc);
               }
            }
         } catch (Throwable var7) {
            var7.printStackTrace();
            finish("FAIL: " + var7 + " stage=" + stage, mc);
         }
      }
   }

   private static double serverSpeedClient(Entity vehicle) {
      if (vehicle instanceof HumveeEntity h && h.telemetry != null) {
         return Math.abs(h.telemetry.speed());
      } else {
         BodyState body = drawn(vehicle, null, 1.0);
         return body == null ? 0.0 : body.linearVelocity().length();
      }
   }

   private static void board(Minecraft mc, UUID id, Vec3 playerAt, Vec3 observerAt) {
      server(s -> {
         ServerLevel level = s.overworld();
         Entity vehicle = level.getEntity(id);
         BodyState root = serverRoot(vehicle);
         Vec3 p = root.worldPoint(playerAt);
         Vec3 o = root.worldPoint(observerAt);
         float yaw = (float)(-Math.toDegrees(Math.atan2(root.rotation().rotate(Vec3.Z).x(), root.rotation().rotate(Vec3.Z).z())));
         player(s).teleportTo(level, p.x(), p.y(), p.z(), yaw, 20.0F);
         ArmorStand v = (ArmorStand)EntityType.ARMOR_STAND.create(level);
         v.setInvulnerable(true);
         v.moveTo(o.x(), o.y(), o.z(), yaw, 0.0F);
         level.addFreshEntity(v);
         stand = v.getUUID();
      });
   }

   private static void rest(Minecraft mc, String name) {
      resting = false;
      if (restPlayer.size() < 20) {
         throw new IllegalStateException(name + ": no rest frames");
      } else {
         SurfaceAttachment support = ForgeCollisionScene.standingOn(mc.player);
         if (support == null) {
            throw new IllegalStateException(
               name
                  + ": the player does not stand on the vehicle (support "
                  + support
                  + ", on ground "
                  + mc.player.onGround()
                  + ", at "
                  + mc.player.position()
                  + ", drawn local "
                  + mean(restPlayer)
                  + ", scene "
                  + ForgeCollisionScene.describe(mc.player)
                  + ")"
            );
         } else {
            notes.add(String.format(Locale.ROOT, "%s at rest: %d of %d client ticks off the ground", name, restOffGround, restTicks));
            playerRest = mean(restPlayer);
            observerRest = restObserver.isEmpty() ? null : mean(restObserver);
            Entity vehicle = vehicle(mc.level, stage < 20 ? humvee : tank);
            notes.add(
               String.format(
                  Locale.ROOT, "%s: the player stands on %s at %s of the drawn hull; stand at %s", name, support.body().id(), playerRest, observerRest
               )
            );
            if (observerRest == null) {
               throw new IllegalStateException(name + ": the armour stand is not on the vehicle");
            } else {
               server(s -> {
                  synchronized (restServer) {
                     if (restServer.isEmpty()) {
                        throw new IllegalStateException(name + ": no server rest ticks");
                     } else {
                        serverRest = mean(restServer);
                     }
                  }
               });
            }
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      driving = null;
      mc.options.keyUp.setDown(false);
      mc.options.keyDown.setDown(false);

      try {
         Files.createDirectories(output());
         Files.writeString(output().resolve("result.txt"), result + "\n");
         Files.write(output().resolve("notes.txt"), notes);
         Files.writeString(output().resolve("frames.csv"), trace);
         Files.writeString(output().resolve("start.csv"), start);
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF ROOF " + result);
      notes.forEach(n -> System.out.println("IVF ROOF " + n));
      mc.stop();
   }

   private record Driving(UUID vehicle, ServerPlayer driver, double speed) {
   }
}
