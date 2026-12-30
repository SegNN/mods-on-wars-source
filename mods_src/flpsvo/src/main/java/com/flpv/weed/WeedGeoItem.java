package com.flpv.weed;

import com.flpv.weed.client.WeedItemRenderer;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class WeedGeoItem extends Item implements WeedModelled {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final String model;
   private final Function<ItemStack, Set<String>> hidden;

   public WeedGeoItem(Properties var1, String var2, Function<ItemStack, Set<String>> var3) {
      super(var1);
      this.model = var2;
      this.hidden = var3;
   }

   public WeedGeoItem(Properties var1, String var2) {
      this(var1, var2, var0 -> Set.of());
   }

   @Override
   public String model() {
      return this.model;
   }

   @Override
   public Set<String> hiddenBones(ItemStack var1) {
      return this.hidden.apply(var1);
   }

   public static Function<ItemStack, Set<String>> shownWhen(String var0, String var1) {
      return var2 -> var2.hasTag() && var2.getTag().getBoolean(var0) ? Set.of() : Set.of(var1);
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(new IClientItemExtensions() {
         private WeedItemRenderer<WeedGeoItem> renderer;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null) {
               this.renderer = new WeedItemRenderer<>();
            }

            return this.renderer;
         }
      });
   }
}
