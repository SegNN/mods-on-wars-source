package com.flpv.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

public final class FLPVPlayerText {
   public static final ResourceLocation FONT = new ResourceLocation("flpv", "player");
   public static final ResourceLocation CHAT_FONT = new ResourceLocation("flpv", "chat_player");
   public static final ResourceLocation CHAT_TEN = new ResourceLocation("flpv", "chat_ten");
   public static final int NRP_TAG = 9421296;
   public static final int NRP_TEXT = 15397884;

   private FLPVPlayerText() {
   }

   public static MutableComponent of(String var0) {
      return Component.literal(var0 == null ? "" : var0).withStyle(Style.EMPTY.withFont(FONT).withColor(ChatFormatting.WHITE));
   }

   public static boolean is(Style var0) {
      return var0 != null && FONT.equals(var0.getFont());
   }
}
