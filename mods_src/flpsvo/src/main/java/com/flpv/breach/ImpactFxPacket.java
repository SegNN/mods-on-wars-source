package com.flpv.breach;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record ImpactFxPacket(
   double x,
   double y,
   double z,
   double normalX,
   double normalY,
   double normalZ,
   int materialId,
   boolean glassPane,
   boolean penetrationExit,
   boolean shotgunImpact,
   boolean highCaliberImpact,
   boolean armorPiercingImpact,
   boolean automaticImpact,
   boolean finalBreak
) {
   static void encode(ImpactFxPacket var0, FriendlyByteBuf var1) {
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeFloat((float)var0.normalX);
      var1.writeFloat((float)var0.normalY);
      var1.writeFloat((float)var0.normalZ);
      var1.writeVarInt(var0.materialId);
      var1.writeBoolean(var0.glassPane);
      var1.writeBoolean(var0.penetrationExit);
      var1.writeBoolean(var0.shotgunImpact);
      var1.writeBoolean(var0.highCaliberImpact);
      var1.writeBoolean(var0.armorPiercingImpact);
      var1.writeBoolean(var0.automaticImpact);
      var1.writeBoolean(var0.finalBreak);
   }

   static ImpactFxPacket decode(FriendlyByteBuf var0) {
      return new ImpactFxPacket(
         var0.readDouble(),
         var0.readDouble(),
         var0.readDouble(),
         var0.readFloat(),
         var0.readFloat(),
         var0.readFloat(),
         var0.readVarInt(),
         var0.readBoolean(),
         var0.readBoolean(),
         var0.readBoolean(),
         var0.readBoolean(),
         var0.readBoolean(),
         var0.readBoolean(),
         var0.readBoolean()
      );
   }

   static void handle(ImpactFxPacket var0, Supplier<Context> var1) {
      DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientImpactFxHandler.handle(var0));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
