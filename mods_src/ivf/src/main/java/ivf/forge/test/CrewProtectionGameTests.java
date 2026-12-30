package ivf.forge.test;

import ivf.forge.ForgeGeometry;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.CrewProtection;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeSpec;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Spec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class CrewProtectionGameTests {
   private static final List<BlockPos> PLACED = new ArrayList<>();
   private static final List<Entity> RIDERS = new ArrayList<>();
   private static final Vec3[] DIRECTIONS;

   private CrewProtectionGameTests() {
   }

   private static int altitude(GameTestHelper h) {
      BlockPos base = h.absolutePos(BlockPos.ZERO);
      int y = base.getY() + 5;

      for (int dx = -8; dx <= 48; dx += 4) {
         for (int dz = -8; dz <= 24; dz += 4) {
            y = Math.max(y, h.getLevel().getHeight(Types.MOTION_BLOCKING, base.getX() + dx, base.getZ() + dz) + 3);
         }
      }

      return y;
   }

   private static void place(GameTestHelper h, BlockPos p) {
      h.getLevel().setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
      PLACED.add(p.immutable());
   }

   private static void floor(GameTestHelper h, BlockPos centre) {
      for (int dx = -5; dx <= 5; dx++) {
         for (int dz = -6; dz <= 6; dz++) {
            place(h, centre.offset(dx, -1, dz));
         }
      }
   }

   private static void cleanUp(GameTestHelper h) {
      for (BlockPos p : PLACED) {
         h.getLevel().removeBlock(p, false);
      }

      PLACED.clear();
      RIDERS.forEach(Entity::discard);
      RIDERS.clear();
   }

   private static HumveeEntity humvee(GameTestHelper h, HumveeVariant variant, int x, int y) {
      BlockPos p = h.absolutePos(new BlockPos(x, 0, 6));
      floor(h, new BlockPos(p.getX(), y, p.getZ()));
      HumveeEntity e = HumveeEntity.spawn(h.getLevel(), p.getX() + 0.5, y + 1.5, p.getZ() + 0.5, 0.0F, variant, HumveeLivery.SAND);
      h.assertTrue(e != null, "Crew fixture spawned " + variant);
      return e;
   }

   private static Bmp2Entity bmp2(GameTestHelper h, int x, int y) {
      BlockPos p = h.absolutePos(new BlockPos(x, 0, 6));
      floor(h, new BlockPos(p.getX(), y, p.getZ()));
      Bmp2Entity e = Bmp2Entity.spawn(h.getLevel(), p.getX() + 0.5, y + 0.6, p.getZ() + 0.5, 0.0F);
      h.assertTrue(e != null, "Crew fixture spawned a BMP-2");
      return e;
   }

   private static Player rider(GameTestHelper h) {
      Player rider = h.makeMockPlayer();
      rider.setPos(h.absolutePos(BlockPos.ZERO).getX(), altitude(h) + 20, h.absolutePos(BlockPos.ZERO).getZ());
      h.getLevel().addFreshEntity(rider);
      RIDERS.add(rider);
      rider.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
      rider.setHealth(200.0F);
      return rider;
   }

   private static void closeDoors(HumveeEntity vehicle) {
      for (HumveeSpec.Panel panel : vehicle.variant().panels()) {
         vehicle.rig().setDoor(panel.mesh(), false);
      }
   }

   private static List<String> openLines(Entity vehicle, AABB box) {
      ArrayList<String> open = new ArrayList<>();
      double e = 0.03;
      ArrayList<Vec3> points = new ArrayList<>();

      for (double x : new double[]{box.minX + e, box.maxX - e}) {
         for (double y : new double[]{box.minY + e, box.maxY - e}) {
            for (double z : new double[]{box.minZ + e, box.maxZ - e}) {
               points.add(new Vec3(x, y, z));
            }
         }
      }

      net.minecraft.world.phys.Vec3 c = box.getCenter();
      points.add(ForgeGeometry.physics(c));
      points.add(new Vec3(box.minX + e, c.y, c.z));
      points.add(new Vec3(box.maxX - e, c.y, c.z));
      points.add(new Vec3(c.x, box.minY + e, c.z));
      points.add(new Vec3(c.x, box.maxY - e, c.z));
      points.add(new Vec3(c.x, c.y, box.minZ + e));
      points.add(new Vec3(c.x, c.y, box.maxZ - e));

      for (int i = 0; i < points.size(); i++) {
         for (Vec3 d : DIRECTIONS) {
            Vec3 p = points.get(i);
            if (CrewProtection.walls(vehicle, p.add(d.multiply(10.0)), p).isEmpty()) {
               open.add(
                  "p"
                     + i
                     + "("
                     + String.format(Locale.ROOT, "%.2f,%.2f,%.2f", p.x() - c.x, p.y() - box.minY, p.z() - c.z)
                     + ")<-"
                     + String.format(Locale.ROOT, "%.0f,%.0f,%.0f", d.x() * 1.8, d.y() * 1.8, d.z() * 1.8)
               );
            }
         }
      }

      return open;
   }

   private static int lineCount() {
      return 15 * DIRECTIONS.length;
   }

   private static String report(String vehicle, int seat, Entity rider, Entity mount) {
      AABB vanilla = rider.getDimensions(rider.getPose()).makeBoundingBox(rider.position());
      AABB seated = rider.getBoundingBox();
      List<String> a = openLines(mount, vanilla);
      List<String> b = openLines(mount, seated);
      return "IVF-CREW "
         + vehicle
         + " seat "
         + seat
         + ": vanilla box "
         + a.size()
         + "/"
         + lineCount()
         + " open lines, seated box "
         + b.size()
         + "/"
         + lineCount()
         + (b.isEmpty() ? "" : " e.g. " + b.subList(0, Math.min(6, b.size())));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 2400,
      batch = "ivf-crew-boxes"
   )
   public static void seatedRiderBoxesStayInsideTheHull(GameTestHelper h) {
      int y = altitude(h);
      ArrayList<HumveeVariant> variants = new ArrayList<>(Arrays.stream(HumveeVariant.values()).filter(v -> !v.bike()).toList());
      ArrayList<String> lines = new ArrayList<>();
      ArrayList<String> poking = new ArrayList<>();
      Runnable[] next = new Runnable[1];
      next[0] = () -> {
         if (!variants.isEmpty()) {
            HumveeVariant variant = variants.remove(0);
            HumveeEntity v = humvee(h, variant, 6, y);
            ArrayList<Player> riders = new ArrayList<>();

            for (int s = 0; s < variant.seats().size(); s++) {
               if (v.seatedBox(s)) {
                  Player r = h.makeMockPlayer();
                  h.assertTrue(v.mount(r, s), variant + " seat " + s + " takes its rider");
                  riders.add(r);
               }
            }

            closeDoors(v);
            h.runAfterDelay(50L, () -> {
               try {
                  for (Player rxx : riders) {
                     v.positionRider(rxx);
                     String line = report(variant.name(), v.seat(rxx), rxx, v);
                     lines.add(line);
                     if (!line.contains("seated box 0/")) {
                        poking.add(line);
                     }
                  }
               } finally {
                  for (Player rx : riders) {
                     rx.stopRiding();
                  }

                  v.discard();
               }

               next[0].run();
            });
         } else {
            Bmp2Entity v = bmp2(h, 6, y);
            ArrayList<Player> riders = new ArrayList<>();

            for (int sx = 0; sx < Bmp2Spec.SEATS.size(); sx++) {
               Player r = h.makeMockPlayer();
               riders.add(r);
               h.assertTrue(v.mount(r, sx), "BMP-2 seat " + sx + " takes its rider");
            }

            h.runAfterDelay(
               60L,
               () -> {
                  try {
                     for (Player rx : riders) {
                        v.positionRider(rx);
                        String line = report("BMP-2", v.seat(rx), rx, v);
                        lines.add(line);
                        if (!line.contains("seated box 0/")) {
                           poking.add(line);
                        }
                     }
                  } finally {
                     v.discard();
                     cleanUp(h);
                  }

                  lines.forEach(System.out::println);
                  List var11x = poking.stream()
                     .filter(
                        l -> !l.contains(" M939 ")
                           && !l.contains(" TOYOTA ")
                           && !l.contains(" SCOUT ")
                           && !l.contains(" MERC230 ")
                           && !l.contains(" FORDMUSTANG69 ")
                           && !l.contains(" QUAD ")
                           && !l.contains(" URAL4320 ")
                           && !l.contains(" UAZ469 ")
                           && !l.contains(" UAZ452 ")
                           && !l.contains(" VAZ2107 ")
                           && !l.contains(" PAZ3205 ")
                           && !l.contains(" GAZELLE ")
                           && !l.contains(" LANDCRUISER ")
                           && !l.contains(" SUBURBAN ")
                     )
                     .toList();
                  h.assertTrue(var11x.isEmpty(), "Seated boxes inside closed hulls: " + var11x);
                  h.succeed();
               }
            );
         }
      };
      next[0].run();
   }

   private static void grenadeOnto(GameTestHelper h, HumveeEntity launcher, Player shooter, Vec3 burst) {
      BlockPos block = BlockPos.containing(burst.x(), burst.y() - 0.5, burst.z());
      place(h, block);
      MountedWeapons.testRound(
         launcher, shooter, HumveeWeaponSystem.Weapon.MK19, new Vec3(burst.x(), block.getY() + 4, burst.z()), new Vec3(0.0, -120.0, 0.0)
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-crew-blast"
   )
   public static void grenadeBesideAShutHumveeDoorSparesTheCrewAndAnOpenDoorDoesNot(GameTestHelper h) {
      int y = altitude(h);
      HumveeEntity launcher = humvee(h, HumveeVariant.M1167_MK19, 40, y);
      Player shooter = h.makeMockPlayer();
      HumveeEntity shut = humvee(h, HumveeVariant.M1114, 6, y);
      HumveeEntity open = humvee(h, HumveeVariant.M1114, 22, y);
      int seat = 1;
      String door = HumveeVariant.M1114.seatPanel(seat);
      Player inShut = rider(h);
      Player inOpen = rider(h);
      h.assertTrue(shut.mount(inShut, seat) && open.mount(inOpen, seat), "Both passengers get in");
      shut.rig().setDoor(door, false);
      open.rig().setDoor(door, true);
      h.runAfterDelay(80L, () -> {
         h.assertTrue(!shut.rig().open(door) && open.rig().open(door), "One door shut, one open");

         for (HumveeEntity v : List.of(shut, open)) {
            BodyState root = VehicleWorld.get(h.getLevel()).root(v);
            Vec3 hip = v.variant().seats().get(seat);
            double side = Math.signum(hip.x());
            grenadeOnto(h, launcher, shooter, root.worldPoint(new Vec3(side * 1.95, hip.y(), hip.z())));
         }

         float before = inShut.getHealth();
         float beforeOpen = inOpen.getHealth();
         h.runAfterDelay(20L, () -> {
            try {
               float shutLoss = 200.0F - inShut.getHealth();
               float openLoss = 200.0F - inOpen.getHealth();
               System.out.println("IVF-CREW grenade at the M1114 door: shut " + shutLoss + ", open " + openLoss);
               h.assertTrue(openLoss > 6.0F, "The blast reaches the passenger through the open door: " + openLoss);
               h.assertTrue(shutLoss < 0.1 * openLoss, "The shut armoured door keeps it from him: " + shutLoss + " against " + openLoss);
               h.succeed();
            } finally {
               for (HumveeEntity v : List.of(launcher, shut, open)) {
                  v.discard();
               }

               cleanUp(h);
            }
         });
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 240,
      batch = "ivf-crew-blast-bmp2"
   )
   public static void grenadeOverAShutBmp2HatchSparesTheDriverAndAnOpenHatchDoesNot(GameTestHelper h) {
      int y = altitude(h);
      HumveeEntity launcher = humvee(h, HumveeVariant.M1167_MK19, 44, y);
      Player shooter = h.makeMockPlayer();
      Bmp2Entity shut = bmp2(h, 6, y);
      Bmp2Entity open = bmp2(h, 26, y);
      Player inShut = rider(h);
      Player inOpen = rider(h);
      h.assertTrue(shut.mount(inShut, 0) && open.mount(inOpen, 0), "Both drivers get in");
      open.toggleSeatHatch(inOpen);
      h.runAfterDelay(
         90L,
         () -> {
            h.assertTrue(!shut.crew().open(0) && open.crew().open(0) && open.crew().lift(0, 1.0) > 0.99, "One hatch shut, one open with its driver up");

            for (Bmp2Entity v : List.of(shut, open)) {
               BodyState hull = v.assembly().owner().physics().state(v.rig().hull());
               Vec3 seat = Bmp2Spec.SEATS.get(0);
               Vec3 burst = hull.worldPoint(new Vec3(seat.x(), 3.8, seat.z() - 0.3));
               BlockPos block = BlockPos.containing(burst.x(), burst.y(), burst.z() + 0.5);
               place(h, block);
               MountedWeapons.testRound(
                  launcher,
                  shooter,
                  HumveeWeaponSystem.Weapon.MK19,
                  new Vec3(burst.x(), block.getY() + 0.5, block.getZ() - 5),
                  new Vec3(0.0, 0.0, 200.0)
               );
            }

            h.runAfterDelay(20L, () -> {
               try {
                  float shutLoss = 200.0F - inShut.getHealth();
                  float openLoss = 200.0F - inOpen.getHealth();
                  System.out.println("IVF-CREW grenade over the BMP-2 driver's hatch: shut " + shutLoss + ", open " + openLoss);
                  h.assertTrue(openLoss > 4.0F, "The blast reaches the driver with his head out of the hatch: " + openLoss);
                  h.assertTrue(shutLoss < 0.1 * openLoss, "The shut hatch and the roof keep it from him: " + shutLoss + " against " + openLoss);
                  h.succeed();
               } finally {
                  launcher.discard();
                  shut.discard();
                  open.discard();
                  cleanUp(h);
               }
            });
         }
      );
   }

   private static DamageSource arrow(GameTestHelper h, Player shooter, Vec3 at, Vec3 direction) {
      Arrow arrow = new Arrow(h.getLevel(), at.x(), at.y(), at.z());
      arrow.setDeltaMovement(ForgeGeometry.minecraft(direction.normalized().multiply(3.0)));
      return h.getLevel().damageSources().arrow(arrow, shooter);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-crew-arrow"
   )
   public static void anArrowReachesTheCrewOnlyThroughAnOpening(GameTestHelper h) {
      int y = altitude(h);
      Player shooter = h.makeMockPlayer();
      HumveeEntity shut = humvee(h, HumveeVariant.M1114, 6, y);
      HumveeEntity open = humvee(h, HumveeVariant.M1114, 20, y);
      Bmp2Entity hatchShut = bmp2(h, 34, y);
      Bmp2Entity hatchOpen = bmp2(h, 48, y);
      int seat = 1;
      String door = HumveeVariant.M1114.seatPanel(seat);
      List<Player> riders = List.of(rider(h), rider(h), rider(h), rider(h));
      h.assertTrue(
         shut.mount(riders.get(0), seat) && open.mount(riders.get(1), seat) && hatchShut.mount(riders.get(2), 0) && hatchOpen.mount(riders.get(3), 0),
         "Everybody gets in"
      );
      shut.rig().setDoor(door, false);
      open.rig().setDoor(door, true);
      hatchOpen.toggleSeatHatch(riders.get(3));
      h.runAfterDelay(
         90L,
         () -> {
            try {
               ArrayList<Float> losses = new ArrayList<>();

               for (int i = 0; i < 2; i++) {
                  HumveeEntity v = i == 0 ? shut : open;
                  Player r = riders.get(i);
                  BodyState root = VehicleWorld.get(h.getLevel()).root(v);
                  Vec3 inward = root.rotation().rotate(new Vec3(-Math.signum(v.variant().seats().get(seat).x()), 0.0, 0.0));
                  Vec3 at = ForgeGeometry.physics(r.getBoundingBox().getCenter()).subtract(inward.multiply(0.35));
                  float before = r.getHealth();
                  r.hurt(arrow(h, shooter, at, inward), 8.0F);
                  losses.add(before - r.getHealth());
               }

               for (int i = 0; i < 2; i++) {
                  Bmp2Entity v = i == 0 ? hatchShut : hatchOpen;
                  Player r = riders.get(2 + i);
                  BodyState hull = v.assembly().owner().physics().state(v.rig().hull());
                  Vec3 down = hull.rotation().rotate(new Vec3(0.0, -1.0, 0.0));
                  Vec3 at = hull.worldPoint(Bmp2Spec.SEATS.get(0).add(new Vec3(0.0, 3.0, 0.0)));
                  float before = r.getHealth();
                  v.hurt(arrow(h, shooter, at, down), 8.0F);
                  losses.add(before - r.getHealth());
               }

               System.out
                  .println(
                     "IVF-CREW arrows: shut door "
                        + losses.get(0)
                        + ", open door "
                        + losses.get(1)
                        + ", shut hatch "
                        + losses.get(2)
                        + ", open hatch "
                        + losses.get(3)
                  );
               h.assertTrue(losses.get(0) == 0.0F && losses.get(1) > 4.0F, "The arrow hits the passenger only through the open door: " + losses);
               h.assertTrue(losses.get(2) == 0.0F && losses.get(3) > 4.0F, "The arrow goes on to the driver only through the open hatch: " + losses);
               h.succeed();
            } finally {
               for (Entity v : List.of(shut, open, hatchShut, hatchOpen)) {
                  v.discard();
               }

               cleanUp(h);
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-crew-tnt"
   )
   public static void tntBesideAShutBmp2IsMostlyStoppedByTheHull(GameTestHelper h) {
      int y = altitude(h);
      Bmp2Entity v = bmp2(h, 6, y);
      Player inside = rider(h);
      Player outside = rider(h);
      outside.setNoGravity(true);
      int seat = 4;
      h.assertTrue(v.mount(inside, seat), "A rifleman gets in the back");
      h.runAfterDelay(
         80L,
         () -> {
            BodyState hull = v.assembly().owner().physics().state(v.rig().hull());
            Vec3 hip = Bmp2Spec.SEATS.get(seat);
            Vec3 charge = hull.worldPoint(new Vec3(Math.signum(hip.x()) * 3.6, 1.1, hip.z()));
            Vec3 offset = ForgeGeometry.physics(inside.position()).subtract(charge);
            Vec3 away = charge.add(new Vec3(0.0, 30.0, 0.0));
            Vec3 feet = away.add(offset);
            outside.setPos(feet.x(), feet.y(), feet.z());
            float in = inside.getHealth();
            float out = outside.getHealth();
            h.getLevel().explode(null, charge.x(), charge.y(), charge.z(), 4.0F, ExplosionInteraction.NONE);
            h.getLevel().explode(null, away.x(), away.y(), away.z(), 4.0F, ExplosionInteraction.NONE);

            try {
               float insideLoss = in - inside.getHealth();
               float outsideLoss = out - outside.getHealth();
               System.out
                  .println(
                     "IVF-CREW TNT beside the BMP-2: inside "
                        + insideLoss
                        + ", in the open "
                        + outsideLoss
                        + ", hull share "
                        + CrewProtection.blastShare(inside, charge)
                  );
               h.assertTrue(outsideLoss > 10.0F, "TNT at that distance hurts a man in the open: " + outsideLoss);
               h.assertTrue(insideLoss < 0.15 * outsideLoss, "The hull takes most of it: " + insideLoss + " against " + outsideLoss);
               h.succeed();
            } finally {
               v.discard();
               outside.discard();
               cleanUp(h);
            }
         }
      );
   }

   static {
      ArrayList<Vec3> list = new ArrayList<>();

      for (int x = -1; x <= 1; x++) {
         for (int y = -1; y <= 1; y++) {
            for (int z = -1; z <= 1; z++) {
               if (x != 0 || y != 0 || z != 0) {
                  list.add(new Vec3(x, y, z).normalized());
               }
            }
         }
      }

      DIRECTIONS = list.toArray(Vec3[]::new);
   }
}
