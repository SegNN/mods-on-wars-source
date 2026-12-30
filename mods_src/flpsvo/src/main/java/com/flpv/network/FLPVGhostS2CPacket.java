package com.flpv.network;

import com.flpv.client.render.FLPVGhostClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVGhostS2CPacket(int type, int jobId, int ox, int oy, int oz, int sx, int sy, int sz, int placed, byte[] data) {
   public static final int FULL = 0;
   public static final int PROGRESS = 1;
   public static final int REMOVE = 2;
   public static final int CLEAR = 3;
   public static final int MAX_DATA = 900000;

   public static FLPVGhostS2CPacket progress(int var0, int var1) {
      return new FLPVGhostS2CPacket(1, var0, 0, 0, 0, 0, 0, 0, var1, new byte[0]);
   }

   public static FLPVGhostS2CPacket remove(int var0) {
      return new FLPVGhostS2CPacket(2, var0, 0, 0, 0, 0, 0, 0, 0, new byte[0]);
   }

   public static FLPVGhostS2CPacket clear() {
      return new FLPVGhostS2CPacket(3, 0, 0, 0, 0, 0, 0, 0, 0, new byte[0]);
   }

   public static void encode(FLPVGhostS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.type);
      var1.writeVarInt(var0.jobId);
      var1.writeInt(var0.ox);
      var1.writeInt(var0.oy);
      var1.writeInt(var0.oz);
      var1.writeVarInt(var0.sx);
      var1.writeVarInt(var0.sy);
      var1.writeVarInt(var0.sz);
      var1.writeVarInt(var0.placed);
      var1.writeByteArray(var0.data);
   }

   public static FLPVGhostS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVGhostS2CPacket(
         var0.readVarInt(),
         var0.readVarInt(),
         var0.readInt(),
         var0.readInt(),
         var0.readInt(),
         var0.readVarInt(),
         var0.readVarInt(),
         var0.readVarInt(),
         var0.readVarInt(),
         var0.readByteArray(901024)
      );
   }

   public static void handle(FLPVGhostS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVGhostClient.accept(var0)));
      var2.setPacketHandled(true);
   }
}
