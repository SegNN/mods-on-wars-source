package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Either;
import io.netty.buffer.Unpooled;
import ivf.forge.ForgeGeometry;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.BulletCalibre;
import ivf.forge.vehicle.C4Compat;
import ivf.forge.vehicle.HitMarks;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.InspectionNetwork;
import ivf.forge.vehicle.InspectionService;
import ivf.forge.vehicle.IvfSettings;
import ivf.forge.vehicle.ModuleHits;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleExplosions;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.forge.vehicle.Welding;
import ivf.forge.wreck.VehicleWreckEntity;
import ivf.forge.wreck.VehicleWrecks;
import ivf.humvee.C4Attachment;
import ivf.humvee.GlassState;
import ivf.humvee.GlassWindows;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.ModuleRules;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.TrackedSpec;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Holder.Kind;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class DamageCrewModulesGameTests {
   private static final int SPACING = 16;
   private static final List<Entity> SPAWNED = new ArrayList<>();

   private DamageCrewModulesGameTests() {
   }

   private static int altitude(GameTestHelper h) {
      BlockPos base = h.absolutePos(BlockPos.ZERO);
      int y = base.getY() + 10;

      for (int dx = -20; dx <= 100; dx += 4) {
         for (int dz = -20; dz <= 40; dz += 4) {
            y = Math.max(y, VehicleTestTerrain.surface(h.getLevel(), base.getX() + dx, base.getZ() + dz) + 14);
         }
      }

      return y;
   }

   private static void load(GameTestHelper h, double x, double z) {
      h.getLevel().getChunk((int)Math.floor(x) >> 4, (int)Math.floor(z) >> 4);
   }

   private static double chunkX(GameTestHelper h, int k) {
      return ((h.absolutePos(BlockPos.ZERO).getX() >> 4) + k) * 16 + 8.5;
   }

   private static double chunkZ(GameTestHelper h) {
      return (h.absolutePos(BlockPos.ZERO).getZ() >> 4) * 16 + 8.5;
   }

   private static HumveeEntity wheeled(GameTestHelper h, HumveeVariant variant, int k, int y) {
      double x = chunkX(h, k);
      double z = chunkZ(h);
      load(h, x, z);
      HumveeEntity e = HumveeEntity.spawn(h.getLevel(), x, y, z, 0.0F, variant, variant.liveries().get(0));
      h.assertTrue(e != null, "Fixture " + variant + " spawns clear");
      VehicleWorld.get(h.getLevel()).physics().freeze(e.rig().physicalBodies());
      SPAWNED.add(e);
      return e;
   }

   private static Bmp2Entity tracked(GameTestHelper h, TrackedSpec spec, int k, int y) {
      double x = chunkX(h, k);
      double z = chunkZ(h);
      load(h, x, z);
      Bmp2Entity b = Bmp2Entity.spawn(h.getLevel(), x, y, z, 0.0F, spec);
      h.assertTrue(b != null, "Fixture " + spec.entityId() + " spawns clear");
      b.assembly().owner().physics().freeze(b.assembly().bodies());
      SPAWNED.add(b);
      return b;
   }

   private static Player rider(GameTestHelper h) {
      Player r = h.makeMockPlayer();
      BlockPos base = h.absolutePos(BlockPos.ZERO);
      r.setPos(base.getX(), altitude(h) + 30, base.getZ());
      h.getLevel().addFreshEntity(r);
      SPAWNED.add(r);
      r.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
      r.setHealth(200.0F);
      return r;
   }

   private static ServerPlayer shooter(GameTestHelper h, String name) {
      return FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
   }

   private static void cleanUp() {
      for (Entity e : SPAWNED) {
         if (e instanceof Player p) {
            p.stopRiding();
         }

         if (!(e instanceof ServerPlayer)) {
            e.discard();
         }
      }

      SPAWNED.clear();
   }

   private static Vec3 world(Entity vehicle, Vec3 local) {
      return vehicle instanceof Bmp2Entity b
         ? b.hullPose().worldPoint(local)
         : VehicleWorld.get(vehicle.level()).root((HumveeEntity)vehicle).worldPoint(local);
   }

   private static Vec3 turn(Entity vehicle, Vec3 local) {
      return vehicle instanceof Bmp2Entity b
         ? b.hullPose().rotation().rotate(local)
         : VehicleWorld.get(vehicle.level()).root((HumveeEntity)vehicle).rotation().rotate(local);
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

   private static boolean gunBullet(GameTestHelper h, Entity vehicle, Entity shooter, Vec3 from, Vec3 direction, float damage) {
      Snowball bullet = (Snowball)EntityType.SNOWBALL.create(h.getLevel());
      bullet.setPos(from.x(), from.y(), from.z());
      bullet.setDeltaMovement(ForgeGeometry.minecraft(direction.normalized().multiply(4.0)));
      return vehicle.hurt(new DamageSource(taczBullet(), bullet, shooter), damage);
   }

   private static Vec3 chest(Vec3 hip) {
      return hip.add(new Vec3(0.0, 0.4, 0.0));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-r53-hitpanel"
   )
   public static void aShooterInAVehicleGetsTheHitPanelOfTheVehicleHeHit(GameTestHelper h) {
      int y = altitude(h);
      HumveeEntity btr = wheeled(h, HumveeVariant.BTR80UP, 0, y + 20);
      HumveeEntity humvee = wheeled(h, HumveeVariant.M1167, 1, y);
      Bmp2Entity bmp = tracked(h, TrackedSpec.BMP2, 2, y);
      HumveeEntity ural = wheeled(h, HumveeVariant.URAL4320, 3, y + 20);
      ServerPlayer gunner = shooter(h, "IVFGunner53");
      ServerPlayer rifleman = shooter(h, "IVFBed53");
      h.assertTrue(btr.mount(gunner, btr.variant().gunnerSeat()), "The gunner takes the BPU-1");
      h.assertTrue(ural.mount(rifleman, 3), "A rifleman takes a bench of the Ural's body");
      ArrayList<Object> got = new ArrayList<>();
      BiConsumer<ServerPlayer, Object> previous = InspectionService.replays;
      InspectionService.replays = (player, message) -> {
         previous.accept(player, message);
         if (player == gunner) {
            got.add(message);
         } else if (player == rifleman) {
            got.add(new Object[]{message});
         }
      };
      double kpvt = HumveeWeaponSystem.forVariant(HumveeVariant.BTR80UP).spec(HumveeWeaponSystem.Weapon.KPVT).velocity();
      h.runAfterDelay(
         5L,
         () -> {
            Vec3 door = world(humvee, new Vec3(0.0, 1.2, 0.3));
            MountedWeapons.testRound(
               btr, gunner, HumveeWeaponSystem.Weapon.KPVT, door.add(turn(humvee, new Vec3(-8.0, 0.0, 0.0))), turn(humvee, new Vec3(kpvt, 0.0, 0.0))
            );
            Vec3 side = world(bmp, new Vec3(0.0, 1.5, -1.0));
            MountedWeapons.testRound(
               btr, gunner, HumveeWeaponSystem.Weapon.KPVT, side.add(turn(bmp, new Vec3(-8.0, 0.0, 0.0))), turn(bmp, new Vec3(kpvt, 0.0, 0.0))
            );
            Vec3 hood = world(humvee, new Vec3(0.0, 1.3, 1.8));
            gunBullet(h, humvee, rifleman, hood.add(turn(humvee, new Vec3(4.0, 0.0, 0.0))), turn(humvee, new Vec3(-1.0, 0.0, 0.0)), 12.0F);
         }
      );
      h.runAfterDelay(
         14L,
         () -> {
            try {
               boolean wheeledReplay = got.stream()
                  .anyMatch(
                     mx -> mx instanceof InspectionNetwork.Message rx
                        && rx.mode() == 3
                        && rx.view().state().uuid().equals(humvee.getUUID())
                        && rx.path().stream().anyMatch(p -> p.outcome() >= 0)
                  );
               boolean trackedReplay = got.stream()
                  .anyMatch(
                     mx -> mx instanceof InspectionNetwork.TrackedReplay rx && rx.model().equals("bmp2") && rx.path().stream().anyMatch(p -> p.outcome() >= 0)
                  );
               boolean bedReplay = got.stream()
                  .anyMatch(
                     mx -> mx instanceof Object[] a
                        && a[0] instanceof InspectionNetwork.Message rx
                        && rx.mode() == 3
                        && rx.view().state().uuid().equals(humvee.getUUID())
                  );
               System.out
                  .println(
                     "IVF-R53 hit panel: gunner on a Humvee "
                        + wheeledReplay
                        + ", gunner on a BMP-2 "
                        + trackedReplay
                        + ", rifleman in the Ural's body "
                        + bedReplay
                        + " ("
                        + got.size()
                        + " replays)"
                  );
               h.assertTrue(wheeledReplay, "The BTR's gunner gets the replay of his KPVT hit on the Humvee");
               h.assertTrue(trackedReplay, "The BTR's gunner gets the replay of his KPVT hit on the BMP-2");
               h.assertTrue(bedReplay, "A rifleman in the Ural's body gets the replay of his hit on the Humvee");

               for (Object m : got) {
                  if (m instanceof InspectionNetwork.TrackedReplay r) {
                     FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

                     try {
                        InspectionNetwork.encodeTracked(r, buffer);
                        InspectionNetwork.TrackedReplay copy = InspectionNetwork.decodeTracked(buffer);
                        h.assertTrue(copy.equals(r) && buffer.readableBytes() == 0, "The tracked replay survives the wire");
                     } finally {
                        buffer.release();
                     }
                  }
               }

               h.succeed();
            } finally {
               InspectionService.replays = previous;
               MountedWeapons.dropRounds(btr);
               cleanUp();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 120,
      batch = "ivf-r53-hitpanel-crew"
   )
   public static void theReplayOfAHitOnAFullUralSurvivesTheWire(GameTestHelper h) {
      int y = altitude(h);
      HumveeEntity ural = wheeled(h, HumveeVariant.URAL4320, 0, y);
      ServerPlayer shooter = shooter(h, "IVFFullUral");
      ArrayList<ServerPlayer> riders = new ArrayList<>();

      for (int s = 3; s < 13; s++) {
         ServerPlayer r = shooter(h, "IVFRider" + s);
         h.assertTrue(ural.mount(r, s), "rider " + s);
         riders.add(r);
      }

      InspectionNetwork.View view = InspectionService.view(ural);
      h.assertTrue(view.crew().size() == 10, "Ten men in the view: " + view.crew().size());
      InspectionNetwork.Message message = new InspectionNetwork.Message(
         3, view, 0, 0, -1, 7L, List.of(new InspectionNetwork.Impact(new Vec3(1.0, 2.0, 0.0), -1, 1, 12))
      );
      FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

      try {
         InspectionNetwork.encode(message, buffer);
         InspectionNetwork.Message copy = InspectionNetwork.decode(buffer);
         h.assertTrue(copy.view().crew().size() == 10 && copy.path().get(0).crew() == 12, "Ten riders and a hit on seat 12 decode");
      } finally {
         buffer.release();

         for (ServerPlayer r : riders) {
            r.stopRiding();
         }

         cleanUp();
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 160,
      batch = "ivf-r53-crew-btr"
   )
   public static void aKpvtRoundThroughTheBtrSideHurtsTheRiderBehindItARifleRoundDoesNot(GameTestHelper h) {
      int y = altitude(h);
      HumveeEntity btr = wheeled(h, HumveeVariant.BTR80UP, 0, y);
      HumveeEntity launcher = wheeled(h, HumveeVariant.BTR80UP, 3, y + 25);
      Player gunner = h.makeMockPlayer();
      Player man = rider(h);
      Player other = rider(h);
      int seat = 3;
      h.assertTrue(btr.mount(man, seat) && btr.mount(other, 0), "A trooper and the driver get in");
      Vec3 hip = btr.variant().seats().get(seat).add(btr.variant().seatShift(seat));
      double side = Math.signum(hip.x());
      h.runAfterDelay(
         4L,
         () -> {
            btr.positionRider(man);
            btr.positionRider(other);
            float before = man.getHealth();
            Vec3 at = world(btr, chest(hip));
            Vec3 from = at.add(turn(btr, new Vec3(side * 4.0, 0.0, 0.0)));

            for (HumveePicker.BallisticHit l : VehicleWorld.get(h.getLevel()).ballistic(btr, from, at.add(turn(btr, new Vec3(-side * 2.0, 0.0, 0.0))))) {
               System.out
                  .println(
                     "IVF-R53 BTR side layer "
                        + String.format(Locale.ROOT, "%.3f", l.fraction())
                        + " "
                        + l.material()
                        + " "
                        + l.thicknessMm()
                        + " "
                        + (l.part() == null ? "hull" : l.part().id)
                        + " "
                        + l.layer()
                        + (l.startedInside() ? " inside" : "")
                  );
            }

            System.out
               .println(
                  "IVF-R53 BTR trooper box "
                     + man.getBoundingBox()
                     + " line "
                     + from
                     + " -> "
                     + at
                     + ", doors open "
                     + btr.variant().panels().stream().filter(p -> btr.rig().open(p.mesh())).map(p -> p.mesh()).toList()
               );
            gunBullet(h, btr, gunner, from, turn(btr, new Vec3(-side, 0.0, 0.0)), 10.0F);
            float rifle = before - man.getHealth();
            h.assertTrue(rifle == 0.0F, "A rifle bullet on the BTR's side does nothing to the man behind it: " + rifle);
            double kpvt = HumveeWeaponSystem.forVariant(HumveeVariant.BTR80UP).spec(HumveeWeaponSystem.Weapon.KPVT).velocity();
            MountedWeapons.testRound(
               launcher,
               gunner,
               HumveeWeaponSystem.Weapon.KPVT,
               at.add(turn(btr, new Vec3(side * 10.0, 0.0, 0.0))),
               turn(btr, new Vec3(-side * kpvt, 0.0, 0.0))
            );
            h.runAfterDelay(6L, () -> {
               try {
                  float kpvtLoss = before - man.getHealth();
                  System.out.println("IVF-R53 BTR side: rifle " + rifle + ", KPVT " + kpvtLoss + " (driver " + (200.0F - other.getHealth()) + ")");
                  h.assertTrue(kpvtLoss >= 8.0F, "A 14.5 mm round through the side hurts the trooper behind it: " + kpvtLoss);
                  h.succeed();
               } finally {
                  MountedWeapons.dropRounds(launcher);
                  cleanUp();
               }
            });
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 120,
      batch = "ivf-r53-crew-heavy"
   )
   public static void aHeavyBulletThroughTheArmourHurtsTheManOnItsLine(GameTestHelper h) {
      int y = altitude(h);
      HumveeEntity btr = wheeled(h, HumveeVariant.BTR80UP, 0, y);
      Bmp2Entity bmp = tracked(h, TrackedSpec.BMP2, 2, y);
      Player gunner = h.makeMockPlayer();
      Player man = rider(h);
      Player trooper = rider(h);
      int seat = 3;
      int bmpSeat = 4;
      h.assertTrue(btr.mount(man, seat) && bmp.mount(trooper, bmpSeat), "Both get in");
      h.runAfterDelay(4L, () -> {
         try {
            btr.positionRider(man);
            bmp.positionRider(trooper);
            Function<Entity, String> ammo = MountedWeapons.ammoOf;
            MountedWeapons.ammoOf = e -> "ea:145x114";
            float btrLoss = 0.0F;
            ArrayList<String> lost = new ArrayList<>();

            for (int place = seat; place < btr.variant().seats().size(); place++) {
               Player sits = place == seat ? man : rider(h);
               if (place == seat || btr.mount(sits, place)) {
                  btr.positionRider(sits);
                  Vec3 hip = btr.variant().seats().get(place).add(btr.variant().seatShift(place));
                  double side = Math.signum(hip.x());
                  Vec3 at = world(btr, chest(hip));
                  float was = sits.getHealth();
                  gunBullet(h, btr, gunner, at.add(turn(btr, new Vec3(side * 4.0, 0.0, 0.0))), turn(btr, new Vec3(-side, 0.0, 0.0)), 60.0F);
                  float now = was - sits.getHealth();
                  lost.add(place + ": " + now);
                  btrLoss = Math.max(btrLoss, now);
               }
            }

            System.out.println("IVF-R53 .50 through the BTR by seat " + lost);
            Vec3 seatAt = TrackedSpec.BMP2.seats().get(bmpSeat).position();
            double bside = Math.signum(seatAt.x());
            Vec3 bat = bmp.hullPose().worldPoint(seatAt.add(new Vec3(0.0, 0.3, 0.0)));
            gunBullet(h, bmp, gunner, bat.add(turn(bmp, new Vec3(bside * 4.0, 0.0, 0.0))), turn(bmp, new Vec3(-bside, 0.0, 0.0)), 60.0F);
            float bmpLoss = 200.0F - trooper.getHealth();
            MountedWeapons.ammoOf = ammo;
            System.out.println("IVF-R53 .50 through armour: BTR " + btrLoss + ", BMP-2 " + bmpLoss);
            h.assertTrue(btrLoss >= 10.0F, "A .50 through the BTR's side hurts the man on its line: " + btrLoss);
            h.assertTrue(bmpLoss >= 10.0F, "A .50 through the BMP-2's side hurts the man on its line: " + bmpLoss);
            h.succeed();
         } finally {
            cleanUp();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 120,
      batch = "ivf-r53-bed"
   )
   public static void aRifleRoundThroughTheUralBedSideHurtsARiderOnTheBench(GameTestHelper h) {
      int y = altitude(h);
      HumveeEntity ural = wheeled(h, HumveeVariant.URAL4320, 0, y);
      HumveeEntity m939 = wheeled(h, HumveeVariant.M939, 2, y);
      HumveeEntity toyota = wheeled(h, HumveeVariant.TOYOTA, 4, y);
      Player gunner = h.makeMockPlayer();
      Player uralMan = rider(h);
      Player uralTop = rider(h);
      Player truckMan = rider(h);
      Player pickupMan = rider(h);
      int uralSeat = 7;
      int topSeat = 16;
      int truckSeat = 4;
      int pickupSeat = 2;
      h.assertTrue(
         ural.mount(uralMan, uralSeat) && ural.mount(uralTop, topSeat) && m939.mount(truckMan, truckSeat) && toyota.mount(pickupMan, pickupSeat),
         "Four men in the beds"
      );
      h.runAfterDelay(
         4L,
         () -> {
            try {
               ural.positionRider(uralMan);
               ural.positionRider(uralTop);
               m939.positionRider(truckMan);
               toyota.positionRider(pickupMan);
               ArrayList<String> lines = new ArrayList<>();
               float through = throughTheSide(h, ural, uralMan, gunner, lines);
               Vec3 chestTop = ForgeGeometry.physics(uralTop.getBoundingBox().getCenter());
               Vec3 out = turn(ural, new Vec3(Math.signum(ural.variant().seats().get(topSeat).x()) * 2.0, 3.0, 0.0));
               float before = uralTop.getHealth();
               gunBullet(h, ural, gunner, chestTop.add(out), out.multiply(-1.0), 10.0F);
               float above = before - uralTop.getHealth();
               float truck = throughTheSide(h, m939, truckMan, gunner, lines);
               float pickup = throughTheSide(h, toyota, pickupMan, gunner, lines);
               lines.forEach(System.out::println);
               System.out
                  .println(
                     "IVF-R53 open beds: Ural through the side "
                        + through
                        + ", Ural from above "
                        + above
                        + ", M939 through the side "
                        + truck
                        + ", Toyota through the side "
                        + pickup
                  );
               h.assertTrue(pickup > 0.0F, "A rifle bullet through the Toyota's bed side hurts the man standing in it: " + pickup);
               h.assertTrue(through > 0.0F, "A rifle bullet through the Ural's side boards hurts the man on the bench: " + through);
               h.assertTrue(above >= 8.0F, "A rifle bullet from above over the side hits him straight: " + above);
               h.assertTrue(truck > 0.0F, "A rifle bullet through the M939's bed side hurts the man on the bench: " + truck);
               h.succeed();
            } finally {
               cleanUp();
            }
         }
      );
   }

   private static boolean windowHit(HumveeEntity v, int side) {
      GlassState glass = v.damageState().glass();

      for (GlassWindows.Window w : GlassWindows.of(v.variant())) {
         if (w.side() == side && (glass.out(w.index()) || !glass.impacts(w.index()).isEmpty())) {
            return true;
         }
      }

      return false;
   }

   private static float throughTheSide(GameTestHelper h, HumveeEntity vehicle, Player man, Entity gunner, List<String> lines) {
      AABB box = man.getBoundingBox();
      Vec3 centre = ForgeGeometry.physics(box.getCenter());
      BodyState root = VehicleWorld.get(vehicle.level()).root(vehicle);
      Vec3 local = root.rotation().conjugate().rotate(centre.subtract(root.position()));
      double side = Math.signum(local.x());
      Vec3 out = turn(vehicle, new Vec3(side * 4.0, 0.0, 0.0));

      for (double dy = box.minY + 0.05; dy < box.maxY; dy += 0.05) {
         Vec3 at = new Vec3(centre.x(), dy, centre.z());
         Vec3 from = at.add(out);
         net.minecraft.world.phys.Vec3 entry = (net.minecraft.world.phys.Vec3)box.clip(ForgeGeometry.minecraft(from), ForgeGeometry.minecraft(at))
            .orElse(null);
         if (entry != null) {
            double reach = ForgeGeometry.physics(entry).subtract(from).length() / at.subtract(from).length();
            List<HumveePicker.BallisticHit> hits = VehicleWorld.get(vehicle.level())
               .ballistic(vehicle, from, at)
               .stream()
               .filter(l -> !l.startedInside() && l.fraction() < reach)
               .toList();
            int walls = 0;
            double covered = -1.0;

            for (HumveePicker.BallisticHit l : hits) {
               if (l.fraction() >= covered - 1.0E-6) {
                  walls++;
               }

               covered = Math.max(covered, l.exit());
            }

            if (walls == 1 && hits.get(0).material() != ArmorBallistics.Material.GLASS && (hits.get(0).part() == null || !hits.get(0).part().wheel())) {
               HumveePicker.BallisticHit first = hits.get(0);
               float before = man.getHealth();
               gunBullet(h, vehicle, gunner, from, out.multiply(-1.0), 10.0F);
               float loss = before - man.getHealth();
               lines.add(
                  "IVF-R53 "
                     + vehicle.variant().name()
                     + " side at "
                     + String.format(Locale.ROOT, "%.2f", dy - box.minY)
                     + " m up his body: "
                     + first.material()
                     + " "
                     + first.thicknessMm()
                     + " mm "
                     + (first.part() == null ? "hull" : first.part().id)
                     + ", lost "
                     + loss
               );
               return loss;
            }
         }
      }

      Vec3 at = new Vec3(centre.x(), box.minY + 0.15, centre.z());
      float before = man.getHealth();
      gunBullet(h, vehicle, gunner, at.add(out), out.multiply(-1.0), 10.0F);
      float loss = before - man.getHealth();
      lines.add("IVF-R53 " + vehicle.variant().name() + ": he leans on the side, no plate in front of him, lost " + loss);
      return loss;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-r53-engine"
   )
   public static void engineSmokeFollowsTheEngineDamage(GameTestHelper h) {
      int y = altitude(h);
      HumveeEntity humvee = wheeled(h, HumveeVariant.M1114, 0, y);
      Bmp2Entity bmp = tracked(h, TrackedSpec.T72A, 2, y);
      DamageSource source = h.getLevel().damageSources().generic();
      DoubleSupplier rolls = ModuleHits.rolls;
      ModuleHits.rolls = () -> 1.0;
      h.runAfterDelay(
         2L,
         () -> {
            try {
               h.assertTrue(humvee.fx() == 0 && bmp.fx() == 0, "No smoke before a hit");
               double failure = HumveeDamage.Part.ENGINE.failureJoules;
               humvee.damagePart(HumveeDamage.Part.ENGINE, failure * 0.3, source);
               h.runAfterDelay(
                  2L,
                  () -> {
                     int light = humvee.fx() & 3;
                     double power = humvee.rig().enginePower();
                     humvee.damagePart(HumveeDamage.Part.ENGINE, failure * 0.4, source);
                     bmp.damageModule(
                        TrackedBallistics.Module.ENGINE, TrackedBallistics.threshold(TrackedSpec.T72A, TrackedBallistics.Module.ENGINE) * 0.6, source
                     );
                     h.runAfterDelay(
                        2L,
                        () -> {
                           try {
                              int dark = humvee.fx() & 3;
                              int tank = bmp.fx() & 3;
                              System.out
                                 .println(
                                    "IVF-R53 engine smoke: 30 % "
                                       + light
                                       + " (power "
                                       + power
                                       + "), 70 % "
                                       + dark
                                       + " (power "
                                       + humvee.rig().enginePower()
                                       + "), T-72 60 % "
                                       + tank
                                       + " (integrity "
                                       + bmp.engineIntegrity()
                                       + ")"
                                 );
                              h.assertTrue(light == 1 && power <= 1.0, "A damaged engine smokes grey: " + light);
                              h.assertTrue(dark == 2 && humvee.rig().enginePower() < power, "A badly damaged one smokes dark and pulls weaker: " + dark);
                              h.assertTrue(tank >= 1, "The tank's engine deck smokes: " + tank);
                              h.succeed();
                           } finally {
                              ModuleHits.rolls = rolls;
                              cleanUp();
                           }
                        }
                     );
                  }
               );
            } catch (Error | RuntimeException var7) {
               ModuleHits.rolls = rolls;
               cleanUp();
               throw var7;
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 260,
      batch = "ivf-r53-cookoff"
   )
   public static void aPenetratedStowageCooksOffAndDestroysTheVehicle(GameTestHelper h) {
      int y = altitude(h);
      HumveeEntity btr = wheeled(h, HumveeVariant.BTR80UP, 0, y);
      HumveeEntity launcher = wheeled(h, HumveeVariant.BTR80UP, 3, y + 25);
      Player gunner = h.makeMockPlayer();
      Player man = rider(h);
      h.assertTrue(btr.mount(man, 0), "The driver gets in");
      DoubleSupplier rolls = ModuleHits.rolls;
      ModuleHits.rolls = () -> 0.0;
      ArrayList<MountedWeapons.Effect> sent = new ArrayList<>();
      BiConsumer<HumveeEntity, MountedWeapons.Effect> previous = MountedWeapons.effects;
      MountedWeapons.effects = (v, e) -> {
         previous.accept(v, e);
         if (v == btr && e.impact()) {
            sent.add(e);
         }
      };
      Vec3 stowage = HumveeInspectionLayout.anchor(HumveeVariant.BTR80UP, HumveeDamage.Part.AMMO);
      Vec3 at = world(btr, stowage);
      double kpvt = HumveeWeaponSystem.forVariant(HumveeVariant.BTR80UP).spec(HumveeWeaponSystem.Weapon.KPVT).velocity();
      MountedWeapons.testRound(
         launcher, gunner, HumveeWeaponSystem.Weapon.KPVT, at.add(turn(btr, new Vec3(10.0, 0.0, 0.0))), turn(btr, new Vec3(-kpvt, 0.0, 0.0))
      );
      h.runAfterDelay(5L, () -> {
         boolean started = btr.cookingOff();
         int fx = btr.fx();
         ModuleHits.rolls = rolls;
         h.runAfterDelay(90L, () -> {
            try {
               MountedWeapons.effects = previous;
               float loss = 200.0F - man.getHealth();
               System.out.println("IVF-R53 BTR cook-off: started " + started + " (fx " + fx + "), destroyed " + btr.isRemoved() + ", the driver lost " + loss);
               h.assertTrue(started && (fx & 8) != 0, "The penetrated stowage cooks off (fx " + fx + ")");
               h.assertTrue(btr.isRemoved(), "The cook-off destroys the BTR");
               h.assertTrue(loss >= ModuleRules.destroyedCrewDamage(true, false), "The crew is badly hurt: " + loss);
               String events = cookOffEvents(sent, btr.cookOffFireball(), at);
               System.out.println("IVF-R145I BTR cook-off events: " + events);
               h.assertTrue(events.startsWith("ok"), "The clients are told of the bursts and the end: " + events);
               h.succeed();
            } finally {
               MountedWeapons.effects = previous;
               MountedWeapons.dropRounds(launcher);
               cleanUp();
            }
         });
      });
   }

   private static String cookOffEvents(List<MountedWeapons.Effect> sent, double radius, Vec3 stowage) {
      int bursts = 0;
      int ends = 0;
      String fault = null;

      for (MountedWeapons.Effect e : sent) {
         if (e.cookOff()) {
            if (Math.abs(e.cookOffRadius() - radius) > 0.051) {
               fault = "radius " + e.cookOffRadius() + " for " + radius;
            }

            if (e.hitKind() == 0) {
               bursts++;
            }

            if (e.hitKind() == 3) {
               ends++;
               if (e.muzzle().subtract(stowage).length() > 1.5) {
                  fault = "the end is centred " + e.muzzle() + ", the stowage at " + stowage;
               }
            }

            try {
               FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
               WeaponNetwork.encodeEffects(new WeaponNetwork.Effects(e), buffer);
               MountedWeapons.Effect back = WeaponNetwork.decodeEffects(buffer).effect();
               if (!back.cookOff()
                  || back.hitKind() != e.hitKind()
                  || back.cookOffRadius() != e.cookOffRadius()
                  || back.muzzle().subtract(e.muzzle()).length() > 1.0E-9) {
                  fault = "the wire lost it: " + back;
               }
            } catch (RuntimeException var11) {
               fault = "the wire refused it: " + var11;
            }
         }
      }

      if (fault == null && bursts < 4) {
         fault = bursts + " bursts";
      }

      if (fault == null && ends != 1) {
         fault = ends + " ends";
      }

      return (fault == null ? "ok" : fault) + " (" + bursts + " bursts, " + ends + " end, fireball " + radius + " m, " + sent.size() + " impacts)";
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-r53-cookoff-tanks"
   )
   public static void tankAmmunitionCooksOffAndTheAbramsVentsIt(GameTestHelper h) {
      int y = altitude(h);
      Bmp2Entity t72 = tracked(h, TrackedSpec.T72A, 0, y);
      Bmp2Entity abrams = tracked(h, TrackedSpec.M1A2, 2, y);
      Bmp2Entity launcher = tracked(h, TrackedSpec.BMP2, 4, y + 25);
      Player gunner = h.makeMockPlayer();
      Player t72Man = rider(h);
      Player abramsMan = rider(h);
      h.assertTrue(t72.mount(t72Man, 0) && abrams.mount(abramsMan, 0), "The drivers get in");
      DoubleSupplier rolls = ModuleHits.rolls;
      ModuleHits.rolls = () -> 0.0;
      ArrayList<MountedWeapons.Effect> t72Sent = new ArrayList<>();
      ArrayList<MountedWeapons.Effect> abramsSent = new ArrayList<>();
      BiConsumer<Bmp2Entity, MountedWeapons.Effect> previous = MountedWeapons.trackedEffects;
      MountedWeapons.trackedEffects = (v, e) -> {
         previous.accept(v, e);
         if (e.impact()) {
            if (v == t72) {
               t72Sent.add(e);
            } else if (v == abrams) {
               abramsSent.add(e);
            }
         }
      };
      Vec3 carousel = t72.assembly().ballistics().stowagePoints().get(0);
      Vec3 bustle = abrams.assembly().ballistics().stowagePoints().get(0);
      double heat = 905.0;
      MountedWeapons.testTrackedRound(
         launcher, gunner, Bmp2Weapons.Ammo.HEAT_125, carousel.add(turn(t72, new Vec3(12.0, 0.0, 0.0))), turn(t72, new Vec3(-heat, 0.0, 0.0))
      );
      MountedWeapons.testTrackedRound(
         launcher, gunner, Bmp2Weapons.Ammo.HEAT_120, bustle.add(turn(abrams, new Vec3(0.0, 0.36, -12.0))), turn(abrams, new Vec3(0.0, -42.3, 1410.0))
      );
      h.runAfterDelay(
         6L,
         () -> {
            boolean t72Started = t72.cookingOff();
            boolean abramsStarted = abrams.cookingOff();
            ModuleHits.rolls = rolls;

            String packet;
            try {
               FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
               TrackedNetwork.encodeState(t72.assembly().packet(List.of()), buffer);
               int mask = TrackedNetwork.decodeState(buffer).damage();
               packet = (mask & TrackedBallistics.bit(TrackedBallistics.Module.AMMO)) != 0 ? null : "no stowage bit in " + mask;
            } catch (RuntimeException var17) {
               packet = var17.toString();
            }

            String packetFault = packet;
            h.runAfterDelay(
               90L,
               () -> {
                  try {
                     h.assertTrue(packetFault == null, "A T-72 cooking off still sends its state: " + packetFault);
                     float t72Loss = 200.0F - t72Man.getHealth();
                     float abramsLoss = 200.0F - abramsMan.getHealth();
                     System.out
                        .println(
                           "IVF-R53 tank cook-offs: T-72 started "
                              + t72Started
                              + " destroyed "
                              + t72.isRemoved()
                              + " crew lost "
                              + t72Loss
                              + "; Abrams started "
                              + abramsStarted
                              + " destroyed "
                              + abrams.isRemoved()
                              + " crew lost "
                              + abramsLoss
                        );
                     h.assertTrue(t72Started && t72.isRemoved(), "The T-72's carousel goes up and destroys it");
                     h.assertTrue(abramsStarted && abrams.isRemoved(), "The Abrams' bustle goes up");
                     h.assertTrue(
                        t72.turretTossed() && !abrams.turretTossed(),
                        "round 170: the carousel may throw the T-72's turret (the chance made certain), the Abrams' bustle never does"
                     );
                     h.assertTrue(t72Loss >= ModuleRules.destroyedCrewDamage(true, false), "The T-72's crew is badly hurt: " + t72Loss);
                     h.assertTrue(abramsLoss < t72Loss / 2.0F, "The Abrams' blow-out panels spare its crew: " + abramsLoss + " against " + t72Loss);
                     MountedWeapons.trackedEffects = previous;
                     String t72Events = cookOffEvents(t72Sent, t72.cookOffFireball(), carousel);
                     String abramsEvents = cookOffEvents(abramsSent, abrams.cookOffFireball(), bustle);
                     System.out.println("IVF-R145I tank cook-off events: T-72 " + t72Events + "; Abrams " + abramsEvents);
                     h.assertTrue(
                        t72Events.startsWith("ok") && abramsEvents.startsWith("ok"),
                        "The clients are told of both: T-72 " + t72Events + "; Abrams " + abramsEvents
                     );
                     h.assertTrue(t72.cookOffFireball() == 8.5 && abrams.cookOffFireball() < t72.cookOffFireball(), "A tank's fireball, the vented one smaller");
                     h.succeed();
                  } finally {
                     MountedWeapons.trackedEffects = previous;
                     MountedWeapons.dropRounds(launcher);
                     cleanUp();
                  }
               }
            );
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1600,
      batch = "ivf-r53-catalog"
   )
   public static void everyCatalogModelHasAnEngineAndItsAmmunition(GameTestHelper h) {
      int y = altitude(h);
      ArrayDeque<Object> queue = new ArrayDeque<>();
      queue.addAll(Arrays.asList(HumveeVariant.values()));
      queue.addAll(TrackedSpec.all());
      ArrayList<String> failures = new ArrayList<>();
      Runnable[] next = new Runnable[1];
      HumveeEntity wheeledLauncher = wheeled(h, HumveeVariant.BTR80UP, 3, y + 25);
      Bmp2Entity trackedLauncher = tracked(h, TrackedSpec.BMP2, 4, y + 25);
      Player gunner = h.makeMockPlayer();
      DoubleSupplier rolls = ModuleHits.rolls;
      DoubleConsumer chances = ModuleHits.chances;
      String[] label = new String[]{""};
      LinkedHashMap<String, Double> rolled = new LinkedHashMap<>();
      ArrayList<String> started = new ArrayList<>();
      ModuleHits.rolls = () -> 0.0;
      ModuleHits.chances = c -> rolled.putIfAbsent(label[0], c);
      Consumer<MountedWeapons.VehicleHit> hits = MountedWeapons.vehicleHits;
      MountedWeapons.vehicleHits = hit -> {
         if (label[0].matches("(bmp2|t72a) [A-Z_0-9]+")) {
            System.out
               .println(
                  "IVF-R145I layer "
                     + label[0]
                     + ": "
                     + hit.layer()
                     + " "
                     + hit.part()
                     + " "
                     + hit.material()
                     + " "
                     + String.format(Locale.ROOT, "%.0f/%.0f mm ", hit.thicknessMm(), hit.effectiveMm())
                     + hit.outcome()
               );
         }
      };
      double kpvt = HumveeWeaponSystem.forVariant(HumveeVariant.BTR80UP).spec(HumveeWeaponSystem.Weapon.KPVT).velocity();
      Runnable restore = () -> {
         ModuleHits.rolls = rolls;
         ModuleHits.chances = chances;
         MountedWeapons.vehicleHits = hits;
         MountedWeapons.dropRounds(wheeledLauncher);
         MountedWeapons.dropRounds(trackedLauncher);
      };
      next[0] = () -> {
         if (queue.isEmpty()) {
            restore.run();
            rolled.forEach((k, v) -> System.out.println("IVF-R145I chance " + k + " " + String.format(Locale.ROOT, "%.2f", v)));
            System.out.println("IVF-R145I cooked off: " + started.size() + " models: " + String.join(", ", started));
            double cannon = rolled.getOrDefault("bmp2 AP_HIGH", -1.0);
            double dart = rolled.getOrDefault("t72a APFSDS_125", -1.0);
            double jet = rolled.getOrDefault("t72a HEAT_125", -1.0);
            if (!(cannon >= 0.25) || !(dart >= 0.6) || !(jet >= 0.8)) {
               failures.add("cook-off chances: 30 mm AP into a BMP-2 " + cannon + ", a dart into a T-72 " + dart + ", a jet " + jet);
            }

            failures.forEach(f -> System.out.println("IVF-R53-FAIL " + f));
            cleanUp();
            h.assertTrue(failures.isEmpty(), failures.size() + " models without their modules, first: " + (failures.isEmpty() ? "" : failures.get(0)));
            h.succeed();
         } else {
            Object model = queue.poll();
            Entity spawned = null;
            ArrayList<Runnable> shots = new ArrayList<>();
            int always = 0;

            try {
               if (model instanceof HumveeVariant v) {
                  HumveeEntity e = wheeled(h, v, 0, y);
                  spawned = e;
                  VehicleWorld manager = VehicleWorld.get(h.getLevel());

                  for (HumveeDamage.Part part : v.armed() ? List.of(HumveeDamage.Part.ENGINE, HumveeDamage.Part.AMMO) : List.of(HumveeDamage.Part.ENGINE)) {
                     Vec3 anchor = HumveeInspectionLayout.anchor(v, part);
                     if (anchor == null) {
                        failures.add(v + ": no " + part);
                     } else {
                        boolean met = false;

                        for (Vec3 d : List.of(Vec3.X, Vec3.Y, Vec3.Z)) {
                           Vec3 c = world(e, anchor);
                           Vec3 axis = turn(e, d.multiply(5.0));
                           met |= manager.ballistic(e, c.add(axis), c.subtract(axis)).stream().anyMatch(l -> l.part() == part);
                        }

                        if (!met) {
                           failures.add(v + ": a ray through the " + part + " does not meet it");
                        }
                     }
                  }

                  Vec3 anchor = v.armed() ? HumveeInspectionLayout.anchor(v, HumveeDamage.Part.AMMO) : null;
                  if (anchor != null) {
                     for (Vec3 d : List.of(Vec3.X, Vec3.X.multiply(-1.0), Vec3.Y, Vec3.Z.multiply(-1.0))) {
                        Vec3 at = world(e, anchor);
                        shots.add(
                           () -> {
                              label[0] = v.name() + " KPVT";
                              MountedWeapons.testRound(
                                 wheeledLauncher, gunner, HumveeWeaponSystem.Weapon.KPVT, at.add(turn(e, d.multiply(10.0))), turn(e, d.multiply(-kpvt))
                              );
                           }
                        );
                     }
                  }
               } else if (model instanceof TrackedSpec spec) {
                  Bmp2Entity b = tracked(h, spec, 0, y);
                  spawned = b;
                  TrackedBallistics ballistics = b.assembly().ballistics();
                  Vec3 engine = b.hullPose().worldPoint(spec.engine());
                  if (ballistics.cast(engine.add(turn(b, new Vec3(0.0, 5.0, 0.0))), engine.subtract(turn(b, new Vec3(0.0, 5.0, 0.0))))
                     .stream()
                     .noneMatch(l -> l.module() == TrackedBallistics.Module.ENGINE)) {
                     failures.add(spec.entityId() + ": no engine on a ray through it");
                  }

                  List<Vec3> stowage = ballistics.stowagePoints();
                  if (stowage.isEmpty()) {
                     failures.add(spec.entityId() + ": no ammunition stowage");
                  }

                  for (Vec3 at : stowage) {
                     if (ballistics.cast(at.add(turn(b, new Vec3(6.0, 0.0, 0.0))), at.subtract(turn(b, new Vec3(6.0, 0.0, 0.0))))
                        .stream()
                        .noneMatch(l -> l.module() == TrackedBallistics.Module.AMMO)) {
                        failures.add(spec.entityId() + ": no ammunition on a ray through it");
                     }
                  }

                  if (!stowage.isEmpty()) {
                     Vec3 at = stowage.get(0);

                     for (Bmp2Weapons.Ammo ammo : spec == TrackedSpec.BMP2
                        ? List.of(Bmp2Weapons.Ammo.AP)
                        : (spec == TrackedSpec.T72A ? List.of(Bmp2Weapons.Ammo.APFSDS_125, Bmp2Weapons.Ammo.HEAT_125) : List.<Bmp2Weapons.Ammo>of())) {
                        shots.add(
                           () -> {
                              label[0] = spec.entityId() + " " + ammo;
                              double speed = MountedWeapons.trackedSpeed(ammo);
                              MountedWeapons.testTrackedRound(
                                 trackedLauncher, gunner, ammo, at.add(turn(b, new Vec3(12.0, 0.0, 0.0))), turn(b, new Vec3(-speed, 0.0, 0.0))
                              );
                           }
                        );
                     }

                     if (spec == TrackedSpec.BMP2) {
                        shots.add(
                           () -> {
                              label[0] = "bmp2 AP_HIGH";
                              double speed = MountedWeapons.trackedSpeed(Bmp2Weapons.Ammo.AP);
                              Vec3 dx = new Vec3(Math.cos(Math.PI / 6), Math.sin(Math.PI / 6), 0.0);
                              MountedWeapons.testTrackedRound(
                                 trackedLauncher, gunner, Bmp2Weapons.Ammo.AP, at.add(turn(b, dx.multiply(12.0))), turn(b, dx.multiply(-speed))
                              );
                           }
                        );
                     }

                     always = shots.size();

                     for (Vec3 d : List.of(Vec3.X, Vec3.X.multiply(-1.0), Vec3.Y)) {
                        shots.add(
                           () -> {
                              label[0] = spec.entityId() + " HEAT_125 " + d;
                              MountedWeapons.testTrackedRound(
                                 trackedLauncher, gunner, Bmp2Weapons.Ammo.HEAT_125, at.add(turn(b, d.multiply(12.0))), turn(b, d.multiply(-905.0))
                              );
                           }
                        );
                     }
                  }
               }
            } catch (Error | RuntimeException var30) {
               failures.add(model + ": " + var30);
            }

            Entity vehicle = spawned;
            Runnable after = () -> {
               if (vehicle != null) {
                  vehicle.discard();
               }

               h.runAfterDelay(2L, () -> next[0].run());
            };
            if (vehicle != null && !shots.isEmpty()) {
               untilCookOff(h, vehicle, shots, 0, always, on -> {
                  String name = model instanceof HumveeVariant v ? v.name() : ((TrackedSpec)model).entityId();
                  if (on) {
                     started.add(name);
                  } else {
                     failures.add(name + ": a round into its stowage does not set it off");
                  }

                  after.run();
               });
            } else {
               after.run();
            }
         }
      };
      next[0].run();
   }

   private static void untilCookOff(GameTestHelper h, Entity vehicle, List<Runnable> shots, int index, int always, Consumer<Boolean> done) {
      boolean on = vehicle instanceof Bmp2Entity b ? b.cookingOff() : ((HumveeEntity)vehicle).cookingOff();
      if (index < shots.size() && (!on || index < always)) {
         shots.get(index).run();
         h.runAfterDelay(3L, () -> untilCookOff(h, vehicle, shots, index + 1, always, done));
      } else {
         done.accept(on);
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-r53-grenade"
   )
   public static void aGrenadeBesideAHumveeBreaksTheWheelAndTheWindow(GameTestHelper h) {
      int y = altitude(h);
      HumveeEntity humvee = wheeled(h, HumveeVariant.M1167, 0, y);
      ArrayList<String> lines = new ArrayList<>();
      Consumer<String> previous = VehicleExplosions.applied;
      VehicleExplosions.applied = line -> {
         previous.accept(line);
         lines.add(line);
      };
      Consumer<String> seen = VehicleExplosions.detonations;
      VehicleExplosions.detonations = line -> {
         seen.accept(line);
         lines.add(line);
      };
      h.runAfterDelay(
         2L,
         () -> {
            try {
               Vec3 wheel = HumveeInspectionLayout.anchor(HumveeVariant.M1167, HumveeDamage.Part.LEFT_FRONT);
               double out = Math.signum(wheel.x());
               int pane = out > 0.0 ? 0 : 1;
               Vec3 at = world(humvee, wheel.add(new Vec3(out * 0.85, 0.2, 0.0)));
               float hull = humvee.hullHealth();
               h.getLevel().explode(null, at.x(), at.y(), at.z(), 1.3F, ExplosionInteraction.NONE);
               HumveeDamage d = humvee.damageState();
               lines.forEach(System.out::println);
               System.out
                  .println(
                     "IVF-R53 grenade at the left front wheel: wheel "
                        + (
                           d.broken(HumveeDamage.Part.LEFT_FRONT)
                              ? "broken"
                              : ((d.puncturedMask() & HumveeDamage.Part.LEFT_FRONT.bit()) != 0 ? "flat" : "whole")
                        )
                        + ", door beside it "
                        + String.format(Locale.ROOT, "%.2f", Math.min(d.integrity(HumveeDamage.Part.HATCH1), d.integrity(HumveeDamage.Part.HATCH2)))
                        + ", glass on that side "
                        + (windowHit(humvee, pane) ? "hit" : "whole")
                        + ", hull "
                        + hull
                        + " -> "
                        + humvee.hullHealth()
                  );
               h.assertTrue(!lines.isEmpty(), "The explosion went to the vehicle as a blast of its strength");
               h.assertTrue(
                  d.broken(HumveeDamage.Part.LEFT_FRONT) || (d.puncturedMask() & HumveeDamage.Part.LEFT_FRONT.bit()) != 0,
                  "The wheel it lay at is broken or burst"
               );
               h.assertTrue(windowHit(humvee, pane), "The window over it breaks or cracks (round 233: armoured glass cracks)");
               h.assertTrue(hull - humvee.hullHealth() < 60.0F, "A grenade off the hull costs the hull little: " + (hull - humvee.hullHealth()));
               h.succeed();
            } finally {
               VehicleExplosions.applied = previous;
               VehicleExplosions.detonations = seen;
               cleanUp();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-r53-c4"
   )
   public static void aC4OnTheBtrBreaksThePartItIsOnAndTheHull(GameTestHelper h) {
      int y = altitude(h);
      HumveeEntity stuck = wheeled(h, HumveeVariant.BTR80UP, 0, y);
      HumveeEntity off = wheeled(h, HumveeVariant.BTR80UP, 2, y);
      Player man = rider(h);
      h.assertTrue(stuck.mount(man, 3), "A trooper gets in");
      h.runAfterDelay(
         4L,
         () -> {
            try {
               stuck.positionRider(man);
               Vec3 hip = stuck.variant().seats().get(3);
               double side = Math.signum(hip.x());
               Vec3 target = world(stuck, chest(hip));
               Vec3 from = target.add(turn(stuck, new Vec3(side * 4.0, 0.0, 0.0)));
               HumveePicker.BallisticHit face = VehicleWorld.get(h.getLevel())
                  .ballistic(stuck, from, target)
                  .stream()
                  .filter(l -> !l.internal())
                  .findFirst()
                  .orElseThrow();
               HumveeDamage.Part part = face.part();
               Vec3 at = face.point().add(face.normal().multiply(0.11));
               Vec3 offAt = world(off, stuck.variant().seats().get(3).add(new Vec3(0.0, 0.4, 0.0))).add(turn(off, new Vec3(side * 4.5, 0.0, 0.0)));
               float hull = stuck.hullHealth();
               float offHull = off.hullHealth();
               float before = man.getHealth();
               h.getLevel().explode(null, at.x(), at.y(), at.z(), 4.0F, ExplosionInteraction.NONE);
               h.getLevel().explode(null, offAt.x(), offAt.y(), offAt.z(), 4.0F, ExplosionInteraction.NONE);
               float lost = stuck.isRemoved() ? hull : hull - stuck.hullHealth();
               float offLost = offHull - off.hullHealth();
               float hurt = before - man.getHealth();
               System.out
                  .println(
                     "IVF-R53 C4 on the BTR's side at "
                        + (part == null ? "the hull" : part.id)
                        + " ("
                        + face.thicknessMm()
                        + " mm): hull -"
                        + lost
                        + ", the trooper behind -"
                        + hurt
                        + "; 3 m off the side: hull -"
                        + offLost
                  );
               if (part != null && !stuck.isRemoved()) {
                  h.assertTrue(stuck.damageState().broken(part), "The charge breaks the " + part.id + " it lies on");
               }

               h.assertTrue(lost >= 100.0F, "A charge on the side costs the BTR's hull a great deal: " + lost);
               h.assertTrue(offLost < lost / 4.0F, "A charge off the hull far less: " + offLost + " against " + lost);
               h.assertTrue(hurt >= 20.0F, "The trooper behind the plate is badly hurt: " + hurt);
               h.succeed();
            } finally {
               cleanUp();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-r53-c4-tank"
   )
   public static void aC4OnATankRoofCostsMoreThanOnItsFrontAndAVestInsideWrecksABtr(GameTestHelper h) {
      int y = altitude(h);
      Bmp2Entity roof = tracked(h, TrackedSpec.T72A, 0, y);
      Bmp2Entity front = tracked(h, TrackedSpec.T72A, 2, y);
      HumveeEntity btr = wheeled(h, HumveeVariant.BTR80UP, 1, y);
      Player bomber = rider(h);
      Player neighbour = rider(h);
      h.assertTrue(btr.mount(bomber, 4) && btr.mount(neighbour, 5), "Two troopers get in");
      h.runAfterDelay(
         30L,
         () -> {
            try {
               btr.positionRider(bomber);
               btr.positionRider(neighbour);
               Vec3 deckTop = roof.hullPose().worldPoint(new Vec3(0.0, 4.0, -3.0));
               TrackedBallistics.Hit deck = roof.assembly()
                  .ballistics()
                  .cast(deckTop, roof.hullPose().worldPoint(new Vec3(0.0, 0.0, -3.0)))
                  .stream()
                  .filter(TrackedBallistics.Hit::envelope)
                  .findFirst()
                  .orElseThrow();
               Vec3 nose = front.hullPose().worldPoint(new Vec3(0.0, 1.2, 8.0));
               TrackedBallistics.Hit glacis = front.assembly()
                  .ballistics()
                  .cast(nose, front.hullPose().worldPoint(new Vec3(0.0, 1.2, 0.0)))
                  .stream()
                  .filter(TrackedBallistics.Hit::envelope)
                  .findFirst()
                  .orElseThrow();
               float r0 = roof.hullHealth();
               float f0 = front.hullHealth();
               Vec3 a = deck.point().add(deck.normal().multiply(0.11));
               Vec3 b = glacis.point().add(glacis.normal().multiply(0.11));
               h.getLevel().explode(null, a.x(), a.y(), a.z(), 4.0F, ExplosionInteraction.NONE);
               h.getLevel().explode(null, b.x(), b.y(), b.z(), 4.0F, ExplosionInteraction.NONE);
               float roofLost = roof.isRemoved() ? r0 : r0 - roof.hullHealth();
               float frontLost = front.isRemoved() ? f0 : f0 - front.hullHealth();
               float btrHull = btr.hullHealth();
               float neighbourBefore = neighbour.getHealth();
               net.minecraft.world.phys.Vec3 centre = bomber.getBoundingBox().getCenter();
               ArrayList<String> lines = new ArrayList<>();
               Consumer<String> previous = VehicleExplosions.applied;
               VehicleExplosions.applied = line -> {
                  previous.accept(line);
                  lines.add(line);
               };
               Consumer<String> seen = VehicleExplosions.detonations;
               VehicleExplosions.detonations = line -> {
                  seen.accept(line);
                  lines.add(line);
               };
               System.out
                  .println(
                     "IVF-R53 vest at "
                        + centre
                        + ", BTR at "
                        + btr.position()
                        + " box "
                        + btr.getBoundingBox()
                        + ", bomber riding "
                        + (bomber.getVehicle() == btr)
                        + ", entities round it "
                        + h.getLevel().getEntities((Entity)null, new AABB(centre, centre).inflate(9.0)).stream().map(e -> e.getType().toShortString()).toList()
                        + ", neighbour removed "
                        + neighbour.isRemoved()
                        + " at "
                        + neighbour.position()
                        + " box "
                        + neighbour.getBoundingBox()
                        + " in level "
                        + (h.getLevel().getEntity(neighbour.getId()) != null)
                        + " health "
                        + neighbour.getHealth()
                  );

               try {
                  h.getLevel().explode(bomber, centre.x, centre.y, centre.z, 4.0F, ExplosionInteraction.NONE);
               } finally {
                  VehicleExplosions.applied = previous;
                  VehicleExplosions.detonations = seen;
               }

               lines.forEach(System.out::println);
               float vestLost = btr.isRemoved() ? btrHull : btrHull - btr.hullHealth();
               float neighbourLost = neighbourBefore - neighbour.getHealth();
               System.out
                  .println(
                     "IVF-R53 C4 on a T-72: roof ("
                        + deck.thicknessMm()
                        + " mm) hull -"
                        + roofLost
                        + ", front ("
                        + glacis.thicknessMm()
                        + " mm) hull -"
                        + frontLost
                        + "; a vest inside a BTR: hull -"
                        + vestLost
                        + " (destroyed "
                        + btr.isRemoved()
                        + "), the neighbour -"
                        + neighbourLost
                  );
               h.assertTrue(roofLost > 3.0F * frontLost && roofLost >= 20.0F, "The roof costs far more than the front: " + roofLost + " against " + frontLost);
               h.assertTrue(frontLost < 15.0F, "The front shrugs it off: " + frontLost);
               h.assertTrue(vestLost >= 250.0F, "A vest inside wrecks the BTR: " + vestLost);
               h.assertTrue(neighbourLost >= 20.0F, "The man next to the bomber is badly hurt: " + neighbourLost);
               h.succeed();
            } finally {
               cleanUp();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-r53-c4-stick"
   )
   public static void aC4ThrownOnATankSticksToItsArmour(GameTestHelper h) {
      int y = altitude(h);
      Bmp2Entity tank = tracked(h, TrackedSpec.T72A, 0, y);
      h.runAfterDelay(
         2L,
         () -> {
            try {
               Vec3 above = tank.hullPose().worldPoint(new Vec3(0.0, 4.0, -3.0));
               Vec3 below = tank.hullPose().worldPoint(new Vec3(0.0, 0.0, -3.0));
               C4Compat.Found found = C4Compat.find(h.getLevel(), ForgeGeometry.minecraft(above), ForgeGeometry.minecraft(below), 0.11);
               h.assertTrue(found != null && found.vehicle() == tank, "The charge finds the tank's plate on its way: " + found);
               C4Attachment.Pose pose = C4Compat.pose(
                  h.getLevel(), tank.getUUID(), found.stick().localOffset(), found.stick().localNormal(), found.stick().part(), 1.0F
               );
               h.assertTrue(
                  pose != null && pose.position().subtract(found.position()).length() < 1.0E-6,
                  "It stays where it stuck: " + (pose == null ? null : pose.position()) + " against " + found.position()
               );
               double height = tank.hullPose().rotation().conjugate().rotate(found.position().subtract(tank.hullPose().position())).y();
               h.assertTrue(height > 1.6 && height < 2.3, "On the engine deck, not in the air over the tank's box: " + height);
               h.succeed();
            } finally {
               cleanUp();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-r53-flpv-grenade"
   )
   public static void aModsOwnGrenadeIsTakenAsAGrenadesBlast(GameTestHelper h) {
      int y = altitude(h);
      HumveeEntity grenade = wheeled(h, HumveeVariant.M1167, 0, y);
      HumveeEntity amount = wheeled(h, HumveeVariant.M1167, 2, y);
      Player thrower = h.makeMockPlayer();
      h.runAfterDelay(
         2L,
         () -> {
            String type = Snowball.class.getName();
            ArrayList<String> lines = new ArrayList<>();
            Consumer<String> previous = VehicleExplosions.applied;
            VehicleExplosions.applied = line -> {
               previous.accept(line);
               lines.add(line);
            };

            try {
               double[] lost = new double[2];
               int k = 0;

               for (HumveeEntity v : List.of(grenade, amount)) {
                  if (v == grenade) {
                     VehicleExplosions.CHARGES.put(type, 1.3);
                  }

                  Vec3 at = world(v, new Vec3(2.2, 0.6, 0.3));
                  Snowball ball = (Snowball)EntityType.SNOWBALL.create(h.getLevel());
                  ball.setPos(at.x(), at.y(), at.z());
                  double before = 0.0;

                  for (HumveeDamage.Part p : HumveeDamage.Part.values()) {
                     before += 1.0 - v.damageState().integrity(p);
                  }

                  v.hurt(h.getLevel().damageSources().explosion(ball, thrower), 180.0F);
                  double after = 0.0;

                  for (HumveeDamage.Part p : HumveeDamage.Part.values()) {
                     after += 1.0 - v.damageState().integrity(p);
                  }

                  lost[k++] = after - before;
                  VehicleExplosions.CHARGES.remove(type);
               }

               System.out
                  .println(
                     "IVF-R53 a mod's grenade 1 m off a Humvee's side: as a grenade "
                        + String.format(Locale.ROOT, "%.2f", lost[0])
                        + " parts lost ("
                        + lines
                        + "), as 180 points of damage "
                        + String.format(Locale.ROOT, "%.2f", lost[1])
                  );
               h.assertTrue(!lines.isEmpty() && lines.get(0).contains("power 1.3"), "A known grenade is a blast of its strength");
               h.assertTrue(lost[0] > 0.0, "It breaks what it is next to: " + lost[0]);
               h.assertTrue(lost[0] < lost[1], "Less than its damage on a man would make of it: " + lost[0] + " against " + lost[1]);
               h.succeed();
            } finally {
               VehicleExplosions.applied = previous;
               VehicleExplosions.CHARGES.remove(type);
               cleanUp();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-r73-tacz-rpg"
   )
   public static void theGunModsRpgRocketGoesThroughATanksSide(GameTestHelper h) {
      int y = altitude(h);
      Bmp2Entity jet = tracked(h, TrackedSpec.T72A, 0, y);
      Bmp2Entity old = tracked(h, TrackedSpec.T72A, 2, y);
      Player shooter = rider(h);
      Function<Entity, String> ammo = MountedWeapons.ammoOf;
      h.runAfterDelay(
         10L,
         () -> {
            try {
               int[] shots = new int[2];
               float[] lost = new float[2];
               ArrayList<String> lines = new ArrayList<>();

               for (int k = 0; k < 2; k++) {
                  Bmp2Entity tank = k == 0 ? jet : old;
                  boolean rocket = k == 0;
                  MountedWeapons.ammoOf = e -> rocket && e instanceof Snowball ? "tacz:rpg_rocket" : null;
                  float before = tank.hullHealth();
                  Vec3 outside = world(tank, new Vec3(6.0, 1.35, -0.5));
                  Vec3 inward = turn(tank, new Vec3(-1.0, 0.0, 0.0));
                  TrackedBallistics.Hit side = tank.assembly()
                     .ballistics()
                     .cast(outside, world(tank, new Vec3(0.0, 1.35, -0.5)))
                     .stream()
                     .filter(TrackedBallistics.Hit::envelope)
                     .findFirst()
                     .orElseThrow();
                  if (k == 0) {
                     lines.add("side " + side.thicknessMm() + " mm");
                  }

                  while (!tank.isRemoved() && shots[k] < 12) {
                     shots[k]++;
                     Vec3 from = side.point().subtract(inward.multiply(2.5));
                     gunBullet(h, tank, shooter, from, inward, 20.0F);
                     if (!tank.isRemoved()) {
                        Vec3 c = side.point().add(side.normal().multiply(0.15));
                        h.getLevel().explode(null, c.x(), c.y(), c.z(), 8.5F, ExplosionInteraction.NONE);
                     }
                  }

                  lost[k] = tank.isRemoved() ? before : before - tank.hullHealth();
                  lines.add(
                     (rocket ? "PG-7VL jet" : "bullet + blast only")
                        + ": "
                        + shots[k]
                        + " rockets, hull -"
                        + lost[k]
                        + (tank.isRemoved() ? " (destroyed)" : " of " + before)
                  );
               }

               System.out.println("IVF-R73 TaCZ RPG-7 into a T-72's side: " + lines);
               h.assertTrue(jet.isRemoved() && shots[0] <= 4, "The shaped charge knocks the tank out in a few rockets: " + lines);
               h.assertTrue(!old.isRemoved() || shots[1] > shots[0], "Without the jet it took more than with it: " + lines);
               h.succeed();
            } finally {
               MountedWeapons.ammoOf = ammo;
               cleanUp();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 400,
      batch = "ivf-r73-tank-charges"
   )
   public static void chargesAndRocketsATankTakes(GameTestHelper h) {
      int y = altitude(h);
      Player shooter = rider(h);
      Function<Entity, String> ammo = MountedWeapons.ammoOf;

      record Place(String name, boolean rocket, Vec3 outside, Vec3 inside) {
      }

      List<Place> places = List.of(
         new Place("C4 engine deck", false, new Vec3(0.0, 4.0, -3.0), new Vec3(0.0, 0.0, -3.0)),
         new Place("C4 turret roof", false, new Vec3(0.3, 5.0, 0.2), new Vec3(0.3, 0.0, 0.2)),
         new Place("C4 hull side", false, new Vec3(6.0, 1.35, -0.5), new Vec3(0.0, 1.35, -0.5)),
         new Place("C4 hull front", false, new Vec3(0.0, 1.2, 8.0), new Vec3(0.0, 1.2, 0.0)),
         new Place("RPG-7 hull side", true, new Vec3(6.0, 1.35, -0.5), new Vec3(0.0, 1.35, -0.5)),
         new Place("RPG-7 turret side", true, new Vec3(6.0, 2.3, 0.2), new Vec3(0.0, 2.3, 0.2)),
         new Place("RPG-7 hull front", true, new Vec3(0.0, 1.2, 8.0), new Vec3(0.0, 1.2, 0.0))
      );
      ArrayList<Bmp2Entity> tanks = new ArrayList<>();

      for (int i = 0; i < places.size(); i++) {
         tanks.add(tracked(h, TrackedSpec.T72A, 2 * i, y));
      }

      Bmp2Entity burning = tracked(h, TrackedSpec.T72A, 1, y);
      int[] counts = new int[places.size()];
      h.runAfterDelay(
         30L,
         () -> {
            ArrayList<String> lines = new ArrayList<>();

            try {
               MountedWeapons.ammoOf = ex -> ex instanceof Snowball ? "tacz:rpg_rocket" : null;

               for (int i = 0; i < places.size(); i++) {
                  Place p = places.get(i);
                  Bmp2Entity tank = tanks.get(i);
                  float before = tank.hullHealth();
                  int n = 0;
                  TrackedBallistics.Hit hit = tank.assembly()
                     .ballistics()
                     .cast(world(tank, p.outside()), world(tank, p.inside()))
                     .stream()
                     .filter(TrackedBallistics.Hit::envelope)
                     .findFirst()
                     .orElse(null);
                  if (hit == null) {
                     lines.add(p.name() + ": no plate");
                  } else {
                     Vec3 inward = world(tank, p.inside()).subtract(world(tank, p.outside())).normalized();

                     while (!tank.isRemoved() && n < 40) {
                        n++;
                        if (p.rocket()) {
                           gunBullet(h, tank, shooter, hit.point().subtract(inward.multiply(2.5)), inward, 20.0F);
                        }

                        Vec3 c = hit.point().add(hit.normal().multiply(0.11));
                        if (!tank.isRemoved()) {
                           h.getLevel().explode(null, c.x(), c.y(), c.z(), p.rocket() ? 8.5F : 4.0F, ExplosionInteraction.NONE);
                        }
                     }

                     counts[i] = tank.isRemoved() ? n : 99;
                     lines.add(
                        String.format(
                           Locale.ROOT,
                           "%s (%.0f mm): %d to destroy%s, mask %d, cook-off %b",
                           p.name(),
                           hit.thicknessMm(),
                           n,
                           tank.isRemoved() ? "" : " (still " + tank.hullHealth() + " of " + before + ")",
                           tank.damageMask(),
                           tank.cookingOff()
                        )
                     );
                  }
               }

               System.out.println("IVF-R73 T-72 charges: " + String.join("; ", lines));
               h.assertTrue(counts[0] <= 8, "C4 on the engine deck cuts it: " + lines.get(0));
               h.assertTrue(counts[3] >= 30, "C4 on the front does next to nothing: " + lines.get(3));
               h.assertTrue(counts[4] <= 4 && counts[5] <= 3, "RPG-7 rockets into the side: " + lines.get(4) + "; " + lines.get(5));
               TrackedBallistics.Hit deck = burning.assembly()
                  .ballistics()
                  .cast(world(burning, new Vec3(0.0, 4.0, -3.0)), world(burning, new Vec3(0.0, 0.0, -3.0)))
                  .stream()
                  .filter(TrackedBallistics.Hit::envelope)
                  .findFirst()
                  .orElseThrow();
               Vec3 c = deck.point().add(deck.normal().multiply(0.11));

               for (int k = 0; k < 4; k++) {
                  h.getLevel().explode(null, c.x(), c.y(), c.z(), 4.0F, ExplosionInteraction.NONE);
               }

               float left = burning.hullHealth();
               h.runAfterDelay(115L, () -> {
                  try {
                     System.out.println("IVF-R73 four C4 on a T-72's deck: hull " + left + " after the blasts, burnt out " + burning.isRemoved());
                     h.assertTrue(burning.isRemoved(), "Four C4 on the deck and the fire burn the tank out: " + burning.hullHealth());
                     h.succeed();
                  } finally {
                     cleanUp();
                  }
               });
            } catch (AssertionError | RuntimeException var19) {
               cleanUp();
               throw var19;
            } finally {
               MountedWeapons.ammoOf = ammo;
            }
         }
      );
   }

   private static List<VehicleWreckEntity> wrecksNear(GameTestHelper h, Vec3 at) {
      return h.getLevel()
         .getEntitiesOfClass(VehicleWreckEntity.class, new AABB(at.x() - 4.0, at.y() - 4.0, at.z() - 4.0, at.x() + 4.0, at.y() + 4.0, at.z() + 4.0), e -> !e.isRemoved());
   }

   private static int command(GameTestHelper h, String line) {
      MinecraftServer server = h.getLevel().getServer();

      try {
         return server.getCommands().getDispatcher().execute(line, server.createCommandSourceStack().withSuppressedOutput());
      } catch (CommandSyntaxException var4) {
         throw new AssertionError("/" + line + ": " + var4.getMessage());
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-r145j-wrecks"
   )
   public static void aBurntOutVehicleLeavesItsWreckOnlyWhenTheWorldKeepsThem(GameTestHelper h) {
      int y = altitude(h);
      ServerLevel level = h.getLevel();
      IvfSettings settings = IvfSettings.get(level.getServer());
      boolean was = settings.wrecks();
      Function<Entity, String> ammo = MountedWeapons.ammoOf;
      HumveeEntity off = wheeled(h, HumveeVariant.M1167, 0, y);
      HumveeEntity humvee = wheeled(h, HumveeVariant.M1167, 1, y);
      Bmp2Entity tank = tracked(h, TrackedSpec.T72A, 2, y);
      HumveeEntity btr = wheeled(h, HumveeVariant.BTR80UP, 4, y);
      Player shooter = rider(h);
      ArrayList<Entity> made = new ArrayList<>();
      h.runAfterDelay(
         10L,
         () -> {
            try {
               DamageSource source = level.damageSources().generic();
               h.assertTrue(
                  command(h, "ivf vehtroop false") == 1 && !settings.wrecks() && command(h, "ivf vehtroop") == 0, "/ivf vehtroop false turns the wrecks off"
               );
               Vec3 offAt = ForgeGeometry.physics(off.position());
               off.applyWeaponDamage(100000.0F, source);
               h.assertTrue(off.isRemoved() && IvfFleetApi.isWreck(off), "The Humvee burns out (removed, a wreck for the bounty)");
               h.assertTrue(wrecksNear(h, offAt).isEmpty(), "With the setting off a burnt-out vehicle leaves nothing");
               h.assertTrue(
                  command(h, "ivf vehtroop true") == 1 && settings.wrecks() && command(h, "ivf vehtroop") == 1,
                  "/ivf vehtroop true turns them on, and without an argument tells so"
               );
               h.assertTrue(IvfSettings.load(settings.save(new CompoundTag())).wrecks(), "The setting is saved with the world");
               MountedWeapons.ammoOf = ex -> "tacz:762x39";
               Vec3 door = world(humvee, new Vec3(0.0, 1.2, 0.3));
               gunBullet(h, humvee, shooter, door.add(turn(humvee, new Vec3(4.0, 0.0, 0.0))), turn(humvee, new Vec3(-1.0, 0.0, 0.0)), 10.0F);
               List<HitMarks.Mark> marks = humvee.hitMarks().marks();
               h.assertTrue(!marks.isEmpty(), "The bullet marked the Humvee");
               HashMap<Entity, Vec3> at = new HashMap<>();

               for (Entity v : List.of(humvee, tank, btr)) {
                  at.put(v, ForgeGeometry.physics(v.position()));
               }

               humvee.applyWeaponDamage(100000.0F, source);
               tank.applyHullDamage(100000.0F, source);
               btr.applyWeaponDamage(100000.0F, source);
               ArrayList<String> lines = new ArrayList<>();
               VehicleWreckEntity humveeWreck = null;
               VehicleWreckEntity tankWreck = null;

               for (Entity v : List.of(humvee, tank, btr)) {
                  h.assertTrue(v.isRemoved() && IvfFleetApi.isWreck(v), v + " is removed and a wreck by the fleet API when it goes");
                  List<VehicleWreckEntity> found = wrecksNear(h, at.get(v));
                  h.assertTrue(found.size() == 1, "One wreck where " + v + " stood: " + found.size());
                  VehicleWreckEntity w = found.get(0);
                  String model = v instanceof Bmp2Entity b ? b.spec().entityId() : ((HumveeEntity)v).variant().id();
                  h.assertTrue(
                     w.model().equals(model) && w.tracked() == (v instanceof Bmp2Entity), "The wreck is of the vehicle's model: " + w.model() + " for " + model
                  );
                  h.assertTrue(
                     !IvfFleetApi.isIvfVehicle(w) && !MountedWeapons.groundVehicle(w) && !IvfFleetApi.isDestroyed(w),
                     "A wreck is no vehicle to the fleet API nor to the guided missiles"
                  );
                  h.assertTrue(w.getBoundingBox().getXsize() > 1.5 && w.getBoundingBox().getYsize() > 1.0 && w.canBeCollidedWith(), "It blocks with its box: " + w.getBoundingBox());
                  lines.add(
                     model
                        + ": "
                        + w.parts().size()
                        + " parts, box "
                        + w.getBoundingBox()
                        + ", sunk "
                        + String.format(Locale.ROOT, "%.2f", at.get(v).y() - w.getY())
                  );
                  if (v == humvee) {
                     humveeWreck = w;
                  }

                  if (v == tank) {
                     tankWreck = w;
                  }

                  if (v == tank) {
                     VehicleWreckEntity.Part turret = w.parts().stream().filter(p -> p.key().equals("turret")).findFirst().orElseThrow();
                     VehicleWreckEntity.Part gun = w.parts().stream().filter(p -> p.key().equals("gun")).findFirst().orElseThrow();
                     Quat down = turret.rotation().conjugate().multiply(gun.rotation());
                     double pitch = 2.0 * Math.atan2(down.x(), down.w());
                     h.assertTrue(
                        Math.abs(Math.toDegrees(pitch) + TrackedSpec.T72A.turret().depression()) < 0.5,
                        "The T-72's gun is down at its stop: " + Math.toDegrees(pitch)
                     );
                     h.assertTrue(
                        w.parts().stream().anyMatch(p -> p.key().equals("roller/0/0"))
                           && w.parts().stream().anyMatch(p -> p.key().equals("roller/1/" + (TrackedSpec.T72A.gear().wheels() - 1))),
                        "Its road wheels are kept for its tread"
                     );
                  }
               }

               System.out.println("IVF-R145J wrecks: " + String.join("; ", lines));
               VehicleWreckEntity wx = humveeWreck;
               h.assertTrue(wx.hitMarks().marks().equals(marks), "The Humvee's wreck keeps the marks of its hits");
               h.assertTrue(
                  wx.parts().stream().anyMatch(p -> p.key().startsWith("wheel/")) && wx.parts().stream().anyMatch(p -> p.key().equals("chassis")),
                  "The Humvee's wreck has its chassis and its wheels"
               );
               Player man = h.makeMockPlayer();
               man.moveTo(wx.getX() + 3.2, wx.getY() + 0.2, wx.getZ(), 0.0F, 0.0F);
               man.lookAt(Anchor.EYES, wx.getBoundingBox().getCenter());
               h.assertTrue(!man.startRiding(wx), "Nobody gets into a wreck");
               h.assertTrue(wx.getPassengers().isEmpty(), "It has no passengers");
               h.assertTrue(!wx.hurt(level.damageSources().playerAttack(man), 50.0F) && !wx.isRemoved(), "Hits do nothing to a wreck");
               h.assertTrue(wx.interact(man, InteractionHand.MAIN_HAND) == InteractionResult.PASS, "A wreck has nothing to use");
               h.assertTrue(Welding.find(man) == null, "The welder finds nothing to mend on a wreck");
               InteractionHand hand = InteractionHand.MAIN_HAND;
               FakePlayer keeper = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "IVFWreck145m"));
               keeper.getInventory().clearContent();
               keeper.getAbilities().instabuild = false;
               keeper.moveTo(tankWreck.getX() + 4.0, tankWreck.getBoundingBox().minY, tankWreck.getZ(), 90.0F, 0.0F);
               keeper.setItemInHand(hand, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
               keeper.setShiftKeyDown(false);
               h.assertTrue(
                  !tankWreck.hurt(level.damageSources().playerAttack(keeper), 1.0F) && !tankWreck.isRemoved(), "Without sneaking the wrench only tells how"
               );
               Player bare = h.makeMockPlayer();
               bare.setShiftKeyDown(true);
               h.assertTrue(!tankWreck.hurt(level.damageSources().playerAttack(bare), 1.0F) && !tankWreck.isRemoved(), "Without the wrench nobody takes a wreck");
               h.assertTrue(
                  !tankWreck.hurt(level.damageSources().generic(), 100.0F)
                     && !tankWreck.hurt(level.damageSources().explosion(null, null), 100.0F)
                     && !tankWreck.isRemoved(),
                  "Nothing else takes it"
               );
               keeper.setShiftKeyDown(true);
               UUID twId = tankWreck.getUUID();
               List<VehicleWreckEntity.Part> twParts = tankWreck.parts();
               List<HitMarks.Mark> twMarks = tankWreck.hitMarks().marks();
               String twModel = tankWreck.model();
               double gx = tankWreck.getX();
               double gz = tankWreck.getZ();
               double gy = tankWreck.getBoundingBox().minY;
               h.assertTrue(
                  tankWreck.hurt(level.damageSources().playerAttack(keeper), 1.0F) && tankWreck.isRemoved() && !VehicleWrecks.listed(level).contains(twId),
                  "Sneaking with the wrench takes the wreck: gone, and off the world's list"
               );
               h.assertTrue(!tankWreck.hurt(level.damageSources().playerAttack(keeper), 1.0F), "A wreck taken is not taken twice");
               Inventory inv = keeper.getInventory();
               int slot = -1;
               int count = 0;

               for (int i = 0; i < inv.items.size(); i++) {
                  if (((ItemStack)inv.items.get(i)).is((Item)VehicleWrecks.WRECK_ITEM.get())) {
                     slot = i;
                     count += ((ItemStack)inv.items.get(i)).getCount();
                  }
               }

               h.assertTrue(count == 1 && slot >= 0 && slot < 9, "One item of the wreck, in the hotbar: " + count + " in slot " + slot);
               ItemStack got = (ItemStack)inv.items.get(slot);
               h.assertTrue(
                  got.getHoverName().getString().length() > 0 && got.getTag() != null && got.getTag().contains("IvfWreckState"),
                  "The item keeps the wreck: " + got.getHoverName().getString()
               );
               inv.selected = slot;
               BlockPos below = BlockPos.containing(gx, gy - 0.3, gz);
               BlockHitResult click = new BlockHitResult(new net.minecraft.world.phys.Vec3(gx, below.getY() + 1, gz), Direction.UP, below, false);
               InteractionResult used = got.useOn(new UseOnContext(keeper, hand, click));
               List<VehicleWreckEntity> back = wrecksNear(h, new Vec3(gx, below.getY() + 1, gz));
               h.assertTrue(
                  used.consumesAction() && got.isEmpty() && back.size() == 1, "The item puts the wreck down and is used up: " + used + ", " + back.size() + " there"
               );
               VehicleWreckEntity put = back.get(0);
               h.assertTrue(
                  !put.getUUID().equals(twId)
                     && put.model().equals(twModel)
                     && put.parts().equals(twParts)
                     && put.hitMarks().marks().equals(twMarks)
                     && VehicleWrecks.listed(level).contains(put.getUUID()),
                  "The same wreck stands again, a new one on the world's list"
               );
               h.assertTrue(
                  level.getEntitiesOfClass(Bmp2Entity.class, put.getBoundingBox().inflate(3.0), ex -> !ex.isRemoved()).isEmpty()
                     && level.getEntitiesOfClass(HumveeEntity.class, put.getBoundingBox().inflate(3.0), ex -> !ex.isRemoved()).isEmpty()
                     && !IvfFleetApi.isIvfVehicle(put),
                  "No vehicle comes of it"
               );
               System.out
                  .println(
                     "IVF-R145M wreck taken and put down: "
                        + twModel
                        + ", "
                        + twParts.size()
                        + " parts, "
                        + twMarks.size()
                        + " marks, item "
                        + VehicleWrecks.WRECK_ITEM.getId()
                        + ", at "
                        + put.blockPosition()
                  );
               CompoundTag tag = wx.saveWithoutId(new CompoundTag());
               VehicleWreckEntity copy = new VehicleWreckEntity((EntityType<? extends VehicleWreckEntity>)VehicleWrecks.WRECK.get(), level);
               copy.load(tag);
               h.assertTrue(
                  copy.model().equals(wx.model())
                     && copy.parts().equals(wx.parts())
                     && copy.hitMarks().marks().equals(wx.hitMarks().marks())
                     && Arrays.equals(copy.box(), wx.box())
                     && copy.livery() == wx.livery()
                     && copy.born() == wx.born()
                     && copy.getBoundingBox().getCenter().distanceTo(wx.getBoundingBox().getCenter()) < 0.001,
                  "The wreck comes back from its save as it was"
               );
               FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

               try {
                  wx.writeSpawnData(buffer);
                  VehicleWreckEntity sent = new VehicleWreckEntity((EntityType<? extends VehicleWreckEntity>)VehicleWrecks.WRECK.get(), level);
                  sent.readSpawnData(buffer);
                  h.assertTrue(
                     buffer.readableBytes() == 0
                        && sent.model().equals(wx.model())
                        && sent.parts().size() == wx.parts().size()
                        && Arrays.equals(sent.box(), wx.box()),
                     "The wreck's spawn carries it whole"
                  );
               } finally {
                  buffer.release();
               }

               for (int var73 = 0; var73 < 51; var73++) {
                  VehicleWreckEntity c = new VehicleWreckEntity((EntityType<? extends VehicleWreckEntity>)VehicleWrecks.WRECK.get(), level);
                  c.load(tag);
                  c.setUUID(UUID.randomUUID());
                  level.addFreshEntity(c);
                  made.add(c);
               }

               h.runAfterDelay(6L, () -> {
                  try {
                     List<UUID> listed = VehicleWrecks.listed(level);
                     long alive = level.getEntities((EntityTypeTest<Entity, VehicleWreckEntity>)VehicleWrecks.WRECK.get(), exxx -> !exxx.isRemoved()).size();
                     System.out.println("IVF-R145J wreck limit: " + listed.size() + " listed, " + alive + " in the world, the first gone " + wx.isRemoved());
                     h.assertTrue(listed.size() == 48 && alive == 48L, "The world keeps 48 wrecks: " + listed.size() + " listed, " + alive + " there");
                     h.assertTrue(wx.isRemoved() && !listed.contains(wx.getUUID()), "The oldest wreck went");
                     h.succeed();
                  } finally {
                     for (Entity exx : made) {
                        exx.discard();
                     }

                     for (VehicleWreckEntity ex : level.getEntities((EntityTypeTest<Entity, VehicleWreckEntity>)VehicleWrecks.WRECK.get(), exxx -> true)) {
                        ex.discard();
                     }

                     settings.setWrecks(was);
                     cleanUp();
                  }
               });
            } catch (AssertionError | RuntimeException var57) {
               for (Entity m : made) {
                  m.discard();
               }

               settings.setWrecks(was);
               cleanUp();
               throw var57;
            } finally {
               MountedWeapons.ammoOf = ammo;
            }
         }
      );
   }

   private static Vec3[] trackedPlate(Bmp2Entity v) {
      BodyState hull = v.hullPose();
      Bmp2Rig rig = v.rig();

      for (double z : new double[]{-1.5, -0.5, 0.5, 1.5, -2.5, 2.5}) {
         for (double x : new double[]{0.0, 0.6, -0.6, 1.2, -1.2}) {
            TrackedBallistics.Hit near = null;

            for (TrackedBallistics.Hit hit : v.assembly().ballistics().cast(hull.worldPoint(new Vec3(x, 6.0, z)), hull.worldPoint(new Vec3(x, -1.0, z)))) {
               if (near == null || hit.fraction() < near.fraction()) {
                  near = hit;
               }
            }

            if (near != null
               && !near.startedInside()
               && !near.layer().contains("kit/")
               && (near.module() == TrackedBallistics.Module.STRUCTURE || near.module() == TrackedBallistics.Module.TURRET)
               && (near.body().equals(rig.hull()) || near.body().equals(rig.turret()))) {
               return new Vec3[]{near.point(), hull.rotation().rotate(new Vec3(0.0, -1.0, 0.0))};
            }
         }
      }

      return null;
   }

   private static List<Vec3[]> sidePlates(HumveeEntity v) {
      VehicleWorld w = VehicleWorld.get(v.level());
      BodyState root = w.root(v);
      ArrayList<Vec3[]> out = new ArrayList<>();

      for (double y = -1.0; y <= 2.2; y += 0.1) {
         for (double z = -2.4; z <= 2.4; z += 0.2) {
            HumveePicker.BallisticHit near = null;

            for (HumveePicker.BallisticHit hit : w.ballistic(v, root.worldPoint(new Vec3(4.0, y, z)), root.worldPoint(new Vec3(0.0, y, z)))) {
               if (near == null || hit.fraction() < near.fraction()) {
                  near = hit;
               }
            }

            if (near != null
               && (near.part() == null || near.part().panel())
               && !near.kit()
               && !near.internal()
               && near.glassPane() < 0
               && !near.startedInside()) {
               out.add(new Vec3[]{near.point(), root.rotation().rotate(new Vec3(-1.0, 0.0, 0.0))});
            }
         }
      }

      return out;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-r145j-bullets"
   )
   public static void bulletsMarkAVehicleByTheirCalibreAndItsMarksGoOutAtMostEveryFiveTicks(GameTestHelper h) {
      int y = altitude(h);
      HumveeEntity humvee = wheeled(h, HumveeVariant.M1167, 0, y);
      HumveeEntity btr = wheeled(h, HumveeVariant.BTR80UP, 1, y);
      Bmp2Entity tank = tracked(h, TrackedSpec.T72A, 2, y);
      HumveeEntity full = wheeled(h, HumveeVariant.M1167, 4, y);
      HumveeEntity kpvtTarget = wheeled(h, HumveeVariant.M1167, 5, y);
      HumveeEntity gunnerVehicle = wheeled(h, HumveeVariant.BTR80UP, 6, y + 20);
      Player shooter = rider(h);
      ServerPlayer gunner = shooter(h, "IVFGunner145j");
      Function<Entity, String> ammo = MountedWeapons.ammoOf;
      String[] current = new String[]{"tacz:545x39"};
      h.assertTrue(
         BulletCalibre.of("tacz:545x39", 6.0) == 5.45
            && BulletCalibre.of("tacz:50bmg", 60.0) == 12.7
            && BulletCalibre.of("maxstuff:762x51", 10.0) == 7.62
            && BulletCalibre.of("x:9mm", 5.0) == 9.0
            && Math.abs(BulletCalibre.of("x:338lapua", 40.0) - 8.59) < 0.01
            && BulletCalibre.of(null, 60.0) == 12.7
            && BulletCalibre.of("x:none", 20.0) == 7.62,
         "The calibre of a bullet by its ammunition id"
      );
      MountedWeapons.Effect event = new MountedWeapons.Effect(
         UUID.randomUUID(), 0, Vec3.ZERO, Vec3.Z, Vec3.ZERO, Vec3.ZERO, true, false, 1L, 0, Vec3.Y, -1, 2, false, MountedWeapons.Effect.bullet(7.62, false)
      );
      h.assertTrue(
         event.small() && event.stopped() && !event.cookOff() && MountedWeapons.Effect.bullet(30.0, true) == 0 && MountedWeapons.Effect.bullet(14.5, true) == 3,
         "A bullet's hit is told apart (no flash), a shell's is not"
      );
      h.assertTrue(gunnerVehicle.mount(gunner, gunnerVehicle.variant().gunnerSeat()), "A gunner for the KPVT");
      HashMap<Entity, List<Vec3[]>> plates = new HashMap<>();
      int[] sentBefore = new int[]{0};
      int[] quiet = new int[]{0};
      double kpvt = HumveeWeaponSystem.forVariant(HumveeVariant.BTR80UP).spec(HumveeWeaponSystem.Weapon.KPVT).velocity();
      h.runAfterDelay(
         10L,
         () -> {
            MountedWeapons.ammoOf = e -> current[0];
            plates.put(humvee, sidePlates(humvee));
            plates.put(btr, sidePlates(btr));
            h.assertTrue(
               plates.get(humvee).size() >= 20 && plates.get(btr).size() >= 20,
               "Plates to shoot at: " + plates.get(humvee).size() + " and " + plates.get(btr).size()
            );
            sentBefore[0] = humvee.hitMarks().sends();
         }
      );

      for (int t = 0; t < 30; t++) {
         int tick = t;
         h.runAfterDelay(11 + tick, () -> {
            for (int k = 0; k < 2; k++) {
               int i = tick * 2 + k;
               current[0] = i % 10 == 9 ? "tacz:50bmg" : (i % 2 == 1 ? "tacz:762x54" : "tacz:545x39");
               float damage = i % 10 == 9 ? 55.0F : (i % 2 == 1 ? 12.0F : 6.0F);

               for (Entity v : List.of(humvee, btr)) {
                  List<Vec3[]> list = plates.get(v);
                  Vec3[] p = list.get(i * 7 % list.size());
                  gunBullet(h, v, shooter, p[0].subtract(p[1].multiply(3.0)), p[1], damage);
               }
            }
         });
      }

      h.runAfterDelay(
         13L,
         () -> {
            current[0] = "tacz:762x39";
            Vec3[] roof = trackedPlate(tank);
            h.assertTrue(roof != null, "A plate of the T-72 to shoot at");

            for (int k = 0; k < 3; k++) {
               gunBullet(h, tank, shooter, roof[0].subtract(roof[1].multiply(3.0)).add(turn(tank, new Vec3(0.0, 0.0, k * 0.15))), roof[1], 10.0F);
            }

            Vec3 door = world(kpvtTarget, new Vec3(0.0, 1.2, 0.3));
            MountedWeapons.testRound(
               gunnerVehicle,
               gunner,
               HumveeWeaponSystem.Weapon.KPVT,
               door.add(turn(kpvtTarget, new Vec3(-8.0, 0.0, 0.0))),
               turn(kpvtTarget, new Vec3(kpvt, 0.0, 0.0))
            );
            BodyState root = VehicleWorld.get(full.level()).root(full);
            Vec3 out = root.rotation().rotate(Vec3.X);
            HitMarks.wheeled(full, null, root.worldPoint(new Vec3(1.1, 1.0, 0.0)), out, 0, HitMarks.hole(30.0));

            for (int i = 0; i < 150; i++) {
               HitMarks.wheeled(full, null, root.worldPoint(new Vec3(1.1, 0.4 + i / 15 * 0.12, -1.6 + i % 15 * 0.22)), out, 2, HitMarks.dent(5.45));
            }
         }
      );
      h.runAfterDelay(
         55L,
         () -> {
            try {
               ArrayList<String> lines = new ArrayList<>();

               for (Entity v : List.of(humvee, btr, tank, kpvtTarget, full)) {
                  HitMarks m = ((HitMarks.Carrier)v).hitMarks();
                  TreeMap<String, Integer> kinds = new TreeMap<>();

                  for (HitMarks.Mark x : m.marks()) {
                     kinds.merge(
                        (x.kind() == 0 ? "hole " : (x.kind() == 2 ? "dent " : "scorch ")) + String.format(Locale.ROOT, "%.1f", x.radius() * 200.0F) + " cm",
                        1,
                        Integer::sum
                     );
                  }

                  lines.add(
                     EntityType.getKey(v.getType()).getPath()
                        + (v instanceof HumveeEntity e ? "/" + e.variant().id() : "")
                        + ": "
                        + kinds
                        + ", sent "
                        + m.sends()
                  );
               }

               System.out.println("IVF-R145J bullet marks: " + String.join("; ", lines));
               List<HitMarks.Mark> marks = humvee.hitMarks().marks();

               for (Entity v : List.of(humvee, btr)) {
                  for (double calibre : new double[]{5.45, 7.62, 12.7}) {
                     List<HitMarks.Mark> list = ((HitMarks.Carrier)v).hitMarks().marks();
                     h.assertTrue(
                        list.stream()
                           .anyMatch(
                              x -> x.kind() == 0 && Math.abs(x.radius() - HitMarks.bullet(calibre)) < 0.001
                                 || x.kind() == 2 && Math.abs(x.radius() - HitMarks.dent(calibre)) < 0.001
                           ),
                        v.getType() + " has the mark of a " + calibre + " mm bullet: " + lines
                     );
                  }
               }

               h.assertTrue(
                  marks.stream().map(HitMarks.Mark::radius).distinct().count() >= 3L, "The Humvee's marks are of three sizes at least: " + lines.get(0)
               );
               h.assertTrue(btr.hitMarks().marks().stream().anyMatch(x -> x.kind() == 2), "The BTR's plate stops a rifle bullet: a dent: " + lines.get(1));
               h.assertTrue(tank.hitMarks().marks().stream().anyMatch(x -> x.kind() == 2), "A rifle round leaves a dent on the T-72: " + lines.get(2));
               h.assertTrue(
                  kpvtTarget.hitMarks().marks().stream().anyMatch(x -> x.kind() == 0 && Math.abs(x.radius() - HitMarks.bullet(14.5)) < 0.001),
                  "The KPVT leaves its 14.5 mm hole: " + lines.get(3)
               );
               int sent = humvee.hitMarks().sends() - sentBefore[0];
               h.assertTrue(sent >= 1 && sent <= 7, "60 bullets in 30 ticks went out in " + sent + " messages (at most one in 5 ticks)");
               HitMarks f = full.hitMarks();
               h.assertTrue(
                  f.smallCount() == 96 && f.size() == 97 && f.marks().stream().anyMatch(x -> !HitMarks.small(x)),
                  "150 dents keep 96 and the shell's hole: " + f.smallCount() + " of " + f.size()
               );
               FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

               try {
                  WeaponNetwork.encodeMarks(new WeaponNetwork.Marks(full.getId(), f.marks()), buffer);
                  int bytes = buffer.readableBytes();
                  WeaponNetwork.Marks back = WeaponNetwork.decodeMarks(buffer);
                  h.assertTrue(
                     back.marks().equals(f.marks()) && bytes <= 12 * f.size() + 8,
                     "The network carries the " + f.size() + " marks whole in " + bytes + " bytes"
                  );
               } finally {
                  buffer.release();
               }

               HitMarks saved = new HitMarks();
               saved.load(full.saveWithoutId(new CompoundTag()));
               h.assertTrue(saved.marks().equals(f.marks()), "The save keeps them within the limits");
               quiet[0] = humvee.hitMarks().sends();
            } catch (AssertionError | RuntimeException var29) {
               MountedWeapons.dropRounds(gunnerVehicle);
               MountedWeapons.dropRounds(btr);
               cleanUp();
               throw var29;
            } finally {
               MountedWeapons.ammoOf = ammo;
            }
         }
      );
      h.runAfterDelay(67L, () -> {
         try {
            h.assertTrue(humvee.hitMarks().sends() == quiet[0], "Nothing goes out while the marks do not change");
            h.succeed();
         } finally {
            MountedWeapons.dropRounds(gunnerVehicle);
            MountedWeapons.dropRounds(btr);
            cleanUp();
         }
      });
   }
}
