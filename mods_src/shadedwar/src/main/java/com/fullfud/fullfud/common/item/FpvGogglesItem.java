package com.fullfud.fullfud.common.item;

import com.fullfud.fullfud.client.render.FpvGogglesRenderer;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class FpvGogglesItem extends ArmorItem implements GeoItem {
   public static final String LINK_TAG = "LinkedFpvDrone";
   private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.fpv_goggles.idle");
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public FpvGogglesItem(Properties properties) {
      super(FpvGogglesItem.GogglesMaterial.INSTANCE, Type.HELMET, properties);
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(new AnimationController[]{new AnimationController(this, "fpv_goggles", 0, state -> state.setAndContinue(IDLE))});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void initializeClient(Consumer<IClientItemExtensions> consumer) {
      consumer.accept(new IClientItemExtensions() {
         private FpvGogglesRenderer renderer;

         public HumanoidModel<?> getHumanoidArmorModel(LivingEntity living, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            if (this.renderer == null) {
               this.renderer = new FpvGogglesRenderer();
            }

            this.renderer.prepForRender(living, stack, slot, original);
            return this.renderer;
         }
      });
   }

   public static void setLinked(ItemStack stack, UUID id) {
      stack.getOrCreateTag().putUUID("LinkedFpvDrone", id);
   }

   public static Optional<UUID> getLinked(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && tag.hasUUID("LinkedFpvDrone") ? Optional.of(tag.getUUID("LinkedFpvDrone")) : Optional.empty();
   }

   private static enum GogglesMaterial implements ArmorMaterial {
      INSTANCE;

      public int getDurabilityForType(Type type) {
         return 150;
      }

      public int getDefenseForType(Type type) {
         return type == Type.HELMET ? 1 : 0;
      }

      public int getEnchantmentValue() {
         return 8;
      }

      public SoundEvent getEquipSound() {
         return SoundEvents.ARMOR_EQUIP_LEATHER;
      }

      public Ingredient getRepairIngredient() {
         return Ingredient.EMPTY;
      }

      public String getName() {
         return "fullfud:fpv_goggles";
      }

      public float getToughness() {
         return 0.0F;
      }

      public float getKnockbackResistance() {
         return 0.0F;
      }
   }
}
