package me.cortex.voxy.client.mixin.minecraft;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.ScreenManager;
import com.mojang.blaze3d.platform.WindowEventHandler;
import com.mojang.blaze3d.platform.DisplayData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Window.class})
public class MixinWindow {
   @Inject(
      method = {"<init>"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/platform/Window;setBootErrorCallback()V"
      )}
   )
   private void voxy$injectInitWindow(
      WindowEventHandler eventHandler, ScreenManager screenManager, DisplayData displayData, String fullscreenVideoModeString, String title, CallbackInfo ci
   ) {
      Thread.currentThread().setPriority(10);
   }
}
