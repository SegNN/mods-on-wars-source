package com.flpv.network;

import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVOnboarding;
import com.flpv.server.interaction.FLPVRecruiterSessions;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVTeleportBasePacket() {
   public static void encode(FLPVTeleportBasePacket var0, FriendlyByteBuf var1) {
   }

   public static FLPVTeleportBasePacket decode(FriendlyByteBuf var0) {
      return new FLPVTeleportBasePacket();
   }

   public static void handle(FLPVTeleportBasePacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var1x = var2.getSender();
         if (var1x != null && var1x.isAlive()) {
            if (FLPVAuthStorage.isAuthenticated(var1x.getUUID())) {
               if (!FLPVRecruiterSessions.consumeTeleport(var1x)) {
                  var1x.sendSystemMessage(Component.literal("§c[Штаб] Телепортация на базу доступна только после оформления документов у вербовщика."));
               } else {
                  FLPVOnboarding.sendToBase(var1x);
               }
            }
         }
      });
      var2.setPacketHandled(true);
   }
}
