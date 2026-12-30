package com.flpv.inbound.strike;

import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.compat.mc120.LevelTickEvent;
import com.flpv.inbound.compat.mc120.PlayerTickEvent;
import com.flpv.inbound.registry.ModAttachments;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.SortedArraySet;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import org.jetbrains.annotations.Nullable;

public final class ArrivalTickets {
   public static final int DISTANCE = 7;
   public static final int LIFESPAN = 200;
   public static final int LEASE = 100;
   public static final int JUMP = 2;
   static final TicketType<UUID> TYPE = TicketType.<UUID>create("inbound_arrival", Comparator.naturalOrder());

   private ArrivalTickets() {
   }

   private static boolean needed(ServerLevel var0) {
      return ModAttachments.has(var0, ModAttachments.STRIKE_WORLD) && StrikeWorld.get(var0).areas().hasOtherThan(TYPE);
   }

   private static void forget(ServerPlayer var0) {
      if (ModAttachments.has(var0, ModAttachments.ARRIVAL.get())) {
         release(var0.server, var0.getUUID(), ModAttachments.get(var0, ModAttachments.ARRIVAL.get()));
         ModAttachments.remove(var0, ModAttachments.ARRIVAL.get());
      }
   }

   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         arrive(var2);
      }
   }

   public static void onChangeDimension(PlayerChangedDimensionEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         arrive(var2);
      }
   }

   public static void onDeath(LivingDeathEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         awaitRespawn(var2);
      }
   }

   public static void onClone(Clone var0) {
      if (var0.getOriginal() instanceof ServerPlayer var2 && ModAttachments.has(var2, ModAttachments.ARRIVAL.get())) {
         ArrivalTickets.Slot var3 = ModAttachments.get(var2, ModAttachments.ARRIVAL.get());
         ServerLevel var4 = var3.dimension == null ? null : var2.server.getLevel(var3.dimension);
         if (var4 != null && needed(var4) && var3.held != null && StrikeWorld.get(var4).areas().holds(area(var3.held, var2.getUUID()))) {
            ModAttachments.set(var0.getEntity(), ModAttachments.ARRIVAL.get(), var3);
         } else {
            forget(var2);
         }
      }
   }

   public static void onRespawn(PlayerRespawnEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         if (var2.server.isHardcore() && !var0.isEndConquered()) {
            forget(var2);
         } else {
            arrive(var2);
         }
      }
   }

   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         forget(var2);
      }
   }

   public static void onPlayerTick(PlayerTickEvent.Post var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         boolean var3 = var2.isDeadOrDying();
         if (ModAttachments.has(var2, ModAttachments.ARRIVAL.get())) {
            ArrivalTickets.Slot var4 = ModAttachments.get(var2, ModAttachments.ARRIVAL.get());
            tick(var2.server, var2.getUUID(), var4, var2.server.getPlayerList().getViewDistance(), var3);
            if (var4.held == null && !needed(var2.serverLevel())) {
               forget(var2);
            }
         }

         if (var3 && (!ModAttachments.has(var2, ModAttachments.ARRIVAL.get()) || ModAttachments.get(var2, ModAttachments.ARRIVAL.get()).held == null)) {
            awaitRespawn(var2);
         }
      }
   }

   public static void onLevelTick(LevelTickEvent.Post var0) {
      if (var0.getLevel() instanceof ServerLevel var2 && needed(var2)) {
         int var3 = var2.getServer().getPlayerList().getViewDistance();

         for (ServerPlayer var5 : var2.players()) {
            if (generates(var5) && !var5.isDeadOrDying()) {
               moved(var2, var5.chunkPosition(), var5.getUUID(), ModAttachments.get(var5, ModAttachments.ARRIVAL.get()), var3);
            }
         }
      }
   }

   public static boolean moved(ServerLevel var0, ChunkPos var1, UUID var2, ArrivalTickets.Slot var3, int var4) {
      if (!needed(var0)) {
         release(var0.getServer(), var2, var3);
         var3.seenIn = null;
         return false;
      } else {
         boolean var5 = var0.dimension().equals(var3.seenIn) && new ChunkPos(var3.seenAt).getChessboardDistance(var1) >= 2;
         var3.seenIn = var0.dimension();
         var3.seenAt = var1.toLong();
         if (var5 && !var3.respawn && !SubLevels.inPlotGrid(var0, var1) && !coveredByPlayers(var0, var1, Math.min(5, var4))) {
            arrive(var0, var1, var2, var3);
            return true;
         } else {
            return false;
         }
      }
   }

   private static void awaitRespawn(ServerPlayer var0) {
      forget(var0);
      if (generates(var0)) {
         ServerLevel var1 = var0.server.getLevel(var0.getRespawnDimension());
         BlockPos var2 = var0.getRespawnPosition();
         if (var1 == null || var2 == null) {
            var1 = var0.server.overworld();
            var2 = var1.getSharedSpawnPos();
         }

         if (needed(var1)) {
            ChunkPos var3 = new ChunkPos(var2);
            if (!SubLevels.inPlotGrid(var1, var3)) {
               awaitRespawn(var1, var3, var0.getUUID(), ModAttachments.get(var0, ModAttachments.ARRIVAL.get()));
            }
         }
      }
   }

   public static void awaitRespawn(ServerLevel var0, ChunkPos var1, UUID var2, ArrivalTickets.Slot var3) {
      release(var0.getServer(), var2, var3);
      if (needed(var0)) {
         var3.until = var0.getGameTime() + 100L;
         var3.respawn = true;
         StrikeWorld.get(var0).areas().hold(var0, area(var1, var2), var3.until);
         var3.dimension = var0.dimension();
         var3.held = var1;
      }
   }

   private static void arrive(ServerPlayer var0) {
      if (needed(var0.serverLevel()) && generates(var0)) {
         arrive(var0.serverLevel(), var0.chunkPosition(), var0.getUUID(), ModAttachments.get(var0, ModAttachments.ARRIVAL.get()));
      } else {
         forget(var0);
      }
   }

   private static boolean generates(ServerPlayer var0) {
      return !var0.isSpectator() || var0.serverLevel().getGameRules().getBoolean(GameRules.RULE_SPECTATORSGENERATECHUNKS);
   }

   public static void arrive(ServerLevel var0, ChunkPos var1, UUID var2, ArrivalTickets.Slot var3) {
      release(var0.getServer(), var2, var3);
      if (needed(var0)) {
         var3.until = var0.getGameTime() + 200L;
         StrikeWorld.get(var0).areas().hold(var0, area(var1, var2), var3.until);
         var3.dimension = var0.dimension();
         var3.held = var1;
      }
   }

   public static void tick(MinecraftServer var0, UUID var1, ArrivalTickets.Slot var2, int var3, boolean var4) {
      if (var2.held != null && var2.dimension != null) {
         ServerLevel var5 = var0.getLevel(var2.dimension);
         if (var5 == null || !needed(var5) || !StrikeWorld.get(var5).areas().holds(area(var2.held, var1))) {
            release(var0, var1, var2);
         } else if (var2.respawn) {
            if (!var4) {
               release(var0, var1, var2);
            } else {
               var2.until = var5.getGameTime() + 100L;
               StrikeWorld.get(var5).areas().renew(area(var2.held, var1), var2.until);
            }
         } else if (var5.getGameTime() >= var2.until || coveredByPlayers(var5, var2.held, Math.min(5, var3))) {
            release(var0, var1, var2);
         }
      }
   }

   public static void release(MinecraftServer var0, UUID var1, ArrivalTickets.Slot var2) {
      if (var2.held != null && var2.dimension != null) {
         ServerLevel var3 = var0.getLevel(var2.dimension);
         if (var3 != null) {
            StrikeWorld.get(var3).areas().release(var3, area(var2.held, var1));
         }

         var2.held = null;
         var2.dimension = null;
         var2.respawn = false;
      }
   }

   public static int count(ServerLevel var0, UUID var1) {
      return ModAttachments.has(var0, ModAttachments.STRIKE_WORLD) ? StrikeWorld.get(var0).areas().count(TYPE, var1) : 0;
   }

   @Nullable
   public static ChunkPos held(ArrivalTickets.Slot var0) {
      return var0.held;
   }

   private static AreaLoader.Area area(ChunkPos var0, UUID var1) {
      return new AreaLoader.Area(TYPE, var0, 7, var1, false);
   }

   private static boolean coveredByPlayers(ServerLevel var0, ChunkPos var1, int var2) {
      Long2ObjectOpenHashMap var3 = var0.getChunkSource().chunkMap.getDistanceManager().tickets;

      for (int var4 = -var2; var4 <= var2; var4++) {
         for (int var5 = -var2; var5 <= var2; var5++) {
            SortedArraySet<net.minecraft.server.level.Ticket<?>> var6 = (SortedArraySet<net.minecraft.server.level.Ticket<?>>)var3.get(ChunkPos.asLong(var1.x + var4, var1.z + var5));
            if (var6 == null || var6.stream().noneMatch(var0x -> var0x.getType() == TicketType.PLAYER)) {
               return false;
            }
         }
      }

      return true;
   }

   public static final class Slot {
      @Nullable
      ResourceKey<Level> dimension;
      @Nullable
      ChunkPos held;
      long until;
      boolean respawn;
      @Nullable
      ResourceKey<Level> seenIn;
      long seenAt;
   }
}
