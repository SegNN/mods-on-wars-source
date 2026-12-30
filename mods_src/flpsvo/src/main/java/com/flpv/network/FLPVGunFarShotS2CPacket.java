package com.flpv.network;

import com.flpv.client.sound.GunSounds;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVGunFarShotS2CPacket(int shooter, float x, float y, float z, ResourceLocation gun, boolean silenced, int range) {
   public static void encode(FLPVGunFarShotS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.shooter);
      var1.writeFloat(var0.x);
      var1.writeFloat(var0.y);
      var1.writeFloat(var0.z);
      var1.writeResourceLocation(var0.gun);
      var1.writeBoolean(var0.silenced);
      var1.writeVarInt(var0.range);
   }

   public static FLPVGunFarShotS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVGunFarShotS2CPacket(
         var0.readVarInt(), var0.readFloat(), var0.readFloat(), var0.readFloat(), var0.readResourceLocation(), var0.readBoolean(), var0.readVarInt()
      );
   }

   public static void handle(FLPVGunFarShotS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GunSounds.far(var0)));
      var2.setPacketHandled(true);
   }
}
