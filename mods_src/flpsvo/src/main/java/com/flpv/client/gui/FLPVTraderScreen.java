package com.flpv.client.gui;

import com.flpv.client.gui.work.ShopWindow;
import com.flpv.client.gui.work.TraderApp;
import com.flpv.client.kpk.AppHostScreen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class FLPVTraderScreen extends AppHostScreen {
   private FLPVTraderScreen() {
      super(Component.literal("Торговец"), TraderApp::new);
   }

   public TraderApp shop() {
      return (TraderApp)this.app;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 2) {
         boolean var2 = var1.readBoolean();
         boolean var3 = var1.readBoolean();
         String var4 = var1.readUtf(200);
         int var5 = var1.readInt();
         int var6 = var1.readInt();
         String var7 = var1.readUtf(40);
         byte var8 = var1.readByte();
         int var9 = Math.min(400, var1.readVarInt());
         ArrayList var10 = new ArrayList();

         for (int var11 = 0; var11 < 5; var11++) {
            var10.add(new ArrayList());
         }

         for (int var16 = 0; var16 < var9; var16++) {
            byte var12 = var1.readByte();
            String var13 = var1.readUtf(120);
            ItemStack var14 = var1.readItem();
            ShopWindow.Good var15 = new ShopWindow.Good(
               var13, var14, var1.readVarInt(), var1.readUtf(80), var1.readVarInt(), var1.readVarInt(), var1.readVarInt() - 1
            );
            if (var12 >= 0 && var12 < var10.size()) {
               ((List)var10.get(var12)).add(var15);
            }
         }

         Minecraft var17 = Minecraft.getInstance();
         FLPVTraderScreen var18;
         if (var2) {
            var17.setScreen(var18 = new FLPVTraderScreen());
         } else {
            if (!(var17.screen instanceof FLPVTraderScreen var19)) {
               return;
            }

            var18 = var19;
         }

         var18.shop().state(var3, var4, var5, var6, var7, var8, var10);
      }
   }
}
