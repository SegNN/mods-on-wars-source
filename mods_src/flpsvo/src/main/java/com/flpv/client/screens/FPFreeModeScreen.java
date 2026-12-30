package com.flpv.client.screens;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public final class FPFreeModeScreen extends Screen {
   public static final String URL_ACCOUNT = "https://frontpole.ru/account/security";
   public static final String URL_MAIN = "https://t.me/frontpole";
   public static final String URL_FREE = "https://t.me/frontpolefree";
   private static final String MARK = "Бесплатный режим:";
   private final Screen parent;
   private final FPFreeModeScreen.Missing missing;
   private final String serverSentence;
   private final List<FPFreeModeScreen.Card> cards = new ArrayList<>();
   private long openedAt;
   private static final int CHIP_CLEAR = 10;
   private int contentW;
   private int cardX;
   private int headTop;
   private int cardsTop;
   private int menuY;
   private final int[] cardY = new int[3];
   private final int[] cardH = new int[3];
   private int btnColW;

   public FPFreeModeScreen(Screen var1, FPFreeModeScreen.Missing var2, String var3) {
      super(Component.literal("Остался один шаг"));
      this.parent = var1;
      this.missing = var2;
      this.serverSentence = var3;
   }

   public static String freeModeSentence(Component var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = ChatFormatting.stripFormatting(var0.getString());
         if (var1 == null) {
            return null;
         } else {
            int var2 = var1.indexOf("Бесплатный режим:");
            if (var2 < 0) {
               return null;
            } else {
               int var3 = var1.indexOf(10, var2);
               return (var3 < 0 ? var1.substring(var2) : var1.substring(var2, var3)).trim();
            }
         }
      }
   }

   public static FPFreeModeScreen.Missing missingOf(String var0) {
      String var1 = var0.toLowerCase(Locale.ROOT);
      if (var1.contains("привяж")) {
         return FPFreeModeScreen.Missing.TELEGRAM;
      } else {
         return !var1.contains("подпиш") && !var1.contains("канал") && !var1.contains("вступи") && !var1.contains("групп")
            ? FPFreeModeScreen.Missing.UNKNOWN
            : FPFreeModeScreen.Missing.CHANNELS;
      }
   }

   protected void init() {
      this.openedAt = Util.getMillis();
      this.cards.clear();
      boolean var1 = this.missing != FPFreeModeScreen.Missing.CHANNELS;
      boolean var2 = this.missing == FPFreeModeScreen.Missing.CHANNELS || this.missing == FPFreeModeScreen.Missing.UNKNOWN;
      FPFreeModeScreen.State var3 = this.missing == FPFreeModeScreen.Missing.CHANNELS ? FPFreeModeScreen.State.DONE : FPFreeModeScreen.State.TODO;
      FPFreeModeScreen.State var4 = this.missing == FPFreeModeScreen.Missing.CHANNELS
         ? FPFreeModeScreen.State.TODO
         : (this.missing == FPFreeModeScreen.Missing.UNKNOWN ? FPFreeModeScreen.State.TODO : FPFreeModeScreen.State.NEXT);
      this.cards
         .add(
            new FPFreeModeScreen.Card(
               1,
               "Привяжи Telegram",
               "Личный кабинет на frontpole.ru → «Почта и вход» → Telegram.",
               var3,
               List.of(
                  new FPFreeModeScreen.Btn(
                     "Открыть личный кабинет", var1 ? FPScreenStyle.Kind.PRIMARY : FPScreenStyle.Kind.DARK, () -> open("https://frontpole.ru/account/security")
                  )
               )
            )
         );
      this.cards
         .add(
            new FPFreeModeScreen.Card(
               2,
               "Подпишись на @frontpole и @frontpolefree",
               "На оба канала, тем же Telegram, что привязан к аккаунту.",
               var4,
               List.of(
                  new FPFreeModeScreen.Btn(
                     "Открыть @frontpole", var2 ? FPScreenStyle.Kind.PRIMARY : FPScreenStyle.Kind.DARK, () -> open("https://t.me/frontpole")
                  ),
                  new FPFreeModeScreen.Btn(
                     "Открыть @frontpolefree", var2 ? FPScreenStyle.Kind.PRIMARY : FPScreenStyle.Kind.DARK, () -> open("https://t.me/frontpolefree")
                  )
               )
            )
         );
      this.cards
         .add(
            new FPFreeModeScreen.Card(
               3,
               "Зайди снова",
               FPLastServer.address() != null ? "Сервер: " + FPLastServer.label() : "Выбери сервер в списке.",
               FPFreeModeScreen.State.LAST,
               List.of(new FPFreeModeScreen.Btn("Зайти снова", FPScreenStyle.Kind.OUTLINE, this::rejoin))
            )
         );
      this.layoutAndAdd();
   }

   private void layoutAndAdd() {
      Font var1 = this.font;
      this.contentW = Math.min(480, this.width - 24);
      this.cardX = (this.width - this.contentW) / 2;
      this.btnColW = 0;

      for (FPFreeModeScreen.Card var3 : this.cards) {
         for (FPFreeModeScreen.Btn var5 : var3.buttons) {
            this.btnColW = Math.max(this.btnColW, var1.width(var5.label) + 16);
         }
      }

      this.btnColW = Math.max(112, Math.min(this.btnColW, this.contentW / 2 - 10));
      int var18 = this.textWidth();
      int[] var19 = new int[3];
      int var20 = 0;

      for (int var21 = 0; var21 < 3; var21++) {
         FPFreeModeScreen.Card var6 = this.cards.get(var21);
         int var7 = textHeight(var1, var6, var18);
         int var8 = var6.buttons.size() * 18 + (var6.buttons.size() - 1) * 3;
         var19[var21] = Math.max(var7 + (var6.state == FPFreeModeScreen.State.LAST ? 12 : 16), var8 + 12);
         var20 += var19[var21];
      }

      int var22 = this.height >= 300 ? 8 : 6;
      byte var23 = 40;
      byte var24 = 20;
      int var25 = var23 + var20 + var22 * 2 + 10 + var24;
      int var9 = Math.max(10, (this.height - var25) / 2);
      this.headTop = var9;
      this.cardsTop = var9 + var23;
      int var10 = this.cardsTop;

      for (int var11 = 0; var11 < 3; var11++) {
         this.cardY[var11] = var10;
         this.cardH[var11] = var19[var11];
         FPFreeModeScreen.Card var12 = this.cards.get(var11);
         int var13 = this.cardX + this.contentW - 8 - this.btnColW;
         int var14 = var12.buttons.size() * 18 + (var12.buttons.size() - 1) * 3;
         int var15 = var10 + (var19[var11] - var14) / 2;

         for (FPFreeModeScreen.Btn var17 : var12.buttons) {
            var17.setX(var13);
            var17.setY(var15);
            var17.setWidth(this.btnColW);
            this.addRenderableWidget(var17);
            var15 += 21;
         }

         var10 += var19[var11] + var22;
      }

      this.menuY = var10 + 10 - var22;
      FPFreeModeScreen.Btn var26 = new FPFreeModeScreen.Btn("В меню", FPScreenStyle.Kind.DARK, () -> this.minecraft.setScreen(new TitleScreen()));
      var26.setWidth(120);
      var26.setX(this.width / 2 - 60);
      var26.setY(this.menuY);
      var26.setHeight(20);
      this.addRenderableWidget(var26);
   }

   private int textWidth() {
      return this.contentW - 8 - this.btnColW - 10 - 36;
   }

   private static int textHeight(Font var0, FPFreeModeScreen.Card var1, int var2) {
      int var3 = Math.min(2, var0.split(Component.literal(var1.title), var2).size());
      int var4 = Math.min(2, var0.split(Component.literal(var1.hint), var2).size());
      return var3 * 10 + 3 + var4 * 9;
   }

   private static void open(String var0) {
      Util.getPlatform().openUri(var0);
   }

   private void rejoin() {
      String var1 = FPLastServer.address();
      ServerData var2 = FPLastServer.data();
      Object var3 = this.parent != null ? this.parent : new JoinMultiplayerScreen(new TitleScreen());
      if (var1 != null && ServerAddress.isValidAddress(var1)) {
         ConnectScreen.startConnecting((Screen)var3, this.minecraft, ServerAddress.parseString(var1), var2, false);
      } else {
         this.minecraft.setScreen(new JoinMultiplayerScreen(new TitleScreen()));
      }
   }

   public void onClose() {
      this.minecraft.setScreen((Screen)(this.parent != null ? this.parent : new TitleScreen()));
   }

   public boolean shouldCloseOnEsc() {
      return true;
   }

   public FPFreeModeScreen.Missing missing() {
      return this.missing;
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      FPScreenStyle.background(var1, this.width, this.height, 1.0F);
      Font var5 = this.font;
      long var6 = Util.getMillis();
      int var8 = this.cardX;
      FPScreenStyle.shield(var1, var8, this.headTop, 32, 1.0F);
      var1.pose().pushPose();
      var1.pose().translate(var8 + 42, this.headTop + 1, 0.0F);
      var1.pose().scale(2.0F, 2.0F, 1.0F);
      var1.drawString(var5, this.title, 0, 0, -855310, false);
      var1.pose().popPose();
      String var9 = this.missing == FPFreeModeScreen.Missing.UNKNOWN && this.serverSentence != null
         ? this.serverSentence
         : "Бесплатный режим: сделай отмеченный шаг и зайди снова";
      var1.drawString(var5, var5.plainSubstrByWidth(var9, this.width - var8 - 42 - 8), var8 + 42, this.headTop + 22, -6645094, false);
      boolean var10 = (var6 - this.openedAt) / 600L % 2L == 0L;

      for (int var11 = 0; var11 < 3; var11++) {
         this.drawCard(var1, var5, this.cards.get(var11), this.cardX, this.cardY[var11], this.contentW, this.cardH[var11], var10);
      }

      super.render(var1, var2, var3, var4);
   }

   private void drawCard(GuiGraphics var1, Font var2, FPFreeModeScreen.Card var3, int var4, int var5, int var6, int var7, boolean var8) {
      boolean var9 = var3.state == FPFreeModeScreen.State.TODO;
      FPScreenStyle.fill(var1, var4, var5, var4 + var6, var5 + var7, var9 ? -15919840 : -15329770);
      FPScreenStyle.frame(var1, var4, var5, var6, var7, var9 ? -13721089 : -14013910);
      if (var9) {
         FPScreenStyle.fill(var1, var4, var5, var4 + 3, var5 + var7, -13721089);
      }

      byte var10 = 18;
      int var11 = var4 + 8;
      int var12 = var5 + (var7 - var10) / 2;
      if (var3.state == FPFreeModeScreen.State.DONE) {
         FPScreenStyle.fill(var1, var11, var12, var11 + var10, var12 + var10, -14935012);
         FPScreenStyle.frame(var1, var11, var12, var10, var10, -12763843);
         check(var1, var11 + 4, var12 + 5, -6645094);
      } else {
         FPScreenStyle.fill(var1, var11, var12, var11 + var10, var12 + var10, var9 ? -13721089 : -14935012);
         FPScreenStyle.frame(var1, var11, var12, var10, var10, var9 ? -8731649 : -12763843);
         String var13 = Integer.toString(var3.number);
         var1.drawString(var2, var13, var11 + (var10 - var2.width(var13)) / 2 + 1, var12 + 5, var9 ? -15921907 : -6645094, false);
      }

      int var26 = var4 + 8 + var10 + 10;
      int var14 = this.textWidth();
      List var15 = var2.split(Component.literal(var3.title), var14);
      List var16 = var2.split(Component.literal(var3.hint), var14);
      int var17 = Math.min(2, var15.size());
      int var18 = Math.min(2, var16.size());
      int var19 = var5 + (var7 - (var17 * 10 + 3 + var18 * 9)) / 2;
      if (var3.state != FPFreeModeScreen.State.LAST) {
         var19 = Math.max(var19, var5 + 10);
      }
      String var20 = switch (var3.state) {
         case TODO -> "НУЖНО СДЕЛАТЬ";
         case DONE -> "ГОТОВО";
         case NEXT -> "ДАЛЕЕ";
         case LAST -> null;
      };
      int var21 = var3.state == FPFreeModeScreen.State.DONE ? -6645094 : -855310;

      for (int var22 = 0; var22 < var17; var22++) {
         var1.drawString(var2, (FormattedCharSequence)var15.get(var22), var26, var19 + var22 * 10, var21, false);
      }

      if (var20 != null) {
         int var27 = var2.width(var20) + 8;
         int var23 = var26 - 4;
         int var24 = var5 - 5;
         boolean var25 = var3.state == FPFreeModeScreen.State.TODO;
         FPScreenStyle.fill(var1, var23, var24, var23 + var27, var24 + 11, var25 ? (var8 ? -13721089 : -13392897) : -14935012);
         FPScreenStyle.frame(var1, var23, var24, var27, 11, var25 ? -8731649 : -12763843);
         var1.drawString(var2, var20, var23 + 4, var24 + 2, var25 ? -15921907 : -6645094, false);
      }

      int var28 = var19 + var17 * 10 + 3;

      for (int var29 = 0; var29 < var18; var29++) {
         var1.drawString(var2, (FormattedCharSequence)var16.get(var29), var26, var28, var3.state == FPFreeModeScreen.State.DONE ? -10724260 : -6645094, false);
         var28 += 9;
      }
   }

   private static void check(GuiGraphics var0, int var1, int var2, int var3) {
      int[][] var4 = new int[][]{{0, 3}, {1, 4}, {2, 5}, {3, 4}, {4, 3}, {5, 2}, {6, 1}, {7, 0}};

      for (int[] var8 : var4) {
         FPScreenStyle.fill(var0, var1 + var8[0], var2 + var8[1], var1 + var8[0] + 2, var2 + var8[1] + 2, var3);
      }
   }

   public boolean press(String var1) {
      for (GuiEventListener var3 : this.children()) {
         if (var3 instanceof FPFreeModeScreen.Btn var4 && var4.label.equals(var1)) {
            var4.onPress();
            return true;
         }
      }

      return false;
   }

   private static final class Btn extends AbstractButton {
      private final String label;
      private final FPScreenStyle.Kind kind;
      private final Runnable action;

      Btn(String var1, FPScreenStyle.Kind var2, Runnable var3) {
         super(0, 0, 120, 18, Component.literal(var1));
         this.label = var1;
         this.kind = var2;
         this.action = var3;
      }

      public void onPress() {
         this.action.run();
      }

      protected void renderWidget(GuiGraphics var1, int var2, int var3, float var4) {
         FPScreenStyle.plate(var1, this.getX(), this.getY(), this.width, this.height, this.label, this.isHoveredOrFocused(), this.kind, this.active);
      }

      protected void updateWidgetNarration(NarrationElementOutput var1) {
         this.defaultButtonNarrationText(var1);
      }
   }

   private record Card(int number, String title, String hint, FPFreeModeScreen.State state, List<FPFreeModeScreen.Btn> buttons) {
   }

   public static enum Missing {
      TELEGRAM,
      CHANNELS,
      UNKNOWN;
   }

   private static enum State {
      DONE,
      TODO,
      NEXT,
      LAST;
   }
}
