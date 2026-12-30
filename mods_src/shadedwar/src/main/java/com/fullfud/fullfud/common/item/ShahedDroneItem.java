package com.fullfud.fullfud.common.item;

import com.fullfud.fullfud.common.entity.Shahed238DroneEntity;
import com.fullfud.fullfud.common.entity.ShahedColor;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.core.FullfudRegistries;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;

public class ShahedDroneItem extends Item {
   private final ShahedColor color;
   private final double speedScale;
   private final Supplier<? extends EntityType<? extends ShahedDroneEntity>> entityTypeSupplier;

   public ShahedDroneItem(Properties properties, ShahedColor color) {
      this(properties, color, 1.0, FullfudRegistries.SHAHED_ENTITY);
   }

   public ShahedDroneItem(Properties properties, ShahedColor color, double speedScale) {
      this(properties, color, speedScale, FullfudRegistries.SHAHED_ENTITY);
   }

   public ShahedDroneItem(Properties properties, ShahedColor color, Supplier<? extends EntityType<? extends ShahedDroneEntity>> entityTypeSupplier) {
      this(properties, color, 1.0, entityTypeSupplier);
   }

   public ShahedDroneItem(
      Properties properties, ShahedColor color, double speedScale, Supplier<? extends EntityType<? extends ShahedDroneEntity>> entityTypeSupplier
   ) {
      super(properties);
      this.color = color;
      this.speedScale = speedScale;
      this.entityTypeSupplier = entityTypeSupplier;
   }

   public ShahedDroneEntity createDrone(ServerLevel level) {
      return this.entityTypeSupplier != null
         ? (ShahedDroneEntity)this.entityTypeSupplier.get().create(level)
         : (ShahedDroneEntity)((EntityType)FullfudRegistries.SHAHED_ENTITY.get()).create(level);
   }

   public InteractionResult useOn(UseOnContext context) {
      return InteractionResult.PASS;
   }

   private static void linkWithMonitor(Player player, ShahedDroneEntity drone) {
      ItemStack mainHand = player.getMainHandItem();
      ItemStack offHand = player.getOffhandItem();
      String msgKey = drone instanceof Shahed238DroneEntity ? "message.fullfud.monitor.linked_238" : "message.fullfud.monitor.linked";
      if (mainHand.getItem() instanceof MonitorItem) {
         MonitorItem.setLinkedDrone(mainHand, drone.getUUID());
         if (player instanceof ServerPlayer serverPlayer) {
            drone.assignOwner(serverPlayer);
         }

         player.displayClientMessage(Component.translatable(msgKey), true);
      } else {
         if (offHand.getItem() instanceof MonitorItem) {
            MonitorItem.setLinkedDrone(offHand, drone.getUUID());
            if (player instanceof ServerPlayer serverPlayer) {
               drone.assignOwner(serverPlayer);
            }

            player.displayClientMessage(Component.translatable(msgKey), true);
         }
      }
   }

   public ShahedColor getColor() {
      return this.color;
   }

   public double getSpeedScale() {
      return this.speedScale;
   }
}
