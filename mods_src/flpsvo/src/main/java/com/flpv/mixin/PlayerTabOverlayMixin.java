package com.flpv.mixin;

import com.flpv.client.hud.TabList;
import java.util.Collection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerTabOverlay.class})
public class PlayerTabOverlayMixin {
   @Inject(
      method = {"render", "m_280406_", "m_280456_", "m_94541_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onRender(GuiGraphics var1, int var2, Scoreboard var3, Objective var4, CallbackInfo var5) {
      Minecraft var6 = Minecraft.getInstance();
      if (var6.getConnection() != null && var6.level != null) {
         Collection var7 = var6.getConnection().getOnlinePlayers();
         if (!var7.isEmpty()) {
            TabList.render(var6, var1, var7);
            var5.cancel();
         }
      }
   }
}
