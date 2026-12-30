package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.kpk.AppWindow;
import com.flpv.network.FLPVOreMineStartS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class FLPVMiningScreen extends AppHostScreen {
   private FLPVMiningScreen(FLPVOreMineStartS2CPacket var1) {
      super(Component.literal("Добыча"), var1x -> window(var1x, var1));
   }

   private static AppWindow window(Runnable var0, FLPVOreMineStartS2CPacket var1) {
      return (AppWindow)(switch (var1.game()) {
         case 1 -> new MiningSpotApp(var0, var1);
         case 2 -> new MiningContourApp(var0, var1);
         case 3 -> new MiningRhythmApp(var0, var1);
         default -> new MiningApp(var0, var1);
      });
   }

   public static void open(FLPVOreMineStartS2CPacket var0) {
      Minecraft.getInstance().setScreen(new FLPVMiningScreen(var0));
   }

   public MiningApp appForTests() {
      return (MiningApp)this.app;
   }
}
