package com.flpv.item;

import com.flpv.client.render.FLPVBeretRenderer;
import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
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
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class FLPVBeretItem extends ArmorItem implements GeoItem {
   private final String colour;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public FLPVBeretItem(String var1) {
      super(FLPVBeretItem.Material.INSTANCE, Type.HELMET, new Properties().stacksTo(1));
      this.colour = var1;
   }

   public String colour() {
      return this.colour;
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(new IClientItemExtensions() {
         private FLPVBeretRenderer renderer;

         public HumanoidModel<?> getHumanoidArmorModel(LivingEntity var1, ItemStack var2, EquipmentSlot var3, HumanoidModel<?> var4) {
            if (this.renderer == null) {
               this.renderer = new FLPVBeretRenderer();
            }

            this.renderer.prepForRender(var1, var2, var3, var4);
            return this.renderer;
         }
      });
   }

   private static enum Material implements ArmorMaterial {
      INSTANCE;

      public int getDurabilityForType(Type var1) {
         return 0;
      }

      public int getDefenseForType(Type var1) {
         return 0;
      }

      public int getEnchantmentValue() {
         return 0;
      }

      public SoundEvent getEquipSound() {
         return SoundEvents.ARMOR_EQUIP_LEATHER;
      }

      public Ingredient getRepairIngredient() {
         return Ingredient.EMPTY;
      }

      public String getName() {
         return "flpv_beret";
      }

      public float getToughness() {
         return 0.0F;
      }

      public float getKnockbackResistance() {
         return 0.0F;
      }
   }
}
