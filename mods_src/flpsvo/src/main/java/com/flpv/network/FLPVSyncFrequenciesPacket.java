package com.flpv.network;

import com.flpv.config.WalkieTalkieFrequencyManager;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVSyncFrequenciesPacket(double redBase, double blueBase) {
   public static void encode(FLPVSyncFrequenciesPacket var0, FriendlyByteBuf var1) {
      var1.writeDouble(var0.redBase);
      var1.writeDouble(var0.blueBase);
   }

   public static FLPVSyncFrequenciesPacket decode(FriendlyByteBuf var0) {
      return new FLPVSyncFrequenciesPacket(var0.readDouble(), var0.readDouble());
   }

   public static void handle(FLPVSyncFrequenciesPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
         WalkieTalkieFrequencyManager.redBase = var0.redBase;
         WalkieTalkieFrequencyManager.blueBase = var0.blueBase;
      }));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
