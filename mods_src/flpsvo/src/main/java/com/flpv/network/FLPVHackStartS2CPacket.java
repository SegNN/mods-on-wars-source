package com.flpv.network;

import com.flpv.client.gui.economy.FLPVHackScreen;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVHackStartS2CPacket(
   boolean update,
   int sessionId,
   int crateId,
   int rounds,
   int lives,
   float speed,
   float startWidth,
   float shrink,
   float minWidth,
   float growth,
   boolean enemy,
   int status,
   int seq,
   int round,
   int livesLeft,
   int roundStartMs,
   float zoneCenter,
   float startAngle,
   int direction
) {
   public static FLPVHackStartS2CPacket start(
      int var0, int var1, int var2, int var3, float var4, float var5, float var6, float var7, float var8, boolean var9, float var10, float var11, int var12
   ) {
      return new FLPVHackStartS2CPacket(false, var0, var1, var2, var3, var4, var5, var6, var7, var8, var9, 0, 0, 0, var3, 0, var10, var11, var12);
   }

   public static FLPVHackStartS2CPacket state(int var0, int var1, int var2, int var3, int var4, int var5, float var6, float var7, int var8) {
      return new FLPVHackStartS2CPacket(true, var0, 0, 0, 0, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false, var1, var2, var3, var4, var5, var6, var7, var8);
   }

   public static void encode(FLPVHackStartS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.update);
      var1.writeVarInt(var0.sessionId);
      if (!var0.update) {
         var1.writeVarInt(var0.crateId);
         var1.writeVarInt(var0.rounds);
         var1.writeVarInt(var0.lives);
         var1.writeFloat(var0.speed);
         var1.writeFloat(var0.startWidth);
         var1.writeFloat(var0.shrink);
         var1.writeFloat(var0.minWidth);
         var1.writeFloat(var0.growth);
         var1.writeBoolean(var0.enemy);
      } else {
         var1.writeByte(var0.status);
         var1.writeVarInt(var0.seq);
         var1.writeVarInt(var0.round);
         var1.writeVarInt(var0.livesLeft);
         var1.writeVarInt(var0.roundStartMs);
      }

      var1.writeFloat(var0.zoneCenter);
      var1.writeFloat(var0.startAngle);
      var1.writeByte(var0.direction);
   }

   public static FLPVHackStartS2CPacket decode(FriendlyByteBuf var0) {
      boolean var1 = var0.readBoolean();
      int var2 = var0.readVarInt();
      if (!var1) {
         int var15 = var0.readVarInt();
         int var16 = var0.readVarInt();
         int var17 = var0.readVarInt();
         float var18 = var0.readFloat();
         float var19 = var0.readFloat();
         float var20 = var0.readFloat();
         float var21 = var0.readFloat();
         float var22 = var0.readFloat();
         boolean var11 = var0.readBoolean();
         float var12 = var0.readFloat();
         float var13 = var0.readFloat();
         byte var14 = var0.readByte();
         return start(var2, var15, var16, var17, var18, var19, var20, var21, var22, var11, var12, var13, var14);
      } else {
         byte var3 = var0.readByte();
         int var4 = var0.readVarInt();
         int var5 = var0.readVarInt();
         int var6 = var0.readVarInt();
         int var7 = var0.readVarInt();
         float var8 = var0.readFloat();
         float var9 = var0.readFloat();
         byte var10 = var0.readByte();
         return state(var2, var3, var4, var5, var6, var7, var8, var9, var10);
      }
   }

   public static void handle(FLPVHackStartS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         if (var0.update) {
            FLPVHackScreen.serverState(var0);
         } else {
            FLPVHackScreen.open(var0);
         }
      }));
      var2.setPacketHandled(true);
   }
}
