package com.fpsvo.mixin.client;

import com.flpv.client.DeathVeil;
import com.flpv.client.WakeUp;
import com.fpsvo.client.SvoClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public class GameRendererVeilMixin {
   @Inject(
      method = {"render", "m_109093_"},
      at = {@At(
         value = "FIELD",
         target = "Lnet/minecraft/client/Options;hideGui:Z",
         ordinal = 0
      )},
      remap = false,
      require = 0
   )
   private void fpsvo$veil(float var1, long var2, boolean var4, CallbackInfo var5) {
      draw(var4);
   }

   @Inject(
      method = {"render", "m_109093_"},
      at = {@At(
         value = "FIELD",
         target = "Lnet/minecraft/client/Options;f_92062_:Z",
         ordinal = 0
      )},
      remap = false,
      require = 0
   )
   private void fpsvo$veilSrg(float var1, long var2, boolean var4, CallbackInfo var5) {
      draw(var4);
   }

   private static void draw(boolean var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var0 && var1.level != null) {
         GuiGraphics var2 = new GuiGraphics(var1, var1.renderBuffers().bufferSource());
         SvoClient.screen(var2, var1.getWindow().getGuiScaledWidth(), var1.getWindow().getGuiScaledHeight());
         WakeUp.under(var2);
         DeathVeil.under(var2);
         var2.flush();
      }
   }
}
