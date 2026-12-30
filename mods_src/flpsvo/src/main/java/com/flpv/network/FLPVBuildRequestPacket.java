package com.flpv.network;

import com.flpv.data.FLPVStructures;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVBuild;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVBuildRequestPacket(String locationKey, int structureOrdinal, double x, double y, double z, float rotation, int tentX, int tentY, int tentZ) {
   private static final int MAX_LOCATION_KEY_LENGTH = 24;
   private static final int NO_TENT_Y = Integer.MIN_VALUE;

   public FLPVBuildRequestPacket(String var1, int var2) {
      this(var1, var2, Double.NaN, Double.NaN, Double.NaN, 0.0F, 0, Integer.MIN_VALUE, 0);
   }

   public FLPVBuildRequestPacket(String var1, int var2, double var3, double var5, double var7, float var9) {
      this(var1, var2, var3, var5, var7, var9, 0, Integer.MIN_VALUE, 0);
   }

   public boolean hasTentPos() {
      return this.tentY != Integer.MIN_VALUE;
   }

   public static void encode(FLPVBuildRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.locationKey, 24);
      var1.writeVarInt(var0.structureOrdinal);
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeFloat(var0.rotation);
      var1.writeInt(var0.tentX);
      var1.writeInt(var0.tentY);
      var1.writeInt(var0.tentZ);
   }

   public static FLPVBuildRequestPacket decode(FriendlyByteBuf var0) {
      String var1 = var0.readUtf(24);
      int var2 = var0.readVarInt();
      if (var0.readableBytes() < 28) {
         return new FLPVBuildRequestPacket(var1, var2);
      } else {
         double var3 = var0.readDouble();
         double var5 = var0.readDouble();
         double var7 = var0.readDouble();
         float var9 = var0.readFloat();
         return var0.readableBytes() < 12
            ? new FLPVBuildRequestPacket(var1, var2, var3, var5, var7, var9)
            : new FLPVBuildRequestPacket(var1, var2, var3, var5, var7, var9, var0.readInt(), var0.readInt(), var0.readInt());
      }
   }

   public static void handle(FLPVBuildRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
            FLPVStructures[] var3 = FLPVStructures.values();
            int var4 = var0.structureOrdinal;
            if (var4 >= 0 && var4 < var3.length) {
               FLPVStructures var5 = var3[var4];
               if (!var0.hasTentPos()) {
                  sendResult(var2x, new FLPVBuildResultPacket(false, var4, "Палатка строительства не найдена."));
               } else {
                  BlockPos var6 = new BlockPos(var0.tentX, var0.tentY, var0.tentZ);
                  if (Double.isFinite(var0.x) && Double.isFinite(var0.y) && Double.isFinite(var0.z)) {
                     FLPVBuild.PlacementResult var7 = FLPVBuild.purchaseAndPlace(var2x, var0.locationKey, var5, var0.x, var0.y, var0.z, var0.rotation, var6);
                     sendResult(var2x, new FLPVBuildResultPacket(var7.success(), var4, var7.message()));
                  } else {
                     FLPVBuild.purchaseFromTent(var2x, var0.locationKey, var5, var6);
                  }
               }
            }
         }
      });
      var2.setPacketHandled(true);
   }

   private static void sendResult(ServerPlayer var0, FLPVBuildResultPacket var1) {
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), var1);
   }
}
