package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import ivf.forge.fire.GroundFires;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponItems;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.GradLaying;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeTurretAim;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.RocketFlight;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TosPackage;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class WeaponCheckGameTests {
   private static final String WHEELED_BATCH = "ivf-weapons-ab";
   private static final String TRACKED_BATCH = "ivf-weapons-ef";
   private static final double TARGET_X = 6.0;
   private static final double TARGET_Z = 24.0;
   private static final int RANGE_LENGTH = 40;
   private static final int WALL_Z = 34;
   private static final List<WeaponCheckGameTests.WheeledGun> WHEELED = List.of(
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.M1167_M2, HumveeWeaponSystem.Weapon.M2),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.M1167_DSHK, HumveeWeaponSystem.Weapon.DSHK),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.M1114_MK19, HumveeWeaponSystem.Weapon.MK19),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.M1167_CROWS, HumveeWeaponSystem.Weapon.M2),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.M1036_TOW, HumveeWeaponSystem.Weapon.TOW),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.MAXXPRO_M2, HumveeWeaponSystem.Weapon.M2),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.BRDM2, HumveeWeaponSystem.Weapon.KPVT),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.BRDM2, HumveeWeaponSystem.Weapon.PKT),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.BTR80UP, HumveeWeaponSystem.Weapon.KPVT),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.BTR80UP, HumveeWeaponSystem.Weapon.PKT),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.BTR80A, HumveeWeaponSystem.Weapon.A72_AP),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.BTR80A, HumveeWeaponSystem.Weapon.A72_HE),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.BTR80A, HumveeWeaponSystem.Weapon.PKT),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.VARTA_DSHK, HumveeWeaponSystem.Weapon.DSHK),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.SPRUTB, HumveeWeaponSystem.Weapon.SPRUT_AP),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.SPRUTB, HumveeWeaponSystem.Weapon.SPRUT_HEAT),
      new WeaponCheckGameTests.WheeledGun(HumveeVariant.SPRUTB, HumveeWeaponSystem.Weapon.SPRUT_HE)
   );
   private static final int MG_TICKS = 30;
   private static final List<WeaponCheckGameTests.TrackedLoad> TRACKED = new ArrayList<>();

   private WeaponCheckGameTests() {
   }

   private static void loop(GameTestHelper h, Runnable cleanup, BooleanSupplier step, Runnable then) {
      boolean done;
      try {
         done = step.getAsBoolean();
      } catch (Error | RuntimeException var7) {
         cleanup.run();
         throw var7;
      }

      if (done) {
         try {
            then.run();
         } catch (Error | RuntimeException var6) {
            cleanup.run();
            throw var6;
         }
      } else {
         h.runAfterDelay(1L, () -> loop(h, cleanup, step, then));
      }
   }

   private static void wall(ServerLevel level, BlockPos road) {
      for (int x = -16; x <= 16; x++) {
         for (int y = 0; y <= 6; y++) {
            level.setBlockAndUpdate(road.offset(x, y, 34), Blocks.STONE.defaultBlockState());
         }
      }
   }

   private static IronGolem golem(GameTestHelper h, BlockPos road) {
      for (int x = -3; x <= 3; x++) {
         for (int z = -3; z <= 3; z++) {
            BlockPos at = road.offset(6 + x, 0, 24 + z);
            h.getLevel().setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());

            for (int y = 0; y < 4; y++) {
               h.getLevel().setBlockAndUpdate(at.above(y), Blocks.AIR.defaultBlockState());
            }
         }
      }

      IronGolem golem = (IronGolem)EntityType.IRON_GOLEM.create(h.getLevel());
      h.assertTrue(golem != null, "The target golem");
      golem.setNoAi(true);
      golem.setPos(road.getX() + 0.5 + 6.0, road.getY(), road.getZ() + 0.5 + 24.0);
      h.getLevel().addFreshEntity(golem);
      return golem;
   }

   private static Vec3 centre(IronGolem golem) {
      AABB b = golem.getBoundingBox();
      return new Vec3((b.minX + b.maxX) / 2.0, (b.minY + b.maxY) / 2.0, (b.minZ + b.maxZ) / 2.0);
   }

   private static double miss(Vec3 from, Vec3 direction, Vec3 point) {
      Vec3 d = direction.normalized();
      Vec3 offset = point.subtract(from);
      return offset.subtract(d.multiply(offset.dot(d))).length();
   }

   private static Vec3 rocketLine(Vec3 from, Vec3 point) {
      RocketFlight flight = RocketFlight.TOS;
      double d = Math.hypot(point.x() - from.x(), point.z() - from.z());
      RocketFlight.Solution lay = flight.solve(d, point.y() - from.y(), flight.minElevation, new RocketFlight.Solution());
      return new Vec3(point.x(), from.y() + d * Math.tan(Math.toRadians(lay.elevation)), point.z());
   }

   static int expectedShots(int ticks, double delay) {
      double cooldown = 0.0;
      int shots = 0;

      for (int i = 0; i < ticks; i++) {
         if (cooldown <= 0.0) {
            shots++;
            cooldown += delay;
         }

         cooldown = Math.max(-0.999, cooldown - 1.0);
      }

      return shots;
   }

   private static void report(
      String name, List<MountedWeapons.Effect> launches, List<MountedWeapons.Effect> impacts, IronGolem golem, float health, int expected
   ) {
      double worst = 0.0;

      for (MountedWeapons.Effect l : launches) {
         worst = Math.max(worst, miss(l.muzzle(), l.direction(), centre(golem)));
      }

      AABB box = golem.getBoundingBox().inflate(0.8);
      long onTarget = impacts.stream().filter(e -> e.hit() != null && box.contains(e.hit().x(), e.hit().y(), e.hit().z())).count();
      System.out
         .println(
            String.format(
               Locale.ROOT,
               "IVF WEAPON CHECK %s: %d launches (rate gives %d), worst line miss at the target %.3f m, %d of %d impacts on the target, target %.0f -> %.0f hp",
               name,
               launches.size(),
               expected,
               worst,
               onTarget,
               impacts.size(),
               health,
               golem.isAlive() ? golem.getHealth() : 0.0F
            )
         );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 14000,
      batch = "ivf-weapons-ab"
   )
   public static void everyWheeledGunIsLaidOnItsPointFiresFromItsMuzzleAndHitsIt(GameTestHelper h) {
      BlockPos road = VehicleTestTerrain.track(h, 40, 0, false);
      ServerLevel level = h.getLevel();
      WeaponCheckGameTests.Seen seen = new WeaponCheckGameTests.Seen();
      BiConsumer<HumveeEntity, MountedWeapons.Effect> previous = MountedWeapons.effects;
      MountedWeapons.effects = (v, e) -> {
         previous.accept(v, e);
         seen.accept(v.getUUID(), e);
      };
      List<Entity> spawned = new ArrayList<>();
      Runnable cleanup = () -> {
         MountedWeapons.effects = previous;

         for (Entity e : spawned) {
            e.ejectPassengers();
            e.discard();
         }

         VehicleTestTerrain.release();
      };
      VehicleTestTerrain.whenReady(h, () -> {
         wall(level, road);
         wheeled(h, road, 0, seen, spawned, cleanup);
      });
   }

   private static void wheeled(GameTestHelper h, BlockPos road, int index, WeaponCheckGameTests.Seen seen, List<Entity> spawned, Runnable cleanup) {
      if (index >= WHEELED.size()) {
         gradSalvo(h, road, seen, spawned, cleanup, () -> wheeledRefusals(h, road, seen, spawned, cleanup));
      } else {
         WeaponCheckGameTests.WheeledGun gun = WHEELED.get(index);
         ServerLevel level = h.getLevel();
         String name = gun.variant() + " " + gun.weapon();
         HumveeEntity vehicle = HumveeEntity.spawn(
            level, road.getX() + 0.5, road.getY() + 0.6, road.getZ() + 0.5, 0.0F, gun.variant(), HumveeLivery.GREEN
         );
         h.assertTrue(vehicle != null, name + ": spawns on the range");
         spawned.add(vehicle);
         Player gunner = h.makeMockPlayer();
         h.assertTrue(vehicle.mount(gunner, gun.variant().gunnerSeat()) && vehicle.isGunner(gunner), name + ": the gunner takes the mount");
         IronGolem golem = golem(h, road);
         spawned.add(golem);
         float health = golem.getHealth();
         float hull = vehicle.hullHealth();
         HumveeWeaponSystem system = vehicle.weaponSystem();
         HumveeWeaponSystem.Spec spec = system.spec(gun.weapon());
         long[] seq = new long[]{1L};
         int[] ticks = new int[]{0};
         int[] still = new int[]{0};
         int[] var10000 = new int[]{0};
         int[] ammo = new int[]{-1};
         boolean single = gun.weapon() == HumveeWeaponSystem.Weapon.TOW;
         boolean oneRound = single || gun.weapon().sprut();
         loop(
            h,
            cleanup,
            () -> {
               ticks[0]++;
               Vec3 aim = centre(golem);
               vehicle.weaponControl(gunner, new WeaponNetwork.Controls(vehicle.getId(), (long)(seq[0]++), gun.weapon(), 0.0, 0.0F, false, false, aim));
               if (ticks[0] < 30) {
                  return false;
               } else {
                  BodyState root = VehicleWorld.get(level).root(vehicle);
                  HumveeWeaponSystem.Snapshot s = system.snapshot();
                  Vec3 muzzle = root.worldPoint(
                     single
                        ? system.sightPosition(vehicle.variant().weaponMount(), s.yaw(), s.elevation())
                        : HumveeWeaponSystem.muzzle(vehicle.variant().weaponMount(), spec, s.yaw(), s.elevation())
                  );
                  Vec3 bore = root.rotation().rotate(HumveeWeaponSystem.direction(s.yaw(), s.elevation()));
                  still[0] = miss(muzzle, bore, aim) < 0.12 ? still[0] + 1 : 0;
                  h.assertTrue(
                     ticks[0] < (gun.weapon().sprut() ? 260 : 200),
                     name
                        + ": the gun is laid on its point within 10 s (misses it by "
                        + miss(muzzle, bore, aim)
                        + " m, at "
                        + s.yaw()
                        + " / "
                        + s.elevation()
                        + ")"
                  );
                  return still[0] >= 3 && (!gun.weapon().sprut() || s.reloadTicks() == 0);
               }
            },
            () -> {
               ammo[0] = system.snapshot().ammo();
               seen.clear(vehicle.getUUID(), gun.weapon(), false);
               ticks[0] = 0;
               loop(
                  h,
                  cleanup,
                  () -> {
                     ticks[0]++;
                     boolean pull = oneRound ? ticks[0] <= 5 : ticks[0] <= 30;
                     vehicle.weaponControl(
                        gunner, new WeaponNetwork.Controls(vehicle.getId(), (long)(seq[0]++), gun.weapon(), 0.0, 0.0F, pull, false, centre(golem))
                     );
                     return ticks[0] > (oneRound ? 60 : 45);
                  },
                  () -> {
                     List<MountedWeapons.Effect> launches = List.copyOf(seen.launches);
                     int shots = launches.size();
                     HumveeWeaponSystem.Snapshot s = system.snapshot();
                     h.assertTrue(shots > 0, name + ": the gun fires");
                     if (oneRound) {
                        h.assertTrue(shots == 1, name + ": one round per pull: " + shots);
                     } else {
                        int expected = expectedShots(30, spec.fireDelay());
                        h.assertTrue(
                           Math.abs(shots - expected) <= 1,
                           name + ": " + shots + " shots in 30 ticks, the rate of fire gives " + expected + " (" + spec.fireDelay() + " ticks a shot)"
                        );
                     }

                     h.assertTrue(ammo[0] - s.ammo() == shots, name + ": the counter takes one round a shot: " + ammo[0] + " -> " + s.ammo() + " for " + shots);
                     BodyState root = VehicleWorld.get(level).root(vehicle);
                     Vec3 mount = root.worldPoint(vehicle.variant().weaponMount());
                     double reach = spec.muzzle().subtract(spec.pivot()).length() + spec.pivot().length() + 0.2;

                     for (MountedWeapons.Effect launch : launches) {
                        h.assertTrue(
                           launch.muzzle().subtract(mount).length() <= reach,
                           name
                              + ": the round leaves the gun's own muzzle ("
                              + launch.muzzle().subtract(mount).length()
                              + " m from the mount, the gun reaches "
                              + reach
                              + ")"
                        );
                        if (!single) {
                           h.assertTrue(
                              miss(launch.muzzle(), launch.direction(), centre(golem)) < 0.6,
                              name
                                 + ": the round leaves along the line to the point ("
                                 + miss(launch.muzzle(), launch.direction(), centre(golem))
                                 + " m off at the target)"
                           );
                        }
                     }

                     AABB box = golem.getBoundingBox().inflate(0.6);
                     boolean hitTarget = seen.impacts.stream().anyMatch(e -> e.hit() != null && box.contains(e.hit().x(), e.hit().y(), e.hit().z()));
                     h.assertTrue(
                        hitTarget || golem.getHealth() < health,
                        name + ": a round lands on the target (impacts " + seen.impacts.stream().map(e -> e.hit()).toList() + ")"
                     );
                     h.assertTrue(golem.getHealth() < health || !golem.isAlive(), name + ": the target is hurt (" + golem.getHealth() + " of " + health + ")");
                     h.assertTrue(
                        vehicle.hullHealth() == hull && vehicle.damageState().brokenMask() == 0,
                        name + ": the launching vehicle is untouched (" + vehicle.hullHealth() + " of " + hull + ")"
                     );
                     report(name, launches, seen.impacts, golem, health, oneRound ? 1 : expectedShots(30, spec.fireDelay()));
                     MountedWeapons.dropRounds(vehicle);
                     gunner.stopRiding();
                     vehicle.discard();
                     golem.discard();
                     spawned.remove(vehicle);
                     spawned.remove(golem);
                     wheeled(h, road, index + 1, seen, spawned, cleanup);
                  }
               );
            }
         );
      }
   }

   private static void gradSalvo(GameTestHelper h, BlockPos road, WeaponCheckGameTests.Seen seen, List<Entity> spawned, Runnable cleanup, Runnable next) {
      ServerLevel level = h.getLevel();
      wall(level, road);

      for (int x = -16; x <= 16; x++) {
         for (int y = 0; y <= 6; y++) {
            level.setBlockAndUpdate(road.offset(x, y, 35), Blocks.BEDROCK.defaultBlockState());
         }
      }

      HumveeEntity vehicle = HumveeEntity.spawn(
         level, road.getX() + 0.5, road.getY() + 0.6, road.getZ() + 0.5, 70.0F, HumveeVariant.BM21, HumveeLivery.GREEN
      );
      h.assertTrue(vehicle != null, "BM-21: spawns on the range");
      spawned.add(vehicle);
      Player gunner = fake(h, "ivf-w-grad");
      h.assertTrue(vehicle.mount(gunner, HumveeVariant.BM21.gunnerSeat()) && vehicle.isGunner(gunner), "BM-21: the commander takes the launcher");
      HumveeWeaponSystem system = vehicle.weaponSystem();
      float hull = vehicle.hullHealth();
      GradLaying fire = new GradLaying();
      Vec3 point = new Vec3(road.getX() + 0.5 - 4.0, road.getY() + 2.5, road.getZ() + 34);
      Vec3[] aim = new Vec3[]{point};
      long[] seq = new long[]{1L};
      long[] last = new long[]{0L};
      long[] worst = new long[]{0L};
      long[] total = new long[]{0L};
      int[] ticks = new int[]{0};
      int[] still = new int[]{0};
      int[] timed = new int[]{0};
      int[] first = new int[]{-1};
      int[] latest = new int[]{-1};
      int[] empty = new int[]{-1};
      int[] launched = new int[]{0};
      BiConsumer<Boolean, Boolean> hands = (pull, reload) -> vehicle.weaponControl(
         gunner, new WeaponNetwork.Controls(vehicle.getId(), (long)(seq[0]++), HumveeWeaponSystem.Weapon.GRAD, 0.0, 0.0F, pull, reload, aim[0])
      );
      BooleanSupplier lay = () -> {
         ticks[0]++;
         hands.accept(false, false);
         if (ticks[0] < 30) {
            return false;
         } else {
            BodyState root = VehicleWorld.get(level).root(vehicle);
            fire.solve(root.worldPoint(vehicle.variant().weaponMount()), root.rotation(), aim[0]);
            HumveeWeaponSystem.Snapshot s = system.snapshot();
            double off = Math.hypot(HumveeTurretAim.wrap(s.yaw() - fire.yaw), s.elevation() - fire.elevation);
            still[0] = off < 0.4 ? still[0] + 1 : 0;
            h.assertTrue(
               ticks[0] < 700,
               "BM-21: the package is laid on the point within 35 s ("
                  + off
                  + " degrees off, at "
                  + s.yaw()
                  + " / "
                  + s.elevation()
                  + ", wanted "
                  + fire.yaw
                  + " / "
                  + fire.elevation
                  + ")"
            );
            return still[0] >= 10;
         }
      };
      loop(
         h,
         cleanup,
         lay,
         () -> {
            h.assertTrue(
               system.snapshot().ammo() == 40 && system.snapshot().reserve() == 0,
               "BM-21: comes with a full package and no spare rockets: " + system.snapshot()
            );
            seen.clear(vehicle.getUUID(), HumveeWeaponSystem.Weapon.GRAD, false);
            ticks[0] = 0;
            loop(
               h,
               cleanup,
               () -> {
                  ticks[0]++;
                  hands.accept(ticks[0] <= 3, false);
                  return ticks[0] > 60;
               },
               () -> {
                  h.assertTrue(
                     seen.launches.size() == 1 && system.snapshot().ammo() == 39 && seen.impacts.stream().anyMatch(e -> e.hit() != null),
                     "BM-21: one pull is one rocket: " + seen.launches.size() + ", bursts " + seen.impacts.size()
                  );
                  seen.clear(vehicle.getUUID(), HumveeWeaponSystem.Weapon.GRAD, false);
                  ticks[0] = 0;
                  last[0] = System.nanoTime();
                  loop(
                     h,
                     cleanup,
                     () -> {
                        ticks[0]++;
                        long now = System.nanoTime();
                        if (ticks[0] > 1) {
                           long dt = now - last[0];
                           worst[0] = Math.max(worst[0], dt);
                           total[0] += dt;
                           timed[0]++;
                        }

                        last[0] = now;
                        if (seen.launches.size() > launched[0]) {
                           launched[0] = seen.launches.size();
                           if (first[0] < 0) {
                              first[0] = ticks[0];
                           }

                           latest[0] = ticks[0];
                        }

                        hands.accept(system.snapshot().ammo() > 0, false);
                        if (system.snapshot().ammo() == 0 && empty[0] < 0) {
                           empty[0] = ticks[0];
                        }

                        h.assertTrue(ticks[0] < 600, "BM-21: the salvo is over within 30 s (" + system.snapshot().ammo() + " left)");
                        return empty[0] > 0 && ticks[0] > empty[0] + 30;
                     },
                     () -> {
                        List<MountedWeapons.Effect> launches = List.copyOf(seen.launches);
                        List<MountedWeapons.Effect> impacts = seen.impacts.stream().filter(e -> e.hit() != null).toList();
                        double mean = total[0] / 1000000.0 / Math.max(1, timed[0]);
                        double peak = worst[0] / 1000000.0;
                        System.out
                           .println(
                              String.format(
                                 Locale.ROOT,
                                 "IVF WEAPON CHECK BM-21 salvo: %d launches in %d ticks, %d impacts, server tick mean %.2f ms, worst %.2f ms over %d ticks",
                                 launches.size(),
                                 latest[0] - first[0],
                                 impacts.size(),
                                 mean,
                                 peak,
                                 timed[0]
                              )
                           );
                        h.assertTrue(
                           launches.size() == 39 && impacts.size() >= 39, "BM-21: the 39 rockets leave and burst: " + launches.size() + " / " + impacts.size()
                        );
                        h.assertTrue(
                           Math.abs(latest[0] - first[0] - 380) <= 2, "BM-21: one rocket every 10 ticks: " + (latest[0] - first[0]) + " ticks for 38 gaps"
                        );
                        HashSet<Long> tubes = new HashSet<>();

                        for (MountedWeapons.Effect l : launches) {
                           tubes.add(Math.round(l.muzzle().x() * 20.0) * 100000L + Math.round(l.muzzle().y() * 20.0));
                        }

                        h.assertTrue(tubes.size() >= 36, "BM-21: every rocket from its own tube: " + tubes.size() + " places");
                        double sx = 0.0;
                        double sy = 0.0;

                        for (MountedWeapons.Effect e : impacts) {
                           double dx = e.hit().x() - point.x();
                           double dy = e.hit().y() - point.y();
                           sx += dx;
                           sy += dy;
                           h.assertTrue(Math.abs(dx) <= 3.0 && Math.abs(dy) <= 2.0, "BM-21: a rocket bursts " + dx + " / " + dy + " m off the point");
                        }

                        h.assertTrue(
                           Math.hypot(sx / impacts.size(), sy / impacts.size()) < 0.8,
                           "BM-21: the salvo's centre is on the point: " + sx / impacts.size() + " / " + sy / impacts.size()
                        );
                        int broken = 0;

                        for (int x = -16; x <= 16; x++) {
                           for (int y = 0; y <= 6; y++) {
                              BlockPos at = road.offset(x, y, 34);
                              if (level.getBlockState(at).isAir()) {
                                 broken++;
                                 double far = Math.hypot(at.getX() + 0.5 - point.x(), at.getY() + 0.5 - point.y());
                                 h.assertTrue(far < 8.0, "BM-21: the backstop is broken " + far + " m from the point");
                              }
                           }
                        }

                        System.out.println("IVF WEAPON CHECK BM-21 salvo: " + broken + " of 231 backstop blocks broken");
                        h.assertTrue(
                           peak < 1000.0 && mean < 50.0, "BM-21: the salvo does not hold the server up: mean " + mean + " ms, worst " + peak + " ms a tick"
                        );
                        h.assertTrue(
                           vehicle.hullHealth() == hull && vehicle.damageState().brokenMask() == 0,
                           "BM-21: the truck is untouched by its own salvo (" + vehicle.hullHealth() + " of " + hull + ")"
                        );
                        gunner.getInventory().add(new ItemStack((ItemLike)WeaponItems.GRAD_ROCKET.get(), 2));
                        ticks[0] = 0;
                        loop(
                           h,
                           cleanup,
                           () -> {
                              ticks[0]++;
                              hands.accept(false, ticks[0] == 1);
                              HumveeWeaponSystem.Snapshot s = system.snapshot();
                              if (ticks[0] == 30) {
                                 h.assertTrue(
                                    s.ammo() == 0 && s.reloadTicks() > 0 && gunner.getInventory().countItem((Item)WeaponItems.GRAD_ROCKET.get()) == 0,
                                    "BM-21: the first rocket goes in: " + s
                                 );
                              }

                              if (ticks[0] == 60) {
                                 h.assertTrue(s.ammo() == 1 && s.reloadTicks() > 0, "BM-21: one in, the second going in: " + s);
                              }

                              return ticks[0] >= 100;
                           },
                           () -> {
                              h.assertTrue(
                                 system.snapshot().ammo() == 2 && system.snapshot().reloadTicks() == 0,
                                 "BM-21: two in, nobody has another: " + system.snapshot()
                              );
                              system.restore(
                                 new HumveeWeaponSystem.Saved(
                                    HumveeWeaponSystem.Weapon.GRAD,
                                    Map.of(HumveeWeaponSystem.Weapon.GRAD, new HumveeWeaponSystem.Magazine(10, 0, 0, 0.0, 0.0F, false)),
                                    system.snapshot().yaw(),
                                    system.snapshot().elevation(),
                                    50L
                                 )
                              );
                              aim[0] = new Vec3(road.getX() + 0.5 - 150.0, road.getY() + 1, road.getZ() + 1190);
                              ticks[0] = 0;
                              still[0] = 0;
                              loop(
                                 h,
                                 cleanup,
                                 lay,
                                 () -> {
                                    double elevation = system.snapshot().elevation();
                                    int chunks = level.getChunkSource().getLoadedChunksCount();
                                    seen.clear(vehicle.getUUID(), HumveeWeaponSystem.Weapon.GRAD, false);
                                    ticks[0] = 0;
                                    worst[0] = 0L;
                                    total[0] = 0L;
                                    timed[0] = 0;
                                    last[0] = System.nanoTime();
                                    loop(
                                       h,
                                       cleanup,
                                       () -> {
                                          ticks[0]++;
                                          long now = System.nanoTime();
                                          if (ticks[0] > 1) {
                                             long dt = now - last[0];
                                             worst[0] = Math.max(worst[0], dt);
                                             total[0] += dt;
                                             timed[0]++;
                                          }

                                          last[0] = now;
                                          hands.accept(system.snapshot().ammo() > 0, false);
                                          return ticks[0] >= 700;
                                       },
                                       () -> {
                                          int after = level.getChunkSource().getLoadedChunksCount();
                                          System.out
                                             .println(
                                                String.format(
                                                   Locale.ROOT,
                                                   "IVF WEAPON CHECK BM-21 far: %d launches at %.1f degrees, chunks %d -> %d, tick mean %.2f ms, worst %.2f ms",
                                                   seen.launches.size(),
                                                   elevation,
                                                   chunks,
                                                   after,
                                                   total[0] / 1000000.0 / timed[0],
                                                   worst[0] / 1000000.0
                                                )
                                             );
                                          h.assertTrue(
                                             seen.launches.size() == 10 && elevation > 15.0,
                                             "BM-21: ten rockets leave for the far place: " + seen.launches.size() + " at " + elevation
                                          );
                                          h.assertTrue(after - chunks < 20, "BM-21: the rockets load no chunks on their way: " + chunks + " -> " + after);
                                          h.assertTrue(
                                             worst[0] / 1000000.0 < 500.0, "BM-21: the far flight does not hold the server up: " + worst[0] / 1000000.0 + " ms"
                                          );
                                          MountedWeapons.dropRounds(vehicle);
                                          gunner.stopRiding();
                                          vehicle.discard();
                                          spawned.remove(vehicle);
                                          wall(level, road);
                                          next.run();
                                       }
                                    );
                                 }
                              );
                           }
                        );
                     }
                  );
               }
            );
         }
      );
   }

   private static void wheeledRefusals(GameTestHelper h, BlockPos road, WeaponCheckGameTests.Seen seen, List<Entity> spawned, Runnable cleanup) {
      ServerLevel level = h.getLevel();
      HumveeEntity vehicle = HumveeEntity.spawn(
         level, road.getX() + 0.5, road.getY() + 0.6, road.getZ() + 0.5, 0.0F, HumveeVariant.M1114_M2, HumveeLivery.GREEN
      );
      spawned.add(vehicle);
      Player gunner = h.makeMockPlayer();
      Player passenger = h.makeMockPlayer();
      h.assertTrue(vehicle.mount(gunner, vehicle.variant().gunnerSeat()) && vehicle.mount(passenger, 1), "M1114: gunner and a passenger");
      HumveeWeaponSystem system = vehicle.weaponSystem();
      long[] seq = new long[]{1L};
      int[] ticks = new int[]{0};
      seen.clear(vehicle.getUUID(), HumveeWeaponSystem.Weapon.M2, true);
      loop(
         h,
         cleanup,
         () -> {
            ticks[0]++;
            Vec3 aim = new Vec3(road.getX() + 0.5, road.getY() + 1, road.getZ() + 34);
            vehicle.weaponControl(
               passenger, new WeaponNetwork.Controls(vehicle.getId(), (long)(seq[0]++), HumveeWeaponSystem.Weapon.M2, 0.0, 0.0F, true, false, aim)
            );
            if (ticks[0] == 20) {
               h.assertTrue(seen.launches.isEmpty(), "M1114: a passenger's trigger does not fire the gun");
            }

            if (ticks[0] == 21) {
               system.restore(
                  new HumveeWeaponSystem.Saved(
                     HumveeWeaponSystem.Weapon.M2,
                     Map.of(HumveeWeaponSystem.Weapon.M2, new HumveeWeaponSystem.Magazine(0, 0, 0, 0.0, 0.0F, false)),
                     0.0F,
                     0.0F,
                     0L
                  )
               );
            }

            if (ticks[0] > 21 && ticks[0] <= 41) {
               vehicle.weaponControl(
                  gunner, new WeaponNetwork.Controls(vehicle.getId(), (long)(seq[0]++), HumveeWeaponSystem.Weapon.M2, 0.0, 0.0F, true, false, aim)
               );
            }

            if (ticks[0] == 41) {
               h.assertTrue(
                  seen.launches.isEmpty() && system.snapshot().reloadTicks() == 0,
                  "M1114: an empty gun with nothing in reserve does not fire nor start a reload"
               );
            }

            if (ticks[0] == 42) {
               system.restore(
                  new HumveeWeaponSystem.Saved(
                     HumveeWeaponSystem.Weapon.M2,
                     Map.of(HumveeWeaponSystem.Weapon.M2, new HumveeWeaponSystem.Magazine(100, 0, 0, 0.0, 0.0F, false)),
                     0.0F,
                     0.0F,
                     0L
                  )
               );
               vehicle.damagePart(HumveeDamage.Part.GUN, HumveeDamage.Part.GUN.failureJoules + 1.0, level.damageSources().generic());
            }

            if (ticks[0] > 42 && ticks[0] <= 62) {
               vehicle.weaponControl(
                  gunner, new WeaponNetwork.Controls(vehicle.getId(), (long)(seq[0]++), HumveeWeaponSystem.Weapon.M2, 0.0, 0.0F, true, false, aim)
               );
            }

            if (ticks[0] == 62) {
               h.assertTrue(seen.launches.isEmpty() && system.snapshot().ammo() == 100, "M1114: a broken gun does not fire");
            }

            return ticks[0] >= 62;
         },
         () -> {
            gunner.stopRiding();
            passenger.stopRiding();
            vehicle.discard();
            spawned.remove(vehicle);
            cleanup.run();
            h.succeed();
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 36000,
      batch = "ivf-weapons-ef"
   )
   public static void everyTrackedLoadIsLaidOnItsPointFiresFromItsMuzzleAndHitsIt(GameTestHelper h) {
      BlockPos road = VehicleTestTerrain.track(h, 40, 0, false);
      ServerLevel level = h.getLevel();
      WeaponCheckGameTests.Seen seen = new WeaponCheckGameTests.Seen();
      BiConsumer<Bmp2Entity, MountedWeapons.Effect> previous = MountedWeapons.trackedEffects;
      MountedWeapons.trackedEffects = (v, e) -> {
         previous.accept(v, e);
         seen.accept(v.getUUID(), e);
      };
      List<Entity> spawned = new ArrayList<>();
      Runnable cleanup = () -> {
         MountedWeapons.trackedEffects = previous;

         for (Entity e : spawned) {
            e.ejectPassengers();
            e.discard();
         }

         VehicleTestTerrain.release();
      };
      VehicleTestTerrain.whenReady(h, () -> {
         wall(level, road);
         tracked(h, road, 0, null, seen, spawned, cleanup);
      });
   }

   private static Player fake(GameTestHelper h, String name) {
      return FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
   }

   private static void tracked(
      GameTestHelper h, BlockPos road, int index, Bmp2Entity current, WeaponCheckGameTests.Seen seen, List<Entity> spawned, Runnable cleanup
   ) {
      ServerLevel level = h.getLevel();
      if (index >= TRACKED.size()) {
         trackedRefusals(h, road, current, seen, spawned, cleanup);
      } else {
         WeaponCheckGameTests.TrackedLoad load = TRACKED.get(index);
         TrackedSpec spec = load.spec();
         Bmp2Weapons.Ammo ammo = load.ammo();
         String name = spec.modelId() + " " + ammo + (load.roof() >= 0 ? " (roof)" : "");
         Bmp2Entity vehicle;
         if (current != null && current.spec() == spec) {
            vehicle = current;
         } else {
            if (current != null) {
               MountedWeapons.dropRounds(current);
               current.ejectPassengers();
               current.discard();
               spawned.remove(current);
            }

            vehicle = Bmp2Entity.spawn(level, road.getX() + 0.5, road.getY(), road.getZ() + 0.5, 0.0F, spec);
            h.assertTrue(vehicle != null, spec.modelId() + ": spawns on the range");
            spawned.add(vehicle);
         }

         int seatIndex = load.roof() >= 0 ? spec.roofGuns().get(load.roof()).seat() : vehicle.gunnerSeat();
         Player crew = vehicle.getPassengers()
            .stream()
            .filter(p -> vehicle.seat(p) == seatIndex && p instanceof Player)
            .map(Player.class::cast)
            .findFirst()
            .orElse(null);
         if (crew == null) {
            crew = fake(h, "ivf-w-" + index);
            h.assertTrue(vehicle.mount(crew, seatIndex), name + ": the crew member takes his seat");
         }

         Player operator = crew;
         boolean roof = load.roof() >= 0;
         boolean remote = roof && spec.roofGuns().get(load.roof()).remote();
         if (roof && !remote && !vehicle.crew().open(spec.seat(seatIndex).hatch())) {
            vehicle.toggleSeatHatch(operator);
         }

         IronGolem golem = golem(h, road);
         spawned.add(golem);
         float health = golem.getHealth();
         long[] seq = new long[]{1L};
         int[] ticks = new int[]{0};
         int[] still = new int[]{0};
         int[] rounds = new int[]{0};
         boolean smoke = ammo == Bmp2Weapons.Ammo.SMOKE;
         boolean missile = ammo.group == Bmp2Weapons.Group.MISSILE;
         boolean single = ammo.single() || ammo.fireDelay >= 20.0;
         boolean rocket = ammo.group == Bmp2Weapons.Group.ROCKET;
         BiFunction<Boolean, Vec3, TrackedNetwork.Controls> controls = (pull, aim) -> new TrackedNetwork.Controls(
            vehicle.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 0.0F, pull, roof ? -1 : ammo.ordinal(), false, aim
         );
         loop(
            h,
            cleanup,
            () -> {
               ticks[0]++;
               Vec3 aim = centre(golem);
               vehicle.control(operator, controls.apply(false, aim));
               if (ticks[0] < 40) {
                  return false;
               } else {
                  boolean ready = roof
                     ? vehicle.weapons().ready(ammo) && (remote || vehicle.crew().lift(seatIndex, 1.0) > 0.8)
                     : vehicle.weapons().ready() && vehicle.weapons().selected() == ammo;
                  if (ammo == Bmp2Weapons.Ammo.TOW) {
                     ready &= vehicle.launcherRaised();
                  }

                  double off = 0.0;
                  if (!roof && !smoke) {
                     PhysicsWorld world = vehicle.assembly().owner().physics();
                     BodyState barrel = world.state(vehicle.rig().barrel());
                     TrackedSpec.Turret t = spec.turret();
                     Vec3 muzzle = vehicle.turretMuzzle(ammo)
                        ? world.state(vehicle.rig().turret()).worldPoint(vehicle.boreMuzzle(ammo))
                        : barrel.worldPoint(vehicle.layMuzzle(ammo).subtract(t.pivot()));
                     off = miss(muzzle, barrel.rotation().rotate(Vec3.Z), rocket ? rocketLine(muzzle, aim) : aim);
                  }

                  still[0] = off < 0.15 ? still[0] + 1 : 0;
                  h.assertTrue(ticks[0] < 600, name + ": laid and ready within 30 s (the bore misses the point by " + off + " m; ready " + ready + ")");
                  return ready && (roof || smoke || still[0] >= 10);
               }
            },
            () -> {
               rounds[0] = vehicle.weapons().rounds(ammo);
               seen.clear(vehicle.getUUID(), null, true);
               ticks[0] = 0;
               int hold = single ? 4 : 30;
               loop(
                  h,
                  cleanup,
                  () -> {
                     ticks[0]++;
                     vehicle.control(operator, controls.apply(ticks[0] <= hold, centre(golem)));
                     return ticks[0] > hold + (missile ? 70 : 25);
                  },
                  () -> {
                     List<MountedWeapons.Effect> launches = List.copyOf(seen.launches);
                     int fired = rounds[0] - vehicle.weapons().rounds(ammo);
                     h.assertTrue(fired > 0, name + ": it fires");
                     if (smoke) {
                        h.assertTrue(
                           vehicle.weapons().rounds(ammo) == 0 && launches.size() >= 4,
                           name + ": one salvo empties the launchers (" + launches.size() + " grenades)"
                        );
                     } else {
                        h.assertTrue(launches.size() == fired, name + ": one launch effect per round: " + launches.size() + " for " + fired);
                        if (single) {
                           h.assertTrue(fired == 1, name + ": one round per pull of the trigger: " + fired);
                        } else {
                           int expected = expectedShots(30, ammo.fireDelay);
                           h.assertTrue(Math.abs(fired - expected) <= 1, name + ": " + fired + " rounds in 30 ticks, the rate of fire gives " + expected);
                        }

                        PhysicsWorld world = vehicle.assembly().owner().physics();
                        BodyState turret = world.state(vehicle.rig().turret());
                        TrackedSpec.Turret t = spec.turret();

                        for (MountedWeapons.Effect launch : launches) {
                           Vec3 expectedFrom = roof
                              ? turret.worldPoint(spec.roofGuns().get(load.roof()).pivot())
                              : (
                                 vehicle.turretMuzzle(ammo)
                                    ? turret.worldPoint(vehicle.boreMuzzle(ammo))
                                    : world.state(vehicle.rig().gun()).worldPoint(vehicle.boreMuzzle(ammo).subtract(t.pivot()))
                              );
                           double reach = roof
                              ? spec.roofGuns().get(load.roof()).muzzle().subtract(spec.roofGuns().get(load.roof()).pivot()).length() + 0.3
                              : (missile ? 0.3 : 1.0);
                           if (rocket) {
                              expectedFrom = world.state(vehicle.rig().gun()).worldPoint(TosPackage.muzzle(0).subtract(t.pivot()));
                              reach = 1.6;
                           }

                           h.assertTrue(
                              launch.muzzle().subtract(expectedFrom).length() <= reach,
                              name + ": the round leaves its own muzzle (" + launch.muzzle().subtract(expectedFrom).length() + " m from where it should)"
                           );
                           Vec3 at = rocket ? rocketLine(launch.muzzle(), centre(golem)) : centre(golem);
                           if (!missile) {
                              h.assertTrue(
                                 miss(launch.muzzle(), launch.direction(), at) < (rocket ? 1.6 : 0.6),
                                 name + ": along the line to the point (" + miss(launch.muzzle(), launch.direction(), at) + " m off at the target)"
                              );
                           }
                        }

                        AABB box = golem.getBoundingBox().inflate(0.8);
                        boolean hitTarget = seen.impacts.stream().anyMatch(e -> e.hit() != null && box.contains(e.hit().x(), e.hit().y(), e.hit().z()));
                        h.assertTrue(
                           hitTarget || golem.getHealth() < health || !golem.isAlive(),
                           name
                              + ": a round lands on the target (impacts "
                              + seen.impacts.stream().map(e -> e.hit()).toList()
                              + ", launched "
                              + launches.stream().map(e -> e.muzzle() + " along " + e.direction()).toList()
                              + ", target "
                              + centre(golem)
                              + ")"
                        );
                        h.assertTrue(golem.getHealth() < health || !golem.isAlive(), name + ": the target is hurt (" + golem.getHealth() + " of " + health + ")");
                     }

                     h.assertTrue(vehicle.hullHealth() == vehicle.maxHull() && vehicle.damageMask() == 0, name + ": the launching vehicle is untouched");
                     report(name, launches, seen.impacts, golem, health, !smoke && !single ? expectedShots(30, ammo.fireDelay) : 1);
                     MountedWeapons.dropRounds(vehicle);
                     golem.discard();
                     spawned.remove(golem);
                     if (rocket) {
                        tosSalvo(h, road, vehicle, operator, seen, cleanup, () -> tracked(h, road, index + 1, vehicle, seen, spawned, cleanup));
                     } else {
                        tracked(h, road, index + 1, vehicle, seen, spawned, cleanup);
                     }
                  }
               );
            }
         );
      }
   }

   private static void tosSalvo(
      GameTestHelper h, BlockPos road, Bmp2Entity vehicle, Player gunner, WeaponCheckGameTests.Seen seen, Runnable cleanup, Runnable next
   ) {
      ServerLevel level = h.getLevel();
      Bmp2Weapons.Ammo ammo = Bmp2Weapons.Ammo.TOS_220;
      Bmp2Weapons w = vehicle.weapons();

      for (int x = -16; x <= 16; x++) {
         for (int y = 0; y <= 6; y++) {
            level.setBlockAndUpdate(road.offset(x, y, 35), Blocks.BEDROCK.defaultBlockState());
         }
      }

      HashSet<BlockPos> holes = new HashSet<>();

      for (int x = -16; x <= 16; x++) {
         for (int y = 0; y <= 6; y++) {
            if (level.getBlockState(road.offset(x, y, 34)).isAir()) {
               holes.add(road.offset(x, y, 34));
            }
         }
      }

      Vec3 point = new Vec3(road.getX() + 0.5 - 4.0, road.getY() + 2.5, road.getZ() + 34);
      w.fill(ammo);
      seen.clear(vehicle.getUUID(), null, true);
      long[] seq = new long[]{1L};
      long[] last = new long[]{0L};
      long[] worst = new long[]{0L};
      long[] total = new long[]{0L};
      int[] ticks = new int[]{0};
      int[] still = new int[]{0};
      int[] timed = new int[]{0};
      int[] first = new int[]{-1};
      int[] latest = new int[]{-1};
      int[] empty = new int[]{-1};
      int[] launched = new int[]{0};
      BiFunction<Boolean, Boolean, TrackedNetwork.Controls> controls = (pull, reload) -> new TrackedNetwork.Controls(
         vehicle.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 0.0F, pull, ammo.ordinal(), reload, point
      );
      loop(
         h,
         cleanup,
         () -> {
            ticks[0]++;
            vehicle.control(gunner, controls.apply(false, false));
            if (ticks[0] < 20) {
               return false;
            } else {
               PhysicsWorld world = vehicle.assembly().owner().physics();
               BodyState barrel = world.state(vehicle.rig().barrel());
               Vec3 centre = barrel.worldPoint(vehicle.layMuzzle(ammo).subtract(vehicle.spec().turret().pivot()));
               double off = miss(centre, barrel.rotation().rotate(Vec3.Z), rocketLine(centre, point));
               still[0] = off < 0.15 ? still[0] + 1 : 0;
               h.assertTrue(ticks[0] < 600, "TOS-1A: the fire control lays the package on the point within 30 s (the tube's line misses it by " + off + " m)");
               return still[0] >= 10 && w.ready();
            }
         },
         () -> {
            ticks[0] = 0;
            last[0] = System.nanoTime();
            loop(
               h,
               cleanup,
               () -> {
                  ticks[0]++;
                  long now = System.nanoTime();
                  if (ticks[0] > 1) {
                     long dt = now - last[0];
                     worst[0] = Math.max(worst[0], dt);
                     total[0] += dt;
                     timed[0]++;
                  }

                  last[0] = now;
                  if (seen.launches.size() > launched[0]) {
                     launched[0] = seen.launches.size();
                     if (first[0] < 0) {
                        first[0] = ticks[0];
                     }

                     latest[0] = ticks[0];
                  }

                  vehicle.control(gunner, controls.apply(w.rounds(ammo) > 0, false));
                  if (w.rounds(ammo) == 0 && empty[0] < 0) {
                     empty[0] = ticks[0];
                  }

                  h.assertTrue(ticks[0] < 400, "TOS-1A: the salvo is over within 20 s (" + w.rounds(ammo) + " left)");
                  return empty[0] > 0 && ticks[0] > empty[0] + 20;
               },
               () -> {
                  List<MountedWeapons.Effect> launches = List.copyOf(seen.launches);
                  List<MountedWeapons.Effect> impacts = seen.impacts.stream().filter(e -> e.hit() != null).toList();
                  double mean = total[0] / 1000000.0 / Math.max(1, timed[0]);
                  double peak = worst[0] / 1000000.0;
                  System.out
                     .println(
                        String.format(
                           Locale.ROOT,
                           "IVF WEAPON CHECK TOS-1A salvo: %d launches in %d ticks, %d impacts, server tick mean %.2f ms, worst %.2f ms over %d ticks",
                           launches.size(),
                           latest[0] - first[0],
                           impacts.size(),
                           mean,
                           peak,
                           timed[0]
                        )
                     );
                  h.assertTrue(launches.size() == 24 && w.rounds(ammo) == 0, "TOS-1A: the 24 rockets leave: " + launches.size());
                  HashSet<Long> tubes = new HashSet<>();

                  for (MountedWeapons.Effect l : launches) {
                     tubes.add(Math.round(l.muzzle().x() * 10.0) * 100000L + Math.round(l.muzzle().y() * 10.0));
                  }

                  h.assertTrue(tubes.size() >= 20, "TOS-1A: every rocket from its own tube: " + tubes.size() + " places");
                  h.assertTrue(
                     Math.abs(latest[0] - first[0] - 230) <= 2, "TOS-1A: one rocket every 10 ticks (23 gaps, 11.5 s): " + (latest[0] - first[0]) + " ticks"
                  );
                  h.assertTrue(impacts.size() >= 24, "TOS-1A: every rocket bursts: " + impacts.size());
                  double range = launches.get(0).muzzle().subtract(point).length();
                  double spread = range * Math.tan(Math.toRadians(0.375)) + 0.15;
                  double sx = 0.0;
                  double sy = 0.0;

                  for (MountedWeapons.Effect e : impacts) {
                     double dx = e.hit().x() - point.x();
                     double dy = e.hit().y() - point.y();
                     sx += dx;
                     sy += dy;
                     h.assertTrue(
                        Math.abs(dx) <= spread + 1.12 && Math.abs(dy) <= spread + 0.36,
                        "TOS-1A: a rocket bursts "
                           + Math.abs(dx)
                           + " / "
                           + Math.abs(dy)
                           + " m off the point (the spread at "
                           + range
                           + " m allows "
                           + spread
                           + " and the package)"
                     );
                  }

                  h.assertTrue(
                     Math.hypot(sx / impacts.size(), sy / impacts.size()) < 0.5,
                     "TOS-1A: the salvo's centre is on the point: " + sx / impacts.size() + " / " + sy / impacts.size()
                  );
                  int broken = 0;

                  for (int x = -16; x <= 16; x++) {
                     for (int yx = 0; yx <= 6; yx++) {
                        BlockPos at = road.offset(x, yx, 34);
                        boolean gone = level.getBlockState(at).isAir() && !holes.contains(at);
                        if (gone) {
                           broken++;
                        }

                        double far = Math.hypot(at.getX() + 0.5 - point.x(), at.getY() + 0.5 - point.y());
                        h.assertTrue(!gone || far < 9.0, "TOS-1A: the backstop is broken " + far + " m from the point");
                        h.assertTrue(level.getBlockState(road.offset(x, yx, 35)).is(Blocks.BEDROCK), "TOS-1A: no rocket goes through");
                     }
                  }

                  System.out
                     .println("IVF WEAPON CHECK TOS-1A salvo: " + broken + " of 231 backstop blocks broken by the salvo (" + holes.size() + " before it)");
                  h.assertTrue(peak < 1000.0 && mean < 50.0, "TOS-1A: the salvo does not hold the server up: mean " + mean + " ms, worst " + peak + " ms a tick");
                  List<GroundFires.Burning> burning = GroundFires.burning(level);
                  long now = level.getGameTime();
                  h.assertTrue(
                     burning.stream().anyMatch(p -> Math.hypot(p.x() - point.x(), p.z() - point.z()) < 6.0)
                        && burning.stream().allMatch(p -> p.until() > now && p.until() <= now + 600L),
                     "TOS-1A: the ground burns round the point for 30 s: " + burning + " at " + now + ", the point " + point
                  );
                  int fireBlocks = 0;

                  for (int x = -14; x <= 14; x++) {
                     for (int yx = -1; yx <= 8; yx++) {
                        for (int z = -14; z <= 2; z++) {
                           if (level.getBlockState(BlockPos.containing(point.x() + x, point.y() + yx - 2.5, point.z() + z)).is(BlockTags.FIRE)) {
                              fireBlocks++;
                           }
                        }
                     }
                  }

                  h.assertTrue(fireBlocks == 0, "TOS-1A: no fire block round the bursts: " + fireBlocks);
                  System.out.println("IVF WEAPON CHECK TOS-1A burning ground: " + burning.size() + " places, " + fireBlocks + " fire blocks");
                  Pig pig = (Pig)EntityType.PIG.create(level);
                  pig.setNoAi(true);
                  pig.moveTo(point.x(), road.getY(), point.z() - 2.5, 0.0F, 0.0F);
                  level.addFreshEntity(pig);
                  MountedWeapons.dropRounds(vehicle);
                  Player commander = fake(h, "ivf-w-tos-commander");
                  int commanderSeat = vehicle.spec().seatRoles().indexOf(TrackedSpec.SeatRole.COMMANDER);
                  h.assertTrue(vehicle.mount(commander, commanderSeat), "TOS-1A: the commander takes his seat");
                  Item item = WeaponItems.forBmp2(ammo);
                  gunner.getInventory().add(new ItemStack(item, 2));
                  commander.getInventory().add(new ItemStack(item, 1));
                  ticks[0] = 0;
                  loop(h, cleanup, () -> {
                     ticks[0]++;
                     vehicle.control(gunner, controls.apply(false, ticks[0] == 1));
                     int rounds = w.rounds(ammo);
                     int mine = gunner.getInventory().countItem(item);
                     int his = commander.getInventory().countItem(item);
                     String state = rounds + " in the package, gunner " + mine + ", commander " + his + ", loading " + w.reloadTicks(ammo);
                     if (ticks[0] == 40) {
                        h.assertTrue(
                           rounds == 0 && mine == 1 && his == 1 && w.reloadTicks(ammo) > 0, "TOS-1A: the first rocket goes in from the gunner: " + state
                        );
                     }

                     if (ticks[0] == 40) {
                        h.assertTrue(pig.isOnFire(), "TOS-1A: a pig on the burning ground catches fire: " + pig.position() + " fire " + pig.getRemainingFireTicks());
                     }

                     if (ticks[0] == 120) {
                        h.assertTrue(rounds == 1 && mine == 0 && his == 1 && w.reloadTicks(ammo) > 0, "TOS-1A: one in, the gunner's second going in: " + state);
                     }

                     if (ticks[0] == 200) {
                        h.assertTrue(rounds == 2 && mine == 0 && his == 0 && w.reloadTicks(ammo) > 0, "TOS-1A: two in, the commander's going in: " + state);
                     }

                     if (ticks[0] == 300) {
                        h.assertTrue(rounds == 3 && w.reloadTicks(ammo) == 0, "TOS-1A: three in, nobody has another: " + state);
                     }

                     return ticks[0] >= 300;
                  }, () -> {
                     commander.stopRiding();
                     pig.discard();
                     GroundFires.clear(level);
                     next.run();
                  });
               }
            );
         }
      );
   }

   private static void trackedRefusals(
      GameTestHelper h, BlockPos road, Bmp2Entity current, WeaponCheckGameTests.Seen seen, List<Entity> spawned, Runnable cleanup
   ) {
      if (current != null) {
         MountedWeapons.dropRounds(current);
         current.ejectPassengers();
         current.discard();
         spawned.remove(current);
      }

      ServerLevel level = h.getLevel();
      Bmp2Entity vehicle = Bmp2Entity.spawn(level, road.getX() + 0.5, road.getY(), road.getZ() + 0.5, 0.0F, TrackedSpec.BMP2);
      spawned.add(vehicle);
      Player gunner = fake(h, "ivf-w-refuse");
      Player passenger = fake(h, "ivf-w-troop");
      h.assertTrue(vehicle.mount(gunner, vehicle.gunnerSeat()) && vehicle.mount(passenger, 4), "BMP-2: gunner and a trooper");
      long[] seq = new long[]{1L};
      int[] ticks = new int[]{0};
      Vec3 aim = new Vec3(road.getX() + 0.5, road.getY() + 1, road.getZ() + 34);
      seen.clear(vehicle.getUUID(), null, true);
      int belt = vehicle.weapons().rounds(Bmp2Weapons.Ammo.AP);
      loop(
         h,
         cleanup,
         () -> {
            ticks[0]++;
            vehicle.control(
               passenger,
               new TrackedNetwork.Controls(
                  vehicle.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 0.0F, true, Bmp2Weapons.Ammo.AP.ordinal(), false, aim
               )
            );
            if (ticks[0] == 30) {
               h.assertTrue(
                  seen.launches.isEmpty() && vehicle.weapons().rounds(Bmp2Weapons.Ammo.AP) == belt, "BMP-2: a trooper's trigger does not fire the cannon"
               );
            }

            if (ticks[0] == 31) {
               vehicle.damageModule(TrackedBallistics.Module.GUN, 1.0E12);
            }

            if (ticks[0] > 31 && ticks[0] <= 50) {
               vehicle.control(
                  gunner,
                  new TrackedNetwork.Controls(
                     vehicle.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 0.0F, true, Bmp2Weapons.Ammo.AP.ordinal(), false, aim
                  )
               );
            }

            if (ticks[0] == 50) {
               h.assertTrue(seen.launches.isEmpty(), "BMP-2: with its gun broken the cannon does not fire (damage " + vehicle.damageMask() + ")");
            }

            return ticks[0] >= 50;
         },
         () -> {
            gunner.stopRiding();
            passenger.stopRiding();
            MountedWeapons.dropRounds(vehicle);
            vehicle.discard();
            spawned.remove(vehicle);
            cleanup.run();
            h.succeed();
         }
      );
   }

   static {
      for (TrackedSpec spec : List.of(
         TrackedSpec.BMP2,
         TrackedSpec.T72A,
         TrackedSpec.M2A3,
         TrackedSpec.M1A2,
         TrackedSpec.LEOPARD2A6,
         TrackedSpec.T64BM2,
         TrackedSpec.BMD4M,
         TrackedSpec.BMP2M,
         TrackedSpec.TOS1A,
         TrackedSpec.CV9035,
         TrackedSpec.LECLERC
      )) {
         Bmp2Weapons weapons = new Bmp2Weapons(spec);

         for (Bmp2Weapons.Ammo ammo : weapons.carried()) {
            TRACKED.add(new WeaponCheckGameTests.TrackedLoad(spec, ammo, -1));
         }

         for (int k = 0; k < spec.roofGuns().size(); k++) {
            TRACKED.add(new WeaponCheckGameTests.TrackedLoad(spec, weapons.roof().get(k), k));
         }
      }
   }

   private static final class Seen {
      UUID vehicle;
      HumveeWeaponSystem.Weapon weapon;
      boolean any;
      final List<MountedWeapons.Effect> launches = new ArrayList<>();
      final List<MountedWeapons.Effect> impacts = new ArrayList<>();

      void accept(UUID id, MountedWeapons.Effect e) {
         if (id.equals(this.vehicle)) {
            if (e.impact()) {
               this.impacts.add(e);
            } else if (!e.flight() && (this.any || e.weapon() == this.weapon.ordinal()) && e.detachedPart() < 0) {
               this.launches.add(e);
            }
         }
      }

      void clear(UUID id, HumveeWeaponSystem.Weapon w, boolean anyWeapon) {
         this.vehicle = id;
         this.weapon = w;
         this.any = anyWeapon;
         this.launches.clear();
         this.impacts.clear();
      }
   }

   private record TrackedLoad(TrackedSpec spec, Bmp2Weapons.Ammo ammo, int roof) {
   }

   private record WheeledGun(HumveeVariant variant, HumveeWeaponSystem.Weapon weapon) {
   }
}
