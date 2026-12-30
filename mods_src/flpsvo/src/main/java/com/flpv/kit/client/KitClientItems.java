package com.flpv.kit.client;

import com.flpv.kit.KitArmorItem;
import com.flpv.kit.KitModelItem;
import com.flpv.kit.KitPartItem;
import com.flpv.kit.KitWearItem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;

public final class KitClientItems {
   private static final Map<Item, KitItemRenderer<?>> ITEM = new HashMap<>();
   private static final Map<Item, KitArmorRenderer<?>> BODY = new HashMap<>();

   private KitClientItems() {
   }

   public static IClientItemExtensions armor(final KitArmorItem var0) {
      return new IClientItemExtensions() {
         private KitArmorRenderer<KitArmorItem> worn;

         public HumanoidModel<?> getHumanoidArmorModel(LivingEntity var1, ItemStack var2, EquipmentSlot var3, HumanoidModel<?> var4) {
            if (this.worn == null) {
               this.worn = new KitArmorRenderer();
            }

            this.worn.prepForRender(var1, var2, var3, var4);
            return this.worn;
         }

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            return KitClientItems.itemRenderer(var0);
         }
      };
   }

   public static IClientItemExtensions part(final KitPartItem var0) {
      return new IClientItemExtensions() {
         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            return KitClientItems.itemRenderer(var0);
         }
      };
   }

   public static IClientItemExtensions wear(final KitWearItem var0) {
      return new IClientItemExtensions() {
         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            return KitClientItems.itemRenderer(var0);
         }
      };
   }

   static KitItemRenderer<?> itemRenderer(Item var0) {
      return var0 instanceof KitModelItem && var0 instanceof GeoItem ? ITEM.computeIfAbsent(var0, var0x -> new KitItemRenderer()) : null;
   }

   static KitArmorRenderer<?> bodyRenderer(Item var0) {
      return var0 instanceof KitModelItem && var0 instanceof GeoItem ? BODY.computeIfAbsent(var0, var0x -> new KitArmorRenderer()) : null;
   }
}
