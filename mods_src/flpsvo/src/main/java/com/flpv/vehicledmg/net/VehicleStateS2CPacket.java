package com.flpv.vehicledmg.net;

import com.flpv.client.vehicledmg.VehicleDamageClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record VehicleStateS2CPacket(
   int entityId,
   byte stage,
   short healthPermille,
   byte smoke,
   byte fire,
   byte darken,
   byte flags,
   int wreckAgeSec,
   byte power,
   short smokeX,
   short smokeY,
   short smokeZ
) {
   public static final int FLAG_DESTROYED = 1;
   public static final int FLAG_ENGINE_DEAD = 2;
   public static final int FLAG_WEAPON_JAMMED = 4;

   public static void encode(VehicleStateS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.entityId);
      var1.writeByte(var0.stage);
      var1.writeShort(var0.healthPermille);
      var1.writeByte(var0.smoke);
      var1.writeByte(var0.fire);
      var1.writeByte(var0.darken);
      var1.writeByte(var0.flags);
      var1.writeVarInt(var0.wreckAgeSec + 1);
      var1.writeByte(var0.power);
      var1.writeShort(var0.smokeX);
      var1.writeShort(var0.smokeY);
      var1.writeShort(var0.smokeZ);
   }

   public static VehicleStateS2CPacket decode(FriendlyByteBuf var0) {
      return new VehicleStateS2CPacket(
         var0.readVarInt(),
         var0.readByte(),
         var0.readShort(),
         var0.readByte(),
         var0.readByte(),
         var0.readByte(),
         var0.readByte(),
         var0.readVarInt() - 1,
         var0.readByte(),
         var0.readShort(),
         var0.readShort(),
         var0.readShort()
      );
   }

   public static void handle(VehicleStateS2CPacket var0, Supplier<Context> var1) {
      ((Context)var1.get()).enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> VehicleDamageClient.accept(var0)));
      ((Context)var1.get()).setPacketHandled(true);
   }

   public boolean destroyed() {
      return (this.flags & 1) != 0;
   }
}
