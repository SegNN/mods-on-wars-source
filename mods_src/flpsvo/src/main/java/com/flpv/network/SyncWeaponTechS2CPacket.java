package com.flpv.network;

import com.flpv.client.FLPVClientData;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public record SyncWeaponTechS2CPacket(int dollars, List<String> unlockedNodes) {
   public static void encode(SyncWeaponTechS2CPacket var0, FriendlyByteBuf var1) {
      var1.writeInt(var0.dollars());
      var1.writeInt(var0.unlockedNodes().size());

      for (String var3 : var0.unlockedNodes()) {
         var1.writeUtf(var3 == null ? "" : var3);
      }
   }

   public static SyncWeaponTechS2CPacket decode(FriendlyByteBuf var0) {
      int var1 = var0.readInt();
      int var2 = var0.readInt();
      ArrayList<String> var3 = new ArrayList<>(var2);

      for (int var4 = 0; var4 < var2; var4++) {
         var3.add(var0.readUtf(256));
      }

      return new SyncWeaponTechS2CPacket(var1, var3);
   }

   public static void handle(SyncWeaponTechS2CPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> () -> {
         FLPVClientData.dollars = var0.dollars();
         FLPVClientData.unlockedWeaponNodes = new HashSet<>(var0.unlockedNodes());
         FLPVClientData.unlockedWeaponNodes.add("start");
      }));
      var2.setPacketHandled(true);
   }
}
