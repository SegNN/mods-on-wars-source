package com.flpv.mixin;

import com.flpv.client.FLPVPlayerFont;
import com.flpv.client.ui.FLPVChatLayout;
import com.mojang.brigadier.suggestion.Suggestion;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({CommandSuggestions.class})
public abstract class CommandSuggestionsMixin {
   @Inject(
      method = {"showSuggestions", "m_93930_"},
      at = {@At("TAIL")},
      remap = false
   )
   private void onShowSuggestionsPost(boolean var1, CallbackInfo var2) {
      try {
         Field var3 = null;

         try {
            var3 = CommandSuggestions.class.getDeclaredField("suggestions");
         } catch (NoSuchFieldException var22) {
            var3 = CommandSuggestions.class.getDeclaredField("f_93866_");
         }

         var3.setAccessible(true);
         Object var4 = var3.get(this);
         if (var4 != null) {
            Field var5 = null;

            try {
               var5 = var4.getClass().getDeclaredField("suggestionList");
            } catch (NoSuchFieldException var21) {
               var5 = var4.getClass().getDeclaredField("f_93949_");
            }

            var5.setAccessible(true);
            List var6 = (List)var5.get(var4);
            int var7 = var6 != null ? var6.size() : 0;
            int var8 = Math.min(var7, 10);
            Field var9 = null;

            try {
               var9 = var4.getClass().getDeclaredField("rect");
            } catch (NoSuchFieldException var20) {
               var9 = var4.getClass().getDeclaredField("f_93947_");
            }

            var9.setAccessible(true);
            Object var10 = var9.get(var4);
            if (var10 != null) {
               int var11 = Minecraft.getInstance().getWindow().getGuiScaledHeight();
               Rect2i var12 = (Rect2i)var10;
               byte var13 = 12;
               int var14 = FLPVChatLayout.getButtonsY(var11) - 2 - var8 * 12;
               var12.setX(var13);
               var12.setY(var14);
               var12.setHeight(var8 * 12);
               if (var6 != null) {
                  Font var15 = Minecraft.getInstance().font;
                  int var16 = var12.getWidth();

                  for (Object var18 : var6) {
                     if (var18 instanceof Suggestion var19) {
                        var16 = Math.max(var16, var15.width(FLPVPlayerFont.player(var19.getText())) + 2);
                     }
                  }

                  var12.setWidth(var16);
               }
            }
         }
      } catch (Throwable var23) {
         var23.printStackTrace();
      }
   }

   @Redirect(
      method = {"renderUsage", "m_280123_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"
      ),
      remap = false,
      require = 0
   )
   private int flpv$usageFont(GuiGraphics var1, Font var2, FormattedCharSequence var3, int var4, int var5, int var6) {
      return var1.drawString(var2, FLPVPlayerFont.restyle(var3), var4, var5, var6);
   }

   @Redirect(
      method = {"renderUsage", "m_280123_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;m_280648_(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"
      ),
      remap = false,
      require = 0
   )
   private int flpv$usageFontSrg(GuiGraphics var1, Font var2, FormattedCharSequence var3, int var4, int var5, int var6) {
      return var1.drawString(var2, FLPVPlayerFont.restyle(var3), var4, var5, var6);
   }
}
