package com.flpv.mixin;

import com.flpv.client.ui.FLPVChatLayout;
import com.flpv.util.FLPVPlayerText;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CommandSuggestions.SuggestionsList;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SuggestionsList.class})
public abstract class SuggestionsListMixin {
   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void onInitPost(CallbackInfo var1) {
      try {
         Field var2 = null;

         try {
            var2 = this.getClass().getDeclaredField("rect");
         } catch (NoSuchFieldException var9) {
            var2 = this.getClass().getDeclaredField("f_93947_");
         }

         var2.setAccessible(true);
         Rect2i var3 = (Rect2i)var2.get(this);
         if (var3 != null) {
            int var4 = Minecraft.getInstance().getWindow().getGuiScaledHeight();
            int var5 = var3.getHeight() / 12;
            int var6 = Math.min(var5, 10);
            byte var7 = 12;
            int var8 = FLPVChatLayout.getButtonsY(var4) - 2 - var6 * 12;
            var3.setX(var7);
            var3.setY(var8);
            var3.setHeight(var6 * 12);
         }
      } catch (Throwable var10) {
      }
   }

   @Redirect(
      method = {"render", "m_280328_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I"
      ),
      remap = false,
      require = 0
   )
   private int flpv$suggestionFont(GuiGraphics var1, Font var2, String var3, int var4, int var5, int var6) {
      return var1.drawString(var2, flpv$player(var3), var4, var5, var6);
   }

   @Redirect(
      method = {"render", "m_280328_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;m_280488_(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I"
      ),
      remap = false,
      require = 0
   )
   private int flpv$suggestionFontSrg(GuiGraphics var1, Font var2, String var3, int var4, int var5, int var6) {
      return var1.drawString(var2, flpv$player(var3), var4, var5, var6);
   }

   @Unique
   private static FormattedCharSequence flpv$player(String var0) {
      return FormattedCharSequence.forward(var0 == null ? "" : var0, Style.EMPTY.withFont(FLPVPlayerText.CHAT_FONT));
   }
}
