package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.KitEffects;
import ivf.forge.vehicle.Kitted;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleExplosions;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveePicker;
import ivf.humvee.VehicleCatalog;
import ivf.humvee.VehicleKit;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class KitGameTests {
   private static final String STATIC = "ivf-kits-hl";
   private static final String STAGE = "ivf-kits-dh";
   private static final double LEFT = -4.5;
   private static final double RIGHT = 5.5;
   private static final int GROUP = 5;

   private KitGameTests() {
   }

   private static Vec3 floor(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 8, 6));
      return new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
   }

   private static Entity spawn(GameTestHelper h, String modelId, List<String> kits, double dx) {
      h.assertTrue(dx >= -4.5 && dx <= 5.5, "A kit test's vehicle stays inside its own structure: " + dx);
      Vec3 at = floor(h);
      Entity e = IvfFleetApi.spawn(h.getLevel(), modelId, null, kits, at.x() + dx, at.y(), at.z(), 0.0F, null);
      h.assertTrue(e != null, "The API spawns " + modelId);
      return e;
   }

   private static int count(Player player, Item item) {
      int n = 0;

      for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
         if (player.getInventory().getItem(i).is(item)) {
            n += player.getInventory().getItem(i).getCount();
         }
      }

      return n;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-kits-hl"
   )
   public static void aTanksKitsGoOnByTheirItemsOnePerSlotComeOffWithTheWrenchAndAreSaved(GameTestHelper h) {
      Bmp2Entity tank = (Bmp2Entity)spawn(h, TrackedSpec.T72A.modelId(), null, 0.0);
      ServerLevel level = h.getLevel();

      try {
         Player player = h.makeMockPlayer();
         player.getAbilities().instabuild = false;
         h.assertTrue(
            tank.kits().isEmpty() && tank.fittingKits().equals(VehicleKit.forFamily("t72:t72a")), "A new T-72A has none of its kits on: " + tank.fittingKits()
         );
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VehicleRegistry.kitItem(VehicleKit.SLAT), 2));
         h.assertTrue(
            tank.interact(player, InteractionHand.MAIN_HAND).consumesAction() && tank.kits().equals(List.of(VehicleKit.SLAT)) && player.getMainHandItem().getCount() == 1,
            "The side screens go on and one item is used up"
         );
         tank.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(tank.kits().size() == 1 && player.getMainHandItem().getCount() == 1, "Not twice");
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VehicleRegistry.kitItem(VehicleKit.CAGE_BOX)));
         tank.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(tank.kits().equals(List.of(VehicleKit.SLAT, VehicleKit.CAGE_BOX)) && player.getMainHandItem().isEmpty(), "The box cope cage goes on");
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VehicleRegistry.kitItem(VehicleKit.CAGE_ROOF)));
         tank.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(
            tank.kits().equals(List.of(VehicleKit.SLAT, VehicleKit.CAGE_BOX)) && player.getMainHandItem().getCount() == 1,
            "The roof cope cage has no place: the box one takes its slot"
         );
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VehicleRegistry.kitItem(VehicleKit.TENT)));
         tank.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(tank.kits().size() == 2 && player.getMainHandItem().getCount() == 1, "A truck's tent does not fit a tank");
         CompoundTag saved = IvfFleetApi.save(tank);
         h.assertTrue(
            saved.getList("IvfKits", 8).size() == 2 && IvfFleetApi.kitIds(tank).equals(new LinkedHashSet<>(List.of("slat", "cage_box"))),
            "The saved state lists the kits: " + saved
         );
         CompoundTag tag = tank.saveWithoutId(new CompoundTag());
         tag.putUUID("UUID", UUID.randomUUID());
         Bmp2Entity loaded = new Bmp2Entity(VehicleRegistry.tracked(TrackedSpec.T72A), level, TrackedSpec.T72A);
         loaded.load(tag);
         h.assertTrue(loaded.kits().equals(List.of(VehicleKit.SLAT, VehicleKit.CAGE_BOX)), "The entity's own save keeps them");
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
         DamageSource attack = level.damageSources().playerAttack(player);
         int cages = count(player, VehicleRegistry.kitItem(VehicleKit.CAGE_BOX));
         h.assertTrue(
            tank.hurt(attack, 1.0F)
               && tank.kits().equals(List.of(VehicleKit.SLAT))
               && count(player, VehicleRegistry.kitItem(VehicleKit.CAGE_BOX)) == cages + 1,
            "The wrench takes the cope cage off and gives it back"
         );
         h.assertTrue(tank.hurt(attack, 1.0F) && tank.kits().isEmpty(), "...then the screens");
         h.assertTrue(
            !tank.hurt(attack, 1.0F) && !tank.isRemoved() && tank.hullHealth() == tank.maxHull(),
            "With nothing on, a left click with the wrench does nothing"
         );
         IvfFleetApi.setKits(tank, List.of("cage_roof", "cage_box", "foliage", "nonsense", "tent"));
         h.assertTrue(IvfFleetApi.kitIds(tank).equals(new LinkedHashSet<>(List.of("foliage", "cage_roof"))), "setKits: " + IvfFleetApi.kitIds(tank));
         net.minecraft.world.phys.Vec3 at = tank.position();
         float yaw = tank.getYRot();
         tank.discard();
         Entity back = IvfFleetApi.spawn(level, TrackedSpec.T72A.modelId(), null, null, at.x, floor(h).y(), at.z, yaw, saved);

         try {
            h.assertTrue(
               back instanceof Bmp2Entity b && b.kits().equals(List.of(VehicleKit.SLAT, VehicleKit.CAGE_BOX)), "The kits come back with the vehicle: " + back
            );
         } finally {
            if (back != null) {
               back.discard();
            }
         }

         h.succeed();
      } finally {
         tank.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-kits-hl"
   )
   public static void theFirstRoundOfTheMainGunBlowsTheMuzzleCoverOff(GameTestHelper h) {
      Bmp2Entity tank = (Bmp2Entity)spawn(h, TrackedSpec.T72AV.modelId(), List.of("muzzle_cover", "snorkel"), 0.0);
      FakePlayer gunner = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "ivf-kit-gunner"));

      try {
         h.assertTrue(tank.kits().equals(List.of(VehicleKit.SNORKEL, VehicleKit.MUZZLE_COVER)), "Snorkel and cover on: " + tank.kits());
         h.assertTrue(tank.mount(gunner, tank.gunnerSeat()), "The gunner takes his seat");
         long[] seq = new long[]{1L};
         tank.control(
            gunner,
            new TrackedNetwork.Controls(
               tank.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 2.0F, false, Bmp2Weapons.Ammo.PKT.ordinal(), false
            )
         );
         tank.control(gunner, new TrackedNetwork.Controls(tank.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 2.0F, true, -1, false));
         tank.tick();
         h.assertTrue(tank.kits().contains(VehicleKit.MUZZLE_COVER), "The coaxial machine gun does not touch it");
         tank.control(
            gunner,
            new TrackedNetwork.Controls(
               tank.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 2.0F, false, Bmp2Weapons.Ammo.HE_125.ordinal(), false
            )
         );
         tank.control(gunner, new TrackedNetwork.Controls(tank.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 2.0F, true, -1, false));
         tank.tick();
         h.assertTrue(tank.weapons().rounds(Bmp2Weapons.Ammo.HE_125) == tank.weapons().capacity(Bmp2Weapons.Ammo.HE_125) - 1, "The 125 mm round leaves");
         h.assertTrue(tank.kits().equals(List.of(VehicleKit.SNORKEL)), "...and the cover is gone: " + tank.kits());
         MountedWeapons.dropRounds(tank);
         h.succeed();
      } finally {
         gunner.stopRiding();
         tank.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-kits-hl"
   )
   public static void theKitsMassRidesOnTheHull(GameTestHelper h) {
      kitMass(h, "humvee:m1167", List.of(VehicleKit.KUSTAR, VehicleKit.BOX));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-kits-hl"
   )
   public static void theKitsMassRidesOnATanksHull(GameTestHelper h) {
      kitMass(h, TrackedSpec.CV9035.modelId(), List.of(VehicleKit.SLAT, VehicleKit.MANGAL, VehicleKit.ARMOR));
   }

   private static void kitMass(GameTestHelper h, String modelId, List<VehicleKit> kits) {
      Entity e = spawn(h, modelId, List.of(), 0.0);
      PhysicsWorld world = VehicleWorld.get(h.getLevel()).physics();
      Kitted kitted = (Kitted)e;
      Supplier<BodyHandle> body = () -> e instanceof HumveeEntity v ? v.rig().car().chassis() : ((Bmp2Entity)e).rig().hull();

      try {
         double bare = world.definition(body.get()).mass().mass();
         double bareY = world.definition(body.get()).mass().center().y();
         kitted.setKits(kits);
         double expected = kits.stream().mapToDouble(k -> k.fit(kitted.kitKey()).orElseThrow().massKg()).sum();
         h.runAfterDelay(
            2L,
            () -> {
               try {
                  MassProperties now = world.definition(body.get()).mass();
                  h.assertTrue(
                     Math.abs(KitEffects.massOn(e) - expected) < 1.0E-6 && Math.abs(now.mass() - bare - expected) < 0.001,
                     modelId + " carries its kits' " + expected + " kg: " + KitEffects.massOn(e) + ", " + bare + " -> " + now.mass()
                  );
                  double[] m = KitEffects.mass(kitted.kitKey(), kitted.kitMask(), KitEffects.models(e), KitEffects.ring(e));
                  h.assertTrue(
                     m != null && Math.abs(m[0] - expected) < 1.0E-9 && (now.center().y() - bareY) * (m[2] - bareY) >= 0.0,
                     modelId + ": the centre of mass moves toward the kits: " + Arrays.toString(m) + ", " + bareY + " -> " + now.center().y()
                  );
                  kitted.setKits(List.of());
                  h.runAfterDelay(
                     2L,
                     () -> {
                        try {
                           h.assertTrue(
                              KitEffects.massOn(e) == 0.0 && Math.abs(world.definition(body.get()).mass().mass() - bare) < 0.001,
                              modelId + ": taken off, the mass is gone"
                           );
                           h.succeed();
                        } finally {
                           e.discard();
                        }
                     }
                  );
               } catch (Error | RuntimeException var14) {
                  e.discard();
                  throw var14;
               }
            }
         );
      } catch (Error | RuntimeException var13) {
         e.discard();
         throw var13;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-kits-hl"
   )
   public static void aRoundMeetsTheKitBeforeTheHullAndAJetLosesMoreThanABullet(GameTestHelper h) {
      HumveeEntity btr = (HumveeEntity)spawn(h, "btr80:btr80up", List.of("slat"), 0.0);
      HumveeEntity bare = (HumveeEntity)spawn(h, "btr80:btr80up", List.of(), 5.5);
      Bmp2Entity bmp = (Bmp2Entity)spawn(h, TrackedSpec.BMP2.modelId(), List.of("slat"), -4.5);

      try {
         VehicleWorld manager = VehicleWorld.get(h.getLevel());
         Function<HumveeEntity, List<HumveePicker.BallisticHit>> side = v -> {
            BodyState rx = manager.root(v);
            return manager.ballistic(v, rx.worldPoint(new Vec3(6.0, -0.1, 1.0)), rx.worldPoint(new Vec3(0.0, -0.1, 1.0)));
         };
         List<HumveePicker.BallisticHit> hits = side.apply(btr).stream().filter(x -> !x.startedInside()).toList();
         h.assertTrue(!hits.isEmpty() && hits.get(0).kit() && hits.get(0).internal() && hits.get(0).part() == null, "The grille is the first layer: " + hits);
         VehicleKit.Protection p = VehicleKit.SLAT.protection();
         HumveePicker.BallisticHit grille = hits.get(0);
         h.assertTrue(
            Math.abs(grille.thicknessFor(ArmorBallistics.Kind.KINETIC) - p.rawKineticMm()) < 1.0E-9
               && Math.abs(grille.thicknessFor(ArmorBallistics.Kind.HEAT) - p.rawHeatMm()) < 1.0E-9
               && p.heatMm() >= 25.0 * p.kineticMm(),
            "A jet loses " + p.heatMm() + " mm on it, a bullet " + p.kineticMm()
         );
         h.assertTrue(hits.stream().anyMatch(x -> !x.kit()), "The hull is still behind it");
         h.assertTrue(side.apply(bare).stream().noneMatch(HumveePicker.BallisticHit::kit), "Without the grilles there is none");
         BodyState r = manager.root(btr);
         h.assertTrue(
            manager.ballistic(btr, r.worldPoint(new Vec3(0.0, 6.0, 1.0)), r.worldPoint(new Vec3(0.0, 0.0, 1.0)))
               .stream()
               .noneMatch(HumveePicker.BallisticHit::kit),
            "From above the grilles are not in the way"
         );
         BodyState hull = bmp.hullPose();
         List<TrackedBallistics.Hit> tracked = bmp.assembly()
            .ballistics()
            .cast(hull.worldPoint(new Vec3(-6.0, 1.5, 1.0)), hull.worldPoint(new Vec3(0.0, 1.5, 1.0)))
            .stream()
            .filter(x -> !x.startedInside())
            .toList();
         h.assertTrue(
            !tracked.isEmpty()
               && tracked.get(0).layer().contains("/kit/")
               && tracked.get(0).fitting()
               && !tracked.get(0).envelope()
               && tracked.get(0).module() == TrackedBallistics.Module.STRUCTURE
               && tracked.get(0).heatMm() > tracked.get(0).thicknessMm() * 20.0,
            "The screen is the first layer of the BMP-2's side: " + tracked
         );
         h.succeed();
      } finally {
         btr.discard();
         bare.discard();
         bmp.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-kits-hl"
   )
   public static void aBlastOnTheCoveredSideIsWeaker(GameTestHelper h) {
      Bmp2Entity caged = (Bmp2Entity)spawn(h, TrackedSpec.BMP2.modelId(), List.of("slat"), 0.0);
      Bmp2Entity bare = (Bmp2Entity)spawn(h, TrackedSpec.BMP2.modelId(), List.of(), 5.5);
      HumveeEntity humvee = (HumveeEntity)spawn(h, "humvee:m1167", List.of("kustar"), -4.5);
      ArrayList<String> lines = new ArrayList<>();
      Consumer<String> before = VehicleExplosions.applied;
      VehicleExplosions.applied = lines::add;

      try {
         Vec3 local = new Vec3(-2.3, 1.4, 1.0);
         h.assertTrue(
            Math.abs(KitEffects.blastFactor(caged, caged.hullPose().worldPoint(local)) - VehicleKit.SLAT.protection().blastFactor()) < 1.0E-9,
            "The screens leave " + VehicleKit.SLAT.protection().blastFactor() + " of a blast at their side"
         );
         h.assertTrue(KitEffects.blastFactor(bare, bare.hullPose().worldPoint(local)) == 1.0, "Without them, all of it");
         h.assertTrue(
            KitEffects.blastFactor(caged, caged.hullPose().worldPoint(new Vec3(0.0, 1.0, -6.0))) == 1.0,
            "Behind the vehicle, where it has no screen, all of it"
         );
         DamageSource source = h.getLevel().damageSources().generic();
         VehicleExplosions.blast(caged, caged.hullPose().worldPoint(local), 3.0, source);
         VehicleExplosions.blast(bare, bare.hullPose().worldPoint(local), 3.0, source);
         double cagedWear = 0.0;
         double bareWear = 0.0;

         for (TrackedBallistics.Module m : TrackedBallistics.Module.values()) {
            cagedWear += caged.moduleDamage(m);
            bareWear += bare.moduleDamage(m);
         }

         h.assertTrue(
            bareWear > 0.0 && cagedWear < bareWear * 0.8 && caged.hullHealth() >= bare.hullHealth(),
            "The screened BMP-2 takes less: " + cagedWear + " vs " + bareWear + ", hull " + caged.hullHealth() + " vs " + bare.hullHealth() + "; " + lines
         );
         h.assertTrue(lines.stream().anyMatch(l -> l.startsWith("kits x0.50")), "The blast log names the kits' share: " + lines);
         BodyState root = VehicleWorld.get(h.getLevel()).root(humvee);
         h.assertTrue(
            KitEffects.blastFactor(humvee, root.worldPoint(new Vec3(1.8, 1.0, 0.5))) < 1.0
               && KitEffects.blastFactor(humvee, root.worldPoint(new Vec3(-2.5, 0.3, -1.0))) == 1.0,
            "The Humvee's cage covers its doors, not the rear quarter low down"
         );
         h.succeed();
      } finally {
         VehicleExplosions.applied = before;
         caged.discard();
         bare.discard();
         humvee.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1400,
      batch = "ivf-kits-dh"
   )
   public static void everyExhibitStandsUprightOnTheHangarStage(GameTestHelper h) {
      List<String> ids = IvfFleetApi.modelIds().stream().filter(id -> IvfFleetApi.tracked(id) || VehicleCatalog.modelIds().contains(id)).toList();
      BlockPos p = VehicleTestTerrain.track(h, 30, 0, false, 20);
      ArrayList<String> report = new ArrayList<>();
      VehicleTestTerrain.whenReady(h, () -> stage(h, p, ids, 0, report));
   }

   private static void stage(GameTestHelper h, BlockPos p, List<String> ids, int from, List<String> report) {
      ServerLevel level = h.getLevel();
      LinkedHashMap<String, Entity> shown = new LinkedHashMap<>();
      HashMap<String, Vec3> spawnedAt = new HashMap<>();
      if (from >= ids.size()) {
         LoggerFactory.getLogger(KitGameTests.class).info("Exhibits (tilt degrees, settled by): {}", report);
         VehicleTestTerrain.release();
         h.succeed();
      } else {
         try {
            for (int i = from; i < Math.min(ids.size(), from + 5); i++) {
               String id = ids.get(i);
               double x = p.getX() + 0.5 + ((i - from) % 3 - 1) * 13;
               double z = p.getZ() + 0.5 + (i - from) / 3 * 14;
               List<String> kits = IvfFleetApi.kitIds(id).stream().filter(k -> !k.equals("cage_roof") && !k.equals("foliage") && !k.equals("logs")).toList();
               Entity e = IvfFleetApi.spawn(level, id, null, kits, x, p.getY(), z, 0.0F, null);
               h.assertTrue(e != null, "The stage has room for " + id);
               IvfFleetApi.setDisplayMode(e, true);
               shown.put(id, e);
            }
         } catch (Error | RuntimeException var16) {
            shown.values().forEach(Entity::discard);
            VehicleTestTerrain.release();
            throw var16;
         }

         h.runAfterDelay(2L, () -> {
            for (Entry<String, Entity> ex : shown.entrySet()) {
               spawnedAt.put(ex.getKey(), pose(h, ex.getValue()).position());
            }
         });
         h.runAfterDelay(
            75L,
            () -> {
               try {
                  VehicleWorld manager = VehicleWorld.get(level);

                  for (Entry<String, Entity> entry : shown.entrySet()) {
                     Entity ex = entry.getValue();
                     String idx = entry.getKey();
                     h.assertTrue(!ex.isRemoved(), idx + " is still there");
                     BodyState pose = pose(h, ex);
                     boolean held = ex instanceof HumveeEntity v ? manager.held(v) && v.displayFrozen() : ((Bmp2Entity)ex).displayFrozen();
                     Vec3 up = pose.rotation().rotate(Vec3.Y);
                     double tilt = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, up.y()))));
                     double settled = pose.position().subtract(spawnedAt.get(idx)).length();
                     report.add(idx + " " + String.format(Locale.ROOT, "%.2f/%.3f", tilt, settled));
                     h.assertTrue(held, idx + ": the exhibit is held");
                     h.assertTrue(settled > 2.0E-4, idx + ": the physics settled it on the stage before it was held (" + settled + " m)");
                     h.assertTrue(tilt < 3.0, idx + ": upright, " + String.format(Locale.ROOT, "%.2f", tilt) + " degrees off");
                     if (ex instanceof HumveeEntity vx && vx.rig().bike() != null) {
                        h.assertTrue(
                           Math.abs(Math.toDegrees(vx.rig().bike().lean())) < 1.5 && !vx.rig().bike().standWanted(),
                           idx + ": straight on its wheels, the stand up: lean " + Math.toDegrees(vx.rig().bike().lean())
                        );
                     }

                     if (ex instanceof Kitted k) {
                        h.assertTrue(
                           k.kits().size()
                              == IvfFleetApi.kitIds(idx).stream().filter(xx -> !xx.equals("cage_roof") && !xx.equals("foliage") && !xx.equals("logs")).count(),
                           idx + ": it wears its kits on the stage: " + k.kits()
                        );
                     }
                  }
               } catch (Error | RuntimeException var21) {
                  shown.values().forEach(Entity::discard);
                  VehicleTestTerrain.release();
                  throw var21;
               }

               shown.values().forEach(Entity::discard);
               h.runAfterDelay(2L, () -> stage(h, p, ids, from + 5, report));
            }
         );
      }
   }

   private static BodyState pose(GameTestHelper h, Entity e) {
      return e instanceof HumveeEntity v ? VehicleWorld.get(h.getLevel()).root(v) : ((Bmp2Entity)e).hullPose();
   }
}
