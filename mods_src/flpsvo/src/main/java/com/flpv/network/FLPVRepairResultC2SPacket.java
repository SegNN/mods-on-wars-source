package com.flpv.network;

import com.flpv.economy.FLPVFactoryPlant;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVRepairResultC2SPacket(int sessionId, int attempt, boolean success, int[] answer) {
   public static void encode(FLPVRepairResultC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.sessionId);
      var1.writeVarInt(var0.attempt);
      var1.writeBoolean(var0.success);
      int var2 = var0.answer == null ? 0 : Math.min(6, var0.answer.length);
      var1.writeVarInt(var2);

      for (int var3 = 0; var3 < var2; var3++) {
         var1.writeVarInt(var0.answer[var3]);
      }
   }

   public static FLPVRepairResultC2SPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      int var2 = var0.readVarInt();
      boolean var3 = var0.readBoolean();
      int var4 = Math.max(0, Math.min(6, var0.readVarInt()));
      int[] var5 = new int[var4];

      for (int var6 = 0; var6 < var4; var6++) {
         var5[var6] = var0.readVarInt();
      }

      return new FLPVRepairResultC2SPacket(var1, var2, var3, var5);
   }

   public static void handle(FLPVRepairResultC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null) {
            FLPVFactoryPlant.repairResult(var2x, var0.sessionId, var0.attempt, var0.success, var0.answer);
         }
      });
      var2.setPacketHandled(true);
   }
}
