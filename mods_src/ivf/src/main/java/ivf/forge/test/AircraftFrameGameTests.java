package ivf.forge.test;

import ivf.aircraft.Su25Definition;
import ivf.aircraft.crew.PilotPhysiology;
import ivf.aircraft.frame.AnimationState;
import ivf.aircraft.frame.HitboxSpec;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class AircraftFrameGameTests {
   private static final Logger LOG = LoggerFactory.getLogger("ivf-aircraft");

   private AircraftFrameGameTests() {
   }

   private static void tick(VehicleWorld manager, Su25Entity e, int ticks) {
      for (int i = 0; i < ticks; i++) {
         manager.tick();
         e.tick();
      }
   }

   private static boolean canopy(Su25Entity e) {
      AnimationState a = e.animations();
      return a.target(a.index("kabina"));
   }

   private static double amount(Su25Entity e) {
      AnimationState a = e.animations();
      return a.amount(a.index("kabina"));
   }

   private static Player crew(GameTestHelper h, VehicleWorld manager, Su25Entity e, Vec3 eye, Vec3 at) {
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

   private static String hit(VehicleWorld manager, Su25Entity e, Vec3 from, Vec3 to) {
      BodyState root = manager.physics().state(e.assembly().fuselage());
      AircraftHitboxes.Hit h = e.hitboxCast(root.worldPoint(from), root.worldPoint(to));
      return h == null ? "nothing" : h.region().id();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 900,
      batch = "ivf-aircraft-2"
   )
   public static void su25PilotWorksTheCanopyFromTheSeat(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(h, () -> {
         ServerLevel level = h.getLevel();
         Su25Entity e = null;

         try {
            e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 2, 0.0F);
            if (e == null) {
               throw new GameTestAssertException("no Su-25 spawned");
            }

            VehicleWorld manager = VehicleWorld.get(level);
            tick(manager, e, 120);
            Player pilot = h.makeMockPlayer();
            h.assertTrue(e.mount(pilot), "the pilot takes the seat");
            tick(manager, e, 5);
            h.assertTrue(canopy(e), "open while he climbs in");
            tick(manager, e, 30);
            h.assertTrue(!canopy(e), "shut over him");
            tick(manager, e, 45);
            h.assertTrue(amount(e) == 0.0, "fully shut: " + amount(e));
            Player outside = crew(h, manager, e, new Vec3(6.0, 3.0, -1.0), new Vec3(6.0, 1.4, -1.5));
            h.assertTrue(!e.pilotCanopy(outside) && !canopy(e), "a bystander has no handle inside the cockpit");
            h.assertTrue(e.pilotCanopy(pilot) && canopy(e), "the key opens it from the seat");
            tick(manager, e, 20);
            h.assertTrue(Math.abs(amount(e) - 0.5) < 0.06, "it travels for two seconds, half way after one: " + amount(e));
            tick(manager, e, 25);
            h.assertTrue(amount(e) == 1.0, "open: " + amount(e));
            tick(manager, e, 100);
            h.assertTrue(canopy(e), "an open canopy stays open on the ground while he sits: his request holds");
            h.assertTrue(e.pilotCanopy(pilot) && !canopy(e), "the key shuts it");
            tick(manager, e, 45);
            h.assertTrue(amount(e) == 0.0, "shut: " + amount(e));
            tick(manager, e, 200);
            h.assertTrue(!canopy(e), "and the automatic rule does not open it again while he sits");
            pilot.stopRiding();
            tick(manager, e, 2);
            h.assertTrue(canopy(e), "out on the ground: open");
            h.assertTrue(e.mount(pilot), "back in");
            tick(manager, e, 5);
            h.assertTrue(canopy(e), "open while he climbs in");
            h.assertTrue(e.pilotCanopy(pilot) && !canopy(e), "the key inside the delay shuts it");
            tick(manager, e, 60);
            h.assertTrue(!canopy(e) && amount(e) == 0.0, "shut, and not reopened when the delay ran out");
            PilotPhysiology body = e.crew().physiology(0);

            for (int ticks = 0; !body.unconscious() && ticks < 200; ticks++) {
               body.update(0.05, 8.0);
            }

            tick(manager, e, 1);
            h.assertTrue(e.crewUnconscious(0), "G-LOC");
            h.assertTrue(!e.pilotCanopy(pilot) && !canopy(e), "no key from a pilot in G-LOC");
            h.succeed();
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
      timeoutTicks = 600,
      batch = "ivf-aircraft-1"
   )
   public static void su25HitboxesAndCanopy(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 2, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               }

               VehicleWorld manager = VehicleWorld.get(level);
               tick(manager, e, 120);
               h.assertTrue(canopy(e) && amount(e) == 1.0, "parked with nobody in: the canopy open, " + amount(e));
               List<AircraftHitboxes.Region> regions = AircraftHitboxes.regions(e);
               long pylons = regions.stream().filter(r -> r.kind() == HitboxSpec.Kind.STATION).count();
               LOG.info("AIRCRAFT su25 regions: {}", regions.stream().map(r -> r.id() + ":" + r.kind()).toList());
               h.assertTrue(pylons == 10L, "ten pylons: " + pylons);
               h.assertTrue(regions.stream().anyMatch(r -> r.kind() == HitboxSpec.Kind.GEAR && r.id().equals("gear/nose")), "the nose leg");
               h.assertTrue(
                  hit(manager, e, new Vec3(5.0, 4.0, -2.0), new Vec3(5.0, -1.0, -2.0)).equals("wing_left"),
                  "down through the left wing: " + hit(manager, e, new Vec3(5.0, 4.0, -2.0), new Vec3(5.0, -1.0, -2.0))
               );
               h.assertTrue(
                  hit(manager, e, new Vec3(-1.2, 1.2, 8.0), new Vec3(-1.2, 1.2, -2.0)).equals("nacelle-right"),
                  "into the right intake: " + hit(manager, e, new Vec3(-1.2, 1.2, 8.0), new Vec3(-1.2, 1.2, -2.0))
               );
               h.assertTrue(
                  hit(manager, e, new Vec3(0.0, 5.2, -6.5), new Vec3(0.0, 1.0, -6.5)).equals("fin"),
                  "down the fin: " + hit(manager, e, new Vec3(0.0, 5.2, -6.5), new Vec3(0.0, 1.0, -6.5))
               );
               e.hang(2, Loadout.Slot.full(StoreCatalog.byId("fab500")));
               tick(manager, e, 2);
               Vec3 pylon = Su25Definition.INSTANCE.stations().get(2).point();
               String under = hit(manager, e, pylon.add(new Vec3(0.0, -3.0, -0.3)), pylon.add(new Vec3(0.0, -0.3, -0.3)));
               h.assertTrue(under.equals("store/2"), "up into the FAB-500 on station 3: " + under);
               Player crew = crew(h, manager, e, new Vec3(-3.3, 2.7, 3.8), new Vec3(-1.0, 2.1, 3.8));
               h.assertTrue(e.interact(crew, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME && !canopy(e), "a click on the open canopy shuts it");
               tick(manager, e, 20);
               h.assertTrue(Math.abs(amount(e) - 0.5) < 0.06, "half way after a second: " + amount(e));
               tick(manager, e, 25);
               h.assertTrue(amount(e) == 0.0, "shut after two: " + amount(e));
               h.assertTrue(hit(manager, e, new Vec3(2.6, 2.5, 3.8), new Vec3(-2.0, 1.7, 3.8)).equals("canopy"), "the shut canopy's hitbox where it is drawn");
               crew = crew(h, manager, e, new Vec3(2.6, 2.5, 3.8), new Vec3(0.0, 2.1, 3.8));
               h.assertTrue(e.interact(crew, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME && canopy(e), "a click on the shut canopy opens it");
               tick(manager, e, 45);
               Player pilot = crew(h, manager, e, new Vec3(6.0, 3.0, -1.0), new Vec3(6.0, 1.4, -1.5));
               h.assertTrue(
                  e.interact(pilot, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME && pilot.getVehicle() == e, "a click on the wing seats the pilot"
               );
               tick(manager, e, 5);
               h.assertTrue(canopy(e), "open while he climbs in");
               tick(manager, e, 30);
               h.assertTrue(!canopy(e), "shut over him");
               pilot.stopRiding();
               tick(manager, e, 2);
               h.assertTrue(canopy(e), "open when he got out on the ground");
               LOG.info(String.format(Locale.ROOT, "AIRCRAFT su25 canopy amount %.2f, %d regions", amount(e), regions.size()));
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
}
