package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppHostScreen;
import com.flpv.network.FLPVMachineModeS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class FLPVMachineModeScreen extends AppHostScreen {
   private FLPVMachineModeScreen(FLPVMachineModeS2CPacket var1) {
      super(Component.literal("Станок"), var1x -> new ShiftModeApp(var1x, var1));
   }

   public static void open(FLPVMachineModeS2CPacket var0) {
      Minecraft.getInstance().setScreen(new FLPVMachineModeScreen(var0));
   }
}
