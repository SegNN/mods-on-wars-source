package com.flpv.client;

import com.flpv.client.kpk.TabletScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVCursorGuard {
   private FLPVCursorGuard() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         Screen var2 = var1.screen;
         if (var2 != null && var1.isWindowActive()) {
            long var3 = var1.getWindow().getWindow();
            int var5 = GLFW.glfwGetInputMode(var3, 208897);
            if (var2 instanceof TabletScreen) {
               if (var5 != 212995) {
                  GLFW.glfwSetInputMode(var3, 208897, 212995);
               }
            } else {
               String var6 = var2.getClass().getName();
               boolean var7 = var6.startsWith("com.flpv.") || var6.startsWith("net.minecraft.client.gui.screens.");
               if (var7 && var5 == 212995 && !var1.mouseHandler.isMouseGrabbed()) {
                  GLFW.glfwSetInputMode(var3, 208897, 212993);
               }
            }
         }
      }
   }
}
