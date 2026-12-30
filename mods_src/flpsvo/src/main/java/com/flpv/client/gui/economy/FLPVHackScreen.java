package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppHostScreen;
import com.flpv.network.FLPVHackStartS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class FLPVHackScreen extends AppHostScreen {
   private FLPVHackScreen(FLPVHackStartS2CPacket var1) {
      super(Component.literal("Взлом"), var1x -> new HackApp(var1x, var1));
   }

   public static void open(FLPVHackStartS2CPacket var0) {
      Minecraft.getInstance().setScreen(new FLPVHackScreen(var0));
   }

   public static void serverState(FLPVHackStartS2CPacket var0) {
      if (Minecraft.getInstance().screen instanceof FLPVHackScreen var1) {
         var1.game().serverState(var0);
      }
   }

   private HackApp game() {
      return (HackApp)this.app;
   }

   public boolean needleInZone() {
      return this.game().needleInZone();
   }

   public int round() {
      return this.game().round();
   }

   public int rounds() {
      return this.game().rounds();
   }

   public int lives() {
      return this.game().lives();
   }

   public boolean finished() {
      return this.game().finished();
   }

   public boolean won() {
      return this.game().won();
   }

   public boolean resultSent() {
      return this.game().resultSent();
   }

   public void pressNow() {
      this.game().pressNow();
   }
}
