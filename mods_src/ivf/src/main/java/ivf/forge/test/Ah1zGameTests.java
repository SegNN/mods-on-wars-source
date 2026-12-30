package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import ivf.aircraft.ah1z.Ah1zDefinition;
import ivf.aircraft.ah1z.Ah1zDrive;
import ivf.aircraft.ah1z.Ah1zPart;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.ah1z.Ah1zStores;
import ivf.aircraft.damage.StructuralIntegrity;
import ivf.aircraft.frame.AnimationState;
import ivf.aircraft.helictl.HelicopterAfcs;
import ivf.aircraft.helictl.HelicopterControlInput;
import ivf.aircraft.helictl.HelicopterControlState;
import ivf.aircraft.helictl.HelicopterControls;
import ivf.aircraft.stores.Loadout;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.ah1z.Ah1zRegistry;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.aircraft.helictl.HelicopterControlServer;
import ivf.forge.aircraft.helictl.HelicopterNetwork;
import ivf.forge.aircraft.loadout.StoreItem;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class Ah1zGameTests {
   private static final Logger LOG = LoggerFactory.getLogger("ivf-ah1z");

   private Ah1zGameTests() {
   }

   private static void tick(VehicleWorld manager, Ah1zEntity e, int ticks) {
      for (int i = 0; i < ticks; i++) {
         manager.tick();
         e.tick();
      }
   }

   private static Ah1zEntity spawn(GameTestHelper h, BlockPos p) {
      Ah1zEntity e = Ah1zEntity.spawn(h.getLevel(), p.getX() + 0.5, p.getY(), p.getZ() + 4, 0.0F);
      if (e == null) {
         throw new GameTestAssertException("no AH-1Z spawned");
      } else {
         return e;
      }
   }

   private static boolean open(Ah1zEntity e, String door) {
      AnimationState a = e.animations();
      return a.target(a.index(door));
   }

   private static double amount(Ah1zEntity e, String door) {
      AnimationState a = e.animations();
      return a.amount(a.index(door));
   }

   private static Player crew(GameTestHelper h, VehicleWorld manager, Ah1zEntity e, Vec3 eye, Vec3 at) {
      BodyState root = manager.physics().state(e.assembly().fuselage());
      Vec3 p = root.worldPoint(eye);
      Vec3 d = root.worldPoint(at).subtract(p).normalized();
      Player player = h.makeMockPlayer();
      player.setPos(p.x(), p.y() - player.getEyeHeight(), p.z());
      player.setYRot((float)Math.toDegrees(Math.atan2(-d.x(), d.z())));
      player.setXRot((float)Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, d.y())))));
      player.setYHeadRot(player.getYRot());
      return player;
   }

   private static String hit(VehicleWorld manager, Ah1zEntity e, Vec3 from, Vec3 to) {
      BodyState root = manager.physics().state(e.assembly().fuselage());
      AircraftHitboxes.Hit h = e.hitboxCast(root.worldPoint(from), root.worldPoint(to));
      return h == null ? "nothing" : h.region().id();
   }

   static void startEngine(Ah1zEntity e, int i) {
      HelicopterControlState s = HelicopterControlServer.state(e);
      HelicopterControls p = s.pilot();
      s.set(
         new HelicopterControls(
            p.collective(),
            p.trimPitch(),
            p.trimRoll(),
            p.trimPedals(),
            p.trimPitch(),
            p.trimRoll(),
            p.trimPedals(),
            p.levers(),
            p.engines() | 1 << i,
            p.aids(),
            false,
            false
         )
      );
   }

   private static double dot(Quat a, Quat b) {
      return a.x() * b.x() + a.y() * b.y() + a.z() * b.z() + a.w() * b.w();
   }

   private static double tilt(VehicleWorld manager, Ah1zEntity e) {
      Vec3 up = manager.physics().state(e.assembly().fuselage()).rotation().rotate(Vec3.Y);
      return Math.toDegrees(Math.acos(Math.min(1.0, up.y())));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 900,
      batch = "ivf-ah1z-1"
   )
   public static void ah1zStandsOnItsSkids(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            Ah1zEntity e = null;

            try {
               e = spawn(h, p);
               VehicleWorld manager = VehicleWorld.get(h.getLevel());
               tick(manager, e, 40);
               Vec3 settled = manager.physics().state(e.assembly().fuselage()).position();
               double worst = 0.0;
               double worstTilt = 0.0;

               for (int i = 0; i < 200; i++) {
                  tick(manager, e, 1);
                  worst = Math.max(worst, manager.physics().state(e.assembly().fuselage()).position().subtract(settled).length());
                  worstTilt = Math.max(worstTilt, tilt(manager, e));
               }

               BodyState root = manager.physics().state(e.assembly().fuselage());
               double skids = root.position().y() + 0.262 - p.getY();
               LOG.info(
                  String.format(
                     Locale.ROOT,
                     "AH1Z on its skids: %.0f kg, drift %.4f m over 10 s, tilt %.3f deg, skids %.3f m over the floor, on skids %s",
                     e.mass(),
                     worst,
                     worstTilt,
                     skids,
                     e.standsOnWheels()
                  )
               );
               h.assertTrue(worst < 0.03, "it stands still: " + worst);
               h.assertTrue(worstTilt < 1.0, "level: " + worstTilt);
               h.assertTrue(Math.abs(skids) < 0.06, "on the floor, not sunk in or floating: " + skids);
               h.assertTrue(e.standsOnWheels(), "the skids touch the ground");

               for (Ah1zPart part : Ah1zPart.values()) {
                  h.assertTrue(!e.assembly().airframe().broken(part), part + " whole");
               }

               h.assertTrue(Math.abs(e.mass() - 7043.75) < 1.0, "empty, full tanks: " + e.mass());
               h.succeed();
            } finally {
               if (e != null) {
                  e.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 900,
      batch = "ivf-ah1z-2"
   )
   public static void ah1zBoardsBothSeats(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            Ah1zEntity e = null;

            try {
               e = spawn(h, p);
               VehicleWorld manager = VehicleWorld.get(h.getLevel());
               tick(manager, e, 60);
               String front = "hatch1";
               String rear = "hatch2";
               h.assertTrue(open(e, front) && open(e, rear) && amount(e, front) == 1.0 && amount(e, rear) == 1.0, "parked and empty: both doors open");
               Player pilot = crew(h, manager, e, new Vec3(-2.2, 3.0, 2.2), Ah1zDefinition.SEAT_BOX_REAR);
               h.assertTrue(
                  e.interact(pilot, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME && pilot.getVehicle() == e, "a click on the rear seat seats him"
               );
               h.assertTrue(e.crewMember(0) == pilot && e.crewStation(pilot) == 0, "in the pilot's station");
               Player gunner = crew(h, manager, e, new Vec3(2.2, 2.9, 3.8), Ah1zDefinition.SEAT_BOX_FRONT);
               h.assertTrue(
                  e.interact(gunner, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME && e.crewStation(gunner) == 1,
                  "a click on the front seat seats the gunner"
               );
               tick(manager, e, 5);
               h.assertTrue(open(e, rear) && open(e, front), "open while they climb in");
               tick(manager, e, 30);
               h.assertTrue(!open(e, rear) && !open(e, front), "shut over them");
               tick(manager, e, 45);
               h.assertTrue(amount(e, rear) == 0.0 && amount(e, front) == 0.0, "both shut");
               BodyState root = manager.physics().state(e.assembly().fuselage());

               for (Player man : new Player[]{pilot, gunner}) {
                  int s = e.crewStation(man);
                  Vec3 feet = e.seatPoint(root, s).add(new Vec3(0.0, -0.67, 0.0));
                  double off = new Vec3(man.getX(), man.getY(), man.getZ()).subtract(feet).length();
                  h.assertTrue(off < 0.05, "station " + s + " seated at his seat: " + off);
               }

               Player third = crew(h, manager, e, new Vec3(0.0, 2.5, 9.0), new Vec3(0.0, 2.0, 4.0));
               h.assertTrue(e.interact(third, InteractionHand.MAIN_HAND) != InteractionResult.CONSUME && third.getVehicle() == null, "no third seat");
               pilot.stopRiding();
               tick(manager, e, 2);
               h.assertTrue(open(e, rear) && !open(e, front), "the pilot out: his door opens, the gunner's stays shut");
               tick(manager, e, 45);
               Vec3 eye = new Vec3(-2.6, 4.6, 2.4);
               Player hand = crew(h, manager, e, eye, new Vec3(-0.9, 3.5, 2.4));
               String aimed = hit(manager, e, eye, eye.add(new Vec3(-0.9, 3.5, 2.4).subtract(eye).multiply(2.0)));
               LOG.info("AH1Z the open rear door from the right: {}", aimed);
               h.assertTrue(e.interact(hand, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME && !open(e, rear), "a click on the open rear door shuts it");
               tick(manager, e, 45);
               h.assertTrue(amount(e, rear) == 0.0, "shut");
               h.succeed();
            } finally {
               if (e != null) {
                  e.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-3"
   )
   public static void ah1zHitboxes(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            Ah1zEntity e = null;

            try {
               e = spawn(h, p);
               VehicleWorld manager = VehicleWorld.get(h.getLevel());
               tick(manager, e, 40);
               List<AircraftHitboxes.Region> regions = AircraftHitboxes.regions(e);
               LOG.info("AH1Z regions: {}", regions.stream().map(rx -> rx.id() + ":" + rx.kind()).toList());
               Vec3 tail = Ah1zPoints.TAIL_ROTOR_HUB;
               String t = hit(manager, e, tail.add(new Vec3(3.0, 1.2, 0.0)), tail.add(new Vec3(-3.0, 1.2, 0.0)));
               h.assertTrue(t.equals("tail_rotor"), "across the tail rotor's disc from the left: " + t);
               String g = hit(manager, e, new Vec3(0.0, 1.0, 9.0), new Vec3(0.0, 1.0, 3.0));
               h.assertTrue(g.equals("turret"), "into the chin turret from ahead: " + g);
               String r = hit(manager, e, Ah1zPoints.ROTOR_HUB.add(new Vec3(6.0, 3.0, 0.0)), Ah1zPoints.ROTOR_HUB.add(new Vec3(6.0, -2.0, 0.0)));
               h.assertTrue(r.equals("rotor"), "down through the rotor disc: " + r);
               String w = hit(manager, e, new Vec3(2.3, 4.0, 0.1), new Vec3(2.3, 1.0, 0.1));
               h.assertTrue(w.equals("rotor") || w.equals("wing_left"), "down onto the left stub wing (under the disc): " + w);
               String w2 = hit(manager, e, new Vec3(2.3, 3.0, 0.1), new Vec3(2.3, 1.0, 0.1));
               h.assertTrue(w2.equals("wing_left"), "under the disc onto the left stub wing: " + w2);
               e.hang(1, new Loadout.Slot(Ah1zStores.HELLFIRE_X4, 4, 0.0));
               e.hang(5, new Loadout.Slot(Ah1zStores.AIM9, 1, 0.0));
               tick(manager, e, 2);
               Vec3 pylon = Ah1zPoints.PYLONS.get(1);
               String s = hit(manager, e, pylon.add(new Vec3(0.0, -2.5, 0.0)), pylon);
               h.assertTrue(s.equals("store/1"), "up into the Hellfire launcher on station 2: " + s);
               LOG.info(
                  String.format(
                     Locale.ROOT,
                     "AH1Z hitboxes: tail %s, turret %s, disc %s, wing %s, store %s; %d regions, %.0f kg with stores",
                     t,
                     g,
                     r,
                     w2,
                     s,
                     regions.size(),
                     e.mass()
                  )
               );
               h.assertTrue(e.unhang(1).type() == Ah1zStores.HELLFIRE_X4, "the launcher comes off");
               h.succeed();
            } finally {
               if (e != null) {
                  e.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-4"
   )
   public static void ah1zNbtRoundTrip(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            Ah1zEntity e = null;
            Ah1zEntity copy = null;

            try {
               ServerLevel level = h.getLevel();
               e = spawn(h, p);
               VehicleWorld manager = VehicleWorld.get(level);
               tick(manager, e, 40);
               e.hang(2, new Loadout.Slot(Ah1zStores.HELLFIRE_X2, 2, 0.0));
               e.hang(0, new Loadout.Slot(Ah1zStores.AIM9, 1, 0.0));
               startEngine(e, 0);
               tick(manager, e, 40);
               BodyState before = manager.physics().state(e.assembly().fuselage());
               double gas = e.drive().gas(0);
               double mass = e.mass();
               Ah1zDrive.Phase phase = e.drive().phase(0);
               e.assembly().airframe().integrity(Ah1zPart.TAIL_BOOM).restore(0.22, 0.14, 0.3);
               manager.detachAuxiliary(e, false);
               e.assembly();
               h.assertTrue(
                  Math.abs(e.assembly().airframe().integrity(Ah1zPart.TAIL_BOOM).damage() - 0.22) < 1.0E-9,
                  "structural damage survives native assembly release/rebuild"
               );
               CompoundTag tag = e.saveWithoutId(new CompoundTag());
               e.discard();
               e = null;
               copy = (Ah1zEntity)((EntityType)Ah1zRegistry.AH1Z.get()).create(level);
               copy.load(tag);
               level.addFreshEntity(copy);
               copy.assembly();
               manager = VehicleWorld.get(level);
               BodyState after = manager.physics().state(copy.assembly().fuselage());
               double moved = after.position().subtract(before.position()).length();
               double turned = Math.toDegrees(2.0 * Math.acos(Math.min(1.0, Math.abs(dot(after.rotation(), before.rotation())))));
               LOG.info(
                  String.format(
                     Locale.ROOT,
                     "AH1Z round trip: moved %.4f m, turned %.3f deg, gas %.3f -> %.3f, %.0f -> %.0f kg",
                     moved,
                     turned,
                     gas,
                     copy.drive().gas(0),
                     mass,
                     copy.mass()
                  )
               );
               h.assertTrue(moved < 0.02 && turned < 0.2, "where it stood: " + moved + " m, " + turned + " deg");
               h.assertTrue(
                  copy.loadout().slot(2).type() == Ah1zStores.HELLFIRE_X2 && copy.loadout().slot(0).type() == Ah1zStores.AIM9 && copy.loadout().slot(1).empty(),
                  "its stores"
               );
               h.assertTrue(Math.abs(copy.drive().gas(0) - gas) < 1.0E-6 && copy.drive().phase(0) == phase, "its engine where it was in its start");
               h.assertTrue(Math.abs(copy.mass() - mass) < 0.5, "its mass: " + copy.mass() + " against " + mass);
               StructuralIntegrity integrity = copy.assembly().airframe().integrity(Ah1zPart.TAIL_BOOM);
               h.assertTrue(
                  Math.abs(integrity.damage() - 0.22) < 1.0E-9
                     && Math.abs(integrity.deformation() - 0.14) < 1.0E-9
                     && Math.abs(integrity.wear() - 0.3) < 1.0E-9,
                  "structural damage survives reload"
               );
               tick(manager, copy, 40);
               h.assertTrue(manager.physics().state(copy.assembly().fuselage()).position().subtract(after.position()).length() < 0.03, "and it stays");
               h.succeed();
            } finally {
               if (e != null) {
                  e.discard();
               }

               if (copy != null) {
                  copy.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-ah1z-5"
   )
   public static void ah1zWrenchPacksIt(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            Ah1zEntity e = null;
            Ah1zEntity again = null;

            try {
               ServerLevel level = h.getLevel();
               e = spawn(h, p);
               VehicleWorld manager = VehicleWorld.get(level);
               tick(manager, e, 20);
               e.hang(2, new Loadout.Slot(Ah1zStores.HELLFIRE_X2, 1, 0.0));
               e.assembly().airframe().integrity(Ah1zPart.TAIL_BOOM).restore(0.22, 0.14, 0.3);
               CompoundTag rounds = new CompoundTag();
               rounds.putInt("Gun", 123);
               e.weapons().load(rounds);
               Player gunner = h.makeMockPlayer();
               h.assertTrue(e.mount(gunner, 1), "a man aboard");
               Player player = crew(h, manager, e, new Vec3(3.0, 2.5, 0.0), new Vec3(1.0, 2.0, 0.0));
               player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
               player.setShiftKeyDown(true);
               h.assertTrue(!e.hurt(level.damageSources().playerAttack(player), 1.0F) && !e.isRemoved(), "not with a man aboard");
               gunner.stopRiding();
               tick(manager, e, 2);
               h.assertTrue(e.hurt(level.damageSources().playerAttack(player), 1.0F) && e.isRemoved(), "packed");
               boolean item = false;

               for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                  item |= player.getInventory().getItem(i).is((Item)Ah1zRegistry.AH1Z_ITEM.get());
               }

               h.assertTrue(item, "the ivf:ah1z item is in the inventory");
               VehicleWorld world = VehicleWorld.find(level);
               h.assertTrue(world == null || !world.physics().containsBody(e.physicsId() + "/fuselage"), "its bodies left the physics world");
               ItemStack packed = ItemStack.EMPTY;
               ItemStack store = ItemStack.EMPTY;

               for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                  ItemStack s = player.getInventory().getItem(i);
                  if (s.is((Item)Ah1zRegistry.AH1Z_ITEM.get())) {
                     packed = s;
                  }

                  if (s.getItem() instanceof StoreItem) {
                     store = s;
                  }
               }

               h.assertTrue(
                  !store.isEmpty() && StoreItem.slot(store).equals(new Loadout.Slot(Ah1zStores.HELLFIRE_X2, 1, 0.0)),
                  "the Hellfire rail came back as its item, one missile left: " + store
               );
               again = Ah1zEntity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 4, 0.0F, packed.getTagElement("IvfPacked"));
               h.assertTrue(again != null, "the item puts it down");
               tick(VehicleWorld.get(level), again, 2);
               h.assertTrue(again.weapons().gunRounds() == 123, "its rounds: " + again.weapons().gunRounds());
               h.assertTrue(again.loadout().slot(2).empty(), "no stores on it: they are in the inventory");
               h.assertTrue(
                  Math.abs(again.assembly().airframe().integrity(Ah1zPart.TAIL_BOOM).damage() - 0.22) < 1.0E-9,
                  "its damage: " + again.assembly().airframe().integrity(Ah1zPart.TAIL_BOOM).damage()
               );
               h.succeed();
            } finally {
               if (e != null) {
                  e.discard();
               }

               if (again != null) {
                  again.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   private static BodyState root(VehicleWorld manager, Ah1zEntity e) {
      return manager.physics().state(e.assembly().fuselage());
   }

   private static void flight(GameTestHelper h, int strip, boolean airborne, Ah1zGameTests.FlightCheck check) {
      BlockPos p = VehicleTestTerrain.track(h, strip, 0, false, strip > 100 ? 96 : 24);
      VehicleTestTerrain.whenReady(h, () -> {
         Ah1zEntity e = null;

         try {
            e = spawn(h, p);
            VehicleWorld manager = VehicleWorld.get(h.getLevel());
            tick(manager, e, 40);

            try (Ah1zGameTests.Pilot pilot = new Ah1zGameTests.Pilot(h, e)) {
               pilot.run(manager, 80);
               h.assertTrue(e.assembly().flightModel().assisted(), "game uses the assisted law");
               if (airborne) {
                  pilot.keys.collectiveUp = true;
                  pilot.run(manager, 60);
                  pilot.keys.clear();
                  pilot.run(manager, 100);
               }

               check.run(h, manager, e, pilot);
               h.succeed();
            }
         } finally {
            if (e != null) {
               e.discard();
            }

            VehicleTestTerrain.release();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1200,
      batch = "ivf-ah1z-6"
   )
   public static void ah1zColdStartToGovernedRotorOnTheGround(GameTestHelper h) {
      flight(h, 50, false, (helper, manager, e, pilot) -> {
         BodyState start = root(manager, e);
         pilot.run(manager, 200);
         BodyState end = root(manager, e);
         helper.assertTrue(start.position().subtract(end.position()).length() < 0.1, "parked start stays still");
         helper.assertTrue(e.standsOnWheels() && !e.wrecked(), "intact on skids");
         helper.assertTrue(e.drive().rotor() > 0.99, "100 percent rotor");
         helper.assertTrue(HelicopterControlServer.state(e).engines() == 3, "one switch starts both engines");
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1200,
      batch = "ivf-ah1z-7"
   )
   public static void ah1zLiftsOffAndHoversInGroundEffect(GameTestHelper h) {
      flight(h, 50, true, (helper, manager, e, pilot) -> {
         BodyState start = root(manager, e);
         pilot.run(manager, 200);
         BodyState end = root(manager, e);
         double drift = start.position().subtract(end.position()).length();
         LOG.info("AH1Z assisted hover: drift {} m, velocity {}", drift, end.linearVelocity());
         helper.assertTrue(!e.standsOnWheels(), "Space lifts off");
         helper.assertTrue(drift < 1.0 && end.linearVelocity().length() < 0.15, "calm hover without a position lock: " + drift);
         helper.assertTrue(end.angularVelocity().length() < 0.01, "no uncommanded rotation");
         helper.assertTrue(e.drive().rotor() > 0.99, "no low rotor in hover");
         pilot.keys.collectiveUp = true;
         pilot.send();
         pilot.player.stopRiding();
         double y = end.position().y();
         tick(manager, e, 100);
         helper.assertTrue(Math.abs(root(manager, e).position().y() - y) < 0.2, "pilot loss cancels climb");
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1800,
      batch = "ivf-ah1z-8"
   )
   public static void ah1zForwardFlightAcceleratesOnHeading(GameTestHelper h) {
      flight(
         h,
         500,
         true,
         (helper, manager, e, pilot) -> {
            double y = root(manager, e).position().y();
            pilot.input.mouse(0.0, -300.0);
            pilot.run(manager, 160);
            HelicopterAfcs.Sensors sensors = e.assembly().flightModel().sensors();
            helper.assertTrue(sensors.velForward > 12.0, "mouse cyclic accelerates through tilt");
            helper.assertTrue(sensors.pitch < -0.18, "mouse holds pitch");
            helper.assertTrue(Math.abs(root(manager, e).position().y() - y) < 3.0, "vertical assistance remains manageable");
            pilot.input.mouse(0.0, 300.0);
            pilot.run(manager, 80);
            helper.assertTrue(sensors.velForward > 7.0, "neutral cyclic coasts rather than braking");
            pilot.input.mouse(300.0, 0.0);
            pilot.run(manager, 60);
            helper.assertTrue(sensors.roll > 0.15 && sensors.r > 0.04, "mouse bank coordinates forward turn");
            pilot.input.mouse(-300.0, 0.0);
            pilot.run(manager, 80);
            helper.assertTrue(Math.abs(sensors.roll) < 0.03, "mouse back to center levels bank");
            pilot.input.mouse(0.0, 300.0);
            pilot.run(manager, 60);
            pilot.keys.trimReset = true;
            pilot.run(manager, 1);
            pilot.keys.clear();
            pilot.run(manager, 80);

            for (Ah1zPart part : Ah1zPart.values()) {
               helper.assertTrue(!e.assembly().airframe().broken(part), "cyclic reset keeps " + part + " attached");
            }

            LOG.info(
               "AH1Z cyclic reset: pitch {} roll {} rates {}/{}/{}, controls {}",
               new Object[]{sensors.pitch, sensors.roll, sensors.p, sensors.q, sensors.r, HelicopterControlServer.state(e).pilot()}
            );
            helper.assertTrue(
               Math.abs(sensors.pitch) < 0.03 && Math.abs(sensors.roll) < 0.03,
               "cyclic reset stabilizes the airframe: pitch=" + sensors.pitch + ", roll=" + sensors.roll
            );
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1200,
      batch = "ivf-ah1z-9"
   )
   public static void ah1zDescentIsNotSlowedNearTheGround(GameTestHelper h) {
      flight(h, 50, true, (helper, manager, e, pilot) -> {
         double hovering = root(manager, e).position().y();
         pilot.keys.collectiveDown = true;
         pilot.run(manager, 50);
         helper.assertTrue(root(manager, e).position().y() < hovering - 7.0, "descends toward the ground");
         helper.assertTrue(e.assembly().flightModel().sensors().velUp < -3.9, "full commanded descent remains near ground");
         pilot.keys.clear();
         pilot.run(manager, 40);
         double y = root(manager, e).position().y();
         pilot.input.toggleEngine(0);
         pilot.run(manager, 100);
         helper.assertTrue(root(manager, e).position().y() < y - 0.3, "shut engines cannot sustain assisted hover");
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1200,
      batch = "ivf-ah1z-10"
   )
   public static void ah1zSpinsWithoutItsTailRotor(GameTestHelper h) {
      flight(h, 50, true, (helper, manager, e, pilot) -> {
         helper.assertTrue(root(manager, e).angularVelocity().length() < 0.01, "stable before damage");
         e.assembly().airframe().loseTailRotor();
         pilot.run(manager, 40);
         helper.assertTrue(e.assembly().flightModel().model().tailRotorLost(), "tail damage reaches flight model");
         helper.assertTrue(root(manager, e).angularVelocity().length() > 0.1, "assistance does not conceal tail rotor loss");
      });
   }

   private interface FlightCheck {
      void run(GameTestHelper var1, VehicleWorld var2, Ah1zEntity var3, Ah1zGameTests.Pilot var4);
   }

   private static final class Pilot implements AutoCloseable {
      final Ah1zEntity e;
      final ServerPlayer player;
      final EmbeddedChannel channel;
      final HelicopterControlInput input = new HelicopterControlInput(2, true);
      final HelicopterControlInput.Keys keys = new HelicopterControlInput.Keys();
      long sequence;

      Pilot(GameTestHelper h, Ah1zEntity vehicle) {
         this.e = vehicle;
         ServerLevel level = h.getLevel();
         Connection connection = new Connection(PacketFlow.SERVERBOUND);
         this.channel = new EmbeddedChannel(new ChannelHandler[]{connection});
         connection.setProtocol(ConnectionProtocol.PLAY);
         this.player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "ivf-flight-test"));
         this.player.connection = new ServerGamePacketListenerImpl(level.getServer(), connection, this.player);
         level.addNewPlayer(this.player);
         this.player.setPos(this.e.getX(), this.e.getY(), this.e.getZ());
         h.assertTrue(this.e.mount(this.player, 0), "pilot mounts");
         HelicopterNetwork.Controls hello = new HelicopterNetwork.Controls(this.e.getId(), this.sequence++, true, this.input.snapshot());
         HelicopterControlServer.receive(this.player, hello);
         this.input.toggleEngine(0);
         this.send();
      }

      void send() {
         this.input.step(0.05, this.keys);
         HelicopterControlServer.receive(this.player, new HelicopterNetwork.Controls(this.e.getId(), this.sequence++, false, this.input.snapshot()));
      }

      void run(VehicleWorld manager, int count) {
         for (int n = 0; n < count; n++) {
            this.send();
            Ah1zGameTests.tick(manager, this.e, 1);
            if (manager.physics().frozen(this.e.assembly().fuselage())) {
               throw new GameTestAssertException("flight left loaded test terrain at " + Ah1zGameTests.root(manager, this.e).position());
            }
         }
      }

      @Override
      public void close() {
         this.player.stopRiding();
         this.player.discard();
         this.channel.finishAndReleaseAll();
      }
   }
}
