package com.flpv.mixin;

import java.util.Iterator;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({OptionsScreen.class})
public abstract class OptionsScreenMixin extends Screen {
   protected OptionsScreenMixin(Component var1) {
      super(var1);
   }

   @Inject(
      method = {"init", "m_7856_", "a"},
      at = {@At("TAIL")},
      remap = false
   )
   private void flpv$removePackButtons(CallbackInfo var1) {
   }

   private static void removePackWidgets(Iterable<?> var0) {
      Iterator var1 = var0.iterator();

      while (var1.hasNext()) {
         if (var1.next() instanceof Button var3 && isPackButton(var3.getMessage())) {
            var1.remove();
         }
      }
   }

   private static boolean isPackButton(Component var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = var0.getContents() instanceof TranslatableContents var2 ? var2.getKey().toLowerCase() : var0.getString().toLowerCase();
         return var1.contains("resourcepack") || var1.contains("resource_pack") || var1.contains("ресурс");
      }
   }
}
