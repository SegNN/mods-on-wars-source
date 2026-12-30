package com.raiiiden.warborn.common.network;

import com.raiiiden.warborn.common.event.PatchServerEvents;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class ApplyPatchPacket {
   private final String patchId;
   private final ApplyPatchPacket.Mode mode;

   public ApplyPatchPacket(String patchId) {
      this(patchId, ApplyPatchPacket.Mode.APPLY);
   }

   public ApplyPatchPacket(String patchId, ApplyPatchPacket.Mode mode) {
      this.patchId = patchId != null ? patchId : "";
      this.mode = mode != null ? mode : ApplyPatchPacket.Mode.APPLY;
   }

   public ApplyPatchPacket(FriendlyByteBuf buf) {
      this.patchId = buf.readUtf();
      this.mode = (ApplyPatchPacket.Mode)buf.readEnum(ApplyPatchPacket.Mode.class);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.patchId);
      buf.writeEnum(this.mode);
   }

   public String getPatchId() {
      return this.patchId;
   }

   public ApplyPatchPacket.Mode getMode() {
      return this.mode;
   }

   public static ApplyPatchPacket apply(String patchId) {
      return new ApplyPatchPacket(patchId, ApplyPatchPacket.Mode.APPLY);
   }

   public static ApplyPatchPacket removeOne(String patchId) {
      return new ApplyPatchPacket(patchId, ApplyPatchPacket.Mode.REMOVE_ONE);
   }

   public static ApplyPatchPacket removeAll() {
      return new ApplyPatchPacket("", ApplyPatchPacket.Mode.REMOVE_ALL);
   }

   public static void handle(ApplyPatchPacket packet, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> {
         if (ctx.get().getDirection().getReceptionSide().isServer()) {
            PatchServerEvents.handleApplyPatch(ctx.get().getSender(), packet.getPatchId(), packet.getMode());
         }
      });
      ctx.get().setPacketHandled(true);
   }

   public static enum Mode {
      APPLY,
      REMOVE_ONE,
      REMOVE_ALL;
   }
}
