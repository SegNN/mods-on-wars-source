package com.flpv.client.gui.menu;

import com.flpv.client.kpk.AppHostScreen;
import com.flpv.network.OpenAdminPanelS2CPacket;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogQuery;
import java.util.List;
import net.minecraft.network.chat.Component;

public class FLPVAdminPanelScreen extends AppHostScreen {
   public FLPVAdminPanelScreen(List<OpenAdminPanelS2CPacket.AdminPlayerSummary> var1) {
      super(Component.literal("Панель администратора"), var1x -> new AdminApp(var1x, var1));
   }

   public AdminApp appForTests() {
      return (AdminApp)this.app;
   }

   public void updatePlayers(List<OpenAdminPanelS2CPacket.AdminPlayerSummary> var1) {
      ((AdminApp)this.app).updatePlayers(var1);
   }

   public void onLog(String var1, List<FLPVActionLog.Entry> var2) {
      ((AdminApp)this.app).onLog(var1, var2);
   }

   public void onLog(String var1, List<FLPVActionLog.Entry> var2, FLPVLogQuery.Summary var3, int var4) {
      ((AdminApp)this.app).onLog(var1, var2, var3, var4);
   }
}
