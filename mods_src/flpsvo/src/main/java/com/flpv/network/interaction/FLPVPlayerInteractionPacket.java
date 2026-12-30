package com.flpv.network.interaction;

import com.flpv.server.interaction.FLPVServerInteractionHandler;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public class FLPVPlayerInteractionPacket {
   public static final int ACTION_SHOW_PASSPORT = 1;
   public static final int ACTION_REQUEST_PASSPORT = 2;
   public static final int ACTION_SHOW_REPORT_BOOK = 3;
   public static final int ACTION_REQUEST_REPORT_BOOK = 4;
   public static final int ACTION_SHOW_WORK_BOOK = 5;
   public static final int ACTION_REQUEST_WORK_BOOK = 6;
   public static final int ACTION_SHOW_LICENSES = 7;
   public static final int ACTION_REQUEST_LICENSES = 8;
   public static final int ACTION_SHOW_UDO = 9;
   public static final int ACTION_CUFF = 10;
   public static final int ACTION_UNCUFF = 11;
   public static final int ACTION_SEARCH_PASSPORT = 12;
   public static final int ACTION_SEARCH_LICENSES = 13;
   public static final int ACTION_SEARCH_INVENTORY = 14;
   public static final int ACTION_SEARCH_UDO = 15;
   public static final int ACTION_PROMOTE = 16;
   public static final int ACTION_FINE = 17;
   public static final int ACTION_ESCORT = 18;
   public static final int ACTION_ORG_INVITE = 19;
   public static final int ACTION_GRANT_LICENSE = 20;
   public static final int ACTION_PAY_DOLLARS = 21;
   public static final int ACTION_PAY_MATERIALS = 22;
   public static final int ACTION_UNIT_INVITE = 23;
   public static final int ACTION_LOAD_VEHICLE = 24;
   public static final int ACTION_UNLOAD_VEHICLE = 25;
   public static final int ACTION_SET_UNIT = 26;
   public static final int ACTION_SQUAD_ASK = 27;
   public static final int ACTION_TAKE_PRISONER = 28;
   public static final int ACTION_LIFT_ENEMY = 29;
   public static final int ACTION_EXECUTE = 30;
   public static final int ACTION_ORG_DEMOTE = 31;
   public static final int ACTION_COUPLE_ASK = 32;
   public static final int ACTION_COUPLE_CARRY = 33;
   public static final int ACTION_COUPLE_HUG = 34;
   public static final int ACTION_COUPLE_KISS = 35;
   public static final int ACTION_GROUP_INVITE = 36;
   public static final int ACTION_GROUP_REMOVE = 37;
   private final int actionId;
   private final int targetEntityId;
   private final String extraData;

   public FLPVPlayerInteractionPacket(int var1, int var2, String var3) {
      this.actionId = var1;
      this.targetEntityId = var2;
      this.extraData = var3 != null ? var3 : "";
   }

   public FLPVPlayerInteractionPacket(FriendlyByteBuf var1) {
      this.actionId = var1.readVarInt();
      this.targetEntityId = var1.readVarInt();
      this.extraData = var1.readUtf(256);
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeVarInt(this.actionId);
      var1.writeVarInt(this.targetEntityId);
      var1.writeUtf(this.extraData, 256);
   }

   public void handle(Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         ServerPlayer var2x = var2.getSender();
         if (var2x != null) {
            FLPVServerInteractionHandler.handleInteraction(var2x, this.actionId, this.targetEntityId, this.extraData);
         }
      });
      var2.setPacketHandled(true);
   }
}
