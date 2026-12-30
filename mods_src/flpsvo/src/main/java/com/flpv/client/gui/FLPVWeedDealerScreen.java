package com.flpv.client.gui;

import com.flpv.client.gui.work.DealerApp;
import com.flpv.client.gui.work.ShopWindow;
import com.flpv.client.kpk.AppHostScreen;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVWeedDealerScreen extends AppHostScreen {
   private FLPVWeedDealerScreen(int var1) {
      super(Component.literal("Торговец"), var1x -> new DealerApp(var1x, var1));
   }

   public DealerApp shop() {
      return (DealerApp)this.app;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         int var2 = var1.readInt();
         int var3 = var1.readVarInt();
         int var4 = Math.min(var1.readVarInt(), 16);
         ArrayList var5 = new ArrayList();

         for (int var6 = 0; var6 < var4; var6++) {
            String var7 = var1.readUtf(80);
            int var8 = var1.readVarInt();
            Item var9 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(var7));
            ItemStack var10 = var9 == null ? ItemStack.EMPTY : new ItemStack(var9);
            var5.add(new ShopWindow.Good(var7, var10, 1, var10.isEmpty() ? var7 : var10.getHoverName().getString(), var8, 0, -1));
         }

         String var11 = var1.readUtf(120);
         Minecraft var12 = Minecraft.getInstance();
         FLPVWeedDealerScreen var13 = var12.screen instanceof FLPVWeedDealerScreen var14 && var14.shop().npcId == var2
            ? var14
            : new FLPVWeedDealerScreen(var2);
         if (var12.screen != var13) {
            var12.setScreen(var13);
         }

         var13.shop().state(var3, var5, var11);
      }
   }
}
