package com.flpv.client.screens;

import com.flpv.FLPV;
import com.flpv.client.ui.MineText;
import com.fpsvo.client.intro.IntroUi;
import com.fpsvo.client.menu.SvoServersScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.EditServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.BackgroundRendered;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.client.event.ScreenEvent.Init.Post;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FPServersStyle {
   private static final int SAND = -2307672;
   private static final int LINE = -12963544;
   private static final int TEXT = -2502722;

   private FPServersStyle() {
   }

   public static boolean handles(Screen var0) {
      return var0 instanceof JoinMultiplayerScreen || var0 instanceof EditServerScreen || var0 instanceof DirectJoinServerScreen;
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onOpening(Opening var0) {
      Screen var1 = var0.getNewScreen();
      if (var1 != null && var1.getClass() == JoinMultiplayerScreen.class) {
         Screen var2 = null;

         try {
            var2 = (Screen)ObfuscationReflectionHelper.getPrivateValue(JoinMultiplayerScreen.class, (JoinMultiplayerScreen)var1, "f_99676_");
         } catch (RuntimeException var4) {
            FLPV.LOGGER.warn("FPServersStyle: the server list goes back to the main menu: {}", var4.toString());
         }

         Screen var3 = SvoServersScreen.open(var2);
         if (var3 instanceof SvoServersScreen) {
            var0.setNewScreen(var3);
         }
      }
   }

   @SubscribeEvent
   public static void onInit(Post var0) {
      if (var0.getScreen() instanceof JoinMultiplayerScreen) {
         for (GuiEventListener var2 : var0.getScreen().children()) {
            if (var2 instanceof AbstractSelectionList var3) {
               var3.setRenderBackground(false);
               var3.setRenderTopAndBottom(false);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onBackground(BackgroundRendered var0) {
      Screen var1 = var0.getScreen();
      if (handles(var1)) {
         GuiGraphics var2 = var0.getGuiGraphics();
         int var3 = var1.width;
         int var4 = var1.height;
         SvoServersScreen.backdrop(var2, var3, var4);
         var2.fill(0, 0, var3, var4, -1979185138);
         int var5 = Math.min(var3 - 16, 360);
         int var6 = (var3 - var5) / 2;
         int var7 = var6 + var5;
         int var8 = var1 instanceof JoinMultiplayerScreen ? 30 : 12;
         int var9 = var1 instanceof JoinMultiplayerScreen ? var4 - 62 : var4 - 12;
         var2.fill(var6, var8, var7, var9, -670168054);
         var2.renderOutline(var6 - 1, var8 - 1, var5 + 2, var9 - var8 + 2, -12963544);
      }
   }

   public static void button(GuiGraphics var0, AbstractButton var1, Font var2) {
      int var3 = var1.getX();
      int var4 = var1.getY();
      int var5 = var1.getWidth();
      int var6 = var1.getHeight();
      float var7 = IntroUi.hover(var1, var1.active && var1.isHoveredOrFocused());
      float var8 = (float)Minecraft.getInstance().getWindow().getGuiScale();
      var0.fill(var3, var4, var3 + var5, var4 + var6, IntroUi.mix(-434432237, -265673957, var7));
      var0.renderOutline(var3, var4, var5, var6, !var1.active ? -14410216 : IntroUi.mix(-12963544, -2307672, var7));
      String var9 = MineText.fit(var1.getMessage().getString(), 10.0F, var8, var5 - 8.0F);
      MineText.draw(
         var0,
         var9,
         var3 + (var5 - MineText.width(var9, 10.0F, var8)) / 2.0F,
         var4 + (var6 - MineText.caps(10.0F, var8)) / 2.0F,
         10.0F,
         var8,
         !var1.active ? -10858429 : IntroUi.mix(-2502722, -1, var7),
         true
      );
   }
}
