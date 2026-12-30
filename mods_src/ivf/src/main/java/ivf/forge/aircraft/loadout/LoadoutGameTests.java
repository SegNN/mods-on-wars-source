package ivf.forge.aircraft.loadout;

import ivf.aircraft.Su25Points;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreEnvelope;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.stores.Su25Variant;
import ivf.physics.math.Quat;
import java.util.ArrayList;
import java.util.function.BiConsumer;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class LoadoutGameTests {
   private static final String BATCH = "ivf-su25-loadout";

   private LoadoutGameTests() {
   }

   private static LoadoutGameTests.Host host(GameTestHelper h) {
      BlockPos b = h.absolutePos(BlockPos.ZERO);
      return new LoadoutGameTests.Host(new Vec3(b.getX() + 0.5, b.getY() + 10, b.getZ() + 0.5));
   }

   private static Player crew(GameTestHelper h, LoadoutGameTests.Host host, int station, ItemStack held) {
      Player player = h.makeMockPlayer();
      player.getAbilities().instabuild = false;
      Vec3 p = host.stationPosition(station);
      player.setPos(p.x, p.y - 0.3 - player.getEyeHeight(), p.z - 3.0);
      player.setYRot(0.0F);
      player.setXRot(0.0F);
      player.setYHeadRot(0.0F);
      player.setItemInHand(InteractionHand.MAIN_HAND, held);
      return player;
   }

   private static ItemStack item(StoreType type) {
      return new ItemStack(LoadoutItems.item(type));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-su25-loadout"
   )
   public static void greenEnvelopeAcceptsClicksAwayFromThePylonIncludingRotatedAircraft(GameTestHelper h) {
      for (Quat rotation : new Quat[]{Quat.IDENTITY, Quat.axisAngle(ivf.physics.math.Vec3.Y, 1.1).multiply(Quat.axisAngle(ivf.physics.math.Vec3.Z, 0.12))}) {
         LoadoutGameTests.Host host = host(h);
         host.rotation = rotation;
         int station = 4;
         StoreType type = StoreCatalog.KH_29L;
         ivf.physics.math.Vec3 local = StoreEnvelope.of(station, type).center().add(new ivf.physics.math.Vec3(0.0, 0.0, 1.7));
         ivf.physics.math.Vec3 point = rotation.rotate(local);
         Vec3 target = host.origin.add(point.x(), point.y(), point.z());
         ivf.physics.math.Vec3 side = rotation.rotate(new ivf.physics.math.Vec3(2.0, 0.0, 0.0));
         Vec3 eye = target.add(side.x(), side.y(), side.z());
         Player player = h.makeMockPlayer();
         player.getAbilities().instabuild = false;
         player.setPos(eye.x, eye.y - player.getEyeHeight(), eye.z);
         player.lookAt(Anchor.EYES, target);
         player.setItemInHand(InteractionHand.MAIN_HAND, item(type));
         Vec3 look = player.getViewVector(1.0F);
         Vec3 actual = player.getEyePosition();
         h.assertTrue(
            LoadoutService.aimedStation(host, actual.x, actual.y, actual.z, look.x, look.y, look.z) == -1,
            "ray misses the old pylon aiming region"
         );
         h.assertTrue(LoadoutService.aimedStation(host, player, 1.0F) == station, "green envelope selects station 5 in its own axes");
         BlockPos obstacle = BlockPos.containing(actual.lerp(target, 0.5));
         player.level().setBlockAndUpdate(obstacle, Blocks.STONE.defaultBlockState());
         h.assertTrue(
            LoadoutService.interact(host, player, InteractionHand.MAIN_HAND) == InteractionResult.FAIL && host.loadout.slot(station).empty(),
            "cannot install through a block"
         );
         player.level().removeBlock(obstacle, false);
         h.assertTrue(
            LoadoutService.interact(host, player, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME, "click on the green envelope installs the missile"
         );
         h.assertTrue(host.loadout.slot(station).type() == type && player.getMainHandItem().isEmpty(), "correct station, item consumed once");
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-su25-loadout"
   )
   public static void greenEnvelopesChooseTheNearestIntersectionAndRespectReach(GameTestHelper h) {
      LoadoutGameTests.Host host = host(h);
      StoreType type = StoreCatalog.FAB_500;
      ivf.physics.math.Vec3 centre = LoadoutService.hintBox(host, 4, type, 1.0).center();
      Vec3 start = new Vec3(centre.x() - 1.0, centre.y(), centre.z());
      Vec3 end = start.add(5.0, 0.0, 0.0);
      LoadoutService.HintHit hit = LoadoutService.hintTarget(host, type, start, end, 1.0);
      h.assertTrue(hit != null && hit.station() == 4, "nearest box wins over earlier stations in the array");
      h.assertTrue(LoadoutService.hintTarget(host, type, start, start.add(0.3, 0.0, 0.0), 1.0) == null, "short reach cannot select a distant envelope");
      host.hang(4, Loadout.Slot.full(type));
      hit = LoadoutService.hintTarget(host, type, start, end, 1.0);
      h.assertTrue(hit != null && hit.station() == 3, "occupied station has no free green envelope");
      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-su25-loadout"
   )
   public static void everyStoreIsAnItem(GameTestHelper h) {
      for (StoreType type : StoreCatalog.all()) {
         ResourceLocation key = ForgeRegistries.ITEMS.getKey(LoadoutItems.item(type));
         h.assertTrue(key != null && key.toString().equals("ivf:su25_" + type.id()), "item for " + type.id() + ": " + key);
         h.assertTrue(item(type).getMaxStackSize() == 1, "one store per stack");
      }

      h.assertTrue(StoreItem.ids().size() == StoreCatalog.all().size(), "all stores");
      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-su25-loadout"
   )
   public static void aStoreGoesOnTheAimedPylonOnlyWhenTheRulesAllow(GameTestHelper h) {
      LoadoutGameTests.Host host = host(h);
      Player player = crew(h, host, 2, item(StoreCatalog.FAB_500));
      Vec3 eye = player.getEyePosition();
      Vec3 look = player.getViewVector(1.0F);
      h.assertTrue(
         LoadoutService.aimedStation(host, eye.x, eye.y, eye.z, look.x, look.y, look.z) == 2,
         "the crew aims at station 3"
      );
      h.assertTrue(LoadoutService.interact(host, player, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME, "hung");
      h.assertTrue(host.loadout.slot(2).type() == StoreCatalog.FAB_500 && player.getMainHandItem().isEmpty(), "on the pylon, out of the hand");
      player.setItemInHand(InteractionHand.MAIN_HAND, item(StoreCatalog.FAB_250));
      h.assertTrue(LoadoutService.install(host, 2, Loadout.Slot.full(StoreCatalog.FAB_250)) == LoadoutService.Outcome.OCCUPIED, "occupied");
      h.assertTrue(
         LoadoutService.interact(host, player, InteractionHand.MAIN_HAND) == InteractionResult.FAIL && player.getMainHandItem().getCount() == 1,
         "refused, the store stays in the hand"
      );
      h.assertTrue(
         LoadoutService.install(host, 0, Loadout.Slot.full(StoreCatalog.FAB_500)) == LoadoutService.Outcome.NOT_CLEARED, "the wingtip takes the R-60 only"
      );
      h.assertTrue(LoadoutService.install(host, 0, Loadout.Slot.full(StoreCatalog.R_60M)) == LoadoutService.Outcome.HUNG, "R-60M on the wingtip");
      host.ground = false;
      h.assertTrue(LoadoutService.install(host, 7, Loadout.Slot.full(StoreCatalog.FAB_500)) == LoadoutService.Outcome.AIRBORNE, "not in the air");
      host.ground = true;
      host.speed = 3.0;
      h.assertTrue(LoadoutService.install(host, 7, Loadout.Slot.full(StoreCatalog.FAB_500)) == LoadoutService.Outcome.MOVING, "not while rolling");
      host.speed = 0.0;
      host.base = 17300.0;
      h.assertTrue(LoadoutService.install(host, 7, Loadout.Slot.full(StoreCatalog.FAB_500)) == LoadoutService.Outcome.OVERWEIGHT, "not over 17.6 t");
      host.base = 9315.0;
      h.assertTrue(LoadoutService.install(host, 7, Loadout.Slot.full(StoreCatalog.FAB_500)) == LoadoutService.Outcome.HUNG, "the symmetric FAB-500");
      h.assertTrue(
         Math.abs(host.loadout.rollingMoment() - (76.0 * Su25Points.PYLONS.get(0).x() + 76.0 * StoreCatalog.R_60M.center(1, 0.0).x())) < 1.0E-6,
         "only the lone R-60M is asymmetric"
      );
      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-su25-loadout"
   )
   public static void anEmptyHandTakesTheStoreOffWithWhatItHadLeft(GameTestHelper h) {
      LoadoutGameTests.Host host = host(h);
      host.hang(4, new Loadout.Slot(StoreCatalog.B_8M1, 7, 0.0));
      Player player = crew(h, host, 4, ItemStack.EMPTY);
      h.assertTrue(LoadoutService.interact(host, player, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME && host.loadout.slot(4).empty(), "taken off");
      ItemStack found = ItemStack.EMPTY;

      for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
         if (player.getInventory().getItem(i).getItem() instanceof StoreItem) {
            found = player.getInventory().getItem(i);
         }
      }

      h.assertTrue(
         !found.isEmpty() && StoreItem.slot(found).equals(new Loadout.Slot(StoreCatalog.B_8M1, 7, 0.0)),
         "the pod comes back with its 7 rockets: " + (found.isEmpty() ? "none" : StoreItem.slot(found))
      );
      h.assertTrue(StoreItem.slot(item(StoreCatalog.PTB_800)).equals(Loadout.Slot.full(StoreCatalog.PTB_800)), "a new drop tank is full");
      h.assertTrue(LoadoutService.remove(host, 4, new Loadout.Slot[1]) == LoadoutService.Outcome.EMPTY, "nothing left there");
      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-su25-loadout"
   )
   public static void sneakingOpensTheLoadoutScreenWithTheServersNumbers(GameTestHelper h) {
      LoadoutGameTests.Host host = host(h);
      ArrayList<LoadoutNetwork.Show> sent = new ArrayList<>();
      BiConsumer<Player, LoadoutNetwork.Show> opener = LoadoutNetwork.opener;
      LoadoutNetwork.opener = (who, show) -> sent.add(show);

      try {
         for (int s : new int[]{1, 2, 3, 4}) {
            host.hang(s, Loadout.Slot.full(StoreCatalog.FAB_500));
         }

         Player player = crew(h, host, 2, ItemStack.EMPTY);
         player.setShiftKeyDown(true);
         h.assertTrue(LoadoutService.interact(host, player, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME && sent.size() == 1, "the screen opens");
         Loadout shown = sent.get(0).loadout();
         Loadout.Report report = shown.report(sent.get(0).baseMass(), sent.get(0).baseCenter());
         h.assertTrue(shown.slots().equals(host.loadout.slots()), "the same loadout");
         h.assertTrue(
            report.asymmetry() == Loadout.Severity.SEVERE && report.rollingMoment() > 8000.0 && !report.fitForTakeoff(),
            "four FAB-500 on the left wing: " + report
         );
         h.assertTrue(host.loadout.slot(2).type() == StoreCatalog.FAB_500, "sneaking takes nothing off");
      } finally {
         LoadoutNetwork.opener = opener;
      }

      h.succeed();
   }

   static final class Host implements LoadoutHost {
      final Loadout loadout = new Loadout(Su25Variant.SU25);
      final Vec3 origin;
      boolean ground = true;
      double speed;
      double base = 9410.0;
      Quat rotation = Quat.IDENTITY;

      Host(Vec3 origin) {
         this.origin = origin;
      }

      @Override
      public Loadout loadout() {
         return this.loadout;
      }

      @Override
      public Vec3 stationPosition(int station) {
         ivf.physics.math.Vec3 p = this.rotation.rotate(Su25Points.PYLONS.get(station));
         return this.origin.add(p.x(), p.y(), p.z());
      }

      @Override
      public LoadoutHost.StationPose stationPose(int station, double partial) {
         Vec3 p = this.stationPosition(station);
         return new LoadoutHost.StationPose(new ivf.physics.math.Vec3(p.x, p.y, p.z), this.rotation);
      }

      @Override
      public boolean standsOnWheels() {
         return this.ground;
      }

      @Override
      public double groundSpeed() {
         return this.speed;
      }

      @Override
      public double baseMass() {
         return this.base;
      }

      @Override
      public ivf.physics.math.Vec3 baseCenter() {
         return new ivf.physics.math.Vec3(0.0, 1.2, -1.0);
      }

      @Override
      public void hang(int station, Loadout.Slot slot) {
         this.loadout.set(station, slot);
      }

      @Override
      public Loadout.Slot unhang(int station) {
         return this.loadout.clear(station);
      }

      @Override
      public int hostId() {
         return -1;
      }
   }
}
