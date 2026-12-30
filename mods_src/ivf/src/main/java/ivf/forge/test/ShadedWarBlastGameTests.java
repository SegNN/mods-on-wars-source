package ivf.forge.test;

import ivf.forge.ForgeGeometry;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.DroneBlastWave;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.IvfSettings;
import ivf.forge.vehicle.KitGuard;
import ivf.forge.vehicle.ModuleHits;
import ivf.forge.vehicle.VehicleCages;
import ivf.forge.vehicle.VehicleExplosions;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.wreck.VehicleWreckEntity;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehicleKit;
import ivf.physics.body.BodyState;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.vehicle.WheeledVehicle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class ShadedWarBlastGameTests {
   private static final List<BlockPos> FLOOR = new ArrayList<>();

   static float blastDamage(double distance, float lethal, float max) {
      float base = Math.max(120.0F, lethal * 60.0F);
      if (distance > max) {
         return 0.0F;
      } else if (distance <= lethal) {
         return base;
      } else {
         float t = (float)((distance - lethal) / Math.max(0.001, (double)(max - lethal)));
         return base * (1.0F - t);
      }
   }

   private static HumveeEntity spawn(GameTestHelper h, HumveeVariant v, int x) {
      return spawn(h, v, x, 0.0F);
   }

   private static HumveeEntity spawn(GameTestHelper h, HumveeVariant v, int x, float yaw) {
      BlockPos base = h.absolutePos(new BlockPos(x, 0, 6));
      int y = base.getY() + 5;

      for (int dx = -6; dx <= 6; dx += 3) {
         for (int dz = -6; dz <= 6; dz += 3) {
            y = Math.max(y, h.getLevel().getHeight(Types.MOTION_BLOCKING, base.getX() + dx, base.getZ() + dz) + 3);
         }
      }

      for (int dx = -3; dx <= 3; dx++) {
         for (int dz = -4; dz <= 4; dz++) {
            BlockPos at = new BlockPos(base.getX() + dx, y, base.getZ() + dz);
            h.getLevel().setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
            FLOOR.add(at);
         }
      }

      HumveeEntity e = HumveeEntity.spawn(h.getLevel(), base.getX() + 0.5, y + 1.5, base.getZ() + 0.5, yaw, v, HumveeLivery.SAND);
      h.assertTrue(e != null, "Shaded War fixture spawned");
      return e;
   }

   private static void cleanUp(GameTestHelper h) {
      for (BlockPos at : FLOOR) {
         h.getLevel().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
      }

      FLOOR.clear();
   }

   private static double lost(HumveeEntity v) {
      double sum = 0.0;

      for (HumveeDamage.Part part : HumveeDamage.Part.values()) {
         sum += 1.0 - v.damageState().integrity(part);
      }

      return sum;
   }

   private static double[] blast(GameTestHelper h, HumveeEntity target, Player operator, double metres, float lethal, float max, String name) {
      ServerLevel level = h.getLevel();
      VehicleWorld manager = VehicleWorld.get(level);
      BodyState root = manager.root(target);
      VehicleExplosions.DRONE_CLASSES.add(((Boat)EntityType.BOAT.create(level)).getClass().getName());
      Boat drone = (Boat)EntityType.BOAT.create(level);
      Vec3 at = ForgeGeometry.minecraft(root.worldPoint(new ivf.physics.math.Vec3(metres, 1.2, 0.0)));
      drone.setPos(at.x, at.y, at.z);
      float amount = blastDamage(metres, lethal, max);
      double before = lost(target);
      boolean taken = amount > 0.0F && target.hurt(level.damageSources().explosion(drone, operator), amount);

      for (int i = 0; i < 10; i++) {
         manager.tick();
      }

      double[] out = new double[]{lost(target) - before, Integer.bitCount(target.damageState().brokenMask()), target.hullHealth()};
      System.out
         .println(
            "[SW] "
               + name
               + " at "
               + metres
               + " m: damage "
               + amount
               + " taken="
               + taken
               + " parts lost "
               + String.format(Locale.ROOT, "%.2f", out[0])
               + " broken "
               + (int)out[1]
               + " hull "
               + out[2]
               + " lastAttacker="
               + (target.lastAttacker() != null)
         );
      return out;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-shadedwar-blast"
   )
   public static void anFpvBlastBesideTheVehicleBreaksPartsAndNamesTheOperator(GameTestHelper h) {
      Player operator = h.makeMockPlayer();
      HumveeEntity near = spawn(h, HumveeVariant.M1167, 6);
      HumveeEntity far = spawn(h, HumveeVariant.M1167, 18);

      try {
         double[] two = blast(h, near, operator, 2.0, 4.0F, 12.0F, "FPV");
         h.assertTrue(two[0] > 0.0, "An FPV blast two blocks from the vehicle damages it: lost " + two[0]);
         h.assertTrue(two[2] < 400.0 && two[2] >= 167.296, "Round 83, 163: a blast of 240 also takes the hull reserve (230 at most): hull " + two[2]);
         h.assertTrue(
            near.lastAttacker() != null && near.lastAttacker().equals(operator.getUUID()),
            "The operator of the FPV is the last attacker (the bounty of FLPV pays him)"
         );
         double[] out = blast(h, far, operator, 13.0, 4.0F, 12.0F, "FPV");
         h.assertTrue(out[0] == 0.0 && far.lastAttacker() == null, "Beyond the maximum radius of the blast (12 blocks) nothing happens");
         h.succeed();
      } finally {
         near.discard();
         far.discard();
         cleanUp(h);
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-shadedwar-blast-2"
   )
   public static void aShahedAndAMissileBlastWreckTheVehicleFromFarther(GameTestHelper h) {
      Player operator = h.makeMockPlayer();
      HumveeEntity shahed = spawn(h, HumveeVariant.M1167, 6);
      HumveeEntity missile = spawn(h, HumveeVariant.M1167, 18);

      try {
         double[] a = blast(h, shahed, operator, 10.0, 20.0F, 90.0F, "Shahed");
         h.assertTrue(a[0] > 0.0 && Integer.bitCount(shahed.damageState().brokenMask()) >= 1, "A Shahed blast ten blocks away breaks parts: lost " + a[0]);
         double[] b = blast(h, missile, operator, 20.0, 32.0F, 110.0F, "missile");
         h.assertTrue(b[0] > 0.0 && Integer.bitCount(missile.damageState().brokenMask()) >= 1, "A missile blast twenty blocks away breaks parts: lost " + b[0]);
         h.assertTrue(
            a[2] < 400.0 && b[2] < a[2] + 1.0,
            "Round 83: a Shahed ten blocks away and a missile twenty blocks away take the hull reserve (the closer the more): " + a[2] + " / " + b[2]
         );
         HumveeEntity pile = spawn(h, HumveeVariant.M1167, 30);

         try {
            int n;
            for (n = 0; n < 8 && !pile.isRemoved() && lost(pile) < 3.0; n++) {
               blast(h, pile, operator, 3.0, 4.0F, 12.0F, "FPV #" + (n + 1));
            }

            System.out.println("[SW] FPV blasts at 3 m until three parts' worth of integrity is lost: " + n + " (hull " + pile.hullHealth() + ")");
         } finally {
            pile.discard();
         }

         h.succeed();
      } finally {
         shahed.discard();
         missile.discard();
         cleanUp(h);
      }
   }

   private static double warhead(GameTestHelper h, HumveeEntity car, Player operator, Vec3 start, Vec3 end, boolean shahed, String name) {
      ServerLevel level = h.getLevel();
      AABB box = car.getBoundingBox();
      Vec3 at = box.inflate(0.05).clip(start, end).orElse(end);
      ThrowableItemProjectile drone = (ThrowableItemProjectile)(shahed ? EntityType.SNOWBALL : EntityType.EGG).create(level);
      drone.setPos(at.x, at.y, at.z);
      drone.setDeltaMovement(end.subtract(start).normalize().scale(1.5));
      double lethal = 2.0 * Math.cbrt(shahed ? 50.0 : 1.0);
      double d = Math.max(0.001, box.getCenter().distanceTo(at));
      float amount = (float)Math.max(1.0, 60.0 * Math.min(1.0, lethal / d * (lethal / d)));
      StringBuilder lines = new StringBuilder();
      Consumer<String> before = VehicleExplosions.applied;
      VehicleExplosions.applied = l -> lines.append(l).append("; ");
      double hull = car.hullHealth();

      try {
         car.hurt(level.damageSources().explosion(drone, operator), amount);
      } finally {
         VehicleExplosions.applied = before;
      }

      double taken = hull - (car.isRemoved() ? 0.0F : car.hullHealth());
      System.out
         .println(
            "[SW118] "
               + car.variant().id()
               + " "
               + name
               + " at "
               + String.format(
                  Locale.ROOT, "%.2f %.2f %.2f", at.x - box.getCenter().x, at.y - box.minY, at.z - box.getCenter().z
               )
               + ": hull -"
               + String.format(Locale.ROOT, "%.1f", taken)
               + (car.isRemoved() ? " WRECKED" : "")
               + " | "
               + lines
         );
      return taken;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-shadedwar-blast-3"
   )
   public static void aDroneThatStrikesACarGoesOffOnItsSkinFromEverySide(GameTestHelper h) {
      Player operator = h.makeMockPlayer();
      ServerLevel level = h.getLevel();
      String fpv = ((ThrownEgg)EntityType.EGG.create(level)).getClass().getName();
      String shahed = ((Snowball)EntityType.SNOWBALL.create(level)).getClass().getName();
      VehicleExplosions.CHARGES.put(fpv, 1.0);
      VehicleExplosions.CHARGES.put(shahed, 4.8);
      VehicleExplosions.DRONE_CLASSES.add(fpv);
      VehicleExplosions.DRONE_CLASSES.add(shahed);
      DoubleSupplier rolls = ModuleHits.rolls;
      ModuleHits.rolls = () -> 0.999;
      VehicleWorld manager = VehicleWorld.get(level);

      try {
         for (HumveeVariant v : List.of(
            HumveeVariant.PAZ3205,
            HumveeVariant.GAZELLE,
            HumveeVariant.LANDCRUISER,
            HumveeVariant.SUBURBAN,
            HumveeVariant.VAZ2107,
            HumveeVariant.UAZ469,
            HumveeVariant.TOYOTA
         )) {
            ArrayList<String> misses = new ArrayList<>();
            int all = 0;

            for (float yaw : new float[]{0.0F, 30.0F, 45.0F}) {
               for (int az = 0; az < 360; az += 45) {
                  for (double el : new double[]{10.0, 40.0}) {
                     HumveeEntity car = spawn(h, v, 6, yaw);

                     try {
                        for (int i = 0; i < 3; i++) {
                           manager.tick();
                        }

                        Vec3 c = car.getBoundingBox().getCenter();
                        double a = Math.toRadians(az);
                        double e = Math.toRadians(el);
                        Vec3 dir = new Vec3(Math.cos(e) * Math.cos(a), Math.sin(e), Math.cos(e) * Math.sin(a));
                        all++;
                        if (!(
                           warhead(
                                 h,
                                 car,
                                 operator,
                                 c.add(dir.scale(12.0)),
                                 c,
                                 false,
                                 "FPV heading " + (int)yaw + " from " + az + " at " + (int)el + " deg"
                              )
                              > 0.0
                        )) {
                           misses.add((int)yaw + "/" + az + "/" + (int)el);
                        }
                     } finally {
                        car.discard();
                     }
                  }
               }
            }

            System.out.println("[SW118] " + v.id() + ": an FPV took the hull in " + (all - misses.size()) + " of " + all + " approaches, missed " + misses);
            h.assertTrue(misses.size() <= 2, v.id() + ": an FPV that strikes the car takes its hull from every side and heading, missed " + misses);
            HumveeEntity car = spawn(h, v, 6, 30.0F);

            try {
               for (int i = 0; i < 3; i++) {
                  manager.tick();
               }

               AABB b = car.getBoundingBox();
               Vec3 c = b.getCenter();
               warhead(
                  h,
                  car,
                  operator,
                  new Vec3(c.x + 3.0, b.maxY + 20.0, c.z),
                  new Vec3(c.x, b.minY, c.z),
                  true,
                  "Shahed onto the roof"
               );
               h.assertTrue(car.isRemoved(), v.id() + ": a Shahed onto the roof wrecks it");
            } finally {
               car.discard();
            }
         }

         h.succeed();
      } finally {
         VehicleExplosions.CHARGES.remove(fpv);
         VehicleExplosions.CHARGES.remove(shahed);
         VehicleExplosions.DRONE_CLASSES.remove(fpv);
         VehicleExplosions.DRONE_CLASSES.remove(shahed);
         ModuleHits.rolls = rolls;
         cleanUp(h);
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-shadedwar-blast"
   )
   public static void anFpvBlastIsMeasuredFromTheSkinOfTheVehicle(GameTestHelper h) {
      AABB box = new AABB(-1.7, 0.0, -3.5, 1.7, 2.4, 3.5);
      Vec3 middle = box.getCenter();
      Vec3 nose = new Vec3(0.0, middle.y, 3.55);
      float open = (float)(60.0 * Math.pow(2.0 / nose.distanceTo(middle), 2.0));
      double onNose = VehicleExplosions.skinShare(box, nose, open);
      System.out.println("[SW139] nose hit: Shaded War gives " + open + " of 60, the share of a full hit is " + onNose);
      h.assertTrue(onNose > 0.95, "a hit on the nose is a full hit, got " + onNose);
      double behindWall = VehicleExplosions.skinShare(box, nose, open / 2.0F);
      h.assertTrue(Math.abs(behindWall - 0.5) < 0.05, "a wall that took half of the blast takes half of the share, got " + behindWall);
      Vec3 far = new Vec3(0.0, middle.y, 7.5);
      double quarter = VehicleExplosions.skinShare(box, far, (float)(60.0 * Math.pow(2.0 / far.distanceTo(middle), 2.0)));
      h.assertTrue(Math.abs(quarter - 0.25) < 0.02, "4 m from the skin it is a quarter, got " + quarter);
      Vec3 distant = new Vec3(0.0, middle.y, 17.5);
      double nothing = VehicleExplosions.skinShare(box, distant, (float)(60.0 * Math.pow(2.0 / distant.distanceTo(middle), 2.0)));
      h.assertTrue(nothing < 0.05, "14 m from the skin it is almost nothing, got " + nothing);
      h.assertTrue(VehicleExplosions.skinShare(box, middle, 60.0F) > 0.99, "inside the box it is a full hit");
      h.succeed();
   }

   private static void standIns(GameTestHelper h, boolean on) {
      for (EntityType<? extends ThrowableItemProjectile> type : List.of(EntityType.EGG, EntityType.SNOWBALL)) {
         Class<? extends ThrowableItemProjectile> c = (Class<? extends ThrowableItemProjectile>)((ThrowableItemProjectile)type.create(h.getLevel()))
            .getClass();
         boolean fpv = type == EntityType.EGG;
         if (on) {
            VehicleExplosions.CHARGES.put(c.getName(), fpv ? 1.0 : 4.8);
            VehicleExplosions.DRONE_CLASSES.add(c.getName());
            DroneBlastWave.WAVES.put(c.getSimpleName(), fpv ? DroneBlastWave.FPV : DroneBlastWave.SHAHED);
         } else {
            VehicleExplosions.CHARGES.remove(c.getName());
            VehicleExplosions.DRONE_CLASSES.remove(c.getName());
            DroneBlastWave.WAVES.remove(c.getSimpleName());
         }
      }
   }

   private static void drone(GameTestHelper h, Entity v, Player operator, boolean shahed, double gap) {
      ServerLevel level = h.getLevel();
      AABB box = v.getBoundingBox();
      Vec3 c = box.getCenter();
      Vec3 at = new Vec3(box.maxX + gap, c.y, c.z);
      ThrowableItemProjectile drone = (ThrowableItemProjectile)(shahed ? EntityType.SNOWBALL : EntityType.EGG).create(level);
      drone.setPos(at.x, at.y, at.z);
      drone.setDeltaMovement(-1.5, 0.0, 0.0);
      double lethal = 2.0 * Math.cbrt(shahed ? 50.0 : 1.0);
      double d = c.distanceTo(at);
      v.invulnerableTime = 0;
      v.hurt(level.damageSources().explosion(drone, operator), (float)Math.max(1.0, 60.0 * Math.min(1.0, lethal / d * (lethal / d))));
   }

   private static Bmp2Entity spawnTracked(GameTestHelper h, TrackedSpec spec) {
      BlockPos base = h.absolutePos(new BlockPos(6, 0, 6));
      int y = base.getY() + 5;

      for (int dx = -9; dx <= 9; dx += 3) {
         for (int dz = -9; dz <= 9; dz += 3) {
            y = Math.max(y, h.getLevel().getHeight(Types.MOTION_BLOCKING, base.getX() + dx, base.getZ() + dz) + 3);
         }
      }

      Bmp2Entity e = Bmp2Entity.spawn(h.getLevel(), base.getX() + 0.5, y + 1.5, base.getZ() + 0.5, 0.0F, spec);
      h.assertTrue(e != null, "tracked fixture " + spec.entityId());
      return e;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-shadedwar-wave"
   )
   public static void aDroneTearsAVehicleApart(GameTestHelper h) {
      Player operator = h.makeMockPlayer();
      standIns(h, true);
      DoubleSupplier rolls = ModuleHits.rolls;
      ModuleHits.rolls = () -> 0.5;
      HumveeEntity last = null;
      ArrayList<String> errors = new ArrayList<>();

      try {
         for (Entry<HumveeVariant, Integer> e : Map.of(
               HumveeVariant.M1167_M2, 1, HumveeVariant.UAZ469, 1, HumveeVariant.PAZ3205, 1, HumveeVariant.BTR80UP, 2, HumveeVariant.MAXXPRO, 2
            )
            .entrySet()) {
            HumveeEntity car = spawn(h, e.getKey(), 6);
            int n = 0;
            int first = 0;

            try {
               while (n < 9 && !car.isRemoved() && !car.doomed()) {
                  drone(h, car, operator, false, 0.05);
                  if (++n == 1) {
                     first = Integer.bitCount(car.damageState().brokenMask() & HumveeDamage.VALID_MASK & -2013265921);
                  }
               }

               System.out
                  .println(
                     "[SW185] "
                        + e.getKey().id()
                        + ": "
                        + n
                        + " FPV, parts off after the first "
                        + first
                        + ", at the end "
                        + Integer.bitCount(car.damageState().brokenMask() & -2013265921)
                  );
               if (n != e.getValue() || first < 1) {
                  errors.add(e.getKey().id() + ": " + n + " FPV, first took " + first);
               }
            } finally {
               car.discard();
            }

            for (double gap : new double[]{5.0, 10.0, 16.0, 24.0, 30.0}) {
               HumveeEntity by = spawn(h, e.getKey(), 6);

               try {
                  drone(h, by, operator, true, gap);
                  int wheels = 0;
                  int off = 0;

                  for (WheeledVehicle.Wheel w : by.rig().car().wheels()) {
                     wheels++;
                     if (!by.rig().car().attached(w)) {
                        off++;
                     }
                  }

                  System.out
                     .println(
                        "[SW185] "
                           + e.getKey().id()
                           + " Shahed "
                           + gap
                           + " m: hull "
                           + by.hullHealth()
                           + (by.doomed() ? " doomed" : "")
                           + ", wheels off "
                           + off
                           + "/"
                           + wheels
                           + ", parts "
                           + Integer.bitCount(by.damageState().brokenMask() & -2013265921)
                     );
                  if (gap == 5.0 && off < wheels) {
                     errors.add(e.getKey().id() + ": a Shahed 5 m away left " + (wheels - off) + " wheels");
                  }

                  if (gap == 30.0 && by.hullHealth() < 400.0F) {
                     errors.add(e.getKey().id() + ": hurt 30 m away");
                  }
               } finally {
                  by.discard();
               }
            }
         }

         for (Entry<TrackedSpec, Integer> e : Map.of(
               TrackedSpec.BMP2, 2, TrackedSpec.BMD4M, 2, TrackedSpec.T72A, 3, TrackedSpec.LEOPARD2A6, 3, TrackedSpec.M1A2, 3
            )
            .entrySet()) {
            Bmp2Entity t = spawnTracked(h, e.getKey());
            int n = 0;
            int first = 0;

            try {
               while (n < 9 && !t.isRemoved() && !t.doomed()) {
                  drone(h, t, operator, false, 0.05);
                  if (++n == 1) {
                     first = t.damageMask();
                  }
               }

               if (n != e.getValue()) {
                  errors.add(e.getKey().entityId() + ": " + n + " FPV");
               }

               System.out
                  .println(
                     "[SW185] "
                        + e.getKey().entityId()
                        + ": "
                        + n
                        + " FPV, modules after the first "
                        + Integer.toBinaryString(first)
                        + ", at the end "
                        + Integer.toBinaryString(t.damageMask())
                  );
            } finally {
               t.discard();
            }

            for (double gap : new double[]{1.0, 5.0, 10.0, 16.0}) {
               Bmp2Entity by = spawnTracked(h, e.getKey());

               try {
                  drone(h, by, operator, true, gap);
                  System.out
                     .println(
                        "[SW185] "
                           + e.getKey().entityId()
                           + " Shahed "
                           + gap
                           + " m: hull "
                           + by.hullHealth()
                           + "/"
                           + by.maxHull()
                           + (by.doomed() ? " doomed" : "")
                           + ", modules "
                           + Integer.toBinaryString(by.damageMask())
                     );
                  if (gap == 1.0 && !by.doomed()) {
                     errors.add(e.getKey().entityId() + ": stands a Shahed on it");
                  }

                  if (gap == 5.0 && (by.damageMask() & 3) != 3) {
                     errors.add(e.getKey().entityId() + ": keeps a track by a Shahed 5 m away");
                  }
               } finally {
                  by.discard();
               }
            }
         }

         last = spawn(h, HumveeVariant.M1167_M2, 6);
         drone(h, last, operator, true, 0.5);
         h.assertTrue(last.doomed() && !last.isRemoved(), "a Shahed on it: it burns with its parts in the air");
         double top = 0.0;

         for (WheeledVehicle.Wheel wx : last.rig().car().wheels()) {
            top = Math.max(top, VehicleWorld.get(h.getLevel()).physics().state(wx.body()).linearVelocity().length());
         }

         System.out.println("[SW185] the fastest wheel " + top + " m/s");
         h.assertTrue(top > 5.0, "the wheels fly off, " + top + " m/s");
         h.assertTrue(errors.isEmpty(), "the blast wave: " + errors);
      } catch (Error | RuntimeException var47) {
         if (last != null) {
            last.discard();
         }

         standIns(h, false);
         ModuleHits.rolls = rolls;
         cleanUp(h);
         throw var47;
      }

      ModuleHits.rolls = rolls;
      Vec3 from = last.position();
      IvfSettings settings = IvfSettings.get(h.getLevel().getServer());
      boolean kept = settings.wrecks();
      settings.setWrecks(true);
      var finalLast = last;
      h.runAfterDelay(
         60L,
         () -> {
            try {
               h.assertTrue(finalLast.isRemoved(), "it blew up");
               List<VehicleWreckEntity> wrecks = h.getLevel().getEntitiesOfClass(VehicleWreckEntity.class, new AABB(from, from).inflate(40.0));
               System.out
                  .println(
                     "[SW185] wrecks "
                        + wrecks.size()
                        + (
                           wrecks.isEmpty()
                              ? ""
                              : " parts "
                                 + wrecks.get(0).parts().stream().map(p -> p.key() + " " + String.format(Locale.ROOT, "%.1f", p.position().length())).toList()
                        )
                  );
               h.assertTrue(wrecks.size() == 1, "its wreck stays: " + wrecks.size());

               for (VehicleWreckEntity wx : wrecks) {
                  long far = wx.parts().stream().filter(p -> p.position().length() > 2.5).count();
                  h.assertTrue(far >= 3L, "the torn parts lie round the wreck: " + far);
                  wx.discard();
               }

               h.succeed();
            } finally {
               settings.setWrecks(kept);
               standIns(h, false);
               cleanUp(h);
            }
         }
      );
   }

   private static DamageSource fpv(GameTestHelper h, Entity v, Player operator, ivf.physics.math.Vec3 at, ivf.physics.math.Vec3 way, boolean caught) {
      ThrownEgg drone = (ThrownEgg)EntityType.EGG.create(h.getLevel());
      Vec3 p = ForgeGeometry.minecraft(at);
      drone.setPos(p.x, p.y, p.z);
      drone.setDeltaMovement(ForgeGeometry.minecraft(way));

      do {
         drone.setUUID(UUID.randomUUID());
      } while (caught ? VehicleCages.roll(drone, v) > 0.1 : VehicleCages.roll(drone, v) < 0.9);

      return h.getLevel().damageSources().explosion(drone, operator);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-shadedwar-covers"
   )
   public static void aCageCatchesADroneThatFliesIntoIt(GameTestHelper h) {
      Player operator = h.makeMockPlayer();
      standIns(h, true);
      DoubleSupplier rolls = ModuleHits.rolls;
      ModuleHits.rolls = () -> 0.999;
      ivf.physics.math.Vec3 down = new ivf.physics.math.Vec3(0.0, -1.5, 0.0);
      VehicleWorld manager = VehicleWorld.get(h.getLevel());
      HumveeEntity bus = spawn(h, HumveeVariant.UAZ452, 6);
      Bmp2Entity tank = null;

      try {
         bus.setKits(List.of(VehicleKit.MANGAL));
         h.assertTrue(bus.kits().contains(VehicleKit.MANGAL), "the bus wears its roof cage");
         BodyState root = manager.root(bus);
         ivf.physics.math.Vec3 top = root.worldPoint(new ivf.physics.math.Vec3(0.0, 3.4, 0.0));
         ivf.physics.math.Vec3 side = root.worldPoint(new ivf.physics.math.Vec3(1.6, 1.2, -0.6));
         ivf.physics.math.Vec3 way = root.rotation().rotate(new ivf.physics.math.Vec3(-1.5, 0.0, 0.0));
         double caught = KitGuard.drone(bus, fpv(h, bus, operator, top, down, true));
         double missed = KitGuard.drone(bus, fpv(h, bus, operator, top, down, false));
         double beside = KitGuard.drone(bus, fpv(h, bus, operator, side, way, true));
         System.out
            .println(
               "[SW193] bus: from above caught "
                  + caught
                  + ", missed "
                  + missed
                  + ", from the side "
                  + beside
                  + ", worn "
                  + KitGuard.worn(bus, VehicleKit.MANGAL)
            );
         h.assertTrue(Math.abs(caught - 0.2) < 1.0E-9 && missed > 0.7 && missed < 1.0, "the roof cage takes a drone from above: " + caught + " / " + missed);
         h.assertTrue(beside == 1.0, "and none from the side: " + beside);
         h.assertTrue(KitGuard.worn(bus, VehicleKit.MANGAL) == 2, "two of its three drones: " + KitGuard.worn(bus, VehicleKit.MANGAL));
         DamageSource source = fpv(h, bus, operator, top, down, true);
         float before = bus.hullHealth();
         bus.hurt(source, 60.0F);
         System.out.println("[SW193] bus: a caught FPV took " + (before - bus.hullHealth()) + " of " + before + (bus.doomed() ? " doomed" : ""));
         h.assertTrue(
            !bus.isRemoved() && !bus.doomed() && before - bus.hullHealth() < 160.0F, "a caught FPV leaves the bus standing: " + (before - bus.hullHealth())
         );
         h.assertTrue(
            !bus.kits().contains(VehicleKit.MANGAL) && KitGuard.drone(bus, source) == caught, "torn off by the third, the same answer for the same drone"
         );
         h.assertTrue(KitGuard.drone(bus, fpv(h, bus, operator, top, down, true)) == 1.0, "no cage, no shelter");
         tank = spawnTracked(h, TrackedSpec.T72A);
         tank.setKits(List.of(VehicleKit.CAGE_BOX));
         BodyState hull = tank.hullPose();
         double cope = KitGuard.drone(tank, fpv(h, tank, operator, hull.worldPoint(new ivf.physics.math.Vec3(0.0, 4.6, 0.0)), down, true));
         double track = KitGuard.drone(
            tank, fpv(h, tank, operator, hull.worldPoint(new ivf.physics.math.Vec3(2.2, 0.2, 0.0)), new ivf.physics.math.Vec3(-1.5, 0.0, 0.0), true)
         );
         System.out.println("[SW193] T-72A cope cage: from above " + cope + ", at the track " + track);
         h.assertTrue(Math.abs(cope - 0.2) < 1.0E-9 && track == 1.0, "the cope cage over the turret, nothing at the track: " + cope + " / " + track);
         Snowball shahed = (Snowball)EntityType.SNOWBALL.create(h.getLevel());
         Vec3 at = ForgeGeometry.minecraft(hull.worldPoint(new ivf.physics.math.Vec3(0.0, 4.6, 0.0)));
         shahed.setPos(at.x, at.y, at.z);
         h.assertTrue(KitGuard.drone(tank, h.getLevel().damageSources().explosion(shahed, operator)) == 1.0, "a Shahed is not caught");
         h.succeed();
      } finally {
         ModuleHits.rolls = rolls;
         standIns(h, false);
         bus.discard();
         if (tank != null) {
            tank.discard();
         }

         cleanUp(h);
      }
   }
}
