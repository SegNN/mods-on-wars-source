package com.flpv.ragdoll.server;

import com.flpv.data.FLPVTeam;
import com.flpv.knock.FLPVKnockState;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.KnockSyncPacket;
import com.flpv.ragdoll.entity.RagdollEntity;
import com.flpv.ragdoll.net.FLPVRagdollReviveProgressPacket;
import com.flpv.server.FLPVTeams;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "flpv"
)
public final class PlayerRagdolls {
   private static final Map<UUID, Integer> REVIVE_HOLD_TICKS = new ConcurrentHashMap<>();
   private static final Map<UUID, UUID> ACTIVE_REVIVERS = new ConcurrentHashMap<>();
   public static final int REVIVE_REQUIRED_TICKS = 80;

   private PlayerRagdolls() {
   }

   public static RagdollEntity knockDown(ServerPlayer var0, int var1) {
      return null;
   }

   public static void standUp(ServerPlayer var0) {
      if (var0 != null) {
         var0.noPhysics = false;
         var0.setPose(Pose.STANDING);
         FLPVKnockState.setKnocked(var0.getUUID(), false);
         FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new KnockSyncPacket(var0.getUUID(), false, 0L));
      }
   }

   public static boolean releaseAsCorpse(ServerPlayer var0) {
      return false;
   }

   public static boolean isDown(ServerPlayer var0) {
      return false;
   }

   @Nullable
   public static RagdollEntity bodyOf(@Nullable ServerPlayer var0) {
      return var0 != null && var0.getVehicle() instanceof RagdollEntity var1 ? var1 : null;
   }

   public static void handleReviveTick(ServerPlayer var0, RagdollEntity var1) {
      if (var0 != null && var1 != null && var1.isKnockedLiving()) {
         if (var0.distanceToSqr(var1) > 16.0) {
            handleReviveCancel(var0, var1);
         } else {
            if (var1.getFirstPassenger() instanceof ServerPlayer var2) {
               UUID var10 = var2.getUUID();
               int var4 = REVIVE_HOLD_TICKS.getOrDefault(var10, 0) + 1;
               REVIVE_HOLD_TICKS.put(var10, var4);
               ACTIVE_REVIVERS.put(var0.getUUID(), var10);
               float var5 = var4 / 80.0F;
               FLPVNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> var1), new FLPVRagdollReviveProgressPacket(var1.getId(), var5));
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVRagdollReviveProgressPacket(var1.getId(), var5));
               if (var4 >= 80) {
                  REVIVE_HOLD_TICKS.remove(var10);
                  ACTIVE_REVIVERS.remove(var0.getUUID());
                  standUp(var2);
                  FLPVTeam var6 = FLPVTeams.teamOf(var0);
                  String var7 = "§aИгрок " + var0.getGameProfile().getName() + " поднял " + var2.getGameProfile().getName() + "!";

                  for (ServerPlayer var9 : var0.server.getPlayerList().getPlayers()) {
                     if (FLPVTeams.teamOf(var9) == var6) {
                        var9.displayClientMessage(Component.literal(var7), false);
                     }
                  }
               }
            }
         }
      }
   }

   public static void handleReviveCancel(ServerPlayer var0, RagdollEntity var1) {
      if (var0 != null) {
         UUID var2 = ACTIVE_REVIVERS.remove(var0.getUUID());
         if (var2 != null) {
            REVIVE_HOLD_TICKS.remove(var2);
            if (var1 != null) {
               FLPVNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> var1), new FLPVRagdollReviveProgressPacket(var1.getId(), -1.0F));
            }

            FLPVNetwork.CHANNEL
               .send(PacketDistributor.PLAYER.with(() -> var0), new FLPVRagdollReviveProgressPacket(var1 != null ? var1.getId() : -1, -1.0F));
         }
      }
   }

   @SubscribeEvent
   public static void onDismount(EntityMountEvent var0) {
      if (var0.isDismounting()
         && var0.getEntityMounting() instanceof ServerPlayer var1
         && var0.getEntityBeingMounted() instanceof RagdollEntity
         && isDown(var1)) {
         var0.setCanceled(true);
      }
   }
}
