package com.flpv.inbound.strike;

import com.flpv.inbound.compat.mc120.IPayloadContext;
import com.flpv.inbound.compat.mc120.PlayerTickEvent;
import com.flpv.inbound.item.DesignatorItem;
import com.flpv.inbound.net.C2S;
import com.flpv.inbound.registry.ModAttachments;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class PickHints {
   public static final int LIFESPAN = 600;
   public static final int MIN_INTERVAL = 20;
   private static final TicketType<UUID> TYPE = TicketType.<UUID>create("inbound_pick", Comparator.naturalOrder());

   private PickHints() {
   }

   public static void pick(C2S.Pick var0, IPayloadContext var1) {
      if (var1.player() instanceof ServerPlayer var3 && !var3.isSpectator() && ServerActions.mayUse(var3)) {
         if (var3.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof DesignatorItem
            || var3.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof DesignatorItem) {
            if (Double.isFinite(var0.x()) && Double.isFinite(var0.z()) && ServerActions.groundInRange(var3, var0.x(), var0.z())) {
               pick(var3.serverLevel(), var3.getUUID(), ModAttachments.get(var3, ModAttachments.PICK_HINT.get()), var0.x(), var0.z());
            }
         }
      }
   }

   public static void pick(ServerLevel var0, UUID var1, PickHints.Slot var2, double var3, double var5) {
      ChunkPos var7 = new ChunkPos(BlockPos.containing(var3, 0.0, var5));
      long var8 = var0.getGameTime();
      boolean var10 = var2.held != null && var0.dimension().equals(var2.dimension) && var2.held.getChessboardDistance(var7) < 2;
      if (!var10 && var8 - var2.takenAt < 20L) {
         var2.pendingDimension = var0.dimension();
         var2.pending = var7;
      } else {
         take(var0, var1, var2, var10 ? var2.held : var7);
      }
   }

   private static void take(ServerLevel var0, UUID var1, PickHints.Slot var2, ChunkPos var3) {
      release(var0.getServer(), var1, var2);
      StrikeWorld.get(var0).areas().hold(var0, area(var3, var1), var0.getGameTime() + 600L);
      var2.dimension = var0.dimension();
      var2.held = var3;
      var2.takenAt = var0.getGameTime();
      var2.pending = null;
      var2.pendingDimension = null;
   }

   private static void release(MinecraftServer var0, UUID var1, PickHints.Slot var2) {
      if (var2.held != null && var2.dimension != null) {
         ServerLevel var3 = var0.getLevel(var2.dimension);
         if (var3 != null) {
            StrikeWorld.get(var3).areas().release(var3, area(var2.held, var1));
         }

         var2.held = null;
         var2.dimension = null;
      }
   }

   public static void tick(ServerLevel var0, UUID var1, PickHints.Slot var2) {
      if (var2.pending != null && var0.getGameTime() - var2.takenAt >= 20L) {
         ServerLevel var3 = var0.getServer().getLevel(var2.pendingDimension);
         if (var3 != null) {
            take(var3, var1, var2, var2.pending);
         } else {
            var2.pending = null;
         }
      }
   }

   public static void onPlayerTick(PlayerTickEvent.Post var0) {
      if (var0.getEntity() instanceof ServerPlayer var2 && ModAttachments.has(var2, ModAttachments.PICK_HINT.get())) {
         tick(var2.serverLevel(), var2.getUUID(), ModAttachments.get(var2, ModAttachments.PICK_HINT.get()));
      }
   }

   private static AreaLoader.Area area(ChunkPos var0, UUID var1) {
      return new AreaLoader.Area(TYPE, var0, 4, var1);
   }

   public static int areas(ServerLevel var0, UUID var1) {
      return StrikeWorld.get(var0).areas().count(TYPE, var1);
   }

   public static boolean isPickTicket(TicketType<?> var0) {
      return var0 == TYPE;
   }

   public static final class Slot {
      @Nullable
      ResourceKey<Level> dimension;
      @Nullable
      ChunkPos held;
      long takenAt = -4611686018427387904L;
      @Nullable
      ResourceKey<Level> pendingDimension;
      @Nullable
      ChunkPos pending;

      @Nullable
      public ChunkPos held() {
         return this.held;
      }
   }
}
