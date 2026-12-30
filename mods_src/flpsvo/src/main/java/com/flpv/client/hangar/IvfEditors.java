package com.flpv.client.hangar;

import com.flpv.FLPV;
import com.flpv.client.kpk.AppHostScreen;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.client.event.ScreenEvent.Render.Pre;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class IvfEditors {
   private static IvfEditor ui;
   private static long lastFrame;

   private IvfEditors() {
   }

   static IvfEditor over(Screen var0) {
      return ui != null && var0 != null && ui.screen == var0 ? ui : null;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void opening(Opening var0) {
      ui = null;
      Screen var1 = var0.getNewScreen();
      int var2 = FLPVHangarClient.editor(var1);
      if (var2 != 0) {
         FLPVHangarClient.hostEditor(var1, var2);
         if (FLPVHangarClient.active() && Minecraft.getInstance().screen instanceof FLPVHangarScreen var3) {
            try {
               ui = (IvfEditor)(var2 == 1 ? new SignsUi(var1, var3) : new CagesUi(var1, var3));
               lastFrame = 0L;
            } catch (Throwable var5) {
               broken(var5);
            }
         }
      }
   }

   private static void broken(Throwable var0) {
      ui = null;
      FLPV.LOGGER.warn("Hangar: IVF's editor keeps its own look", var0);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void render(Pre var0) {
      IvfEditor var1 = over(var0.getScreen());
      if (var1 != null) {
         long var2 = System.nanoTime();
         float var4 = lastFrame == 0L ? 0.016F : Math.min(0.1F, (float)(var2 - lastFrame) / 1.0E9F);
         lastFrame = var2;

         try {
            var1.frame(var4);
            if (over(Minecraft.getInstance().screen) != var1) {
               var0.setCanceled(true);
               return;
            }

            double[] var5 = IvfEditor.cursor();
            AppHostScreen.draw(var1, var0.getGuiGraphics(), var5[0], var5[1], var4);
            var0.setCanceled(true);
         } catch (Throwable var6) {
            broken(var6);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void pressed(net.minecraftforge.client.event.ScreenEvent.MouseButtonPressed.Pre var0) {
      run(var0, var1 -> var1.press(var0.getMouseX(), var0.getMouseY(), var0.getButton()));
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void released(net.minecraftforge.client.event.ScreenEvent.MouseButtonReleased.Pre var0) {
      run(var0, var1 -> var1.release(var0.getMouseX(), var0.getMouseY(), var0.getButton()));
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void dragged(net.minecraftforge.client.event.ScreenEvent.MouseDragged.Pre var0) {
      run(var0, var0x -> {});
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void scrolled(net.minecraftforge.client.event.ScreenEvent.MouseScrolled.Pre var0) {
      run(var0, var1 -> var1.wheelOn(var0.getMouseX(), var0.getMouseY(), var0.getScrollDelta()));
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void key(net.minecraftforge.client.event.ScreenEvent.KeyPressed.Pre var0) {
      run(var0, var1 -> var1.key(var0.getKeyCode(), var0.getModifiers()));
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void typed(net.minecraftforge.client.event.ScreenEvent.CharacterTyped.Pre var0) {
      run(var0, var1 -> var1.typed(var0.getCodePoint()));
   }

   private static void run(ScreenEvent var0, Consumer<IvfEditor> var1) {
      IvfEditor var2 = over(var0.getScreen());
      if (var2 != null) {
         try {
            var1.accept(var2);
         } catch (Throwable var4) {
            broken(var4);
         }

         var0.setCanceled(true);
      }
   }
}
