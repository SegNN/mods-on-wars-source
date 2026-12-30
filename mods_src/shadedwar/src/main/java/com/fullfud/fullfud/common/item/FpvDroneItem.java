package com.fullfud.fullfud.common.item;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.drone.DronePreset;
import com.fullfud.fullfud.common.entity.drone.FpvDroneConfig;
import com.fullfud.fullfud.core.FullfudRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class FpvDroneItem extends Item {
   private final DronePreset preset;
   private final double signalRangeScale;
   private final double signalPenetrationScale;

   public FpvDroneItem(Properties properties) {
      this(properties, DronePreset.STANDARD_STRIKE, 1.0, 1.0);
   }

   public FpvDroneItem(Properties properties, DronePreset preset, double signalRangeScale, double signalPenetrationScale) {
      super(properties);
      this.preset = preset;
      this.signalRangeScale = signalRangeScale;
      this.signalPenetrationScale = signalPenetrationScale;
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      if (!hasBattery(stack)) {
         tooltip.add(Component.translatable("item.fullfud.fpv_drone.no_battery").withStyle(ChatFormatting.RED));
      } else {
         CompoundTag tag = stack.getTag();
         int ticks = tag != null && tag.contains("Battery") ? tag.getInt("Battery") : 12000;
         tooltip.add(Component.translatable("item.fullfud.fpv_battery.charge", new Object[]{Math.round(100.0F * ticks / 12000.0F)}).withStyle(ChatFormatting.GRAY));
      }

      CompoundTag tag = stack.getTag();
      if (tag != null && tag.getBoolean("Thermal")) {
         tooltip.add(Component.translatable("item.fullfud.fpv_drone.thermal").withStyle(ChatFormatting.GOLD));
      }

      if (this.preset == DronePreset.RPG26_10INCH) {
         boolean spent = tag != null && tag.getBoolean("RpgSpent");
         tooltip.add(
            Component.translatable(spent ? "item.fullfud.fpv_drone.rpg_spent" : "item.fullfud.fpv_drone.rpg_loaded")
               .withStyle(spent ? ChatFormatting.DARK_GRAY : ChatFormatting.GREEN)
         );
      }
   }

   public static boolean hasBattery(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag == null || !tag.contains("HasBattery") || tag.getBoolean("HasBattery");
   }

   public InteractionResult useOn(UseOnContext context) {
      if (context.getLevel() instanceof ServerLevel serverLevel) {
         BlockPos var8 = context.getClickedPos().relative(context.getClickedFace());
         FpvDroneEntity drone = (FpvDroneEntity)((EntityType)FullfudRegistries.FPV_DRONE_ENTITY.get()).create(serverLevel);
         if (drone == null) {
            return InteractionResult.FAIL;
         } else {
            Direction facing = context.getHorizontalDirection();
            drone.moveTo(var8.getX() + 0.5, var8.getY() + 0.05, var8.getZ() + 0.5, facing.toYRot(), 0.0F);
            drone.setDronePreset(this.preset);
            drone.setDroneConfig(FpvDroneConfig.fromPreset(this.preset));
            drone.setSignalScales(this.signalRangeScale, this.signalPenetrationScale);
            drone.applyItemState(context.getItemInHand());
            serverLevel.addFreshEntity(drone);
            if (context.getPlayer() instanceof ServerPlayer serverPlayer) {
               drone.setOwner(serverPlayer);
            }

            if (context.getPlayer() != null && !context.getPlayer().getAbilities().instabuild) {
               context.getItemInHand().shrink(1);
            }

            return InteractionResult.sidedSuccess(serverLevel.isClientSide);
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }
}
