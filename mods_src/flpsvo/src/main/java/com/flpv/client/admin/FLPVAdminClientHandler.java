package com.flpv.client.admin;

import com.flpv.client.gui.menu.FLPVAdminPanelScreen;
import com.flpv.network.OpenAdminPanelS2CPacket;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogQuery;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class FLPVAdminClientHandler {
   private FLPVAdminClientHandler() {
   }

   public static void openAdminPanel(List<OpenAdminPanelS2CPacket.AdminPlayerSummary> var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.screen instanceof FLPVAdminPanelScreen var2) {
         var2.updatePlayers(var0);
      } else {
         var1.setScreen(new FLPVAdminPanelScreen(var0));
      }
   }

   public static void onUnreadablePacket() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player != null) {
         var0.player
            .sendSystemMessage(
               Component.literal(
                  "§c[Админ-панель] Данные сервера не удалось прочитать: на сервере другая версия мода (нужен flpv-jar ревизии 20261228). Панель не открыта, чтобы не показывать пустой список."
               )
            );
      }
   }

   public static void onLog(String var0, List<FLPVActionLog.Entry> var1) {
      onLog(var0, var1, null, 0);
   }

   public static void onLog(String var0, List<FLPVActionLog.Entry> var1, FLPVLogQuery.Summary var2, int var3) {
      if (Minecraft.getInstance().screen instanceof FLPVAdminPanelScreen var4) {
         var4.onLog(var0, var1, var2, var3);
      }
   }
}
