package com.flpv.network;

import com.flpv.client.FLPVTitleScreen;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record OpenCaseResponsePacket(
   String rolledItemName, String rarityName, String typeName, String patchId, String knifeId, int durationDays, String caseName
) {
   public static void encode(OpenCaseResponsePacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.rolledItemName());
      var1.writeUtf(var0.rarityName());
      var1.writeUtf(var0.typeName());
      var1.writeUtf(var0.patchId() == null ? "" : var0.patchId());
      var1.writeUtf(var0.knifeId() == null ? "" : var0.knifeId());
      var1.writeInt(var0.durationDays());
      var1.writeUtf(var0.caseName());
   }

   public static OpenCaseResponsePacket decode(FriendlyByteBuf var0) {
      String var1 = var0.readUtf();
      String var2 = var0.readUtf();
      String var3 = var0.readUtf();
      String var4 = var0.readUtf();
      if (var4.isEmpty()) {
         var4 = null;
      }

      String var5 = var0.readUtf();
      if (var5.isEmpty()) {
         var5 = null;
      }

      int var6 = var0.readInt();
      String var7 = var0.readUtf();
      return new OpenCaseResponsePacket(var1, var2, var3, var4, var5, var6, var7);
   }

   public static void handle(OpenCaseResponsePacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> DistExecutor.safeRunWhenOn(
            Dist.CLIENT,
            () -> () -> FLPVTitleScreen.handleOpenCaseResponse(
               var0.rolledItemName(), var0.rarityName(), var0.typeName(), var0.patchId(), var0.knifeId(), var0.durationDays(), var0.caseName()
            )
         )
      );
      var2.setPacketHandled(true);
   }
}
