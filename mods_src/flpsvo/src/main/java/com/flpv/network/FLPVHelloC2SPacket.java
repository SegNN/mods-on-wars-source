package com.flpv.network;

import com.flpv.FLPV;
import com.flpv.economy.FLPVMiningGames;
import com.flpv.economy.FLPVWeaponAssembly;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVHelloC2SPacket(int revision) {
   public static void encode(FLPVHelloC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.revision);
   }

   public static FLPVHelloC2SPacket decode(FriendlyByteBuf var0) {
      return new FLPVHelloC2SPacket(var0.readVarInt());
   }

   public static void handle(FLPVHelloC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> {
            ServerPlayer var2x = var2.getSender();
            if (var2x != null) {
               FLPVWeaponAssembly.noteClient(var2x.getUUID(), var0.revision);
               FLPVMiningGames.noteClient(var2x.getUUID(), var0.revision);
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var2x), new FLPVHelloS2CPacket(20261228));
               if (var0.revision != 20261228) {
                  FLPV.LOGGER
                     .warn("[FLPV] {} joined with mod revision {} but the server runs {}", new Object[]{var2x.getGameProfile().getName(), var0.revision, 20261228});
                  var2x.sendSystemMessage(Component.literal("§c[FLPV] Версия мода у вас (" + var0.revision + ") не совпадает с серверной (20261228). Обновите мод."));
               }
            }
         }
      );
      var2.setPacketHandled(true);
   }
}
