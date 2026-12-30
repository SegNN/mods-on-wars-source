package com.flpv.kit;

import com.flpv.kit.client.KitClientItems;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class KitWearItem extends Item implements GeoItem, KitModelItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final KitPiece piece;
   private final KitSlot slot;

   public KitWearItem(Properties var1, KitPiece var2, KitSlot var3) {
      super(var1);
      this.piece = var2;
      this.slot = var3;
   }

   @Override
   public KitPiece piece() {
      return this.piece;
   }

   public KitSlot slot() {
      return this.slot;
   }

   public ItemStack create(KitCamo var1) {
      ItemStack var2 = new ItemStack(this);
      KitCamo var3 = this.piece.camoOr(var1);
      if (var3 != null) {
         KitData.setCamo(var2, var3);
      }

      return var2;
   }

   public ItemStack getDefaultInstance() {
      return this.create(this.piece.defaultCamo());
   }

   public Component getName(ItemStack var1) {
      return KitModelItem.withCamo(super.getName(var1), this.piece, var1);
   }

   public void appendHoverText(ItemStack var1, Level var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.literal("Слот: " + this.slot.title.toLowerCase(Locale.ROOT) + " (шкафчик снаряжения)").withStyle(ChatFormatting.DARK_GRAY));
      KitDonate.tooltip(this, var3);
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(KitClientItems.wear(this));
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
