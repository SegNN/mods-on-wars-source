package com.fullfud.fullfud.common.item;

import com.fullfud.fullfud.client.render.FpvControllerRenderer;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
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

public class FpvControllerItem extends Item implements GeoItem {
   private static final String LINK_TAG = "LinkedFpvDrone";
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public FpvControllerItem(Properties properties) {
      super(properties);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player instanceof ServerPlayer serverPlayer) {
         if (player.isShiftKeyDown()) {
            clearLink(stack);
            player.displayClientMessage(Component.translatable("message.fullfud.fpv.link_cleared"), true);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
         } else {
            Optional<UUID> linked = getLinked(stack);
            if (linked.isEmpty()) {
               player.displayClientMessage(Component.translatable("message.fullfud.fpv.no_link"), true);
               return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            } else {
               ServerLevel serverLevel = serverPlayer.serverLevel();
               if (serverLevel.getEntity(linked.get()) instanceof FpvDroneEntity drone && !drone.isRemoved()) {
                  drone.beginControl(serverPlayer);
                  return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
               } else {
                  clearLink(stack);
                  player.displayClientMessage(Component.translatable("message.fullfud.fpv.drone_missing"), true);
                  return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
               }
            }
         }
      } else {
         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
      }
   }

   public void link(ItemStack stack, FpvDroneEntity drone, Player player) {
      setLinked(stack, drone.getUUID());
      if (player instanceof ServerPlayer serverPlayer) {
         drone.setOwner(serverPlayer);
      }

      player.displayClientMessage(Component.translatable("message.fullfud.fpv.linked"), true);
   }

   public static Optional<UUID> getLinked(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && tag.hasUUID("LinkedFpvDrone") ? Optional.of(tag.getUUID("LinkedFpvDrone")) : Optional.empty();
   }

   public static void setLinked(ItemStack stack, UUID id) {
      stack.getOrCreateTag().putUUID("LinkedFpvDrone", id);
   }

   public static void clearLink(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      if (tag != null) {
         tag.remove("LinkedFpvDrone");
      }
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void initializeClient(Consumer<IClientItemExtensions> consumer) {
      consumer.accept(new IClientItemExtensions() {
         private FpvControllerRenderer renderer;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null) {
               this.renderer = new FpvControllerRenderer();
            }

            return this.renderer;
         }
      });
   }
}
