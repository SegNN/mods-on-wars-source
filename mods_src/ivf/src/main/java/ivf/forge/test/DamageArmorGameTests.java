package ivf.forge.test;

import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.ModuleHits;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.VehicleMode;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleSettingsService;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheeledVehicle;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class DamageArmorGameTests {
   public static final List<DamageArmorGameTests.Target> TARGETS = List.of(
      new DamageArmorGameTests.Target("M1167", HumveeVariant.M1167),
      new DamageArmorGameTests.Target("M1114", HumveeVariant.M1114),
      new DamageArmorGameTests.Target("M939", HumveeVariant.M939),
      new DamageArmorGameTests.Target("TOYOTA", HumveeVariant.TOYOTA),
      new DamageArmorGameTests.Target("TIGR", HumveeVariant.TIGR_M),
      new DamageArmorGameTests.Target("MAXXPRO", HumveeVariant.MAXXPRO_M2),
      new DamageArmorGameTests.Target("PITBIKE", HumveeVariant.PITBIKE),
      new DamageArmorGameTests.Target("BMP2", null)
   );
   private static final int SPACING = 13;

   private DamageArmorGameTests() {
   }

   private static int altitude(GameTestHelper h) {
      return h.getLevel().getMaxBuildHeight() - 48;
   }

   private static void load(GameTestHelper h, double x, double z) {
      h.getLevel().getChunk((int)Math.floor(x) >> 4, (int)Math.floor(z) >> 4);
   }

   private static Vec3[] aim(DamageArmorGameTests.Target target, DamageArmorGameTests.Zone zone) {
      Vec3 fromFront = new Vec3(0.0, 0.0, -1.0);
      Vec3 fromLeft = new Vec3(-1.0, 0.0, 0.0);
      Vec3 fromRear = new Vec3(0.0, 0.0, 1.0);
      Vec3 fromAbove = new Vec3(0.0, -1.0, 0.0);
      if (target.bmp()) {
         return switch (zone) {
            case FRONT -> new Vec3[]{new Vec3(0.0, 1.3, 2.5), fromFront};
            case SIDE -> new Vec3[]{new Vec3(0.0, 1.4, -1.3), fromLeft};
            case WINDOW -> null;
            case REAR -> new Vec3[]{new Vec3(0.6, 1.5, -2.5), fromRear};
            case ROOF -> new Vec3[]{new Vec3(0.6, 1.5, -1.6), fromAbove};
            case WHEEL -> new Vec3[]{new Vec3(1.3, 0.45, 0.0), fromLeft};
            case ENGINE -> new Vec3[]{new Vec3(-0.28, 1.34, 2.88), fromLeft};
            case TURRET -> new Vec3[]{new Vec3(0.0, 2.3, 0.5), fromFront};
         };
      } else {
         HumveeVariant v = target.variant();
         Vec3 engine = HumveeInspectionLayout.modules(v)
            .stream()
            .filter(m -> m.part() == HumveeDamage.Part.ENGINE)
            .map(HumveeInspectionLayout.Module::center)
            .findFirst()
            .orElse(new Vec3(0.0, 1.0, 1.5));
         double s = 1.26909846;

         double[] side = switch (v) {
            case M939 -> new double[]{1.6 * s, 2.2 * s, 1.3 * s};
            case TOYOTA -> new double[]{1.1, 1.85, 0.8};
            case TIGR_M, TIGR_M1 -> new double[]{1.4, 2.1, 0.0};
            case MAXXPRO, MAXXPRO_M2, MAXXPRO_DSHK, MAXXPRO_MK19 -> new double[]{1.5, 2.25, 0.0};
            case PITBIKE -> new double[]{0.6, -1.0, 0.0};
            default -> new double[]{1.1, 1.7, 0.3};
         };

         return switch (zone) {
            case FRONT -> new Vec3[]{new Vec3(0.0, engine.y(), engine.z()), fromFront};
            case SIDE -> new Vec3[]{new Vec3(0.0, side[0], side[2]), fromLeft};
            case WINDOW -> side[1] < 0.0 ? null : new Vec3[]{new Vec3(0.0, side[1], side[2]), fromLeft};
            case REAR -> new Vec3[]{new Vec3(0.0, side[0], side[2]), fromRear};
            case ROOF -> new Vec3[]{new Vec3(0.0, side[0], side[2]), fromAbove};
            case WHEEL -> null;
            case ENGINE -> new Vec3[]{engine, fromLeft};
            case TURRET -> null;
         };
      }
   }

   private static Map<String, Double> wear(Entity vehicle) {
      LinkedHashMap<String, Double> map = new LinkedHashMap<>();
      if (vehicle instanceof HumveeEntity h) {
         for (HumveeDamage.Part p : HumveeDamage.Part.values()) {
            map.put(p.name(), h.damageState().absorbed(p) + h.damageState().bullets(p));
         }
      } else if (vehicle instanceof Bmp2Entity b) {
         for (TrackedBallistics.Module m : TrackedBallistics.Module.values()) {
            map.put(m.name(), b.moduleDamage(m));
         }
      }

      return map;
   }

   private static Set<String> broken(Entity vehicle) {
      HashSet<String> set = new HashSet<>();
      if (vehicle instanceof HumveeEntity h) {
         for (HumveeDamage.Part p : HumveeDamage.Part.values()) {
            if (h.damageState().broken(p)) {
               set.add(p.name());
            }
         }
      } else if (vehicle instanceof Bmp2Entity b) {
         for (TrackedBallistics.Module m : TrackedBallistics.Module.values()) {
            if ((b.damageMask() & TrackedBallistics.bit(m)) != 0) {
               set.add(m.name());
            }
         }
      }

      return set;
   }

   private static double hull(Entity vehicle) {
      return vehicle instanceof HumveeEntity h ? h.hullHealth() : (vehicle instanceof Bmp2Entity b ? b.hullHealth() : 0.0);
   }

   static void sweep(
      GameTestHelper h, DamageArmorGameTests.Gun gun, List<DamageArmorGameTests.Target> targets, Consumer<List<DamageArmorGameTests.Result>> done
   ) {
      int y = altitude(h);
      BlockPos base = h.absolutePos(BlockPos.ZERO);
      ServerLevel level = h.getLevel();
      Player shooter = h.makeMockPlayer();
      MinecraftServer server = level.getServer();
      VehicleMode mode = VehicleSettingsService.mode(server);
      VehicleSettingsService.apply(server, VehicleMode.REALISTIC, "game test");
      double lx = base.getX() - 30;
      double lz = base.getZ() + 40;
      HashSet<Long> forced = new HashSet<>();

      for (int k = 0; k <= DamageArmorGameTests.Zone.values().length + 1; k++) {
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               forced.add(ChunkPos.asLong((base.getX() + k * 13 >> 4) + dx, (base.getZ() + k * 13 >> 4) + dz));
            }
         }
      }

      forced.add(ChunkPos.asLong((int)lx >> 4, (int)lz >> 4));

      for (long c : forced) {
         level.setChunkForced(ChunkPos.getX(c), ChunkPos.getZ(c), true);
      }

      load(h, lx, lz);
      AABB area = new AABB(
         lx - 10.0,
         level.getMinBuildHeight(),
         base.getZ() - 20,
         base.getX() + (DamageArmorGameTests.Zone.values().length + 2) * 13 + 20,
         level.getMaxBuildHeight(),
         lz + 10.0
      );

      for (Entity stale : level.getEntitiesOfClass(Entity.class, area, e -> e instanceof HumveeEntity || e instanceof Bmp2Entity)) {
         stale.discard();
      }

      Entity launcher;
      if (gun.tracked()) {
         Bmp2Entity b = Bmp2Entity.spawn(level, lx, y + 20, lz, 0.0F);
         h.assertTrue(b != null, "BMP-2 launcher");
         b.assembly().owner().physics().freeze(b.assembly().bodies());
         launcher = b;
      } else {
         HumveeEntity l = HumveeEntity.spawn(level, lx, y + 20, lz, 0.0F, HumveeVariant.M1036_TOW, HumveeLivery.SAND);
         VehicleWorld.get(level).physics().freeze(l.rig().physicalBodies());
         launcher = l;
      }

      VehicleWorld world = VehicleWorld.get(level);
      ArrayList<DamageArmorGameTests.Result> results = new ArrayList<>();
      ArrayDeque<DamageArmorGameTests.Target> queue = new ArrayDeque<>(targets);
      Consumer<MountedWeapons.VehicleHit> previous = MountedWeapons.vehicleHits;
      IdentityHashMap<Entity, List<MountedWeapons.VehicleHit>> hits = new IdentityHashMap<>();
      DoubleSupplier rolls = ModuleHits.rolls;
      ModuleHits.rolls = () -> 1.0;
      MountedWeapons.vehicleHits = hit -> {
         previous.accept(hit);
         List<MountedWeapons.VehicleHit> list = hits.get(hit.vehicle());
         if (list != null) {
            list.add(hit);
         }
      };
      Runnable[] next = new Runnable[1];
      next[0] = () -> {
         if (!queue.isEmpty()) {
            DamageArmorGameTests.Target target = queue.poll();
            LinkedHashMap<DamageArmorGameTests.Zone, Entity> copies = new LinkedHashMap<>();
            HashMap<Entity, Map<String, Double>> before = new HashMap<>();
            HashMap<Entity, Double> hull0 = new HashMap<>();
            int k = 0;

            for (DamageArmorGameTests.Zone zone : DamageArmorGameTests.Zone.values()) {
               double x = base.getX() + ++k * 13 + 0.5;
               double z = base.getZ() + k * 13 + 0.5;
               load(h, x, z);
               Entity vehicle;
               if (target.bmp()) {
                  Bmp2Entity b = Bmp2Entity.spawn(level, x, y, z, 0.0F);
                  h.assertTrue(b != null, "BMP-2 target");
                  b.assembly().owner().physics().freeze(b.assembly().bodies());
                  vehicle = b;
               } else {
                  HumveeEntity e = HumveeEntity.spawn(level, x, y, z, 0.0F, target.variant(), target.variant().liveries().get(0));
                  h.assertTrue(e != null, "Target " + target.name() + " spawns clear at " + (int)x + "," + y + "," + (int)z);
                  world.physics().freeze(e.rig().physicalBodies());
                  vehicle = e;
               }

               copies.put(zone, vehicle);
               hits.put(vehicle, new ArrayList<>());
               before.put(vehicle, wear(vehicle));
               hull0.put(vehicle, hull(vehicle));
            }

            whenTicking(
               h,
               level,
               copies.values(),
               () -> {
                  for (Entity copy : copies.values()) {
                     if (copy instanceof HumveeEntity v) {
                        world.physics().freeze(v.rig().physicalBodies());
                     } else if (copy instanceof Bmp2Entity v) {
                        world.physics().freeze(v.assembly().bodies());
                     }
                  }

                  for (Entry<DamageArmorGameTests.Zone, Entity> entry : copies.entrySet()) {
                     Entity vehiclex = entry.getValue();
                     BodyState root = vehiclex instanceof Bmp2Entity b
                        ? b.assembly().owner().physics().state(b.rig().hull())
                        : world.root((HumveeEntity)vehiclex);
                     Vec3 direction;
                     Vec3 point;
                     if (entry.getKey() == DamageArmorGameTests.Zone.WHEEL && vehiclex instanceof HumveeEntity ex) {
                        WheeledVehicle.Wheel wheel = ex.rig().car().wheels().get(0);
                        point = world.physics().state(wheel.body()).position();
                        direction = point.subtract(root.position()).dot(root.rotation().rotate(Vec3.X)) > 0.0
                           ? root.rotation().rotate(new Vec3(-1.0, 0.0, 0.0))
                           : root.rotation().rotate(Vec3.X);
                     } else {
                        Vec3[] a = aim(target, entry.getKey());
                        if (a == null) {
                           continue;
                        }

                        point = root.worldPoint(a[0]);
                        direction = root.rotation().rotate(a[1]);
                     }

                     Vec3 start = point.subtract(direction.multiply(10.0));
                     Vec3 velocity = direction.multiply(gun.speed());
                     load(h, start.x(), start.z());
                     load(h, point.x(), point.z());
                     if (gun.tracked()) {
                        MountedWeapons.testTrackedRound((Bmp2Entity)launcher, shooter, gun.ammo(), start, velocity);
                     } else {
                        MountedWeapons.testRound((HumveeEntity)launcher, shooter, gun.weapon(), start, velocity);
                     }
                  }

                  h.runAfterDelay(
                     10L,
                     () -> {
                        for (Entry<DamageArmorGameTests.Zone, Entity> entryx : copies.entrySet()) {
                           Entity vehiclexx = entryx.getValue();
                           if (entryx.getKey() == DamageArmorGameTests.Zone.WHEEL || aim(target, entryx.getKey()) != null) {
                              Map<String, Double> after = wear(vehiclexx);
                              LinkedHashMap<String, Double> delta = new LinkedHashMap<>();
                              Map<String, Double> was = before.get(vehiclexx);

                              for (Entry<String, Double> exx : after.entrySet()) {
                                 delta.put(exx.getKey(), exx.getValue() - was.getOrDefault(exx.getKey(), 0.0));
                              }

                              results.add(
                                 new DamageArmorGameTests.Result(
                                    gun,
                                    target,
                                    entryx.getKey(),
                                    List.copyOf(hits.get(vehiclexx)),
                                    delta,
                                    broken(vehiclexx),
                                    hull0.get(vehiclexx) - hull(vehiclexx),
                                    vehiclexx.isRemoved()
                                 )
                              );
                           }

                           hits.remove(vehiclexx);
                           vehiclexx.discard();
                        }

                        next[0].run();
                     }
                  );
               }
            );
         } else {
            MountedWeapons.vehicleHits = previous;
            ModuleHits.rolls = rolls;
            MountedWeapons.dropRounds(launcher);
            launcher.discard();
            VehicleSettingsService.apply(server, mode, "game test");

            for (long c : forced) {
               level.setChunkForced(ChunkPos.getX(c), ChunkPos.getZ(c), false);
            }

            results.forEach(r -> System.out.println(r.line()));
            done.accept(results);
         }
      };
      next[0].run();
   }

   private static void whenTicking(GameTestHelper h, ServerLevel level, Collection<Entity> vehicles, Runnable then) {
      whenTicking(h, level, List.copyOf(vehicles), then, 0);
   }

   private static void whenTicking(GameTestHelper h, ServerLevel level, List<Entity> vehicles, Runnable then, int waited) {
      boolean ready = vehicles.stream().allMatch(v -> level.isPositionEntityTicking(v.blockPosition()) && v.tickCount > 1);
      if (!ready && waited < 80) {
         h.runAfterDelay(1L, () -> whenTicking(h, level, vehicles, then, waited + 1));
      } else {
         h.runAfterDelay(2L, then);
      }
   }

   static boolean sidePenetrates(DamageArmorGameTests.Gun gun, DamageArmorGameTests.Target target) {
      return switch (gun) {
         case DSHK, MK19, TOW, M2, AP -> true;
         case HE -> false;
         case PKT -> !target.bmp() && target.variant() != HumveeVariant.M1114 && target.variant() != HumveeVariant.MAXXPRO_M2;
      };
   }

   static boolean bmpFrontPenetrates(DamageArmorGameTests.Gun gun) {
      return gun == DamageArmorGameTests.Gun.AP || gun == DamageArmorGameTests.Gun.MK19 || gun == DamageArmorGameTests.Gun.TOW;
   }

   static MountedWeapons.VehicleHit plate(DamageArmorGameTests.Result r) {
      return r.hits().stream().filter(MountedWeapons.VehicleHit::envelope).findFirst().orElse(null);
   }

   static boolean kinetic(DamageArmorGameTests.Gun gun) {
      return gun == DamageArmorGameTests.Gun.M2
         || gun == DamageArmorGameTests.Gun.DSHK
         || gun == DamageArmorGameTests.Gun.PKT
         || gun == DamageArmorGameTests.Gun.AP;
   }

   static List<String> check(DamageArmorGameTests.Gun gun, List<DamageArmorGameTests.Result> results) {
      ArrayList<String> failures = new ArrayList<>();

      for (DamageArmorGameTests.Result r : results) {
         String cell = r.gun() + " " + r.target().name() + " " + r.zone() + ": ";
         MountedWeapons.VehicleHit first = r.first();
         MountedWeapons.VehicleHit plate = plate(r);
         if (first == null) {
            if (r.target().variant() != HumveeVariant.TOYOTA || r.zone() != DamageArmorGameTests.Zone.WINDOW) {
               failures.add(cell + "the round met nothing");
            }
         } else {
            boolean stopped = first.outcome() != ArmorBallistics.Outcome.PENETRATE;
            if (!r.registered() && (!kinetic(gun) || !stopped)) {
               failures.add(cell + "nothing registered: " + r.line());
            }

            boolean penetrated = plate != null && plate.outcome() == ArmorBallistics.Outcome.PENETRATE;
            if (r.zone() == DamageArmorGameTests.Zone.SIDE && plate != null && penetrated != sidePenetrates(gun, r.target())) {
               failures.add(cell + "side " + (penetrated ? "penetrated" : "stopped") + ": " + r.line());
            }

            if (r.zone() == DamageArmorGameTests.Zone.FRONT && r.target().bmp() && plate != null && penetrated != bmpFrontPenetrates(gun)) {
               failures.add(cell + "BMP-2 front " + (penetrated ? "penetrated" : "stopped") + ": " + r.line());
            }

            if (r.zone() == DamageArmorGameTests.Zone.FRONT
               && r.target().variant() == HumveeVariant.M1114
               && plate != null
               && penetrated != (gun != DamageArmorGameTests.Gun.PKT && gun != DamageArmorGameTests.Gun.HE)) {
               failures.add(cell + "M1114 front " + (penetrated ? "penetrated" : "stopped") + ": " + r.line());
            }

            if (penetrated) {
               if (gun == DamageArmorGameTests.Gun.TOW && !r.removed()) {
                  failures.add(cell + "a TOW inside did not destroy it: " + r.line());
               }

               if (kinetic(gun) && !(r.hull() > 0.0) && !r.removed()) {
                  failures.add(cell + "a round inside took nothing off the hull: " + r.line());
               }

               if ((gun == DamageArmorGameTests.Gun.M2 || gun == DamageArmorGameTests.Gun.DSHK)
                  && r.target().variant() == HumveeVariant.PITBIKE
                  && first == plate
                  && r.hull() < 100.0) {
                  failures.add(cell + "a 12.7 mm round through the pit bike took only " + r.hull() + ": " + r.line());
               }

               if (gun == DamageArmorGameTests.Gun.AP && first == plate && r.hull() < 80.0 && !r.removed()) {
                  failures.add(cell + "30 mm armour-piercing inside took only " + r.hull() + ": " + r.line());
               }

               if ((gun == DamageArmorGameTests.Gun.M2 || gun == DamageArmorGameTests.Gun.DSHK)
                  && r.target().variant() != HumveeVariant.PITBIKE
                  && (r.hull() > 60.0 || r.removed())) {
                  failures.add(cell + "one 12.7 mm round took " + r.hull() + ": " + r.line());
               }
            }

            if ((gun == DamageArmorGameTests.Gun.HE || gun == DamageArmorGameTests.Gun.MK19)
               && !r.target().bmp()
               && r.target().variant() != HumveeVariant.PITBIKE
               && (r.zone() == DamageArmorGameTests.Zone.WINDOW || r.zone() == DamageArmorGameTests.Zone.ROOF || r.zone() == DamageArmorGameTests.Zone.SIDE)) {
               long wheels = r.broken().stream().map(HumveeDamage.Part::valueOf).filter(HumveeDamage.Part::wheel).count();
               long modules = r.broken().stream().filter(p -> p.equals("ENGINE") || p.equals("FUEL") || p.equals("TRANSMISSION")).count();
               if (wheels > 1L) {
                  failures.add(cell + "one burst took " + wheels + " wheels off: " + r.line());
               }

               if (modules > 1L) {
                  failures.add(cell + "one burst broke " + modules + " of the engine, the tank and the gearbox: " + r.line());
               }
            }

            if (!kinetic(gun)
               && r.target().bmp()
               && r.zone() != DamageArmorGameTests.Zone.WHEEL
               && r.broken().contains("LEFT_TRACK")
               && r.broken().contains("RIGHT_TRACK")
               && !r.removed()) {
               failures.add(cell + "both tracks broken by a hit away from them: " + r.line());
            }
         }
      }

      for (DamageArmorGameTests.Target target : TARGETS) {
         if (results.stream().noneMatch(rx -> rx.target().equals(target) && rx.registered())) {
            failures.add(gun + " " + target.name() + ": no zone registers");
         }
      }

      return failures;
   }

   private static void survey(GameTestHelper h, DamageArmorGameTests.Gun gun) {
      sweep(h, gun, TARGETS, results -> {
         List<String> failures = check(gun, results);
         failures.forEach(f -> System.out.println("IVF-ARMOR-FAIL " + f));
         h.assertTrue(failures.isEmpty(), failures.size() + " cells off the table, first: " + (failures.isEmpty() ? "" : failures.get(0)));
         h.succeed();
      });
   }

   private static HumveeEntity frozen(GameTestHelper h, HumveeVariant variant) {
      return frozen(h, variant, 13, 0, 13);
   }

   private static HumveeEntity frozen(GameTestHelper h, HumveeVariant variant, int dx, int dy, int dz) {
      BlockPos base = h.absolutePos(BlockPos.ZERO);
      load(h, base.getX() + dx, base.getZ() + dz);
      HumveeEntity e = HumveeEntity.spawn(
         h.getLevel(), base.getX() + dx + 0.5, altitude(h) + dy, base.getZ() + dz + 0.5, 0.0F, variant, variant.liveries().get(0)
      );
      h.assertTrue(e != null, "Fixture " + variant);
      VehicleWorld.get(h.getLevel()).physics().freeze(e.rig().physicalBodies());
      return e;
   }

   private static Bmp2Entity frozenBmp(GameTestHelper h) {
      BlockPos base = h.absolutePos(BlockPos.ZERO);
      load(h, base.getX() + 13, base.getZ() + 13);
      Bmp2Entity b = Bmp2Entity.spawn(h.getLevel(), base.getX() + 13 + 0.5, altitude(h), base.getZ() + 13 + 0.5, 0.0F);
      h.assertTrue(b != null, "Fixture BMP-2");
      b.assembly().owner().physics().freeze(b.assembly().bodies());
      return b;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 120,
      batch = "ivf-armor-pitbike"
   )
   public static void threeM2RoundsThroughTheFrameWreckAPitBike(GameTestHelper h) {
      HumveeEntity bike = frozen(h, HumveeVariant.PITBIKE);
      HumveeEntity launcher = frozen(h, HumveeVariant.M1167_M2, -30, 20, 40);
      VehicleWorld world = VehicleWorld.get(h.getLevel());
      Player shooter = h.makeMockPlayer();
      ArrayList<Float> hulls = new ArrayList<>();
      Runnable[] shot = new Runnable[1];
      int[] fired = new int[]{0};
      shot[0] = () -> {
         hulls.add(bike.hullHealth());
         if (!bike.isRemoved() && fired[0] != 3) {
            BodyState root = world.root(bike);
            Vec3 point = root.worldPoint(new Vec3(0.0, 0.6, -0.25 + 0.1 * fired[0]));
            MountedWeapons.testRound(launcher, shooter, HumveeWeaponSystem.Weapon.M2, point.add(new Vec3(0.0, 8.0, 0.0)), new Vec3(0.0, -460.0, 0.0));
            fired[0]++;
            h.runAfterDelay(4L, () -> shot[0].run());
         } else {
            try {
               h.assertTrue(
                  hulls.get(1) < 400.0F && hulls.get(1) > 0.0F, "The first round through the frame costs the bike its reserve, not all of it: " + hulls
               );
               h.assertTrue(bike.isRemoved() && fired[0] <= 3, "Three rounds at most wreck it: " + hulls + " after " + fired[0]);
               h.succeed();
            } finally {
               bike.discard();
               launcher.discard();
            }
         }
      };
      h.runAfterDelay(2L, () -> shot[0].run());
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-armor-bmp2-hull"
   )
   public static void bmp2HullReserveIsSavedAndItsLossBurnsTheVehicleOut(GameTestHelper h) {
      Bmp2Entity b = frozenBmp(h);
      DamageSource source = h.getLevel().damageSources().generic();
      Bmp2Entity restored = null;

      try {
         b.applyHullDamage(100.0F, source);
         CompoundTag saved = b.saveWithoutId(new CompoundTag());
         restored = new Bmp2Entity((EntityType<? extends Bmp2Entity>)VehicleRegistry.BMP2.get(), h.getLevel());
         restored.load(saved);
         h.assertTrue(restored.hullHealth() == 300.0F, "The save keeps the hull reserve: " + restored.hullHealth());
         CompoundTag item = b.storedState();
         h.assertTrue(item.getFloat("IvfBmp2Hull") == 300.0F, "The packed item keeps it");
         Player rider = h.makeMockPlayer();
         net.minecraft.world.phys.Vec3 p = b.position();
         rider.setPos(p.x, p.y + 3.0, p.z);
         h.getLevel().addFreshEntity(rider);
         rider.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
         rider.setHealth(100.0F);
         h.assertTrue(b.mount(rider, 4), "A rifleman gets in");
         b.applyHullDamage(299.0F, source);
         h.assertTrue(!b.isRemoved() && b.hullHealth() == 1.0F, "One point left: it still stands");
         b.applyHullDamage(5.0F, source);
         h.assertTrue(
            b.isRemoved() && rider.getVehicle() == null && rider.getHealth() < 100.0F, "Burnt out: removed, the rifleman out and hurt (" + rider.getHealth() + ")"
         );
         rider.discard();
         h.succeed();
      } finally {
         b.discard();
         if (restored != null) {
            restored.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-armor-bmp2-tnt"
   )
   public static void tntBreaksTheTrackItLiesOnNotBothTracks(GameTestHelper h) {
      Bmp2Entity b = frozenBmp(h);

      try {
         BodyState hull = b.assembly().owner().physics().state(b.rig().hull());
         Vec3 beside = hull.worldPoint(new Vec3(0.0, 2.2, -1.5)).add(hull.rotation().rotate(new Vec3(3.2, 0.0, 0.0)));
         h.getLevel().explode(null, beside.x(), beside.y(), beside.z(), 4.0F, ExplosionInteraction.NONE);
         int mask = b.damageMask();
         boolean both = (mask & 3) == 3;
         h.assertTrue(!both, "A charge off the side and above the tracks breaks not both: mask " + mask);
         Vec3 onTrack = hull.worldPoint(new Vec3(1.35, 0.95, 0.0));
         h.getLevel().explode(null, onTrack.x(), onTrack.y(), onTrack.z(), 4.0F, ExplosionInteraction.NONE);
         h.assertTrue(
            (b.damageMask() & 1) != 0,
            "A charge on the left track breaks it: mask " + b.damageMask() + " left " + b.moduleDamage(TrackedBallistics.Module.LEFT_TRACK)
         );
         h.succeed();
      } finally {
         b.discard();
      }
   }

   static void burst(GameTestHelper h, HumveeVariant variant, Consumer<DamageArmorGameTests.Burst> done) {
      HumveeEntity target = frozen(h, variant);
      HumveeEntity launcher = frozen(h, HumveeVariant.M1167_M2, -30, 20, 40);
      VehicleWorld world = VehicleWorld.get(h.getLevel());
      Player shooter = h.makeMockPlayer();
      List<HumveeInspectionLayout.Module> modules = HumveeInspectionLayout.modules(variant);
      Vec3 engine = modules.stream()
         .filter(m -> m.part() == HumveeDamage.Part.ENGINE)
         .map(HumveeInspectionLayout.Module::center)
         .findFirst()
         .orElse(variant.enginePoint());
      Vec3 fuel = modules.stream().filter(m -> m.part() == HumveeDamage.Part.FUEL).map(HumveeInspectionLayout.Module::center).findFirst().orElse(null);
      Vec3 cab = variant.seats().get(0).add(new Vec3(0.0, 0.35, 0.0));
      Vec3 middle = variant.bodyMin().add(variant.bodyMax()).multiply(0.5);
      DoubleSupplier rolls = ModuleHits.rolls;
      ModuleHits.rolls = () -> 1.0;
      ArrayList<String> rounds = new ArrayList<>();
      int[] state = new int[]{0, 0, 0, 0, 0, 0};
      boolean[] fire = new boolean[]{false};
      double[] litres = new double[]{target.fuelTank().litres(), target.fuelTank().litres()};
      Runnable[] shot = new Runnable[1];
      Runnable finish = () -> {
         ModuleHits.rolls = rolls;
         MountedWeapons.dropRounds(launcher);
         DamageArmorGameTests.Burst result = new DamageArmorGameTests.Burst(
            variant, state[5], state[1], state[2], state[3], state[4], litres[1] < litres[0], fire[0], List.copyOf(rounds)
         );
         System.out.println(result.line());
         result.rounds().forEach(r -> System.out.println("IVF-BURST   " + r));
         target.discard();
         launcher.discard();
         done.accept(result);
      };
      shot[0] = () -> {
         HumveeDamage d = target.damageState();
         if (state[0] > 0) {
            if (state[2] == 0 && d.broken(HumveeDamage.Part.ENGINE)) {
               state[2] = state[1];
            }

            if (state[4] == 0 && d.broken(HumveeDamage.Part.FUEL)) {
               state[4] = state[3];
            }

            if ((target.fx() & 4) != 0) {
               fire[0] = true;
            }

            if (!target.isRemoved()) {
               litres[1] = target.fuelTank().litres();
            }

            rounds.add(
               String.format(
                  Locale.ROOT,
                  "round %d: hull %.0f, engine %.2f%s, tank %.2f%s %.0f l, broken %s",
                  state[0],
                  target.hullHealth(),
                  d.integrity(HumveeDamage.Part.ENGINE),
                  d.broken(HumveeDamage.Part.ENGINE) ? "!" : "",
                  d.integrity(HumveeDamage.Part.FUEL),
                  d.broken(HumveeDamage.Part.FUEL) ? "!" : "",
                  target.fuelTank().litres(),
                  broken(target)
               )
            );
         }

         if (target.isRemoved()) {
            state[5] = state[0];
            finish.run();
         } else if (state[0] >= 60) {
            finish.run();
         } else {
            DamageArmorGameTests.BurstZone zone = DamageArmorGameTests.BurstZone.values()[state[0] % DamageArmorGameTests.BurstZone.values().length];
            if (zone == DamageArmorGameTests.BurstZone.FUEL && fuel == null) {
               zone = DamageArmorGameTests.BurstZone.MIDDLE;
            }

            if (zone == DamageArmorGameTests.BurstZone.ENGINE) {
               state[1]++;
            }

            if (zone == DamageArmorGameTests.BurstZone.FUEL) {
               state[3]++;
            }

            BodyState root = world.root(target);

            Vec3 point = root.worldPoint(switch (zone) {
               case ENGINE -> engine;
               case CAB -> cab;
               case FUEL -> fuel;
               case MIDDLE -> middle;
            });
            Vec3 direction = root.rotation().rotate(new Vec3(-1.0, 0.0, 0.0));
            Vec3 start = point.subtract(direction.multiply(10.0));
            load(h, start.x(), start.z());
            MountedWeapons.testRound(launcher, shooter, HumveeWeaponSystem.Weapon.M2, start, direction.multiply(460.0));
            state[0]++;
            h.runAfterDelay(3L, () -> shot[0].run());
         }
      };
      whenTicking(h, h.getLevel(), List.of(target, launcher), () -> shot[0].run());
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-armor-burst-ural"
   )
   public static void anM2BurstNotTwoRoundsDestroysAUral(GameTestHelper h) {
      burst(
         h,
         HumveeVariant.URAL4320,
         b -> {
            h.assertTrue(b.destroyedAt() == 0 || b.destroyedAt() >= 8, "Eight 12.7 mm rounds at least: " + b.line());
            h.assertTrue(b.destroyedAt() > 0 && b.destroyedAt() <= 40, "A long burst destroys the truck: " + b.line());
            h.assertTrue(b.engineBrokenAt() == 3, "The third round in the engine breaks it: " + b.line() + " " + b.rounds());
            h.assertTrue(
               b.fuelHits() > 0 && b.fuelBrokenAt() != 1 && b.fuelLeaked() && !b.fire(),
               "The first round does not break the tank, a holed tank leaks and does not burn by itself: " + b.line() + " " + b.rounds()
            );
            h.succeed();
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-armor-ural-two-rounds"
   )
   public static void twoM2RoundsThroughTheTankAndTheEngineLeaveAUralStanding(GameTestHelper h) {
      HumveeVariant variant = HumveeVariant.URAL4320;
      HumveeEntity target = frozen(h, variant);
      HumveeEntity launcher = frozen(h, HumveeVariant.M1167_M2, -30, 20, 40);
      VehicleWorld world = VehicleWorld.get(h.getLevel());
      Player shooter = h.makeMockPlayer();
      List<HumveeInspectionLayout.Module> modules = HumveeInspectionLayout.modules(variant);
      DoubleSupplier rolls = ModuleHits.rolls;
      ModuleHits.rolls = () -> 1.0;
      double litres = target.fuelTank().litres();
      whenTicking(
         h,
         h.getLevel(),
         List.of(target, launcher),
         () -> {
            BodyState root = world.root(target);
            Vec3 direction = root.rotation().rotate(new Vec3(-1.0, 0.0, 0.0));

            for (HumveeDamage.Part part : List.of(HumveeDamage.Part.FUEL, HumveeDamage.Part.ENGINE)) {
               Vec3 point = root.worldPoint(modules.stream().filter(m -> m.part() == part).findFirst().orElseThrow().center());
               Vec3 start = point.subtract(direction.multiply(10.0));
               load(h, start.x(), start.z());
               MountedWeapons.testRound(launcher, shooter, HumveeWeaponSystem.Weapon.M2, start, direction.multiply(460.0));
            }

            h.runAfterDelay(
               120L,
               () -> {
                  try {
                     HumveeDamage d = target.damageState();
                     String state = "hull "
                        + target.hullHealth()
                        + ", engine "
                        + d.integrity(HumveeDamage.Part.ENGINE)
                        + ", tank "
                        + d.integrity(HumveeDamage.Part.FUEL)
                        + ", "
                        + target.fuelTank().litres()
                        + " of "
                        + litres
                        + " l, broken "
                        + broken(target);
                     System.out.println("IVF-BURST two rounds at the Ural: removed " + target.isRemoved() + ", " + state);
                     h.assertTrue(!target.isRemoved() && target.hullHealth() > 300.0F, "Two rounds leave the Ural standing: " + state);
                     h.assertTrue(!d.broken(HumveeDamage.Part.ENGINE) && d.integrity(HumveeDamage.Part.ENGINE) < 1.0, "The engine is hit, not broken: " + state);
                     h.assertTrue(
                        !d.broken(HumveeDamage.Part.FUEL)
                           && d.integrity(HumveeDamage.Part.FUEL) < 1.0
                           && target.fuelTank().litres() < litres
                           && (target.fx() & 4) == 0,
                        "The tank is holed and leaks, nothing burns: " + state
                     );
                     h.succeed();
                  } finally {
                     ModuleHits.rolls = rolls;
                     MountedWeapons.dropRounds(launcher);
                     target.discard();
                     launcher.discard();
                  }
               }
            );
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 500,
      batch = "ivf-armor-m2-wheel-track"
   )
   public static void m2RoundsFlattenATyreButDoNotTearTheWheelOrTheTrackAway(GameTestHelper h) {
      HumveeEntity ural = frozen(h, HumveeVariant.URAL4320);
      Bmp2Entity bmp = frozenBmp2(h, 39);
      HumveeEntity launcher = frozen(h, HumveeVariant.M1167_M2, -30, 20, 40);
      VehicleWorld world = VehicleWorld.get(h.getLevel());
      Player shooter = h.makeMockPlayer();
      WheeledVehicle.Wheel wheel = ural.rig()
         .car()
         .wheels()
         .stream()
         .filter(w -> w.definition().id().equals(HumveeDamage.Part.LEFT_FRONT.id))
         .findFirst()
         .orElseThrow();
      int[] fired = new int[]{0, 0};
      int[] at = new int[]{0, 0};
      boolean[] flat = new boolean[]{false};
      Runnable[] shot = new Runnable[1];
      shot[0] = () -> {
         if (at[0] == 0 && ural.damageState().broken(HumveeDamage.Part.LEFT_FRONT)) {
            at[0] = fired[0];
         }

         if (at[0] == 0 && ural.isRemoved()) {
            at[0] = -fired[0];
         }

         if (fired[0] == 1) {
            flat[0] = (ural.damageState().puncturedMask() & HumveeDamage.Part.LEFT_FRONT.bit()) != 0;
         }

         if (at[1] == 0 && (bmp.damageMask() & TrackedBallistics.bit(TrackedBallistics.Module.LEFT_TRACK)) != 0) {
            at[1] = fired[1];
         }

         if ((at[0] == 0 || at[1] == 0) && Math.max(fired[0], fired[1]) < 40) {
            if (at[0] == 0) {
               Vec3 hub = world.physics().state(wheel.body()).position();
               Vec3 direction = world.root(ural).rotation().rotate(new Vec3(-1.0, 0.0, 0.0));
               Vec3 start = hub.subtract(direction.multiply(10.0));
               load(h, start.x(), start.z());
               MountedWeapons.testRound(launcher, shooter, HumveeWeaponSystem.Weapon.M2, start, direction.multiply(460.0));
               fired[0]++;
            }

            if (at[1] == 0) {
               BodyState hull = bmp.assembly().owner().physics().state(bmp.rig().hull());
               Vec3 point = hull.worldPoint(new Vec3(1.3, 0.45, 0.0));
               Vec3 direction = hull.rotation().rotate(new Vec3(-1.0, 0.0, 0.0));
               Vec3 start = point.subtract(direction.multiply(10.0));
               load(h, start.x(), start.z());
               MountedWeapons.testRound(launcher, shooter, HumveeWeaponSystem.Weapon.M2, start, direction.multiply(460.0));
               fired[1]++;
            }

            h.runAfterDelay(3L, () -> shot[0].run());
         } else {
            try {
               System.out
                  .println(
                     "IVF-BURST wheel and track: the Ural's tyre flat after one round "
                        + flat[0]
                        + ", its wheel off at round "
                        + at[0]
                        + ", the BMP-2's track broken at round "
                        + at[1]
                        + " ("
                        + Math.round(bmp.moduleDamage(TrackedBallistics.Module.LEFT_TRACK))
                        + " J)"
                  );
               h.assertTrue(flat[0], "The first 12.7 mm round flattens the tyre");
               h.assertTrue(at[0] == 0 || Math.abs(at[0]) >= 6, "Six rounds at least take the wheel off: " + at[0]);
               h.assertTrue(at[1] == 0 || at[1] >= 15, "Fifteen rounds at least break the track: " + at[1]);
               h.succeed();
            } finally {
               MountedWeapons.dropRounds(launcher);
               ural.discard();
               bmp.discard();
               launcher.discard();
            }
         }
      };
      whenTicking(h, h.getLevel(), List.of(ural, bmp, launcher), () -> shot[0].run());
   }

   private static Bmp2Entity frozenBmp2(GameTestHelper h, int d) {
      BlockPos base = h.absolutePos(BlockPos.ZERO);
      load(h, base.getX() + d, base.getZ() + d);
      Bmp2Entity b = Bmp2Entity.spawn(h.getLevel(), base.getX() + d + 0.5, altitude(h), base.getZ() + d + 0.5, 0.0F);
      h.assertTrue(b != null, "Fixture BMP-2");
      b.assembly().owner().physics().freeze(b.assembly().bodies());
      return b;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 140,
      batch = "ivf-armor-blast-tank"
   )
   public static void aTankABlastTearsOpenBurnsByChance(GameTestHelper h) {
      HumveeEntity calm = frozen(h, HumveeVariant.M1167);
      HumveeEntity burning = frozen(h, HumveeVariant.M1167, 22, 0, 13);
      DamageSource source = h.getLevel().damageSources().generic();
      whenTicking(
         h,
         h.getLevel(),
         List.of(calm, burning),
         () -> {
            DoubleSupplier rolls = ModuleHits.rolls;

            try {
               for (HumveeEntity v : List.of(calm, burning)) {
                  ModuleHits.rolls = v == calm ? () -> 1.0 : () -> 0.0;
                  Vec3 fuel = HumveeInspectionLayout.modules(v.variant())
                     .stream()
                     .filter(m -> m.part() == HumveeDamage.Part.FUEL)
                     .findFirst()
                     .orElseThrow()
                     .center();
                  BallisticDamage.blast(v, VehicleWorld.get(h.getLevel()).root(v).worldPoint(fuel), 100000.0, source);
               }
            } finally {
               ModuleHits.rolls = rolls;
            }

            h.runAfterDelay(
               3L,
               () -> {
                  try {
                     h.assertTrue(
                        calm.damageState().broken(HumveeDamage.Part.FUEL) && (calm.fx() & 4) == 0 && calm.fuelTank().litres() == 0.0,
                        "Torn open without a fire: it ran dry (" + calm.fuelTank().litres() + " l, fx " + calm.fx() + ")"
                     );
                     h.assertTrue(
                        burning.damageState().broken(HumveeDamage.Part.FUEL) && (burning.fx() & 4) != 0,
                        "Torn open and alight (fx " + burning.fx() + ", ticking " + burning.tickCount + ")"
                     );
                     h.succeed();
                  } finally {
                     calm.discard();
                     burning.discard();
                  }
               }
            );
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-armor-burst-m939"
   )
   public static void anM2BurstAtTheM939(GameTestHelper h) {
      burstSurvives(h, HumveeVariant.M939, 8);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-armor-burst-m1167"
   )
   public static void anM2BurstAtTheHumvee(GameTestHelper h) {
      burstSurvives(h, HumveeVariant.M1167, 8);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-armor-burst-brdm2"
   )
   public static void anM2BurstAtTheBrdm2(GameTestHelper h) {
      burstSurvives(h, HumveeVariant.BRDM2, 8);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-armor-burst-btr80"
   )
   public static void anM2BurstAtTheBtr80(GameTestHelper h) {
      burstSurvives(h, HumveeVariant.BTR80UP, 8);
   }

   private static void burstSurvives(GameTestHelper h, HumveeVariant variant, int least) {
      burst(h, variant, b -> {
         h.assertTrue(b.destroyedAt() == 0 || b.destroyedAt() >= least, least + " rounds at least: " + b.line());
         h.assertTrue(b.engineHits() == 0 || b.engineBrokenAt() == 0 || b.engineBrokenAt() >= 2, "One round does not break the engine: " + b.line());
         h.assertTrue(!b.fire(), "No fire without a chance roll: " + b.line());
         h.succeed();
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-armor-m2"
   )
   public static void m2AgainstEveryVehicle(GameTestHelper h) {
      survey(h, DamageArmorGameTests.Gun.M2);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-armor-dshk"
   )
   public static void dshkAgainstEveryVehicle(GameTestHelper h) {
      survey(h, DamageArmorGameTests.Gun.DSHK);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-armor-mk19"
   )
   public static void mk19AgainstEveryVehicle(GameTestHelper h) {
      survey(h, DamageArmorGameTests.Gun.MK19);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-armor-tow"
   )
   public static void towAgainstEveryVehicle(GameTestHelper h) {
      survey(h, DamageArmorGameTests.Gun.TOW);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-armor-ap"
   )
   public static void bmpApAgainstEveryVehicle(GameTestHelper h) {
      survey(h, DamageArmorGameTests.Gun.AP);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-armor-he"
   )
   public static void bmpHeAgainstEveryVehicle(GameTestHelper h) {
      survey(h, DamageArmorGameTests.Gun.HE);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-armor-pkt"
   )
   public static void pktAgainstEveryVehicle(GameTestHelper h) {
      survey(h, DamageArmorGameTests.Gun.PKT);
   }

   record Burst(
      HumveeVariant variant,
      int destroyedAt,
      int engineHits,
      int engineBrokenAt,
      int fuelHits,
      int fuelBrokenAt,
      boolean fuelLeaked,
      boolean fire,
      List<String> rounds
   ) {
      String line() {
         return String.format(
            Locale.ROOT,
            "IVF-BURST %s: destroyed at round %d, engine broken at its hit %d of %d, tank at %d of %d, fire %s",
            this.variant,
            this.destroyedAt,
            this.engineBrokenAt,
            this.engineHits,
            this.fuelBrokenAt,
            this.fuelHits,
            this.fire
         );
      }
   }

   private static enum BurstZone {
      ENGINE,
      CAB,
      FUEL,
      MIDDLE;
   }

   public static enum Gun {
      M2,
      DSHK,
      MK19,
      TOW,
      AP,
      HE,
      PKT;

      boolean tracked() {
         return this == AP || this == HE || this == PKT;
      }

      HumveeWeaponSystem.Weapon weapon() {
         return switch (this) {
            case DSHK -> HumveeWeaponSystem.Weapon.DSHK;
            case MK19 -> HumveeWeaponSystem.Weapon.MK19;
            case TOW -> HumveeWeaponSystem.Weapon.TOW;
            default -> HumveeWeaponSystem.Weapon.M2;
         };
      }

      Bmp2Weapons.Ammo ammo() {
         return switch (this) {
            case HE -> Bmp2Weapons.Ammo.HE;
            case PKT -> Bmp2Weapons.Ammo.PKT;
            default -> Bmp2Weapons.Ammo.AP;
         };
      }

      double speed() {
         return switch (this) {
            case DSHK, M2 -> 460.0;
            case MK19 -> 300.0;
            case TOW -> 65.0;
            case HE -> 960.0;
            case PKT -> 855.0;
            case AP -> 970.0;
         };
      }
   }

   public record Result(
      DamageArmorGameTests.Gun gun,
      DamageArmorGameTests.Target target,
      DamageArmorGameTests.Zone zone,
      List<MountedWeapons.VehicleHit> hits,
      Map<String, Double> damage,
      Set<String> broken,
      double hull,
      boolean removed
   ) {
      boolean registered() {
         return this.removed || this.hull > 0.0 || this.damage.values().stream().anyMatch(d -> d > 0.0);
      }

      MountedWeapons.VehicleHit first() {
         return this.hits.isEmpty() ? null : this.hits.get(0);
      }

      boolean penetrated() {
         MountedWeapons.VehicleHit f = this.first();
         return f != null && f.outcome() == ArmorBallistics.Outcome.PENETRATE;
      }

      String line() {
         MountedWeapons.VehicleHit f = this.first();
         StringBuilder layers = new StringBuilder();

         for (MountedWeapons.VehicleHit hit : this.hits) {
            layers.append(' ')
               .append(hit.part())
               .append('/')
               .append(hit.material().name().charAt(0))
               .append(String.format(Locale.ROOT, "%.0f(%.0f)", hit.thicknessMm(), hit.effectiveMm()))
               .append(':')
               .append(hit.outcome().name(), 0, 3);
         }

         StringBuilder lost = new StringBuilder();

         for (Entry<String, Double> e : this.damage.entrySet()) {
            if (e.getValue() > 0.0) {
               lost.append(' ')
                  .append(e.getKey())
                  .append(String.format(Locale.ROOT, "+%.0f", e.getValue()))
                  .append(this.broken.contains(e.getKey()) ? "!" : "");
            }
         }

         return String.format(
            Locale.ROOT,
            "IVF-ARMOR %-4s %-7s %-6s reg=%s pen=%s first=%s hull-%.0f%s |%s |%s",
            this.gun,
            this.target.name(),
            this.zone,
            this.registered() ? "Y" : "N",
            f == null ? "-" : (this.penetrated() ? "Y" : "N"),
            f == null ? "none" : f.part(),
            this.hull,
            this.removed ? " DESTROYED" : "",
            layers,
            lost
         );
      }
   }

   public record Target(String name, HumveeVariant variant) {
      boolean bmp() {
         return this.variant == null;
      }
   }

   public static enum Zone {
      FRONT,
      SIDE,
      WINDOW,
      REAR,
      ROOF,
      WHEEL,
      ENGINE,
      TURRET;
   }
}
