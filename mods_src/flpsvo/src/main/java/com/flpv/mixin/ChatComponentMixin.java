package com.flpv.mixin;

import com.flpv.client.FLPVAuthScreen;
import com.flpv.client.FLPVClientData;
import com.flpv.client.ui.DonateCard;
import com.flpv.client.ui.FLPVChatLayout;
import com.flpv.client.ui.IFLPVChatComponent;
import com.flpv.client.ui.PassCard;
import com.flpv.util.FLPVPlayerText;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.GuiMessage.Line;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.ChatVisiblity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ChatComponent.class})
public abstract class ChatComponentMixin implements IFLPVChatComponent {
   @Unique
   private static Field flpv$fieldTrimmedMessages = null;
   @Unique
   private static Field flpv$fieldScrollbarPos = null;
   @Unique
   private static Field flpv$fieldNewMessageSinceScroll = null;
   @Unique
   private static boolean flpv$fieldsInitialized = false;
   @Unique
   private boolean flpv$framePushed = false;
   private static final ResourceLocation TEN_FONT = FLPVPlayerText.CHAT_TEN;
   @Unique
   private static final String flpv$CARD_MARK = "flpv:announce:";

   @Unique
   private static void flpv$initFields() {
      if (!flpv$fieldsInitialized) {
         flpv$fieldsInitialized = true;

         try {
            for (Field var3 : ChatComponent.class.getDeclaredFields()) {
               var3.setAccessible(true);
               String var4 = var3.getName();
               if (!var4.equals("f_93761_")
                  && !var4.equals("trimmedMessages")
                  && (!List.class.isAssignableFrom(var3.getType()) || !var4.toLowerCase(Locale.ROOT).contains("trimmed"))) {
                  if (!var4.equals("f_93763_") && !var4.equals("chatScrollbarPos") && (var3.getType() != int.class || Modifier.isStatic(var3.getModifiers()))) {
                     if (var4.equals("f_93764_")
                        || var4.equals("newMessageSinceScroll")
                        || var3.getType() == boolean.class && !Modifier.isStatic(var3.getModifiers())) {
                        flpv$fieldNewMessageSinceScroll = var3;
                     }
                  } else {
                     flpv$fieldScrollbarPos = var3;
                  }
               } else {
                  flpv$fieldTrimmedMessages = var3;
               }
            }

            if (flpv$fieldTrimmedMessages == null) {
               ArrayList var6 = new ArrayList();

               for (Field var10 : ChatComponent.class.getDeclaredFields()) {
                  if (List.class.isAssignableFrom(var10.getType())) {
                     var10.setAccessible(true);
                     var6.add(var10);
                  }
               }

               if (var6.size() >= 3) {
                  flpv$fieldTrimmedMessages = (Field)var6.get(2);
               } else if (!var6.isEmpty()) {
                  flpv$fieldTrimmedMessages = (Field)var6.get(var6.size() - 1);
               }
            }
         } catch (Throwable var5) {
         }
      }
   }

   @Unique
   private List<Line> flpv$getTrimmedMessagesList() {
      flpv$initFields();
      if (flpv$fieldTrimmedMessages != null) {
         try {
            return (List<Line>)flpv$fieldTrimmedMessages.get(this);
         } catch (Throwable var2) {
         }
      }

      return Collections.emptyList();
   }

   @Unique
   private int flpv$getScrollbarPosInt() {
      flpv$initFields();
      if (flpv$fieldScrollbarPos != null) {
         try {
            return flpv$fieldScrollbarPos.getInt(this);
         } catch (Throwable var2) {
         }
      }

      return 0;
   }

   @Unique
   private boolean flpv$getNewMessageSinceScrollBool() {
      flpv$initFields();
      if (flpv$fieldNewMessageSinceScroll != null) {
         try {
            return flpv$fieldNewMessageSinceScroll.getBoolean(this);
         } catch (Throwable var2) {
         }
      }

      return false;
   }

   @Override
   public int getFlpvTrimmedMessagesSize() {
      List var1 = this.flpv$getTrimmedMessagesList();
      return var1 != null ? var1.size() : 0;
   }

   @Override
   public int getFlpvChatScrollbarPos() {
      return this.flpv$getScrollbarPosInt();
   }

   @Override
   public boolean getFlpvHasNewMessageSinceScroll() {
      return this.flpv$getNewMessageSinceScrollBool();
   }

