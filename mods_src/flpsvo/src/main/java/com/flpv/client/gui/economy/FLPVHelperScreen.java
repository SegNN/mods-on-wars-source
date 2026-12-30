package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppHostScreen;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

public class FLPVHelperScreen extends AppHostScreen {
   private FLPVHelperScreen(HelperApp.Offer var1) {
      super(Component.literal("Помощник"), var1x -> new HelperApp(var1x, var1));
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var0 == 1) {
         int var3 = var1.readInt();
         String var4 = var1.readUtf(80);
         int var5 = Math.min(var1.readVarInt(), 40);
         ArrayList var6 = new ArrayList();

         for (int var7 = 0; var7 < var5; var7++) {
            var6.add(new HelperApp.Question(var1.readVarInt(), var1.readUtf(60), var1.readBoolean()));
         }

         HelperApp.Rent var25 = HelperApp.Rent.NONE;
         if (var1.isReadable()) {
            int var8 = Math.min(var1.readVarInt(), 4);
            ArrayList var9 = new ArrayList();

            for (int var10 = 0; var10 < var8; var10++) {
               var9.add(new HelperApp.Car(var1.readUtf(16), var1.readUtf(40), var1.readUtf(40), var1.readVarInt()));
            }

            boolean var29 = var1.readBoolean();
            int var11 = var1.readVarInt();
            String var12 = var1.readUtf(40);
            String var13 = var1.readUtf(200);
            if (var1.isReadable()) {
               int var14 = Math.min(var1.readVarInt(), 4);

               for (int var15 = 0; var15 < var14; var15++) {
                  String var16 = var1.readUtf(64);
                  if (var15 < var9.size()) {
                     var9.set(var15, ((HelperApp.Car)var9.get(var15)).withIcon(var16));
                  }
               }
            }

            var25 = new HelperApp.Rent(var9, var29, var11, var12, var13);
         }

         HelperApp.Offer var27 = new HelperApp.Offer(var3, var4, var6, var25);
         if (var2.screen instanceof FLPVHelperScreen var28) {
            ((HelperApp)var28.app).apply(var27);
         } else {
            var2.setScreen(new FLPVHelperScreen(var27));
         }
      } else if (var0 == 2) {
         String var17 = var1.readUtf(600);
         boolean var19 = var1.readBoolean();
         String var21 = var1.isReadable() ? var1.readUtf(400) : "";
         if (var2.screen instanceof FLPVHelperScreen var23) {
            ((HelperApp)var23.app).onAnswer(var17, var19, var21);
         }
      } else if (var0 == 3) {
         byte var18 = var1.readByte();
         String var20 = var1.readUtf(200);
         if (var2.screen instanceof FLPVHelperScreen var22) {
            ((HelperApp)var22.app).onRent(var18, var20);
         }
      }
   }

   public HelperApp appForTests() {
      return (HelperApp)this.app;
   }
}
