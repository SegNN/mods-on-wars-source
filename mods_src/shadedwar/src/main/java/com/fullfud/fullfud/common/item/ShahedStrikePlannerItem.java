package com.fullfud.fullfud.common.item;

import com.fullfud.fullfud.common.entity.Shahed238DroneEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.ShahedStrikeOpenPacket;
import com.fullfud.fullfud.core.network.packet.ShahedStrikePacket;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

public class ShahedStrikePlannerItem extends Item {
   public static final double STRIKE_RANGE = 10000.0;
   public static final int MAX_POINTS = 16;
   public static final int MIN_CRUISE = 30;
   public static final int MAX_CRUISE = 250;
   private static final double LAUNCH_REACH = 24.0;
   private static final String DRONE_TAG = "PlannedShahed";

   public ShahedStrikePlannerItem(Properties properties) {
      super(properties);
   }

   public static void open(ServerPlayer player, ShahedDroneEntity drone, ItemStack stack) {
      if (!drone.assignOwner(player)) {
         player.displayClientMessage(Component.translatable("message.fullfud.monitor.in_use"), true);
      } else {
         stack.getOrCreateTag().putUUID("PlannedShahed", drone.getUUID());
         FullfudNetwork.getChannel()
            .send(
               PacketDistributor.PLAYER.with(() -> player),
               new ShahedStrikeOpenPacket(
                  drone.getUUID(),
                  drone.getX(),
                  drone.getY(),
                  drone.getZ(),
                  drone.getYRot(),
                  drone instanceof Shahed238DroneEntity,
                  drone.flightScale()
               )
            );
      }
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
         UUID linked = stack.hasTag() && stack.getTag().hasUUID("PlannedShahed") ? stack.getTag().getUUID("PlannedShahed") : null;
         ShahedDroneEntity drone = linked == null ? null : ShahedDroneEntity.find(serverLevel, linked).orElse(null);
         if (drone != null && !drone.isRemoved()) {
            open(serverPlayer, drone, stack);
         } else {
            player.displayClientMessage(Component.translatable("message.fullfud.strike.no_drone"), true);
         }
      }

      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
   }

   public static void handleStrike(ShahedStrikePacket packet, ServerPlayer player) {
      if (player.level() instanceof ServerLevel level) {
         boolean holding = player.getMainHandItem().getItem() instanceof ShahedStrikePlannerItem || player.getOffhandItem().getItem() instanceof ShahedStrikePlannerItem;
         ShahedDroneEntity drone = ShahedDroneEntity.find(level, packet.droneId()).orElse(null);
         if (holding && drone != null && !drone.isRemoved()) {
            if (player.distanceTo(drone) > 24.0) {
               player.displayClientMessage(Component.translatable("message.fullfud.strike.too_far"), true);
            } else if (!drone.assignOwner(player)) {
               player.displayClientMessage(Component.translatable("message.fullfud.monitor.in_use"), true);
            } else {
               int count = Math.min(packet.xs().length, packet.zs().length);
               if (count != 0 && count <= 16) {
                  List<Vec3> points = new ArrayList<>(count);
                  double highest = drone.getY();

                  for (int i = 0; i < count; i++) {
                     int x = packet.xs()[i];
                     int z = packet.zs()[i];
                     if (Math.hypot(x + 0.5 - drone.getX(), z + 0.5 - drone.getZ()) > 10016.0) {
                        player.displayClientMessage(Component.translatable("screen.fullfud.strike.out_of_range"), true);
                        return;
                     }

                     int ground = level.getChunkSource().getChunkNow(x >> 4, z >> 4) != null
                        ? level.getHeight(Types.MOTION_BLOCKING, x, z)
                        : level.getChunkSource().getGenerator().getBaseHeight(x, z, Types.MOTION_BLOCKING, level, level.getChunkSource().randomState());
                     Vec3 point = new Vec3(x + 0.5, Mth.clamp(ground, level.getMinBuildHeight(), level.getMaxBuildHeight()), z + 0.5);
                     highest = Math.max(highest, point.y);
                     points.add(point);
                  }

                  Vec3 target = points.get(count - 1);
                  double cruiseY = highest + Mth.clamp(packet.cruise(), 30, 250);
                  if (drone.startMission(points.subList(0, count - 1), target, cruiseY)) {
                     player.displayClientMessage(
                        Component.translatable(
                           "message.fullfud.strike.launched",
                           new Object[]{(int)Math.round(Math.hypot(target.x - drone.getX(), target.z - drone.getZ()))}
                        ),
                        true
                     );
                  } else {
                     player.displayClientMessage(Component.translatable("message.fullfud.strike.cannot"), true);
                  }
               }
            }
         }
      }
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("item.fullfud.shahed_strike_planner.tooltip").withStyle(ChatFormatting.GRAY));
   }
}