   @Override
   public void setFlpvChatScrollbarPos(int var1) {
      flpv$initFields();
      int var2 = Math.max(0, this.getFlpvTrimmedMessagesSize() - ((ChatComponent)(Object)this).getLinesPerPage());
      int var3 = Mth.clamp(var1, 0, var2);
      if (flpv$fieldScrollbarPos != null) {
         try {
            flpv$fieldScrollbarPos.setInt(this, var3);
         } catch (Throwable var6) {
         }
      }

      if (var3 <= 0 && flpv$fieldNewMessageSinceScroll != null) {
         try {
            flpv$fieldNewMessageSinceScroll.setBoolean(this, false);
         } catch (Throwable var5) {
         }
      }
   }

   @Unique
   private static FormattedCharSequence flpv$forceTenFont(FormattedCharSequence var0) {
      return var0 == null
         ? null
         : var1 -> {
            boolean[] var2 = new boolean[]{true};
            Style[] var3 = new Style[2];
            return var0.accept(
               (var3x, var4, var5) -> {
                  if (var2[0]) {
                     var2[0] = false;
                     if (var5 == 32 && var4.isEmpty()) {
                        return true;
                     }
                  }

                  if (var4 != var3[0]) {
                     var3[0] = var4;
                     var3[1] = flpv$readable(
                        var4.getFont() != null && !"default".equals(var4.getFont().getPath())
                           ? (FLPVPlayerText.FONT.equals(var4.getFont()) ? var4.withFont(FLPVPlayerText.CHAT_FONT).withBold(false) : var4.withBold(false))
                           : var4.withFont(TEN_FONT).withBold(false)
                     );
                  }

                  return var1.accept(var3x, var3[1], var5);
               }
            );
         };
   }

   @Unique
   private static Style flpv$readable(Style var0) {
      TextColor var1 = var0.getColor();
      if (var1 == null) {
         return var0;
      } else {
         return switch (var1.getValue()) {
            case 5592405 -> var0.withColor(12299929);
            case 11141120 -> var0.withColor(16735309);
            case 11184810 -> var0.withColor(14866632);
            default -> var0;
         };
      }
   }

   @Unique
   private static boolean flpv$nrpRow(FormattedCharSequence var0) {
      boolean[] var1 = new boolean[1];
      var0.accept((var1x, var2, var3) -> {
         if (var3 == 32 && var2.isEmpty()) {
            return true;
         } else {
            TextColor var4 = var2.getColor();
            var1[0] = var4 != null && (var4.getValue() == 9421296 || var4.getValue() == 15397884);
            return false;
         }
      });
      return var1[0];
   }

   @Unique
   private static String flpv$firstInsertion(FormattedCharSequence var0) {
      if (var0 == null) {
         return null;
      } else {
         String[] var1 = new String[1];
         var0.accept((var1x, var2, var3) -> {
            if (var3 == 32 && var2.isEmpty()) {
               return true;
            } else {
               var1[0] = var2.getInsertion();
               return false;
            }
         });
         return var1[0];
      }
   }

   @Unique
   private static void flpv$linePlate(GuiGraphics var0, FormattedCharSequence var1, int var2, int var3) {
      try {
         Minecraft var4 = Minecraft.getInstance();
         int var5 = var3 >>> 24 & 0xFF;
         if (var5 <= 3) {
            return;
         }

         double var6 = var5 / 255.0;
         double var8 = (Double)var4.options.chatLineSpacing().get();
         int var10 = (int)(9.0 * (var8 + 1.0));
         int var11 = (int)Math.round(-8.0 * (var8 + 1.0) + 4.0 * var8);
         int var12 = var2 - var11;
         int var13 = var12 - var10;
         ChatComponent var14 = var4.gui.getChat();
         int var15 = Mth.ceil(var14.getWidth() / (float)var14.getScale()) + 8;
         String var16 = flpv$firstInsertion(var1);
         if (var16 != null && var16.startsWith("flpv:announce:donate")) {
            DonateCard.line(var0, var1, var16.substring("flpv:announce:".length() + "donate".length()), var13, var12, var15, var2, var6);
            return;
         }

         if (var16 != null && var16.startsWith("flpv:announce:pass")) {
            PassCard.line(var0, var1, var16.substring("flpv:announce:".length() + "pass".length()), var13, var12, var15, var6);
            return;
         }

         if (var16 != null && var16.startsWith("flpv:announce:")) {
            boolean var21 = var16.startsWith("flpv:announce:alert");
            int var18 = var21 ? -1552326 : -2307672;
            int var19 = var21 ? -266071024 : -266331370;
            var0.fill(-2, var13, var15, var12, FLPVChatLayout.alpha(var19, var6));
            var0.fill(-2, var13, 0, var12, FLPVChatLayout.alpha(var18, var6));
            if (var16.endsWith(":head")) {
               var0.fill(0, var13, var15, var13 + 1, FLPVChatLayout.alpha(var18, var6 * 0.45));
            }

            return;
         }

         boolean var17 = var4.screen instanceof ChatScreen;
         if (var1 != null && flpv$nrpRow(var1)) {
            var0.fill(-2, var13, var15, var12, FLPVChatLayout.alpha(-15326674, var6 * (var17 ? 0.75 : 0.78)));
            var0.fill(-2, var13, 0, var12, FLPVChatLayout.alpha(-7355920, var6));
            return;
         }

         if (!var17) {
            var0.fill(-2, var13, var15, var12, FLPVChatLayout.alpha(-15265008, var6 * 0.66));
            var0.fill(-2, var13, -1, var12, FLPVChatLayout.alpha(-2307672, var6 * 0.8));
         }
      } catch (Throwable var20) {
      }
   }

