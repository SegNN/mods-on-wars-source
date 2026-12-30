package com.flpv.map;

import com.flpv.data.FLPVTeam;
import com.flpv.ivf.IvfFleet;
import com.flpv.network.FLPVNetwork;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVTeams;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class AllyPositions {
   private static int tick;

   private AllyPositions() {
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++tick % 40 == 0) {
         MinecraftServer var1 = ServerLifecycleHooks.getCurrentServer();
         if (var1 != null) {
            HashMap<String, List<ServerPlayer>> var2 = new HashMap<>();

            for (ServerPlayer var4 : var1.getPlayerList().getPlayers()) {
               String var5 = sideKey(var4);
               if (var5 != null) {
                  var2.computeIfAbsent(var5, var0x -> new ArrayList<>()).add(var4);
               }
            }

            for (List<ServerPlayer> var12 : var2.values()) {
               if (var12.size() >= 2) {
                  ArrayList<AllyPositionsS2CPacket.Entry> var13 = new ArrayList<>(var12.size());

                  for (ServerPlayer var7 : var12) {
                     if (!var7.isSpectator() && var7.isAlive() && !var7.isInvisible()) {
                        Entity var8 = var7.getRootVehicle();
                        if (var8 instanceof Player) {
                           var8 = var7;
                        }

                        String var9 = "";
                        int var10 = 0;
                        if (var8 != var7) {
                           var10 = var8.getId();
                           var9 = vehicleName(var8);
                        }

                        var13.add(
                           new AllyPositionsS2CPacket.Entry(
                              var7.getUUID(),
                              var7.level().dimension().location().hashCode(),
                              (int)Math.floor(var7.getX()),
                              (int)Math.floor(var7.getZ()),
                              var7.getYRot(),
                              var10,
                              var9,
                              var8 != var7 && var8.getControllingPassenger() == var7
                           )
                        );
                     }
                  }

                  AllyPositionsS2CPacket var14 = new AllyPositionsS2CPacket(var13);

                  for (ServerPlayer var16 : var12) {
                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var16), var14);
                  }
               }
            }
         }
      }
   }

   private static String sideKey(ServerPlayer var0) {
      UUID var1 = var0.getUUID();
      FLPVOrgs.Org var2 = FLPVOrgs.of(var1);
      if (var2 != null && var2.isPmc()) {
         return "pmc:" + var2.id;
      } else {
         FLPVTeam var3 = FLPVTeams.teamOf(var0);
         return var3.isPlayable() ? "team:" + var3.name() : null;
      }
   }

   private static String vehicleName(Entity var0) {
      try {
         if (IvfFleet.isIvfVehicle(var0)) {
            String var1 = IvfFleet.modelId(var0);
            String var2 = var1 == null ? null : IvfFleet.name(var1);
            if (var2 != null && !var2.isBlank()) {
               return var2.length() > 24 ? var2.substring(0, 24) : var2;
            }
         }
      } catch (Throwable var3) {
      }

      String var4 = var0.getType().getDescription().getString();
      return var4.length() > 24 ? var4.substring(0, 24) : var4;
   }
}
