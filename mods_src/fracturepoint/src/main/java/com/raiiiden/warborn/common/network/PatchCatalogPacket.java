package com.raiiiden.warborn.common.network;

import com.raiiiden.warborn.client.network.ClientPacketHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class PatchCatalogPacket {
   private final String configVersion;
   private final List<PatchCatalogPacket.PatchEntry> entries;

   public PatchCatalogPacket(String configVersion, List<PatchCatalogPacket.PatchEntry> entries) {
      this.configVersion = configVersion;
      this.entries = entries;
   }

   public PatchCatalogPacket(FriendlyByteBuf buf) {
      this.configVersion = buf.readUtf();
      int count = buf.readVarInt();
      this.entries = new ArrayList<>(count);

      for (int i = 0; i < count; i++) {
         this.entries
            .add(
               new PatchCatalogPacket.PatchEntry(
                  buf.readUtf(),
                  buf.readUtf(),
                  buf.readUtf(),
                  buf.readFloat(),
                  buf.readFloat(),
                  buf.readFloat(),
                  buf.readFloat(),
                  buf.readFloat(),
                  buf.readFloat(),
                  buf.readFloat(),
                  buf.readUtf(),
                  buf.readUtf()
               )
            );
      }
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.configVersion);
      buf.writeVarInt(this.entries.size());

      for (PatchCatalogPacket.PatchEntry entry : this.entries) {
         buf.writeUtf(entry.id());
         buf.writeUtf(entry.slot());
         buf.writeUtf(entry.profile());
         buf.writeFloat(entry.offsetX());
         buf.writeFloat(entry.offsetY());
         buf.writeFloat(entry.offsetZ());
         buf.writeFloat(entry.scale());
         buf.writeFloat(entry.rotX());
         buf.writeFloat(entry.rotY());
         buf.writeFloat(entry.rotZ());
         buf.writeUtf(entry.textureHash());
         buf.writeUtf(entry.texture());
      }
   }

   public String getConfigVersion() {
      return this.configVersion;
   }

   public List<PatchCatalogPacket.PatchEntry> getEntries() {
      return this.entries;
   }

   public static void handle(PatchCatalogPacket packet, Supplier<Context> ctx) {
      ClientNetworkWork.enqueueClient(ctx, () -> ClientPacketHandler.handlePatchCatalog(packet));
   }

   public record PatchEntry(
      String id,
      String slot,
      String profile,
      float offsetX,
      float offsetY,
      float offsetZ,
      float scale,
      float rotX,
      float rotY,
      float rotZ,
      String textureHash,
      String texture
   ) {
   }
}