   @ModifyVariable(
      method = {"addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", "m_240964_"},
      at = @At("HEAD"),
      argsOnly = true,
      remap = false
   )
   private Component onAddMessage(Component var1) {
      return var1 == null ? null : applyTenFont(var1);
   }

   @ModifyVariable(
      method = {"addMessage(Lnet/minecraft/network/chat/Component;)V", "m_93791_"},
      at = @At("HEAD"),
      argsOnly = true,
      remap = false,
      require = 0
   )
   private Component onAddMessageSimple(Component var1) {
      return var1 == null ? null : applyTenFont(var1);
   }

   private static Component applyTenFont(Component var0) {
      return applyTenFont(var0, 0);
   }

   private static Component applyTenFont(Component var0, int var1) {
      if (var0 == null) {
         return null;
      } else if (var1 > 48) {
         return var0;
      } else {
         MutableComponent var2 = var0.copy();
         var2.getSiblings().clear();
         boolean var3 = FLPVPlayerText.FONT.equals(var0.getStyle().getFont());
         boolean var4 = var0.getStyle().getFont() != null && "marks".equals(var0.getStyle().getFont().getPath());
         var2.setStyle(var4 ? var0.getStyle() : (var3 ? var0.getStyle().withBold(false) : var0.getStyle().withFont(TEN_FONT).withBold(false)));

         for (Component var6 : var0.getSiblings()) {
            var2.append(applyTenFont(var6, var1 + 1));
         }

         return var2;
      }
   }

   private double getChatAlpha(int var1) {
      if (Minecraft.getInstance().screen instanceof ChatScreen) {
         return 1.0;
      } else {
         List<Line> var2 = this.flpv$getTrimmedMessagesList();
         if (var2 != null && !var2.isEmpty()) {
            double var3 = 0.0;
            double var5 = (Double)Minecraft.getInstance().options.chatOpacity().get();

            for (Line var8 : var2) {
               double var9 = (var1 - var8.addedTime()) / 200.0;
               double var11 = Mth.clamp((1.0 - var9) * 10.0, 0.0, 1.0);
               double var13 = var11 * var5;
               if (var13 > var3) {
                  var3 = var13;
               }
            }

            return var3;
         } else {
            return 0.0;
         }
      }
   }

