package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.buffer.Unpooled;
import ivf.aircraft.ah1z.Ah1zStores;
import ivf.aircraft.f16.F16Stores;
import ivf.aircraft.mi8.Mi8Stores;
import ivf.aircraft.stores.StoreCatalog;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.launcher.LauncherRegistry;
import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.PaintNetwork;
import ivf.forge.vehicle.VehicleCustomization;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponItems;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.VehicleCatalog;
import ivf.humvee.VehicleKit;
import ivf.humvee.VehiclePaints;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class FleetGameTests {
   private static final String STATIC = "ivf-fleet-k";
   private static final String TIGR_ROAD = "ivf-fleet-n";
   private static final String MAXXPRO_ROAD = "ivf-fleet-m";
   private static final String INTERACT_ROAD = "ivf-fleet-p";

   private FleetGameTests() {
   }

   private static ServerLevel level(GameTestHelper h) {
      return h.getLevel();
   }

   private static Vec3 floor(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 5, 6));
      return new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
   }

   private static HumveeEntity spawn(GameTestHelper h, String modelId, String paint, List<String> kits) {
      return spawn(h, modelId, paint, kits, 0.0);
   }

   private static HumveeEntity spawn(GameTestHelper h, String modelId, String paint, List<String> kits, double dx) {
      Vec3 at = floor(h);
      Entity e = IvfFleetApi.spawn(level(h), modelId, paint, kits, at.x() + dx, at.y(), at.z(), 0.0F, null);
      h.assertTrue(e instanceof HumveeEntity, "The API spawns " + modelId + " in free air");
      return (HumveeEntity)e;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-fleet-k"
   )
   public static void thereIsOneItemPerVehicleAndNoColourDuplicates(GameTestHelper h) {
      TreeSet<String> items = new TreeSet<>();

      for (ResourceLocation key : ForgeRegistries.ITEMS.getKeys()) {
         if (key.getNamespace().equals("ivf")) {
            items.add(key.getPath());
         }
      }

      TreeSet<String> variants = new TreeSet<>();

      for (HumveeVariant v : HumveeVariant.values()) {
         variants.add(v.id());
      }

      h.assertTrue(items.containsAll(variants), "Every variant has its item: " + variants + " in " + items);

      for (String path : items) {
         h.assertTrue(!path.matches("humvee4?(_\\d)?_(green2|camo|sand|vsy|z)"), "No colour duplicate: " + path);
      }

      long vehicles = items.stream().filter(variants::contains).count();
      int tracked = TrackedSpec.all().size();
      int ammunition = WeaponItems.ammunition().size();
      int aircraft = 1 + StoreCatalog.all().size();
      int helicopters = 1 + Ah1zStores.ALL.size() + 1 + 2 + Mi8Stores.OWN.size();
      int fighter = 1 + F16Stores.ALL.size();
      int airfield = 5;
      int preflight = 4;
      List<String> field = List.of("cage_kit", "marking_kit", "tow_rope", "vehicle_wreck");
      h.assertTrue(
         items.contains("f16") && items.stream().filter(path -> path.startsWith("f16_")).count() == fighter - 1, "The F-16 and one item per store: " + items
      );
      h.assertTrue(
         items.stream().filter(path -> path.startsWith("airfield_")).count() == airfield
            && items.containsAll(List.of("preflight_kit", "preflight_kneeboard", "chute_su25_packed", "chute_su25_loose")),
         "The aerodrome's and the preflight's items: " + items
      );
      h.assertTrue(
         items.contains("ah1z_20mm_belt") && items.contains("mi8") && items.contains("mi8amtsh") && items.contains("mi8_upk23_250"), "the helicopters' items"
      );
      h.assertTrue(
         items.contains("su25") && items.stream().filter(path -> path.startsWith("su25_")).count() == aircraft - 1,
         "The Su-25 and one item per store: " + items
      );
      h.assertTrue(
         vehicles == variants.size()
            && items.contains("bmp2")
            && items.contains("paint_gun")
            && items.contains("jerrycan")
            && items.contains("welder")
            && items.contains("ah1z")
            && items.size()
               == variants.size()
                  + tracked
                  + 1
                  + 1
                  + 1
                  + ammunition
                  + VehicleKit.values().length
                  + LauncherRegistry.items().size()
                  + aircraft
                  + helicopters
                  + fighter
                  + airfield
                  + preflight
                  + field.size()
                  + 1
            && items.containsAll(field),
         "Vehicle variants + tracked models + wrench + paint gun + jerrycan + "
            + ammunition
            + " ammunition items + one item per kit (round 54) + the launchers, their rounds and the ZU-23 (round 64) + Su-25 and "
            + (aircraft - 1)
            + " stores + AH-1Z, its stores and belt + Mi-8AMT, Mi-8AMTSh and the UPK-23 + F-16 and its stores + the aerodrome + the preflight + the field kits + the welder: "
            + items.size()
            + " "
            + items
      );

      for (VehicleKit kit : VehicleKit.values()) {
         h.assertTrue(
            items.contains("kit_" + kit.id()) && VehicleCustomization.kitOf(new ItemStack(VehicleRegistry.kitItem(kit))).orElse(null) == kit,
            "The kit item of " + kit + " fits it"
         );
      }

      for (HumveeVariant v : HumveeVariant.values()) {
         h.assertTrue(ForgeRegistries.ITEMS.getKey(VehicleRegistry.vehicleItem(v)).toString().equals("ivf:" + v.id()), "Item id " + v);
      }

      h.assertTrue(
         "mts:mts.paintgun".equals("mts:mts.paintgun") && !VehicleCustomization.isPaintGun(ItemStack.EMPTY),
         "The IV paint gun is found by its registry id, never by class"
      );
      h.assertTrue(VehicleCustomization.isPaintGun(new ItemStack((ItemLike)VehicleRegistry.PAINT_GUN.get())), "IVF's own paint gun is one");
      h.assertTrue(
         VehicleCustomization.itemKey(new ItemStack(Items.STICK)).equals("minecraft:stick")
            && !VehicleCustomization.isPaintGun(new ItemStack(Items.STICK))
            && VehicleCustomization.kitOf(new ItemStack(Items.STICK)).isEmpty(),
         "Other items are neither"
      );
      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-fleet-k"
   )
   public static void suTwentyFiveThroughTheFleetApi(GameTestHelper h) {
      ServerLevel level = level(h);
      Vec3 at = floor(h);
      String id = "su25:su25";
      h.assertTrue(
         IvfFleetApi.modelIds().contains(id)
            && IvfFleetApi.vehicleClass(id).equals("AIRCRAFT")
            && IvfFleetApi.side(id).equals("red")
            && IvfFleetApi.seats(id) == 1
            && IvfFleetApi.paintIds(id).equals(List.of("green"))
            && IvfFleetApi.kitIds(id).isEmpty()
            && !IvfFleetApi.tracked(id)
            && IvfFleetApi.seatRoles(id).equals(List.of("DRIVER"))
            && IvfFleetApi.name(id).equals("Су-25"),
         "The Su-25 in the catalog"
      );
      h.assertTrue(IvfFleetApi.spawnExhibit(level, id, null, null, at.x(), at.y(), at.z(), 0.0F) == null, "No exhibit of an aircraft");
      Entity plane = IvfFleetApi.spawn(level, id, null, null, at.x(), at.y(), at.z(), 90.0F, null);

      try {
         h.assertTrue(
            plane instanceof Su25Entity
               && id.equals(IvfFleetApi.modelId(plane))
               && IvfFleetApi.find(level, plane.getUUID()) == plane
               && !IvfFleetApi.isDestroyed(plane)
               && !IvfFleetApi.isWreck(plane)
               && "green".equals(IvfFleetApi.paintId(plane)),
            "Spawned and found: " + plane
         );
         CompoundTag saved = IvfFleetApi.save(plane);
         h.assertTrue(saved != null && saved.getString("IvfModel").equals(id), "The saved state names the model");
         FakePlayer server = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "IVFSu25"));
         IvfFleetApi.setDisplayMode(plane, true);
         h.assertTrue(
            !IvfFleetApi.seatDriver(plane, server) && !plane.hurt(level.damageSources().generic(), 50.0F),
            "On the stand nobody gets in and it takes no damage"
         );
         IvfFleetApi.setDisplayMode(plane, false);
         h.assertTrue(
            IvfFleetApi.seatDriver(plane, server)
               && IvfFleetApi.hasOccupants(plane)
               && IvfFleetApi.vehicleOf(server) == plane
               && IvfFleetApi.forbidsHandheldWeapon(server),
            "Off the stand the pilot is seated"
         );
         server.stopRiding();
         IvfFleetApi.remove(plane);
         h.assertTrue(plane.isRemoved() && IvfFleetApi.find(level, plane.getUUID()) == null, "remove() takes it out");

         for (String other : List.of("f16:f16", "mi8:mi8amtsh")) {
            h.assertTrue(
               IvfFleetApi.modelIds().contains(other)
                  && IvfFleetApi.vehicleClass(other).equals("AIRCRAFT")
                  && IvfFleetApi.side(other).equals(other.equals("f16:f16") ? "blue" : "red")
                  && IvfFleetApi.seatRoles(other).size() == IvfFleetApi.seats(other)
                  && IvfFleetApi.icon(other).startsWith("ivf:textures/item/"),
               other + " in the catalog"
            );
            Entity craft = IvfFleetApi.spawn(level, other, null, null, at.x(), at.y(), at.z(), 90.0F, null);

            try {
               h.assertTrue(
                  craft != null
                     && IvfFleetApi.isIvfVehicle(craft)
                     && other.equals(IvfFleetApi.modelId(craft))
                     && other.equals(IvfFleetApi.save(craft).getString("IvfModel"))
                     && IvfFleetApi.find(level, craft.getUUID()) == craft
                     && !IvfFleetApi.isDestroyed(craft)
                     && !IvfFleetApi.isWreck(craft)
                     && "green".equals(IvfFleetApi.paintId(craft)),
                  other + " spawned and found: " + craft
               );
            } finally {
               if (craft != null) {
                  craft.discard();
               }
            }
         }

         h.succeed();
      } finally {
         if (plane != null) {
            plane.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-fleet-k"
   )
   public static void everyCatalogModelSpawnsThroughTheApiAndKeepsItsPaintAndKitsThroughSaveAndSpawn(GameTestHelper h) {
      ServerLevel level = level(h);
      Vec3 at = floor(h);
      h.assertTrue(
         IvfFleetApi.modelIds().size() >= HumveeVariant.values().length + TrackedSpec.all().size() + 1,
         "the wheeled models (round 52: the BRDM-2, the Ural-4320, the BTR-80UP; round 55: the Ural gun truck; round 96: the UAZ-469, the UAZ-452, the VAZ-2107), the tracked ones and the Su-25 (API 8)"
      );

      for (String id : IvfFleetApi.modelIds()) {
         if (IvfFleetApi.tracked(id) || VehicleCatalog.modelIds().contains(id)) {
            List<String> paints = IvfFleetApi.paintIds(id);
            String paint = paints.get(paints.size() - 1);
            List<String> asked = IvfFleetApi.kitIds(id);
            ArrayList<VehicleKit> kitsTaken = new ArrayList<>();

            for (String k : asked) {
               VehicleKit kit = VehicleKit.parse(k).orElseThrow();
               if (kit.slotTakenBy(kitsTaken).isEmpty() && kit.clashWith(IvfFleetApi.tracked(id) ? id : VehicleCatalog.family(id), kitsTaken).isEmpty()) {
                  kitsTaken.add(kit);
               }
            }

            List<String> kits = kitsTaken.stream().map(VehicleKit::id).toList();
            Entity vehicle = IvfFleetApi.spawn(level, id, paint, asked, at.x(), at.y(), at.z(), 0.0F, null);
            h.assertTrue(vehicle != null && IvfFleetApi.isIvfVehicle(vehicle) && id.equals(IvfFleetApi.modelId(vehicle)), "Spawned " + id);
            Entity restored = null;

            try {
               h.assertTrue(
                  paint.equals(IvfFleetApi.paintId(vehicle)) && new HashSet<>(kits).equals(IvfFleetApi.kitIds(vehicle)),
                  id + ": paint " + IvfFleetApi.paintId(vehicle) + " kits " + IvfFleetApi.kitIds(vehicle)
               );
               h.assertTrue(
                  !IvfFleetApi.isDestroyed(vehicle) && !IvfFleetApi.hasOccupants(vehicle) && !IvfFleetApi.isOverturned(vehicle),
                  "A new vehicle is whole, empty and upright"
               );
               h.assertTrue(IvfFleetApi.find(level, vehicle.getUUID()) == vehicle, "find() returns it");
               CompoundTag saved = IvfFleetApi.save(vehicle);
               h.assertTrue(
                  saved != null && saved.getString("IvfModel").equals(id) && saved.getString("IvfPaint").equals(paint), "The saved state names model and paint"
               );
               IvfFleetApi.remove(vehicle);
               h.assertTrue(
                  vehicle.isRemoved() && IvfFleetApi.find(level, vehicle.getUUID()) == null && IvfFleetApi.save(null) == null,
                  "remove() takes it out; find() no longer sees it"
               );
               restored = IvfFleetApi.spawn(level, id, null, null, at.x() + 8.0, at.y(), at.z(), 90.0F, saved);
               h.assertTrue(
                  restored != null && paint.equals(IvfFleetApi.paintId(restored)) && new HashSet<>(kits).equals(IvfFleetApi.kitIds(restored)),
                  id + ": the saved state restores paint and kits"
               );
               IvfFleetApi.setPaint(restored, paints.get(0));
               IvfFleetApi.setKits(restored, List.of());
               h.assertTrue(paints.get(0).equals(IvfFleetApi.paintId(restored)) && IvfFleetApi.kitIds(restored).isEmpty(), "setPaint / setKits");
               IvfFleetApi.setKits(restored, List.of("kustar", "no-such-kit", "box"));
               IvfFleetApi.setPaint(restored, "no-such-paint");
               h.assertTrue(paints.get(0).equals(IvfFleetApi.paintId(restored)), "An unknown paint is ignored");
               HashSet<String> expected = new HashSet<>(kits);
               expected.retainAll(Set.of("kustar", "box"));
               h.assertTrue(
                  IvfFleetApi.kitIds(restored).equals(expected),
                  "Unknown kits and kits that do not fit are ignored: " + IvfFleetApi.kitIds(restored) + " vs " + expected
               );
            } finally {
               vehicle.discard();
               if (restored != null) {
                  restored.discard();
               }
            }
         }
      }

      h.assertTrue(IvfFleetApi.spawn(level, "humvee:nonsense", null, null, at.x(), at.y(), at.z(), 0.0F, null) == null, "An unknown model id gives null");
      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-fleet-k"
   )
   public static void damageAmmunitionAndHullKeepThroughTheApiStateAndResupplyFillsTheMagazines(GameTestHelper h) {
      ServerLevel level = level(h);
      Vec3 at = floor(h);
      HumveeEntity vehicle = spawn(h, "maxxpro:maxxpro_m2", "sand", List.of("kustar"));
      Entity again = null;

      try {
         DamageSource source = level.damageSources().generic();
         vehicle.damagePart(HumveeDamage.Part.LEFT_REAR, HumveeDamage.Part.LEFT_REAR.failureJoules + 10.0, source);
         vehicle.damagePart(HumveeDamage.Part.RIGHT_FRONT, 300.0, source);
         vehicle.weaponSystem().control(0L, level.getGameTime(), HumveeWeaponSystem.Weapon.M2, 0.0F, 0.0F, true, false);
         h.assertTrue(vehicle.weaponSystem().tick(level.getGameTime(), true).isPresent(), "One round is fired");
         int ammo = vehicle.weaponSnapshot().ammo();
         int reserve = vehicle.weaponSnapshot().reserve();
         vehicle.applyWeaponDamage(90.0F, source);
         float health = vehicle.hullHealth();
         CompoundTag saved = IvfFleetApi.save(vehicle);
         IvfFleetApi.remove(vehicle);
         again = IvfFleetApi.spawn(level, "maxxpro:maxxpro_m2", null, null, at.x() + 10.0, at.y(), at.z(), 0.0F, saved);
         HumveeEntity e = (HumveeEntity)again;
         h.assertTrue(
            e.damageState().broken(HumveeDamage.Part.LEFT_REAR)
               && (e.damageState().puncturedMask() & HumveeDamage.Part.RIGHT_FRONT.bit()) != 0
               && !e.damageState().broken(HumveeDamage.Part.RIGHT_FRONT),
            "Broken and punctured wheels come back"
         );
         h.assertTrue(
            e.weaponSnapshot().ammo() == ammo && e.weaponSnapshot().reserve() == reserve,
            "Spent ammunition comes back: " + e.weaponSnapshot().ammo() + "/" + e.weaponSnapshot().reserve() + " vs " + ammo + "/" + reserve
         );
         h.assertTrue(e.hullHealth() == health && health < 400.0F, "Hull health comes back: " + e.hullHealth());
         h.assertTrue("sand".equals(IvfFleetApi.paintId(e)) && IvfFleetApi.kitIds(e).equals(Set.of("kustar")), "Paint and kits come back");
         IvfFleetApi.resupply(e);
         HumveeWeaponSystem.Snapshot full = HumveeWeaponSystem.forVariant(HumveeVariant.MAXXPRO_M2).snapshot();
         h.assertTrue(
            e.weaponSnapshot().ammo() == full.ammo() && e.weaponSnapshot().reserve() == full.reserve(), "resupply() fills the magazine and the reserve"
         );
         h.succeed();
      } finally {
         vehicle.discard();
         if (again != null) {
            again.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-fleet-k"
   )
   public static void theFuelShareAndTheAlarmOfApi4(GameTestHelper h) {
      HumveeEntity car = spawn(h, "merc230:merc230", null, List.of());

      try {
         h.assertTrue(
            IvfFleetApi.setFuel(car, 0.5) && Math.abs(car.fuelTank().fraction() - 0.5) < 1.0E-6 && Math.abs(car.fuelLevel() - car.fuelTank().litres()) < 0.01,
            "Half a tank, synchronised: " + car.fuelTank().litres()
         );
         h.assertTrue(!IvfFleetApi.setFuel(null, 0.5) && !IvfFleetApi.alarm(null, 100) && !IvfFleetApi.alarm(car, 0), "Nothing to do for no vehicle or no time");
         h.assertTrue(!car.alarmOn() && IvfFleetApi.alarm(car, 20) && car.alarmOn(), "The alarm sounds once set");
         h.assertTrue(car.hazardLit() == (car.level().getGameTime() / 5L % 2L == 0L), "The hazard lights blink (5 ticks on, 5 off)");
         h.runAfterDelay(5L, () -> h.assertTrue(car.hazardLit() == (car.level().getGameTime() / 5L % 2L == 0L), "Still blinking in step with the game time"));
         h.runAfterDelay(25L, () -> {
            h.assertTrue(!car.alarmOn() && !car.hazardLit(), "The alarm stops after its ticks");
            car.discard();
            h.succeed();
         });
      } catch (RuntimeException var3) {
         car.discard();
         throw var3;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-fleet-p"
   )
   public static void thePaintGunOpensThePaintScreenThePartItemsFitKitsAndTheWrenchTakesThemOff(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 16, 0, false);
      ServerLevel level = level(h);
      HumveeEntity tigr = (HumveeEntity)IvfFleetApi.spawn(
         level, "tigr:gaz_tiger_m1", null, null, p.getX() - 4.5, p.getY(), p.getZ() + 0.5, 0.0F, null
      );
      HumveeEntity maxx = (HumveeEntity)IvfFleetApi.spawn(
         level, "maxxpro:maxxpro", null, null, p.getX() + 5.5, p.getY(), p.getZ() + 0.5, 0.0F, null
      );
      h.assertTrue(tigr != null && maxx != null, "Both spawn on the clear floor");
      VehicleWorld manager = VehicleWorld.get(level);

      for (int i = 0; i < 30; i++) {
         manager.tick();
      }

      Player player = h.makeMockPlayer();
      player.getAbilities().instabuild = false;
      VehicleCustomization.PAINT_GUN_IDS.add("minecraft:stick");
      VehicleCustomization.KIT_ITEM_IDS.put("minecraft:blaze_rod", VehicleKit.KUSTAR);
      VehicleCustomization.KIT_ITEM_IDS.put("minecraft:bone", VehicleKit.BOX);
      VehicleCustomization.KIT_ITEM_IDS.put("minecraft:feather", VehicleKit.TENT);
      ArrayList<Entity> opened = new ArrayList<>();
      BiConsumer<Player, Entity> opener = PaintNetwork.opener;
      PaintNetwork.opener = (who, vehicle) -> opened.add(vehicle);

      try {
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
         tigr.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(opened.equals(List.of(tigr)) && tigr.livery() == HumveeLivery.GREEN, "The click opens the screen and paints nothing yet: " + opened);
         net.minecraft.world.phys.Vec3 stood = player.position();
         player.getAbilities().instabuild = true;
         player.setPos(tigr.getX() + 3.0, tigr.getY(), tigr.getZ());
         h.assertTrue(
            VehicleCustomization.repaint(player, tigr, "digital") == VehicleCustomization.Repaint.PAINTED && tigr.livery() == HumveeLivery.DIGITAL,
            "The Tigr takes the paint chosen on the screen"
         );
         h.assertTrue(
            VehicleCustomization.repaint(player, maxx, "vsy") == VehicleCustomization.Repaint.UNKNOWN_PAINT && maxx.livery() == HumveeLivery.GREEN,
            "The MaxxPro has no VSY paint"
         );
         player.getAbilities().instabuild = false;
         player.setPos(stood.x, stood.y, stood.z);
         h.assertTrue(tigr.variant().texture(tigr.livery()).equals("ivf:textures/tigr/tigr_digital.png"), "The digital paint is the atlas of the owner's model");
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLAZE_ROD, 2));
         tigr.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(tigr.kits().equals(List.of(VehicleKit.KUSTAR)) && player.getMainHandItem().getCount() == 1, "The kit is fitted and one part item used up");
         tigr.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(tigr.kits().size() == 1 && player.getMainHandItem().getCount() == 1, "The same kit is not fitted twice and the item stays");
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FEATHER, 1));
         maxx.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(maxx.kits().isEmpty() && player.getMainHandItem().getCount() == 1, "The tent does not fit a MaxxPro");
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE, 1));
         HumveeEntity humvee = (HumveeEntity)IvfFleetApi.spawn(
            level, "humvee:m1167_dshk", null, null, p.getX() + 0.5, p.getY(), p.getZ() - 10, 0.0F, null
         );
         h.assertTrue(humvee != null, "A Humvee for the box");

         try {
            humvee.interact(player, InteractionHand.MAIN_HAND);
            h.assertTrue(humvee.kits().equals(List.of(VehicleKit.BOX)) && player.getMainHandItem().isEmpty(), "The box fits a Humvee");
         } finally {
            humvee.discard();
         }

         player.getAbilities().instabuild = true;
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLAZE_ROD, 1));
         maxx.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(maxx.kits().equals(List.of(VehicleKit.KUSTAR)) && player.getMainHandItem().getCount() == 1, "Creative keeps the item");
         player.getAbilities().instabuild = false;
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
         DamageSource attack = level.damageSources().playerAttack(player);
         h.assertTrue(maxx.hurt(attack, 1.0F) && maxx.kits().isEmpty(), "A left click with the wrench takes the kit off");
         maxx.hurt(attack, 1.0F);
         h.assertTrue(
            maxx.kits().isEmpty() && maxx.hullHealth() == 400.0F && !maxx.isRemoved(),
            "With nothing to take off a left click with the wrench does no damage and packs nothing"
         );
         player.setShiftKeyDown(true);
         tigr.setPaint(HumveeLivery.CAMO);
         Vec3 side = manager.root(tigr).worldPoint(new Vec3(1.45, 1.9, 0.3));
         player.setPos(side.x() + 1.8, side.y() - 1.62, side.z());
         player.lookAt(Anchor.EYES, new net.minecraft.world.phys.Vec3(side.x(), side.y(), side.z()));
         h.assertTrue(tigr.hurt(attack, 1.0F) && tigr.isRemoved(), "Sneaking + left click with the wrench packs the vehicle");
         player.setShiftKeyDown(false);
         ItemStack packed = ItemStack.EMPTY;

         for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(VehicleRegistry.vehicleItem(HumveeVariant.TIGR_M1))) {
               packed = s;
            }
         }

         h.assertTrue(
            !packed.isEmpty() && packed.getTag().getString("IvfPaint").equals("camo") && packed.getTag().getList("IvfKits", 8).size() == 1,
            "The packed item carries paint and kits"
         );
         BlockPos useAt = p.below();
         UseOnContext context = new UseOnContext(
            level,
            player,
            InteractionHand.MAIN_HAND,
            packed,
            new BlockHitResult(
               new net.minecraft.world.phys.Vec3(useAt.getX() + 0.5, useAt.getY() + 1, useAt.getZ() + 0.5), Direction.UP, useAt, false
            )
         );
         InteractionResult result = packed.useOn(context);
         List<HumveeEntity> placed = level.getEntitiesOfClass(HumveeEntity.class, new AABB(useAt).inflate(6.0), e -> !e.isRemoved() && e != maxx && e != tigr);
         h.assertTrue(
            result.consumesAction() && placed.size() == 1 && placed.get(0).livery() == HumveeLivery.CAMO && placed.get(0).kits().equals(List.of(VehicleKit.KUSTAR)),
            "The item spawns the vehicle with its paint and kits: " + placed
         );
         placed.forEach(Entity::discard);
         h.succeed();
      } finally {
         VehicleCustomization.PAINT_GUN_IDS.remove("minecraft:stick");
         VehicleCustomization.KIT_ITEM_IDS.remove("minecraft:blaze_rod");
         VehicleCustomization.KIT_ITEM_IDS.remove("minecraft:bone");
         VehicleCustomization.KIT_ITEM_IDS.remove("minecraft:feather");
         PaintNetwork.opener = opener;
         VehicleTestTerrain.release();
         tigr.discard();
         maxx.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-fleet-k"
   )
   public static void paintAndKitsSurviveEntityNbtTheSpawnPacketAndTheOldSaveFormat(GameTestHelper h) {
      ServerLevel level = level(h);

      for (String model : List.of("humvee:m1114_mk19", "tigr:gaz_tiger_m", "maxxpro:maxxpro_dshk")) {
         HumveeLivery paint = HumveeLivery.DIGITAL;
         HumveeEntity vehicle = spawn(h, model, paint.id(), List.of("kustar"));
         HumveeEntity restored = null;
         HumveeEntity old = null;

         try {
            CompoundTag saved = vehicle.saveWithoutId(new CompoundTag());
            h.assertTrue(
               saved.getString("IvfLivery").equals(paint.id()) && saved.getList("IvfKits", 8).size() == 1,
               model + ": the entity tag keeps the paint id and the kit ids: " + saved
            );
            saved.putUUID("UUID", UUID.randomUUID());
            restored = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
            restored.load(saved);
            h.assertTrue(
               restored.livery() == paint && restored.kits().equals(List.of(VehicleKit.KUSTAR)) && restored.kitMask() == VehicleKit.KUSTAR.bit(),
               model + ": loaded"
            );
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

            try {
               vehicle.writeSpawnData(buffer);
               h.assertTrue(
                  buffer.readVarInt() == vehicle.variant().ordinal() && buffer.readVarInt() == paint.ordinal(),
                  model + ": the spawn header carries the paint slot"
               );
            } finally {
               buffer.release();
            }

            CompoundTag legacy = new CompoundTag();
            legacy.putString("IvfVariant", vehicle.variant().id());
            legacy.putString("IvfLivery", "camo");
            legacy.putUUID("UUID", UUID.randomUUID());
            old = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
            old.load(legacy);
            h.assertTrue(old.kits().isEmpty() && old.livery() == HumveeLivery.CAMO, model + ": an old save loads: " + old.livery());
            CompoundTag broken = new CompoundTag();
            broken.putString("IvfVariant", vehicle.variant().id());
            broken.putString("IvfLivery", "nonsense");
            broken.putUUID("UUID", UUID.randomUUID());
            ListTag list = new ListTag();
            list.add(StringTag.valueOf("box"));
            list.add(StringTag.valueOf("kustar"));
            list.add(StringTag.valueOf("kustar"));
            list.add(StringTag.valueOf("zzz"));
            broken.put("IvfKits", list);
            HumveeEntity damaged = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
            damaged.load(broken);
            h.assertTrue(
               damaged.livery() == HumveeLivery.GREEN
                  && damaged.kits()
                     .equals(vehicle.variant().kits().contains(VehicleKit.BOX) ? List.of(VehicleKit.KUSTAR, VehicleKit.BOX) : List.of(VehicleKit.KUSTAR)),
               model + ": nonsense in the tag is dropped: " + damaged.kits()
            );
         } finally {
            vehicle.discard();
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-fleet-k"
   )
   public static void theTigrAndTheMaxxProSeatTheirCrewOpenTheDoorOfTheSeatAndTheGunnerFires(GameTestHelper h) {
      ServerLevel level = level(h);

      for (String model : List.of("tigr:gaz_tiger_m", "maxxpro:maxxpro_mk19")) {
         HumveeEntity vehicle = spawn(h, model, null, null);
         HumveeVariant variant = vehicle.variant();
         ArrayList<Player> riders = new ArrayList<>();

         try {
            HumveeRig rig = vehicle.rig();
            h.assertTrue(rig.doors().size() == variant.panels().size(), "The doors are bodies");

            for (int i = 0; i < variant.seats().size(); i++) {
               Player rider = h.makeMockPlayer();
               riders.add(rider);
               h.assertTrue(vehicle.mount(rider, i), model + " seat " + i + " takes its rider");
               String panel = variant.seatPanel(i);
               if (panel != null) {
                  h.assertTrue(rig.open(panel), model + " seat " + i + " opens " + panel);
               }
            }

            h.assertTrue(vehicle.getControllingPassenger() == riders.get(0) && vehicle.seatMap().size() == variant.seats().size(), "Only seat 0 drives, every seat is taken");
            Player extra = h.makeMockPlayer();
            h.assertTrue(!vehicle.mount(extra, variant.seats().size()) && !vehicle.mount(extra, -1) && !vehicle.mount(extra, 0), "No seat beyond the last");

            for (int ix = 0; ix < variant.seats().size(); ix++) {
               net.minecraft.world.phys.Vec3 dismount = vehicle.getDismountLocationForPassenger((LivingEntity)riders.get(ix));
               double side = variant.dismountSide(ix);
               h.assertTrue(
                  dismount != null && Double.isFinite(dismount.x) && (dismount.x - vehicle.getX()) * side > 1.4,
                  model + " rider " + ix + " steps out on his own side: " + dismount
               );
            }

            if (variant.armed()) {
               int gunner = variant.gunnerSeat();
               HumveeWeaponSystem.Weapon gun = vehicle.weaponSystem().installed();
               h.assertTrue(
                  vehicle.isGunner((Entity)riders.get(gunner))
                     && !vehicle.isGunner((Entity)riders.get(0))
                     && (variant.seatedGunner() ? !variant.standingSeat(gunner) : variant.standingSeat(gunner)),
                  "The gunner stands in the turret (the Tigr's sits at the station's console)"
               );
               long tick = level.getGameTime();
               vehicle.weaponControl(riders.get(0), new WeaponNetwork.Controls(vehicle.getId(), 0L, gun, 0.0, 0.0F, true, false));
               h.assertTrue(vehicle.weaponSystem().tick(tick, true).isEmpty(), "The driver cannot fire the turret");
               vehicle.weaponControl(riders.get(gunner), new WeaponNetwork.Controls(vehicle.getId(), 1L, gun, 0.0, 0.0F, true, false));
               Optional<HumveeWeaponSystem.Shot> shot = vehicle.weaponSystem().tick(tick + 1L, true);
               h.assertTrue(shot.isPresent() && shot.get().weapon() == gun, "The gunner fires the " + gun);
               BodyState root = VehicleWorld.get(level).root(vehicle);
               Vec3 muzzle = root.worldPoint(HumveeWeaponSystem.muzzle(variant.weaponMount(), vehicle.weaponSystem().spec(gun), 0.0F, 0.0F));
               h.assertTrue(
                  muzzle.y() - root.position().y() > 3.3 && muzzle.z() - root.position().z() > 1.0, "The muzzle is at the roof turret of the JSON: " + muzzle
               );
            }

            for (Player rider : riders) {
               rider.stopRiding();
            }

            h.assertTrue(vehicle.getPassengers().isEmpty() && vehicle.seatMap().isEmpty(), "Everyone is out");
         } finally {
            for (Player rider : riders) {
               rider.stopRiding();
            }

            vehicle.discard();
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-fleet-k"
   )
   public static void hitsExplosionsAndDestructionNeverThrowOnTheNewVehiclesAndSaveAndLoadKeepTheirDoors(GameTestHelper h) {
      ServerLevel level = level(h);

      for (String model : List.of("tigr:gaz_tiger_m1", "maxxpro:maxxpro_m2")) {
         HumveeEntity keeper = spawn(h, "toyota:toyota", null, null, -7.0);
         HumveeEntity vehicle = spawn(h, model, "green2", List.of("kustar"));
         HumveeEntity restored = null;

         try {
            VehicleWorld manager = VehicleWorld.get(level);

            for (int i = 0; i < 10; i++) {
               manager.tick();
            }

            Player shooter = h.makeMockPlayer();
            DamageSource projectile = level.damageSources().mobProjectile(shooter, shooter);

            for (int i = 0; i < 6; i++) {
               vehicle.hurt(projectile, 6.0F);
            }

            vehicle.hurt(level.damageSources().explosion(null, null), 10.0F);
            BallisticDamage.blast(vehicle, manager.root(vehicle).worldPoint(new Vec3(2.5, 1.4, 0.0)), 9000.0, level.damageSources().generic());

            for (int i = 0; i < 10; i++) {
               manager.tick();
            }

            h.assertTrue(!vehicle.isRemoved(), model + ": a few hits do not destroy it");
            vehicle.rig().setDoor("hatch1", true);

            for (int i = 0; i < 30; i++) {
               manager.tick();
            }

            CompoundTag saved = vehicle.saveWithoutId(new CompoundTag());
            saved.putUUID("UUID", UUID.randomUUID());
            vehicle.remove(RemovalReason.UNLOADED_TO_CHUNK);
            restored = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
            restored.load(saved);
            level.addFreshEntity(restored);
            HumveeRig rig = VehicleWorld.get(level).ensure(restored).rig();
            h.assertTrue(
               restored.variant().modelId().equals(model) && restored.livery() == HumveeLivery.GREEN_2 && restored.kits().equals(List.of(VehicleKit.KUSTAR)),
               model + ": loaded"
            );
            h.assertTrue(rig.open("hatch1"), model + ": the open door is still open");

            for (int i = 0; i < 20; i++) {
               VehicleWorld.get(level).tick();
            }

            for (HumveeDamage.Part part : HumveeDamage.Part.values()) {
               if (part.detachable() && part != HumveeDamage.Part.GUN && part != HumveeDamage.Part.TURRET) {
                  restored.damagePart(part, part.failureJoules + 1.0, projectile);
               }
            }

            for (int i = 0; i < 20; i++) {
               VehicleWorld.get(level).tick();
            }

            restored.applyWeaponDamage(1000.0F, projectile);
            h.assertTrue(restored.isRemoved() && IvfFleetApi.isDestroyed(restored), model + ": destroyed at the end of its hull reserve");

            for (int i = 0; i < 5; i++) {
               VehicleWorld.get(level).tick();
            }
         } finally {
            keeper.discard();
            vehicle.discard();
            if (restored != null) {
               restored.discard();
            }
         }
      }

      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 100,
      batch = "ivf-fleet-k"
   )
   public static void theLastPlayerWhoStruckAVehicleIsRememberedAndAWreckIsToldFromAVehicleThatMerelyWentAway(GameTestHelper h) {
      ServerLevel level = level(h);
      h.assertTrue(true, "The contract is at version 8 or later (round 73: 9, the oil fires)");
      HumveeEntity vehicle = spawn(h, "maxxpro:maxxpro_m2", "sand", List.of());
      HumveeEntity keeper = spawn(h, "toyota:toyota", null, null, -7.0);
      Player first = h.makeMockPlayer();
      Player second = h.makeMockPlayer();
      Player driver = h.makeMockPlayer();
      HumveeEntity reloaded = null;
      HumveeEntity stale = null;

      try {
         h.assertTrue(
            IvfFleetApi.lastAttacker(vehicle) == null && IvfFleetApi.lastAttacker(null) == null && !IvfFleetApi.isWreck(vehicle) && !IvfFleetApi.isWreck(null),
            "A new vehicle was struck by nobody and is no wreck"
         );
         vehicle.applyWeaponDamage(4.0F, level.damageSources().onFire());
         vehicle.applyWeaponDamage(4.0F, level.damageSources().generic());
         h.assertTrue(IvfFleetApi.lastAttacker(vehicle) == null, "A fire and a damage without a player are nobody's");
         vehicle.damagePart(HumveeDamage.Part.RIGHT_FRONT, 300.0, level.damageSources().mobProjectile(first, first));
         h.assertTrue(first.getUUID().equals(IvfFleetApi.lastAttacker(vehicle)), "A part struck by a player is his");
         vehicle.bulletPoints(HumveeDamage.Part.LEFT_FRONT, 1, level.damageSources().mobProjectile(second, second), null);
         h.assertTrue(second.getUUID().equals(IvfFleetApi.lastAttacker(vehicle)), "The last one to strike wins (a bullet on a wheel)");
         vehicle.applyWeaponDamage(20.0F, level.damageSources().mobProjectile(first, first));
         h.assertTrue(first.getUUID().equals(IvfFleetApi.lastAttacker(vehicle)), "The hull reserve counts too");
         h.assertTrue(vehicle.mount(driver, 0), "The driver gets in");
         vehicle.applyWeaponDamage(5.0F, level.damageSources().mobProjectile(driver, driver));
         vehicle.damagePart(HumveeDamage.Part.LEFT_REAR, 300.0, level.damageSources().mobProjectile(driver, driver));
         driver.stopRiding();
         vehicle.applyWeaponDamage(4.0F, level.damageSources().onFire());
         h.assertTrue(first.getUUID().equals(IvfFleetApi.lastAttacker(vehicle)), "The crew's own shot and the fire that follows change nothing");
         CompoundTag saved = vehicle.saveWithoutId(new CompoundTag());
         saved.putUUID("UUID", UUID.randomUUID());
         reloaded = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
         reloaded.load(saved);
         level.addFreshEntity(reloaded);
         h.assertTrue(first.getUUID().equals(IvfFleetApi.lastAttacker(reloaded)), "A restart keeps the memory");
         CompoundTag hangar = IvfFleetApi.save(vehicle);
         h.assertTrue(
            hangar != null && !hangar.contains("IvfLastAttacker") && hangar.getInt("IvfApi") == 29,
            "The hangar state does not carry the attacker: a vehicle that comes back is clean"
         );
         CompoundTag old = vehicle.saveWithoutId(new CompoundTag());
         old.putUUID("UUID", UUID.randomUUID());
         old.putLong("IvfLastAttackTick", level.getGameTime() - 6000L - 1L);
         stale = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
         stale.load(old);
         level.addFreshEntity(stale);
         h.assertTrue(IvfFleetApi.lastAttacker(stale) == null, "A hit older than five minutes is forgotten");
         IvfFleetApi.remove(keeper);
         h.assertTrue(keeper.isRemoved() && IvfFleetApi.isDestroyed(keeper) && !IvfFleetApi.isWreck(keeper), "A vehicle removed by the hangar is no wreck");
         reloaded.remove(RemovalReason.UNLOADED_TO_CHUNK);
         h.assertTrue(!IvfFleetApi.isWreck(reloaded), "A vehicle unloaded with its chunk is no wreck");
         vehicle.applyWeaponDamage(1000.0F, level.damageSources().mobProjectile(second, second));
         h.assertTrue(vehicle.isRemoved() && IvfFleetApi.isDestroyed(vehicle) && IvfFleetApi.isWreck(vehicle), "The destroyed vehicle is a wreck");
         h.assertTrue(second.getUUID().equals(IvfFleetApi.lastAttacker(vehicle)), "and the wreck still names the player who finished it");
         h.assertTrue(
            !IvfFleetApi.isWreck(new ArmorStand(level, 0.0, 0.0, 0.0)) && IvfFleetApi.lastAttacker(driver) == null,
            "Anything but an IVF vehicle: no wreck, no attacker"
         );
         h.succeed();
      } finally {
         vehicle.discard();
         keeper.discard();
         if (reloaded != null) {
            reloaded.discard();
         }

         if (stale != null) {
            stale.discard();
         }

         driver.stopRiding();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 200,
      batch = "ivf-fleet-k"
   )
   public static void theHangarStageHoldsAnExhibitStillRefusesRidersAndDamageAndGivesItBack(GameTestHelper h) {
      ServerLevel level = level(h);
      HumveeEntity vehicle = spawn(h, "maxxpro:maxxpro_m2", "digital", List.of("kustar"));
      Player rider = h.makeMockPlayer();
      Player other = h.makeMockPlayer();
      h.assertTrue(vehicle.mount(rider, 0), "A live vehicle takes its driver");
      IvfFleetApi.setDisplayMode(vehicle, true);

      try {
         h.assertTrue(vehicle.getPassengers().isEmpty() && vehicle.displayMode(), "Making it an exhibit lets the rider go");
         h.assertTrue(!vehicle.mount(other, 1) && !vehicle.mount(other, 6) && !IvfFleetApi.hasOccupants(vehicle), "Nobody gets in");
         DamageSource source = level.damageSources().mobProjectile(rider, rider);
         h.assertTrue(
            !vehicle.hurt(source, 50.0F)
               && !vehicle.damagePart(HumveeDamage.Part.LEFT_FRONT, 9000.0, source)
               && !vehicle.applyWeaponDamage(50.0F, source)
               && vehicle.hullHealth() == 400.0F
               && vehicle.damageState().brokenMask() == 0,
            "No damage"
         );
         BallisticDamage.blast(vehicle, VehicleWorld.get(level).root(vehicle).worldPoint(new Vec3(2.5, 1.4, 0.0)), 9000.0, source);
         h.assertTrue(vehicle.damageState().brokenMask() == 0 && !vehicle.isRemoved(), "Not even a blast hurts it");
         h.assertTrue(vehicle.interact(other, InteractionHand.MAIN_HAND).consumesAction() && vehicle.kits().equals(List.of(VehicleKit.KUSTAR)), "A click does nothing");
         h.assertTrue(!VehicleWorld.get(level).held(vehicle), "It is not held before it has settled");
      } catch (Error | RuntimeException var6) {
         vehicle.discard();
         throw var6;
      }

      h.runAfterDelay(
         70L,
         () -> {
            try {
               VehicleWorld manager = VehicleWorld.get(level);

               for (int i = 0; i < 10; i++) {
                  manager.tick();
               }

               h.assertTrue(manager.held(vehicle), "After 3 s the physics holds it kinematic");
               Vec3 where = manager.root(vehicle).position();

               for (int i = 0; i < 40; i++) {
                  manager.tick();
               }

               h.assertTrue(manager.root(vehicle).position().subtract(where).length() < 1.0E-9, "It stays exactly where it is");
               CompoundTag saved = vehicle.saveWithoutId(new CompoundTag());
               saved.putUUID("UUID", UUID.randomUUID());
               HumveeEntity again = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), level);
               again.load(saved);
               h.assertTrue(again.displayMode() && !again.displayFrozen(), "The flag is saved with the entity");
               IvfFleetApi.setDisplayMode(vehicle, false);

               for (int i = 0; i < 3; i++) {
                  manager.tick();
               }

               h.assertTrue(
                  !manager.held(vehicle) && !vehicle.displayMode() && vehicle.mount(other, 0), "Given back: released from the hold, takes a driver again"
               );
               other.stopRiding();
               IvfFleetApi.setDisplayMode(null, true);
               h.succeed();
            } finally {
               rider.stopRiding();
               other.stopRiding();
               vehicle.discard();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-fleet-k"
   )
   public static void vehicleOfAndSeatDriverAndTheSnbtRoundTripOfTheSavedState(GameTestHelper h) {
      ServerLevel level = level(h);
      HumveeEntity tigr = spawn(h, "tigr:gaz_tiger_m1", "sand", List.of("kustar"));
      HumveeEntity maxx = spawn(h, "maxxpro:maxxpro_m2", null, null, 7.0);

      try {
         Player player = h.makeMockPlayer();
         h.assertTrue(
            tigr.mount(player, 0)
               && IvfFleetApi.vehicleOf(player.getVehicle()) == tigr
               && IvfFleetApi.vehicleOf(tigr) == tigr
               && IvfFleetApi.vehicleOf(player) == tigr,
            "vehicleOf: the vehicle a player rides, and the vehicle itself"
         );
         Cow cow = (Cow)EntityType.COW.create(level);
         h.assertTrue(IvfFleetApi.vehicleOf(null) == null && IvfFleetApi.vehicleOf(cow) == null, "vehicleOf: anything else is null");
         player.stopRiding();
         h.assertTrue(!IvfFleetApi.seatDriver(null, null) && !IvfFleetApi.seatDriver(tigr, null), "seatDriver: not a vehicle, no player");
         maxx.damagePart(HumveeDamage.Part.RIGHT_REAR, HumveeDamage.Part.RIGHT_REAR.failureJoules + 10.0, level.damageSources().generic());
         maxx.damagePart(HumveeDamage.Part.LEFT_FRONT, 300.0, level.damageSources().generic());
         maxx.weaponSystem().replenish(HumveeWeaponSystem.Weapon.M2, 123);
         maxx.applyWeaponDamage(77.0F, level.damageSources().generic());
         IvfFleetApi.setPaint(maxx, "digital");
         IvfFleetApi.setKits(maxx, List.of("kustar"));
         CompoundTag saved = IvfFleetApi.save(maxx);
         String text = saved.toString();

         CompoundTag parsed;
         try {
            parsed = TagParser.parseTag(text);
         } catch (CommandSyntaxException var19) {
            throw new AssertionError("SNBT: " + var19.getMessage() + " in " + text);
         }

         h.assertTrue(parsed.toString().equals(text) && parsed.equals(saved), "The saved state survives SNBT unchanged (" + text.length() + " characters)");
         IvfFleetApi.remove(maxx);
         Entity back = IvfFleetApi.spawn(level, "maxxpro:maxxpro_m2", null, null, floor(h).x() + 9.0, floor(h).y(), floor(h).z(), 135.0F, parsed);

         try {
            HumveeEntity e = (HumveeEntity)back;
            h.assertTrue(
               e.damageState().broken(HumveeDamage.Part.RIGHT_REAR)
                  && (e.damageState().puncturedMask() & HumveeDamage.Part.LEFT_FRONT.bit()) != 0
                  && e.weaponSnapshot().reserve() == 1023
                  && e.hullHealth() == 323.0F
                  && "digital".equals(IvfFleetApi.paintId(e))
                  && IvfFleetApi.kitIds(e).equals(Set.of("kustar")),
               "Everything comes back from the parsed text"
            );
            h.assertTrue(Math.abs(Mth.wrapDegrees(e.getYRot() - 135.0F)) < 0.01, "The yaw is the entity yaw that was asked for: " + e.getYRot());
            h.assertTrue(IvfFleetApi.find(level, e.getUUID()) == e, "find() sees it");
         } finally {
            if (back != null) {
               back.discard();
            }
         }

         h.succeed();
      } finally {
         tigr.discard();
         maxx.discard();
      }
   }

   private static void drive(GameTestHelper h, String model, int seatsToFill, int ticks, double minimumMetres, double minimumPeak) {
      BlockPos p = VehicleTestTerrain.track(h, 60, 0, false);
      ServerLevel level = level(h);
      h.runAfterDelay(
         5L,
         () -> {
            String family = HumveeVariant.parse(model.substring(model.indexOf(58) + 1)).orElseThrow().family();
            HumveeEntity vehicle = (HumveeEntity)IvfFleetApi.spawn(
               level,
               model,
               VehiclePaints.paint(family, "camo").isPresent() ? "camo" : "sand",
               List.of("kustar"),
               p.getX() + 0.5,
               p.getY(),
               p.getZ() - 8,
               0.0F,
               null
            );
            h.assertTrue(vehicle != null, "The vehicle spawns on the clear floor");
            ArrayList<Player> riders = new ArrayList<>();

            try {
               VehicleWorld manager = VehicleWorld.get(level);
               HumveeRig rig = vehicle.rig();

               for (int i = 0; i < seatsToFill; i++) {
                  Player rider = h.makeMockPlayer();
                  riders.add(rider);
                  h.assertTrue(vehicle.mount(rider, i), "Seat " + i + " takes its rider");
               }

               double startZ = vehicle.getZ();
               double speed = 0.0;
               int used = 0;

               for (int i = 0; i < ticks && vehicle.getZ() - startZ < minimumMetres + 4.0; used++) {
                  vehicle.control(riders.get(0), new VehicleNetwork.Controls(vehicle.getId(), i + 1, 1.0F, 0.0F, 0.0F, false, false, false));
                  manager.tick();
                  speed = Math.max(speed, rig.speed());
                  i++;
               }

               h.assertTrue(!manager.held(vehicle), "Terrain was available all the way");
               h.assertTrue(
                  vehicle.getZ() - startZ > minimumMetres && speed > minimumPeak,
                  "The fully loaded vehicle drives: " + (vehicle.getZ() - startZ) + " m, peak " + speed + " m/s"
               );
               h.assertTrue(manager.physics().state(rig.car().chassis()).rotation().rotate(Vec3.Y).y() > 0.99, "Upright");
               BodyState root = manager.root(vehicle);

               for (int i = 0; i < seatsToFill; i++) {
                  Player rider = riders.get(i);
                  Vec3 expected = root.worldPoint(vehicle.seatAnchor(i).add(vehicle.variant().riderOffset(i)));
                  double error = Math.sqrt(
                     Math.pow(rider.getX() - expected.x(), 2.0)
                        + Math.pow(rider.getY() - expected.y(), 2.0)
                        + Math.pow(rider.getZ() - expected.z(), 2.0)
                  );
                  h.assertTrue(error < 0.06, "Rider " + i + " is held at his seat: off by " + error);
               }

               for (int i = 0; i < 200 && Math.abs(rig.speed()) > 0.2; i++) {
                  vehicle.control(riders.get(0), new VehicleNetwork.Controls(vehicle.getId(), used + i + 1, 0.0F, 1.0F, 0.0F, true, false, false));
                  manager.tick();
               }

               h.assertTrue(
                  Math.abs(rig.speed()) < 0.5 && Math.abs(vehicle.getX() - (p.getX() + 0.5)) < 2.5, "It stops within its lane: " + rig.speed()
               );

               for (Player rider : riders) {
                  rider.stopRiding();
               }

               h.succeed();
            } finally {
               VehicleTestTerrain.release();

               for (Player rider : riders) {
                  rider.stopRiding();
               }

               vehicle.discard();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 260,
      batch = "ivf-fleet-n"
   )
   public static void aFullyLoadedTigrDrivesOnRealBlocksCarriesNineRidersAndStopsInItsLane(GameTestHelper h) {
      drive(h, "tigr:gaz_tiger_m1", 9, 200, 25.0, 6.0);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-fleet-m"
   )
   public static void aFullyLoadedMaxxProDrivesOnRealBlocksCarriesSevenRidersAndStopsInItsLane(GameTestHelper h) {
      drive(h, "maxxpro:maxxpro_m2", 7, 240, 25.0, 6.0);
   }
}
