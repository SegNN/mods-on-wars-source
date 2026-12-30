package com.flpv.inbound.strike;

import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.compat.mc120.ServerTickEvent;
import com.flpv.inbound.compat.sable.SubLevelAccess;
import com.flpv.inbound.entity.BomberEntity;
import com.flpv.inbound.entity.IcbmEntity;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.target.Target;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class FlightStatus {
   private static final int PERIOD = 5;

   private FlightStatus() {
   }

   public static void onServerTick(ServerTickEvent.Post var0) {
      MinecraftServer var1 = var0.getServer();
      if (var1.getTickCount() % 5 == 0) {
         HashMap var2 = new HashMap();
         HashMap var3 = new HashMap();

         for (ServerLevel var5 : var1.getAllLevels()) {
            for (StrikeProjectile var7 : StrikeWorld.projectiles(var5)) {
               collect(var2, var3, var7);
            }
         }

         for (ServerPlayer var9 : var1.getPlayerList().getPlayers()) {
            List var10 = (List)var2.get(var9.getUUID());
            if (var10 != null) {
               InboundNetwork.sendToPlayer(var9, new S2C.Flights(var10, (List<Integer>)var3.get(var9.getUUID())));
               ModAttachments.set(var9, ModAttachments.FLIGHTS_SHOWN, true);
            } else if (ModAttachments.get(var9, ModAttachments.FLIGHTS_SHOWN)) {
               InboundNetwork.sendToPlayer(var9, new S2C.Flights(List.of()));
               ModAttachments.set(var9, ModAttachments.FLIGHTS_SHOWN, false);
            }
         }
      }
   }

   private static void collect(Map<UUID, List<S2C.Flight>> var0, Map<UUID, List<Integer>> var1, StrikeProjectile var2) {
      UUID var3 = var2.ownerId();
      if (var3 != null && !var2.isRemoved() && !(var2 instanceof IcbmEntity)) {
         if (var2 instanceof BomberEntity var4 && var4.hasReleased()) {
            return;
         }

         byte var12 = 0;
         int var5 = -1;
         String var6 = "";
         Target var7 = var2.target() == null ? null : var2.target().subject();
         if (var7 instanceof Target.OfEntity var13) {
            Entity var15;
            if (var2.level() instanceof ServerLevel var11) {
               var15 = var11.getEntity(var13.uuid());
            } else {
               var15 = null;
            }

            if (var15 != null) {
               var5 = var15.getId();
            }

            if (!(var15 instanceof Player) && (var15 == null || !var15.hasCustomName())) {
               if (var15 != null) {
                  var12 = 2;
                  var6 = var15.getType().getDescriptionId();
               }
            } else {
               var12 = 1;
               var6 = var15.getName().getString();
            }
         } else if (var7 instanceof Target.OfSubLevel var8) {
            var12 = 3;
            SubLevelAccess var9 = SubLevels.containing(var2.level(), var8.plotPos());
            String var10 = var9 == null ? null : SubLevels.name(var9);
            var6 = var10 == null ? "" : var10;
         }

         if (var6.length() > 64) {
            var6 = var6.substring(0, 64);
         }

         var0.computeIfAbsent(var3, var0x -> new ArrayList<>())
            .add(
               new S2C.Flight(
                  var2.getUUID(),
                  var2.weapon().id(),
                  var2.flightPhase().ordinal(),
                  var2.etaTicks(),
                  var2.position(),
                  var2.aimPoint(),
                  var2.isNuclear(),
                  var12,
                  var6,
                  var2.targetLost()
               )
            );
         var1.computeIfAbsent(var3, var0x -> new ArrayList<>()).add(var5);
      }
   }
}