   @Inject(
      method = {"render", "m_280165_", "a"},
      at = {@At("HEAD")},
      remap = false
   )
   private void onRenderPre(GuiGraphics var1, int var2, int var3, int var4, CallbackInfo var5) {
      this.flpv$framePushed = false;
      if (!Minecraft.getInstance().options.hideGui && Minecraft.getInstance().options.chatVisibility().get() != ChatVisiblity.HIDDEN) {
         boolean var6 = false;
         boolean var7 = false;

         try {
            double var8 = Minecraft.getInstance().getWindow().getGuiScaledHeight();
            boolean var10 = Minecraft.getInstance().screen instanceof ChatScreen;
            int var11 = (int)var8;
            byte var12 = 8;
            short var13 = 236;
            int var14 = FLPVChatLayout.chatBottomY(var11);
            int var15 = FLPVChatLayout.getInputY(var11);
            byte var16 = 16;
            int var17 = FLPVChatLayout.getHistoryBottomY(var11);
            int var18 = FLPVChatLayout.getHistoryTopY(var11);
            byte var19 = 13;
            int var20 = FLPVChatLayout.getHeaderY(var11);
            ResourceLocation var21 = TEN_FONT;
            Font var22 = Minecraft.getInstance().font;
            if (var10) {
               int var23 = Math.max(1, (int)Math.round(FLPVChatLayout.guiScale() * 0.5));
               int var25 = var12 + var13;
               var1.fill(var12, var20, var25, var14, -652799216);
               var1.fill(var12, var20, var25, var18, 1075517203);
               FLPVChatLayout.pxFrame(var1, var12, var20, var25, var14, 1, -13423838);
               FLPVChatLayout.pxLineH(var1, var12, var25, var20, var23, FLPVChatLayout.alpha(-2307672, 0.35));
               FLPVChatLayout.pxLineH(var1, var12, var12 + 34, var20, var23, -2307672);
               FLPVChatLayout.pxLineH(var1, var12 + 1, var25 - 1, var18, 1, -13423838);
               MutableComponent var26 = Component.literal("ЧАТ").withStyle(var1x -> var1x.withFont(var21));
               var1.drawString(var22, var26, var12 + 7, var20 + (var19 - 9) / 2 + 1, -2307672, false);
               boolean var27 = FLPVClientData.activeChatTab == 1;

               for (int var28 = 0; var28 < FLPVChatLayout.TABS.length; var28++) {
                  boolean var29 = FLPVClientData.activeChatTab == var28;
                  int var30 = FLPVChatLayout.channelX(var28);
                  int var31 = var30 + 30;
                  var1.fill(var30, var20 + 2, var31, var18 - 1, var29 ? -2307672 : -14410216);
                  FLPVChatLayout.pxFrame(var1, var30, var20 + 2, var31, var18 - 1, 1, var29 ? -990520 : -12963544);
                  MutableComponent var32 = Component.literal(FLPVChatLayout.TABS[var28]).withStyle(var1x -> var1x.withFont(var21));
                  var1.drawString(var22, var32, var30 + (30 - var22.width(var32)) / 2 + 1, var20 + (var19 - 9) / 2 + 1, var29 ? -15068147 : -6056318, false);
               }

               int var43 = var12 + 3;
               int var44 = var12 + var13 - 3;
               int var45 = var15 + 2;
               int var46 = var14 - 1;
               var1.fill(var43, var45, var44, var46, -435287030);
               FLPVChatLayout.pxFrame(var1, var43, var45, var44, var46, 1, -12963544);
               FLPVChatLayout.pxLineV(var1, var43, var45, var46, Math.max(2, var23), var27 ? -7355920 : -2307672);
               String var47 = "";

               try {
                  var47 = FLPVAuthScreen.getKeyboardLayoutLanguage();
               } catch (Throwable var40) {
               }

               if (var47 == null) {
                  var47 = "";
               }

               MutableComponent var33 = Component.literal(var47).withStyle(var1x -> var1x.withFont(var21));
               int var34 = var22.width(var33);
               int var35 = Math.max(18, var34 + 6);
               int var36 = var44 - 2;
               int var37 = var36 - var35;
               int var38 = var45 + 1;
               int var39 = var46 - 1;
               var1.fill(var37, var38, var36, var39, -14410216);
               FLPVChatLayout.pxFrame(var1, var37, var38, var36, var39, 1, -12963544);
               FLPVChatLayout.pxLineH(var1, var37, var36, var39 - 1.0 / FLPVChatLayout.guiScale() * Math.max(2, var23), Math.max(2, var23), -15856630);
               var1.drawString(var22, var33, var37 + (var35 - var34) / 2 + 1, var38 + (var39 - var38 - 8) / 2, -2307672, false);
            }

            var1.enableScissor(var12 + 2, var18 + 2, var12 + var13 - 10, var17 - 2);
            var7 = true;
            byte var42 = 8;
            int var24 = var17 - 5 - ((int)var8 - 40);
            var1.pose().pushPose();
            var6 = true;
            var1.pose().translate(var42, var24, 0.0F);
            this.flpv$framePushed = true;
         } catch (Throwable var41) {
            if (var6) {
               var1.pose().popPose();
            }

            if (var7) {
               var1.disableScissor();
            }

            this.flpv$framePushed = false;
         }
      }
   }

