package me.cortex.voxy.client.mixin.minecraft;

import java.util.ArrayList;
import java.util.List;
import me.cortex.voxy.client.core.IGetVoxyRenderSystem;
import me.cortex.voxy.client.core.VoxyRenderSystem;
import me.cortex.voxy.commonImpl.VoxyCommon;
import me.cortex.voxy.commonImpl.VoxyInstance;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({DebugScreenOverlay.class})
public abstract class MixinDebugScreenOverlay {
   @Inject(
      at = {@At("RETURN")},
      method = {"getGameInformation"}
   )
   protected void getGameInformation(CallbackInfoReturnable<List<String>> info) {
      List<String> voxyLines = new ArrayList<>();
      if (!VoxyCommon.isAvailable()) {
         voxyLines.add(ChatFormatting.RED + "voxy-" + VoxyCommon.MOD_VERSION);
      } else {
         VoxyInstance instance = VoxyCommon.getInstance();
         if (instance == null) {
            voxyLines.add(ChatFormatting.YELLOW + "voxy-" + VoxyCommon.MOD_VERSION);
         } else {
            VoxyRenderSystem vrs = null;
            LevelRenderer wr = Minecraft.getInstance().levelRenderer;
            if (wr != null) {
               vrs = ((IGetVoxyRenderSystem)wr).voxy$getRenderSystem();
            }

            voxyLines.add((vrs == null ? ChatFormatting.DARK_GREEN : ChatFormatting.GREEN) + "voxy-" + VoxyCommon.MOD_VERSION);
            List<String> instanceLines = new ArrayList<>();
            instance.addDebug(instanceLines);
            voxyLines.addAll(instanceLines);
            if (vrs != null) {
               List<String> renderLines = new ArrayList<>();
               vrs.addDebugInfo(renderLines);
               voxyLines.addAll(renderLines);
            }

            ((List)info.getReturnValue()).addAll(voxyLines);
         }
      }
   }
}
