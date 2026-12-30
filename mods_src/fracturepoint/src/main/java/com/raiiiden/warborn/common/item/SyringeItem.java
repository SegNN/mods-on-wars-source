package com.raiiiden.warborn.common.item;

import com.raiiiden.warborn.client.renderer.item.WarbornPlateRenderer;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SyringeItem extends Item implements GeoItem {
   public static final RawAnimation USE_ANIMATION = RawAnimation.begin().thenPlay("animation.use");
   public static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("animation.idle");
   private static final String CONTROLLER = "controller";
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public SyringeItem(Properties props) {
      super(props.stacksTo(1));
      SingletonGeoAnimatable.registerSyncedAnimatable(this);
   }

   @NotNull
   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.isInWater()) {
         player.displayClientMessage(Component.translatable("message.fracturepoint.syringe_fail").withStyle(ChatFormatting.RED), true);
         return InteractionResultHolder.fail(stack);
      } else {
         if (!level.isClientSide) {
            player.heal(8.0F);
            stack.shrink(1);
            if (level instanceof ServerLevel serverLevel) {
               this.triggerAnim(player, GeoItem.getOrAssignId(stack, serverLevel), "controller", "use");
            }
         }

         return InteractionResultHolder.success(stack);
      }
   }

   public void initializeClient(Consumer<IClientItemExtensions> cons) {
      cons.accept(new IClientItemExtensions() {
         private WarbornPlateRenderer renderer;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null) {
               this.renderer = new WarbornPlateRenderer();
            }

            return this.renderer;
         }
      });
   }

   public void registerControllers(ControllerRegistrar reg) {
      reg.add(new AnimationController[]{new AnimationController(this, "controller", 0, state -> {
         ItemDisplayContext context = (ItemDisplayContext)state.getData(DataTickets.ITEM_RENDER_PERSPECTIVE);
         if (context == ItemDisplayContext.GUI || context == ItemDisplayContext.GROUND || context == ItemDisplayContext.FIXED) {
            return PlayState.STOP;
         } else if (state.isCurrentAnimation(USE_ANIMATION)) {
            return PlayState.CONTINUE;
         } else {
            state.setAnimation(IDLE_ANIMATION);
            return PlayState.CONTINUE;
         }
      }).triggerableAnim("use", USE_ANIMATION)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public boolean isPerspectiveAware() {
      return true;
   }
}