   @Inject(
      method = {"render", "m_280165_", "a"},
      at = {@At("RETURN")},
      remap = false
   )
   private void onRenderPost(GuiGraphics var1, int var2, int var3, int var4, CallbackInfo var5) {
      if (this.flpv$framePushed) {
         this.flpv$framePushed = false;
         var1.pose().popPose();
         var1.disableScissor();
      }
   }

   @Inject(
      method = {"screenToChatX", "m_240491_", "c"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onScreenToChatX(double var1, CallbackInfoReturnable<Double> var3) {
      double var4 = var1 - 8.0;
      double var6 = ((ChatComponent)(Object)this).getScale();
      var3.setReturnValue(var4 / var6 - 4.0);
   }

   @Inject(
      method = {"screenToChatY", "m_240485_", "d"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onScreenToChatY(double var1, CallbackInfoReturnable<Double> var3) {
      double var4 = Minecraft.getInstance().getWindow().getGuiScaledHeight();
      int var6 = (int)var4;
      double var7 = FLPVChatLayout.getHistoryBottomY(var6);
      double var9 = var7 - 5.0 - (var4 - 40.0);
      double var11 = var1 - var9;
      double var13 = ((ChatComponent)(Object)this).getScale();
      double var15 = (Double)Minecraft.getInstance().options.chatLineSpacing().get();
      double var17 = 9.0 * (var15 + 1.0);
      double var19 = var4 - var11 - 40.0;
      var3.setReturnValue(var19 / (var13 * var17));
   }

   @Inject(
      method = {"getWidth", "m_93813_", "e"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onGetWidth(CallbackInfoReturnable<Integer> var1) {
      var1.setReturnValue(220);
   }

   @Inject(
      method = {"getHeight", "m_93814_", "f"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onGetHeight(CallbackInfoReturnable<Integer> var1) {
      var1.setReturnValue(99);
   }

   @Redirect(
      method = {"render", "m_280165_", "a"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"
      ),
      remap = false,
      require = 0
   )
   private void redirectFillPlain(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6) {
   }

   @Redirect(
      method = {"render", "m_280165_", "a"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;m_280509_(IIIII)V"
      ),
      remap = false,
      require = 0
   )
   private void redirectFillPlainSrg(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6) {
   }

   @Redirect(
      method = {"render", "m_280165_", "a"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIIII)V"
      ),
      remap = false,
      require = 0
   )
   private void redirectFillZ(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7) {
   }

   @Redirect(
      method = {"render", "m_280165_", "a"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;m_280046_(IIIIII)V"
      ),
      remap = false,
      require = 0
   )
   private void redirectFillZSrg(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7) {
   }

   @Redirect(
      method = {"render", "m_280165_", "a"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I"
      ),
      remap = false,
      require = 0
   )
   private int redirectDrawStringWithShadow(GuiGraphics var1, Font var2, FormattedCharSequence var3, int var4, int var5, int var6, boolean var7) {
      flpv$linePlate(var1, var3, var5, var6);
      return var1.drawString(var2, flpv$forceTenFont(var3), var4, var5, var6, var7);
   }

   @Redirect(
      method = {"render", "m_280165_", "a"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"
      ),
      remap = false,
      require = 0
   )
   private int redirectDrawStringNoShadow(GuiGraphics var1, Font var2, FormattedCharSequence var3, int var4, int var5, int var6) {
      flpv$linePlate(var1, var3, var5, var6);
      return var1.drawString(var2, flpv$forceTenFont(var3), var4, var5, var6, false);
   }

   @Redirect(
      method = {"render", "m_280165_", "a"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;m_280649_(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I"
      ),
      remap = false,
      require = 0
   )
   private int redirectDrawStringWithShadowSrg(GuiGraphics var1, Font var2, FormattedCharSequence var3, int var4, int var5, int var6, boolean var7) {
      flpv$linePlate(var1, var3, var5, var6);
      return var1.drawString(var2, flpv$forceTenFont(var3), var4, var5, var6, var7);
   }

   @Redirect(
      method = {"render", "m_280165_", "a"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;m_280648_(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"
      ),
      remap = false,
      require = 0
   )
   private int redirectDrawStringNoShadowSrg(GuiGraphics var1, Font var2, FormattedCharSequence var3, int var4, int var5, int var6) {
      flpv$linePlate(var1, var3, var5, var6);
      return var1.drawString(var2, flpv$forceTenFont(var3), var4, var5, var6, false);
   }
}
