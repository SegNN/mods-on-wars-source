package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.launcher.LauncherRegistry;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleReconnect;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class VehicleReconnectGameTests {
   private static final String BATCH = "ivf-reconnect";

   private VehicleReconnectGameTests() {
   }

   private static Entity spawn(GameTestHelper h, String model) {
      BlockPos at = h.absolutePos(new BlockPos(6, 8, 6));
      Entity entity;
      if (model.equals("ah1z")) {
         entity = Ah1zEntity.spawn(h.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F);
      } else if (model.equals("zu23")) {
         entity = ((EntityType)LauncherRegistry.ZU23_ENTITY.get()).create(h.getLevel());
         if (entity != null) {
            entity.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            h.getLevel().addFreshEntity(entity);
         }
      } else {
         entity = IvfFleetApi.spawn(h.getLevel(), model, null, null, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, null);
      }

      h.assertTrue(entity != null, "Spawn " + model);
      return entity;
   }

   private static boolean mount(Entity entity, Player player, int seat) {
      if (entity instanceof HumveeEntity h) {
         return h.mount(player, seat);
      } else if (entity instanceof Bmp2Entity b) {
         return b.mount(player, seat);
      } else if (entity instanceof Ah1zEntity a) {
         return a.mount(player, seat);
      } else if (entity instanceof Su25Entity s) {
         return seat == 0 && s.mount(player);
      } else if (entity instanceof Mi8Entity m) {
         return m.mount(player, seat);
      } else {
         return entity instanceof F16Entity f ? seat == 0 && f.mount(player) : seat == 0 && entity.getPassengers().isEmpty() && player.startRiding(entity, true);
      }
   }

   private static int seat(Entity entity, Player player) {
      if (entity instanceof HumveeEntity h) {
         return h.seat(player);
      } else if (entity instanceof Bmp2Entity b) {
         return b.seat(player);
      } else if (entity instanceof AircraftEntity a) {
         return a.crewStation(player);
      } else {
         return entity.hasPassenger(player) ? 0 : -1;
      }
   }

   private static void logout(ServerPlayer player) {
      VehicleReconnect.logout(new PlayerLoggedOutEvent(player));
   }

   private static void login(ServerPlayer player) {
      VehicleReconnect.login(new PlayerLoggedInEvent(player));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-reconnect"
   )
   public static void everyModelKeepsVehicleFreesSeatsAndRestoresExactSeat(GameTestHelper h) {
      ArrayList<String> models = new ArrayList<>(IvfFleetApi.modelIds());
      models.add("ah1z");
      models.add("zu23");

      for (String model : models) {
         Entity vehicle = spawn(h, model);

         try {
            int seats = vehicle instanceof HumveeEntity vxx
               ? vxx.variant().seats().size()
               : (vehicle instanceof Bmp2Entity vx ? vx.spec().seats().size() : (vehicle instanceof AircraftEntity v ? v.definition().crew().size() : 1));

            for (int index = 0; index < seats; index++) {
               try (
                  VehicleReconnectGameTests.Client client = new VehicleReconnectGameTests.Client(h);
                  VehicleReconnectGameTests.Client replacement = new VehicleReconnectGameTests.Client(h);
               ) {
                  ServerPlayer player = client.player;
                  player.setPos(vehicle.position());
                  h.assertTrue(mount(vehicle, player, index), model + ": board seat " + index);
                  h.assertTrue(vehicle.hasExactlyOnePlayerPassenger() && vehicle.shouldBeSaved(), model + ": sole player's vehicle is saved in the world");
                  CompoundTag autosave = player.saveWithoutId(new CompoundTag());
                  h.assertTrue(
                     !autosave.contains("RootVehicle") && autosave.getCompound("IvfVehicleReturn").getInt("Seat") == index,
                     model + ": autosave contains only a seat reference"
                  );
                  logout(player);
                  h.assertTrue(
                     !vehicle.isRemoved() && !player.isPassenger() && seat(vehicle, player) == -1, model + ": logout keeps vehicle and frees seat " + index
                  );
                  h.assertTrue(mount(vehicle, replacement.player, index), model + ": another player can take the released seat immediately");
                  replacement.player.stopRiding();
                  CompoundTag saved = player.saveWithoutId(new CompoundTag());

                  try (VehicleReconnectGameTests.Client back = new VehicleReconnectGameTests.Client(h, player.getUUID())) {
                     ServerPlayer again = back.player;
                     again.load(saved);
                     login(again);
                     h.assertTrue(again.getVehicle() == vehicle && seat(vehicle, again) == index, model + ": rejoin restores seat " + index);
                     again.stopRiding();
                  }
               }
            }
         } finally {
            vehicle.discard();
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-reconnect"
   )
   public static void vanillaPlayerListLogoutKeepsAllEntityFamiliesAndDiskLoginRestoresSeat(GameTestHelper h) {
      for (String model : List.of("humvee:m1167", "bmp2:bmp2", "su25:su25", "ah1z", "zu23")) {
         Entity vehicle = spawn(h, model);

         try (
            VehicleReconnectGameTests.Client client = new VehicleReconnectGameTests.Client(h);
            VehicleReconnectGameTests.Client returned = new VehicleReconnectGameTests.Client(h, client.player.getUUID());
         ) {
            client.player.setPos(vehicle.position());
            h.assertTrue(mount(vehicle, client.player, 0), model + ": mounted before vanilla logout");
            h.getLevel().getServer().getPlayerList().remove(client.player);
            h.assertTrue(
               !vehicle.isRemoved() && vehicle.getPassengers().isEmpty() && vehicle.shouldBeSaved(), model + ": vanilla PlayerList.remove leaves vehicle in world"
            );
            CompoundTag saved = h.getLevel().getServer().getPlayerList().load(returned.player);
            h.assertTrue(saved != null && !saved.contains("RootVehicle"), model + ": disk save has no private vehicle copy");
            login(returned.player);
            h.assertTrue(returned.player.getVehicle() == vehicle && seat(vehicle, returned.player) == 0, model + ": new player instance returns from disk data");
         } finally {
            vehicle.discard();
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-reconnect"
   )
   public static void occupiedSeatNeverEjectsNewRiderOrFallsBackToAnotherSeat(GameTestHelper h) {
      for (String model : List.of("humvee:m1167", "bmp2:bmp2", "su25:su25", "ah1z", "zu23")) {
         Entity vehicle = spawn(h, model);

         try (
            VehicleReconnectGameTests.Client client = new VehicleReconnectGameTests.Client(h);
            VehicleReconnectGameTests.Client replacement = new VehicleReconnectGameTests.Client(h);
         ) {
            client.player.setPos(vehicle.position());
            h.assertTrue(mount(vehicle, client.player, 0), model + ": first rider");
            logout(client.player);
            h.assertTrue(mount(vehicle, replacement.player, 0), model + ": replacement rider");
            login(client.player);
            h.assertTrue(!client.player.isPassenger() && seat(vehicle, replacement.player) == 0, model + ": occupied original seat is respected");
            replacement.player.stopRiding();
            login(client.player);
            h.assertTrue(!client.player.isPassenger(), model + ": refused return is consumed, no lingering reservation");
         } finally {
            vehicle.discard();
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 4000,
      batch = "ivf-reconnect"
   )
   public static void returnUsesThreeDimensionalFiftyBlockRadiusFromLogoutPosition(GameTestHelper h) {
      List<Vec3> offsets = List.of(
         new Vec3(49.99, 0.0, 0.0),
         new Vec3(0.0, 49.99, 0.0),
         new Vec3(29.99, 0.0, 40.0),
         new Vec3(50.01, 0.0, 0.0),
         new Vec3(0.0, 50.01, 0.0),
         new Vec3(40.0, 0.0, 40.0)
      );
      ServerLevel level = h.getLevel();
      Vec3 home = Vec3.atBottomCenterOf(h.absolutePos(BlockPos.ZERO));
      HashSet<ChunkPos> chunks = new HashSet<>();

      for (Vec3 offset : offsets) {
         for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
               ChunkPos at = new ChunkPos(BlockPos.containing(home.add(offset)));
               chunks.add(new ChunkPos(at.x + x, at.z + z));
            }
         }
      }

      HashSet<ChunkPos> ring = new HashSet<>(chunks);
      chunks.removeIf(c -> !level.setChunkForced(c.x, c.z, true));
      h.startSequence()
         .thenWaitUntil(() -> {
            for (ChunkPos c : ring) {
               h.assertTrue(level.isPositionEntityTicking(c.getMiddleBlockPosition(64)), "The chunk " + c + " is not ticking yet");
            }
         })
         .thenExecute(
            () -> {
               try {
                  for (Vec3 offsetx : offsets) {
                     Entity vehicle = spawn(h, "zu23");

                     try (
                        VehicleReconnectGameTests.Client client = new VehicleReconnectGameTests.Client(h);
                        VehicleReconnectGameTests.Client returned = new VehicleReconnectGameTests.Client(h, client.player.getUUID());
                     ) {
                        ServerPlayer left = client.player;
                        left.setPos(vehicle.position());
                        h.assertTrue(mount(vehicle, left, 0), "Mounted for range check");
                        Vec3 origin = left.position();
                        logout(left);
                        vehicle.setPos(origin.add(offsetx));
                        ServerPlayer player = returned.player;
                        player.load(left.saveWithoutId(new CompoundTag()));
                        player.setPos(origin.add(0.0, 0.0, 10.0));
                        login(player);
                        h.assertTrue(
                           player.isPassenger() == offsetx.lengthSqr() <= 2500.0,
                           "Radius boundary "
                              + offsetx
                              + ", squared distance="
                              + vehicle.position().distanceToSqr(origin)
                              + ", found "
                              + (level.getEntity(vehicle.getUUID()) != null)
                        );
                     } finally {
                        vehicle.discard();
                     }
                  }
               } finally {
                  for (ChunkPos c : chunks) {
                     level.setChunkForced(c.x, c.z, false);
                  }
               }
            }
         )
         .thenSucceed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-reconnect"
   )
   public static void movingVehiclesRestoreRidersWithoutOpeningOrdinaryBoardingAtSpeed(GameTestHelper h) {
      for (String model : List.of("humvee:m1167", "bmp2:bmp2")) {
         Entity vehicle = spawn(h, model);

         try (
            VehicleReconnectGameTests.Client client = new VehicleReconnectGameTests.Client(h);
            VehicleReconnectGameTests.Client outsider = new VehicleReconnectGameTests.Client(h);
         ) {
            client.player.setPos(vehicle.position());
            h.assertTrue(mount(vehicle, client.player, 1), model + ": passenger mounts");
            logout(client.player);
            PhysicsWorld world = VehicleWorld.get(h.getLevel()).physics();
            BodyHandle root = vehicle instanceof HumveeEntity v ? v.rig().car().chassis() : ((Bmp2Entity)vehicle).rig().hull();
            BodyState state = world.state(root);
            ivf.physics.math.Vec3 velocity = state.rotation().rotate(ivf.physics.math.Vec3.Z).multiply(10.0);
            world.restoreLoosePose(root, new BodyState(state.position(), state.rotation(), state.centerOfMass(), velocity, state.angularVelocity(), true));
            h.assertTrue(!mount(vehicle, outsider.player, 1), model + ": ordinary boarding at 10 m/s remains blocked");
            login(client.player);
            h.assertTrue(
               client.player.getVehicle() == vehicle && seat(vehicle, client.player) == 1, model + ": reconnect at 10 m/s restores the saved passenger seat"
            );
         } finally {
            vehicle.discard();
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-reconnect"
   )
   public static void autosavedOccupiedVehicleRestoresBeforeItsFirstTickWithoutGhostSeats(GameTestHelper h) {
      for (String model : List.of("humvee:m1167", "bmp2:bmp2")) {
         Entity vehicle = spawn(h, model);

         try (
            VehicleReconnectGameTests.Client client = new VehicleReconnectGameTests.Client(h);
            VehicleReconnectGameTests.Client returned = new VehicleReconnectGameTests.Client(h, client.player.getUUID());
         ) {
            client.player.setPos(vehicle.position());
            h.assertTrue(mount(vehicle, client.player, 1), model + ": passenger mounted");
            CompoundTag playerTag = client.player.saveWithoutId(new CompoundTag());
            CompoundTag vehicleTag = new CompoundTag();
            h.assertTrue(vehicle.save(vehicleTag) && vehicle.shouldBeSaved(), model + ": world stores occupied vehicle");
            logout(client.player);
            vehicle.discard();
            vehicle = EntityType.loadEntityRecursive(vehicleTag, h.getLevel(), e -> e);
            h.assertTrue(vehicle != null && h.getLevel().addFreshEntity(vehicle), model + ": occupied autosave reloaded");
            returned.player.load(playerTag);
            login(returned.player);
            h.assertTrue(
               returned.player.getVehicle() == vehicle && seat(vehicle, returned.player) == 1, model + ": stale saved seat does not block return before a tick"
            );
         } finally {
            if (vehicle != null) {
               vehicle.discard();
            }
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 160,
      batch = "ivf-reconnect"
   )
   public static void loginWaitsForVehicleEntityLoadingAndMissingVehicleTimesOut(GameTestHelper h) {
      Entity vehicle = spawn(h, "zu23");
      VehicleReconnectGameTests.Client client = new VehicleReconnectGameTests.Client(h);
      VehicleReconnectGameTests.Client missing = new VehicleReconnectGameTests.Client(h);
      client.player.setPos(vehicle.position());
      h.assertTrue(mount(vehicle, client.player, 0), "Mounted before deferred reload");
      logout(client.player);
      CompoundTag saved = new CompoundTag();
      vehicle.save(saved);
      vehicle.discard();
      login(client.player);
      h.assertTrue(!client.player.isPassenger(), "Not loaded yet");
      CompoundTag missingTag = client.player.saveWithoutId(new CompoundTag());
      missingTag.putUUID("UUID", missing.player.getUUID());
      missing.player.load(missingTag);
      CompoundTag persistent = missing.player.getPersistentData().getCompound("IvfVehicleReturn");
      persistent.putUUID("Vehicle", UUID.randomUUID());
      login(missing.player);
      Entity[] loaded = new Entity[]{null};
      h.runAtTickTime(3L, () -> {
         loaded[0] = EntityType.loadEntityRecursive(saved, h.getLevel(), e -> e);
         h.assertTrue(loaded[0] != null && h.getLevel().addFreshEntity(loaded[0]), "Vehicle loaded after login");
      });
      h.runAtTickTime(
         110L,
         () -> {
            try {
               h.assertTrue(client.player.getVehicle() == loaded[0], "Return retried after entity loading");
               h.assertTrue(
                  !missing.player.isPassenger() && !missing.player.getPersistentData().contains("IvfVehicleReturn"),
                  "Missing vehicle expires without respawning a copy"
               );
               h.succeed();
            } finally {
               client.close();
               missing.close();
               if (loaded[0] != null) {
                  loaded[0].discard();
               }
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-reconnect"
   )
   public static void vanillaMountsKeepTheirNormalSaveAndLogoutBehavior(GameTestHelper h) {
      Boat boat = (Boat)EntityType.BOAT.create(h.getLevel());
      h.assertTrue(boat != null, "Vanilla boat created");

      try (VehicleReconnectGameTests.Client client = new VehicleReconnectGameTests.Client(h)) {
         boat.setPos(h.absoluteVec(new Vec3(6.0, 8.0, 6.0)));
         h.getLevel().addFreshEntity(boat);
         h.assertTrue(client.player.startRiding(boat, true), "Vanilla boat mounted");
         h.assertTrue(client.player.saveWithoutId(new CompoundTag()).contains("RootVehicle") && !boat.shouldBeSaved(), "Vanilla save behavior retained");
         h.getLevel().getServer().getPlayerList().remove(client.player);
         h.assertTrue(boat.isRemoved(), "Vanilla logout still removes sole player's mount");
         h.succeed();
      } finally {
         boat.discard();
      }
   }

   private static final class Client implements AutoCloseable {
      final ServerPlayer player;
      final EmbeddedChannel channel;

      Client(GameTestHelper h) {
         this(h, UUID.randomUUID());
      }

      Client(GameTestHelper h, UUID uuid) {
         Connection connection = new Connection(PacketFlow.SERVERBOUND);
         this.channel = new EmbeddedChannel(new ChannelHandler[]{connection});
         connection.setProtocol(ConnectionProtocol.PLAY);
         this.player = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), new GameProfile(uuid, "ivf-reconnect"));
         this.player.connection = new ServerGamePacketListenerImpl(h.getLevel().getServer(), connection, this.player);
      }

      @Override
      public void close() {
         VehicleReconnectGameTests.logout(this.player);
         this.player.discard();
         this.channel.finishAndReleaseAll();
      }
   }
}
