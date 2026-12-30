package com.fullfud.fullfud.core.network.packet;

import com.fullfud.fullfud.client.Fp5GhostClientHandler;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record Fp5GhostUpdatePacket(
   UUID id,
   double x,
   double y,
   double z,
   float yaw,
   float pitch,
   float roll,
   boolean onLauncher,
   boolean launched,
   boolean booster,
   boolean removed,
   int damageHits,
   boolean geran5,
   int damageVariant
) {
   public Fp5GhostUpdatePacket(
      UUID id,
      double x,
      double y,
      double z,
      float yaw,
      float pitch,
      float roll,
      boolean onLauncher,
      boolean launched,
      boolean booster,
      boolean removed,
      int damageHits,
      boolean geran5
   ) {
      this(id, x, y, z, yaw, pitch, roll, onLauncher, launched, booster, removed, damageHits, geran5, damageHits > 0 ? 1 : 0);
   }

   public Fp5GhostUpdatePacket(
      UUID id,
      double x,
      double y,
      double z,
      float yaw,
      float pitch,
      float roll,
      boolean onLauncher,
      boolean launched,
      boolean booster,
      boolean removed,
      int damageHits
   ) {
      this(id, x, y, z, yaw, pitch, roll, onLauncher, launched, booster, removed, damageHits, false);
   }

   public static Fp5GhostUpdatePacket decode(FriendlyByteBuf buffer) {
      UUID id = buffer.readUUID();
      double x = buffer.readDouble();
      double y = buffer.readDouble();
      double z = buffer.readDouble();
      float yaw = buffer.readFloat();
      float pitch = buffer.readFloat();
      float roll = buffer.readFloat();
      boolean onLauncher = buffer.readBoolean();
      boolean launched = buffer.readBoolean();
      boolean booster = buffer.readBoolean();
      boolean removed = buffer.readBoolean();
      int damageHits = buffer.readUnsignedByte();
      return new Fp5GhostUpdatePacket(
         id, x, y, z, yaw, pitch, roll, onLauncher, launched, booster, removed, damageHits, buffer.readBoolean(), buffer.readUnsignedByte()
      );
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.id);
      buffer.writeDouble(this.x);
      buffer.writeDouble(this.y);
      buffer.writeDouble(this.z);
      buffer.writeFloat(this.yaw);
      buffer.writeFloat(this.pitch);
      buffer.writeFloat(this.roll);
      buffer.writeBoolean(this.onLauncher);
      buffer.writeBoolean(this.launched);
      buffer.writeBoolean(this.booster);
      buffer.writeBoolean(this.removed);
      buffer.writeByte(this.damageHits);
      buffer.writeBoolean(this.geran5);
      buffer.writeByte(this.damageVariant);
   }

   public void handle(Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      if (context.getDirection().getReceptionSide().isClient()) {
         context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Fp5GhostClientHandler.handle(this)));
      }

      context.setPacketHandled(true);
   }
}
