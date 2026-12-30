package com.flpv.item;

import com.flpv.client.gui.screen.WalkieTalkieScreen;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class WalkieTalkieItem extends Item implements GeoItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final int RANGE;
   public static final String NBT_KEY_CANAL = "walkietalkie.canal";
   public static final String NBT_KEY_MUTE = "walkietalkie.mute";
   public static final String NBT_KEY_ACTIVATE = "walkietalkie.activate";

   public WalkieTalkieItem(Properties var1, int var2) {
      super(var1);
      this.RANGE = var2;
   }

   public int getRange() {
      return this.RANGE;
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      if (var1.isClientSide && var4.hasTag()) {
         WalkieTalkieScreen.open(var4);
         return InteractionResultHolder.success(var4);
      } else {
         return super.use(var1, var2, var3);
      }
   }

   public void inventoryTick(ItemStack var1, Level var2, Entity var3, int var4, boolean var5) {
      if (!var2.isClientSide) {
         if (!var1.hasTag()) {
            CompoundTag var6 = var1.getOrCreateTag();
            var6.putBoolean("walkietalkie.activate", false);
            var6.putBoolean("walkietalkie.mute", false);
            var6.putInt("walkietalkie.canal", 1);
         }
      }
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(new IClientItemExtensions() {
         private WalkieTalkieItemRenderer renderer;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null) {
               this.renderer = new WalkieTalkieItemRenderer();
            }

            return this.renderer;
         }
      });
   }
}
