package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class Round90BotDriveGameTests {
   private Round90BotDriveGameTests() {
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 2400,
      batch = "ivf-r90-bot"
   )
   public static void aBotDrivesAHumveeAndABmp2(GameTestHelper h) {
      run(h, "humvee:m1167", () -> run(h, "bmp2:bmp2", h::succeed));
   }

   private static Mob husk(GameTestHelper h, double x, double y, double z) {
      Husk bot = (Husk)EntityType.HUSK.create(h.getLevel());
      bot.moveTo(x, y, z, 0.0F, 0.0F);
      bot.setNoAi(true);
      bot.setPersistenceRequired();
      bot.setHealth(bot.getMaxHealth());
      h.getLevel().addFreshEntity(bot);
      return bot;
   }

   private static void log(String format, Object... args) {
      LoggerFactory.getLogger(Round90BotDriveGameTests.class).info(format, args);
   }

   private static double heading(Entity v) {
      return IvfFleetApi.headingYaw(v);
   }

   private static double speed(Entity v) {
      double[] info = IvfFleetApi.driveInfo(v);
      return info == null ? Double.NaN : info[0];
   }

   private static void run(GameTestHelper h, String model, Runnable then) {
      BlockPos p = VehicleTestTerrain.track(h, 150, 0, false, 24);
      ServerLevel level = h.getLevel();
      log("IVF R90 {} road at {}", model, p);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            log("IVF R90 {} road ready", model);
            AABB sweep = new AABB(p.getX() - 8, p.getY() - 2, p.getZ() - 24, p.getX() + 8, p.getY() + 8, p.getZ() + 8);

            for (Entity old : level.getEntities((Entity)null, sweep, ex -> IvfFleetApi.isIvfVehicle(ex) || ex instanceof Mob)) {
               old.discard();
            }

            Entity v = IvfFleetApi.spawn(level, model, null, null, p.getX() + 0.5, p.getY(), p.getZ() - 8, 0.0F, null);
            if (v == null) {
               AABB box = new AABB(p.getX() - 2, p.getY() + 0.3, p.getZ() - 12, p.getX() + 3, p.getY() + 2, p.getZ() - 4);
               h.fail(
                  model
                     + " spawns: noCollision="
                     + level.noCollision(box)
                     + " entities="
                     + level.getEntities((Entity)null, box.inflate(6.0), ex -> true)
                     + " floor="
                     + level.getBlockState(p.below())
                     + " p="
                     + p
                     + " solid="
                     + BlockPos.betweenClosedStream(box).filter(b -> !level.getBlockState(b).isAir()).map(b -> b.toShortString() + level.getBlockState(b)).toList()
                     + " collisions="
                     + level.getEntityCollisions(null, box)
               );
            }

            Mob bot = husk(h, p.getX() + 0.5, p.getY(), p.getZ() - 8);
            Mob second = husk(h, p.getX() + 0.5, p.getY(), p.getZ() - 8);

            try {
               IvfFleetApi.setFuel(v, 0.0);
               h.assertTrue(!IvfFleetApi.seatBot(v, bot, 0), model + ": no driver on an empty tank");
               h.assertTrue(IvfFleetApi.seatBot(v, second, 1) && bot.getVehicle() == null, model + ": a passenger seat is given on an empty tank");
               IvfFleetApi.unseatBot(v, second);
               h.assertTrue(second.getVehicle() == null, model + ": unseatBot let the passenger out");
               IvfFleetApi.setFuel(v, 1.0);
               h.assertTrue(IvfFleetApi.seatBot(v, bot, 0), model + ": seatBot puts the bot at the wheel");
               h.assertTrue(bot.getVehicle() == v && v.getControllingPassenger() == bot, model + ": the bot is the controlling passenger");
               h.assertTrue(!IvfFleetApi.seatBot(v, second, 0), model + ": the seat is taken");
               h.assertTrue(IvfFleetApi.seatBot(v, bot, 0), model + ": seating the same bot on the same seat again is fine");
               boolean running = v instanceof HumveeEntity hv ? hv.rig().engine().running() : ((Bmp2Entity)v).running();
               h.assertTrue(running, model + ": the engine runs without a player");
               double[] info = IvfFleetApi.driveInfo(v);
               h.assertTrue(
                  info != null && info.length >= 8 && info[2] > 1.0 && info[4] > 2.0 && info[7] > 500.0 && info[5] > 3.0,
                  model + ": driveInfo " + Arrays.toString(info)
               );
               log("IVF R90 {} driveInfo {}", model, Arrays.toString(info));
               if (v instanceof HumveeEntity) {
                  h.assertTrue(info[3] > 0.1 && info[3] < 1.2, model + ": a wheeled vehicle has a steering lock: " + info[3]);
               }

               double[] yaw = new double[2];
               List<Round90BotDriveGameTests.Stage> stages = new ArrayList<>();
               stages.add(new Round90BotDriveGameTests.Stage(120, i -> {
                  if (i % 5 == 0) {
                     IvfFleetApi.driveBot(v, 1.0, 0.0, 0.0, false);
                  }
               }, () -> {
                  h.assertTrue(speed(v) > 2.0, model + ": a 5-tick cadence keeps the gas: " + speed(v));
                  double moved = Math.hypot(v.getX() - p.getX() - 0.5, v.getZ() - (p.getZ() - 8));
                  h.assertTrue(moved > 10.0, model + ": the bot drove off " + moved + " m, speed " + speed(v));
                  h.assertTrue(speed(v) > 2.0, model + ": speed " + speed(v));
               }));
               stages.add(new Round90BotDriveGameTests.Stage(16, i -> {}, () -> {
                  if (v instanceof HumveeEntity hvx) {
                     h.assertTrue(hvx.rig().input().throttle() == 0.0, model + ": the controls were let go");
                  }
               }));
               stages.add(
                  new Round90BotDriveGameTests.Stage(
                     120,
                     i -> IvfFleetApi.driveBot(v, 0.0, 0.0, 1.0, false),
                     () -> {
                        h.assertTrue(Math.abs(speed(v)) < 0.5, model + ": the brake stopped it: " + speed(v));
                        h.assertTrue(
                           !IvfFleetApi.driveBotReverse(null, true) && IvfFleetApi.driveBotReverse(v, true),
                           model + ": the reverse gear is taken at a standstill"
                        );
                     }
                  )
               );
               stages.add(new Round90BotDriveGameTests.Stage(40, i -> IvfFleetApi.driveBot(v, 1.0, 0.0, 0.0, false), () -> {
                  h.assertTrue(speed(v) < -1.0, model + ": gas in reverse drives backwards: " + speed(v));
                  if (v instanceof HumveeEntity) {
                     h.assertTrue(!IvfFleetApi.driveBotReverse(v, false), model + ": a wheeled vehicle changes its gear only when nearly stopped");
                  }
               }));
               stages.add(new Round90BotDriveGameTests.Stage(120, i -> IvfFleetApi.driveBot(v, 0.0, 0.0, 1.0, true), () -> {
                  h.assertTrue(Math.abs(speed(v)) < 0.5 && IvfFleetApi.driveBotReverse(v, false), model + ": stopped, forward gear again: " + speed(v));
                  yaw[0] = heading(v);
               }));
               stages.add(new Round90BotDriveGameTests.Stage(60, i -> IvfFleetApi.driveBot(v, 0.6, 1.0, 0.0, false), () -> {
                  double turned = Mth.wrapDegrees(heading(v) - yaw[0]);
                  h.assertTrue(turned > 8.0, model + ": steer +1 must turn RIGHT (yaw grows): " + turned);
               }));
               stages.add(new Round90BotDriveGameTests.Stage(120, i -> IvfFleetApi.driveBot(v, 0.0, 0.0, 1.0, true), () -> {
                  h.assertTrue(Math.abs(speed(v)) < 0.5, model + ": stopped again: " + speed(v));
                  yaw[0] = heading(v);
               }));
               stages.add(new Round90BotDriveGameTests.Stage(60, i -> IvfFleetApi.driveBot(v, 0.6, -1.0, 0.0, false), () -> {
                  double turned = Mth.wrapDegrees(heading(v) - yaw[0]);
                  h.assertTrue(turned < -8.0, model + ": steer -1 must turn LEFT (yaw falls): " + turned);
               }));
               stages.add(
                  new Round90BotDriveGameTests.Stage(
                     120,
                     i -> IvfFleetApi.driveBot(v, 0.0, 0.0, 1.0, true),
                     () -> {
                        h.assertTrue(Math.abs(speed(v)) < 0.5, model + ": stopped once more: " + speed(v));
                        IvfFleetApi.driveBot(v, Double.NaN, 0.0, 0.0, false);
                        IvfFleetApi.driveBot(v, 5.0, -9.0, 7.0, false);
                        IvfFleetApi.driveBot(null, 1.0, 0.0, 0.0, false);
                        double[] spot = new double[]{v.getX(), v.getY(), v.getZ()};
                        IvfFleetApi.unseatBot(v, bot);
                        h.assertTrue(bot.getVehicle() == null && v.getPassengers().isEmpty(), model + ": unseatBot let the bot out");
                        h.assertTrue(
                           bot.distanceToSqr(spot[0], spot[1], spot[2]) < 64.0, model + ": it stands by the vehicle: " + bot.distanceToSqr(spot[0], spot[1], spot[2])
                        );
                        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "ivf-r90-driver"));

                        try {
                           h.assertTrue(IvfFleetApi.seatDriver(v, player), model + ": seatDriver takes a player");
                           h.assertTrue(player.getVehicle() == v, model + ": the player rides");
                           IvfFleetApi.driveBot(v, 1.0, 0.0, 0.0, false);
                           if (v instanceof HumveeEntity hvx) {
                              h.assertTrue(hvx.rig().input().throttle() == 0.0, model + ": driveBot leaves a player's vehicle alone");
                           }
                        } finally {
                           player.stopRiding();
                        }

                        h.assertTrue(
                           IvfFleetApi.seatBot(v, bot, 0),
                           model
                              + ": the bot can board again: alive "
                              + bot.isAlive()
                              + " riding "
                              + String.valueOf(bot.getVehicle())
                              + " passengers "
                              + String.valueOf(v.getPassengers())
                              + " seats "
                              + String.valueOf(v instanceof HumveeEntity hvx ? hvx.seatMap() : ((Bmp2Entity)v).seatMap())
                              + " dry "
                              + (v instanceof HumveeEntity hvx ? hvx.fuelTank().dry() : ((Bmp2Entity)v).fuelTank().dry())
                        );
                     }
                  )
               );
               int[] stage = new int[]{0, 0};
               Runnable[] step = new Runnable[1];
               step[0] = () -> {
                  Round90BotDriveGameTests.Stage s = stages.get(stage[0]);

                  try {
                     if (stage[1] < s.ticks()) {
                        s.each().accept((int)(stage[1]++));
                     } else {
                        log("IVF R90 {} stage {} done: speed {} yaw {} at {} {}", model, stage[0], speed(v), heading(v), v.getX(), v.getZ());
                        s.end().run();
                        stage[0]++;
                        stage[1] = 0;
                     }
                  } catch (Error | RuntimeException var11x) {
                     cleanup(v, bot, second);
                     VehicleTestTerrain.release();
                     throw var11x;
                  }

                  if (stage[0] < stages.size()) {
                     h.runAfterDelay(1L, () -> step[0].run());
                  } else {
                     cleanup(v, bot, second);
                     VehicleTestTerrain.release();
                     h.runAfterDelay(2L, then);
                  }
               };
               h.runAfterDelay(1L, () -> step[0].run());
            } catch (Error | RuntimeException var15) {
               cleanup(v, bot, second);
               VehicleTestTerrain.release();
               throw var15;
            }
         }
      );
   }

   private static void cleanup(Entity v, Entity bot, Entity second) {
      bot.stopRiding();
      second.stopRiding();
      bot.discard();
      second.discard();
      if (v != null) {
         v.discard();
      }
   }

   private record Stage(int ticks, IntConsumer each, Runnable end) {
   }
}
