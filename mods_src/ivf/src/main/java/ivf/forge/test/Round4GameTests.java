package ivf.forge.test;

import com.mojang.datafixers.util.Either;
import ivf.forge.ForgeGeometry;
import ivf.forge.client.ChaseMath;
import ivf.forge.client.FlipAutoHold;
import ivf.forge.client.HitPanelLayout;
import ivf.forge.test.fakec4.api.collision.C4OBBAttachmentPose;
import ivf.forge.test.fakec4.api.collision.C4OBBCollisionProviders;
import ivf.forge.test.fakec4.api.collision.C4OBBHit;
import ivf.forge.vehicle.C4Compat;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeSpec;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.M939Spec;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.vehicle.WheelMount;
import ivf.physics.vehicle.WheeledVehicle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.function.IntConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Holder.Kind;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class Round4GameTests {
   private static final String BATCH = "ivf-flipback-u";

   private Round4GameTests() {
   }

   private static BlockPos floor(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 3, 6));
      ServerLevel level = h.getLevel();

      for (int x = -6; x <= 6; x++) {
         for (int z = -6; z <= 6; z++) {
            for (int y = 0; y < 9; y++) {
               level.setBlockAndUpdate(p.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }

            level.setBlockAndUpdate(p.offset(x, -1, z), Blocks.STONE.defaultBlockState());
         }
      }

      return p;
   }

   private static void clearAbove(Level level, BlockPos p) {
      for (int x = -6; x <= 6; x++) {
         for (int z = -6; z <= 6; z++) {
            for (int y = 0; y <= 8; y++) {
               BlockPos pos = p.offset(x, y, z);
               if (!level.getBlockState(pos).isAir()) {
                  level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
               }
            }
         }
      }
   }

   private static void giveBack(Level level, BlockPos p) {
      for (int x = -6; x <= 6; x++) {
         for (int z = -6; z <= 6; z++) {
            for (int y = 0; y <= 8; y++) {
               level.setBlockAndUpdate(p.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }

            level.setBlockAndUpdate(p.offset(x, -1, z), Blocks.AIR.defaultBlockState());
         }
      }
   }

   private static Vec3 mc(ivf.physics.math.Vec3 v) {
      return new Vec3(v.x(), v.y(), v.z());
   }

   private static void ensure(boolean ok, Supplier<String> message) {
      if (!ok) {
         throw new GameTestAssertException(message.get());
      }
   }

   private static void settled(GameTestHelper h, BlockPos p, HumveeEntity vehicle, Runnable body) {
      h.runAfterDelay(50L, () -> {
         try {
            clearAbove(h.getLevel(), p);
            h.runAfterDelay(6L, () -> {
               try {
                  body.run();
               } catch (Error | RuntimeException var5x) {
                  dispose(h, p, vehicle);
                  throw var5x;
               }
            });
         } catch (Error | RuntimeException var5) {
            dispose(h, p, vehicle);
            throw var5;
         }
      });
   }

   private static void dispose(GameTestHelper h, BlockPos p, HumveeEntity vehicle) {
      if (vehicle != null && !vehicle.isRemoved()) {
         vehicle.discard();
      }

      giveBack(h.getLevel(), p);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-flipback-u"
   )
   public static void aDestroyedVehicleExplodesWithoutBreakingAnyBlockWhileTheSameExplosionOfTheGameDoes(GameTestHelper h) {
      BlockPos p = floor(h);
      ServerLevel level = h.getLevel();
      MinecraftServer server = level.getServer();
      BooleanValue rule = (BooleanValue)level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
      boolean griefing = rule.get();
      rule.set(true, server);
      HumveeEntity vehicle = HumveeEntity.spawn(
         level, p.getX() + 0.5 - 3.0, p.getY() + 0.06 + 0.1, p.getZ() + 0.5 - 3.0, 0.0F, HumveeVariant.TOYOTA, HumveeLivery.GREEN
      );
      h.assertTrue(vehicle != null, "The pickup must spawn on a clear floor");
      settled(
         h,
         p,
         vehicle,
         () -> {
            try {
               List<Block> weak = List.of(Blocks.DIRT, Blocks.GLASS, Blocks.OAK_LEAVES, Blocks.SAND, Blocks.COBWEB);
               ArrayList<BlockPos> around = new ArrayList<>();
               ArrayList<BlockPos> control = new ArrayList<>();
               BlockPos centre = new BlockPos(p.getX() - 3, p.getY() + 1, p.getZ() - 3);
               BlockPos other = new BlockPos(p.getX() + 3, p.getY() + 1, p.getZ() + 3);
               int i = 0;

               for (int dx = -4; dx <= 4; dx++) {
                  for (int dz = -4; dz <= 4; dz++) {
                     for (int dy = 0; dy <= 1; dy++) {
                        double d = Math.hypot(dx, dz);
                        if (!(d < 2.6) && !(d > 4.2)) {
                           BlockState block = weak.get(i++ % weak.size()).defaultBlockState();
                           BlockPos a = centre.offset(dx, dy - 1, dz);
                           BlockPos b = other.offset(dx, dy - 1, dz);
                           if (Math.abs(dx) >= 2 || Math.abs(dz) >= 4) {
                              level.setBlockAndUpdate(a, block);
                              around.add(a);
                              level.setBlockAndUpdate(b, block);
                              control.add(b);
                           }
                        }
                     }
                  }
               }

               ensure(around.size() > 10, () -> "The test ring has blocks: " + around.size());
               HashMap<BlockPos, BlockState> before = new HashMap<>();

               for (BlockPos pos : around) {
                  before.put(pos, level.getBlockState(pos));
               }

               for (BlockPos pos : control) {
                  before.put(pos, level.getBlockState(pos));
               }

               level.explode(null, other.getX() + 0.5, other.getY() + 1.0, other.getZ() + 0.5, 2.5F, ExplosionInteraction.MOB);
               long broken = control.stream().filter(posx -> level.getBlockState(posx) != before.get(posx)).count();
               ensure(broken > 0L, () -> "The control explosion breaks blocks around it (otherwise this test proves nothing): " + broken);
               Player driver = h.makeMockPlayer();
               vehicle.mount(driver, 0);
               vehicle.applyWeaponDamage(1000.0F, level.damageSources().generic());
               ensure(vehicle.isRemoved(), () -> "The pickup is destroyed");
               long lost = around.stream().filter(posx -> level.getBlockState(posx) != before.get(posx)).count();
               ensure(
                  lost == 0L,
                  () -> "A destroyed vehicle breaks no block: "
                     + lost
                     + " of "
                     + around.size()
                     + " are gone (the same blast as the game's mob explosion broke "
                     + broken
                     + " of "
                     + control.size()
                     + ")"
               );
               giveBack(level, p);
               h.succeed();
            } finally {
               rule.set(griefing, server);
               dispose(h, p, vehicle);
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-flipback-u"
   )
   public static void aMountedGrenadeBreaksNoBlockWhateverTheMobGriefingRule(GameTestHelper h) {
      BlockPos p = floor(h);
      ServerLevel level = h.getLevel();
      MinecraftServer server = level.getServer();
      BooleanValue rule = (BooleanValue)level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
      boolean griefing = rule.get();
      rule.set(true, server);
      HumveeEntity launcher = HumveeEntity.spawn(
         level, p.getX() + 0.5, p.getY() + 0.036283750000000003 + 0.1, p.getZ() + 0.5 - 4.5, 0.0F, HumveeVariant.M1167_MK19, HumveeLivery.GREEN
      );
      h.assertTrue(launcher != null, "The launcher must spawn on a clear floor");
      settled(
         h,
         p,
         launcher,
         () -> {
            try {
               Player shooter = h.makeMockPlayer();
               List<Block> weak = List.of(Blocks.DIRT, Blocks.GLASS, Blocks.TERRACOTTA);
               ArrayList<BlockPos> wall = new ArrayList<>();
               HashMap<BlockPos, BlockState> before = new HashMap<>();
               int i = 0;

               for (int x = -2; x <= 2; x++) {
                  for (int y = 0; y <= 2; y++) {
                     BlockPos pos = p.offset(x, y, 4);
                     BlockState state = weak.get(i++ % weak.size()).defaultBlockState();
                     level.setBlockAndUpdate(pos, state);
                     wall.add(pos);
                     before.put(pos, state);
                  }
               }

               Cow cow = (Cow)EntityType.COW.create(level);
               cow.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 3.0);
               cow.setNoGravity(true);
               cow.setNoAi(true);
               level.addFreshEntity(cow);
               float health = cow.getHealth();

               for (int shot = 0; shot < 3; shot++) {
                  MountedWeapons.testRound(
                     launcher,
                     shooter,
                     HumveeWeaponSystem.Weapon.MK19,
                     new ivf.physics.math.Vec3(p.getX() + 0.5, p.getY() + 1.2, p.getZ() - 1.5),
                     ivf.physics.math.Vec3.Z.multiply(80.0)
                  );
               }

               h.runAfterDelay(
                  80L,
                  () -> {
                     try {
                        long lost = wall.stream().filter(pos -> level.getBlockState(pos) != before.get(pos)).count();
                        ensure(lost == 0L, () -> "A grenade breaks no block: " + lost + " of " + wall.size() + " are gone");
                        ensure(
                           cow.getHealth() < health || !cow.isAlive(),
                           () -> "The grenades did explode (the cow in front of the wall was hurt): " + health + " -> " + cow.getHealth()
                        );
                        cow.discard();
                        rule.set(griefing, server);
                        dispose(h, p, launcher);
                        h.succeed();
                     } catch (Error | RuntimeException var13x) {
                        cow.discard();
                        rule.set(griefing, server);
                        dispose(h, p, launcher);
                        throw var13x;
                     }
                  }
               );
            } catch (Error | RuntimeException var16) {
               rule.set(griefing, server);
               dispose(h, p, launcher);
               throw var16;
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20,
      batch = "ivf-flipback-u"
   )
   public static void theChaseCameraSitsFurtherBehindALongerFasterVehicleAndEasesAnglesTheShortWay(GameTestHelper h) {
      double humvee = ChaseMath.distance(4.7, 0.0);
      double truck = ChaseMath.distance(8.0, 0.0);
      double fast = ChaseMath.distance(4.7, 90.0);
      double absurd = ChaseMath.distance(4.7, 900.0);
      ensure(humvee >= 5.6 && humvee < 7.5, () -> "a Humvee's chase distance is about six metres: " + humvee);
      ensure(truck > humvee + 1.0, () -> "a long truck is followed further back: " + truck + " vs " + humvee);
      ensure(
         fast > humvee && absurd - humvee <= 0.500000001 && absurd >= fast,
         () -> "speed adds a little distance, up to half a metre and no more: " + (fast - humvee) + " / " + (absurd - humvee)
      );
      double across = ChaseMath.smoothAngle(3.0, -3.0, 0.5, false);
      ensure(
         Math.abs(across) > 3.0 && Math.abs(Math.abs(across) - Math.PI) < 0.2,
         () -> "from 3.0 to -3.0 rad the camera swings through pi, the short way round: " + across
      );
      ensure(
         ChaseMath.smoothAngle(1.0, 2.0, 1.0, false) == 2.0 && ChaseMath.smoothAngle(1.0, 2.0, 5.0, false) == 2.0,
         () -> "a fraction of one or more reaches the target and never overshoots it"
      );
      ensure(
         ChaseMath.smoothAngle(Double.NaN, 1.5, 0.1, false) == 1.5 && ChaseMath.smoothAngle(0.2, 1.5, 0.1, true) == 1.5,
         () -> "a first frame snaps to the target"
      );
      h.succeed();
   }

   private static Holder<DamageType> taczBullet() {
      final ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("tacz:bullet"));
      final DamageType type = new DamageType("bullet", 0.0F);
      return new Holder<DamageType>() {
         public DamageType value() {
            return type;
         }

         public boolean isBound() {
            return true;
         }

         public boolean is(ResourceLocation id) {
            return key.location().equals(id);
         }

         public boolean is(ResourceKey<DamageType> other) {
            return key.equals(other);
         }

         public boolean is(Predicate<ResourceKey<DamageType>> filter) {
            return filter.test(key);
         }

         public boolean is(TagKey<DamageType> tag) {
            return false;
         }

         public Stream<TagKey<DamageType>> tags() {
            return Stream.empty();
         }

         public Either<ResourceKey<DamageType>, DamageType> unwrap() {
            return Either.left(key);
         }

         public Optional<ResourceKey<DamageType>> unwrapKey() {
            return Optional.of(key);
         }

         public Kind kind() {
            return Kind.REFERENCE;
         }

         public boolean canSerializeIn(HolderOwner<DamageType> owner) {
            return true;
         }
      };
   }

   private static void shoot(GameTestHelper h, HumveeEntity vehicle, Vec3 from, Vec3 direction, float damage) {
      Player shooter = h.makeMockPlayer();
      shooter.setPos(from.x, from.y, from.z);
      Snowball bullet = (Snowball)EntityType.SNOWBALL.create(h.getLevel());
      bullet.setPos(from.x, from.y, from.z);
      bullet.setDeltaMovement(direction);
      vehicle.hurt(new DamageSource(taczBullet(), bullet, shooter), damage);
   }

   private static void bulletsDriveDoorAndWheel(GameTestHelper h, HumveeVariant variant, double rootGround) {
      BlockPos p = floor(h);
      ServerLevel level = h.getLevel();
      HumveeEntity vehicle = HumveeEntity.spawn(
         level, p.getX() + 0.5, p.getY() + rootGround + 0.1, p.getZ() + 0.5, 0.0F, variant, HumveeLivery.GREEN
      );
      h.assertTrue(vehicle != null, "The vehicle must spawn on a clear floor");
      settled(
         h,
         p,
         vehicle,
         () -> {
            try {
               VehicleWorld manager = VehicleWorld.get(level);
               HumveeRig rig = vehicle.rig();
               BodyState root = manager.root(vehicle);
               HumveeSpec.Panel panel = variant.panels().stream().filter(d -> d.mesh().equals("door_left")).findFirst().orElseThrow();
               ivf.physics.math.Vec3 doorPoint = new ivf.physics.math.Vec3(panel.pivot().x(), panel.pivot().y(), panel.pivot().z() - 0.5);
               Vec3 from = mc(root.worldPoint(doorPoint.add(new ivf.physics.math.Vec3(3.0, 0.0, 0.0))));
               Vec3 left = new Vec3(-1.5, 0.0, 0.0);
               HumveeDamage damage = vehicle.damageState();

               for (int i = 1; i <= 5; i++) {
                  shoot(h, vehicle, from, left, 7.0F);
                  int n = i;
                  ensure(
                     damage.bullets(HumveeDamage.Part.DOOR_LEFT) == 7 * n && !rig.detached("door_left") && !damage.broken(HumveeDamage.Part.DOOR_LEFT),
                     () -> variant
                        + ": after "
                        + n
                        + " rifle bullets the door has counted "
                        + damage.bullets(HumveeDamage.Part.DOOR_LEFT)
                        + " and still hangs: detached="
                        + rig.detached("door_left")
                  );
               }

               shoot(h, vehicle, from, left, 7.0F);
               ensure(
                  rig.detached("door_left") && damage.broken(HumveeDamage.Part.DOOR_LEFT), () -> variant + ": the sixth bullet takes the door off its hinge"
               );
               ensure(rig.debrisBodies().size() == 1, () -> variant + ": and the door is a loose body of its own: " + rig.debrisBodies().size());
               ensure(!rig.detached("door_right"), () -> variant + ": the other door stays");
               WheelMount wheel = HumveeSpec.definition("hub", variant).wheels().stream().filter(w -> w.id().equals("left-front")).findFirst().orElseThrow();
               Vec3 wheelFrom = mc(root.worldPoint(wheel.hub().add(new ivf.physics.math.Vec3(3.0, 0.0, 0.0))));
               HumveeDamage.Part part = HumveeDamage.Part.LEFT_FRONT;
               WheeledVehicle car = rig.car();
               WheeledVehicle.Wheel mount = car.wheels().stream().filter(w -> w.definition().id().equals("left-front")).findFirst().orElseThrow();
               shoot(h, vehicle, wheelFrom, left, 7.0F);
               ensure(
                  damage.bullets(part) == 7 && (damage.puncturedMask() & part.bit()) == 0 && car.flatDrop(mount) == 0.0,
                  () -> variant + ": one bullet leaves the tyre whole: " + damage.bullets(part) + " mask " + damage.puncturedMask()
               );

               for (int i = 2; i <= 11; i++) {
                  shoot(h, vehicle, wheelFrom, left, 7.0F);
               }

               ensure(
                  damage.bullets(part) == 77 && (damage.puncturedMask() & part.bit()) == 0 && !damage.broken(part) && car.flatDrop(mount) == 0.0,
                  () -> variant
                     + ": eleven rifle bullets (77 of the wheel's hit points) do not burst the tyre: "
                     + damage.bullets(part)
                     + " mask "
                     + damage.puncturedMask()
               );
               shoot(h, vehicle, wheelFrom, left, 7.0F);
               ensure(
                  (damage.puncturedMask() & part.bit()) != 0 && !damage.broken(part) && car.flatDrop(mount) > 0.05,
                  () -> variant
                     + ": the twelfth bullet takes it over the burst threshold, the tyre goes flat and the corner sinks: punctured "
                     + ((damage.puncturedMask() & part.bit()) != 0)
                     + " drop "
                     + car.flatDrop(mount)
               );

               for (int i = 13; i <= 28; i++) {
                  shoot(h, vehicle, wheelFrom, left, 7.0F);
               }

               ensure(!damage.broken(part), () -> variant + ": twenty-eight bullets do not take the wheel off yet: " + damage.bullets(part));
               shoot(h, vehicle, wheelFrom, left, 7.0F);
               ensure(
                  damage.broken(part) && !car.attached(mount) && rig.debrisBodies().size() == 2,
                  () -> variant
                     + ": the twenty-ninth (203 points of 200) breaks it off: broken "
                     + damage.broken(part)
                     + " attached "
                     + car.attached(mount)
                     + " loose bodies "
                     + rig.debrisBodies().size()
               );
               WheelMount right = HumveeSpec.definition("hub", variant).wheels().stream().filter(w -> w.id().equals("right-front")).findFirst().orElseThrow();
               shoot(h, vehicle, mc(root.worldPoint(right.hub().add(new ivf.physics.math.Vec3(-3.0, 0.0, 0.0)))), new Vec3(1.5, 0.0, 0.0), 7.0F);
               ensure(
                  damage.bullets(HumveeDamage.Part.RIGHT_FRONT) == 7 && (damage.puncturedMask() & HumveeDamage.Part.RIGHT_FRONT.bit()) == 0,
                  () -> variant + ": hit points are counted per wheel: " + damage.bullets(HumveeDamage.Part.RIGHT_FRONT)
               );
               shoot(
                  h,
                  vehicle,
                  mc(root.worldPoint(new ivf.physics.math.Vec3(-panel.pivot().x() - 3.0, panel.pivot().y(), panel.pivot().z() - 0.5))),
                  new Vec3(1.5, 0.0, 0.0),
                  60.0F
               );
               ensure(rig.detached("door_right"), () -> variant + ": one heavy hit takes the right door off at once");
               dispose(h, p, vehicle);
               h.succeed();
            } catch (Error | RuntimeException var19) {
               dispose(h, p, vehicle);
               throw var19;
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-flipback-u"
   )
   public static void aGunBulletThroughAWindowHurtsTheDriverBehindItButOneAtTheDoorDoesNot(GameTestHelper h) {
      BlockPos p = floor(h);
      ServerLevel level = h.getLevel();
      HumveeEntity vehicle = HumveeEntity.spawn(
         level, p.getX() + 0.5, p.getY() + 0.036283750000000003 + 0.1, p.getZ() + 0.5, 0.0F, HumveeVariant.M1167, HumveeLivery.GREEN
      );
      h.assertTrue(vehicle != null, "The vehicle must spawn on a clear floor");
      settled(
         h,
         p,
         vehicle,
         () -> {
            try {
               VehicleWorld manager = VehicleWorld.get(level);
               Player driver = h.makeMockPlayer();
               ensure(vehicle.mount(driver, 0), () -> "The driver gets in");

               for (int i = 0; i < 4; i++) {
                  manager.tick();
               }

               Vec3 eye = driver.getEyePosition();
               Vec3 left = new Vec3(-1.5, 0.0, 0.0);
               Vec3 from = eye.add(3.0, 0.0, 0.0);
               List<HumveePicker.BallisticHit> hits = manager.ballistic(
                  vehicle, ForgeGeometry.physics(from), ForgeGeometry.physics(from.add(left.scale(4.0)))
               );
               BodyState rootNow = manager.root(vehicle);
               ivf.physics.math.Vec3 eyeLocal = rootNow.rotation().conjugate().rotate(ForgeGeometry.physics(eye).subtract(rootNow.position()));
               ensure(
                  !hits.isEmpty() && hits.get(0).material() == ArmorBallistics.Material.GLASS,
                  () -> "The first thing on the line at the driver's eye height is glass: "
                     + (hits.isEmpty() ? "nothing" : hits.get(0).material() + " " + hits.get(0).part())
                     + ", eye in the vehicle frame "
                     + eyeLocal
               );
               float before = driver.getHealth();
               shoot(h, vehicle, from, left, 8.0F);
               ensure(
                  driver.getHealth() == before, () -> "A rifle bullet at the Humvee's window does not reach the driver: " + before + " -> " + driver.getHealth()
               );
               shoot(h, vehicle, from, left, 60.0F);
               ensure(driver.getHealth() < before, () -> "The .50 that went through the window hurt the driver: " + before + " -> " + driver.getHealth());
               float afterGlass = driver.getHealth();
               Vec3 low = new Vec3(from.x, eye.y - 1.15, from.z);
               List<HumveePicker.BallisticHit> lowHits = manager.ballistic(
                  vehicle, ForgeGeometry.physics(low), ForgeGeometry.physics(low.add(left.scale(4.0)))
               );
               ensure(lowHits.isEmpty() || lowHits.get(0).material() != ArmorBallistics.Material.GLASS, () -> "Low on the door there is no glass");
               shoot(h, vehicle, low, left, 8.0F);
               ensure(driver.getHealth() == afterGlass, () -> "A bullet at the door does not reach the driver: " + afterGlass + " -> " + driver.getHealth());
               dispose(h, p, vehicle);
               h.succeed();
            } catch (Error | RuntimeException var16) {
               dispose(h, p, vehicle);
               throw var16;
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-flipback-u"
   )
   public static void gunBulletsBurstTheToyotasTyresAndTakeItsWheelsAndDoorsOffAtTheCountsOfBulletRules(GameTestHelper h) {
      bulletsDriveDoorAndWheel(h, HumveeVariant.TOYOTA, 0.06);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-flipback-u"
   )
   public static void gunBulletsBurstTheM939sTyresAndTakeItsWheelsAndDoorsOffAtTheCountsOfBulletRules(GameTestHelper h) {
      bulletsDriveDoorAndWheel(h, HumveeVariant.M939, M939Spec.ROOT_GROUND);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 400,
      batch = "ivf-flipback-u"
   )
   public static void ridersStandingInTheM939sBedStayOnTheirPlacesWhileItAcceleratesTurnsAndBrakesHard(GameTestHelper h) {
      BlockPos p = floor(h);
      ServerLevel level = h.getLevel();
      HumveeEntity truck = HumveeEntity.spawn(
         level, p.getX() + 0.5, p.getY() + M939Spec.ROOT_GROUND + 0.1, p.getZ() + 0.5 - 2.5, 0.0F, HumveeVariant.M939, HumveeLivery.GREEN
      );
      h.assertTrue(truck != null, "The truck must spawn on a clear floor");
      settled(
         h,
         p,
         truck,
         () -> {
            try {
               VehicleWorld manager = VehicleWorld.get(level);
               Player driver = h.makeMockPlayer();
               h.assertTrue(truck.mount(driver, 0), "The driver gets in");
               ArrayList<Player> standing = new ArrayList<>();

               for (int s = M939Spec.FIRST_STANDING_SEAT; s < HumveeVariant.M939.seats().size(); s++) {
                  Player rider = h.makeMockPlayer();
                  standing.add(rider);
                  h.assertTrue(truck.mount(rider, s), "Standing place " + s);
               }

               ensure(standing.size() == 6, () -> "Six places to stand: " + standing.size());

               for (Player rider : standing) {
                  HumveeEntity.renderingRider = rider;
                  ensure(!truck.shouldRiderSit(), () -> "A rider in the bed stands");
               }

               HumveeEntity.renderingRider = driver;
               ensure(truck.shouldRiderSit(), () -> "The driver sits");
               HumveeEntity.renderingRider = null;
               double[] worst = new double[1];
               double[] var10000 = new double[]{truck.getZ()};
               double[] peak = new double[1];
               runTicks(
                  h,
                  150,
                  tick -> {
                     float throttle = tick < 70 ? 1.0F : 0.0F;
                     float steering = tick >= 40 && tick < 70 ? 1.0F : 0.0F;
                     float brake = tick >= 90 ? 1.0F : 0.0F;
                     truck.control(driver, new VehicleNetwork.Controls(truck.getId(), tick + 1, throttle, brake, steering, false, false, false));
                     BodyState root = manager.root(truck);
                     peak[0] = Math.max(peak[0], truck.rig().speed());

                     for (int i = 0; i < standing.size(); i++) {
                        Player rider = standing.get(i);
                        ivf.physics.math.Vec3 feet = root.worldPoint(truck.seatAnchor(M939Spec.FIRST_STANDING_SEAT + i));
                        double error = Math.sqrt(
                           Math.pow(rider.getX() - feet.x(), 2.0) + Math.pow(rider.getY() - feet.y(), 2.0) + Math.pow(rider.getZ() - feet.z(), 2.0)
                        );
                        worst[0] = Math.max(worst[0], error);
                        int index = i;
                        ensure(rider.getVehicle() == truck, () -> "Rider " + index + " is still on the truck at tick " + tick);
                     }
                  },
                  () -> {
                     try {
                        ensure(peak[0] > 3.0, () -> "The truck really drove: peak " + peak[0] + " m/s");
                        ensure(
                           worst[0] < 0.08,
                           () -> "The riders keep their feet on the places of the bed (one tick's lag at most): worst error " + worst[0] + " m"
                        );
                        ensure(truck.getPassengers().size() == 7, () -> "Everyone is aboard: " + truck.getPassengers().size());

                        for (Player rider : standing) {
                           rider.stopRiding();
                        }

                        driver.stopRiding();
                        dispose(h, p, truck);
                        h.succeed();
                     } catch (Error | RuntimeException var9x) {
                        dispose(h, p, truck);
                        throw var9x;
                     }
                  }
               );
            } catch (Error | RuntimeException var10) {
               HumveeEntity.renderingRider = null;
               dispose(h, p, truck);
               throw var10;
            }
         }
      );
   }

   private static void runTicks(GameTestHelper h, int ticks, IntConsumer each, Runnable done) {
      int[] tick = new int[1];
      Runnable[] step = new Runnable[1];
      step[0] = () -> {
         each.accept(tick[0]);
         if (++tick[0] >= ticks) {
            done.run();
         } else {
            h.runAfterDelay(1L, () -> step[0].run());
         }
      };
      h.runAfterDelay(1L, () -> step[0].run());
   }

   private static void freeStandingInTheBed(GameTestHelper h, HumveeVariant variant, double rootGround, double floor, double z, double startZ) {
      BlockPos p = floor(h);
      ServerLevel level = h.getLevel();
      HumveeEntity vehicle = HumveeEntity.spawn(
         level, p.getX() + 0.5, p.getY() + rootGround + 0.1, p.getZ() + 0.5 + startZ, 0.0F, variant, HumveeLivery.GREEN
      );
      h.assertTrue(vehicle != null, "The vehicle must spawn on a clear floor");
      settled(
         h,
         p,
         vehicle,
         () -> {
            try {
               VehicleWorld manager = VehicleWorld.get(level);
               BodyState root = manager.root(vehicle);
               Player driver = h.makeMockPlayer();
               h.assertTrue(vehicle.mount(driver, 0), "The driver gets in");
               Player walker = h.makeMockPlayer();
               Vec3 gravity = new Vec3(0.0, -0.08, 0.0);
               ivf.physics.math.Vec3 at = root.worldPoint(new ivf.physics.math.Vec3(0.0, floor + 0.03, z));
               walker.setPos(at.x(), at.y(), at.z());

               for (int i = 0; i < 5; i++) {
                  walker.move(MoverType.SELF, gravity);
               }

               BodyState start = manager.root(vehicle);
               ivf.physics.math.Vec3 anchor = start.rotation()
                  .conjugate()
                  .rotate(new ivf.physics.math.Vec3(walker.getX(), walker.getY(), walker.getZ()).subtract(start.position()));
               ensure(
                  Math.abs(anchor.y() - floor) < 0.12 && walker.onGround(),
                  () -> "He stands on the bed's floor: local y " + anchor.y() + " (floor " + floor + ") onGround " + walker.onGround()
               );
               double[] worst = new double[1];
               double[] moved = new double[1];
               double[] step = new double[1];
               double[] last = new double[]{Double.NaN, 0.0, 0.0};
               double[] finalError = new double[1];
               runTicks(
                  h,
                  100,
                  tick -> {
                     boolean brake = tick >= 90 || moved[0] > 3.5;
                     vehicle.control(
                        driver,
                        new VehicleNetwork.Controls(
                           vehicle.getId(), tick + 1, brake ? 0.0F : 1.0F, brake ? 1.0F : 0.0F, tick > 20 && !brake ? 0.7F : 0.0F, false, false, false
                        )
                     );
                     walker.move(MoverType.SELF, gravity);
                     BodyState now = manager.root(vehicle);
                     ivf.physics.math.Vec3 expected = now.worldPoint(anchor);
                     double error = new ivf.physics.math.Vec3(walker.getX(), walker.getY(), walker.getZ()).subtract(expected).length();
                     worst[0] = Math.max(worst[0], error);
                     moved[0] = Math.max(moved[0], now.position().subtract(start.position()).length());
                     if (!Double.isNaN(last[0])) {
                        step[0] = Math.max(step[0], Math.hypot(now.position().x() - last[0], now.position().z() - last[2]));
                     }

                     last[0] = now.position().x();
                     last[2] = now.position().z();
                     finalError[0] = error;
                  },
                  () -> {
                     try {
                        ensure(moved[0] > 2.0, () -> "The vehicle really moved: " + moved[0] + " m");
                        ensure(
                           worst[0] < 1.3 * step[0] + 0.06,
                           () -> variant
                              + ": a player standing in the bed is carried along: worst distance from his spot "
                              + worst[0]
                              + " m, the vehicle moves "
                              + step[0]
                              + " m a tick"
                        );
                        ensure(finalError[0] < 0.1, () -> variant + ": and when it has stopped he is where he stood on it: " + finalError[0] + " m off");
                        driver.stopRiding();
                        dispose(h, p, vehicle);
                        h.succeed();
                     } catch (Error | RuntimeException var10x) {
                        driver.stopRiding();
                        dispose(h, p, vehicle);
                        throw var10x;
                     }
                  }
               );
            } catch (Error | RuntimeException var22) {
               dispose(h, p, vehicle);
               throw var22;
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 400,
      batch = "ivf-flipback-u"
   )
   public static void aPlayerWhoJustStandsOnTheToyotasBedFloorIsCarriedAlongWhileItDrivesAndTurns(GameTestHelper h) {
      freeStandingInTheBed(h, HumveeVariant.TOYOTA, 0.06, 0.864, -1.9, -4.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 400,
      batch = "ivf-flipback-u"
   )
   public static void aPlayerWhoJustStandsOnTheM939sBedFloorIsCarriedAlongWhileItDrivesAndTurns(GameTestHelper h) {
      freeStandingInTheBed(h, HumveeVariant.M939, M939Spec.ROOT_GROUND, M939Spec.BED_FLOOR, -2.4, -3.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-flipback-u"
   )
   public static void theC4ProviderIsRegisteredByReflectionAndTheChargeSticksToTheRealHullAndRidesTheMovingPickup(GameTestHelper h) {
      String fake = "ivf.forge.test.fakec4";
      C4Compat.register(fake);
      h.assertTrue(C4OBBCollisionProviders.count() == 1, "The provider is registered, once: " + C4OBBCollisionProviders.count());
      h.assertTrue(!C4Compat.register("no.such.mod"), "A mod that is not there is skipped without a word");
      BlockPos p = floor(h);
      ServerLevel level = h.getLevel();
      HumveeEntity vehicle = HumveeEntity.spawn(
         level, p.getX() + 0.5, p.getY() + 0.06 + 0.1, p.getZ() + 0.5 - 3.0, 0.0F, HumveeVariant.TOYOTA, HumveeLivery.GREEN
      );
      h.assertTrue(vehicle != null, "The pickup must spawn on a clear floor");
      settled(
         h,
         p,
         vehicle,
         () -> {
            try {
               VehicleWorld manager = VehicleWorld.get(level);
               BodyState root = manager.root(vehicle);
               h.assertTrue(C4OBBCollisionProviders.isProxy(vehicle), "The vehicle's entity is a proxy for the provider (the charge does not stick to its box)");
               h.assertTrue(!C4OBBCollisionProviders.isProxy(h.makeMockPlayer()), "...and a player is not");
               double lift = 0.1118;
               Vec3 from = mc(root.worldPoint(new ivf.physics.math.Vec3(0.0, 6.0, 0.5)));
               Vec3 to = mc(root.worldPoint(new ivf.physics.math.Vec3(0.0, 0.5, 0.5)));
               C4OBBHit roof = C4OBBCollisionProviders.findHit(level, from, to, lift);
               ensure(roof != null, () -> "The ray from above meets the pickup");
               ensure(
                  roof.providerId().equals("ivf") && roof.targetId().equals(vehicle.getUUID()) && roof.subTarget().equals("body"),
                  () -> "The hit is the vehicle's body: " + roof
               );
               double roofLocalY = roof.localOffset().y - lift;
               ensure(
                  roofLocalY > 1.8 && roofLocalY < 2.7 && roof.localNormal().y > 0.99,
                  () -> "On the roof of the cab, normal up: " + roof.localOffset() + " " + roof.localNormal()
               );
               C4OBBAttachmentPose pose = C4OBBCollisionProviders.getPose(
                  "ivf", level, roof.targetId(), roof.localOffset(), roof.localNormal(), roof.subTarget(), 1.0F
               );
               ensure(
                  pose != null && pose.position().distanceTo(roof.position()) < 0.001, () -> "The pose is where the hit was: " + pose + " vs " + roof.position()
               );
               Vector3f up = pose.rotation().transform(new Vector3f(0.0F, 1.0F, 0.0F));
               ensure(up.y > 0.99, () -> "The charge lies flat on the roof: its up axis is " + up);
               C4OBBHit side = C4OBBCollisionProviders.findHit(
                  level, mc(root.worldPoint(new ivf.physics.math.Vec3(4.0, 1.17, 0.64))), mc(root.worldPoint(new ivf.physics.math.Vec3(0.0, 1.17, 0.64))), lift
               );
               ensure(side != null && side.subTarget().equals("door_left"), () -> "A charge thrown at the door sticks to the door: " + side);
               ensure(
                  C4OBBCollisionProviders.findHit(
                        level,
                        mc(root.worldPoint(new ivf.physics.math.Vec3(6.0, 6.0, 0.0))),
                        mc(root.worldPoint(new ivf.physics.math.Vec3(6.0, 1.0, 0.0))),
                        lift
                     )
                     == null,
                  () -> "Beside the pickup there is nothing"
               );
               Player driver = h.makeMockPlayer();
               vehicle.mount(driver, 0);
               Vec3 startPose = pose.position();
               runTicks(
                  h,
                  60,
                  tick -> vehicle.control(driver, new VehicleNetwork.Controls(vehicle.getId(), tick + 1, 1.0F, 0.0F, 0.0F, false, false, false)),
                  () -> {
                     try {
                        C4OBBAttachmentPose now = C4OBBCollisionProviders.getPose(
                           "ivf", level, roof.targetId(), roof.localOffset(), roof.localNormal(), roof.subTarget(), 1.0F
                        );
                        ivf.physics.math.Vec3 expected = manager.root(vehicle)
                           .worldPoint(new ivf.physics.math.Vec3(roof.localOffset().x, roof.localOffset().y, roof.localOffset().z));
                        ensure(
                           now != null && now.position().distanceTo(mc(expected)) < 0.001,
                           () -> "The charge is where the roof's point is now: " + now + " vs " + expected
                        );
                        ensure(
                           now.position().distanceTo(startPose) > 1.5, () -> "and the pickup has moved it along: " + now.position().distanceTo(startPose) + " m"
                        );
                        C4OBBAttachmentPose door = C4OBBCollisionProviders.getPose(
                           "ivf", level, side.targetId(), side.localOffset(), side.localNormal(), "door_left", 1.0F
                        );
                        ensure(door != null, () -> "The door has a pose");

                        for (int i = 0; i < 6; i++) {
                           vehicle.damageState().bullet(HumveeDamage.Part.DOOR_LEFT, 7);
                        }

                        VehicleWorld.get(level).syncDamage(vehicle);
                        ensure(vehicle.rig().detached("door_left"), () -> "The door is off");
                        C4OBBAttachmentPose loose = C4OBBCollisionProviders.getPose(
                           "ivf", level, side.targetId(), side.localOffset(), side.localNormal(), "door_left", 1.0F
                        );
                        ensure(loose != null, () -> "A loose door still gives the charge its pose");
                        BodyState door2 = manager.physics().state(vehicle.rig().doors().get(0).body());
                        ensure(
                           loose.position()
                                 .distanceTo(
                                    mc(
                                       door2.worldPoint(
                                          new ivf.physics.math.Vec3(side.localOffset().x, side.localOffset().y, side.localOffset().z)
                                       )
                                    )
                                 )
                              < 0.001,
                           () -> "The charge is on the door body, wherever it flew"
                        );
                        vehicle.stopRiding();
                        driver.stopRiding();
                        dispose(h, p, vehicle);
                        h.succeed();
                     } catch (Error | RuntimeException var14x) {
                        driver.stopRiding();
                        dispose(h, p, vehicle);
                        throw var14x;
                     }
                  }
               );
            } catch (Error | RuntimeException var18) {
               dispose(h, p, vehicle);
               throw var18;
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20,
      batch = "ivf-flipback-u"
   )
   public static void theHitPanelIsFourTimesAsBigAtTheTopLeftAndNeverMoreThanTheShareOfTheWindow(GameTestHelper h) {
      HitPanelLayout.Rect full = HitPanelLayout.of(2560, 1440, 0);
      h.assertTrue(full.x() == 0 && full.y() == 0 && full.width() == 350 && full.height() == 240, "350 x 240 in the top-left corner of a big window: " + full);
      h.assertTrue(
         Math.abs(full.width() - 350.0) < 1.0 && Math.abs(full.height() - 240.0) < 1.0,
         "2.5 times the old 140 x 96 (1.6 times smaller than the former 560 x 384)"
      );
      HitPanelLayout.Rect small = HitPanelLayout.of(800, 600, 0);
      h.assertTrue(small.width() <= 361.0 && small.height() <= 271.0, "never more than 45 % of the window: " + small);
      h.assertTrue(Math.abs((double)small.width() / small.height() - 1.4583333333333333) < 0.02, "the aspect ratio is kept: " + small);
      HitPanelLayout.Rect tiny = HitPanelLayout.of(200, 100, 0);
      h.assertTrue(tiny.width() >= 1 && tiny.height() >= 1 && tiny.width() <= 90 && tiny.height() <= 45, "a tiny window still gets a panel inside it: " + tiny);
      HitPanelLayout.Rect below = HitPanelLayout.of(1920, 1080, 150);
      h.assertTrue(below.y() == 150 && below.x() == 0, "starts under something else at the top (the dashboard): " + below);
      HitPanelLayout.Rect low = HitPanelLayout.of(1920, 1080, 5000);
      h.assertTrue(low.y() + low.height() <= 1080, "and is moved up to stay inside the window: " + low);
      h.assertTrue(HitPanelLayout.of(0, 0, 0).width() == 0, "no window, no panel");
      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20,
      batch = "ivf-flipback-u"
   )
   public static void theAutomaticFlipEndsWhenThePlayerWalksAwayOpensAScreenGetsInOrClicks(GameTestHelper h) {
      FlipAutoHold hold = new FlipAutoHold(7, 10.0, 64.0, 10.0, true, false);
      h.assertTrue(hold.beatDue() && !hold.beatDue() && !hold.beatDue() && !hold.beatDue() && hold.beatDue(), "a heartbeat on the first tick and then every 4th");
      h.assertTrue(
         hold.step(10.0, 64.0, 10.0, false, false, true) == FlipAutoHold.Verdict.CONTINUE, "the click that chose the menu entry is still down: nothing happens"
      );
      h.assertTrue(hold.step(10.0, 64.0, 10.0, false, false, false) == FlipAutoHold.Verdict.CONTINUE, "it came up: armed");

      for (int i = 0; i < 100; i++) {
         hold.serverSpoke();
         h.assertTrue(hold.step(10.5, 64.0, 10.5, false, false, false) == FlipAutoHold.Verdict.CONTINUE, "standing near the vehicle goes on: " + i);
      }

      h.assertTrue(hold.step(13.0, 64.0, 10.0, false, false, false) == FlipAutoHold.Verdict.MOVED, "more than 2.5 m away ends it");
      hold = new FlipAutoHold(7, 0.0, 0.0, 0.0, false, false);
      h.assertTrue(hold.step(0.0, 0.0, 0.0, true, false, false) == FlipAutoHold.Verdict.SCREEN, "a screen that opens ends it");
      hold = new FlipAutoHold(7, 0.0, 0.0, 0.0, false, true);
      h.assertTrue(hold.step(0.0, 0.0, 0.0, true, false, false) == FlipAutoHold.Verdict.CONTINUE, "the menu that started it is still closing: waited out");
      h.assertTrue(
         hold.step(0.0, 0.0, 0.0, false, false, false) == FlipAutoHold.Verdict.CONTINUE
            && hold.step(0.0, 0.0, 0.0, true, false, false) == FlipAutoHold.Verdict.SCREEN,
         "but a screen opened later ends it"
      );
      hold = new FlipAutoHold(7, 0.0, 0.0, 0.0, false, false);
      h.assertTrue(hold.step(0.0, 0.0, 0.0, false, true, false) == FlipAutoHold.Verdict.RIDING, "getting into a vehicle ends it");
      hold = new FlipAutoHold(7, 0.0, 0.0, 0.0, false, false);
      h.assertTrue(
         hold.step(0.0, 0.0, 0.0, false, false, true) == FlipAutoHold.Verdict.CONTINUE
            && hold.step(0.0, 0.0, 0.0, false, false, false) == FlipAutoHold.Verdict.CLICK,
         "a click (press and release) ends it"
      );
      hold = new FlipAutoHold(7, 0.0, 0.0, 0.0, false, false);
      Object last = null;

      for (int i = 0; i <= 61; i++) {
         last = hold.step(0.0, 0.0, 0.0, false, false, false);
      }

      h.assertTrue(last == FlipAutoHold.Verdict.SILENT, "a server that says nothing for 3 s ends it");
      h.succeed();
   }
}
