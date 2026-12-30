package com.raiiiden.warborn.common.network;

import com.raiiiden.warborn.client.network.ClientPacketHandler;
import com.raiiiden.warborn.common.object.plate.Plate;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class ClientboundPhantomPlatePacket {
   private final String tierName;
   private final String materialName;
   private final float currentDurability;
   private final int durationTicks;
   private final UUID playerUUID;

   public ClientboundPhantomPlatePacket(Plate plate, int durationTicks, UUID playerUUID) {
      this.tierName = plate.getTier().name();
      this.materialName = plate.getMaterial().name();
      this.currentDurability = plate.getCurrentDurability();
      this.durationTicks = durationTicks;
      this.playerUUID = playerUUID;
   }

   public ClientboundPhantomPlatePacket(FriendlyByteBuf buf) {
      this.tierName = buf.readUtf();
      this.materialName = buf.readUtf();
      this.currentDurability = buf.readFloat();
      this.durationTicks = buf.readInt();
      this.playerUUID = buf.readUUID();
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.tierName);
      buf.writeUtf(this.materialName);
      buf.writeFloat(this.currentDurability);
      buf.writeInt(this.durationTicks);
      buf.writeUUID(this.playerUUID);
   }

   public String getTierName() {
      return this.tierName;
   }

   public String getMaterialName() {
      return this.materialName;
   }

   public float getCurrentDurability() {
      return this.currentDurability;
   }

   public int getDurationTicks() {
      return this.durationTicks;
   }

   public UUID getPlayerUUID() {
      return this.playerUUID;
   }

   public static void handle(ClientboundPhantomPlatePacket packet, Supplier<Context> ctx) {
      ClientNetworkWork.enqueueClient(ctx, () -> ClientPacketHandler.handlePhantomPlate(packet));
   }
}
