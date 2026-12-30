package ivf.forge.client;

import com.mojang.authlib.GameProfile;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.ah1z.Ah1zNetwork;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TrackedNetwork;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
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
public final class PassengerBrakeSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.passengerBrakeSmoke");
   private static int ticks;
   private static int stage;
   private static int since;
   private static int kind;
   private static int toggles;
   private static UUID vehicleId;
   private static boolean done;
   private static CompletableFuture<PassengerBrakeSmoke.Update> action;
   private static PassengerBrakeSmoke.Update update;

   private PassengerBrakeSmoke() {
   }

   private static Entity vehicle() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (e.getUUID().equals(vehicleId)) {
               return e;
            }
         }
      }

      return null;
   }

   private static boolean parked(Entity e) {
      return e instanceof HumveeEntity h ? h.telemetry == null || h.telemetry.parking() : e instanceof Bmp2Entity b && b.parking();
   }

   private static int seat(Entity e, Entity rider) {
      return e instanceof HumveeEntity h ? h.seat(rider) : (e instanceof Bmp2Entity b ? b.seat(rider) : ((Ah1zEntity)e).crewStation(rider));
   }

   private static boolean mount(Entity e, Player player, int station) {
      return e instanceof HumveeEntity h
         ? h.mount(player, station)
         : (e instanceof Bmp2Entity b ? b.mount(player, station) : ((Ah1zEntity)e).mount(player, station));
   }

   private static boolean serverReleased(Entity e) {
      return e instanceof HumveeEntity h ? !h.rig().input().parking() : !(e instanceof Bmp2Entity b && b.parking());
   }

   private static void next(int value) {
      stage = value;
      since = ticks;
   }

   private static void expect(boolean value, String message) {
      if (!value) {
         throw new IllegalStateException(message);
      }
   }

   private static void seats(Entity e, Map<UUID, Integer> seats) {
      if (e instanceof HumveeEntity h) {
         h.receiveSeats(seats);
      } else if (e instanceof Ah1zEntity) {
         Ah1zNetwork.clientReceiver.accept(update.helicopter());
      } else {
         TrackedNetwork.State s = update.tracked();
         ((Bmp2Entity)e)
            .receive(
               new TrackedNetwork.State(
                  s.entity(),
                  s.uuid(),
                  s.poses(),
                  seats,
                  s.running(),
                  s.parking(),
                  s.selected(),
                  s.loads(),
                  s.reloads(),
                  s.damage(),
                  s.hatches(),
                  s.hatchTimes()
               )
            );
      }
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

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(4);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF passenger brake acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-passenger-brake-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1167L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               next(1);
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               IntegratedServer server = mc.getSingleplayerServer();
               UUID id = mc.player.getUUID();
               action = CompletableFuture.supplyAsync(
                  () -> {
                     ServerLevel level = server.overworld();

                     for (int x = -2; x <= 2; x++) {
                        for (int z = -2; z <= 2; z++) {
                           level.setChunkForced(x, z, true);
                           level.getChunk(x, z);
                        }
                     }

                     int ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                     ServerPlayer player = server.getPlayerList().getPlayer(id);
                     player.stopRiding();
                     if (vehicleId != null && level.getEntity(vehicleId) != null) {
                        level.getEntity(vehicleId).discard();
                     }

                     player.teleportTo(level, 4.0, ground + 1, 8.0, 0.0F, 0.0F);
                     Entity e = (Entity)(kind == 0
                        ? HumveeEntity.spawn(level, 0.0, ground + 0.4, 8.0, 0.0F)
                        : (kind == 1 ? Bmp2Entity.spawn(level, 0.0, ground + 0.05, 8.0, 0.0F) : Ah1zEntity.spawn(level, 0.0, ground, 8.0, 0.0F)));
                     expect(e != null, "Spawn");
                     vehicleId = e.getUUID();
                     expect(mount(e, player, 0), "Mount driver");
                     return null;
                  },
                  server
               );
               next(2);
            } else if (stage == 2 && action.isDone() && vehicle() != null && mc.player.getVehicle() == vehicle() && seat(vehicle(), mc.player) == 0) {
               mc.setScreen(null);
               next(3);
            } else if (stage == 3 && ticks - since > 80) {
               if (parked(vehicle()) && kind == 0 && toggles++ == 0) {
                  KeyMapping.click(HumveeClient.PARK.getKey());
                  since = ticks - 50;
                  return;
               }

               expect(!parked(vehicle()), "Release initial parking brake");
               IntegratedServer server = mc.getSingleplayerServer();
               UUID id = mc.player.getUUID();
               action = CompletableFuture.supplyAsync(
                  () -> {
                     Entity e = server.overworld().getEntity(vehicleId);
                     ServerPlayer driver = server.getPlayerList().getPlayer(id);
                     expect(serverReleased(e), "Driver command reached server before passenger");
                     GameProfile profile = new GameProfile(UUID.randomUUID(), "BrakePassenger");
                     FakePlayer passenger = FakePlayerFactory.get(server.overworld(), profile);
                     expect(mount(e, passenger, 1), "Board second player");
                     expect(driver.getVehicle() == e, "Original driver stays aboard");
                     return new PassengerBrakeSmoke.Update(
                        new ClientboundSetPassengersPacket(e),
                        e instanceof HumveeEntity h
                           ? h.seatMap()
                           : (e instanceof Bmp2Entity bx ? bx.seatMap() : Map.of(driver.getUUID(), 0, passenger.getUUID(), 1)),
                        passenger.getId(),
                        profile,
                        e instanceof Bmp2Entity b ? b.assembly().packet(List.of()) : null,
                        e instanceof Ah1zEntity a ? a.assembly().packet(List.of()) : null
                     );
                  },
                  server
               );
               next(4);
            } else if (stage == 4 && action.isDone()) {
               update = action.join();
               Entity e = vehicle();
               if (mc.level.getEntity(update.id()) == null) {
                  RemotePlayer remote = new RemotePlayer(mc.level, update.profile());
                  remote.setId(update.id());
                  mc.level.addPlayer(update.id(), remote);
               }

               seats(e, update.seats());
               mc.getConnection().handleSetEntityPassengersPacket(update.packet());
               expect(mc.player.getVehicle() == e && seat(e, mc.player) == 0, "Vanilla passenger refresh removed the driver's seat");
               expect(seat(e, mc.level.getEntity(update.id())) == 1, "Passenger keeps seat one");
               expect(!parked(e), "Vanilla passenger refresh enabled the parking brake");
               next(5);
            } else if (stage == 5 && ticks - since > 25) {
               expect(!parked(vehicle()), "Passenger boarding latched the parking brake");
               if (kind == 2) {
                  expect(seat(vehicle(), mc.player) == 0, "AH-1Z pilot retains authority after copilot boards");
                  next(10);
                  return;
               }

               seats(vehicle(), Map.of());
               next(6);
            } else if (stage == 6 && ticks - since >= 2) {
               seats(vehicle(), update.seats());
               next(7);
            } else if (stage == 7 && ticks - since > 25) {
               expect(!parked(vehicle()), "Controls stopped after transient seat metadata");
               if (kind == 0) {
                  KeyMapping.click(HumveeClient.PARK.getKey());
               } else {
                  mc.options.keyJump.setDown(true);
               }

               next(8);
            } else if (stage == 8 && ticks - since > 12) {
               expect(parked(vehicle()), "Driver cannot engage brake after passenger boarded");
               if (kind == 0) {
                  KeyMapping.click(HumveeClient.PARK.getKey());
               } else {
                  mc.options.keyJump.setDown(false);
               }

               next(9);
            } else if (stage == 9 && ticks - since > 12) {
               expect(!parked(vehicle()), "Driver cannot release brake after passenger boarded");
               IntegratedServer server = mc.getSingleplayerServer();
               action = CompletableFuture.supplyAsync(() -> {
                  Entity e = server.overworld().getEntity(vehicleId);
                  expect(serverReleased(e), "Server accepted new brake command after refresh");
                  return null;
               }, server);
               next(10);
            } else if (stage == 10 && action.isDone()) {
               System.out
                  .println(
                     "PASSENGER BRAKE PASS "
                        + (kind == 0 ? "wheeled" : (kind == 1 ? "tracked" : "AH-1Z crew"))
                        + ": vanilla refresh and retained crew authority"
                  );
               if (kind++ < 2) {
                  toggles = 0;
                  next(1);
               } else {
                  finish(mc, "PASS: wheeled/tracked passenger refresh, monotonic controls, driver brake engage/release; AH-1Z copilot refresh preserves pilot");
               }
            }

            if (ticks > 1100) {
               throw new IllegalStateException("Timeout stage=" + stage);
            }
         } catch (Exception var4) {
            finish(mc, "FAIL stage=" + stage + " kind=" + kind + ": " + var4);
         }
      }
   }

   private static void finish(Minecraft mc, String result) {
      done = true;
      mc.options.keyJump.setDown(false);

      try {
         Path out = Path.of(System.getProperty("ivf.passengerBrakeReport"));
         Files.createDirectories(out);
         Files.writeString(out.resolve("result.txt"), result + "\n");
      } catch (Exception var3) {
         System.err.println(var3);
      }

      System.out.println("PASSENGER BRAKE " + result);
      mc.stop();
   }

   private record Update(
      ClientboundSetPassengersPacket packet, Map<UUID, Integer> seats, int id, GameProfile profile, TrackedNetwork.State tracked, Ah1zNetwork.State helicopter
   ) {
   }
}
