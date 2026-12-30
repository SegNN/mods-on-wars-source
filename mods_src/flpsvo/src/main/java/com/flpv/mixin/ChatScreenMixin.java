package com.flpv.mixin;

import com.flpv.client.FLPVClientData;
import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.ui.FLPVChatLayout;
import com.flpv.client.ui.IFLPVChatComponent;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ChatScreen.class})
public abstract class ChatScreenMixin extends Screen {
   protected ChatScreenMixin(Component var1) {
      super(var1);
   }

   @Unique
   private EditBox flpv$getChatInput() {
      for (GuiEventListener var2 : this.children()) {
         if (var2 instanceof EditBox var3) {
            return var3;
         }
      }

      for (Field var4 : ChatScreen.class.getDeclaredFields()) {
         if (EditBox.class.isAssignableFrom(var4.getType())) {
            try {
               var4.setAccessible(true);
               return (EditBox)var4.get(this);
            } catch (Throwable var6) {
            }
         }
      }

      return null;
   }

   @Unique
   private void flpv$layoutChatWidgets() {
      EditBox var1 = this.flpv$getChatInput();
      FLPVChatLayout.applyInputBox(var1, this.height, this.font);
      if (var1 != null) {
         this.setFocused(var1);
      }
   }

   @Unique
   private void flpv$focusChatInput() {
      EditBox var1 = this.flpv$getChatInput();
      if (var1 != null) {
         var1.setFocused(true);
         this.setFocused(var1);
      }
   }

   @Unique
   private void flpv$channel(int var1) {
      FLPVClientData.activeChatTab = var1;
      EditBox var2 = this.flpv$getChatInput();
      if (var2 != null) {
         var2.setHint(Component.literal(var1 == 1 ? "НРП: ВИДЯТ РЯДОМ (TAB — РП)" : "ВВЕДИТЕ СООБЩЕНИЕ"));
      }

      this.flpv$focusChatInput();
   }

   @Unique
   private void flpv$addTabButtons() {
      int var1 = FLPVChatLayout.getHeaderY(this.height);

      for (int var2 = 0; var2 < FLPVChatLayout.TABS.length; var2++) {
         final int var2x = var2;
         this.addRenderableWidget(new AbstractWidget(FLPVChatLayout.channelX(var2x), var1, 30, 13, Component.empty()) {
            protected void renderWidget(GuiGraphics var1, int var2x, int var3, float var4) {
            }

            public void setFocused(boolean var1) {
            }

            public boolean isFocused() {
               return false;
            }

            public boolean mouseClicked(double var1, double var3, int var5) {
               if (var5 == 0 && this.active && this.visible && this.isMouseOver(var1, var3)) {
                  FLPVMenusDesign.playClickSound();
                  ChatScreenMixin.this.flpv$channel(var2x);
                  return true;
               } else {
                  return false;
               }
            }

            protected void updateWidgetNarration(NarrationElementOutput var1) {
            }
         });
      }
   }

