package com.flpv.client.gui;

import com.flpv.client.gui.work.ShiftApp;
import com.flpv.client.kpk.AppHostScreen;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

public final class FLPVLumberScreen extends AppHostScreen {
   private FLPVLumberScreen(String var1, List<ShiftApp.Row> var2, ShiftApp.Words var3, Map<String, String> var4) {
      super(Component.literal("Лесоруб"), var4x -> new ShiftApp(var4x, var1, var2, var3, var4));
   }

   public static void open(FriendlyByteBuf var0) {
      var0.readInt();
      String var1 = var0.readUtf(16);
      int var2 = Math.min(var0.readVarInt(), 6);
      ArrayList var3 = new ArrayList();

      for (int var4 = 0; var4 < var2; var4++) {
         var3.add(new ShiftApp.Row(var0.readUtf(200), var0.readUtf(200), var0.readUtf(200), var0.readUtf(200)));
      }

      ShiftApp.Words var9 = new ShiftApp.Words(
         "lumber", "Лесопилка", "Кем работаешь сегодня", "Выйти на смену", "Ваша смена", "Оплата приходит сразу, как набрано нужное число"
      );
      HashMap var5 = new HashMap();
      if (var0.isReadable()) {
         var9 = new ShiftApp.Words(var0.readUtf(16), var0.readUtf(40), var0.readUtf(60), var0.readUtf(20), var0.readUtf(20), var0.readUtf(200));
         if (var0.isReadable()) {
            int var6 = Math.min(var0.readVarInt(), 6);

            for (int var7 = 0; var7 < var6; var7++) {
               String var8 = var0.readUtf(64);
               if (var7 < var3.size() && !var8.isEmpty()) {
                  var5.put(((ShiftApp.Row)var3.get(var7)).id(), var8);
               }
            }
         }
      }

      Minecraft.getInstance().setScreen(new FLPVLumberScreen(var1, var3, var9, var5));
   }
}
