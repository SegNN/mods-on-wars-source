package ivf.forge.test;

import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.PaintNetwork;
import ivf.forge.vehicle.VehicleCustomization;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.humvee.HumveeLivery;
import ivf.humvee.VehiclePaints;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class PaintGunGameTests {
   private static final String BATCH = "ivf-paint-gun";

   private PaintGunGameTests() {
   }

   private static double[] air(GameTestHelper h, int dx) {
      BlockPos base = h.absolutePos(BlockPos.ZERO);
      int y = base.getY() + 5;

      for (int x = -8; x <= 24; x += 4) {
         for (int z = -8; z <= 24; z += 4) {
            y = Math.max(y, h.getLevel().getHeight(Types.MOTION_BLOCKING, base.getX() + x, base.getZ() + z) + 6);
         }
      }

      return new double[]{base.getX() + 0.5 + dx, y + 40, base.getZ() + 8.5};
   }

   private static Bmp2Entity bmp2(GameTestHelper h, int dx) {
      double[] p = air(h, dx);
      Bmp2Entity e = Bmp2Entity.spawn(h.getLevel(), p[0], p[1], p[2], 0.0F);
      h.assertTrue(e != null, "A BMP-2 spawns in clear air");
      return e;
   }

   private static Player painter(GameTestHelper h, Entity near, boolean creative) {
      Player player = h.makeMockPlayer();
      player.getAbilities().instabuild = creative;
      player.setPos(near.getX() + 4.0, near.getY(), near.getZ());
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.PAINT_GUN.get()));
      return player;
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
      batch = "ivf-paint-gun"
   )
   public static void thePaintGunIsAnItemWithTheIvRecipeAndTheBmp2HasItsSevenPaints(GameTestHelper h) {
      ItemStack stack = new ItemStack((ItemLike)VehicleRegistry.PAINT_GUN.get());
      h.assertTrue(
         VehicleCustomization.itemKey(stack).equals("ivf:paint_gun") && VehicleCustomization.isPaintGun(stack) && stack.getMaxStackSize() == 1,
         "ivf:paint_gun is a paint gun: " + VehicleCustomization.itemKey(stack)
      );
      Optional<? extends Recipe<?>> recipe = h.getLevel().getRecipeManager().byKey(new ResourceLocation("ivf", "paint_gun"));
      h.assertTrue(
         recipe.isPresent() && recipe.get().getResultItem(h.getLevel().registryAccess()).is((Item)VehicleRegistry.PAINT_GUN.get()), "The IV recipe makes it"
      );
      List<Ingredient> ingredients = recipe.get().getIngredients().stream().filter(i -> !i.isEmpty()).toList();
      h.assertTrue(
         ingredients.size() == 4
            && ingredients.get(0).test(new ItemStack(Items.BUCKET))
            && ingredients.get(1).test(new ItemStack(Items.DISPENSER))
            && ingredients.get(2).test(new ItemStack(Items.IRON_INGOT))
            && ingredients.get(3).test(new ItemStack(Items.STICK)),
         "Bucket, dispenser, iron ingot, stick: " + ingredients.size()
      );
      List<VehiclePaints.Paint> paints = VehiclePaints.of("bmp2");
      h.assertTrue(
         paints.size() == 7 && paints.stream().map(VehiclePaints.Paint::texture).distinct().count() == 7L,
         "Seven BMP-2 paints (round 217: our own model), seven atlases"
      );

      for (VehiclePaints.Paint paint : paints) {
         h.assertTrue(paint.texture().startsWith("ivf:textures/bb/bmp2/bmp2_") && !paint.dyes().isEmpty(), "A BMP-2 atlas with its dyes: " + paint);
      }

      h.assertTrue(paints.get(0).texture().equals("ivf:textures/bb/bmp2/bmp2_green.png"), "The factory paint is the green one");
      h.succeed();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-paint-gun"
   )
   public static void theGunOpensTheScreenOnTheBmp2AndTheChoicePaintsItForItsDyes(GameTestHelper h) {
      Bmp2Entity bmp = bmp2(h, 0);
      ArrayList<Entity> opened = new ArrayList<>();
      BiConsumer<Player, Entity> opener = PaintNetwork.opener;
      PaintNetwork.opener = (who, vehicle) -> opened.add(vehicle);

      try {
         Player player = painter(h, bmp, false);
         h.assertTrue(bmp.livery() == HumveeLivery.GREEN, "A new BMP-2 is green");
         h.assertTrue(
            bmp.interact(player, InteractionHand.MAIN_HAND).consumesAction() && opened.equals(List.of(bmp)) && bmp.livery() == HumveeLivery.GREEN,
            "A right click with the gun opens the paint screen and paints nothing yet"
         );
         h.assertTrue(
            VehicleCustomization.repaint(player, bmp, "sand_camo") == VehicleCustomization.Repaint.NO_DYES && bmp.livery() == HumveeLivery.GREEN,
            "No dyes, no paint"
         );
         player.getInventory().add(new ItemStack(Items.YELLOW_DYE, 6));
         player.getInventory().add(new ItemStack(Items.GREEN_DYE, 2));
         h.assertTrue(
            VehicleCustomization.repaint(player, bmp, "sand_camo") == VehicleCustomization.Repaint.NO_DYES
               && count(player, Items.YELLOW_DYE) == 6
               && count(player, Items.GREEN_DYE) == 2,
            "One green dye short: nothing is taken"
         );
         player.getInventory().add(new ItemStack(Items.GREEN_DYE, 2));
         h.assertTrue(
            VehicleCustomization.repaint(player, bmp, "sand_camo") == VehicleCustomization.Repaint.PAINTED && bmp.livery() == HumveeLivery.SAND_CAMO,
            "Painted: " + bmp.livery()
         );
         h.assertTrue(count(player, Items.YELLOW_DYE) == 0 && count(player, Items.GREEN_DYE) == 1, "The dyes are used up, the spare one stays");
         h.assertTrue(VehicleCustomization.repaint(player, bmp, "sand_camo") == VehicleCustomization.Repaint.SAME, "The paint it wears is not paid twice");
         h.assertTrue(
            VehicleCustomization.repaint(player, bmp, "chernarus") == VehicleCustomization.Repaint.UNKNOWN_PAINT
               && VehicleCustomization.repaint(player, bmp, "nonsense") == VehicleCustomization.Repaint.UNKNOWN_PAINT,
            "Only the BMP-2's own paints"
         );
         player.getAbilities().instabuild = true;
         player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
         h.assertTrue(VehicleCustomization.repaint(player, bmp, "sand") == VehicleCustomization.Repaint.NO_GUN, "The gun must still be in hand");
         player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack((ItemLike)VehicleRegistry.PAINT_GUN.get()));
         player.setPos(bmp.getX() + 30.0, bmp.getY(), bmp.getZ());
         h.assertTrue(
            VehicleCustomization.repaint(player, bmp, "sand") == VehicleCustomization.Repaint.FAR && bmp.livery() == HumveeLivery.SAND_CAMO, "Not from 30 m"
         );
         player.setPos(bmp.getX() + 4.0, bmp.getY(), bmp.getZ());

         for (VehiclePaints.Paint paint : bmp.paints()) {
            if (paint.slot() != bmp.livery()) {
               h.assertTrue(
                  VehicleCustomization.repaint(player, bmp, paint.id()) == VehicleCustomization.Repaint.PAINTED && bmp.livery() == paint.slot(),
                  "Creative paints " + paint.id()
               );
               List<DataValue<?>> dirty = bmp.getEntityData().packDirty();
               h.assertTrue(
                  dirty != null && dirty.stream().anyMatch(v -> Integer.valueOf(paint.slot().ordinal()).equals(v.value())),
                  "The new paint goes to the clients: " + paint.id()
               );
            }
         }

         h.succeed();
      } finally {
         PaintNetwork.opener = opener;
         bmp.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "ivf-paint-gun"
   )
   public static void aPaintedBmp2KeepsItsPaintThroughSaveLoadAndPacking(GameTestHelper h) {
      Bmp2Entity bmp = bmp2(h, 0);
      Bmp2Entity restored = null;
      Bmp2Entity unpacked = null;

      try {
         bmp.setPaint(HumveeLivery.SAND_CAMO);
         CompoundTag saved = bmp.saveWithoutId(new CompoundTag());
         h.assertTrue(saved.getString("Paint").equals("sand_camo"), "The entity tag keeps the paint id: " + saved.getString("Paint"));
         saved.putUUID("UUID", UUID.randomUUID());
         restored = new Bmp2Entity((EntityType<? extends Bmp2Entity>)VehicleRegistry.BMP2.get(), h.getLevel());
         restored.load(saved);
         h.assertTrue(restored.livery() == HumveeLivery.SAND_CAMO, "Loaded with its paint: " + restored.livery());
         ItemStack item = new ItemStack((ItemLike)VehicleRegistry.BMP2_ITEM.get());
         item.getOrCreateTag().merge(bmp.storedState());
         h.assertTrue(item.getTag().getString("IvfPaint").equals("sand_camo"), "The packed item carries the paint");
         double[] p = air(h, 12);
         unpacked = Bmp2Entity.spawn(h.getLevel(), p[0], p[1], p[2], 0.0F);
         h.assertTrue(unpacked != null, "Room for the second BMP-2");
         unpacked.restoreStored(item.getTag());
         h.assertTrue(unpacked.livery() == HumveeLivery.SAND_CAMO, "The item puts it back painted");
         CompoundTag old = bmp.saveWithoutId(new CompoundTag());
         old.remove("Paint");
         old.putUUID("UUID", UUID.randomUUID());
         Bmp2Entity legacy = new Bmp2Entity((EntityType<? extends Bmp2Entity>)VehicleRegistry.BMP2.get(), h.getLevel());
         legacy.load(old);
         old.putString("Paint", "vsy");
         Bmp2Entity foreign = new Bmp2Entity((EntityType<? extends Bmp2Entity>)VehicleRegistry.BMP2.get(), h.getLevel());
         foreign.load(old);
         h.assertTrue(
            legacy.livery() == HumveeLivery.GREEN && foreign.livery() == HumveeLivery.GREEN, "An old save is green, a paint the BMP-2 has not is green"
         );
         h.succeed();
      } finally {
         bmp.discard();
         if (unpacked != null) {
            unpacked.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 120,
      batch = "ivf-paint-gun"
   )
   public static void everyWheeledFamilyIsPaintedByTheGunAndKeepsThePaintThroughSaveAndLoad(GameTestHelper h) {
      ArrayList<Entity> opened = new ArrayList<>();
      BiConsumer<Player, Entity> opener = PaintNetwork.opener;
      PaintNetwork.opener = (who, vehiclex) -> opened.add(vehiclex);
      ArrayList<Entity> spawned = new ArrayList<>();

      try {
         int dx = 0;

         for (String model : List.of("humvee:m1167", "humvee:m1114_m2", "tigr:gaz_tiger_m", "maxxpro:maxxpro", "pitbike:pitbike", "m939:m939")) {
            double[] p = air(h, dx);
            dx += 14;
            HumveeEntity vehicle = (HumveeEntity)IvfFleetApi.spawn(h.getLevel(), model, null, null, p[0], p[1], p[2], 0.0F, null);
            h.assertTrue(vehicle != null, model + " spawns");
            spawned.add(vehicle);
            Player player = painter(h, vehicle, false);
            opened.clear();
            vehicle.interact(player, InteractionHand.MAIN_HAND);
            if (vehicle.paints().size() < 2) {
               h.assertTrue(opened.isEmpty(), model + " comes in one paint: no screen");
            } else {
               h.assertTrue(opened.equals(List.of(vehicle)), model + ": the gun opens the screen");
               VehiclePaints.Paint second = vehicle.paints().get(1);

               for (VehiclePaints.Dye dye : second.dyes()) {
                  player.getInventory().add(VehicleCustomization.dyeIcon(dye));
               }

               h.assertTrue(
                  VehicleCustomization.repaint(player, vehicle, second.id()) == VehicleCustomization.Repaint.PAINTED
                     && vehicle.livery() == second.slot()
                     && !VehicleCustomization.hasDyes(player.getInventory(), second.dyes()),
                  model + ": painted " + second.id() + " for its dyes"
               );
               player.getAbilities().instabuild = true;

               for (VehiclePaints.Paint paint : vehicle.paints()) {
                  if (paint.slot() != vehicle.livery()) {
                     h.assertTrue(
                        VehicleCustomization.repaint(player, vehicle, paint.id()) == VehicleCustomization.Repaint.PAINTED && vehicle.livery() == paint.slot(),
                        model + " creative " + paint.id()
                     );
                  }

                  CompoundTag saved = vehicle.saveWithoutId(new CompoundTag());
                  saved.putUUID("UUID", UUID.randomUUID());
                  HumveeEntity restored = new HumveeEntity((EntityType<? extends HumveeEntity>)VehicleRegistry.HUMVEE.get(), h.getLevel());
                  restored.load(saved);
                  h.assertTrue(restored.livery() == paint.slot(), model + ": " + paint.id() + " survives save and load");
                  h.assertTrue(
                     vehicle.variant().texture(restored.livery()).equals(paint.texture()), model + ": " + paint.id() + " is drawn with " + paint.texture()
                  );
               }
            }
         }

         h.succeed();
      } finally {
         PaintNetwork.opener = opener;
         spawned.forEach(Entity::discard);
      }
   }
}
