package com.fullfud.fullfud.common.entity;

import io.netty.buffer.ByteBuf;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;

public record Geran5RayTrace(Vec3 start, Vec3 end, Geran5RayTrace.Pose pose, int bulletNumber) {
   public static final int BYTE_SIZE = 89;

   public boolean valid() {
      return this.pose.valid()
         && Geran5HitGeometry.finite(this.start)
         && Geran5HitGeometry.finite(this.end)
         && this.start.distanceToSqr(this.end) > 1.0E-14
         && this.start.distanceToSqr(this.end) <= 1.0E8;
   }

   public UUID shotId(UUID gun) {
      return shotId(gun, this.bulletNumber);
   }

   public static UUID shotId(UUID gun, int number) {
      return UUID.nameUUIDFromBytes((gun + ":" + number).getBytes(StandardCharsets.UTF_8));
   }

   public void write(ByteBuf buffer) {
      buffer.writeInt(this.bulletNumber);
      writeVector(buffer, this.start);
      writeVector(buffer, this.end);
      writeVector(buffer, this.pose.position);
      buffer.writeFloat(this.pose.yaw);
      buffer.writeFloat(this.pose.pitch);
      buffer.writeFloat(this.pose.roll);
      buffer.writeByte(this.pose.variant);
   }

   public static Geran5RayTrace read(ByteBuf buffer) {
      int number = buffer.readInt();
      Vec3 start = readVector(buffer);
      Vec3 end = readVector(buffer);
      Vec3 position = readVector(buffer);
      return new Geran5RayTrace(
         start, end, new Geran5RayTrace.Pose(position, buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readUnsignedByte()), number
      );
   }

   private static void writeVector(ByteBuf buffer, Vec3 point) {
      buffer.writeDouble(point.x);
      buffer.writeDouble(point.y);
      buffer.writeDouble(point.z);
   }

   private static Vec3 readVector(ByteBuf buffer) {
      return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
   }

   public record Pose(Vec3 position, float yaw, float pitch, float roll, int variant) {
      public static Geran5RayTrace.Pose of(Geran5Entity entity) {
         return new Geran5RayTrace.Pose(
            entity.position(), entity.getYRot(), entity.getXRot(), entity.isOnLauncher() ? 0.0F : entity.getVisualRoll(1.0F), entity.getDamageVariant()
         );
      }

      public boolean valid() {
         return Geran5HitGeometry.finite(this.position)
            && Float.isFinite(this.yaw)
            && Float.isFinite(this.pitch)
            && Float.isFinite(this.roll)
            && this.variant >= 0
            && this.variant <= 4;
      }
   }
}
