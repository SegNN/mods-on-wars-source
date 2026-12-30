package com.flpv.client.exam;

import com.flpv.client.gui.work.LicenceApp;
import com.flpv.client.kpk.AppHostScreen;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

public class FLPVLicenserScreen extends AppHostScreen {
   private FLPVLicenserScreen(int var1) {
      super(Component.literal("Лицензиар"), var1x -> new LicenceApp(var1x, var1));
   }

   static void receive(FriendlyByteBuf var0) {
      int var1 = var0.readInt();
      ArrayList var2 = new ArrayList();
      int var3 = Math.min(4, var0.readVarInt());

      for (int var4 = 0; var4 < var3; var4++) {
         var2.add(new LicenceApp.Card(var0.readByte(), var0.readVarInt(), var0.readByte(), var0.readUtf(160), var0.readVarInt()));
      }

      String var12 = var0.readUtf(200);
      int var5 = var0.readVarInt();
      int var6 = var0.isReadable() ? var0.readVarInt() : 25;
      LicenceApp.Rules var7 = var0.isReadable() ? rules(var0, var3) : null;
      Minecraft var8 = Minecraft.getInstance();
      FLPVLicenserScreen var9 = var8.screen instanceof FLPVLicenserScreen var10 && var10.appForTests().npcId == var1 ? var10 : new FLPVLicenserScreen(var1);
      var9.appForTests().state(var2, var12, var5, var6);
      var9.appForTests().rules(var7);
      if (var8.screen != var9) {
         var8.setScreen(var9);
      }
   }

   private static LicenceApp.Rules rules(FriendlyByteBuf var0, int var1) {
      ArrayList var2 = new ArrayList();

      for (int var3 = 0; var3 < var1; var3++) {
         int var4 = var0.readVarInt();
         int var5 = var0.readVarInt();
         String var6 = var0.readUtf(40);
         String var7 = var0.readUtf(40);
         int[][] var8 = new int[Math.min(64, var0.readVarInt())][];

         for (int var9 = 0; var9 < var8.length; var9++) {
            var8[var9] = new int[]{var0.readShort(), var0.readShort(), var0.readShort()};
         }

         var2.add(new LicenceApp.Brief(var4, var5, var6, var7, var8));
      }

      return new LicenceApp.Rules(var2, var0.readVarInt(), var0.readVarInt(), var0.readFloat(), var0.readVarInt());
   }

   static void result(boolean var0, String var1) {
      if (Minecraft.getInstance().screen instanceof FLPVLicenserScreen var2) {
         var2.appForTests().result(var0, var1);
      }
   }

   public LicenceApp appForTests() {
      return (LicenceApp)this.app;
   }
}
