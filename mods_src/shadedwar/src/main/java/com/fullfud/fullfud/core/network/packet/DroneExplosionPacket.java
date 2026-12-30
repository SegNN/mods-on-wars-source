package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.client.particle.DroneParticleManager;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record DroneExplosionPacket(
   double x,
   double y,
   double z,
   float normalX,
   float normalY,
   float normalZ,
   byte explosionType,
   byte materialType,
   float power,
   float dirX,
   float dirY,
   float dirZ
) {
   public static final byte TYPE_FPV_STANDARD = 0;
   public static final byte TYPE_FPV_STRIKE = 1;
   public static final byte TYPE_SHAHED = 2;
   public static final byte TYPE_FLAMINGO = 3;
   public static final byte TYPE_GERAN5 = 4;
   public static final byte TYPE_RPG26 = 5;
   public static final byte MAT_GENERIC = 0;
   public static final byte MAT_DIRT = 1;
   public static final byte MAT_SAND = 2;
   public static final byte MAT_STONE = 3;
   public static final byte MAT_WATER = 4;
   public static final byte MAT_WOOD = 5;

   public DroneExplosionPacket(double x, double y, double z, float normalX, float normalY, float normalZ, byte explosionType, byte materialType, float power) {
      this(x, y, z, normalX, normalY, normalZ, explosionType, materialType, power, 0.0F, 0.0F, 0.0F);
   }

   public static DroneExplosionPacket decode(FriendlyByteBuf buffer) {
      double x = buffer.readDouble();
      double y = buffer.readDouble();
      double z = buffer.readDouble();
      float nx = buffer.readFloat();
      float ny = buffer.readFloat();
      float nz = buffer.readFloat();
      byte expType = buffer.readByte();
      byte matType = buffer.readByte();
      float p = buffer.readFloat();
      return buffer.readableBytes() >= 12
         ? new DroneExplosionPacket(x, y, z, nx, ny, nz, expType, matType, p, buffer.readFloat(), buffer.readFloat(), buffer.readFloat())
         : new DroneExplosionPacket(x, y, z, nx, ny, nz, expType, matType, p);
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeDouble(this.x);
      buffer.writeDouble(this.y);
      buffer.writeDouble(this.z);
      buffer.writeFloat(this.normalX);
      buffer.writeFloat(this.normalY);
      buffer.writeFloat(this.normalZ);
      buffer.writeByte(this.explosionType);
      buffer.writeByte(this.materialType);
      buffer.writeFloat(this.power);
      buffer.writeFloat(this.dirX);
      buffer.writeFloat(this.dirY);
      buffer.writeFloat(this.dirZ);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      if (!context.getDirection().getReceptionSide().isClient()) {
         context.setPacketHandled(true);
      } else {
         context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DroneParticleManager.handleExplosionPacket(this)));
         context.setPacketHandled(true);
      }
   }
}
