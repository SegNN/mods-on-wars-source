package com.flpv.inbound.compat;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.mc120.CustomPacketPayload;
import com.flpv.inbound.compat.mc120.IPayloadContext;
import com.flpv.inbound.compat.mc120.ServerTickEvent;
import com.flpv.inbound.net.C2S;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.LodBatchFlow;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.world.FarLods;
import com.flpv.inbound.registry.ModAttachments;
import io.netty.channel.Channel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BiConsumer;
import net.minecraft.Util;
import net.minecraft.network.PacketSendListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import org.jetbrains.annotations.Nullable;

public final class VoxyLods {
   static final int WRITE_HEADROOM = 16384;
   static final int MAX_PENDING_BYTES = 32768;
   static final int BATCH_BYTES = 262144;
   static final long QUEUE_BYTES = 50331648L;
   static final int CHUNK_BYTES = 40960;
   static final int STALE_PER_SECOND = 256;
   private final Map<UUID, VoxyLods.Viewer> viewers = new HashMap<>();
   private final Set<ResourceKey<Level>> levels = new HashSet<>();
   private final ConcurrentLinkedQueue<VoxyLods.Built> built = new ConcurrentLinkedQueue<>();
   private final List<VoxyLods.Built> held = new ArrayList<>();
   private int building;
   private long nextReport;

   private static VoxyLods get(MinecraftServer var0) {
      return ModAttachments.get(var0.overworld(), ModAttachments.VOXY_LODS);
   }

   public static boolean wanted(ServerLevel var0) {
      return get(var0.getServer()).levels.contains(var0.dimension());
   }

   public static int room(ServerLevel var0) {
      VoxyLods var1 = get(var0.getServer());
      long var2 = Long.MAX_VALUE;

      for (Entry var5 : var1.viewers.entrySet()) {
         if (((VoxyLods.Viewer)var5.getValue()).dimension == var0.dimension()) {
            var2 = Math.min(var2, 50331648L - ((VoxyLods.Viewer)var5.getValue()).bytes);
         }
      }

      return var2 == Long.MAX_VALUE ? Integer.MAX_VALUE : (int)Math.max(0L, Math.min(2147483647L, var2 / 40960L - var1.building - var1.held.size()));
   }

   public static void send(ServerLevel var0, ChunkAccess var1) {
      send(var0, var1, Long.MIN_VALUE);
   }

   public static void send(ServerLevel var0, ChunkAccess var1, long var2) {
      send(var0, var1, var2, (UUID)null);
   }

   public static void sendTo(ServerLevel var0, ChunkAccess var1, UUID var2) {
      send(var0, var1, Long.MIN_VALUE, var2);
   }

   private static void send(ServerLevel var0, ChunkAccess var1, long var2, @Nullable UUID var4) {
      VoxyLods var5 = get(var0.getServer());
      if (var5.levels.contains(var0.dimension())) {
         ChunkPos var6 = var1.getPos();
         boolean var7 = var1 instanceof LevelChunk;
         ArrayList<UUID> var8 = new ArrayList<>();
         Set<ServerPlayer> var9 = var7 ? new HashSet<>(var0.getChunkSource().chunkMap.getPlayers(var6, false)) : Set.of();

         for (ServerPlayer var11 : var0.players()) {
            VoxyLods.Viewer var12 = var5.viewers.get(var11.getUUID());
            if (var12 != null && (var4 == null || var4.equals(var11.getUUID())) && !var9.contains(var11) && near(var11, var6)) {
               var8.add(var11.getUUID());
            }
         }

         if (!var8.isEmpty()) {
            ResourceKey<Level> var13 = var0.dimension();
            if (var7) {
               var5.enqueue(var0.getServer(), new VoxyLods.Built(var13, var6.toLong(), LodSections.ofLoaded(var0, var1), var8, var2));
            } else {
               boolean var14 = var0.dimensionType().hasSkyLight();
               var5.building++;
               CompletableFuture.<byte[]>supplyAsync(() -> LodSections.ofCopy(var1, var14), Util.backgroundExecutor()).whenComplete((var6x, var7x) -> {
                  if (var7x != null) {
                     Inbound.LOG.warn("Voxy LOD of changed chunk {} not built", var6, var7x);
                  }

                  var5.built.add(new VoxyLods.Built(var13, var6.toLong(), var7x == null ? var6x : null, var8, var2));
               });
            }
         }
      }
   }

