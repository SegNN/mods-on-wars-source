package com.flpv.client.hud;

import com.flpv.FLPV;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVNewcomerBonusHud {
   private static volatile boolean active;
   private static volatile int played;
   private static volatile int need;
   private static volatile long at;

   private FLPVNewcomerBonusHud() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         played = var1.readInt();
         need = Math.max(1, var1.readInt());
         at = System.currentTimeMillis();
         active = true;
      } else {
         active = false;
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      active = false;
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (active
         && var1.player != null
         && var1.level != null
         && !var1.options.hideGui
         && (var1.screen == null || var1.screen instanceof ChatScreen)
         && !FLPVTab.open()) {
         try {
            draw(var0, var1);
         } catch (Throwable var3) {
            FLPV.LOGGER.error("Newcomer bonus bar failed", var3);
            active = false;
         }
      }
   }

   private static void draw(Post var0, Minecraft var1) {
      GuiGraphics var2 = var0.getGuiGraphics();
      int var3 = need;
      int var4 = Math.min(var3, played + (int)((System.currentTimeMillis() - at) / 1000L));
      int var5 = Math.max(0, var3 - var4);
      String var6 = String.format(Locale.ROOT, "%02d:%02d", var5 / 60, var5 % 60);
      int var7 = Math.max(FLPVWipeBarHud.lastBottomFb(), FLPVCaptureHud.lastBottomFb());
      TopPlate.draw(var2, var1, var7 > 0 ? TopPlate.under(var7) : 6, "Бонус новобранца", var6, -2307672, (float)var4 / var3, -2307672, "");
   }
}
