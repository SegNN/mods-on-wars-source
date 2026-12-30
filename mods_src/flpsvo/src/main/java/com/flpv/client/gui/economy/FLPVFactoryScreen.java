package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppHostScreen;
import com.flpv.network.FLPVFactoryOpenS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class FLPVFactoryScreen extends AppHostScreen implements FLPVEconomyClient.ResultListener {
   private final int npcId;

   private FLPVFactoryScreen(FLPVFactoryOpenS2CPacket var1) {
      super(Component.literal("Завод"), var1x -> new FactoryApp(var1x, var1));
      this.npcId = var1.npcId();
   }

   public static void open(FLPVFactoryOpenS2CPacket var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.screen instanceof FLPVFactoryScreen var2 && var2.npcId == var0.npcId()) {
         ((FactoryApp)var2.app).apply(var0);
      } else {
         var1.setScreen(new FLPVFactoryScreen(var0));
      }
   }

   @Override
   public void onResult(boolean var1, String var2) {
      ((FactoryApp)this.app).onAnswer(var1, var2);
   }

   public FactoryApp appForTests() {
      return (FactoryApp)this.app;
   }
}