   private static boolean near(ServerPlayer var0, ChunkPos var1) {
      ChunkPos var2 = var0.chunkPosition();
      return Math.max(Math.abs(var2.x - var1.x), Math.abs(var2.z - var1.z)) <= 256;
   }

   private void enqueue(MinecraftServer var1, VoxyLods.Built var2) {
      ServerLevel var3 = var1.getLevel(var2.dimension);
      if (var3 != null && var3.getGameTime() < var2.notBefore) {
         this.held.add(var2);
      } else {
         S2C.VoxyChunk var4 = new S2C.VoxyChunk(var2.dimension.location(), ChunkPos.getX(var2.chunk), ChunkPos.getZ(var2.chunk), var2.data);

         for (UUID var6 : var2.to) {
            VoxyLods.Viewer var7 = this.viewers.get(var6);
            if (var7 != null && var7.dimension == var2.dimension) {
               var7.offer(var2.chunk, var4);
            }
         }
      }
   }

   public static void onServerTick(ServerTickEvent.Post var0) {
      MinecraftServer var1 = var0.getServer();
      if (ModAttachments.has(var1.overworld(), ModAttachments.VOXY_LODS)) {
         get(var1).tick(var1);
      }
   }

   private void tick(MinecraftServer var1) {
      if (!this.held.isEmpty()) {
         ArrayList<VoxyLods.Built> var2 = new ArrayList<>(this.held);
         this.held.clear();

         for (VoxyLods.Built var4 : var2) {
            this.enqueue(var1, var4);
         }
      }

      VoxyLods.Built var10;
      while ((var10 = this.built.poll()) != null) {
         this.building--;
         if (var10.data != null) {
            this.enqueue(var1, var10);
         }
      }

      this.levels.clear();
      Iterator var11 = this.viewers.entrySet().iterator();

      while (var11.hasNext()) {
         Entry var12 = (Entry)var11.next();
         ServerPlayer var5 = var1.getPlayerList().getPlayer((UUID)var12.getKey());
         if (var5 == null) {
            var11.remove();
         } else {
            VoxyLods.Viewer var6 = (VoxyLods.Viewer)var12.getValue();
            ResourceKey var7 = var5.level().dimension();
            if (var7 != var6.dimension) {
               var6.dimension = var7;
               var6.queue.clear();
               var6.bytes = 0L;
            }

            this.levels.add(var7);
            if (var1.getTickCount() % 20 == 0) {
               var6.staleBudget = 256;
            }

            var6.drain(var5);
         }
      }

      long var13 = var1.getTickCount();
      if (var13 >= this.nextReport) {
         this.nextReport = var13 + 1200L;

         for (Entry var15 : this.viewers.entrySet()) {
            VoxyLods.Viewer var8 = (VoxyLods.Viewer)var15.getValue();
            if (var8.sent + var8.dropped != 0L) {
               ServerPlayer var9 = var1.getPlayerList().getPlayer((UUID)var15.getKey());
               Inbound.LOG
                  .info(
                     "Voxy LODs of changed chunks to {}: sent {}, queued {} ({} KiB), dropped {} (queue full)",
                     new Object[]{var9 == null ? var15.getKey() : var9.getGameProfile().getName(), var8.sent, var8.queue.size(), var8.bytes >> 10, var8.dropped}
                  );
               var8.sent = 0L;
               var8.dropped = 0L;
            }
         }
      }
   }

   public static void batchReceived(C2S.LodBatchReceived var0, IPayloadContext var1) {
      if (var1.player() instanceof ServerPlayer var3) {
         VoxyLods.Viewer var4 = get(var3.getServer()).viewers.get(var3.getUUID());
         if (var4 != null) {
            var4.flow.acknowledge(var0.id(), var0.desiredChunksPerTick());
         }
      }
   }

   public static void lodMods(C2S.LodMods var0, IPayloadContext var1) {
      if (var1.player() instanceof ServerPlayer var3) {
         VoxyLods var4 = get(var3.getServer());
         if (!var0.voxy()) {
            var4.viewers.remove(var3.getUUID());
         } else {
            VoxyLods.Viewer var5 = var4.viewers.computeIfAbsent(var3.getUUID(), var0x -> new VoxyLods.Viewer());
            var5.dimension = var3.level().dimension();
            var4.levels.add(var5.dimension);
         }
      }
   }

