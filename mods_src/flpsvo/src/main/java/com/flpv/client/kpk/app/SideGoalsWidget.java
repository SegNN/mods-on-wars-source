package com.flpv.client.kpk.app;

import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.MenuSection;
import com.flpv.client.kpk.TabletHomeData;
import com.flpv.client.ui.UiFont;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;

public final class SideGoalsWidget extends StyledApp {
   private static boolean known;
   private static boolean has;
   private static boolean manage;
   private static boolean org;
   private static String label = "";
   private static final List<SideGoalsWidget.Goal> GOALS = new ArrayList<>();
   private static long receivedAt;
   private static String resultText = "";
   private static boolean resultOk;
   private static boolean resultFresh;
   private static int version;
   private static final int GROUND = -15133422;
   private static final int LINE = -11911374;
   private static final int FIELD = -15593716;
   private static final int THIN = -14410216;
   private static final int DIM = -5003631;
   private static final int DARK_RED = -9556958;
   private final Consumer<MenuSection> opener;
   private boolean adding;
   private SideGoalsWidget.Goal removing;
   private int addKind;
   private long saidAt;
   private final AppWindow.Field textField = new AppWindow.Field("Например: накопить на вертолёт", 60);
   private final AppWindow.Field amountField = new AppWindow.Field("Сумма", 8);

   public SideGoalsWidget(Consumer<MenuSection> var1) {
      super(() -> {});
      this.opener = var1;
      this.amountField.numeric = true;
      this.showAtOnce();
      this.ask();
   }

   public void ask() {
      AppsClient.send("goal", 1);
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         has = var1.readBoolean();
         GOALS.clear();
         if (has) {
            label = var1.readUtf(48);
            manage = var1.readBoolean();
            org = var1.readBoolean();
            int var2 = Math.min(10, var1.readVarInt());

            for (int var3 = 0; var3 < var2; var3++) {
               GOALS.add(
                  new SideGoalsWidget.Goal(
                     var1.readInt(), var1.readUtf(120), var1.readByte(), var1.readLong(), var1.readLong(), var1.readLong(), var1.readBoolean()
                  )
               );
            }
         } else {
            manage = false;
         }

         receivedAt = System.currentTimeMillis();
         known = true;
      } else if (var0 == 2) {
         resultOk = var1.readBoolean();
         resultText = var1.readUtf(160);
         resultFresh = true;
      }

