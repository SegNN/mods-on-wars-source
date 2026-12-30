package com.flpv.weed;

import com.flpv.weed.client.WeedItemRenderer;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class WeedGeoBlockItem extends BlockItem implements WeedModelled {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private final String model;
   private final Set<String> hidden;

   public WeedGeoBlockItem(Block var1, Properties var2, String var3, Set<String> var4) {
      super(var1, var2);
      this.model = var3;
      this.hidden = var4;
   }

   @Override
   public String model() {
      return this.model;
   }

   @Override
   public Set<String> hiddenBones(ItemStack var1) {
      return this.hidden;
   }

   public void registerControllers(ControllerRegistrar var1) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void initializeClient(Consumer<IClientItemExtensions> var1) {
      var1.accept(new IClientItemExtensions() {
         private WeedItemRenderer<WeedGeoBlockItem> renderer;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null) {
               this.renderer = new WeedItemRenderer();
            }

            return this.renderer;
         }
      });
   }
}
