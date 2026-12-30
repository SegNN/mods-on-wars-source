package com.flpv.breach;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record BloodHitFxPacket(
   double x,
   double y,
   double z,
   double dirX,
   double dirY,
   double dirZ,
   int targetId,
   boolean highCaliber,
   boolean shotgun,
   boolean armorPiercing,
   boolean armored,
   boolean helmetHit,
   float armorReduction,
   float damageAmount
) {
   static void encode(BloodHitFxPacket var0, FriendlyByteBuf var1) {
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeFloat((float)var0.dirX);
      var1.writeFloat((float)var0.dirY);
      var1.writeFloat((float)var0.dirZ);
      var1.writeVarInt(var0.targetId);
      var1.writeBoolean(var0.highCaliber);
      var1.writeBoolean(var0.shotgun);
      var1.writeBoolean(var0.armorPiercing);
      var1.writeBoolean(var0.armored);
      var1.writeBoolean(var0.helmetHit);
      var1.writeFloat(var0.armorReduction);
      var1.writeFloat(var0.damageAmount);
   }

   static BloodHitFxPacket decode(FriendlyByteBuf var0) {
      return new BloodHitFxPacket(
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
         var0.readFloat(),
         var0.readFloat()
      );
   }

   static void handle(BloodHitFxPacket var0, Supplier<Context> var1) {
      DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientBloodHitFxHandler.handle(var0));
      ((Context)var1.get()).setPacketHandled(true);
   }
}