      version++;
   }

   public static int version() {
      return version;
   }

   public static void goals(TabletHomeData var0) {
      var0.goalsKnown = known;
      var0.side = has;
      var0.manage = known && has && manage;
      var0.goalsTitle = !org ? "Цели стороны" : (label.startsWith("ЧВК ") ? "Цели ЧВК «" + label.substring(4) + "»" : "Цели ЧВК");
      var0.goals = var0.open = 0;
      if (known && has) {
         long var1 = System.currentTimeMillis() - receivedAt;

         for (int var3 = 0; var3 < 2; var3++) {
            for (SideGoalsWidget.Goal var5 : GOALS) {
               if (var5.done() == (var3 == 1)) {
                  if (!var5.done()) {
                     var0.open++;
                  }

                  if (var0.goals != 3) {
                     int var6 = var0.goals++;
                     var0.goalId[var6] = var5.id();
                     var0.goalKind[var6] = var5.kind();
                     var0.goal[var6] = var5.text();
                     var0.goalLeft[var6] = var5.done() ? "" : left(var5.msLeft() - var1);
                     var0.got[var6] = var5.progress();
                     var0.need[var6] = var5.target();
                     var0.done[var6] = var5.done();
                  }
               }
            }
         }
      }
   }

   private static String left(long var0) {
      long var2 = Math.max(0L, var0) / 60000L;
      long var4 = var2 / 60L;
      long var6 = var4 / 24L;
      if (var6 < 1L) {
         return var4 >= 1L ? "ещё " + var4 + " ч" : "ещё " + Math.max(1L, var2) + " мин";
      } else {
         return "ещё "
            + var6
            + (
               var6 % 10L == 1L && var6 % 100L != 11L
                  ? " день"
                  : (var6 % 10L < 2L || var6 % 10L > 4L || var6 % 100L >= 12L && var6 % 100L <= 14L ? " дней" : " дня")
            );
      }
   }

   public void fill(int var1) {
      BankApp.presetDeposit(var1 == 1, org);
      this.opener.accept(MenuSection.BANK);
   }

   public void add() {
      this.adding = true;
      this.addKind = 0;
      this.textField.set("");
      this.amountField.set("");
      this.focus(this.textField);
   }

   public void remove(int var1) {
      for (SideGoalsWidget.Goal var3 : GOALS) {
         if (var3.id() == var1) {
            this.removing = var3;
         }
      }
   }

   @Override
   protected void update(float var1) {
      if (resultFresh) {
         resultFresh = false;
         this.say(resultText, resultOk);
         this.saidAt = System.currentTimeMillis();
         if (resultOk) {
            this.adding = false;
            this.removing = null;
            this.focus(null);
         }
      }
   }

   public boolean dialogOpen() {
      return this.adding || this.removing != null;
   }

   public boolean shown() {
      return this.dialogOpen() || System.currentTimeMillis() - this.saidAt < 4000L;
   }

   @Override
   public boolean isMouseOver(double var1, double var3) {
      return this.dialogOpen();
   }

   public boolean back() {
      if (!this.dialogOpen()) {
         return false;
      } else {
         this.adding = false;
         this.removing = null;
         this.focus(null);
         return true;
      }
   }

   @Override
   protected boolean backInApp() {
      return this.back();
   }

   @Override
   protected void draw() {
      UiFont.enterCaps();

      try {
         this.setModal(this.dialogOpen());
         this.baseLayer();
         if (this.dialogOpen() && (!known || !has || !manage)) {
            this.back();
         }

         if (this.adding) {
            this.drawAdd();
         }

         if (this.removing != null) {
            this.drawRemove();
         }

         this.drawToast();
      } finally {
         UiFont.exitCaps();
      }
   }

   private float window(float var1, float var2, String var3) {
      this.popupLayer();
      this.absorb(0.0F, 0.0F, this.W, this.H, null);
      this.fill(0.0F, 0.0F, this.W, this.H, -1073018617);
      float var4 = this.W / 2.0F - var1 / 2.0F;
      float var5 = this.H / 2.0F - var2 / 2.0F;
      this.fill(var4, var5, var4 + var1, var5 + var2, -15133422);
      this.outline(var4, var5, var4 + var1, var5 + var2, 1.0F, -11911374);
      this.textMid(var3, var4 + 24.0F, var5 + 32.0F, 21.0F, -1055018, 0);
      return var5;
   }

   private void drawAdd() {
      float var1 = 560.0F;
      float var2 = 346.0F;
      float var3 = this.window(var1, var2, org ? "Новая цель ЧВК" : "Новая цель стороны");
      float var4 = this.W / 2.0F - var1 / 2.0F;
      float var5 = var4 + var1;
      float var6 = var3 + var2;
      this.textMid("Название, до 60 символов", var4 + 24.0F, var3 + 68.0F, 13.0F, -5003631, 0);
      this.field(this.textField, var4 + 24.0F, var3 + 80.0F, var5 - 24.0F, var3 + 118.0F, 15.0F, -1055018, -6056318, -15593716, -11911374, -2307672);
      this.mark("goal:text", var4 + 24.0F, var3 + 80.0F, var5 - 24.0F, var3 + 118.0F);
      this.textMid("Что собираем", var4 + 24.0F, var3 + 138.0F, 13.0F, -5003631, 0);
      float var7 = (var1 - 56.0F) / 2.0F;
      this.kindChip("Доллары", 0, var4 + 24.0F, var3 + 150.0F, var4 + 24.0F + var7, var3 + 184.0F);
      this.kindChip("Трофеи", 1, var4 + 32.0F + var7, var3 + 150.0F, var5 - 24.0F, var3 + 184.0F);
      this.textMid(this.addKind == 1 ? "Сколько трофеев" : "Сколько долларов", var4 + 24.0F, var3 + 204.0F, 13.0F, -5003631, 0);
      this.field(this.amountField, var4 + 24.0F, var3 + 216.0F, var5 - 24.0F, var3 + 254.0F, 15.0F, -1055018, -6056318, -15593716, -11911374, -2307672);
      this.mark("goal:amount", var4 + 24.0F, var3 + 216.0F, var5 - 24.0F, var3 + 254.0F);
      this.textMid("Цель держится 7 дней, её заполняют взносы в казну.", var4 + 24.0F, var3 + 274.0F, 13.0F, -5003631, 0);
      this.btn("Отмена", var4 + 24.0F, var6 - 54.0F, this.W / 2.0F - 8.0F, var6 - 16.0F, -14410216, -1055018, 15.0F, "goal:cancel", this::back);
      long var8 = parse(this.amountField.text);
      if (var8 > 0L && this.textField.text.trim().length() >= 3) {
         this.btn("Поставить", this.W / 2.0F + 8.0F, var6 - 54.0F, var5 - 24.0F, var6 - 16.0F, -2307672, -15068147, 15.0F, "goal:ok", () -> {
            String var3x = this.textField.text.trim();
            int var4x = this.addKind;
            AppsClient.send("goal", 2, var4xx -> {
               var4xx.writeByte(var4x);
               var4xx.writeLong(var8);
               var4xx.writeUtf(var3x, 240);
            });
         });
      } else {
         this.fill(this.W / 2.0F + 8.0F, var6 - 54.0F, var5 - 24.0F, var6 - 16.0F, -14410216);
         this.textMid("Поставить", (this.W / 2.0F + 8.0F + var5 - 24.0F) / 2.0F, var6 - 35.0F, 15.0F, -6056318, 1);
      }

      this.baseLayer();
   }

   private void kindChip(String var1, int var2, float var3, float var4, float var5, float var6) {
      boolean var7 = this.addKind == var2;
      this.btn(var1, var3, var4, var5, var6, var7 ? -2307672 : -14410216, var7 ? -15068147 : -1055018, 15.0F, "goal:kind" + var2, () -> this.addKind = var2);
   }

   private void drawRemove() {
      float var1 = 520.0F;
      float var2 = 178.0F;
      float var3 = this.window(var1, var2, "Снять цель?");
      float var4 = this.W / 2.0F - var1 / 2.0F;
      float var5 = var4 + var1;
      float var6 = var3 + var2;
      this.textMid(this.fit("«" + this.removing.text() + "»", 15.0F, var1 - 48.0F), var4 + 24.0F, var3 + 74.0F, 15.0F, -5003631, 0);
      this.btn("Оставить", var4 + 24.0F, var6 - 54.0F, this.W / 2.0F - 8.0F, var6 - 16.0F, -14410216, -1055018, 15.0F, "goal:delno", this::back);
      int var7 = this.removing.id();
      this.btn(
         "Снять",
         this.W / 2.0F + 8.0F,
         var6 - 54.0F,
         var5 - 24.0F,
         var6 - 16.0F,
         -9556958,
         -1055018,
         15.0F,
         "goal:delyes",
         () -> AppsClient.send("goal", 3, var1x -> var1x.writeInt(var7))
      );
      this.baseLayer();
   }

   private static long parse(String var0) {
      try {
         return var0 != null && !var0.isEmpty() ? Long.parseLong(var0) : 0L;
      } catch (NumberFormatException var2) {
         return 0L;
      }
   }

   @Override
   protected float fieldSize(AppWindow.Field var1) {
      return 15.0F;
   }

   private record Goal(int id, String text, int kind, long target, long progress, long msLeft, boolean done) {
   }
}
