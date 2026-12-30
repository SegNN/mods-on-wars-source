package com.fullfud.fullfud.common.item;

import com.fullfud.fullfud.client.render.MonitorRenderer;
import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.common.menu.Fp5MonitorMenu;
import com.fullfud.fullfud.common.menu.ShahedMonitorMenu;
import com.fullfud.fullfud.core.data.ShahedLinkData;
import java.util.List;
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
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class MonitorItem extends Item implements GeoItem {
   private static final String DRONE_TAG = "LinkedShahed";
   private static final String FP5_TAG = "LinkedFp5Flamingo";
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public MonitorItem(Properties properties) {
      super(properties);
   }

   public boolean isFoil(ItemStack stack) {
      return false;
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
      super.appendHoverText(stack, level, tooltip, flag);
      getLinkedDrone(stack)
         .ifPresent(id -> tooltip.add(Component.translatable("tooltip.fullfud.monitor.linked_shahed", new Object[]{id.toString().substring(0, 8)})));
      getLinkedFp5(stack).ifPresent(id -> tooltip.add(Component.translatable("tooltip.fullfud.monitor.linked_fp5", new Object[]{id.toString().substring(0, 8)})));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player instanceof ServerPlayer serverPlayer) {
         Optional<UUID> linkedDrone = getLinkedDrone(stack);
         if (linkedDrone.isPresent()) {
            openLinkedShahedMonitor(serverPlayer, stack, linkedDrone.get());
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
         } else {
            Optional<UUID> linkedFp5 = getLinkedFp5(stack);
            if (linkedFp5.isPresent()) {
               openLinkedFp5Monitor(serverPlayer, stack, linkedFp5.get());
               return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            } else {
               player.displayClientMessage(Component.translatable("message.fullfud.monitor.no_link"), true);
               return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
         }
      } else {
         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
      }
   }

   public static Optional<UUID> getLinkedDrone(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && tag.hasUUID("LinkedShahed") ? Optional.of(tag.getUUID("LinkedShahed")) : Optional.empty();
   }

   public static void setLinkedDrone(ItemStack stack, UUID droneId) {
      clearLinkedFp5(stack);
      stack.getOrCreateTag().putUUID("LinkedShahed", droneId);
   }

   public static void clearLinkedDrone(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      if (tag != null) {
         tag.remove("LinkedShahed");
      }
   }

   public static Optional<UUID> getLinkedFp5(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && tag.hasUUID("LinkedFp5Flamingo") ? Optional.of(tag.getUUID("LinkedFp5Flamingo")) : Optional.empty();
   }

   public static void setLinkedFp5(ItemStack stack, UUID flamingoId) {
      clearLinkedDrone(stack);
      stack.getOrCreateTag().putUUID("LinkedFp5Flamingo", flamingoId);
   }

   public static void clearLinkedFp5(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      if (tag != null) {
         tag.remove("LinkedFp5Flamingo");
      }
   }

   public static void linkAndOpenFp5Monitor(ServerPlayer player, ItemStack stack, Fp5FlamingoEntity flamingo) {
      if (player != null && stack != null && flamingo != null && flamingo.isAlive()) {
         if (!flamingo.assignOwner(player)) {
            player.displayClientMessage(Component.translatable("message.fullfud.monitor.in_use"), true);
         } else {
            setLinkedFp5(stack, flamingo.getUUID());
            if (openFp5Monitor(player, flamingo)) {
               player.displayClientMessage(Component.translatable("message.fullfud.monitor.missile_linked", new Object[]{flamingo.getName()}), true);
            } else {
               player.displayClientMessage(Component.translatable("message.fullfud.monitor.open_failed"), true);
            }
         }
      }
   }

   public static boolean openFp5Monitor(ServerPlayer player, Fp5FlamingoEntity flamingo) {
      if (player == null || flamingo == null || !flamingo.isAlive()) {
         return false;
      } else if (!flamingo.assignOwner(player)) {
         player.displayClientMessage(Component.translatable("message.fullfud.monitor.in_use"), true);
         return false;
      } else {
         try {
            NetworkHooks.openScreen(
               player,
               new SimpleMenuProvider(
                  (containerId, inv, ply) -> new Fp5MonitorMenu(
                     containerId,
                     inv,
                     flamingo.getUUID(),
                     flamingo.getId(),
                     flamingo.getMonitorTarget(),
                     flamingo.isLaunched(),
                     flamingo.getX(),
                     flamingo.getY(),
                     flamingo.getZ()
                  ),
                  flamingo.getMonitorTitle()
               ),
               buf -> {
                  buf.writeUUID(flamingo.getUUID());
                  buf.writeInt(flamingo.getId());
                  buf.writeBlockPos(flamingo.getMonitorTarget());
                  buf.writeBoolean(flamingo.isLaunched());
                  buf.writeDouble(flamingo.getX());
                  buf.writeDouble(flamingo.getY());
                  buf.writeDouble(flamingo.getZ());
               }
            );
            return true;
         } catch (Throwable var3) {
            return false;
         }
      }
   }

   private static Optional<ShahedDroneEntity> findLinkedDrone(ServerPlayer player, UUID droneId) {
      ServerLevel currentLevel = player.serverLevel();
      Optional<ShahedDroneEntity> local = ShahedDroneEntity.find(currentLevel, droneId);
      if (local.isPresent()) {
         return local;
      } else if (player.getServer() == null) {
         return Optional.empty();
      } else {
         for (ServerLevel level : player.getServer().getAllLevels()) {
            if (level != currentLevel) {
               Optional<ShahedDroneEntity> found = ShahedDroneEntity.find(level, droneId);
               if (found.isPresent()) {
                  return found;
               }
            }
         }

         return Optional.empty();
      }
   }

   private static Optional<Fp5FlamingoEntity> findLinkedFp5(ServerPlayer player, UUID flamingoId) {
      ServerLevel currentLevel = player.serverLevel();
      Optional<Fp5FlamingoEntity> local = Fp5FlamingoEntity.find(currentLevel, flamingoId);
      if (local.isPresent()) {
         return local;
      } else if (player.getServer() == null) {
         return Optional.empty();
      } else {
         for (ServerLevel level : player.getServer().getAllLevels()) {
            if (level != currentLevel) {
               Optional<Fp5FlamingoEntity> found = Fp5FlamingoEntity.find(level, flamingoId);
               if (found.isPresent()) {
                  return found;
               }
            }
         }

         return Optional.empty();
      }
   }

   private static void unlinkAcrossLevels(ServerPlayer player, UUID droneId) {
      if (player.getServer() == null) {
         ShahedLinkData.get(player.serverLevel()).unlink(droneId);
      } else {
         for (ServerLevel level : player.getServer().getAllLevels()) {
            ShahedLinkData.get(level).unlink(droneId);
         }
      }
   }

   private static void openLinkedShahedMonitor(ServerPlayer serverPlayer, ItemStack stack, UUID droneId) {
      findLinkedDrone(serverPlayer, droneId)
         .ifPresentOrElse(
            drone -> {
               if (!drone.assignOwner(serverPlayer)) {
                  serverPlayer.displayClientMessage(Component.translatable("message.fullfud.monitor.in_use"), true);
               } else if (!drone.beginRemoteControl(serverPlayer)) {
                  serverPlayer.displayClientMessage(Component.translatable("message.fullfud.monitor.in_use"), true);
               } else {
                  drone.addViewer(serverPlayer);

                  try {
                     NetworkHooks.openScreen(
                        serverPlayer,
                        new SimpleMenuProvider(
                           (containerId, inv, ply) -> new ShahedMonitorMenu(containerId, inv, droneId, drone.getId()),
                           Component.translatable("menu.fullfud.shahed_monitor")
                        ),
                        buf -> {
                           buf.writeUUID(droneId);
                           buf.writeInt(drone.getId());
                        }
                     );
                  } catch (Throwable var4) {
                     drone.removeViewer(serverPlayer);
                     drone.endRemoteControl(serverPlayer);
                     serverPlayer.displayClientMessage(Component.translatable("message.fullfud.monitor.open_failed"), true);
                  }
               }
            },
            () -> serverPlayer.displayClientMessage(Component.translatable("message.fullfud.monitor.drone_missing"), true)
         );
   }

   private static void openLinkedFp5Monitor(ServerPlayer serverPlayer, ItemStack stack, UUID flamingoId) {
      findLinkedFp5(serverPlayer, flamingoId).ifPresentOrElse(flamingo -> {
         if (!openFp5Monitor(serverPlayer, flamingo)) {
            serverPlayer.displayClientMessage(Component.translatable("message.fullfud.monitor.open_failed"), true);
         }
      }, () -> serverPlayer.displayClientMessage(Component.translatable("message.fullfud.monitor.fp5_missing"), true));
   }

   public void registerControllers(ControllerRegistrar controllers) {
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void initializeClient(Consumer<IClientItemExtensions> consumer) {
      consumer.accept(new IClientItemExtensions() {
         private MonitorRenderer renderer;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.renderer == null) {
               this.renderer = new MonitorRenderer();
            }

            return this.renderer;
         }
      });
   }
}
