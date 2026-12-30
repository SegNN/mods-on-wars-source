package com.flpv.network;

import com.flpv.client.gui.economy.FLPVMiningScreen;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVOreMineStartS2CPacket(int sessionId, String title, String blockId, int durationMs, float zone, int strikes, int game, int bonus, float[] data) {
   private static final int MAX_DATA = 64;

   public FLPVOreMineStartS2CPacket(int var1, String var2, String var3, int var4, float var5, int var6) {
      this(var1, var2, var3, var4, var5, var6, 0, 1, new float[0]);
   }

   public static void encode(FLPVOreMineStartS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.sessionId);
      var1.writeUtf(var0.title, 64);
      var1.writeUtf(var0.blockId, 96);
      var1.writeVarInt(var0.durationMs);
      var1.writeFloat(var0.zone);
      var1.writeVarInt(var0.strikes);
      var1.writeByte(var0.game);
      var1.writeByte(var0.bonus);
      float[] var2 = var0.data == null ? new float[0] : var0.data;
      int var3 = Math.min(64, var2.length);
      var1.writeVarInt(var3);

      for (int var4 = 0; var4 < var3; var4++) {
         var1.writeFloat(var2[var4]);
      }
   }

   public static FLPVOreMineStartS2CPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      String var2 = var0.readUtf(64);
      String var3 = var0.readUtf(96);
      int var4 = var0.readVarInt();
      float var5 = var0.readFloat();
      int var6 = var0.readVarInt();
      byte var7 = 0;
      byte var8 = 1;
      float[] var9 = new float[0];
      if (var0.isReadable()) {
         var7 = var0.readByte();
         var8 = var0.readByte();
         int var10 = Math.min(64, Math.max(0, var0.readVarInt()));
         var9 = new float[var10];

         for (int var11 = 0; var11 < var10; var11++) {
            var9[var11] = var0.readFloat();
         }
      }

      return new FLPVOreMineStartS2CPacket(var1, var2, var3, var4, var5, var6, var7, var8, var9);
   }

   public static void handle(FLPVOreMineStartS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVMiningScreen.open(var0)));
      var2.setPacketHandled(true);
   }
}
