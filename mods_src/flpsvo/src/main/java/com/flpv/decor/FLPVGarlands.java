package com.flpv.decor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVGarlands {
   public static final int FAR = 24;
   private static final int WAIT = 3600;
   private static final Map<UUID, FLPVGarlands.Last> LAST = new HashMap<>();

   private FLPVGarlands() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onPlaced(EntityPlaceEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && var0.getPlacedBlock().getBlock() instanceof GarlandBlock) {
         next(var1, var0.getPos().immutable(), var1.isSecondaryUseActive());
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      LAST.remove(var0.getEntity().getUUID());
      DecorHands.forget(var0.getEntity().getUUID());
   }

   static void touch(ServerPlayer var0, BlockPos var1) {
      next(var0, var1, false);
   }

   private static BlockState loaded(ServerLevel var0, BlockPos var1) {
      LevelChunk var2 = var0.getChunkSource().getChunkNow(var1.getX() >> 4, var1.getZ() >> 4);
      return var2 == null ? null : var2.getBlockState(var1);
   }

   private static void next(ServerPlayer var0, BlockPos var1, boolean var2) {
      ServerLevel var3 = var0.serverLevel();
      BlockState var4 = loaded(var3, var1);
      FLPVGarlands.Last var5 = var2 ? null : LAST.get(var0.getUUID());
      String var6 = "flpv.decor.garland.first";
      Object var7 = 24;
      if (var4 != null && var5 != null && var5.dim == var3.dimension() && var3.getGameTime() - var5.time <= 3600L && !var5.pos.equals(var1)) {
         BlockState var8 = loaded(var3, var5.pos);
         if (var8 != null && var8.is(var4.getBlock()) && var3.getBlockEntity(var5.pos) instanceof GarlandBlockEntity var9) {
            double var12 = Math.sqrt(var5.pos.distSqr(var1));
            if (var12 <= 24.0) {
               var9.tie(var1);
               var6 = "flpv.decor.garland.tied";
               var7 = Math.max(1L, Math.round(var12));
            } else {
               var6 = "flpv.decor.garland.far";
            }
         }
      }

      LAST.put(var0.getUUID(), new FLPVGarlands.Last(var3.dimension(), var1, var3.getGameTime()));
      var0.displayClientMessage(Component.translatable(var6, new Object[]{var7}), true);
   }

   private record Last(ResourceKey<Level> dim, BlockPos pos, long time) {
   }
}
