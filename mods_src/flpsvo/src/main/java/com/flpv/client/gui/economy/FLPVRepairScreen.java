package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppHostScreen;
import com.flpv.network.FLPVRepairStartS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class FLPVRepairScreen extends AppHostScreen implements FLPVEconomyClient.ResultListener {
   private FLPVRepairScreen(FLPVRepairStartS2CPacket var1) {
      super(Component.literal("Ремонт"), var1x -> new RepairApp(var1x, var1));
   }

   public static void open(FLPVRepairStartS2CPacket var0) {
      Minecraft.getInstance().setScreen(new FLPVRepairScreen(var0));
   }

   @Override
   public void onResult(boolean var1, String var2) {
      ((RepairApp)this.app).onResult(var1, var2);
   }

   public RepairApp appForTests() {
      return (RepairApp)this.app;
   }
}
