package com.flpv.client;

import com.flpv.FLPV;
import com.flpv.util.FLPVPlayerText;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.function.BiFunction;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.Init.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVPlayerFont {
   private static Field formatterField;
   private static WeakReference<EditBox> chatInput = new WeakReference<>(null);
   private static boolean formatterSearched;

   public static boolean isChatInput(Object var0) {
      return var0 != null && var0 == chatInput.get();
   }

   public static FormattedCharSequence player(String var0) {
      return FormattedCharSequence.forward(var0 == null ? "" : var0, Style.EMPTY.withFont(FLPVPlayerText.CHAT_FONT));
   }

   private FLPVPlayerFont() {
   }

   public static FormattedCharSequence restyle(FormattedCharSequence var0) {
      return var0 == null
         ? null
         : var1 -> var0.accept((var1x, var2, var3) -> var1.accept(var1x, isDefault(var2) ? var2.withFont(FLPVPlayerText.CHAT_FONT) : var2, var3));
   }

   private static boolean isDefault(Style var0) {
      return var0.getFont() == null || Style.DEFAULT_FONT.equals(var0.getFont());
   }

   @SubscribeEvent
   public static void onChatInit(Post var0) {
      if (var0.getScreen() instanceof ChatScreen var1) {
         try {
            EditBox var8 = null;

            for (Field var6 : ChatScreen.class.getDeclaredFields()) {
               if (EditBox.class.isAssignableFrom(var6.getType())) {
                  var6.setAccessible(true);
                  var8 = (EditBox)var6.get(var1);
                  break;
               }
            }

            if (var8 == null) {
               return;
            }

            chatInput = new WeakReference<>(var8);
            BiFunction var9 = formatterOf(var8);
            if (var9 == null) {
               return;
            }

            if (var9 instanceof FLPVPlayerFont.Wrapped var10) {
               var9 = var10.inner;
            }

            var8.setFormatter(new FLPVPlayerFont.Wrapped(var9, var8));
         } catch (Throwable var7) {
            FLPV.LOGGER.debug("Chat input font: {}", var7.toString());
         }
      }
   }

   private static BiFunction<String, Integer, FormattedCharSequence> formatterOf(EditBox var0) throws IllegalAccessException {
      if (!formatterSearched) {
         formatterSearched = true;

         for (Field var4 : EditBox.class.getDeclaredFields()) {
            if (BiFunction.class.isAssignableFrom(var4.getType())) {
               var4.setAccessible(true);
               formatterField = var4;
               break;
            }
         }
      }

      return formatterField == null ? null : (BiFunction)formatterField.get(var0);
   }

   private record Wrapped(BiFunction<String, Integer, FormattedCharSequence> inner, EditBox input)
      implements BiFunction<String, Integer, FormattedCharSequence> {
      public FormattedCharSequence apply(String var1, Integer var2) {
         return FLPVPlayerFont.restyle(this.inner.apply(var1, var2));
      }
   }
}
