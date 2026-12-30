package ivf.forge.test;

import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeWeaponSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class Round95BotGunnerGameTests {
   private Round95BotGunnerGameTests() {
   }

   private static void log(String format, Object... args) {
      LoggerFactory.getLogger(Round95BotGunnerGameTests.class).info(format, args);
   }

   private static Mob husk(GameTestHelper h, double x, double y, double z, double hp) {
      Husk bot = (Husk)EntityType.HUSK.create(h.getLevel());
      bot.moveTo(x, y, z, 0.0F, 0.0F);
      bot.setNoAi(true);
      bot.setPersistenceRequired();
      bot.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
      bot.setHealth((float)hp);
      h.getLevel().addFreshEntity(bot);
      return bot;
   }

   private static void poll(GameTestHelper h, int limit, Round95BotGunnerGameTests.Poll each, Runnable then) {
      int[] t = new int[]{0};
      Runnable[] next = new Runnable[1];
      next[0] = () -> {
         boolean done;
         try {
            done = each.done((int)(t[0]++));
         } catch (Error | RuntimeException var8) {
            throw var8;
         }

         if (!done && t[0] < limit) {
            h.runAfterDelay(1L, () -> next[0].run());
         } else {
            then.run();
         }
      };
      h.runAfterDelay(1L, () -> next[0].run());
   }

   private static int gunnerSeat(String model) {
      return IvfFleetApi.seatRoles(model).indexOf("GUNNER");
   }

   private static void gunner(GameTestHelper h, String model, Runnable then) {
      BlockPos p = VehicleTestTerrain.track(h, 150, 0, false, 24);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            AABB sweep = new AABB(p.getX() - 20, p.getY() - 2, p.getZ() - 24, p.getX() + 20, p.getY() + 12, p.getZ() + 60);

            for (Entity old : level.getEntities((Entity)null, sweep, ex -> IvfFleetApi.isIvfVehicle(ex) || ex instanceof Mob)) {
               old.discard();
            }

            Entity v = IvfFleetApi.spawn(level, model, null, null, p.getX() + 0.5, p.getY(), p.getZ() - 8, 0.0F, null);
            if (v == null) {
               VehicleTestTerrain.release();
               h.fail(model + " does not spawn");
            } else {
               Mob bot = husk(h, p.getX() + 0.5, p.getY(), p.getZ() - 8, 25.0);
               List<Entity> mess = new ArrayList<>(List.of(v, bot));
               Runnable fail = () -> {
                  for (Entity ex : mess) {
                     if (ex instanceof LivingEntity le) {
                        le.stopRiding();
                     }

                     ex.discard();
                  }

                  VehicleTestTerrain.release();
               };

               try {
                  int seat = gunnerSeat(model);
                  h.assertTrue(seat > 0, model + ": the model has a gunner seat: " + seat);
                  h.assertTrue(IvfFleetApi.seatBot(v, bot, seat), model + ": seatBot puts the bot on the gunner's seat");
                  Bmp2Entity b = (Bmp2Entity)v;
                  Bmp2Weapons weapons = b.weapons();
                  Bmp2Weapons.Ammo light = weapons.carries(Bmp2Weapons.Ammo.PKT) ? Bmp2Weapons.Ammo.PKT : Bmp2Weapons.Ammo.M240;
                  Bmp2Weapons.Ammo heavy = null;

                  for (Bmp2Weapons.Ammo a : List.of(Bmp2Weapons.Ammo.APFSDS_125, Bmp2Weapons.Ammo.APFSDS_120, Bmp2Weapons.Ammo.AP_25, Bmp2Weapons.Ammo.AP)) {
                     if (weapons.carries(a)) {
                        heavy = a;
                        break;
                     }
                  }

                  h.assertTrue(heavy != null, model + ": the model carries a main gun load");
                  Bmp2Weapons.Ammo heavyAmmo = heavy;
                  int lightFull = weapons.rounds(light);
                  int heavyFull = weapons.rounds(heavyAmmo);
                  Mob man = husk(h, p.getX() + 0.5, p.getY(), p.getZ() + 26, 40.0);
                  mess.add(man);
                  poll(
                     h,
                     700,
                     t -> !IvfFleetApi.botFire(v, bot, man.getX(), man.getY() + 1.0, man.getZ(), 1, true) && t > 2
                        ? false
                        : !man.isAlive() || man.getHealth() < man.getMaxHealth() - 1.0F,
                     () -> {
                        try {
                           IvfFleetApi.botFire(v, bot, man.getX(), man.getY() + 1.0, man.getZ(), 1, false);
                           log(
                              "IVF R95 {}: light gun, man {} hp, {} rounds of {} spent, {} of {}",
                              model,
                              man.getHealth(),
                              lightFull - weapons.rounds(light),
                              light,
                              heavyFull - weapons.rounds(heavyAmmo),
                              heavyAmmo
                           );
                           h.assertTrue(
                              !man.isAlive() || man.getHealth() < man.getMaxHealth() - 1.0F, model + ": the machine gun's rounds hurt the man: " + man.getHealth()
                           );
                           h.assertTrue(
                              weapons.rounds(light) < lightFull, model + ": the light gun spent its rounds: " + weapons.rounds(light) + " of " + lightFull
                           );
                           h.assertTrue(
                              weapons.rounds(heavyAmmo) == heavyFull,
                              model + ": the main gun was not used against a man: " + weapons.rounds(heavyAmmo) + " of " + heavyFull
                           );
                           Entity target = IvfFleetApi.spawn(
                              level, "humvee:m1167", null, null, p.getX() + 0.5, p.getY(), p.getZ() + 34, 180.0F, null
                           );
                           h.assertTrue(target != null, model + ": the target vehicle spawns");
                           mess.add(target);
                           Mob driver = husk(h, target.getX(), target.getY(), target.getZ(), 25.0);
                           mess.add(driver);
                           IvfFleetApi.seatBot(target, driver, 0);
                           float hull0 = ((HumveeEntity)target).hullHealth();
                           int lightNow = weapons.rounds(light);
                           poll(
                              h,
                              1500,
                              t2 -> {
                                 IvfFleetApi.botFire(v, bot, target.getX(), target.getY() + 1.0, target.getZ(), 2, true);
                                 return target.isRemoved()
                                    || ((HumveeEntity)target).hullHealth() < hull0 - 1.0F
                                    || ((HumveeEntity)target).damageState().brokenMask() != 0;
                              },
                              () -> {
                                 try {
                                    IvfFleetApi.botFire(v, bot, target.getX(), target.getY() + 1.0, target.getZ(), 2, false);
                                    log(
                                       "IVF R95 {}: heavy gun, target removed {} hull {} -> {}, {} rounds of {} spent, light {} -> {}",
                                       model,
                                       target.isRemoved(),
                                       hull0,
                                       target.isRemoved() ? -1.0F : ((HumveeEntity)target).hullHealth(),
                                       heavyFull - weapons.rounds(heavyAmmo),
                                       heavyAmmo,
                                       lightNow,
                                       weapons.rounds(light)
                                    );
                                    h.assertTrue(
                                       weapons.rounds(heavyAmmo) < heavyFull,
                                       model + ": the main gun spent rounds against a vehicle: " + weapons.rounds(heavyAmmo) + " of " + heavyFull
                                    );
                                    h.assertTrue(
                                       target.isRemoved()
                                          || ((HumveeEntity)target).hullHealth() < hull0 - 1.0F
                                          || ((HumveeEntity)target).damageState().brokenMask() != 0,
                                       model + ": the rounds damaged the vehicle"
                                    );
                                    h.assertTrue(weapons.rounds(light) == lightNow, model + ": the machine gun was not used against a vehicle");
                                    fail.run();
                                    h.runAfterDelay(2L, then);
                                 } catch (Error | RuntimeException var14x) {
                                    fail.run();
                                    throw var14x;
                                 }
                              }
                           );
                        } catch (Error | RuntimeException var19x) {
                           fail.run();
                           throw var19x;
                        }
                     }
                  );
               } catch (Error | RuntimeException var19) {
                  fail.run();
                  throw var19;
               }
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 6000,
      batch = "ivf-r95-gunner"
   )
   public static void aBotGunnerFiresTheGunOfTheKindAsked(GameTestHelper h) {
      gunner(h, "bmp2:bmp2", () -> gunner(h, "bradley:m2a3", () -> gunner(h, "t72:t72a", () -> gunner(h, "abrams:m1a2", h::succeed))));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-r96-wheeled-gunner"
   )
   public static void aWheeledGunnerHoldsFireWhileTheMountSwings(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 60, 0, false, 12);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(h, () -> {
         AABB sweep = new AABB(p.getX() - 30, p.getY() - 2, p.getZ() - 12, p.getX() + 30, p.getY() + 12, p.getZ() + 30);

         for (Entity old : level.getEntities((Entity)null, sweep, ex -> IvfFleetApi.isIvfVehicle(ex) || ex instanceof Mob)) {
            old.discard();
         }

         Entity v = IvfFleetApi.spawn(level, "humvee:m1167_m2", null, null, p.getX() + 0.5, p.getY(), p.getZ() + 4, 0.0F, null);
         if (v == null) {
            VehicleTestTerrain.release();
            h.fail("humvee:m1167_m2 does not spawn");
         } else {
            Mob bot = husk(h, v.getX(), v.getY(), v.getZ(), 25.0);
            Runnable clean = () -> {
               bot.stopRiding();
               bot.discard();
               v.discard();
               VehicleTestTerrain.release();
            };

            try {
               int seat = gunnerSeat("humvee:m1167_m2");
               h.assertTrue(seat > 0 && IvfFleetApi.seatBot(v, bot, seat), "the bot takes the gunner's seat: " + seat);
               HumveeWeaponSystem system = ((HumveeEntity)v).weaponSystem();
               int full = system.snapshot().ammo();
               h.assertTrue(full > 0 && !IvfFleetApi.weaponReloading(v), "weaponReloading: false for a fresh armed vehicle (ammo " + full + ")");
               h.assertTrue(!IvfFleetApi.weaponReloading(null) && !IvfFleetApi.weaponReloading(bot), "weaponReloading: false for null and for a mob");
               double tx = v.getX() + 25.0;
               double ty = v.getY() + 1.5;
               double tz = v.getZ();
               int[] first = new int[]{-1};
               poll(h, 200, t -> {
                  IvfFleetApi.botFire(v, bot, tx, ty, tz, 0, true);
                  if (first[0] < 0 && system.snapshot().ammo() < full) {
                     first[0] = t;
                  }

                  return first[0] >= 0 && t > first[0] + 6;
               }, () -> {
                  try {
                     IvfFleetApi.botFire(v, bot, tx, ty, tz, 0, false);
                     log("IVF R96 wheeled gunner: first round at tick {} (ammo {} of {})", first[0], system.snapshot().ammo(), full);
                     h.assertTrue(first[0] >= 0, "rounds leave once the mount is laid on the point");
                     h.assertTrue(first[0] >= 4, "no round leaves while the mount still swings towards a point 90 degrees away: the first at tick " + first[0]);
                     clean.run();
                     h.succeed();
                  } catch (Error | RuntimeException var14x) {
                     clean.run();
                     throw var14x;
                  }
               });
            } catch (Error | RuntimeException var17) {
               clean.run();
               throw var17;
            }
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 400,
      batch = "ivf-r95-state"
   )
   public static void wheelsAndDriveLostAreReported(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 12);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(h, () -> {
         AABB sweep = new AABB(p.getX() - 12, p.getY() - 2, p.getZ() - 12, p.getX() + 12, p.getY() + 8, p.getZ() + 30);

         for (Entity old : level.getEntities((Entity)null, sweep, e -> IvfFleetApi.isIvfVehicle(e) || e instanceof Mob)) {
            old.discard();
         }

         Entity w = IvfFleetApi.spawn(level, "humvee:m1167", null, null, p.getX() + 0.5, p.getY(), p.getZ() + 4, 0.0F, null);
         Entity t = IvfFleetApi.spawn(level, "bmp2:bmp2", null, null, p.getX() + 8.5, p.getY(), p.getZ() + 4, 0.0F, null);

         try {
            h.assertTrue(w != null && t != null, "both spawn");
            h.assertTrue(IvfFleetApi.wheelsLost(w) == 0 && !IvfFleetApi.driveLost(w), "a new Humvee has all its wheels and its engine");
            h.assertTrue(IvfFleetApi.wheelsLost(t) == 0 && !IvfFleetApi.driveLost(t), "a new BMP-2 has its tracks and its engine");
            HumveeEntity hv = (HumveeEntity)w;
            hv.damagePart(HumveeDamage.Part.LEFT_FRONT, 100000.0, level.damageSources().generic());
            h.assertTrue(IvfFleetApi.wheelsLost(w) == 1, "a wheel torn off counts: " + IvfFleetApi.wheelsLost(w));
            hv.damageState().absorb(HumveeDamage.Part.RIGHT_REAR, 500.0);
            h.assertTrue(IvfFleetApi.wheelsLost(w) == 2, "a burst tyre counts too: " + IvfFleetApi.wheelsLost(w));
            hv.damagePart(HumveeDamage.Part.ENGINE, 100000.0, level.damageSources().generic());
            h.assertTrue(IvfFleetApi.driveLost(w), "a dead engine");
            Bmp2Entity tr = (Bmp2Entity)t;
            tr.damageModule(TrackedBallistics.Module.LEFT_TRACK, 1.0E9, level.damageSources().generic());
            h.assertTrue(IvfFleetApi.wheelsLost(t) == 1, "a track lost: " + IvfFleetApi.wheelsLost(t));
            tr.damageModule(TrackedBallistics.Module.ENGINE, 1.0E9, level.damageSources().generic());
            h.assertTrue(IvfFleetApi.driveLost(t), "a dead engine of the tracked vehicle");
            h.assertTrue(IvfFleetApi.wheelsLost(null) == 0 && !IvfFleetApi.driveLost(null), "null is nothing");
         } finally {
            if (w != null) {
               w.discard();
            }

            if (t != null) {
               t.discard();
            }

            VehicleTestTerrain.release();
         }

         h.succeed();
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1200,
      batch = "ivf-r95-wreck"
   )
   public static void aDestroyedVehicleKillsItsRider(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 12);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            AABB sweep = new AABB(p.getX() - 12, p.getY() - 2, p.getZ() - 12, p.getX() + 12, p.getY() + 8, p.getZ() + 30);

            for (Entity old : level.getEntities((Entity)null, sweep, e -> IvfFleetApi.isIvfVehicle(e) || e instanceof Mob)) {
               old.discard();
            }

            List<String> models = new ArrayList<>(List.of("humvee:m1167", "bmp2:bmp2", "bradley:m2a3", "t72:t72a", "abrams:m1a2"));

            for (String id : IvfFleetApi.modelIds()) {
               if (id.startsWith("m939:") || id.startsWith("toyota:") || id.startsWith("btr80:") || id.startsWith("tigr:")) {
                  models.add(id);
                  if (models.size() > 9) {
                     break;
                  }
               }
            }

            List<String> alive = new ArrayList<>();
            int[] index = new int[]{0};
            Runnable[] next = new Runnable[1];
            next[0] = () -> {
               if (index[0] >= models.size()) {
                  VehicleTestTerrain.release();
                  log("IVF R95 wreck: riders that survived the wreck of their vehicle: {}", alive);
                  if (!alive.isEmpty()) {
                     h.fail("a rider survived the destruction of: " + alive);
                  } else {
                     h.succeed();
                  }
               } else {
                  String model = models.get((int)(index[0]++));
                  Entity v = IvfFleetApi.spawn(level, model, null, null, p.getX() + 0.5, p.getY(), p.getZ() + 4, 0.0F, null);
                  if (v == null) {
                     log("IVF R95 wreck: {} does not spawn", model);
                     h.runAfterDelay(1L, () -> next[0].run());
                  } else {
                     Mob bot = husk(h, p.getX() + 0.5, p.getY(), p.getZ() + 4, 25.0);
                     boolean seated = IvfFleetApi.seatBot(v, bot, IvfFleetApi.seatRoles(model).size() > 1 ? 1 : 0) || IvfFleetApi.seatBot(v, bot, 0);
                     boolean[] wasSeated = new boolean[]{seated};
                     IvfFleetApi.setFuel(v, 1.0);

                     try {
                        if (v instanceof HumveeEntity hv) {
                           hv.applyWeaponDamage(hv.hullHealth() + 10.0F, level.damageSources().generic());
                        } else if (v instanceof Bmp2Entity b) {
                           b.applyHullDamage(b.hullHealth() + 10.0F, level.damageSources().generic());
                        }
                     } catch (RuntimeException var14) {
                        log("IVF R95 wreck: {} destroy failed {}", model, var14.toString());
                     }

                     poll(
                        h,
                        40,
                        t -> !bot.isAlive(),
                        () -> {
                           log(
                              "IVF R95 wreck: {} seated {} destroyed {} wreck {} -> rider alive {} hp {} vehicle removed {}",
                              model,
                              wasSeated[0],
                              IvfFleetApi.isDestroyed(v),
                              IvfFleetApi.isWreck(v),
                              bot.isAlive(),
                              bot.getHealth(),
                              v.isRemoved()
                           );
                           if (bot.isAlive()) {
                              alive.add(model);
                           }

                           bot.discard();
                           v.discard();
                           h.runAfterDelay(1L, () -> next[0].run());
                        }
                     );
                  }
               }
            };
            h.runAfterDelay(1L, () -> next[0].run());
         }
      );
   }

   private interface Poll {
      boolean done(int var1);
   }
}