   @ModifyVariable(
      method = {"handleChatInput", "m_241797_"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0,
      remap = false
   )
   private String flpv$nrpLine(String var1) {
      String var2 = var1 == null ? "" : var1.trim();
      if (!var2.isEmpty() && !var2.startsWith("/")) {
         boolean var3 = var2.startsWith("((");
         if (!var3 && FLPVClientData.activeChatTab != 1) {
            return var1;
         } else {
            if (var3) {
               var2 = var2.substring(2).trim();
               if (var2.endsWith("))")) {
                  var2 = var2.substring(0, var2.length() - 2).trim();
               }
            }

            return var2.isEmpty() ? "" : "/looc " + var2;
         }
      } else {
         return var1;
      }
   }

   @Unique
   private void flpv$addScrollbar() {
      int var1 = FLPVChatLayout.getHistoryTopY(this.height);
      int var2 = FLPVChatLayout.getHistoryBottomY(this.height);
      byte var3 = 8;
      short var4 = 236;
      int var5 = var3 + var4 - 7;
      int var6 = var1 + 2;
      byte var7 = 5;
      int var8 = Math.max(10, var2 - 2 - var6);
      this.addRenderableWidget(new ChatScreenMixin.FLPVChatScrollbarWidget(var5, var6, var7, var8));
   }

   @Inject(
      method = {"init", "m_7856_", "a"},
      at = {@At("TAIL")},
      remap = false
   )
   private void onInitPost(CallbackInfo var1) {
      this.flpv$layoutChatWidgets();
      this.flpv$addScrollbar();
      this.flpv$addTabButtons();
      this.flpv$channel(FLPVClientData.activeChatTab);
   }

   @Inject(
      method = {"resize", "m_6574_", "a"},
      at = {@At("TAIL")},
      remap = false
   )
   private void onResizePost(Minecraft var1, int var2, int var3, CallbackInfo var4) {
      this.flpv$layoutChatWidgets();
      this.flpv$focusChatInput();
   }

   @Inject(
      method = {"insertText", "m_6697_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$skipCardInsertion(String var1, boolean var2, CallbackInfo var3) {
      if (var1 != null && var1.startsWith("flpv:announce:")) {
         var3.cancel();
      }
   }

   @Inject(
      method = {"moveInHistory", "m_95588_", "a"},
      at = {@At("TAIL")},
      remap = false
   )
   private void onMoveInHistoryPost(int var1, CallbackInfo var2) {
      EditBox var3 = this.flpv$getChatInput();
      this.flpv$focusChatInput();
   }

   @Inject(
      method = {"keyPressed", "m_7933_", "a"},
      at = {@At("TAIL")},
      remap = false
   )
   private void onKeyPressedPost(int var1, int var2, int var3, CallbackInfoReturnable<Boolean> var4) {
      if (var1 == 265 || var1 == 264) {
         this.flpv$focusChatInput();
      }
   }

   @Inject(
      method = {"keyPressed", "m_7933_", "a"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onKeyPressedPre(int var1, int var2, int var3, CallbackInfoReturnable<Boolean> var4) {
      EditBox var5 = this.flpv$getChatInput();
      if (var5 != null && this.getFocused() != var5) {
         this.setFocused(var5);
         var5.setFocused(true);
      }

      if (var1 == 258 && var5 != null && var5.getValue().isEmpty()) {
         this.flpv$channel(1 - FLPVClientData.activeChatTab);
         var4.setReturnValue(true);
      }
   }

   @Redirect(
      method = {"render", "m_88315_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"
      ),
      remap = false,
      require = 0
   )
   private void redirectFillMojang(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6) {
   }

   @Redirect(
      method = {"render", "m_88315_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;m_280509_(IIIII)V"
      ),
      remap = false,
      require = 0
   )
   private void redirectFillSrg(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6) {
   }

   @Unique
   public static class FLPVChatScrollbarWidget extends AbstractWidget {
      private boolean dragging = false;

      public FLPVChatScrollbarWidget(int var1, int var2, int var3, int var4) {
         super(var1, var2, var3, var4, Component.empty());
      }

      public void renderWidget(GuiGraphics var1, int var2, int var3, float var4) {
         ChatComponent var5 = Minecraft.getInstance().gui.getChat();
         if (var5 instanceof IFLPVChatComponent var6) {
            int var7 = var6.getFlpvTrimmedMessagesSize();
            int var8 = var5.getLinesPerPage();
            int var9 = var7 - var8;
            int var10 = var6.getFlpvChatScrollbarPos();
            int var11 = this.getX();
            int var12 = this.getY();
            int var13 = this.width;
            int var14 = this.height;
            int var15 = var11 + 1;
            int var16 = Math.max(1, var13 - 3);
            FLPVChatLayout.pxFill(var1, var15, var12, var15 + var16, var12 + var14, FLPVChatLayout.alpha(-13423838, 0.7));
            if (var9 > 0) {
               byte var17 = 14;
               int var18 = Math.max(var17, (int)((float)var8 / var7 * var14));
               int var19 = var14 - var18;
               int var20 = var12 + (var19 > 0 ? (int)((float)(var9 - var10) / var9 * var19) : 0);
               var20 = Mth.clamp(var20, var12, var12 + var14 - var18);
               boolean var21 = var2 >= var11 - 6 && var2 <= var11 + var13 + 6 && var3 >= var12 && var3 <= var12 + var14 || this.dragging;
               int var22 = this.dragging ? -990520 : (var21 ? -2307672 : -4217476);
               FLPVChatLayout.pxFill(var1, var15, var20, var15 + var16, var20 + var18, var22);
               if (var6.getFlpvHasNewMessageSinceScroll() && var10 > 0) {
                  FLPVChatLayout.pxFill(var1, var15 - 1, var12 + var14 + 1, var15 + var16 + 1, var12 + var14 + 2.5, -2307672);
               }
            }
         }
      }

      public boolean mouseClicked(double var1, double var3, int var5) {
         if (var5 == 0 && this.visible && this.isMouseOverTrack(var1, var3)) {
            this.dragging = true;
            this.scrollToMouse(var3);
            return true;
         } else {
            return false;
         }
      }

      public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
         if (var5 == 0 && this.dragging) {
            this.scrollToMouse(var3);
            return true;
         } else {
            return false;
         }
      }

      public boolean mouseReleased(double var1, double var3, int var5) {
         if (var5 == 0 && this.dragging) {
            this.dragging = false;
            return true;
         } else {
            return false;
         }
      }

      private boolean isMouseOverTrack(double var1, double var3) {
         int var5 = this.getX();
         int var6 = this.getY();
         return var1 >= var5 - 6 && var1 <= var5 + this.width + 6 && var3 >= var6 && var3 <= var6 + this.height;
      }

      private void scrollToMouse(double var1) {
         ChatComponent var3 = Minecraft.getInstance().gui.getChat();
         if (var3 instanceof IFLPVChatComponent var4) {
            int var5 = var4.getFlpvTrimmedMessagesSize();
            int var6 = var3.getLinesPerPage();
            int var7 = var5 - var6;
            if (var7 > 0) {
               int var8 = this.getY();
               int var9 = this.height;
               byte var10 = 14;
               int var11 = Math.max(var10, (int)((float)var6 / var5 * var9));
               int var12 = var9 - var11;
               float var13;
               if (var12 <= 0) {
                  var13 = 0.0F;
               } else {
                  var13 = (float)(var1 - var8 - var11 / 2.0) / var12;
               }

               var13 = Mth.clamp(var13, 0.0F, 1.0F);
               int var14 = Math.round((1.0F - var13) * var7);
               var4.setFlpvChatScrollbarPos(var14);
            }
         }
      }

      public void setFocused(boolean var1) {
      }

      public boolean isFocused() {
         return false;
      }

      protected void updateWidgetNarration(NarrationElementOutput var1) {
      }
   }
}
