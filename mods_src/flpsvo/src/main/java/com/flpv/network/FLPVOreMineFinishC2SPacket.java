package com.flpv.network;

import com.flpv.economy.FLPVOreNodes;
import com.flpv.server.FLPVAuthStorage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVOreMineFinishC2SPacket(int sessionId, int kind, int clientMs, int x, int y, int extra, int[] pts) {
   public FLPVOreMineFinishC2SPacket(int var1, int var2, int var3) {
      this(var1, var2, var3, 0, 0, 0, new int[0]);
   }

   public static void encode(FLPVOreMineFinishC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.sessionId);
      var1.writeByte(var0.kind);
      var1.writeVarInt(Math.max(0, var0.clientMs));
      var1.writeVarInt(Math.max(0, var0.x));
      var1.writeVarInt(Math.max(0, var0.y));
      var1.writeVarInt(Math.max(0, var0.extra));
      int[] var2 = var0.pts == null ? new int[0] : var0.pts;
      int var3 = Math.min(80, var2.length);
      var1.writeVarInt(var3);

      for (int var4 = 0; var4 < var3; var4++) {
         var1.writeVarInt(Math.max(0, var2[var4]));
      }
   }

   public static FLPVOreMineFinishC2SPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      byte var2 = var0.readByte();
      int var3 = var0.readVarInt();
      int var4 = 0;
      int var5 = 0;
      int var6 = 0;
      int[] var7 = new int[0];
      if (var0.isReadable()) {
         var4 = var0.readVarInt();
         var5 = var0.readVarInt();
         var6 = var0.readVarInt();
         int var8 = Math.min(80, Math.max(0, var0.readVarInt()));
         var7 = new int[var8];

         for (int var9 = 0; var9 < var8; var9++) {
            var7[var9] = var0.readVarInt();
         }
      }

      return new FLPVOreMineFinishC2SPacket(var1, var2, var3, var4, var5, var6, var7);
   }

   public static void handle(FLPVOreMineFinishC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
            if (FLPVPacketLimiter.allow(var2x, "OreMine", 30.0, 60.0)) {
               FLPVOreNodes.inputEx(var2x, var0.sessionId, var0.kind, var0.clientMs, var0.x, var0.y, var0.extra, var0.pts);
            }
         }
      });
      var2.setPacketHandled(true);
   }
}
