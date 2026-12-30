package com.flpv.network;

import com.flpv.client.DeathVeil;
import com.flpv.client.FLPVClientData;
import com.flpv.knock.FLPVKnockState;
import com.flpv.server.combat.FLPVDeathCause;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record RespawnCooldownSyncPacket(long remainingMs, FLPVDeathCause.Cause cause, boolean died) {
   public static void encode(RespawnCooldownSyncPacket var0, FriendlyByteBuf var1) {
      var1.writeLong(var0.remainingMs);
      var0.cause.write(var1);
      var1.writeBoolean(var0.died);
   }

   public static RespawnCooldownSyncPacket decode(FriendlyByteBuf var0) {
      long var1 = var0.readLong();
      return !var0.isReadable()
         ? new RespawnCooldownSyncPacket(var1, FLPVDeathCause.Cause.NONE, true)
         : new RespawnCooldownSyncPacket(var1, FLPVDeathCause.Cause.read(var0), var0.readBoolean());
   }

   public static void handle(RespawnCooldownSyncPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> RespawnCooldownSyncPacket.ClientHandler.handle(var0)));
      var2.setPacketHandled(true);
   }

   private static final class ClientHandler {
      static void handle(RespawnCooldownSyncPacket var0) {
         FLPVClientData.setCooldownEndMs(System.currentTimeMillis() + var0.remainingMs());
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null) {
            FLPVClientData.setPlayerKnocked(var1.player.getUUID(), false, 0L);
            FLPVKnockState.setKnocked(var1.player.getUUID(), false);
            FLPVClientData.awaitingDeployAfterDeath = true;
            if (var1.player.isSpectator()) {
               var1.setCameraEntity(var1.player);
            }

            DeathVeil.begin(var0.cause(), var0.died());
         }
      }
   }
}
