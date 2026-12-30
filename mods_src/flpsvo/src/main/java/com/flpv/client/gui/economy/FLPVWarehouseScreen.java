package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppHostScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

public class FLPVWarehouseScreen extends AppHostScreen {
   private FLPVWarehouseScreen(WarehouseApp.State var1) {
      super(Component.literal("Склад"), var1x -> new WarehouseApp(var1x, var1));
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var0 == 1) {
         WarehouseApp.State var3 = new WarehouseApp.State();
         var3.npcId = var1.readInt();
         var3.side = var1.readUtf(40);
         var3.used = var1.readInt();
         var3.max = var1.readInt();
         var3.canTake = var1.readBoolean();
         var3.left = var1.readInt();
         int var4 = Math.min(var1.readVarInt(), 400);

         for (int var5 = 0; var5 < var4; var5++) {
            var3.items.add(new WarehouseApp.Item(var1.readUtf(16), var1.readUtf(80), var1.readUtf(3016), var1.readVarInt()));
         }

         int var10 = Math.min(var1.readVarInt(), 80);

         for (int var6 = 0; var6 < var10; var6++) {
            var3.journal.add(new WarehouseApp.Line(var1.readLong(), var1.readUtf(40), var1.readUtf(120)));
         }

         if (var2.screen instanceof FLPVWarehouseScreen var12) {
            ((WarehouseApp)var12.app).apply(var3);
         } else {
            var2.setScreen(new FLPVWarehouseScreen(var3));
         }
      } else if (var0 == 2) {
         boolean var8 = var1.readBoolean();
         String var9 = var1.readUtf(160);
         if (var2.screen instanceof FLPVWarehouseScreen var11) {
            ((WarehouseApp)var11.app).onResult(var8, var9);
         }
      }
   }

   public WarehouseApp appForTests() {
      return (WarehouseApp)this.app;
   }
}
