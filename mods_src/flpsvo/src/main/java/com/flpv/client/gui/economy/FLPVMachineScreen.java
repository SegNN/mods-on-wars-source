package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.kpk.AppWindow;
import com.flpv.network.FLPVMachineStartS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class FLPVMachineScreen extends AppHostScreen implements FLPVEconomyClient.ResultListener {
   private FLPVMachineScreen(FLPVMachineStartS2CPacket var1) {
      super(
         Component.literal("Станок"),
         var1x -> (AppWindow)(var1.game() == 0
            ? new AssemblyApp(var1x, var1)
            : (var1.game() >= 3 ? new ShiftBenchApp(var1x, var1) : new ServiceApp(var1x, var1)))
      );
   }

   public static void open(FLPVMachineStartS2CPacket var0) {
      Minecraft.getInstance().setScreen(new FLPVMachineScreen(var0));
   }

   @Override
   public void onResult(boolean var1, String var2) {
      if (this.app instanceof AssemblyApp var3) {
         var3.onResult(var1, var2);
      } else if (this.app instanceof ServiceApp var4) {
         var4.onResult(var1, var2);
      } else if (this.app instanceof ShiftBenchApp var5) {
         var5.onResult(var1, var2);
      }
   }

   public AssemblyApp appForTests() {
      return this.app instanceof AssemblyApp var1 ? var1 : null;
   }

   public ShiftBenchApp benchForTests() {
      return this.app instanceof ShiftBenchApp var1 ? var1 : null;
   }

   public ServiceApp serviceForTests() {
      return this.app instanceof ServiceApp var1 ? var1 : null;
   }
}
