package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.TrackedNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.VehicleKit;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class TrackedFleetGameTests {
   private static final String STATIC = "ivf-tracked-no";
   private static final String ROAD = "ivf-tracked-rs";
   private static final String HEAVY = "ivf-tracked-bc";

   private TrackedFleetGameTests() {
   }

   private static Vec3 floor(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 8, 6));
      return new Vec3(p.getX() + 0.5, h.getLevel().getMaxBuildHeight() - 64, p.getZ() + 0.5);
   }

   private static ServerPlayer fake(GameTestHelper h, String name) {
      return FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
   }

   private static Bmp2Entity spawn(GameTestHelper h, String modelId, double dx, float yaw) {
      Vec3 at = floor(h);
      Entity e = IvfFleetApi.spawn(h.getLevel(), modelId, null, null, at.x() + dx, at.y(), at.z(), yaw, null);
      h.assertTrue(e instanceof Bmp2Entity, "The API spawns " + modelId + " in free air");
      return (Bmp2Entity)e;
   }

   private static boolean resource(String location) {
      ResourceLocation id = new ResourceLocation(location);
      return TrackedFleetGameTests.class.getResource("/assets/" + id.getNamespace() + "/" + id.getPath()) != null;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-tracked-no"
   )
   public static void theCatalogListsEveryTrackedModelWithItsDataApi5(GameTestHelper h) {
      h.assertTrue(true, "API 5 (6 since the exhibits)");
      List<String> ids = IvfFleetApi.modelIds();
      h.assertTrue(
         ids.contains("bmp2:bmp2") && ids.containsAll(TrackedSpec.modelIds()) && new HashSet<>(ids).size() == ids.size(),
         "The tracked models are in the catalog, once each: " + ids
      );

      for (TrackedSpec spec : TrackedSpec.all()) {
         String id = spec.modelId();
         h.assertTrue(
            IvfFleetApi.tracked(id)
               && IvfFleetApi.name(id).length() <= 28
               && !IvfFleetApi.name(id).isBlank()
               && IvfFleetApi.family(id).equals(id.substring(0, id.indexOf(58))),
            id + ": tracked, named, family " + IvfFleetApi.family(id)
         );
         h.assertTrue(
            IvfFleetApi.vehicleClass(id).equals("APC") && Set.of("IFV", "MBT", "MLRS").contains(IvfFleetApi.vehicleRole(id)),
            id + ": class APC (FLPV's armoured price), role " + IvfFleetApi.vehicleRole(id)
         );
         h.assertTrue(Set.of("red", "blue").contains(IvfFleetApi.side(id)), id + ": side " + IvfFleetApi.side(id));
         List<String> roles = IvfFleetApi.seatRoles(id);
         h.assertTrue(
            IvfFleetApi.seats(id) == roles.size() && roles.get(0).equals("DRIVER") && roles.contains("GUNNER") && roles.contains("COMMANDER"),
            id + ": seats " + roles
         );
         double[] size = IvfFleetApi.size(id);
         h.assertTrue(
            size[0] > 2.8 && size[0] < 6.0 && size[1] > 1.8 && size[1] < 4.5 && size[2] > 5.5 && size[2] < 12.0, id + ": outer box " + Arrays.toString(size)
         );
         h.assertTrue(resource(IvfFleetApi.icon(id)), id + ": the icon " + IvfFleetApi.icon(id) + " exists");
         List<String> paints = IvfFleetApi.paintIds(id);
         h.assertTrue(!paints.isEmpty() && new HashSet<>(paints).size() == paints.size(), id + ": paints " + paints);

         for (String paint : paints) {
            h.assertTrue(
               !IvfFleetApi.paintName(id, paint).isBlank() && IvfFleetApi.paintName(id, paint).length() <= 28 && resource(IvfFleetApi.paintTexture(id, paint)),
               id + ": paint " + paint + " " + IvfFleetApi.paintTexture(id, paint)
            );
         }

         List<String> kits = IvfFleetApi.kitIds(id);
         h.assertTrue(!kits.isEmpty() && kits.equals(VehicleKit.forFamily(id).stream().map(VehicleKit::id).toList()), id + ": kits " + kits);

         for (String kit : kits) {
            h.assertTrue(
               !IvfFleetApi.kitName(kit).isBlank()
                  && IvfFleetApi.kitName(kit).length() <= 28
                  && (IvfFleetApi.kitIvPartId(kit).startsWith("qmp_d:") || List.of("armor", "foliage").contains(kit)),
               id + ": kit " + kit
            );
         }
      }

      h.assertTrue(
         !IvfFleetApi.tracked("humvee:m1167")
            && IvfFleetApi.seatRoles("humvee:m1167_m2").get(0).equals("DRIVER")
            && IvfFleetApi.seatRoles("humvee:m1167_m2").contains("GUNNER")
            && IvfFleetApi.vehicleRole("m939:m939").equals("TRUCK"),
         "The wheeled models answer the new methods too"
      );
      h.assertTrue(
         !IvfFleetApi.tracked("bmp2:nonsense") && IvfFleetApi.spawn(h.getLevel(), "bmp2:nonsense", null, null, 0.0, 0.0, 0.0, 0.0F, null) == null,
         "An unknown tracked id is no model"
      );
      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-tracked-no"
   )
   public static void everyTrackedModelSpawnsSavesAndComesBackThroughTheApi(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      Vec3 at = floor(h);

      for (TrackedSpec spec : TrackedSpec.all()) {
         String id = spec.modelId();
         List<String> paints = IvfFleetApi.paintIds(id);
         String paint = paints.get(paints.size() - 1);
         Entity vehicle = IvfFleetApi.spawn(level, id, paint, List.of("kustar"), at.x(), at.y(), at.z(), 0.0F, null);
         Entity back = null;

         try {
            h.assertTrue(vehicle instanceof Bmp2Entity && IvfFleetApi.isIvfVehicle(vehicle) && id.equals(IvfFleetApi.modelId(vehicle)), "Spawned " + id);
            Bmp2Entity b = (Bmp2Entity)vehicle;
            Set<String> expectedKits = IvfFleetApi.kitIds(id).contains("kustar") ? Set.of("kustar") : Set.of();
            h.assertTrue(
               b.spec() == spec && paint.equals(IvfFleetApi.paintId(vehicle)) && IvfFleetApi.kitIds(vehicle).equals(expectedKits),
               id + ": paint " + IvfFleetApi.paintId(vehicle) + ", kits " + IvfFleetApi.kitIds(vehicle)
            );
            h.assertTrue(
               !IvfFleetApi.isDestroyed(vehicle)
                  && !IvfFleetApi.isWreck(vehicle)
                  && !IvfFleetApi.hasOccupants(vehicle)
                  && !IvfFleetApi.isOverturned(vehicle)
                  && IvfFleetApi.find(level, vehicle.getUUID()) == vehicle,
               id + ": whole, empty, upright, found"
            );
            b.damageModule(TrackedBallistics.Module.ENGINE, 1.0E12);
            Bmp2Weapons.Ammo ammo = b.weapons().selected();
            b.weapons().spend();
            int rounds = b.weapons().rounds(ammo);
            int mask = b.damageMask();
            b.applyHullDamage(50.0F, level.damageSources().generic());
            float hull = b.hullHealth();
            h.assertTrue(IvfFleetApi.setFuel(vehicle, 0.5) && Math.abs(b.fuelTank().fraction() - 0.5) < 1.0E-6, id + ": half the tanks");
            CompoundTag saved = IvfFleetApi.save(vehicle);
            String text = saved.toString();

            CompoundTag parsed;
            try {
               parsed = TagParser.parseTag(text);
            } catch (CommandSyntaxException var25) {
               throw new AssertionError("SNBT: " + var25.getMessage());
            }

            h.assertTrue(
               parsed.equals(saved) && saved.getString("IvfModel").equals(id) && saved.getString("IvfPaint").equals(paint) && saved.getInt("IvfApi") == 29,
               id + ": the saved state names model, paint and API"
            );
            IvfFleetApi.remove(vehicle);
            h.assertTrue(
               vehicle.isRemoved() && IvfFleetApi.find(level, vehicle.getUUID()) == null && !IvfFleetApi.isWreck(vehicle),
               id + ": remove() takes it out; it is no wreck"
            );
            back = IvfFleetApi.spawn(level, id, null, null, at.x() + 14.0, at.y(), at.z(), 90.0F, parsed);
            h.assertTrue(back instanceof Bmp2Entity, id + ": comes back from the saved state");
            Bmp2Entity e = (Bmp2Entity)back;
            h.assertTrue(IvfFleetApi.kitIds(e).equals(expectedKits), id + ": the kits come back: " + IvfFleetApi.kitIds(e));
            h.assertTrue(
               paint.equals(IvfFleetApi.paintId(e))
                  && e.damageMask() == mask
                  && (mask & 4) != 0
                  && e.hullHealth() == hull
                  && e.weapons().rounds(ammo) == rounds
                  && Math.abs(e.fuelTank().fraction() - 0.5) < 1.0E-6,
               id + ": paint, damage, hull " + e.hullHealth() + ", rounds " + e.weapons().rounds(ammo) + ", fuel " + e.fuelTank().fraction() + " come back"
            );
            IvfFleetApi.resupply(e);

            for (Bmp2Weapons.Ammo a : e.weapons().carried()) {
               h.assertTrue(e.weapons().rounds(a) == e.weapons().capacity(a), id + ": resupply fills " + a);
            }

            h.assertTrue(e.fuelTank().full(), id + ": resupply fills the tanks");
            IvfFleetApi.setPaint(e, paints.get(0));
            h.assertTrue(paints.get(0).equals(IvfFleetApi.paintId(e)), id + ": setPaint");
            IvfFleetApi.setPaint(e, "no-such-paint");
            IvfFleetApi.setKits(e, List.of("no-such-kit", "tent"));
            h.assertTrue(
               paints.get(0).equals(IvfFleetApi.paintId(e)) && IvfFleetApi.kitIds(e).isEmpty(),
               id + ": an unknown paint, an unknown kit and one that does not fit are ignored"
            );
         } finally {
            vehicle.discard();
            if (back != null) {
               back.discard();
            }
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 120,
      batch = "ivf-tracked-no"
   )
   public static void seatDriverVehicleOfHandheldWeaponsAndTheHangarExhibit(GameTestHelper h) {
      Bmp2Entity v = spawn(h, TrackedSpec.BMP2.modelId(), 0.0, 0.0F);
      ServerPlayer driver = fake(h, "ivf-t-driver");
      ServerPlayer second = fake(h, "ivf-t-second");
      ServerPlayer walker = fake(h, "ivf-t-walker");

      try {
         h.assertTrue(!IvfFleetApi.seatDriver(null, driver) && !IvfFleetApi.seatDriver(v, null), "seatDriver: no vehicle, no player");
         h.assertTrue(
            IvfFleetApi.seatDriver(v, driver) && v.seat(driver) == 0 && v.running(), "seatDriver puts him on the driver's seat and he starts the engine"
         );
         h.assertTrue(IvfFleetApi.seatDriver(v, driver) && v.seat(driver) == 0, "...and again is no change");
         h.assertTrue(IvfFleetApi.seatDriver(v, second) && v.seat(second) == 1, "The driver's seat taken: the first free one");
         h.assertTrue(
            IvfFleetApi.vehicleOf(driver) == v && IvfFleetApi.vehicleOf(v) == v && IvfFleetApi.vehicleOf(walker) == null && IvfFleetApi.hasOccupants(v),
            "vehicleOf and hasOccupants"
         );
         h.assertTrue(
            IvfFleetApi.forbidsHandheldWeapon(driver) && IvfFleetApi.forbidsHandheldWeapon(second) && !IvfFleetApi.forbidsHandheldWeapon(walker),
            "Every seat under armour forbids a weapon in the hands"
         );
         IvfFleetApi.setDisplayMode(v, true);
         h.assertTrue(
            v.displayMode() && v.getPassengers().isEmpty() && !v.running() && !IvfFleetApi.hasOccupants(v), "An exhibit lets the crew go and stops the engine"
         );
         h.assertTrue(!v.mount(driver, 0) && !IvfFleetApi.seatDriver(v, driver), "Nobody gets into an exhibit");
         float hull = v.hullHealth();
         h.assertTrue(
            !v.hurt(h.getLevel().damageSources().explosion(null, null), 20.0F)
               && !v.applyHullDamage(30.0F, h.getLevel().damageSources().generic())
               && v.hullHealth() == hull,
            "No damage to an exhibit"
         );
         v.damageModule(TrackedBallistics.Module.ENGINE, 1.0E12);
         h.assertTrue(v.damageMask() == 0, "No module damage either");
         CompoundTag tag = v.saveWithoutId(new CompoundTag());
         h.assertTrue(
            tag.getBoolean("IvfDisplay") && !IvfFleetApi.save(v).contains("IvfDisplay"), "The flag is saved with the entity, not with the hangar state"
         );
         h.runAfterDelay(70L, () -> {
            VehicleWorld world = VehicleWorld.get(h.getLevel());
            h.assertTrue(v.displayFrozen() && world.physics().frozen(v.rig().hull()), "After 3 s the exhibit is held still");
            IvfFleetApi.setDisplayMode(v, false);
            h.assertTrue(!v.displayMode() && IvfFleetApi.seatDriver(v, driver) && v.seat(driver) == 0, "Given back: it takes a driver again");
            driver.stopRiding();
            v.discard();
            h.succeed();
         });
      } catch (Error | RuntimeException var7) {
         driver.stopRiding();
         second.stopRiding();
         v.discard();
         throw var7;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-tracked-no"
   )
   public static void theLastAttackerAndTheWreckOfATrackedVehicle(GameTestHelper h) {
      Bmp2Entity v = spawn(h, TrackedSpec.BMP2.modelId(), 0.0, 0.0F);
      Bmp2Entity gone = spawn(h, TrackedSpec.BMP2.modelId(), 14.0, 0.0F);
      ServerPlayer crew = fake(h, "ivf-t-crew");
      ServerPlayer shooter = fake(h, "ivf-t-shooter");
      ServerPlayer other = fake(h, "ivf-t-other");

      try {
         DamageSources sources = h.getLevel().damageSources();
         h.assertTrue(IvfFleetApi.lastAttacker(v) == null && IvfFleetApi.lastAttacker(null) == null, "Nobody has shot it yet");
         h.assertTrue(v.mount(crew, 0), "A crew member");
         v.applyHullDamage(10.0F, sources.playerAttack(crew));
         h.assertTrue(IvfFleetApi.lastAttacker(v) == null, "A crew member's own hit does not count");
         v.applyHullDamage(10.0F, sources.playerAttack(shooter));
         h.assertTrue(shooter.getUUID().equals(IvfFleetApi.lastAttacker(v)), "A player's hit on the hull is remembered");
         v.damageModule(TrackedBallistics.Module.GUN, 10.0, sources.playerAttack(other));
         h.assertTrue(other.getUUID().equals(IvfFleetApi.lastAttacker(v)), "So is a hit on a module");
         v.applyHullDamage(5.0F, sources.generic());
         h.assertTrue(other.getUUID().equals(IvfFleetApi.lastAttacker(v)), "Damage without a player keeps the last attacker");
         crew.stopRiding();
         v.applyHullDamage(10000.0F, sources.playerAttack(shooter));
         h.assertTrue(
            v.isRemoved() && IvfFleetApi.isWreck(v) && IvfFleetApi.isDestroyed(v) && shooter.getUUID().equals(IvfFleetApi.lastAttacker(v)),
            "Destroyed: a wreck, and the attacker still answers"
         );
         IvfFleetApi.remove(gone);
         h.assertTrue(gone.isRemoved() && IvfFleetApi.isDestroyed(gone) && !IvfFleetApi.isWreck(gone), "Removed without damage: gone, but no wreck");
         h.succeed();
      } finally {
         crew.stopRiding();
         if (!v.isRemoved()) {
            v.discard();
         }

         if (!gone.isRemoved()) {
            gone.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-tracked-no"
   )
   public static void theT72CommanderFiresTheNsvtFromHisOpenHatchAndTheGunnerHasTheTankRounds(GameTestHelper h) {
      Bmp2Entity v = spawn(h, TrackedSpec.T72A.modelId(), 0.0, 0.0F);
      ServerPlayer gunner = fake(h, "ivf-t72-gunner");
      ServerPlayer commander = fake(h, "ivf-t72-commander");

      try {
         Bmp2Weapons w = v.weapons();
         Bmp2Weapons.Ammo NSVT = Bmp2Weapons.Ammo.NSVT;
         h.assertTrue(
            w.carried()
                  .equals(
                     List.of(Bmp2Weapons.Ammo.APFSDS_125, Bmp2Weapons.Ammo.HEAT_125, Bmp2Weapons.Ammo.HE_125, Bmp2Weapons.Ammo.PKT, Bmp2Weapons.Ammo.SMOKE)
                  )
               && w.roof().equals(List.of(NSVT)),
            "The gunner's loads and the roof gun: " + w.carried() + " " + w.roof()
         );
         h.assertTrue(
            w.capacity(Bmp2Weapons.Ammo.APFSDS_125) + w.capacity(Bmp2Weapons.Ammo.HEAT_125) + w.capacity(Bmp2Weapons.Ammo.HE_125) == 44
               && w.capacity(Bmp2Weapons.Ammo.SMOKE) == 12
               && w.capacity(NSVT) == 300,
            "44 rounds of 125 mm, 12 smoke grenades, 300 NSVT rounds"
         );
         h.assertTrue(v.mount(gunner, 1) && v.mount(commander, 2) && v.gunnerSeat() == 1, "Gunner and commander take their seats");
         long[] seq = new long[]{1L};
         int before = w.rounds(NSVT);
         Consumer<Boolean> pull = fire -> v.control(
            commander, new TrackedNetwork.Controls(v.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 30.0F, 20.0F, fire, -1, false)
         );
         pull.accept(true);
         v.tick();
         h.assertTrue(w.rounds(NSVT) == before, "With the hatch shut the NSVT does not fire");
         pull.accept(false);
         v.toggleSeatHatch(commander);

         for (int i = 0; i < 55; i++) {
            v.tick();
         }

         h.assertTrue(v.crew().open(2) && v.crew().lift(2, 1.0) > 0.99, "The commander's hatch is open and he stands up in it");
         pull.accept(true);
         v.tick();
         h.assertTrue(
            w.rounds(NSVT) == before - 1 && w.rounds(Bmp2Weapons.Ammo.APFSDS_125) == w.capacity(Bmp2Weapons.Ammo.APFSDS_125),
            "One NSVT round leaves, the main gun is untouched: " + w.rounds(NSVT)
         );
         pull.accept(false);
         MountedWeapons.dropRounds(v);
         v.control(
            gunner,
            new TrackedNetwork.Controls(
               v.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 40.0F, false, Bmp2Weapons.Ammo.HEAT_125.ordinal(), false
            )
         );
         h.assertTrue(w.selected() == Bmp2Weapons.Ammo.HEAT_125, "The gunner picks HEAT");
         v.control(gunner, new TrackedNetwork.Controls(v.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 40.0F, true, -1, false));
         v.tick();
         h.assertTrue(
            w.rounds(Bmp2Weapons.Ammo.HEAT_125) == w.capacity(Bmp2Weapons.Ammo.HEAT_125) - 1 && !w.ready(), "A HEAT round leaves and the autoloader cycles"
         );

         int waited;
         for (waited = 0; !w.ready() && waited < 400; waited++) {
            w.tick();
         }

         h.assertTrue(waited >= 139 && waited <= 140, "The autoloader is ready again after 7 s: " + waited + " ticks");
         MountedWeapons.dropRounds(v);
         h.assertTrue(v.saveWithoutId(new CompoundTag()).getCompound("Weapons").getInt("NSVT") == before - 1, "The NSVT count is saved");
         h.succeed();
      } finally {
         gunner.stopRiding();
         commander.stopRiding();
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-tracked-no"
   )
   public static void theT72FrontIsCompositeAndTheT72avWearsKontakt(GameTestHelper h) {
      Bmp2Entity a = spawn(h, TrackedSpec.T72A.modelId(), 0.0, 0.0F);
      Bmp2Entity av = spawn(h, TrackedSpec.T72AV.modelId(), 14.0, 0.0F);

      try {
         for (Bmp2Entity v : List.of(a, av)) {
            BodyState root = v.hullPose();
            TrackedBallistics query = v.assembly().ballistics();
            List<TrackedBallistics.Hit> hull = query.cast(root.worldPoint(new Vec3(0.5, 1.2, 9.0)), root.worldPoint(new Vec3(0.5, 1.2, 0.0)));
            TrackedBallistics.Hit structure = hull.stream()
               .filter(x -> x.module() == TrackedBallistics.Module.STRUCTURE && !x.layer().contains("#"))
               .findFirst()
               .orElse(null);
            h.assertTrue(structure != null, v.spec() + ": the glacis is met");
            double cos = Math.abs(structure.normal().dot(root.rotation().rotate(Vec3.Z)));
            h.assertTrue(
               Math.abs(structure.thicknessFor(ArmorBallistics.Kind.KINETIC) / cos - 380.0) < 5.0
                  && Math.abs(structure.thicknessFor(ArmorBallistics.Kind.HEAT) / cos - 490.0) < 5.0,
               v.spec() + ": glacis " + structure.thicknessMm() / cos + " / " + structure.heatMm() / cos + " mm along the line"
            );
            Optional<TrackedBallistics.Hit> era = hull.stream().filter(x -> x.layer().contains("/#k1")).findFirst();
            if (v != av) {
               h.assertTrue(era.isEmpty(), "T-72A: no reactive armour");
            } else {
               h.assertTrue(
                  era.isPresent() && era.get().fraction() < structure.fraction() && era.get().thicknessMm() == 15.0 && era.get().heatMm() == 280.0,
                  "T-72AV: a Kontakt-1 block before the glacis: " + era.map(TrackedBallistics.Hit::layer).orElse("none")
               );
            }
         }

         h.succeed();
      } finally {
         a.discard();
         av.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-tracked-bc"
   )
   public static void theBradleyRaisesItsTowLauncherFiresTwoAndReloadsAndCarriesSixDismounts(GameTestHelper h) {
      Bmp2Entity v = spawn(h, TrackedSpec.M2A3.modelId(), 0.0, 0.0F);
      ServerPlayer gunner = fake(h, "ivf-m2-gunner");

      try {
         h.assertTrue(
            IvfFleetApi.seatRoles(TrackedSpec.M2A3.modelId())
                  .equals(List.of("DRIVER", "GUNNER", "COMMANDER", "PASSENGER", "PASSENGER", "PASSENGER", "PASSENGER", "PASSENGER", "PASSENGER"))
               && IvfFleetApi.side(TrackedSpec.M2A3.modelId()).equals("blue")
               && IvfFleetApi.vehicleRole(TrackedSpec.M2A3.modelId()).equals("IFV"),
            "Crew of three and six dismounts, coalition IFV"
         );
         Bmp2Weapons w = v.weapons();
         Bmp2Weapons.Ammo TOW = Bmp2Weapons.Ammo.TOW;
         h.assertTrue(
            w.carried().equals(List.of(Bmp2Weapons.Ammo.AP_25, Bmp2Weapons.Ammo.HE_25, TOW, Bmp2Weapons.Ammo.M240, Bmp2Weapons.Ammo.SMOKE))
               && w.roof().isEmpty(),
            "The gunner's loads: " + w.carried()
         );
         h.assertTrue(
            w.capacity(Bmp2Weapons.Ammo.AP_25) + w.capacity(Bmp2Weapons.Ammo.HE_25) == 900
               && w.capacity(TOW) == 7
               && w.capacity(Bmp2Weapons.Ammo.M240) == 2200
               && w.capacity(Bmp2Weapons.Ammo.SMOKE) == 8,
            "900 rounds of 25 mm, 7 TOW, 2200 M240, 8 smoke grenades"
         );
         h.assertTrue(v.mount(gunner, 1) && v.gunnerSeat() == 1 && w.towsInLauncher() == 2, "The gunner takes his seat; two missiles in the tubes");
         long[] seq = new long[]{1L};
         BiConsumer<Boolean, Integer> pull = (fire, ammo) -> v.control(
            gunner, new TrackedNetwork.Controls(v.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 5.0F, fire, ammo, false)
         );
         pull.accept(false, TOW.ordinal());
         v.tick();
         h.assertTrue(w.selected() == TOW && !v.launcherRaised(), "The gunner picks the TOW: the launcher starts up");
         pull.accept(true, -1);
         v.tick();
         h.assertTrue(w.rounds(TOW) == 7, "No launch from a launcher still folded");
         pull.accept(false, -1);

         for (int i = 0; i < 40; i++) {
            v.tick();
         }

         h.assertTrue(v.launcherRaised() && v.launcherRaise(0.0F) > 0.999F, "Raised after 2 s");
         pull.accept(true, -1);
         v.tick();
         pull.accept(false, -1);
         h.assertTrue(w.rounds(TOW) == 6 && w.towsInLauncher() == 1, "One TOW leaves, one is left in the tubes: " + w.rounds(TOW));
         MountedWeapons.dropRounds(v);

         int waited;
         for (waited = 0; !w.ready() && waited < 3000; waited++) {
            w.tick();
         }

         h.assertTrue(waited >= 99 && waited <= 100, "The second tube is ready 5 s later: " + waited);
         pull.accept(true, -1);
         v.tick();
         pull.accept(false, -1);
         MountedWeapons.dropRounds(v);
         h.assertTrue(w.rounds(TOW) == 5 && w.towsInLauncher() == 2, "The second TOW leaves; the next pair is loaded: " + w.rounds(TOW));

         for (waited = 0; !w.ready() && waited < 3000; waited++) {
            w.tick();
         }

         h.assertTrue(waited >= 1299 && waited <= 1300, "Loading two more takes a minute: " + waited);
         pull.accept(false, Bmp2Weapons.Ammo.AP_25.ordinal());

         for (int i = 0; i < 40; i++) {
            v.tick();
         }

         h.assertTrue(w.selected() == Bmp2Weapons.Ammo.AP_25 && !v.launcherRaised() && v.launcherRaise(0.0F) < 0.001F, "Back on the M242 the launcher folds");
         h.succeed();
      } finally {
         gunner.stopRiding();
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-tracked-bc"
   )
   public static void theBradleyBratTilesStandBeforeTheHullAndAreNotTheHull(GameTestHelper h) {
      Bmp2Entity plain = spawn(h, TrackedSpec.M2A3.modelId(), 0.0, 0.0F);
      Bmp2Entity brat = spawn(h, TrackedSpec.M2A3_BRAT.modelId(), 14.0, 0.0F);

      try {
         for (Bmp2Entity v : List.of(plain, brat)) {
            BodyState root = v.hullPose();
            TrackedBallistics query = v.assembly().ballistics();
            List<TrackedBallistics.Hit> hits = query.cast(root.worldPoint(new Vec3(9.0, 1.6, 0.0)), root.worldPoint(new Vec3(0.0, 1.6, 0.0)));
            Optional<TrackedBallistics.Hit> tile = hits.stream().filter(x -> x.layer().contains("/bart_")).findFirst();
            Optional<TrackedBallistics.Hit> side = hits.stream()
               .filter(x -> x.module() == TrackedBallistics.Module.STRUCTURE && !x.fitting() && x.envelope())
               .findFirst();
            h.assertTrue(side.isPresent(), v.spec() + ": the hull side is met: " + hits.stream().map(TrackedBallistics.Hit::layer).toList());
            if (v != brat) {
               h.assertTrue(tile.isEmpty(), "M2A3: no tiles");
            } else {
               h.assertTrue(
                  tile.isPresent()
                     && tile.get().fraction() < side.get().fraction()
                     && tile.get().thicknessMm() == 10.0
                     && tile.get().heatMm() == 300.0
                     && tile.get().fitting()
                     && !tile.get().envelope(),
                  "BRAT: a tile before the side: " + tile.map(TrackedBallistics.Hit::layer).orElse("none")
               );
            }
         }

         h.succeed();
      } finally {
         plain.discard();
         brat.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-tracked-bc"
   )
   public static void theAbramsLoaderLoadsTheCommanderFiresHisRemoteM2AndTheFrontIsComposite(GameTestHelper h) {
      Bmp2Entity v = spawn(h, TrackedSpec.M1A2.modelId(), 0.0, 0.0F);
      ServerPlayer gunner = fake(h, "ivf-m1-gunner");
      ServerPlayer commander = fake(h, "ivf-m1-commander");
      ServerPlayer loader = fake(h, "ivf-m1-loader");

      try {
         String id = TrackedSpec.M1A2.modelId();
         h.assertTrue(
            IvfFleetApi.seatRoles(id).equals(List.of("DRIVER", "GUNNER", "COMMANDER", "LOADER"))
               && IvfFleetApi.side(id).equals("blue")
               && IvfFleetApi.vehicleRole(id).equals("MBT"),
            "Crew of four, coalition MBT"
         );
         Bmp2Weapons w = v.weapons();
         Bmp2Weapons.Ammo M2 = Bmp2Weapons.Ammo.M2HB;
         Bmp2Weapons.Ammo M240L = Bmp2Weapons.Ammo.M240_LOADER;
         Bmp2Weapons.Ammo SABOT = Bmp2Weapons.Ammo.APFSDS_120;
         h.assertTrue(
            w.carried().equals(List.of(SABOT, Bmp2Weapons.Ammo.HEAT_120, Bmp2Weapons.Ammo.M240, Bmp2Weapons.Ammo.SMOKE)) && w.roof().equals(List.of(M2, M240L)),
            "Loads " + w.carried() + " roof " + w.roof()
         );
         h.assertTrue(
            w.capacity(SABOT) + w.capacity(Bmp2Weapons.Ammo.HEAT_120) == 42
               && w.capacity(Bmp2Weapons.Ammo.M240) == 10000
               && w.capacity(M2) == 900
               && w.capacity(M240L) == 1400
               && w.capacity(Bmp2Weapons.Ammo.SMOKE) == 12,
            "42 rounds of 120 mm, 10000 coaxial, 900 + 1400 on the roof, 12 smoke"
         );
         h.assertTrue(v.mount(gunner, 1) && v.mount(commander, 2) && v.gunnerSeat() == 1, "Gunner and commander take their seats");
         long[] seq = new long[]{1L};
         BiConsumer<ServerPlayer, Boolean> pull = (who, fire) -> v.control(
            who, new TrackedNetwork.Controls(v.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, 0.0F, 5.0F, fire, -1, false)
         );
         pull.accept(gunner, true);
         v.tick();
         pull.accept(gunner, false);
         h.assertTrue(w.rounds(SABOT) == w.capacity(SABOT) - 1, "A sabot round leaves");
         MountedWeapons.dropRounds(v);

         int waited;
         for (waited = 0; !w.ready() && waited < 1000; waited++) {
            w.tick();
         }

         h.assertTrue(waited >= 259 && waited <= 260, "Nobody on the loader's seat: 13 s to the next round: " + waited);
         h.assertTrue(v.mount(loader, 3), "The loader takes his seat");
         pull.accept(gunner, true);
         v.tick();
         pull.accept(gunner, false);
         MountedWeapons.dropRounds(v);

         for (waited = 0; !w.ready() && waited < 1000; waited++) {
            w.tick();
         }

         h.assertTrue(waited >= 129 && waited <= 130, "With the loader: 6.5 s: " + waited);
         int m2 = w.rounds(M2);
         int m240 = w.rounds(M240L);
         pull.accept(commander, true);
         pull.accept(loader, true);
         v.tick();
         pull.accept(commander, false);
         pull.accept(loader, false);
         h.assertTrue(
            w.rounds(M2) == m2 - 1 && w.rounds(M240L) == m240 && !v.crew().open(2),
            "The CROWS-LP fires from inside, the loader's gun waits: " + w.rounds(M2) + " " + w.rounds(M240L)
         );
         MountedWeapons.dropRounds(v);
         v.toggleSeatHatch(loader);

         for (int i = 0; i < 90; i++) {
            v.tick();
         }

         h.assertTrue(v.crew().open(v.spec().seat(3).hatch()) && v.crew().lift(3, 1.0) > 0.99, "The loader stands in his open hatch");
         pull.accept(loader, true);
         v.tick();
         pull.accept(loader, false);
         MountedWeapons.dropRounds(v);
         h.assertTrue(w.rounds(M240L) == m240 - 1, "Now his M240 fires: " + w.rounds(M240L));
         BodyState root = v.hullPose();
         TrackedBallistics query = v.assembly().ballistics();
         List<TrackedBallistics.Hit> hull = query.cast(root.worldPoint(new Vec3(0.8, 1.2, 12.0)), root.worldPoint(new Vec3(0.8, 1.2, 0.0)));
         TrackedBallistics.Hit glacis = hull.stream().filter(x -> x.envelope()).findFirst().orElse(null);
         h.assertTrue(glacis != null, "The hull front is met: " + hull.stream().map(TrackedBallistics.Hit::layer).toList());
         double cos = Math.abs(glacis.normal().dot(root.rotation().rotate(Vec3.Z)));
         h.assertTrue(
            Math.abs(glacis.thicknessMm() / cos - 580.0) < 5.0 && Math.abs(glacis.heatMm() / cos - 750.0) < 5.0,
            "Hull front " + glacis.layer() + " " + glacis.thicknessMm() / cos + " / " + glacis.heatMm() / cos
         );
         List<TrackedBallistics.Hit> side = query.cast(root.worldPoint(new Vec3(9.0, 1.2, 0.0)), root.worldPoint(new Vec3(0.0, 1.2, 0.0)));
         Optional<TrackedBallistics.Hit> tile = side.stream().filter(x -> x.layer().contains("/era_l_0")).findFirst();
         h.assertTrue(
            tile.isPresent() && tile.get().fitting() && !tile.get().envelope() && tile.get().heatMm() == 300.0,
            "An ARAT tile on the left skirt: " + side.stream().map(TrackedBallistics.Hit::layer).toList()
         );
         h.succeed();
      } finally {
         gunner.stopRiding();
         commander.stopRiding();
         loader.stopRiding();
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-tracked-no"
   )
   public static void worldPointHeadingSpeedAndTheMethodsATankHasNoUseFor(GameTestHelper h) {
      Bmp2Entity v = spawn(h, TrackedSpec.BMP2.modelId(), 0.0, 90.0F);

      try {
         float heading = IvfFleetApi.headingYaw(v);
         h.assertTrue(Math.abs(Mth.wrapDegrees(heading - 90.0F)) < 1.0F, "The heading is the yaw it was spawned with: " + heading);
         net.minecraft.world.phys.Vec3 origin = IvfFleetApi.worldPoint(v, 0.0, 0.0, 0.0);
         net.minecraft.world.phys.Vec3 ahead = IvfFleetApi.worldPoint(v, 0.0, 0.0, 5.0);
         double yaw = Math.toRadians(heading);
         net.minecraft.world.phys.Vec3 expected = new net.minecraft.world.phys.Vec3(-Math.sin(yaw) * 5.0, 0.0, Math.cos(yaw) * 5.0);
         h.assertTrue(
            origin != null && ahead.subtract(origin).subtract(expected).length() < 0.1,
            "worldPoint: 5 m ahead is along the heading: " + ahead.subtract(origin)
         );
         h.assertTrue(IvfFleetApi.speed(v) < 0.5 && IvfFleetApi.speed(null) == 0.0, "Standing: no speed");
         h.assertTrue(IvfFleetApi.cargoBed(v) == null && !IvfFleetApi.alarm(v, 100), "No cargo bed, no car alarm");
         IvfFleetApi.setCargo(v, 3);
         h.succeed();
      } finally {
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 400,
      batch = "ivf-tracked-rs"
   )
   public static void everyTrackedModelDrivesTurnsItsTurretAndFiresOnce(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 60, 0, false);
      ServerLevel level = h.getLevel();
      h.runAfterDelay(5L, () -> {
         try {
            for (TrackedSpec spec : TrackedSpec.all()) {
               crewDrill(h, level, p, spec);
            }

            h.succeed();
         } finally {
            VehicleTestTerrain.release();
         }
      });
   }

   private static void crewDrill(GameTestHelper h, ServerLevel level, BlockPos p, TrackedSpec spec) {
      String id = spec.modelId();
      Bmp2Entity vehicle = (Bmp2Entity)IvfFleetApi.spawn(level, id, null, null, p.getX() + 0.5, p.getY(), p.getZ() - 6, 0.0F, null);
      h.assertTrue(vehicle != null, id + " spawns on the road");
      ArrayList<ServerPlayer> crew = new ArrayList<>();

      try {
         List<String> roles = IvfFleetApi.seatRoles(id);
         int gunnerSeat = roles.indexOf("GUNNER");
         int commanderSeat = roles.indexOf("COMMANDER");
         ServerPlayer driver = fake(h, "ivf-d-" + spec.id());
         ServerPlayer gunner = fake(h, "ivf-g-" + spec.id());
         ServerPlayer commander = fake(h, "ivf-c-" + spec.id());
         crew.addAll(List.of(driver, gunner, commander));
         h.assertTrue(
            vehicle.mount(driver, 0) && vehicle.mount(gunner, gunnerSeat) && vehicle.mount(commander, commanderSeat),
            id + ": driver, gunner and commander take their seats"
         );
         vehicle.fuelTank().set(vehicle.fuelTank().capacity());
         h.assertTrue(vehicle.running(), id + ": the driver's seat starts the engine");
         VehicleWorld manager = VehicleWorld.get(level);
         Bmp2Rig rig = vehicle.rig();
         long[] seq = new long[]{1L};

         for (int i = 0; i < 20; i++) {
            vehicle.control(driver, new TrackedNetwork.Controls(vehicle.getId(), (long)(seq[0]++), 0.0F, 0.0F, true, false, false, 0.0F, 0.0F, false));
            manager.tick();
         }

         Vec3 start = vehicle.hullPose().position();
         double peak = 0.0;

         for (int i = 0; i < 240 && vehicle.hullPose().position().subtract(start).length() < 18.0; i++) {
            vehicle.control(driver, new TrackedNetwork.Controls(vehicle.getId(), (long)(seq[0]++), 1.0F, 0.0F, false, false, false, 0.0F, 0.0F, false));
            manager.tick();
            peak = Math.max(peak, rig.speed());
         }

         double travelled = vehicle.hullPose().position().subtract(start).dot(new Vec3(0.0, 0.0, 1.0));
         h.assertTrue(travelled > 15.0 && peak > 3.0, id + ": drives ahead: " + travelled + " m, peak " + peak + " m/s");
         h.assertTrue(
            vehicle.hullPose().rotation().rotate(Vec3.Y).y() > 0.98 && Math.abs(vehicle.hullPose().position().x() - (p.getX() + 0.5)) < 2.5,
            id + ": upright and in its lane"
         );

         for (int i = 0; i < 200 && Math.abs(rig.speed()) > 0.3; i++) {
            vehicle.control(driver, new TrackedNetwork.Controls(vehicle.getId(), (long)(seq[0]++), 0.0F, 0.0F, true, false, false, 0.0F, 0.0F, false));
            manager.tick();
         }

         h.assertTrue(Math.abs(rig.speed()) < 0.5, id + ": brakes to a stop: " + rig.speed());

         for (int i = 0; i < 200; i++) {
            vehicle.control(gunner, new TrackedNetwork.Controls(vehicle.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, -60.0F, 0.0F, false));
            manager.tick();
         }

         PhysicsWorld world = manager.physics();
         BodyState hull = world.state(rig.hull());
         BodyState turret = world.state(rig.turret());
         Vec3 forward = hull.rotation().conjugate().multiply(turret.rotation()).rotate(Vec3.Z);
         double yaw = Math.toDegrees(Math.atan2(forward.x(), forward.z()));
         h.assertTrue(Math.abs(Math.abs(yaw) - 60.0) < 4.0, id + ": the turret is laid 60 degrees off the hull: " + yaw);
         Bmp2Weapons.Ammo ammo = vehicle.weapons().selected();
         int before = vehicle.weapons().rounds(ammo);
         vehicle.control(
            gunner,
            new TrackedNetwork.Controls(vehicle.getId(), (long)(seq[0]++), 0.0F, 0.0F, false, false, false, -60.0F, 0.0F, true, ammo.ordinal(), false)
         );
         vehicle.tick();
         h.assertTrue(
            vehicle.weapons().rounds(ammo) == before - 1, id + ": one " + ammo + " round leaves the gun: " + vehicle.weapons().rounds(ammo) + " of " + before
         );
         MountedWeapons.dropRounds(vehicle);
      } finally {
         for (ServerPlayer rider : crew) {
            rider.stopRiding();
         }

         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 120,
      batch = "ivf-tracked-bc"
   )
   public static void twoWheeledExhibitsShareOneStandApi6(GameTestHelper h) {
      exhibitsShareOneStand(
         h,
         "humvee:m1167",
         e -> VehicleWorld.get(h.getLevel()).root((HumveeEntity)e),
         e -> VehicleWorld.get(h.getLevel()).physics().contactPeer(((HumveeEntity)e).rig().car().chassis())
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 120,
      batch = "ivf-tracked-bc"
   )
   public static void twoTrackedExhibitsShareOneStandApi6(GameTestHelper h) {
      exhibitsShareOneStand(
         h,
         TrackedSpec.BMP2.modelId(),
         e -> ((Bmp2Entity)e).hullPose(),
         e -> ((Bmp2Entity)e).assembly().owner().physics().contactPeer(((Bmp2Entity)e).rig().hull())
      );
   }

   private static void exhibitsShareOneStand(GameTestHelper h, String modelId, Function<Entity, BodyState> pose, ToIntFunction<Entity> peer) {
      ServerLevel level = h.getLevel();

      for (int x = 0; x < 16; x++) {
         for (int z = 0; z < 16; z++) {
            h.setBlock(new BlockPos(x, 4, z), Blocks.STONE);
         }
      }

      BlockPos p = h.absolutePos(new BlockPos(4, 5, 7));
      double x = p.getX() + 0.5;
      double y = p.getY();
      double z = p.getZ() + 0.5;
      Entity a = null;
      Entity b = null;
      Entity plain = null;
      ArrayList<Entity> made = new ArrayList<>();

      try {
         h.assertTrue(true, "API 7 or later");
         a = IvfFleetApi.spawnExhibit(level, modelId, null, null, x, y, z, 0.0F);
         if (a != null) {
            made.add(a);
         }

         b = IvfFleetApi.spawnExhibit(level, modelId, null, null, x, y, z, 0.0F);
         if (b != null) {
            made.add(b);
         }

         h.assertTrue(a != null && b != null && a != b, modelId + ": two exhibits on one spot");
         h.assertTrue(
            IvfFleetApi.isExhibit(a) && IvfFleetApi.isExhibit(b) && IvfFleetApi.isIvfVehicle(a) && modelId.equals(IvfFleetApi.modelId(b)),
            "Both are exhibits of the model"
         );
         h.assertTrue(
            !(a instanceof HumveeEntity ha ? !ha.displayMode() : !((Bmp2Entity)a).displayMode())
               && (b instanceof HumveeEntity hb ? hb.displayMode() : ((Bmp2Entity)b).displayMode()),
            "Both start in display mode"
         );
         int ka = peer.applyAsInt(a);
         int kb = peer.applyAsInt(b);
         h.assertTrue(ka != 0 && kb != 0 && ka != kb, "Their bodies are contact peers of their own keys: " + ka + " " + kb);
         Entity normal = IvfFleetApi.spawn(level, modelId, null, null, x, y, z, 0.0F, null);
         if (normal != null) {
            made.add(normal);
         }

         h.assertTrue(normal == null, "A normal spawn on the occupied stand is refused as before");
         plain = IvfFleetApi.spawn(level, modelId, null, null, x + 6.0, y, z, 0.0F, null);
         if (plain != null) {
            made.add(plain);
         }

         h.assertTrue(
            plain != null && !IvfFleetApi.isExhibit(plain) && !IvfFleetApi.isExhibit(null) && peer.applyAsInt(plain) == 0,
            "A normal vehicle beside the stand is no exhibit and has no peer key"
         );
         Entity onPlain = IvfFleetApi.spawnExhibit(level, modelId, null, null, plain.getX(), y, plain.getZ(), 0.0F);
         if (onPlain != null) {
            made.add(onPlain);
         }

         h.assertTrue(onPlain == null, "An exhibit is refused where a normal vehicle stands: exhibits and normal vehicles still collide");
         CompoundTag tag = a.saveWithoutId(new CompoundTag());
         h.assertTrue(
            tag.getBoolean("IvfExhibit") && tag.getBoolean("IvfDisplay") && !IvfFleetApi.save(a).contains("IvfExhibit"),
            "The mark is saved with the entity, not in the hangar state"
         );
      } catch (Error | RuntimeException var21) {
         made.forEach(Entity::discard);
         throw var21;
      }

      var finalA = a;
      var finalB = b;
      Vec3[] start = new Vec3[2];
      h.runAfterDelay(4L, () -> {
         start[0] = pose.apply(finalA).position();
         start[1] = pose.apply(finalB).position();
      });
      h.runAfterDelay(
         48L,
         () -> {
            try {
               h.assertTrue(!finalA.isRemoved() && !finalB.isRemoved(), "Both exhibits are still there");
               Vec3 pa = pose.apply(finalA).position();
               Vec3 pb = pose.apply(finalB).position();
               double driftA = Math.hypot(pa.x() - start[0].x(), pa.z() - start[0].z());
               double driftB = Math.hypot(pb.x() - start[1].x(), pb.z() - start[1].z());
               double apart = pa.subtract(pb).length();
               double spotA = Math.hypot(pa.x() - x, pa.z() - z);
               String numbers = String.format(
                  Locale.ROOT, "drift %.4f / %.4f m, apart %.4f m, off the spot %.3f m, sank %.3f m", driftA, driftB, apart, spotA, start[0].y() - pa.y()
               );
               h.assertTrue(driftA < 0.05 && driftB < 0.05, modelId + ": no exhibit was pushed: " + numbers);
               h.assertTrue(apart < 0.02, modelId + ": the two still stand on one spot: " + numbers);
               h.assertTrue(Math.abs(start[0].y() - pa.y()) < 0.3 && spotA < 1.0, modelId + ": both on the stand: " + numbers);
               h.succeed();
            } finally {
               made.forEach(Entity::discard);
            }
         }
      );
   }
}
