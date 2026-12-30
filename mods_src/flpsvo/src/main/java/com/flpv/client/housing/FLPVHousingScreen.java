package com.flpv.client.housing;

import com.flpv.FLPV;
import com.flpv.client.hud.HousingPlotsClient;
import com.flpv.client.kpk.AppHostScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;

public class FLPVHousingScreen extends AppHostScreen {
   public static final String APP = "home";
   private static int owedBy;
   private static long owedUntil;

   private FLPVHousingScreen(int var1) {
      super(Component.literal("Управляющий жилыми зонами"), var1x -> new HousingApp(var1x, var1));
   }

   private static HousingApp open() {
      return Minecraft.getInstance().screen instanceof FLPVHousingScreen var0 ? var0.appForTests() : null;
   }

   static void owed(int var0) {
      owedBy = var0;
      owedUntil = System.currentTimeMillis() + 3000L;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      try {
         HousingApp var2 = open();
         switch (var0) {
            case 1:
               state(var2, var1);
               break;
            case 2:
               if (var2 != null) {
                  var2.map(var1);
               }
               break;
            case 3:
               boolean var6 = var1.readBoolean();
               String var7 = var1.readUtf(200);
               if (var2 != null) {
                  var2.result(var6, var7);
               }
               break;
            case 4:
               boolean var3 = var1.readBoolean();
               LocalPlayer var4 = Minecraft.getInstance().player;
               if (var4 != null && Minecraft.getInstance().gameMode != null && Minecraft.getInstance().gameMode.getPlayerMode() == GameType.ADVENTURE) {
                  var4.getAbilities().mayBuild = var3;
               }
               break;
            case 5:
               HousingPlotsClient.receive(var1);
         }
      } catch (Throwable var5) {
         FLPV.LOGGER.debug("Housing packet {} failed: {}", var0, var5.toString());
      }
   }

   private static void state(HousingApp var0, FriendlyByteBuf var1) {
      int var2 = var1.readInt();
      if (var0 != null && var0.npcId == var2) {
         var0.state(var1);
      } else if (var2 == owedBy && System.currentTimeMillis() < owedUntil) {
         owedUntil = 0L;
      } else {
         FLPVHousingScreen var3 = new FLPVHousingScreen(var2);
         var3.appForTests().state(var1);
         Minecraft.getInstance().setScreen(var3);
      }
   }

   public HousingApp appForTests() {
      return (HousingApp)this.app;
   }
}
