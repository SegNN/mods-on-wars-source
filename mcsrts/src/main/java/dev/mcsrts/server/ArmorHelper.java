package dev.mcsrts.server;

import dev.mcsrts.ArmorLevel;
import dev.mcsrts.McsRts;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

final class ArmorHelper {
    private static final String ARMOR_PLATE = "mcsp:armor_plate";
    private static final String SIDE_PLATE = "mcsp:side_plate";

    private ArmorHelper() {
    }

    static void equip(Mob mob, ArmorLevel level) {
        if (level == ArmorLevel.NONE) {
            return;
        }
        equipItem(mob, EquipmentSlot.HEAD, "helmet");
        ItemStack vest = makeItem("plate_carrier");
        if (!vest.isEmpty()) {
            CompoundTag plates = new CompoundTag();
            plates.putString("front", ARMOR_PLATE);
            plates.putString("back", ARMOR_PLATE);
            if (level == ArmorLevel.FULL) {
                plates.putString("left", SIDE_PLATE);
                plates.putString("right", SIDE_PLATE);
            }
            vest.getOrCreateTag().put("FittedParts", plates);
            setSlot(mob, EquipmentSlot.CHEST, vest);
        }
    }

    private static void equipItem(Mob mob, EquipmentSlot slot, String itemName) {
        ItemStack stack = makeItem(itemName);
        if (!stack.isEmpty()) {
            setSlot(mob, slot, stack);
        }
    }

    private static void setSlot(Mob mob, EquipmentSlot slot, ItemStack stack) {
        mob.setItemSlot(slot, stack);
        mob.setDropChance(slot, 0.0F);
    }

    private static ItemStack makeItem(String name) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("mcsp", name));
        if (item != null && item != Items.AIR) {
            return new ItemStack(item);
        }
        McsRts.LOGGER.warn("MCSP has no item {}; soldiers go without it", name);
        return ItemStack.EMPTY;
    }
}
