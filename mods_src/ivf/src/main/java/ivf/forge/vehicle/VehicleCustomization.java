package ivf.forge.vehicle;

import ivf.humvee.HumveeLivery;
import ivf.humvee.VehicleKit;
import ivf.humvee.VehiclePaints;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

public final class VehicleCustomization {
   public static final String PAINT_GUN_ID = "mts:mts.paintgun";
   public static final String IVF_PAINT_GUN_ID = "ivf:paint_gun";
   public static final double PAINT_REACH = 12.0;
   public static final Set<String> PAINT_GUN_IDS = ConcurrentHashMap.newKeySet();
   public static final Map<String, VehicleKit> KIT_ITEM_IDS = new ConcurrentHashMap<>();
   public static final String PAINT_TAG = "IvfPaint";
   public static final String KITS_TAG = "IvfKits";

   private VehicleCustomization() {
   }

   public static String itemKey(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
         return key == null ? "" : key.toString();
      } else {
         return "";
      }
   }

   public static boolean isPaintGun(ItemStack stack) {
      return PAINT_GUN_IDS.contains(itemKey(stack));
   }

   public static Optional<VehicleKit> kitOf(ItemStack stack) {
      return Optional.ofNullable(KIT_ITEM_IDS.get(itemKey(stack)));
   }

   public static void paintGun(Entity vehicle, Player player) {
      if (vehicle instanceof Paintable paintable) {
         if (paintable.paints().size() < 2) {
            player.displayClientMessage(Component.translatable("message.ivf.paint_only", new Object[]{Component.translatable("paint.ivf." + paintable.livery().id())}), true);
         } else {
            PaintNetwork.opener.accept(player, vehicle);
         }
      }
   }

   public static VehicleCustomization.Repaint repaint(Player player, Entity entity, String paintId) {
      VehicleCustomization.Repaint result = repaintQuietly(player, entity, paintId);
      switch (result) {
         case PAINTED:
            player.displayClientMessage(
               Component.translatable("message.ivf.painted", new Object[]{entity.getDisplayName(), Component.translatable("paint.ivf." + ((Paintable)entity).livery().id())}),
               true
            );
            break;
         case NO_DYES:
            player.displayClientMessage(
               Component.translatable(
                  "message.ivf.paint_no_dyes", new Object[]{dyeList(VehiclePaints.paint(((Paintable)entity).paintFamily(), paintId).orElseThrow().dyes())}
               ),
               true
            );
            break;
         case FAR:
            player.displayClientMessage(Component.translatable("message.ivf.paint_far"), true);
            break;
         case NO_GUN:
            player.displayClientMessage(Component.translatable("message.ivf.paint_no_gun"), true);
      }

      return result;
   }

   private static VehicleCustomization.Repaint repaintQuietly(Player player, Entity entity, String paintId) {
      if (!(entity instanceof Paintable vehicle && !entity.isRemoved() && entity.level() == player.level() && !player.level().isClientSide)) {
         return VehicleCustomization.Repaint.NOT_A_VEHICLE;
      } else if (!player.isAlive() || player.distanceToSqr(entity) > 144.0) {
         return VehicleCustomization.Repaint.FAR;
      } else if (!isPaintGun(player.getMainHandItem()) && !isPaintGun(player.getOffhandItem())) {
         return VehicleCustomization.Repaint.NO_GUN;
      } else {
         VehiclePaints.Paint paint = VehiclePaints.paint(vehicle.paintFamily(), paintId).orElse(null);
         if (paint == null) {
            return VehicleCustomization.Repaint.UNKNOWN_PAINT;
         } else if (paint.slot() == vehicle.livery()) {
            return VehicleCustomization.Repaint.SAME;
         } else {
            if (!player.getAbilities().instabuild) {
               if (!hasDyes(player.getInventory(), paint.dyes())) {
                  return VehicleCustomization.Repaint.NO_DYES;
               }

               takeDyes(player.getInventory(), paint.dyes());
            }

            vehicle.setPaint(paint.slot());
            return VehicleCustomization.Repaint.PAINTED;
         }
      }
   }

   public static TagKey<Item> dyeTag(String colour) {
      return ItemTags.create(new ResourceLocation("forge", "dyes/" + colour));
   }

   public static ItemStack dyeIcon(VehiclePaints.Dye dye) {
      DyeColor colour = DyeColor.byName(dye.colour(), null);
      return colour == null ? ItemStack.EMPTY : new ItemStack(DyeItem.byColor(colour), dye.count());
   }

   public static int dyesHeld(Inventory inventory, String colour) {
      TagKey<Item> tag = dyeTag(colour);
      int count = 0;

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         ItemStack stack = inventory.getItem(i);
         if (stack.is(tag)) {
            count += stack.getCount();
         }
      }

      return count;
   }

   public static boolean hasDyes(Inventory inventory, List<VehiclePaints.Dye> dyes) {
      return dyes.stream().allMatch(d -> dyesHeld(inventory, d.colour()) >= d.count());
   }

   private static void takeDyes(Inventory inventory, List<VehiclePaints.Dye> dyes) {
      for (VehiclePaints.Dye dye : dyes) {
         TagKey<Item> tag = dyeTag(dye.colour());
         int left = dye.count();

         for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(tag)) {
               int take = Math.min(left, stack.getCount());
               stack.shrink(take);
               left -= take;
            }
         }
      }

      inventory.setChanged();
   }

   public static Component dyeList(List<VehiclePaints.Dye> dyes) {
      MutableComponent text = Component.empty();

      for (int i = 0; i < dyes.size(); i++) {
         VehiclePaints.Dye dye = dyes.get(i);
         ItemStack icon = dyeIcon(dye);
         if (i > 0) {
            text.append(", ");
         }

         text.append(dye.count() + " × ").append(icon.isEmpty() ? Component.literal(dye.colour()) : Component.translatable(icon.getDescriptionId()));
      }

      return text;
   }

   public static void applyKit(Kitted vehicle, Player player, ItemStack stack, VehicleKit kit) {
      if (!vehicle.fittingKits().contains(kit)) {
         player.displayClientMessage(Component.translatable("message.ivf.kit_no_fit", new Object[]{Component.translatable("kit.ivf." + kit.id())}), true);
      } else if (vehicle.kits().contains(kit)) {
         player.displayClientMessage(Component.translatable("message.ivf.kit_exists", new Object[]{Component.translatable("kit.ivf." + kit.id())}), true);
      } else {
         Optional<VehicleKit> taken = kit.slotTakenBy(vehicle.kits());
         if (taken.isPresent()) {
            player.displayClientMessage(
               Component.translatable(
                  "message.ivf.kit_slot_taken", new Object[]{Component.translatable("kit.ivf." + kit.id()), Component.translatable("kit.ivf." + taken.get().id())}
               ),
               true
            );
         } else {
            Optional<VehicleKit> clash = kit.clashWith(vehicle.kitKey(), vehicle.kits());
            if (clash.isPresent()) {
               player.displayClientMessage(
                  Component.translatable(
                     "message.ivf.kit_clash", new Object[]{Component.translatable("kit.ivf." + kit.id()), Component.translatable("kit.ivf." + clash.get().id())}
                  ),
                  true
               );
            } else {
               ArrayList<VehicleKit> kits = new ArrayList<>(vehicle.kits());
               kits.add(kit);
               vehicle.setKits(kits);
               if (!player.getAbilities().instabuild) {
                  stack.shrink(1);
               }

               player.displayClientMessage(Component.translatable("message.ivf.kit_added", new Object[]{Component.translatable("kit.ivf." + kit.id())}), true);
            }
         }
      }
   }

   public static boolean removeLastKit(Kitted vehicle, Player player) {
      ArrayList<VehicleKit> kits = new ArrayList<>(vehicle.kits());
      if (kits.isEmpty()) {
         player.displayClientMessage(Component.translatable("message.ivf.kit_none"), true);
         return false;
      } else {
         VehicleKit kit = kits.remove(kits.size() - 1);
         vehicle.setKits(kits);
         if (vehicle instanceof Entity e) {
            KitGuard.fresh(e, kit);
         }

         ItemStack back = partItem(kit);
         if (!back.isEmpty() && !player.getAbilities().instabuild && !player.getInventory().add(back)) {
            player.drop(back, false);
         }

         player.displayClientMessage(Component.translatable("message.ivf.kit_removed", new Object[]{Component.translatable("kit.ivf." + kit.id())}), true);
         return true;
      }
   }

   public static ItemStack partItem(VehicleKit kit) {
      for (String id : kit.itemIds()) {
         ResourceLocation key = ResourceLocation.tryParse(id);
         if (key != null && ForgeRegistries.ITEMS.containsKey(key)) {
            Item item = (Item)ForgeRegistries.ITEMS.getValue(key);
            if (item != null && item != Items.AIR) {
               return new ItemStack(item);
            }
         }
      }

      return ItemStack.EMPTY;
   }

   public static void write(CompoundTag tag, HumveeLivery paint, Collection<VehicleKit> kits) {
      tag.putString("IvfPaint", paint.id());
      ListTag list = new ListTag();

      for (VehicleKit kit : kits) {
         list.add(StringTag.valueOf(kit.id()));
      }

      tag.put("IvfKits", list);
   }

   public static HumveeLivery paintOf(String family, CompoundTag tag) {
      return tag != null && tag.contains("IvfPaint", 8)
         ? VehiclePaints.paint(family, tag.getString("IvfPaint")).map(VehiclePaints.Paint::slot).orElse(VehiclePaints.of(family).get(0).slot())
         : VehiclePaints.of(family).get(0).slot();
   }

   public static List<VehicleKit> kitsOf(String family, CompoundTag tag) {
      ArrayList<VehicleKit> result = new ArrayList<>();
      if (tag == null) {
         return result;
      } else {
         ListTag list = tag.getList("IvfKits", 8);
         List<VehicleKit> fitting = VehicleKit.forFamily(family);

         for (int i = 0; i < list.size() && i < 32; i++) {
            VehicleKit.parse(list.getString(i))
               .filter(fitting::contains)
               .filter(k -> !result.contains(k) && k.slotTakenBy(result).isEmpty() && k.clashWith(family, result).isEmpty())
               .ifPresent(result::add);
         }

         return result;
      }
   }

   public static void writeKits(CompoundTag tag, Collection<VehicleKit> kits) {
      ListTag list = new ListTag();

      for (VehicleKit kit : kits) {
         list.add(StringTag.valueOf(kit.id()));
      }

      tag.put("IvfKits", list);
   }

   static {
      PAINT_GUN_IDS.add("mts:mts.paintgun");
      PAINT_GUN_IDS.add("ivf:paint_gun");

      for (VehicleKit kit : VehicleKit.values()) {
         for (String id : kit.itemIds()) {
            KIT_ITEM_IDS.put(id, kit);
         }
      }
   }

   public static enum Repaint {
      PAINTED,
      SAME,
      UNKNOWN_PAINT,
      NO_DYES,
      NO_GUN,
      FAR,
      NOT_A_VEHICLE;
   }
}
