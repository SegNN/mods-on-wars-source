package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVVehicleResupplyResultPacket(
   boolean success, boolean started, int durationTicks, String message, int fuelPct, int mainPct, int specPct, int readinessPct
) {
   public static void encode(FLPVVehicleResupplyResultPacket var0, FriendlyByteBuf var1) {
      var1.writeBoolean(var0.success);
      var1.writeBoolean(var0.started);
      var1.writeInt(var0.durationTicks);
      var1.writeUtf(var0.message != null ? var0.message : "", 256);
      var1.writeInt(var0.fuelPct);
      var1.writeInt(var0.mainPct);
      var1.writeInt(var0.specPct);
      var1.writeInt(var0.readinessPct);
   }

   public static FLPVVehicleResupplyResultPacket decode(FriendlyByteBuf var0) {
      return new FLPVVehicleResupplyResultPacket(
         var0.readBoolean(), var0.readBoolean(), var0.readInt(), var0.readUtf(256), var0.readInt(), var0.readInt(), var0.readInt(), var0.readInt()
      );
   }

   public static void handle(FLPVVehicleResupplyResultPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FLPVClientData.handleVehicleResupplyResult(var0)));
      var2.setPacketHandled(true);
   }
}
