package com.raiiiden.warborn.common.item;

import com.raiiiden.warborn.common.init.ModSoundEvents;
import java.util.EnumMap;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.LazyLoadedValue;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

public class Materials {
   public static final Materials.WarbornArmorMaterial WARBORN_ARMOR = new Materials.WarbornArmorMaterial(
      "fracturepoint", 40, (EnumMap<Type, Integer>)Util.make(new EnumMap(Type.class), map -> {
         map.put(Type.BOOTS, 3);
         map.put(Type.LEGGINGS, 6);
         map.put(Type.CHESTPLATE, 8);
         map.put(Type.HELMET, 3);
      }), 15, ModSoundEvents.WARBORN_ARMOR_EQUIP, ModSoundEvents.WARBORN_ARMOR_BREAK, 3.0F, 0.1F, () -> Ingredient.of(new ItemLike[]{Items.NETHERITE_INGOT})
   );
   public static final Materials.WarbornArmorMaterial WARBORN_PLATE = new Materials.WarbornArmorMaterial(
      "warborn_plate", 40, (EnumMap<Type, Integer>)Util.make(new EnumMap(Type.class), map -> {
         map.put(Type.LEGGINGS, 3);
         map.put(Type.CHESTPLATE, 6);
         map.put(Type.HELMET, 3);
         map.put(Type.BOOTS, 3);
      }), 15, ModSoundEvents.WARBORN_ARMOR_EQUIP, ModSoundEvents.WARBORN_ARMOR_BREAK, 3.0F, 0.1F, () -> Ingredient.of(new ItemLike[]{Items.NETHERITE_INGOT})
   );
   public static final Materials.WarbornArmorMaterial WARBORN_SHOULDERPADS = new Materials.WarbornArmorMaterial(
      "warborn_shoulderpads", 40, (EnumMap<Type, Integer>)Util.make(new EnumMap(Type.class), map -> {
         map.put(Type.BOOTS, 0);
         map.put(Type.LEGGINGS, 0);
         map.put(Type.CHESTPLATE, 4);
         map.put(Type.HELMET, 0);
      }), 15, ModSoundEvents.WARBORN_ARMOR_EQUIP, ModSoundEvents.WARBORN_ARMOR_BREAK, 3.0F, 0.1F, () -> Ingredient.of(new ItemLike[]{Items.NETHERITE_INGOT})
   );
   public static final Materials.WarbornArmorMaterial WARBORN_UNIFORM = new Materials.WarbornArmorMaterial(
      "warborn_uniform", 40, (EnumMap<Type, Integer>)Util.make(new EnumMap(Type.class), map -> {
         map.put(Type.BOOTS, 0);
         map.put(Type.LEGGINGS, 0);
         map.put(Type.CHESTPLATE, 1);
         map.put(Type.HELMET, 0);
      }), 15, ModSoundEvents.WARBORN_ARMOR_EQUIP, ModSoundEvents.WARBORN_ARMOR_BREAK, 3.0F, 0.1F, () -> Ingredient.of(new ItemLike[]{Items.NETHERITE_INGOT})
   );

   public static class WarbornArmorMaterial implements ArmorMaterial {
      private static final EnumMap<Type, Integer> HEALTH_FUNCTION_FOR_TYPE = (EnumMap<Type, Integer>)Util.make(new EnumMap(Type.class), map -> {
         map.put(Type.BOOTS, 13);
         map.put(Type.LEGGINGS, 15);
         map.put(Type.CHESTPLATE, 16);
         map.put(Type.HELMET, 11);
      });
      private final String name;
      private final int durabilityMultiplier;
      private final EnumMap<Type, Integer> protectionFunctionForType;
      private final int enchantmentValue;
      private final Supplier<SoundEvent> sound;
      private final Supplier<SoundEvent> breakSound;
      private final float toughness;
      private final float knockbackResistance;
      private final LazyLoadedValue<Ingredient> repairIngredient;

      public WarbornArmorMaterial(
         String name,
         int durabilityMultiplier,
         EnumMap<Type, Integer> protectionFunctionForType,
         int enchantmentValue,
         Supplier<SoundEvent> sound,
         Supplier<SoundEvent> breakSound,
         float toughness,
         float knockbackResistance,
         Supplier<Ingredient> repairIngredient
      ) {
         this.name = name;
         this.durabilityMultiplier = durabilityMultiplier;
         this.protectionFunctionForType = protectionFunctionForType;
         this.enchantmentValue = enchantmentValue;
         this.sound = sound;
         this.breakSound = breakSound;
         this.toughness = toughness;
         this.knockbackResistance = knockbackResistance;
         this.repairIngredient = new LazyLoadedValue(repairIngredient);
      }

      public int getDurabilityForType(Type type) {
         return HEALTH_FUNCTION_FOR_TYPE.get(type) * this.durabilityMultiplier;
      }

      public int getDefenseForType(Type type) {
         return this.protectionFunctionForType.get(type);
      }

      public int getEnchantmentValue() {
         return this.enchantmentValue;
      }

      public SoundEvent getEquipSound() {
         return this.sound.get();
      }

      public SoundEvent getBreakSound() {
         return this.breakSound.get();
      }

      public Ingredient getRepairIngredient() {
         return (Ingredient)this.repairIngredient.get();
      }

      public String getName() {
         return "fracturepoint:" + this.name;
      }

      public float getToughness() {
         return this.toughness;
      }

      public float getKnockbackResistance() {
         return this.knockbackResistance;
      }
   }
}
