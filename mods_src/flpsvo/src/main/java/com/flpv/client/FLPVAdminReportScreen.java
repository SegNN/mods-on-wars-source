package com.flpv.client;

import com.flpv.client.gui.menu.AdminReportsApp;
import com.flpv.client.kpk.AppHostScreen;
import net.minecraft.network.chat.Component;

public final class FLPVAdminReportScreen extends AppHostScreen {
   public FLPVAdminReportScreen() {
      super(Component.literal("Обращения"), AdminReportsApp::new);
   }
}
