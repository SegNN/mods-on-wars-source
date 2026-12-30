package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.vehicle.HumveeEntity;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.PitBikeSpec;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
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
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class BikePassengerSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.bikePassengerSmoke");
   private static int ticks;
   private static int stage;
   private static int since;
   private static int driverId;
   private static boolean done;
   private static UUID bike;
   private static UUID driverUuid;
   private static RemotePlayer remote;
   private static CompletableFuture<Void> action;

   private BikePassengerSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.bikePassengerReport"));
   }

   private static void next(int value) {
      stage = value;
      since = ticks;
      System.out.println("IVF PILLION stage=" + value);
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static HumveeEntity live() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getVehicle() instanceof HumveeEntity h && h.getUUID().equals(bike) ? h : null;
   }

   private static void capture(String name, Minecraft mc) throws Exception {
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
   }

   private static void view(Minecraft mc, CameraType type, float yaw, float pitch) {
      mc.options.setCameraType(type);
      mc.player.setYRot(live().getYRot() + yaw);
      mc.player.setYHeadRot(mc.player.getYRot());
      mc.player.setXRot(pitch);
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 1100 || stage > 0 && ticks - since > 250) {
               throw new IllegalStateException("Pillion acceptance timeout stage=" + stage + " seats=" + (live() == null ? "unmounted" : live().seatMap()));
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(5);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.options.hideGui = true;
               mc.options.fov().set(70);
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               mc.getToasts().clear();
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF bike passenger acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-bike-passenger-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(100L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               UUID id = mc.player.getUUID();
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -2; x <= 2; x++) {
                     for (int z = -2; z <= 4; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  HumveeEntity h = HumveeEntity.spawn(level, 0.0, y + PitBikeSpec.ROOT_GROUND + 0.03, 8.0, 0.0F, HumveeVariant.PITBIKE, HumveeLivery.GREEN);
                  if (h == null) {
                     throw new IllegalStateException("Bike spawn");
                  } else {
                     bike = h.getUUID();
                     ServerPlayer p = s.getPlayerList().getPlayer(id);
                     p.teleportTo(level, 0.0, y + 2, 8.0, 0.0F, 0.0F);
                     if (!h.mount(p, 1)) {
                        throw new IllegalStateException("Pillion mount without driver");
                     }
                  }
               });
               next(2);
            } else if (stage == 2 && action.isDone() && live() != null && live().poseBuffer.ready() && live().seat(mc.player) == 1 && ticks - since > 45) {
               if (live().getControllingPassenger() != null) {
                  throw new IllegalStateException("Passenger took the controls: " + live().seatMap());
               }

               view(mc, CameraType.FIRST_PERSON, 0.0F, 15.0F);
               next(3);
            } else if (stage == 3 && ticks - since > 25) {
               capture("passenger-alone-first", mc);
               if (DriverPoseClient.passengerHold(live()) > 0.001) {
                  throw new IllegalStateException("Holding an absent driver");
               }

               view(mc, CameraType.THIRD_PERSON_FRONT, 90.0F, 0.0F);
               next(4);
            } else if (stage == 4 && ticks - since > 25) {
               capture("passenger-alone-side", mc);
               String otherSkin = mc.player.getModelName().equals("slim") ? "default" : "slim";
               server(s -> {
                  HumveeEntity h = (HumveeEntity)s.overworld().getEntity(bike);
                  int seed = 0;

                  UUID skin;
                  do {
                     skin = new UUID(1167L, ++seed);
                  } while (!DefaultPlayerSkin.getSkinModelName(skin).equals(otherSkin));

                  driverUuid = skin;
                  FakePlayer fake = FakePlayerFactory.get(s.overworld(), new GameProfile(skin, "IVFBikeDriver"));
                  driverId = fake.getId();
                  if (!h.mount(fake, 0)) {
                     throw new IllegalStateException("Driver mount in front of passenger");
                  }
               });
               next(5);
            } else if (stage == 5 && action.isDone() && ticks - since > 10) {
               remote = new RemotePlayer(mc.level, new GameProfile(driverUuid, "IVFBikeDriver"));
               remote.setId(driverId);
               mc.level.addPlayer(driverId, remote);
               live().receiveSeats(Map.of(mc.player.getUUID(), 1, driverUuid, 0));
               remote.startRiding(live(), true);
               remote.setYRot(live().getYRot());
               remote.setYHeadRot(remote.getYRot());
               view(mc, CameraType.THIRD_PERSON_FRONT, 90.0F, 0.0F);
               next(6);
            } else if (stage == 6 && ticks - since > 30) {
               capture("passenger-holding-side", mc);
               if (DriverPoseClient.passengerHold(live()) < 0.95) {
                  throw new IllegalStateException("Passenger did not reach for the driver's waist");
               }

               view(mc, CameraType.THIRD_PERSON_FRONT, 50.0F, 12.0F);
               next(7);
            } else if (stage == 7 && ticks - since > 25) {
               capture("passenger-holding-three-quarter", mc);
               view(mc, CameraType.FIRST_PERSON, 0.0F, 0.0F);
               next(8);
            } else if (stage == 8 && ticks - since > 25) {
               capture("passenger-holding-first", mc);
               view(mc, CameraType.FIRST_PERSON, 55.0F, 15.0F);
               next(9);
            } else if (stage == 9 && ticks - since > 25) {
               capture("passenger-holding-first-side", mc);
               server(s -> {
                  HumveeEntity h = (HumveeEntity)s.overworld().getEntity(bike);

                  for (Entity p : List.copyOf(h.getPassengers())) {
                     if (h.seat(p) == 0) {
                        p.stopRiding();
                        p.discard();
                     }
                  }
               });
               next(10);
            } else if (stage == 10 && action.isDone() && ticks - since > 3) {
               remote.stopRiding();
               mc.level.removeEntity(remote.getId(), RemovalReason.DISCARDED);
               remote = null;
               live().receiveSeats(Map.of(mc.player.getUUID(), 1));
               view(mc, CameraType.FIRST_PERSON, 0.0F, 15.0F);
               next(11);
            } else if (stage == 11 && ticks - since > 30) {
               capture("passenger-driver-left-first", mc);
               if (DriverPoseClient.passengerHold(live()) > 0.05 || live().seat(mc.player) != 1) {
                  throw new IllegalStateException("Passenger kept holding an empty seat or was promoted");
               }

               view(mc, CameraType.THIRD_PERSON_FRONT, 90.0F, 0.0F);
               next(12);
            } else if (stage == 12 && ticks - since > 25) {
               capture("passenger-driver-left-side", mc);
               Map<String, Long> d = DriverPoseClient.diagnostics();
               if (d.get("passengerHolding") < 20L
                  || d.get("passengerResting") < 20L
                  || d.get("arms") < 100L
                  || d.get("legs") < 100L
                  || d.get("maxGripErrorMm") > 20L
                  || d.get("wide") < 5L
                  || d.get("slim") < 5L) {
                  throw new IllegalStateException("Pillion skin/grip diagnostics " + d);
               }

               UUID id = mc.player.getUUID();
               server(s -> {
                  HumveeEntity h = (HumveeEntity)s.overworld().getEntity(bike);
                  if (!h.cycleSeat(s.getPlayerList().getPlayer(id))) {
                     throw new IllegalStateException("Passenger could not take the empty driver seat");
                  }
               });
               next(13);
            } else if (stage == 13 && action.isDone() && live().seat(mc.player) == 0 && ticks - since > 15) {
               view(mc, CameraType.FIRST_PERSON, 0.0F, 0.0F);
               next(14);
            } else if (stage == 14 && ticks - since > 25) {
               if (mc.level.players().stream().anyMatch(p -> p.getUUID().equals(driverUuid))) {
                  throw new IllegalStateException("The departed test driver is still present");
               }

               capture("driver-view-restored", mc);
               finish(
                  "PASS: rear seat without driver, resting hands, second rider boarding, waist hold, smooth release on driver exit, passenger stays in rear seat, both skins, first/third-person, seat cycle and driver view restored; "
                     + DriverPoseClient.diagnostics(),
                  mc
               );
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " stage=" + stage, mc);
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;

      try {
         Files.createDirectories(output());
         if (result.startsWith("FAIL")) {
            capture("failure", mc);
         }

         Files.writeString(output().resolve("result.txt"), result + "\n");
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF PILLION " + result);
      mc.stop();
   }
}
