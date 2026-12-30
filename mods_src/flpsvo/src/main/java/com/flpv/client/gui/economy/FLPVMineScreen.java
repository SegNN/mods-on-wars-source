package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppHostScreen;
import com.flpv.network.FLPVMineOpenS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class FLPVMineScreen extends AppHostScreen implements FLPVEconomyClient.ResultListener {
   private final int npcId;

   private FLPVMineScreen(FLPVMineOpenS2CPacket var1) {
      super(Component.literal("Шахта"), var1x -> new MineApp(var1x, var1));
      this.npcId = var1.npcId();
   }

   public static void open(FLPVMineOpenS2CPacket var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.screen instanceof FLPVMineScreen var2 && var2.npcId == var0.npcId()) {
         ((MineApp)var2.app).apply(var0);
      } else {
         var1.setScreen(new FLPVMineScreen(var0));
      }
   }

   @Override
   public void onResult(boolean var1, String var2) {
      ((MineApp)this.app).onResult(var1, var2);
   }

   public MineApp appForTests() {
      return (MineApp)this.app;
   }
}
