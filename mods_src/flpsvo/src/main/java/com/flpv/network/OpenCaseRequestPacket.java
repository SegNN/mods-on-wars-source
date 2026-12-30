package com.flpv.network;

import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVCaseOpener;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record OpenCaseRequestPacket(String caseName) {
   private static final int MAX_CASE_NAME_LENGTH = 96;
   private static final Map<UUID, Long> LAST_OPEN = new ConcurrentHashMap<>();

   public static void encode(OpenCaseRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.caseName(), 96);
   }

   public static OpenCaseRequestPacket decode(FriendlyByteBuf var0) {
      return new OpenCaseRequestPacket(var0.readUtf(96));
   }

   public static void handle(OpenCaseRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
            long var3 = System.currentTimeMillis();
            Long var5 = LAST_OPEN.get(var2x.getUUID());
            if (var5 != null && var3 - var5 < 500L) {
               return;
            }

            LAST_OPEN.put(var2x.getUUID(), var3);
            FLPVCaseOpener.handleOpenCase(var2x, var0.caseName());
         }
      });
      var2.setPacketHandled(true);
   }
}