   public static void stale(C2S.VoxyStale var0, IPayloadContext var1) {
      if (var1.player() instanceof ServerPlayer var3) {
         VoxyLods.Viewer var4 = get(var3.getServer()).viewers.get(var3.getUUID());
         if (var4 != null) {
            ServerLevel var5 = var3.serverLevel();
            int var6 = 0;

            for (long var10 : var0.chunks()) {
               if (var4.staleBudget <= 0) {
                  break;
               }

               if (near(var3, new ChunkPos(var10))) {
                  var4.staleBudget--;
                  FarLods.refresh(var5, var10, var3.getUUID());
                  var6++;
               }
            }

            if (var6 > 0) {
               Inbound.LOG.debug("Voxy LODs: {} chunks overwritten by LOD Server Support at {}, sent again if still changed", var6, var3.getGameProfile().getName());
            }
         }
      }
   }

   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2 && var2.getServer() != null && ModAttachments.has(var2.getServer().overworld(), ModAttachments.VOXY_LODS)
         )
       {
         get(var2.getServer()).viewers.remove(var2.getUUID());
      }
   }

   private record Built(ResourceKey<Level> dimension, long chunk, @Nullable byte[] data, List<UUID> to, long notBefore) {
   }

   static final class Viewer {
      final LinkedHashMap<Long, S2C.VoxyChunk> queue = new LinkedHashMap<>();
      long bytes;
      long sent;
      long dropped;
      private volatile boolean writing;
      final LodBatchFlow flow = new LodBatchFlow();
      private int batchBytes;
      int staleBudget = 256;
      @Nullable
      ResourceKey<Level> dimension;

      void offer(long var1, S2C.VoxyChunk var3) {
         S2C.VoxyChunk var4 = this.queue.remove(var1);
         if (var4 != null) {
            this.bytes = this.bytes - var4.sections().length;
         }

         if (this.bytes + var3.sections().length > 50331648L) {
            this.dropped++;
         } else {
            this.queue.put(var1, var3);
            this.bytes = this.bytes + var3.sections().length;
         }
      }

      void drain(ServerPlayer var1) {
         this.drain(var1.connection.connection.channel(), (var1x, var2) -> InboundNetwork.sendToPlayer(var1, var1x));
      }

      void drain(@Nullable Channel var1, BiConsumer<CustomPacketPayload, PacketSendListener> var2) {
         if (this.writable(var1)) {
            if (!this.flow.active()) {
               if (this.queue.isEmpty() || !this.flow.begin()) {
                  return;
               }

               this.batchBytes = 0;
               var2.accept(new S2C.LodBatchStart(this.flow.id()), null);
            }

            if (this.flow.sending()) {
               boolean var3 = this.batchBytes >= 262144;

               for (Iterator var4 = this.queue.values().iterator(); var4.hasNext() && this.flow.hasRoom() && !var3 && this.writable(var1); this.sent++) {
                  S2C.VoxyChunk var5 = (S2C.VoxyChunk)var4.next();
                  if (this.flow.sent() > 0 && this.batchBytes + var5.sections().length > 262144) {
                     var3 = true;
                     break;
                  }

                  this.writing = true;

                  try {
                     var2.accept(var5, PacketSendListener.thenRun(() -> this.writing = false));
                  } catch (RuntimeException | Error var7) {
                     this.writing = false;
                     throw var7;
                  }

                  var4.remove();
                  this.bytes = this.bytes - var5.sections().length;
                  this.flow.chunkSent();
                  this.batchBytes = this.batchBytes + var5.sections().length;
                  var3 = this.batchBytes >= 262144;
               }

               if ((var3 || !this.flow.hasRoom() || this.queue.isEmpty()) && transportWritable(var1)) {
                  this.flow.finish();
                  var2.accept(new S2C.LodBatchFinished(this.flow.id(), this.flow.sent()), null);
               }
            }
         }
      }

      private boolean writable(@Nullable Channel var1) {
         return !this.writing && transportWritable(var1);
      }

      private static boolean transportWritable(@Nullable Channel var0) {
         if (var0 != null && var0.isActive() && var0.isWritable()) {
            long var1 = var0.bytesBeforeUnwritable();
            long var3 = var0.config().getWriteBufferHighWaterMark() - var1;
            return var1 >= 16384L && var3 <= 32768L;
         } else {
            return false;
         }
      }
   }
}
