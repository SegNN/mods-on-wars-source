package com.flpv.data;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

public record AirstrikeTrack(
   int id,
   double startX,
   double startY,
   double startZ,
   double targetX,
   double targetY,
   double targetZ,
   float radius,
   int totalTicks,
   int elapsedTicks,
   String owner,
   int teamId
) {
   public Vec3 start() {
      return new Vec3(this.startX, this.startY, this.startZ);
   }

   public Vec3 target() {
      return new Vec3(this.targetX, this.targetY, this.targetZ);
   }

   public float secondsLeft() {
      return Math.max(0.0F, (this.totalTicks - this.elapsedTicks) / 20.0F);
   }

   public boolean isImpacted() {
      return this.elapsedTicks >= this.totalTicks;
   }

   public int impactSecondsRemaining() {
      return Math.max(0, (this.totalTicks + 300 - this.elapsedTicks) / 20);
   }

   public AirstrikeTrajectory trajectory() {
      return new AirstrikeTrajectory(this.start(), this.target(), this.totalTicks, this.teamId == FLPVTeam.BLUE.ordinal());
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeVarInt(this.id);
      var1.writeDouble(this.startX);
      var1.writeDouble(this.startY);
      var1.writeDouble(this.startZ);
      var1.writeDouble(this.targetX);
      var1.writeDouble(this.targetY);
      var1.writeDouble(this.targetZ);
      var1.writeFloat(this.radius);
      var1.writeVarInt(this.totalTicks);
      var1.writeVarInt(this.elapsedTicks);
      var1.writeUtf(this.owner, 64);
      var1.writeVarInt(this.teamId);
   }

   public static AirstrikeTrack decode(FriendlyByteBuf var0) {
      return new AirstrikeTrack(
         var0.readVarInt(),
         var0.readDouble(),
         var0.readDouble(),
         var0.readDouble(),
         var0.readDouble(),
         var0.readDouble(),
         var0.readDouble(),
         var0.readFloat(),
         var0.readVarInt(),
         var0.readVarInt(),
         var0.readUtf(64),
         var0.readVarInt()
      );
   }
}
