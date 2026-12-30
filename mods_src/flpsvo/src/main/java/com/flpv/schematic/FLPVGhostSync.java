package com.flpv.schematic;

import com.flpv.FLPV;
import com.flpv.network.FLPVGhostS2CPacket;
import com.flpv.network.FLPVNetwork;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.zip.DeflaterOutputStream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVGhostSync {
   public static final double RANGE = 200.0;
   public static final int MAX_BLOCKS = 120000;
   private static final Map<UUID, Map<Integer, Integer>> SENT = new HashMap<>();
   private static int tickCounter = 0;

   private FLPVGhostSync() {
   }

   public static byte[] encodeJob(FLPVBuildJob var0) {
      FLPVSchematic var1 = var0.resolved;
      int[] var2 = var0.order;

      try {
         ByteArrayOutputStream var3 = new ByteArrayOutputStream(Math.max(256, var2.length * 2));

         try (DataOutputStream var4 = new DataOutputStream(new DeflaterOutputStream(var3))) {
            var4.writeInt(var1.paletteSize());

            for (int var5 = 0; var5 < var1.paletteSize(); var5++) {
               CompoundTag var6 = NbtUtils.writeBlockState(var1.paletteState(var5));
               NbtIo.write(var6, var4);
            }

            var4.writeInt(var2.length);

            for (int var8 : var2) {
               var4.writeInt(var8);
               var4.writeShort(var1.paletteIndexAt(var8));
            }
         }

         return var3.toByteArray();
      } catch (Exception var11) {
         FLPV.LOGGER.error("Cannot encode the ghost of job {}", var0.id, var11);
         return null;
      }
   }

   private static void send(ServerPlayer var0, FLPVGhostS2CPacket var1) {
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), var1);
   }

   private static boolean eligible(FLPVBuildJob var0) {
      return !var0.finished && !var0.demolishing() && var0.resolved != null && var0.order != null && var0.order.length > 0 && var0.order.length <= 120000;
   }

   public static void sync(MinecraftServer var0) {
      List<FLPVBuildJob> var1 = FLPVBuilder.jobs();

      for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
         Map var4 = SENT.computeIfAbsent(var3.getUUID(), var0x -> new HashMap<>());
         String var5 = var3.level().dimension().location().toString();
         HashSet var6 = new HashSet();

         for (FLPVBuildJob var8 : var1) {
            if (eligible(var8) && var8.dim.equals(var5)) {
               double var9 = var8.ox + var8.resolved.sizeX / 2.0;
               double var11 = var8.oz + var8.resolved.sizeZ / 2.0;
               double var13 = var3.getX() - var9;
               double var15 = var3.getZ() - var11;
               if (!(var13 * var13 + var15 * var15 > 40000.0)) {
                  var6.add(var8.id);
                  Integer var17 = (Integer)var4.get(var8.id);
                  if (var17 == null) {
                     byte[] var18 = encodeJob(var8);
                     if (var18 != null && var18.length <= 900000) {
                        send(
                           var3,
                           new FLPVGhostS2CPacket(
                              0, var8.id, var8.ox, var8.oy, var8.oz, var8.resolved.sizeX, var8.resolved.sizeY, var8.resolved.sizeZ, var8.placed, var18
                           )
                        );
                        var4.put(var8.id, var8.placed);
                     } else {
                        var4.put(var8.id, Integer.MIN_VALUE);
                     }
                  } else if (var17 != Integer.MIN_VALUE && var17 != var8.placed) {
                     send(var3, FLPVGhostS2CPacket.progress(var8.id, var8.placed));
                     var4.put(var8.id, var8.placed);
                  }
               }
            }
         }

         Iterator var19 = var4.entrySet().iterator();

         while (var19.hasNext()) {
            Entry var20 = (Entry)var19.next();
            if (!var6.contains(var20.getKey())) {
               if ((Integer)var20.getValue() != Integer.MIN_VALUE) {
                  send(var3, FLPVGhostS2CPacket.remove((Integer)var20.getKey()));
               }

               var19.remove();
            }
         }
      }
   }

   public static Map<Integer, Integer> sentTo(UUID var0) {
      Map var1 = SENT.get(var0);
      return var1 == null ? new HashMap<>() : new HashMap<>(var1);
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         if (++tickCounter >= 20) {
            tickCounter = 0;
            sync(var0.getServer());
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      SENT.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onDimension(PlayerChangedDimensionEvent var0) {
      SENT.remove(var0.getEntity().getUUID());
      if (var0.getEntity() instanceof ServerPlayer var1) {
         send(var1, FLPVGhostS2CPacket.clear());
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      SENT.remove(var0.getEntity().getUUID());
   }
}
