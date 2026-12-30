package ivf.forge.test;

import ivf.aircraft.crew.AircraftAlerts;
import ivf.aircraft.stores.Su25Armament;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.frame.MtsMissileWarnings;
import ivf.forge.aircraft.weapons.AircraftLock;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.math.Vec3;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class AircraftWarningsGameTests {
   private AircraftWarningsGameTests() {
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-warnings-fire"
   )
   public static void engineFireWarnsOnTheCorrectSide(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 24);
      VehicleTestTerrain.whenReady(h, () -> {
         Su25Entity e = null;

         try {
            e = Su25Entity.spawn(h.getLevel(), p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F);
            VehicleWorld manager = VehicleWorld.get(h.getLevel());

            for (int n = 0; n < 30; n++) {
               manager.tick();
            }

            h.assertTrue(e.warnings().flags() == 0, "parked cold Su-25 is quiet");
            e.damage().strike("nacelle-left", 70.0, h.getLevel().damageSources().generic());
            e.tick();
            manager.tick();
            h.assertTrue((e.warnings().flags() & AircraftAlerts.Alert.FIRE_LEFT.bit()) != 0, "actual left nacelle fire is announced");
            h.assertTrue((e.warnings().flags() & AircraftAlerts.Alert.FIRE_RIGHT.bit()) == 0, "no invented right fire");
            e.damage().strike("nacelle-right", 70.0, h.getLevel().damageSources().generic());
            e.tick();
            manager.tick();
            h.assertTrue((e.warnings().flags() & AircraftAlerts.Alert.FIRE_RIGHT.bit()) != 0, "right nacelle has its own warning");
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
      batch = "ivf-warnings-viper"
   )
   public static void viperColdParkIsQuietButAirborneLowRotorWarns(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 24);
      VehicleTestTerrain.whenReady(h, () -> {
         Ah1zEntity e = null;

         try {
            VehicleWorld manager = VehicleWorld.get(h.getLevel());
            e = Ah1zEntity.spawn(h.getLevel(), p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F);

            for (int n = 0; n < 40; n++) {
               manager.tick();
            }

            h.assertTrue(e.warnings().flags() == 0, "cold parked Viper must not sound a low RPM horn");
            e.discard();
            e = Ah1zEntity.spawn(h.getLevel(), p.getX() + 0.5, p.getY() + 10, p.getZ() + 12, 0.0F);
            manager = VehicleWorld.get(h.getLevel());

            for (int n = 0; n < 3; n++) {
               manager.tick();
            }

            h.assertTrue((e.warnings().flags() & AircraftAlerts.Alert.ROTOR_LOW.bit()) != 0, "airborne without rotor speed is a real low RPM condition");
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
      batch = "ivf-warnings-missiles"
   )
   public static void irAamWarnsAsApproachAndRadarMissileAsRadarLaunch(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 240, 0, false, 24);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            Su25Entity e = null;
            boolean var15 = false /* VF: Semaphore variable */;

            try {
               var15 = true;
               e = Su25Entity.spawn(h.getLevel(), p.getX() + 0.5, p.getY() + 12, p.getZ() + 12, 0.0F);
               Player n = h.makeMockPlayer();
               Vec3 at = e.trackPoint();
               AircraftLock.Lock lock = AircraftLock.Lock.of(e, true);
               Vec3 from = at.add(new Vec3(0.0, 0.0, 180.0));
               long id = LaunchedWeapons.launch(
                  h.getLevel(),
                  new LaunchedWeapons.Launch(
                     n, n, Su25Armament.R73_FLIGHT, Su25Armament.R73, from, Vec3.Z.multiply(-1.0), Vec3.ZERO, lock, Su25Armament.R73_SEEKER
                  )
               );
               BlockPos wall = BlockPos.containing(at.x(), at.y() + 0.5, at.z() + 90.0);

               for (int nx = -1; nx <= 1; nx++) {
                  for (int y = -2; y <= 2; y++) {
                     h.getLevel().setBlockAndUpdate(wall.offset(nx, y, 0), Blocks.STONE.defaultBlockState());
                  }
               }

               e.warnings().tick();
               h.assertTrue((e.warnings().flags() & AircraftAlerts.Alert.MISSILE.bit()) == 0, "solid terrain masks the optical missile warning");

               for (int x = -1; x <= 1; x++) {
                  for (int y = -2; y <= 2; y++) {
                     h.getLevel().setBlockAndUpdate(wall.offset(x, y, 0), Blocks.AIR.defaultBlockState());
                  }
               }

               e.warnings().tick();
               h.assertTrue((e.warnings().flags() & AircraftAlerts.Alert.MISSILE.bit()) != 0, "live R-73 approach warns");
               h.assertTrue(
                  (e.warnings().flags() & (AircraftAlerts.Alert.RADAR_LOCK.bit() | AircraftAlerts.Alert.RADAR_LAUNCH.bit())) == 0,
                  "passive IR seeker emits no radar lock/launch warning"
               );

               for (int nx = 0; nx < 400 && LaunchedWeapons.fate(id) == LaunchedWeapons.Fate.FLYING; nx++) {
                  LaunchedWeapons.advance(h.getLevel());
               }

               e.warnings().tick();
               h.assertTrue((e.warnings().flags() & AircraftAlerts.Alert.MISSILE.bit()) == 0, "ended missile warning clears");
               LaunchedWeapons.launch(
                  h.getLevel(), new LaunchedWeapons.Launch(n, n, Su25Armament.R73_FLIGHT, Su25Armament.R73, from, Vec3.Z.multiply(-1.0), Vec3.ZERO, lock)
               );
               e.warnings().tick();
               h.assertTrue((e.warnings().flags() & AircraftAlerts.Alert.RADAR_LAUNCH.bit()) != 0, "radar-guided air target produces RWR launch warning");
               e.warnings().radar(0);
               e.warnings().radar(1);
               e.warnings().tick();
               h.assertTrue((e.warnings().flags() & AircraftAlerts.Alert.RADAR_LOCK.bit()) != 0, "real radar emitter feed reaches warning state");

               for (int nx = 0; nx < 21; nx++) {
                  e.warnings().tick();
               }

               h.assertTrue((e.warnings().flags() & AircraftAlerts.Alert.RADAR_LOCK.bit()) == 0, "unrefreshed radar track expires");
               h.succeed();
               var15 = false;
            } finally {
               if (var15) {
                  if (e != null) {
                     e.discard();
                  }

                  for (int n = 0; n < 400 && LaunchedWeapons.inFlight(h.getLevel()) > 0; n++) {
                     LaunchedWeapons.advance(h.getLevel());
                  }

                  VehicleTestTerrain.release();
               }
            }

            if (e != null) {
               e.discard();
            }

            for (int n = 0; n < 400 && LaunchedWeapons.inFlight(h.getLevel()) > 0; n++) {
               LaunchedWeapons.advance(h.getLevel());
            }

            VehicleTestTerrain.release();
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-warnings-mts"
   )
   public static void missileAdapterMatchesTheInstalledMtsJar(GameTestHelper h) {
      String jar = System.getProperty("ivf.mtsJar");
      if (jar == null) {
         System.out.println("IVF ALERTS: optional MTS jar check skipped; supply -PmtsJar to validate the installed version");
         h.succeed();
      } else {
         try {
            try (URLClassLoader loader = new URLClassLoader(new URL[]{Path.of(jar).toUri().toURL()}, AircraftWarningsGameTests.class.getClassLoader())) {
               MtsMissileWarnings.verify(loader);
               h.succeed();
            }
         } catch (LinkageError | Exception var7) {
            throw new GameTestAssertException("MTS missile adapter mismatch: " + var7);
         }
      }
   }
}
