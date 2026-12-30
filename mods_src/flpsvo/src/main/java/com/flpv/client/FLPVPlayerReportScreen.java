package com.flpv.client;

import com.flpv.client.gui.menu.PlayerReportApp;
import com.flpv.client.kpk.AppHostScreen;
import net.minecraft.network.chat.Component;

public final class FLPVPlayerReportScreen extends AppHostScreen {
   public FLPVPlayerReportScreen() {
      super(Component.literal("Новое обращение"), PlayerReportApp::new);
   }
}
