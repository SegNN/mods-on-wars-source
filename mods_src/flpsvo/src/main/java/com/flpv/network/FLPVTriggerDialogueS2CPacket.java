package com.flpv.network;

import com.flpv.client.dialogue.FLPVNpcDialogueClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVTriggerDialogueS2CPacket(String npcType, double x, double y, double z, int state, boolean registered, boolean docsNeeded, int skips) {
   public static final int STATE_ENLIST = 0;
   public static final int STATE_DOCS = 1;
   public static final int STATE_DONE = 2;
   public static final int STATE_SKIPPED = 3;
   public static final int STATE_SEND_OFF = 4;

   public FLPVTriggerDialogueS2CPacket(String var1, double var2, double var4, double var6, int var8, boolean var9, boolean var10) {
      this(var1, var2, var4, var6, var8, var9, var10, 0);
   }

   public static void encode(FLPVTriggerDialogueS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.npcType != null ? var0.npcType : "recruiter", 32);
      var1.writeDouble(var0.x);
      var1.writeDouble(var0.y);
      var1.writeDouble(var0.z);
      var1.writeVarInt(var0.state);
      var1.writeBoolean(var0.registered);
      var1.writeBoolean(var0.docsNeeded);
      var1.writeVarInt(var0.skips);
   }

   public static FLPVTriggerDialogueS2CPacket decode(FriendlyByteBuf var0) {
      return new FLPVTriggerDialogueS2CPacket(
         var0.readUtf(32),
         var0.readDouble(),
         var0.readDouble(),
         var0.readDouble(),
         var0.readVarInt(),
         var0.readBoolean(),
         var0.readBoolean(),
         var0.isReadable() ? var0.readVarInt() : 0
      );
   }

   public static void handle(FLPVTriggerDialogueS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> DistExecutor.unsafeRunWhenOn(
            Dist.CLIENT,
            () -> () -> FLPVNpcDialogueClient.startRecruiterDialogue(new Vec3(var0.x, var0.y, var0.z), var0.state, var0.registered, var0.docsNeeded, var0.skips)
         )
      );
      var2.setPacketHandled(true);
   }
}
