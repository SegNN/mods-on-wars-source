package com.flpv.client;

import com.flpv.FLPV;
import com.flpv.data.ReportData;
import com.flpv.network.ReportSyncS2CPacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class FLPVReportData {
   public static volatile boolean admin = false;
   public static volatile int activeTicket = -1;
   public static volatile int activeStatus = -1;
   public static volatile long cooldownEnd = 0L;
   public static final List<ReportData.Ticket> tickets = new ArrayList<>();
   public static final List<ReportData.Msg> chat = new ArrayList<>();

   private FLPVReportData() {
   }

   public static synchronized void handleSync(ReportSyncS2CPacket var0) {
      try {
         admin = var0.admin();
         activeTicket = var0.activeTicket();
         activeStatus = var0.activeStatus();
         cooldownEnd = var0.cooldownEnd();
         tickets.clear();
         tickets.addAll(var0.tickets());
         chat.clear();
         chat.addAll(var0.chat());
         Minecraft var1 = Minecraft.getInstance();
         if (var0.open()) {
            var1.setScreen((Screen)(admin ? new FLPVAdminReportScreen() : new FLPVPlayerReportScreen()));
         }
      } catch (Throwable var2) {
         FLPV.LOGGER.error("FrontPole: failed to handle report sync / open report screen", var2);
      }
   }
}
