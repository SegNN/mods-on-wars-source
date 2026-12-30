package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.InspectionNetwork;
import ivf.forge.vehicle.InspectionService;
import ivf.forge.vehicle.VehicleInteraction;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponPersistence;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class InspectionGameTests {
   private static ServerPlayer inspector(GameTestHelper h, HumveeEntity v) {
      FakePlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "IVFInspect"));
      p.getAbilities().instabuild = false;
      p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
      aim(p, v, new Vec3(0.0, 1.8, 4.0), new Vec3(0.0, 1.0, 2.0));
      return p;
   }

   private static void aim(ServerPlayer p, HumveeEntity v, Vec3 eye, Vec3 target) {
      BodyState root = VehicleWorld.get(v.level()).root(v);
      Vec3 a = root.worldPoint(eye);
      Vec3 b = root.worldPoint(target);
      Vec3 direction = b.subtract(a).normalized();
      p.setPos(a.x(), a.y() - p.getEyeHeight(), a.z());
      p.setYRot((float)(-Math.toDegrees(Math.atan2(direction.x(), direction.z()))));
      p.setXRot((float)(-Math.toDegrees(Math.asin(direction.y()))));
   }

   private static void pulse(GameTestHelper h, ServerPlayer p, HumveeEntity v, int kind, int part, int start, int end) {
      for (int t = start; t <= end; t += 4) {
         h.runAfterDelay(t, () -> InspectionService.intent(p, new InspectionNetwork.Action(v.getId(), v.getUUID(), kind, part)));
      }
   }

   private static HumveeEntity car(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 3, 6));

      for (int x = -6; x <= 6; x++) {
         for (int z = -6; z <= 6; z++) {
            for (int y = 0; y < 8; y++) {
               h.getLevel().setBlockAndUpdate(p.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }

            h.getLevel().setBlockAndUpdate(p.offset(x, -1, z), Blocks.STONE.defaultBlockState());
         }
      }

      HumveeEntity v = HumveeEntity.spawn(
         h.getLevel(), p.getX(), p.getY() + 0.036283750000000003 + 0.04, p.getZ(), 0.0F, HumveeVariant.M1114_M2, HumveeLivery.SAND
      );
      h.assertTrue(v != null, "spawn");

      for (int i = 0; i < 80; i++) {
         VehicleWorld.get(h.getLevel()).tick();
      }

      return v;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 30,
      batch = "ivf-inspection"
   )
   public static void replacingWheelAndDoorPreservesOtherDebrisRootAndAmmunition(GameTestHelper h) {
      HumveeEntity v = car(h);

      try {
         VehicleWorld manager = VehicleWorld.get(h.getLevel());

         for (HumveeDamage.Part p : List.of(HumveeDamage.Part.LEFT_FRONT, HumveeDamage.Part.HATCH1, HumveeDamage.Part.GUN)) {
            v.damagePart(p, 10000.0, h.getLevel().damageSources().generic());
         }

         BodyHandle gun = v.rig().detachedWeapon(HumveeDamage.Part.GUN);
         Vec3 position = manager.physics().state(gun).position();
         BodyState root = manager.root(v);
         CompoundTag ammunition = WeaponPersistence.save(v.weaponSystem());
         manager.repair(v, HumveeDamage.Part.LEFT_FRONT);
         h.assertTrue(
            !v.damageState().broken(HumveeDamage.Part.LEFT_FRONT)
               && v.rig().car().attached(v.rig().car().wheels().stream().filter(w -> w.definition().id().equals("left-front")).findFirst().orElseThrow()),
            "New wheel has real suspension mount"
         );
         h.assertTrue(v.damageState().broken(HumveeDamage.Part.HATCH1) && v.damageState().broken(HumveeDamage.Part.GUN), "Unrelated damage retained");
         h.assertTrue(manager.root(v).position().subtract(root.position()).length() < 1.0E-7, "Repair cannot teleport hull");
         h.assertTrue(
            manager.physics().state(v.rig().detachedWeapon(HumveeDamage.Part.GUN)).position().subtract(position).length() < 1.0E-7, "Other debris retained"
         );
         manager.repair(v, HumveeDamage.Part.HATCH1);
         h.assertTrue(!v.rig().detached("hatch1"), "Door hinge repaired");
         h.assertTrue(ammunition.equals(WeaponPersistence.save(v.weaponSystem())), "Service must not award ammo");

         for (int i = 0; i < 20; i++) {
            manager.tick();
         }

         h.assertTrue(manager.root(v).linearVelocity().length() < 5.0, "Restored mounts remain stable");
         h.succeed();
      } finally {
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 30,
      batch = "ivf-inspection"
   )
   public static void inspectionPacketsRoundTripActualDamageCrewAmmoAndRicochet(GameTestHelper h) {
      HumveeEntity v = car(h);

      try {
         v.damagePart(HumveeDamage.Part.ENGINE, 900.0, h.getLevel().damageSources().generic());
         InspectionNetwork.Message message = new InspectionNetwork.Message(
            3, InspectionService.view(v), 0, 0, -1, 37L, List.of(new InspectionNetwork.Impact(new Vec3(1.0, 1.0, 1.0), HumveeDamage.Part.ENGINE.ordinal(), 2))
         );
         FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

         try {
            InspectionNetwork.encode(message, buffer);
            InspectionNetwork.Message copy = InspectionNetwork.decode(buffer);
            h.assertTrue(buffer.readableBytes() == 0 && copy.path().equals(message.path()), "Bounded actual ballistic path");
            h.assertTrue(Arrays.equals(copy.view().damage().energy(), message.view().damage().energy()), "Damage energy retained");
            h.assertTrue(copy.view().ammunition().equals(message.view().ammunition()), "Ammunition retained");

            for (Entry<String, BodyState> entry : message.view().state().bodies().entrySet()) {
               BodyState a = entry.getValue();
               BodyState b = copy.view().state().bodies().get(entry.getKey());
               h.assertTrue(
                  b != null
                     && a.position().subtract(b.position()).length() < 1.0E-6
                     && a.linearVelocity().subtract(b.linearVelocity()).length() < 1.0E-6
                     && Math.abs(
                           a.rotation().x() * b.rotation().x()
                              + a.rotation().y() * b.rotation().y()
                              + a.rotation().z() * b.rotation().z()
                              + a.rotation().w() * b.rotation().w()
                        )
                        > 0.999999,
                  "Native poses retained within quaternion normalization precision"
               );
            }
         } finally {
            buffer.release();
         }

         h.succeed();
      } finally {
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 30,
      batch = "ivf-inspection"
   )
   public static void appearanceAndAffectedModulesSurvivePacketsWithoutMutation(GameTestHelper h) {
      HumveeEntity v = car(h);

      try {
         FakePlayer player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "IVFAppearance"));
         player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
         player.setMainArm(HumanoidArm.LEFT);
         v.mount(player, 1);
         InspectionNetwork.View snapshot = InspectionService.view(v);
         h.assertTrue(snapshot.crew().size() == 1 && snapshot.crew().get(1).getUUID("UUID").equals(player.getUUID()), "Actual seat/profile captured");
         InspectionNetwork.View view = new InspectionNetwork.View(
            snapshot.state(), snapshot.damage(), snapshot.ammunition(), snapshot.crew(), HumveeDamage.Part.ENGINE.bit()
         );
         InspectionNetwork.Message message = new InspectionNetwork.Message(
            3, view, 0, 0, -1, 42L, List.of(new InspectionNetwork.Impact(new Vec3(0.0, 1.0, 0.0), -1, 1, 1))
         );
         FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

         try {
            InspectionNetwork.encode(message, buffer);
            InspectionNetwork.Message copy = InspectionNetwork.decode(buffer);
            h.assertTrue(
               copy.view().crew().equals(view.crew()) && copy.view().affected() == HumveeDamage.Part.ENGINE.bit() && copy.path().equals(message.path()),
               "Equipment, affected modules and actual crew contact roundtrip"
            );
            copy.view().crew().get(1).putString("Name", "changed");
            h.assertTrue(!copy.view().crew().get(1).getString("Name").equals("changed"), "Appearance snapshots cannot be mutated through accessors");
            h.assertTrue(
               copy.view().crew().get(1).getBoolean("LeftHanded") && copy.view().crew().get(1).getList("Equipment", 10).size() == 6,
               "Hand and all six equipment slots retained"
            );
         } finally {
            buffer.release();
         }

         boolean var19 = false;

         try {
            new InspectionNetwork.View(snapshot.state(), snapshot.damage(), snapshot.ammunition(), Map.of(99, snapshot.crew().get(1)), 0);
         } catch (IllegalArgumentException var16) {
            var19 = true;
         }

         h.assertTrue(var19, "Out-of-range crew seat rejected");
         h.succeed();
      } finally {
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 30,
      batch = "ivf-inspection"
   )
   public static void aRidersHeavyItemNbtStaysOutOfTheHitReplay(GameTestHelper h) {
      HumveeEntity v = car(h);

      try {
         FakePlayer player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "IVFHeavyPack"));
         ItemStack pack = new ItemStack(Items.SHULKER_BOX);
         ListTag contents = new ListTag();

         for (int i = 0; i < 27; i++) {
            ItemStack book = new ItemStack(Items.WRITABLE_BOOK);
            ListTag pages = new ListTag();

            for (int n = 0; n < 20; n++) {
               pages.add(StringTag.valueOf("page " + n + " " + "x".repeat(100)));
            }

            book.getOrCreateTag().put("pages", pages);
            CompoundTag slot = book.save(new CompoundTag());
            slot.putByte("Slot", (byte)i);
            contents.add(slot);
         }

         CompoundTag entity = new CompoundTag();
         entity.put("Items", contents);
         pack.getOrCreateTag().put("BlockEntityTag", entity);
         pack.getOrCreateTag().putInt("Colour", 7);
         ItemStack helmet = new ItemStack(Items.LEATHER_HELMET);
         helmet.getOrCreateTagElement("display").putInt("color", 5597999);
         player.setItemSlot(EquipmentSlot.CHEST, pack);
         player.setItemSlot(EquipmentSlot.HEAD, helmet);
         v.mount(player, 1);
         int heavy = InspectionService.bytes(pack.getTag());
         h.assertTrue(heavy > 50000, "The pack is heavy: " + heavy + " bytes");
         CompoundTag crew = InspectionService.view(v).crew().get(1);
         int sent = InspectionService.bytes(crew);
         Map<String, CompoundTag> items = new HashMap<>();

         for (Tag entry : crew.getList("Equipment", 10)) {
            CompoundTag item = (CompoundTag)entry;
            items.put(item.getString("Slot"), item);
         }

         ItemStack chest = ItemStack.of(items.get("chest"));
         ItemStack head = ItemStack.of(items.get("head"));
         System.out.println("IVF-INSPECTION heavy rider: the pack's NBT " + heavy + " bytes, the rider in the replay " + sent + " bytes");
         h.assertTrue(sent < 4096, "The rider goes in a few kilobytes: " + sent);
         h.assertTrue(
            chest.is(Items.SHULKER_BOX)
               && chest.getTag() != null
               && chest.getTag().getInt("Colour") == 7
               && !chest.getTag().contains("BlockEntityTag"),
            "The pack is drawn, its contents are not sent: " + chest.getTag()
         );
         h.assertTrue(head.is(Items.LEATHER_HELMET) && ItemStack.isSameItemSameTags(head, helmet), "A small tag (the dye) goes whole");
         InspectionNetwork.Message message = new InspectionNetwork.Message(
            3, InspectionService.view(v), 0, 0, -1, 42L, List.of(new InspectionNetwork.Impact(new Vec3(0.0, 1.0, 0.0), -1, 1, 1))
         );
         FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

         try {
            InspectionNetwork.encode(message, buffer);
            h.assertTrue(buffer.readableBytes() < 16384, "The whole replay is small: " + buffer.readableBytes());
         } finally {
            buffer.release();
         }

         h.succeed();
      } finally {
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 30,
      batch = "ivf-inspection"
   )
   public static void hiddenModulesCannotBeRepairedWithoutCompletedInspection(GameTestHelper h) {
      HumveeEntity v = car(h);

      try {
         FakePlayer player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "IVFService"));
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
         v.damagePart(HumveeDamage.Part.ENGINE, 1000.0, h.getLevel().damageSources().generic());
         player.setPos(v.getX(), v.getY(), v.getZ() + 4.0);
         player.setYRot(180.0F);
         player.setXRot(20.0F);
         h.assertTrue(!InspectionService.valid(player, v, 1, HumveeDamage.Part.ENGINE.ordinal()), "No repair grant before inspection");
         h.assertTrue(!InspectionService.valid(player, v, 1, HumveeDamage.Part.ROOF.ordinal()), "Cannot repair intact module");
         h.succeed();
      } finally {
         v.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 145,
      batch = "ivf-inspection-hold"
   )
   public static void continuousInspectionThenRepairConsumesMaterialsExactlyOnce(GameTestHelper h) {
      HumveeEntity v = car(h);
      ServerPlayer p = inspector(h, v);
      v.damagePart(HumveeDamage.Part.ENGINE, 900.0, h.getLevel().damageSources().generic());
      p.getInventory().add(new ItemStack(Items.IRON_INGOT, 3));
      h.assertTrue(VehicleInteraction.target(v, p, false) != null, "Fixture looks at real hull");
      pulse(h, p, v, 0, -1, 0, 52);
      h.runAfterDelay(60L, () -> {
         try {
            aim(p, v, new Vec3(0.0, 1.8, 4.0), new Vec3(0.0, 0.9, 1.25));
            h.assertTrue(InspectionService.valid(p, v, 1, HumveeDamage.Part.ENGINE.ordinal()), "Grant after continuous inspection");
         } catch (Error | RuntimeException var4) {
            v.discard();
            throw var4;
         }
      });
      pulse(h, p, v, 1, HumveeDamage.Part.ENGINE.ordinal(), 64, 124);
      h.runAfterDelay(132L, () -> {
         try {
            h.assertTrue(v.damageState().integrity(HumveeDamage.Part.ENGINE) == 1.0, "Timed server service restored engine");
            int iron = 0;

            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
               if (p.getInventory().getItem(i).is(Items.IRON_INGOT)) {
                  iron += p.getInventory().getItem(i).getCount();
               }
            }

            h.assertTrue(iron == 1, "Two ingots consumed once, got " + iron);
            h.succeed();
         } finally {
            v.discard();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 85,
      batch = "ivf-inspection-cancel"
   )
   public static void turningAwayCancelsInspectionWithoutRevealingHiddenModules(GameTestHelper h) {
      HumveeEntity v = car(h);
      ServerPlayer p = inspector(h, v);
      v.damagePart(HumveeDamage.Part.ENGINE, 900.0, h.getLevel().damageSources().generic());
      pulse(h, p, v, 0, -1, 0, 24);
      h.runAfterDelay(28L, () -> {
         p.setYRot(0.0F);
         InspectionService.intent(p, new InspectionNetwork.Action(v.getId(), v.getUUID(), 0, -1));
      });
      h.runAfterDelay(65L, () -> {
         try {
            aim(p, v, new Vec3(0.0, 1.8, 4.0), new Vec3(0.0, 0.9, 1.25));
            h.assertTrue(!InspectionService.valid(p, v, 1, HumveeDamage.Part.ENGINE.ordinal()), "Cancelled inspection grants no hidden repair access");
            h.assertTrue(v.damageState().absorbed(HumveeDamage.Part.ENGINE) == 900.0, "Cancelled inspection changes no damage");
            h.succeed();
         } finally {
            v.discard();
         }
      });
   }
}
