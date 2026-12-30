package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppHostScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class FLPVLockpickScreen extends AppHostScreen {
   private FLPVLockpickScreen(LockpickApp.Start var1) {
      super(Component.literal("Взлом замка"), var1x -> new LockpickApp(var1x, var1));
   }

   public static void open(LockpickApp.Start var0) {
      Minecraft.getInstance().setScreen(new FLPVLockpickScreen(var0));
   }

   public LockpickApp game() {
      return (LockpickApp)this.app;
   }
}
