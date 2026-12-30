package com.flpv.mixin;

import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent.BossBarColor;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BossHealthOverlay.class})
public abstract class BossHealthOverlayMixin {
   @Inject(
      method = {"m_280652_", "render"},
      at = {@At("HEAD")},
      remap = false
   )
   @Dynamic("SRG method name is required in production when no refmap is loaded.")
   private void flpv$removeTicketBars(GuiGraphics var1, CallbackInfo var2) {
      Map<UUID, LerpingBossEvent> events = ((BossHealthOverlay)(Object)this).events;
      if (events != null && !events.isEmpty()) {
         events.values().removeIf(var0 -> {
            Component var1x = var0.getName();
            return var1x != null && var1x.getString().contains("билетов");
         });

         for (LerpingBossEvent var4 : events.values()) {
            if (var4.getColor() != BossBarColor.WHITE) {
               var4.setColor(BossBarColor.WHITE);
            }
         }
      }
   }
}
