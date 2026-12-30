package com.flpv.breach;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record ArmorHitFxPacket(
   double x,
   double y,
   double z,
   double normalX,
   double normalY,
   double normalZ,
   int targetId,
   boolean highCaliber,
   boolean armorPiercing,
   boolean weakCaliber,
   boolean helmetHit,
   boolean vehicleHit,
   boolean deflected
) {
   static void encode(ArmorHitFxPacket var0, FriendlyByteBuf var1) {
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeFloat((float)var0.normalX);
      var1.writeFloat((float)var0.normalY);
      var1.writeFloat((float)var0.normalZ);
      var1.writeVarInt(var0.targetId);
      var1.writeBoolean(var0.highCaliber);
      var1.writeBoolean(var0.armorPiercing);
      var1.writeBoolean(var0.weakCaliber);
      var1.writeBoolean(var0.helmetHit);
      var1.writeBoolean(var0.vehicleHit);
      var1.writeBoolean(var0.deflected);
   }

   static ArmorHitFxPacket decode(FriendlyByteBuf var0) {
      return new ArmorHitFxPacket(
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
         var0.readBoolean()
      );
   }

   static void handle(ArmorHitFxPacket var0, Supplier<Context> var1) {
      DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientArmorHitFxHandler.handle(var0));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
