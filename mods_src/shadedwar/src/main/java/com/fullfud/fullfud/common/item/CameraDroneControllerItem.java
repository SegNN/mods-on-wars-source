package com.fullfud.fullfud.common.item;

import com.fullfud.fullfud.client.render.CameraDroneRemoteRenderer;
import com.fullfud.fullfud.client.screen.CameraDroneScreen;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class CameraDroneControllerItem extends Item implements GeoItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private static final String TAG_LINKED = "LinkedCameraDrone";

   public CameraDroneControllerItem(Properties properties) {
      super(properties);
   }

   public static Optional<UUID> getLinked(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && tag.hasUUID("LinkedCameraDrone") ? Optional.of(tag.getUUID("LinkedCameraDrone")) : Optional.empty();
   }

   public static void setLinked(ItemStack stack, UUID droneId) {
      stack.getOrCreateTag().putUUID("LinkedCameraDrone", droneId);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      Optional<UUID> linked = getLinked(stack);
      if (linked.isEmpty()) {
         if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("message.fullfud.camera_drone.not_linked"), true);
         }

         return InteractionResultHolder.fail(stack);
      } else {
         if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CameraDroneScreen.open(linked.get()));
         }

         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
      }
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      getLinked(stack)
         .ifPresentOrElse(
            id -> tooltip.add(
               Component.translatable("tooltip.fullfud.camera_drone_controller.linked", new Object[]{id.toString().substring(0, 8)})
                  .withStyle(ChatFormatting.GRAY)
            ),
            () -> tooltip.add(Component.translatable("tooltip.fullfud.camera_drone_controller.unlinked").withStyle(ChatFormatting.DARK_GRAY))
         );
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void initializeClient(Consumer<IClientItemExtensions> consumer) {
      consumer.accept(new IClientItemExtensions() {
         private CameraDroneRemoteRenderer renderer;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null) {
               this.renderer = new CameraDroneRemoteRenderer();
            }

            return this.renderer;
         }
      });
   }
}
