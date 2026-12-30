package com.fullfud.fullfud.common.item;

import com.fullfud.fullfud.client.render.CameraDroneItemRenderer;
import com.fullfud.fullfud.common.entity.CameraDroneEntity;
import com.fullfud.fullfud.core.FullfudRegistries;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class CameraDroneItem extends Item implements GeoItem {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private static final String TAG_BATTERY = "Battery";

   public CameraDroneItem(Properties properties) {
      super(properties);
   }

   public static float getBattery(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && tag.contains("Battery") ? Mth.clamp(tag.getFloat("Battery"), 0.0F, 1.0F) : 1.0F;
   }

   public static ItemStack withBattery(ItemStack stack, float battery) {
      stack.getOrCreateTag().putFloat("Battery", Mth.clamp(battery, 0.0F, 1.0F));
      return stack;
   }

   public InteractionResult useOn(UseOnContext context) {
      if (context.getLevel() instanceof ServerLevel serverLevel) {
         BlockPos var6 = context.getClickedPos().relative(context.getClickedFace());
         CameraDroneEntity drone = (CameraDroneEntity)((EntityType)FullfudRegistries.CAMERA_DRONE_ENTITY.get()).create(serverLevel);
         if (drone == null) {
            return InteractionResult.FAIL;
         } else {
            float yaw = context.getPlayer() != null ? context.getPlayer().getYRot() : context.getHorizontalDirection().toYRot();
            drone.moveTo(context.getClickLocation().x, var6.getY(), context.getClickLocation().z, yaw, 0.0F);
            drone.setBattery(getBattery(context.getItemInHand()));
            serverLevel.addFreshEntity(drone);
            if (context.getPlayer() != null && !context.getPlayer().getAbilities().instabuild) {
               context.getItemInHand().shrink(1);
            }

            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   public boolean isBarVisible(ItemStack stack) {
      return stack.hasTag() && getBattery(stack) < 1.0F;
   }

   public int getBarWidth(ItemStack stack) {
      return Math.round(getBattery(stack) * 13.0F);
   }

   public int getBarColor(ItemStack stack) {
      return Mth.hsvToRgb(getBattery(stack) / 3.0F, 1.0F, 1.0F);
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("item.fullfud.fpv_battery.charge", new Object[]{Math.round(getBattery(stack) * 100.0F)}).withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable("item.fullfud.camera_drone.hint").withStyle(ChatFormatting.DARK_GRAY));
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void initializeClient(Consumer<IClientItemExtensions> consumer) {
      consumer.accept(new IClientItemExtensions() {
         private CameraDroneItemRenderer renderer;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null) {
               this.renderer = new CameraDroneItemRenderer();
            }

            return this.renderer;
         }
      });
   }
}
