package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import ivf.aircraft.frame.HitboxSpec;
import ivf.aircraft.mi8.Mi8Loadout;
import ivf.aircraft.mi8.Mi8Points;
import ivf.aircraft.mi8.Mi8Stores;
import ivf.aircraft.mi8.Mi8Variant;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.Su25Armament;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.aircraft.mi8.Mi8Network;
import ivf.forge.aircraft.mi8.Mi8Registry;
import ivf.forge.aircraft.mi8.Mi8Weapons;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class Mi8WeaponsGameTests {
   private Mi8WeaponsGameTests() {
   }

   private static void run(GameTestHelper h, Mi8Variant variant, Consumer<Mi8WeaponsGameTests.Rig> test) {
      BlockPos pad = VehicleTestTerrain.track(h, 60, 0, false, 24);
      VehicleTestTerrain.whenReady(h, () -> {
         try (Mi8WeaponsGameTests.Rig r = new Mi8WeaponsGameTests.Rig(h, pad, variant)) {
            test.accept(r);
            h.succeed();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-mi8-pylons"
   )
   public static void amtshHasSixPylonsThatWeighWhatTheyCarryAndSurviveASave(GameTestHelper h) {
      run(
         h,
         Mi8Variant.AMTSH,
         r -> {
            Mi8Entity e = r.e;
            h.assertTrue(e.loadout().stations() == 6 && e.definition().stations().size() == 6, "six pylons");
            h.assertTrue(e.definition().hitboxes().stream().filter(s -> s.kind() == HitboxSpec.Kind.STATION).count() == 6L, "a click box on each holder");
            BodyState root = r.world.physics().state(e.assembly().fuselage());

            for (Vec3 pylon : Mi8Points.PYLONS) {
               Vec3 p = root.worldPoint(pylon);
               h.assertTrue(e.getBoundingBox().inflate(0.01).contains(p.x(), p.y(), p.z()), "the crosshair reaches the pylon at " + pylon + ": " + e.getBoundingBox());
            }

            double bare = e.mass();
            h.assertTrue(e.loadout().canLoad(0, StoreCatalog.KH_29L, bare) == Mi8Loadout.Refusal.NOT_CLEARED, "a Kh-29 is no helicopter store");
            e.hang(0, Loadout.Slot.full(StoreCatalog.B_8M1));
            e.hang(5, Loadout.Slot.full(StoreCatalog.B_8M1));
            e.hang(2, Loadout.Slot.full(Mi8Stores.UPK_23_250));
            e.hang(3, Loadout.Slot.full(StoreCatalog.FAB_500));
            r.tick();
            double loaded = e.mass();
            double stores = 2.0 * StoreCatalog.B_8M1.loadedMass() + Mi8Stores.UPK_23_250.loadedMass() + StoreCatalog.FAB_500.loadedMass();
            h.assertTrue(Math.abs(loaded - bare - stores) < 1.0, "the stores' mass is carried: " + (loaded - bare) + " of " + stores);
            h.assertTrue(e.loadout().canLoad(0, StoreCatalog.B_13L, bare) == Mi8Loadout.Refusal.OCCUPIED, "one store a pylon");
            CompoundTag saved = new CompoundTag();
            e.saveWithoutId(saved);
            Mi8Entity back = (Mi8Entity)((EntityType)Mi8Registry.MI8.get()).create(h.getLevel());
            h.assertTrue(back != null, "created");
            back.load(saved);
            h.assertTrue(
               back.variant() == Mi8Variant.AMTSH && back.loadout().slot(3).type() == StoreCatalog.FAB_500 && back.loadout().slot(2).rounds() == 250,
               "a save keeps the variant and the stores"
            );
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            Mi8Network.encodeState(e.assembly().packet(List.of()), buffer);
            Mi8Network.State state = Mi8Network.decodeState(buffer);
            h.assertTrue(
               state.stations().get(0).store().equals(StoreCatalog.B_8M1.id())
                  && state.stations().get(0).rounds() == 20
                  && state.stations().get(1).store().isEmpty(),
               "the state packet carries the pylons"
            );
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-mi8-plain"
   )
   public static void plainAmtHasNoPylons(GameTestHelper h) {
      run(
         h,
         Mi8Variant.AMT,
         r -> h.assertTrue(
            r.e.loadout().stations() == 0 && r.e.definition().stations().isEmpty() && !r.e.loadout().accepts(0, StoreCatalog.B_8M1), "the AMT takes nothing"
         )
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-mi8-rockets"
   )
   public static void commanderFiresRocketPairsOthersCannot(GameTestHelper h) {
      run(
         h,
         Mi8Variant.AMTSH,
         r -> {
            Mi8Entity e = r.e;
            e.hang(0, Loadout.Slot.full(StoreCatalog.B_8M1));
            e.hang(5, Loadout.Slot.full(StoreCatalog.B_8M1));
            r.tick();
            ServerPlayer commander = r.person(0);
            ServerPlayer copilot = r.person(1);
            r.input(copilot, true, false, 1, 0);
            r.tick();
            h.assertTrue(e.loadout().count(StoreCatalog.B_8M1) == 40, "the co-pilot cannot fire");
            r.input(commander, false, false, 1, 0);
            r.tick();
            h.assertTrue(e.weapons().selected() == StoreCatalog.B_8M1 && e.weapons().mode() == ReleaseMode.PAIR, "the B-8s selected, in pairs");
            double before = e.mass();
            r.input(commander, true, false, 0, 0);
            r.tick();
            h.assertTrue(
               e.loadout().slot(0).rounds() == 19 && e.loadout().slot(5).rounds() == 19,
               "one rocket from each pod: " + e.loadout().slot(0).rounds() + "/" + e.loadout().slot(5).rounds()
            );
            h.assertTrue(e.weapons().lastLaunch() >= 0L && LaunchedWeapons.fate(e.weapons().lastLaunch()) == LaunchedWeapons.Fate.FLYING, "the rocket flies");

            for (int n = 0; n < 5; n++) {
               r.input(commander, true, false, 0, 0);
               r.tick();
            }

            h.assertTrue(e.loadout().count(StoreCatalog.B_8M1) == 36, "held, the next pair a quarter second later: " + e.loadout().count(StoreCatalog.B_8M1));
            h.assertTrue(before - e.mass() > 3.0 * StoreCatalog.B_8M1.roundMass() - 1.0, "the rockets' mass left: " + (before - e.mass()));
            r.input(commander, false, false, 0, 0);

            for (int n = 0; n < 20; n++) {
               r.tick();
            }

            h.assertTrue(e.loadout().count(StoreCatalog.B_8M1) == 36, "let go, it stops");
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-mi8-rocket-axis"
   )
   public static void rocketsFlyAlongTheFuselage(GameTestHelper h) {
      BlockPos pad = VehicleTestTerrain.track(h, 60, 0, false, 24);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            try (Mi8WeaponsGameTests.Rig r = new Mi8WeaponsGameTests.Rig(h, pad, Mi8Variant.AMTSH, 70.0F)) {
               Mi8Entity e = r.e;
               ServerLevel level = h.getLevel();
               e.hang(0, Loadout.Slot.full(StoreCatalog.B_8M1));
               e.hang(5, Loadout.Slot.full(StoreCatalog.B_8M1));
               r.tick();
               ServerPlayer commander = r.person(0);
               commander.setYRot(e.getYRot() + 80.0F);
               commander.setXRot(30.0F);
               r.input(commander, false, false, 1, 0);
               r.tick();
               BodyState root = e.assembly().owner().physics().state(e.assembly().fuselage());
               Vec3 ahead = root.rotation().rotate(Vec3.Z);
               r.input(commander, true, false, 0, 0);
               r.tick();
               r.input(commander, false, false, 0, 0);
               long id = e.weapons().lastLaunch();
               Vec3 from = LaunchedWeapons.position(level, id);
               h.assertTrue(from != null, "the rocket flies");

               for (int n = 0; n < 10; n++) {
                  LaunchedWeapons.advance(level);
               }

               Vec3 to = LaunchedWeapons.position(level, id);
               h.assertTrue(to != null, "still flying");
               Vec3 d = new Vec3(to.x() - from.x(), to.y() - from.y(), to.z() - from.z());
               double cos = (d.x() * ahead.x() + d.z() * ahead.z()) / Math.max(1.0E-9, Math.hypot(d.x(), d.z()) * Math.hypot(ahead.x(), ahead.z()));
               double off = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, cos))));
               System.out
                  .printf(
                     Locale.ROOT,
                     "Mi-8 rocket: fuselage ahead %s, flew %s (%.1f m), %.1f deg off the fuselage's heading, the commander looking %.0f deg aside%n",
                     ahead,
                     d,
                     d.length(),
                     off,
                     commander.getYRot() - e.getYRot()
                  );
               h.assertTrue(d.length() > 10.0 && off < 3.0, "the rocket flies along the fuselage: " + off + " deg off, " + d.length() + " m");
               h.succeed();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-mi8-gunpod"
   )
   public static void gunPodFiresWhileHeldAndBombsStayOnTheGround(GameTestHelper h) {
      run(h, Mi8Variant.AMTSH, r -> {
         Mi8Entity e = r.e;
         e.hang(2, Loadout.Slot.full(Mi8Stores.UPK_23_250));
         e.hang(3, Loadout.Slot.full(StoreCatalog.FAB_250));
         r.tick();
         ServerPlayer commander = r.person(0);
         r.input(commander, false, false, 1, 0);
         r.tick();
         h.assertTrue(e.weapons().selected() == Mi8Stores.UPK_23_250, "the UPK selected first: " + e.weapons().selected());

         for (int n = 0; n < 20; n++) {
            r.input(commander, true, false, 0, 0);
            r.tick();
         }

         int left = e.loadout().slot(2).rounds();
         h.assertTrue(left < 250 && left >= 225, "a second's burst: " + (250 - left));
         r.input(commander, false, false, 1, 0);
         r.tick();
         h.assertTrue(e.weapons().selected() == StoreCatalog.FAB_250, "then the bomb");
         r.input(commander, false, true, 0, 0);
         r.tick();
         h.assertTrue(e.loadout().slot(3).type() == StoreCatalog.FAB_250, "no bomb dropped standing on the wheels");
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 900,
      batch = "ivf-mi8-bomb"
   )
   public static void aDroppedBombFallsAndBurstsBelow(GameTestHelper h) {
      run(
         h,
         Mi8Variant.AMTSH,
         r -> {
            ServerLevel level = h.getLevel();
            Vec3 at = new Vec3(r.e.getX() + 6.0, r.e.getY() + 40.0, r.e.getZ() - 6.0);
            long id = LaunchedWeapons.drop(
               level, new LaunchedWeapons.Launch(r.e, null, Mi8Weapons.BOMB, Su25Armament.FAB_250, at, Vec3.Z, new Vec3(0.0, 0.0, 5.0), null), 3
            );

            for (int n = 0; n < 400 && LaunchedWeapons.fate(id) == LaunchedWeapons.Fate.FLYING; n++) {
               LaunchedWeapons.advance(level);
            }

            Vec3 end = LaunchedWeapons.end(id);
            h.assertTrue(
               end != null && LaunchedWeapons.fate(id) == LaunchedWeapons.Fate.CONTACT && at.y() - end.y() > 35.0,
               "the bomb fell to the ground and burst on contact: from " + at + " to " + end + " " + LaunchedWeapons.fate(id)
            );
            double t = Math.sqrt(2.0 * (at.y() - end.y()) / 9.81);
            double ahead = end.z() - at.z();
            h.assertTrue(
               ahead > 4.25 * t && ahead < 5.1 * t,
               "carried forward by the helicopter's 5 m/s for its " + String.format(Locale.ROOT, "%.1f", t) + " s fall, a little less for the drag: " + ahead
            );
         }
      );
   }

   private static final class Rig implements AutoCloseable {
      final GameTestHelper h;
      final Mi8Entity e;
      final VehicleWorld world;
      final List<ServerPlayer> people = new ArrayList<>();
      final List<EmbeddedChannel> channels = new ArrayList<>();
      long sequence;

      Rig(GameTestHelper h, BlockPos pad, Mi8Variant variant) {
         this(h, pad, variant, 0.0F);
      }

      Rig(GameTestHelper h, BlockPos pad, Mi8Variant variant, float yaw) {
         this.h = h;
         this.e = Mi8Entity.spawn(h.getLevel(), pad.getX() + 0.5, pad.getY(), pad.getZ() + 10, yaw, null, variant);
         h.assertTrue(this.e != null, "Mi-8 spawned");
         this.world = VehicleWorld.get(h.getLevel());

         for (int n = 0; n < 40; n++) {
            this.tick();
         }
      }

      ServerPlayer person(int station) {
         ServerLevel level = this.h.getLevel();
         Connection connection = new Connection(PacketFlow.SERVERBOUND);
         EmbeddedChannel channel = new EmbeddedChannel(new ChannelHandler[]{connection});
         connection.setProtocol(ConnectionProtocol.PLAY);
         this.channels.add(channel);
         ServerPlayer p = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "mi8-weapons-" + this.people.size()));
         p.connection = new ServerGamePacketListenerImpl(level.getServer(), connection, p);
         p.setPos(this.e.getX(), this.e.getY(), this.e.getZ());
         level.addNewPlayer(p);
         this.people.add(p);
         if (station >= 0) {
            this.h.assertTrue(this.e.mount(p, station), "crew takes station " + station);
         }

         return p;
      }

      void input(ServerPlayer p, boolean fire, boolean release, int select, int mode) {
         this.e.weaponInput(p, new AircraftWeaponNetwork.Input(this.e.getId(), this.sequence++, fire, release, select, mode, 0, false, false, 0.0F, 0.0F));
      }

      void tick() {
         this.world.tick();
         this.e.tick();
      }

      @Override
      public void close() {
         this.e.discard();

         for (ServerPlayer p : this.people) {
            p.discard();
         }

         for (EmbeddedChannel c : this.channels) {
            c.finishAndReleaseAll();
         }

         VehicleTestTerrain.release();
      }
   }
}
