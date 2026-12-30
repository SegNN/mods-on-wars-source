package ivf.forge.test;

import ivf.forge.IvfServerConfig;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.FuelPumps;
import ivf.forge.vehicle.FuelService;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.Jerrycan;
import ivf.forge.vehicle.MtsCompat;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class FuelGameTests {
   private static final int ROAD = 420;

   private FuelGameTests() {
   }

   private static void log(String format, Object... args) {
      LoggerFactory.getLogger(FuelGameTests.class).info(format, args);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 400,
      batch = "ivf-fuelroad"
   )
   public static void eachVehicleBurnsWhatItsEngineDoesOverADistanceOfRoad(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, h.absolutePos(new BlockPos(6, 191, 6)), 420, 0, false);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(h, () -> {
         try {
            double humvee = wheeled(h, level, p, HumveeVariant.M1167, 60.0, 9.0);
            h.assertTrue(humvee > 0.1 && humvee < 0.4, "Humvee at 60 km/h: " + humvee + " l/km");
            h.runAfterDelay(5L, () -> {
               try {
                  double bike = wheeled(h, level, p, HumveeVariant.PITBIKE, 40.0, 9.0);
                  h.assertTrue(bike > 0.012 && bike < 0.05, "Pit bike at 40 km/h: " + bike + " l/km");
                  h.runAfterDelay(5L, () -> {
                     try {
                        double bmp = tracked(h, level, p, 30.0, 14.0);
                        h.assertTrue(bmp > 0.7 && bmp < 1.6, "BMP-2 at 30 km/h: " + bmp + " l/km");
                        h.succeed();
                     } catch (Error | RuntimeException var8) {
                        LoggerFactory.getLogger(FuelGameTests.class).error("fuel road scene", var8);
                        throw var8;
                     } finally {
                        VehicleTestTerrain.release();
                     }
                  });
               } catch (Error | RuntimeException var5x) {
                  LoggerFactory.getLogger(FuelGameTests.class).error("fuel road scene", var5x);
                  VehicleTestTerrain.release();
                  throw var5x;
               }
            });
         } catch (Error | RuntimeException var5) {
            LoggerFactory.getLogger(FuelGameTests.class).error("fuel road scene", var5);
            VehicleTestTerrain.release();
            throw var5;
         }
      });
   }

   private static double wheeled(GameTestHelper h, ServerLevel level, BlockPos p, HumveeVariant variant, double kmh, double seconds) {
      HumveeEntity e = HumveeEntity.spawn(
         level, p.getX() + 0.5, p.getY() + variant.rootGround() + 0.1, p.getZ() - 10, 0.0F, variant, HumveeLivery.GREEN
      );
      h.assertTrue(e != null, variant + " spawns");

      double var37;
      try {
         VehicleWorld manager = VehicleWorld.get(level);
         HumveeRig rig = e.rig();
         Player driver = h.makeMockPlayer();
         long[] seq = new long[]{0L};
         e.fuelTank().set(e.fuelTank().capacity());
         h.assertTrue(e.mount(driver, 0) && rig.engine().running(), variant + ": the driver starts it");
         double target = kmh / 3.6;
         double integral = 0.0;
         int warm = 0;

         for (int i = 0; i < 40; i++) {
            e.control(driver, new VehicleNetwork.Controls(e.getId(), ++seq[0], 0.0F, 0.0F, 0.0F, false, false, false));
            manager.tick();
         }

         while (rig.speed() < target * 0.97 && warm++ < 400) {
            e.control(driver, new VehicleNetwork.Controls(e.getId(), ++seq[0], 1.0F, 0.0F, 0.0F, false, false, false));
            manager.tick();
         }

         e.tick();
         double start = e.fuelTank().litres();
         double startZ = e.getZ();
         double startPhysics = manager.root(e).position().z();
         double min = 1.0E9;
         double max = 0.0;
         double v0 = rig.speed();
         int ticks = (int)Math.round(seconds * 20.0);

         for (int i = 0; i < ticks; i++) {
            min = Math.min(min, rig.speed());
            max = Math.max(max, rig.speed());
            double error = target - rig.speed();
            integral = Math.max(-1.0, Math.min(1.0, integral + error * 0.05 * 0.6));
            e.control(
               driver,
               new VehicleNetwork.Controls(
                  e.getId(), ++seq[0], (float)Math.max(0.0, Math.min(1.0, error * 1.5 + integral + 0.3)), 0.0F, 0.0F, false, false, false
               )
            );
            manager.tick();
         }

         e.tick();
         double litres = start - e.fuelTank().litres();
         double metres = e.getZ() - startZ;
         h.assertTrue(!manager.held(e), variant + ": the road was there all the way");
         h.assertTrue(e.getZ() < p.getZ() + 420 - 10, variant + ": it stayed on the road: z " + (e.getZ() - p.getZ()));
         h.assertTrue(
            Math.abs(metres / seconds * 3.6 - kmh) < kmh * 0.12,
            variant
               + " held "
               + kmh
               + " km/h: "
               + metres / seconds * 3.6
               + " (physics "
               + (manager.root(e).position().z() - startPhysics) / seconds * 3.6
               + ", speeds "
               + v0 * 3.6
               + " "
               + min * 3.6
               + ".."
               + max * 3.6
               + ", warm "
               + warm
               + ")"
         );
         double perKm = litres / (metres / 1000.0);
         log("IVF FUEL {} {} km/h: {} l over {} m = {} l/km", variant, kmh, litres, metres, perKm);
         h.assertTrue(Math.abs(e.fuelLevel() - e.fuelTank().litres()) < 0.06, variant + ": the clients know the level: " + e.fuelLevel());
         var37 = perKm;
      } finally {
         e.discard();
      }

      return var37;
   }

   private static double tracked(GameTestHelper h, ServerLevel level, BlockPos p, double kmh, double seconds) {
      Bmp2Entity v = Bmp2Entity.spawn(level, p.getX() + 0.5, p.getY() + 0.05, p.getZ() - 6, 0.0F);
      h.assertTrue(v != null, "BMP-2 spawns");

      double var23;
      try {
         VehicleWorld manager = VehicleWorld.get(level);
         Player driver = h.makeMockPlayer();
         long[] seq = new long[]{1L};
         v.fuelTank().set(v.fuelTank().capacity());
         h.assertTrue(v.mount(driver, 0) && v.running(), "BMP-2: the driver starts it");
         float throttle = (float)(kmh / 3.6 / 18.055555555555554);

         for (int i = 0; i < 30; i++) {
            v.control(driver, new TrackedNetwork.Controls(v.getId(), ++seq[0], 0.0F, 0.0F, true, false, false, 0.0F, 0.0F, false));
            manager.tick();
            v.tick();
         }

         for (int i = 0; i < 80; i++) {
            v.control(driver, new TrackedNetwork.Controls(v.getId(), ++seq[0], throttle, 0.0F, false, false, false, 0.0F, 0.0F, false));
            manager.tick();
            v.tick();
         }

         double start = v.fuelTank().litres();
         double startZ = v.getZ();
         int ticks = (int)Math.round(seconds * 20.0);

         for (int i = 0; i < ticks; i++) {
            v.control(driver, new TrackedNetwork.Controls(v.getId(), ++seq[0], throttle, 0.0F, false, false, false, 0.0F, 0.0F, false));
            manager.tick();
            v.tick();
         }

         double litres = start - v.fuelTank().litres();
         double metres = v.getZ() - startZ;
         h.assertTrue(Math.abs(metres / seconds * 3.6 - kmh) < kmh * 0.15, "BMP-2 held " + kmh + " km/h: " + metres / seconds * 3.6);
         double perKm = litres / (metres / 1000.0);
         log("IVF FUEL BMP-2 {} km/h: {} l over {} m = {} l/km", kmh, litres, metres, perKm);
         var23 = perKm;
      } finally {
         v.discard();
      }

      return var23;
   }

   private static BlockPos pad(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 3, 6));
      ServerLevel level = h.getLevel();

      for (int x = -7; x <= 7; x++) {
         for (int z = -7; z <= 7; z++) {
            level.setBlockAndUpdate(p.offset(x, -1, z), Blocks.STONE.defaultBlockState());
         }
      }

      return p;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100
   )
   public static void anEngineDiesOnAnEmptyTankAndStartsAgainOnceItIsFed(GameTestHelper h) {
      BlockPos p = pad(h);
      ServerLevel level = h.getLevel();
      HumveeEntity e = HumveeEntity.spawn(level, p.getX(), p.getY() + 0.4, p.getZ(), 0.0F);
      h.assertTrue(e != null, "Humvee spawns");

      try {
         VehicleWorld manager = VehicleWorld.get(level);
         HumveeRig rig = e.rig();
         Player driver = h.makeMockPlayer();
         long seq = 0L;
         e.fuelTank().set(0.004);
         h.assertTrue(e.mount(driver, 0) && rig.engine().running(), "It starts on what is left");
         int ticks = 0;

         while (rig.engine().running() && ticks++ < 200) {
            e.control(driver, new VehicleNetwork.Controls(e.getId(), ++seq, 1.0F, 0.0F, 0.0F, false, false, false));
            manager.tick();
            e.tick();
         }

         h.assertTrue(!rig.engine().running() && e.fuelTank().dry(), "The engine died on the empty tank after " + ticks + " ticks");
         h.assertTrue(e.fuelLevel() < 1.0E-4, "The panel shows it dry: " + e.fuelLevel());
         e.control(driver, new VehicleNetwork.Controls(e.getId(), ++seq, 0.0F, 0.0F, 0.0F, false, true, false));
         e.tick();
         h.assertTrue(!rig.engine().running(), "The key does not start a dry engine");
         double left = e.fuelTank().litres();
         double poured = FuelService.pour(e, "diesel", 10.0);
         h.assertTrue(
            Math.abs(poured - 10.0) < 1.0E-9 && Math.abs(e.fuelTank().litres() - left - 10.0) < 1.0E-6,
            "10 l of diesel go in: " + left + " + 10 = " + e.fuelTank().litres()
         );
         e.control(driver, new VehicleNetwork.Controls(e.getId(), ++seq, 0.0F, 0.0F, 0.0F, false, true, false));
         h.assertTrue(rig.engine().running(), "It starts once fed");
         h.assertTrue(FuelService.pour(e, "gasoline", 5.0) == 0.0 && FuelService.pour(e, "water", 5.0) == 0.0, "A diesel takes no petrol and no water");
      } finally {
         e.discard();
      }

      Bmp2Entity var22 = Bmp2Entity.spawn(level, p.getX(), p.getY() + 0.05, p.getZ(), 0.0F);
      h.assertTrue(var22 != null, "BMP-2 spawns");

      try {
         Player driver = h.makeMockPlayer();
         var22.fuelTank().set(0.002);
         h.assertTrue(var22.mount(driver, 0) && var22.running(), "The BMP-2 starts on what is left");
         int ticks = 0;

         while (var22.running() && ticks++ < 200) {
            VehicleWorld.get(level).tick();
            var22.tick();
         }

         h.assertTrue(!var22.running() && var22.fuelTank().dry(), "Its engine dies at idle on empty tanks after " + ticks + " ticks");
         var22.control(driver, new TrackedNetwork.Controls(var22.getId(), 5L, 0.0F, 0.0F, true, true, false, 0.0F, 0.0F, false));
         h.assertTrue(!var22.running(), "It does not start dry");
         FuelService.pour(var22, "diesel", 20.0);
         var22.control(driver, new TrackedNetwork.Controls(var22.getId(), 6L, 0.0F, 0.0F, true, true, false, 0.0F, 0.0F, false));
         h.assertTrue(var22.running(), "It starts once fed");
      } finally {
         var22.discard();
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100
   )
   public static void aJerrycanPoursIntoAVehicleAndFillsFromAndEmptiesIntoATank(GameTestHelper h) {
      BlockPos p = pad(h);
      ServerLevel level = h.getLevel();
      HumveeEntity e = HumveeEntity.spawn(level, p.getX(), p.getY() + 0.4, p.getZ(), 0.0F);
      h.assertTrue(e != null, "Humvee spawns");

      try {
         for (int i = 0; i < 20; i++) {
            VehicleWorld.get(level).tick();
         }

         Jerrycan item = (Jerrycan)VehicleRegistry.JERRYCAN.get();
         e.fuelTank().set(10.0);
         Player player = h.makeMockPlayer();
         Vec3 box = e.getBoundingBox().getCenter();
         player.setPos(box.x + 4.5, box.y - 1.0, box.z);
         player.setYRot(90.0F);
         player.setYHeadRot(90.0F);
         player.setXRot(10.0F);
         h.assertTrue(
            Jerrycan.target(player) == e,
            "The can finds the vehicle in the crosshair: eye "
               + player.getEyePosition()
               + " view "
               + player.getViewVector(1.0F)
               + " box "
               + e.getBoundingBox()
               + " found "
               + Jerrycan.target(player)
         );
         ItemStack can = Jerrycan.filled(item, "diesel", 20.0);
         player.setItemInHand(InteractionHand.MAIN_HAND, can);
         h.assertTrue(e.interact(player, InteractionHand.MAIN_HAND) == InteractionResult.PASS, "The vehicle lets a jerrycan's click through to the can");
         InteractionResultHolder<ItemStack> used = item.use(level, player, InteractionHand.MAIN_HAND);
         h.assertTrue(used.getResult().consumesAction() && player.isUsingItem(), "Holding use on the vehicle starts pouring");

         for (int i = 0; i < 50; i++) {
            item.onUseTick(level, player, can, 72000 - i);
         }

         h.assertTrue(
            Math.abs(e.fuelTank().litres() - 15.0) < 1.0E-6 && Math.abs(Jerrycan.litres(can) - 15.0) < 1.0E-6,
            "50 ticks pour 5 l: tank " + e.fuelTank().litres() + ", can " + Jerrycan.litres(can)
         );

         for (int i = 0; i < 200 && player.isUsingItem(); i++) {
            item.onUseTick(level, player, can, 72000 - i);
         }

         h.assertTrue(
            Jerrycan.litres(can) == 0.0 && Jerrycan.fluid(can).isEmpty() && Math.abs(e.fuelTank().litres() - 30.0) < 1.0E-6 && !player.isUsingItem(),
            "The can empties into the tank and stops: " + e.fuelTank().litres()
         );
         ItemStack petrol = Jerrycan.filled(item, "gasoline", 20.0);
         player.setItemInHand(InteractionHand.MAIN_HAND, petrol);
         player.startUsingItem(InteractionHand.MAIN_HAND);
         item.onUseTick(level, player, petrol, 72000);
         h.assertTrue(Jerrycan.litres(petrol) == 20.0 && Math.abs(e.fuelTank().litres() - 30.0) < 1.0E-6 && !player.isUsingItem(), "Petrol is refused by a diesel");
         FluidTank tank = new FluidTank(16000);
         tank.fill(new FluidStack(Fluids.LAVA, 10000), FluidAction.EXECUTE);
         ItemStack empty = new ItemStack(item);
         Jerrycan.exchange(empty, tank, false, null);
         double perLitre = FuelService.millibucketsPerLitre();
         h.assertTrue(
            Jerrycan.fluid(empty).equals("lava")
               && Math.abs(Jerrycan.litres(empty) - 20.0) < 1.0E-6
               && tank.getFluidAmount() == 10000 - (int)Math.round(20.0 * perLitre),
            "The can fills with 20 l from the tank: " + Jerrycan.litres(empty) + " l, tank " + tank.getFluidAmount() + " mB"
         );
         Jerrycan.exchange(empty, tank, true, null);
         h.assertTrue(Jerrycan.litres(empty) == 0.0 && tank.getFluidAmount() == 10000, "Sneak + click pours it back: tank " + tank.getFluidAmount());
         ItemStack diesel = Jerrycan.filled(item, "diesel", 20.0);
         Jerrycan.exchange(diesel, tank, false, null);
         h.assertTrue(Jerrycan.litres(diesel) == 20.0 && tank.getFluidAmount() == 10000, "A can of diesel is not topped up with lava");
         ItemStack lava = new ItemStack(item);
         Jerrycan.exchange(lava, tank, false, null);
         h.assertTrue(FuelService.pour(e, Jerrycan.fluid(lava), Jerrycan.litres(lava)) > 0.0, "Lava feeds the diesel, as in MTS");
      } finally {
         e.discard();
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100
   )
   public static void aPumpFillsAVehicleAtItsRateUntilFullOrDry(GameTestHelper h) {
      BlockPos p = pad(h);
      ServerLevel level = h.getLevel();
      HumveeEntity e = HumveeEntity.spawn(level, p.getX(), p.getY() + 0.4, p.getZ(), 0.0F, HumveeVariant.PITBIKE, HumveeLivery.GREEN);
      h.assertTrue(e != null, "Pit bike spawns");

      try {
         FluidTank tank = new FluidTank(15000);
         tank.fill(new FluidStack(Fluids.LAVA, 15000), FluidAction.EXECUTE);
         MtsCompat.Pump pump = new MtsCompat.Pump(null, tank, null);
         e.fuelTank().set(0.0);
         h.assertTrue(FuelPumps.transfer(pump, e, null) == null, "The first tick goes on");
         double perTick = 10.0 / FuelService.millibucketsPerLitre();
         h.assertTrue(
            Math.abs(e.fuelTank().litres() - perTick) < 1.0E-9 && tank.getFluidAmount() == 14990,
            "One tick moves the pump's 10 mB: " + e.fuelTank().litres() + " l"
         );
         int ticks = 1;
         Component end = null;

         while (end == null && ticks++ < 1000) {
            end = FuelPumps.transfer(pump, e, null);
         }

         h.assertTrue(
            end != null && e.fuelTank().full() && ((TranslatableContents)end.getContents()).getKey().equals("message.ivf.fuel_pump_done"),
            "The 4 l tank fills and the pump stops: " + e.fuelTank().litres() + " after " + ticks + " ticks"
         );
         h.assertTrue(Math.abs(ticks - 4.0 / perTick) <= 1.0, "At 0.04 l a tick: " + ticks + " ticks for 4 l");
         log("IVF FUEL pump: {} ticks for the pit bike's 4 l, MTS loaded: {}", ticks, MtsCompat.loaded());
         FluidTank small = new FluidTank(500);
         small.fill(new FluidStack(Fluids.LAVA, 25), FluidAction.EXECUTE);
         e.fuelTank().set(0.0);
         end = null;
         ticks = 0;

         while (end == null && ticks++ < 100) {
            end = FuelPumps.transfer(new MtsCompat.Pump(null, small, null), e, null);
         }

         h.assertTrue(
            end != null
               && ((TranslatableContents)end.getContents()).getKey().equals("message.ivf.fuel_pump_empty")
               && Math.abs(e.fuelTank().litres() - 0.1) < 1.0E-9,
            "A pump that runs dry stops with what it had: " + e.fuelTank().litres()
         );
         h.assertTrue(
            MtsCompat.pump(null) == null && (MtsCompat.loaded() || MtsCompat.fuels() == null), "Without MTS nothing is an MTS pump and there is no MTS table"
         );
      } finally {
         e.discard();
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40
   )
   public static void theMtsPumpMembersIvfReadsExistInTheGivenJar(GameTestHelper h) {
      String jar = System.getProperty("ivf.mtsJar");
      if (jar != null && !jar.isBlank()) {
         try (URLClassLoader loader = new URLClassLoader(new URL[]{new File(jar).toURI().toURL()}, FuelGameTests.class.getClassLoader())) {
            MtsCompat.verify(loader);
            log("IVF FUEL: every MTS member IVF reads exists in {}", jar);
         } catch (LinkageError | Exception var7) {
            throw new GameTestAssertException("MTS reflection does not match " + jar + ": " + var7);
         }

         h.succeed();
      } else {
         log("IVF FUEL: no -PmtsJar given, the MTS reflection check is skipped");
         h.succeed();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100
   )
   public static void theLevelIsSavedLoadedAndPacked(GameTestHelper h) {
      BlockPos p = pad(h);
      ServerLevel level = h.getLevel();
      HumveeEntity e = HumveeEntity.spawn(level, p.getX(), p.getY() + 0.4, p.getZ(), 0.0F, HumveeVariant.M939, HumveeLivery.GREEN);
      h.assertTrue(e != null, "M939 spawns");

      try {
         h.assertTrue(
            Math.abs(e.fuelTank().litres() - e.fuelTank().capacity() * IvfServerConfig.get(IvfServerConfig.FUEL_START_FRACTION)) < 1.0E-6,
            "A new vehicle comes with the server's share of a tank: " + e.fuelTank().litres()
         );
         e.fuelTank().set(137.25);
         CompoundTag saved = new CompoundTag();
         e.saveWithoutId(saved);
         h.assertTrue(saved.getDouble("IvfFuel") == 137.25, "Saved: " + saved.getDouble("IvfFuel"));
         HumveeEntity loaded = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
         loaded.load(saved);
         h.assertTrue(
            loaded.variant() == HumveeVariant.M939 && loaded.fuelTank().litres() == 137.25 && Math.abs(loaded.fuelLevel() - 137.25) < 0.001,
            "Loaded: " + loaded.fuelTank().litres()
         );
         CompoundTag legacy = saved.copy();
         legacy.remove("IvfFuel");
         HumveeEntity old = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
         old.load(legacy);
         h.assertTrue(old.fuelTank().full() && old.fuelTank().capacity() == 295.0, "A vehicle saved before fuel comes full: " + old.fuelTank().litres());
         CompoundTag packed = e.storedState();
         HumveeEntity again = HumveeEntity.spawn(level, p.getX() + 5, p.getY() + 0.4, p.getZ(), 0.0F, HumveeVariant.M939, HumveeLivery.GREEN);
         h.assertTrue(again != null, "Second M939");

         try {
            again.restoreStored(packed);
            h.assertTrue(again.fuelTank().litres() == 137.25, "The packed item keeps it: " + again.fuelTank().litres());
         } finally {
            again.discard();
         }
      } finally {
         e.discard();
      }

      Bmp2Entity var34 = Bmp2Entity.spawn(level, p.getX(), p.getY() + 0.05, p.getZ(), 0.0F);
      h.assertTrue(var34 != null, "BMP-2 spawns");

      try {
         var34.fuelTank().set(321.5);
         CompoundTag saved = new CompoundTag();
         var34.saveWithoutId(saved);
         Bmp2Entity loaded = new Bmp2Entity((EntityType<? extends Bmp2Entity>)VehicleRegistry.BMP2.get(), level);
         loaded.load(saved);
         h.assertTrue(loaded.fuelTank().litres() == 321.5 && Math.abs(loaded.fuelLevel() - 321.5) < 0.001, "BMP-2 loaded: " + loaded.fuelTank().litres());
         CompoundTag stored = var34.storedState();
         Bmp2Entity fresh = Bmp2Entity.spawn(level, p.getX() + 6, p.getY() + 0.05, p.getZ(), 0.0F);
         h.assertTrue(fresh != null, "Second BMP-2");

         try {
            fresh.restoreStored(stored);
            h.assertTrue(fresh.fuelTank().litres() == 321.5, "BMP-2 item keeps it: " + fresh.fuelTank().litres());
         } finally {
            fresh.discard();
         }
      } finally {
         var34.discard();
      }

      h.assertTrue(List.of(HumveeVariant.values()).stream().allMatch(variant -> variant.fuel().capacity() > 0.0), "Every variant has a tank");
      h.succeed();
   }
}
