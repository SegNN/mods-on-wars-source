package com.flpv.ragdoll.net;

import com.flpv.ragdoll.client.ClientRagdollPoses;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public final class FLPVRagdollPosePacket {
   public static final int EXPECTED_LENGTH = 42;
   private final int entityId;
   private final Vec3 origin;
   private final float[] bones;

   public FLPVRagdollPosePacket(int var1, Vec3 var2, float[] var3) {
      this.entityId = var1;
      this.origin = var2;
      this.bones = var3;
   }

   public int entityId() {
      return this.entityId;
   }

   public Vec3 origin() {
      return this.origin;
   }

   public float[] bones() {
      return this.bones;
   }

   public static void encode(FLPVRagdollPosePacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.entityId);
      var1.writeDouble(var0.origin.x);
      var1.writeDouble(var0.origin.y);
      var1.writeDouble(var0.origin.z);
      var1.writeVarInt(var0.bones.length);

      for (float var5 : var0.bones) {
         var1.writeFloat(var5);
      }
   }

   public static FLPVRagdollPosePacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readVarInt();
      Vec3 var2 = new Vec3(var0.readDouble(), var0.readDouble(), var0.readDouble());
      int var3 = var0.readVarInt();
      float[] var4 = new float[var3];

      for (int var5 = 0; var5 < var3; var5++) {
         var4[var5] = var0.readFloat();
      }

      return new FLPVRagdollPosePacket(var1, var2, var4);
   }

   public static void handle(FLPVRagdollPosePacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientRagdollPoses.accept(var0.entityId, var0.origin, var0.bones)));
      var2.setPacketHandled(true);
   }
}
