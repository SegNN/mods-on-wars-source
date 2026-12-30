package ivf.forge.test;

import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.ForgeCollisionScene;
import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.body.RigidPart;
import ivf.physics.bridge.PhysicsTickClock;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class MovingSurfaceFleetGameTests {
   private MovingSurfaceFleetGameTests() {
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-moving-surface-fleet"
   )
   public static void activePartsPushPeopleWithoutMovingRidersOrPeopleInInactiveGaps(GameTestHelper h) {
      verify(h, 6.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-moving-surface-fleet"
   )
   public static void distantDetachedMembersAndUnboundPartsStillPushPeople(GameTestHelper h) {
      verify(h, 40.0);
   }

   private static BodyHandle part(PhysicsWorld world, String id, Vec3 center) {
      return world.addBody(
         BodyDefinition.assembled(
            id,
            List.of(new RigidPart("panel", new ShapeSpec.Box(new Vec3(0.6, 1.0, 0.6)), 500.0, Vec3.ZERO, Quat.IDENTITY)),
            center,
            Quat.IDENTITY,
            Vec3.ZERO,
            Vec3.ZERO,
            0.8,
            0.0
         )
      );
   }

   private static Player pedestrian(GameTestHelper h, Vec3 feet, List<Player> people) {
      Player player = h.makeMockPlayer();
      player.setPos(feet.x(), feet.y(), feet.z());
      player.setNoGravity(true);
      h.getLevel().getChunkAt(BlockPos.containing(feet.x(), feet.y(), feet.z()));
      h.assertTrue(h.getLevel().addFreshEntity(player), "Pedestrian must participate in the real level entity query");
      people.add(player);
      return player;
   }

   private static void verify(GameTestHelper h, double distance) {
      BlockPos pos = h.absolutePos(new BlockPos(6, 8, 6));
      Vec3 p = new Vec3(pos.getX(), pos.getY(), pos.getZ());
      ArrayList<Player> people = new ArrayList<>();
      ArmorStand proxy = new ArmorStand(h.getLevel(), p.x(), p.y(), p.z());

      try (PhysicsWorld world = new PhysicsWorld(WorldConfig.defaults().withGravity(Vec3.ZERO))) {
         BodyHandle left = part(world, "left", p.add(new Vec3(-distance, 1.0, 0.0)));
         BodyHandle right = part(world, "right", p.add(new Vec3(distance, 1.0, 0.0)));
         BodyHandle inactive = part(world, "inactive", p.add(new Vec3(0.0, 1.0, 0.0)));
         BodyHandle loose = part(world, "unbound", p.add(new Vec3(0.0, 1.0, 8.0)));
         BodyState state = world.state(inactive);
         world.restoreLoosePose(inactive, new BodyState(state.position(), state.rotation(), state.centerOfMass(), Vec3.ZERO, Vec3.ZERO, false));
         ForgeAssemblyBinding binding = new ForgeAssemblyBinding(world, proxy, left, List.of(left, right, inactive));

         try (ForgeCollisionScene scene = ForgeCollisionScene.register(h.getLevel(), world, List.of(loose))) {
            scene.bind(binding);
            Player nearLeft = pedestrian(h, p.add(new Vec3(-distance + 0.8, 0.0, 0.0)), people);
            Player nearRight = pedestrian(h, p.add(new Vec3(distance + 0.8, 0.0, 0.0)), people);
            Player nearLoose = pedestrian(h, p.add(new Vec3(0.0, 0.0, 8.8)), people);
            Player inGap = pedestrian(h, p, people);
            Player rider = pedestrian(h, p.add(new Vec3(-distance - 0.8, 0.0, 0.0)), people);
            h.assertTrue(rider.startRiding(proxy, true), "Driver must be mounted for the query");
            rider.setPos(p.x() - distance - 0.8, p.y(), p.z());
            net.minecraft.world.phys.Vec3 leftBefore = nearLeft.position();
            net.minecraft.world.phys.Vec3 rightBefore = nearRight.position();
            net.minecraft.world.phys.Vec3 looseBefore = nearLoose.position();
            net.minecraft.world.phys.Vec3 gapBefore = inGap.position();
            net.minecraft.world.phys.Vec3 riderBefore = rider.position();
            h.assertTrue(world.state(left).active() && world.state(right).active() && !world.state(inactive).active(), "Active panels and resting gap part");
            scene.publish(new PhysicsTickClock.Frame(world.snapshot(), world.snapshot()));
            h.assertTrue(nearLeft.position().distanceTo(leftBefore) > 0.02, "First active member must clear the standing pedestrian");
            h.assertTrue(nearRight.position().distanceTo(rightBefore) > 0.02, "Last active member must clear the standing pedestrian");
            h.assertTrue(nearLoose.position().distanceTo(looseBefore) > 0.02, "Unbound active debris must clear the standing pedestrian");
            h.assertTrue(inGap.position().distanceTo(gapBefore) < 1.0E-8, "An inactive member in the assembly envelope gap must not acquire a new push");
            h.assertTrue(rider.position().distanceTo(riderBefore) < 1.0E-8 && rider.isPassenger(), "Mounted driver must retain the seat pose");
            h.succeed();
         }
      } finally {
         for (Player player : people) {
            player.discard();
         }

         proxy.discard();
      }
   }
}
