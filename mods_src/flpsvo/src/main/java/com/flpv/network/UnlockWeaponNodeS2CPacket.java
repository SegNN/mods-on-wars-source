package com.flpv.network;

import com.flpv.client.FLPVClientData;
import com.flpv.client.gui.menu.FLPVArmoryScreen;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record UnlockWeaponNodeS2CPacket(String nodeId, boolean success, int dollars, List<String> unlockedNodes, String message) {
   public static void encode(UnlockWeaponNodeS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.nodeId() == null ? "" : var0.nodeId());
      var1.writeBoolean(var0.success());
      var1.writeInt(var0.dollars());
      var1.writeInt(var0.unlockedNodes().size());

      for (String var3 : var0.unlockedNodes()) {
         var1.writeUtf(var3 == null ? "" : var3);
      }

      var1.writeUtf(var0.message() == null ? "" : var0.message());
   }

   public static UnlockWeaponNodeS2CPacket decode(FriendlyByteBuf var0) {
      String var1 = var0.readUtf(256);
      boolean var2 = var0.readBoolean();
      int var3 = var0.readInt();
      int var4 = var0.readInt();
      ArrayList<String> var5 = new ArrayList<>(var4);

      for (int var6 = 0; var6 < var4; var6++) {
         var5.add(var0.readUtf(256));
      }

      String var7 = var0.readUtf(512);
      return new UnlockWeaponNodeS2CPacket(var1, var2, var3, var5, var7);
   }

   public static void handle(UnlockWeaponNodeS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> {
         FLPVClientData.dollars = var0.dollars();
         FLPVClientData.unlockedWeaponNodes = new HashSet<>(var0.unlockedNodes());
         FLPVClientData.unlockedWeaponNodes.add("start");
         Minecraft var1x = Minecraft.getInstance();
         if (var1x.screen instanceof FLPVArmoryScreen var2x) {
            var2x.onUnlockResponse(var0.nodeId(), var0.success(), var0.message());
         } else if (var1x.player != null && var0.message() != null && !var0.message().isEmpty()) {
            var1x.player.displayClientMessage(Component.literal(var0.message()), false);
         }
      }));
      var2.setPacketHandled(true);
   }
}
