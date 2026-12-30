package com.flpv.client.gui.rp;

import com.flpv.client.gui.rp.paper.PaperBook;
import com.flpv.client.gui.rp.paper.PaperUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.FLPVSignatureRenderer;
import com.flpv.data.FLPVSoldierCard;
import com.flpv.network.interaction.FLPVDocumentSyncPacket;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public class FLPVWorkBookScreen extends PaperBook {
   private static final int ROWS = 12;
   private final FLPVDocumentSyncPacket doc;
   private final FLPVSoldierCard card;
   private final List<int[]> signature;
   private boolean sealed;

   public FLPVWorkBookScreen(FLPVDocumentSyncPacket var1) {
      super("Трудовая книжка");
      this.doc = var1;
      this.card = var1.getCard();
      List var2 = this.card == null ? List.of() : FLPVSignatureRenderer.decode(this.card.signature());
      this.signature = var2;
   }

   private int pages() {
      return this.card == null ? 1 : Math.max(1, (this.card.records().size() + 12 - 1) / 12);
   }

   static String side(FLPVDocumentSyncPacket var0) {
      FLPVSoldierCard var1 = var0.getCard();
      return var1 != null ? (var1.faction().isEmpty() ? "Нет" : var1.faction()) : var0.getFactionName();
   }

   static String years(int var0) {
      int var1 = var0 % 100;
      int var2 = var0 % 10;
      return var0 <= 0 ? "" : var0 + (var1 >= 11 && var1 <= 14 ? " лет" : (var2 == 1 ? " год" : (var2 >= 2 && var2 <= 4 ? " года" : " лет")));
   }

   @Override
   protected PaperBook.Mark[] marks() {
      return new PaperBook.Mark[]{new PaperBook.Mark("Служба", -8623541, 0, () -> {}), new PaperBook.Mark("Лицензии", -11904459, -1, this::licences)};
   }

   private void licences() {
      click();
      this.close(() -> Minecraft.getInstance().setScreen(new FLPVLicenceCardScreen(this.doc)));
   }

   @Override
   protected boolean marked(PaperBook.Mark var1) {
      return var1.spread() == 0;
   }

   @Override
   protected boolean sameLeft(int var1, int var2) {
      return true;
   }

   @Override
   protected int coverColor() {
      return -14273761;
   }

   @Override
   protected void cover(FLPVPixelCanvas var1) {
      this.coverText(
         var1,
         new String[]{"Трудовая", "книжка"},
         this.card == null ? "" : "№ " + this.card.number(),
         "ВООРУЖЁННЫЕ СИЛЫ",
         FLPVReportBookScreen.sideWord(side(this.doc))
      );
   }

   @Override
   protected void page(FLPVPixelCanvas var1, int var2, boolean var3) {
      if (var3) {
         this.owner(var1);
      } else {
         this.records(var1, var2);
      }
   }

   private void owner(FLPVPixelCanvas var1) {
      long var2 = this.opened + this.openMs() - 180L;
      float[] var4 = new float[9];

      for (int var5 = 0; var5 < var4.length; var5++) {
         var4[var5] = PaperUi.part(var2, var5 * 60L, 260L);
      }

      var1.text("Трудовая книжка", 102.0F, 47.0F, 200.0F, 18.0F, FLPVPixelCanvas.Align.CENTER, 12.5F, -13949925);
      var1.text(
         this.card == null ? this.doc.getOwnerName() : "№ " + this.card.number(), 102.0F, 65.0F, 200.0F, 11.0F, FLPVPixelCanvas.Align.CENTER, 7.2F, -9148337
      );
      boolean var7 = this.card != null && !this.card.lastName().isEmpty();
      PaperUi.field(var1, "Фамилия", var7 ? this.card.lastName() : "", 102.0F, 86.0F, 200.0F, var4[0]);
      PaperUi.field(
         var1, "Имя", var7 ? this.card.firstName() : (this.card != null ? this.card.nick() : this.doc.getOwnerName()), 102.0F, 113.0F, 200.0F, var4[1]
      );
      PaperUi.field(var1, "Возраст", this.card == null ? "" : years(this.card.age()), 102.0F, 140.0F, 95.0F, var4[2]);
      PaperUi.field(var1, "Сторона", side(this.doc), 207.0F, 140.0F, 95.0F, var4[3]);
      PaperUi.field(
         var1, "Подразделение", this.card == null ? "" : (this.card.unit().isEmpty() ? "Без подразделения" : this.card.unit()), 102.0F, 167.0F, 200.0F, var4[4]
      );
      PaperUi.field(var1, "Звание", this.card == null ? this.doc.getRankName() : this.card.rank(), 102.0F, 194.0F, 95.0F, var4[5]);
      PaperUi.field(var1, "Выслуга", this.card == null ? "" : PaperUi.played(this.card.playedSeconds()), 207.0F, 194.0F, 95.0F, var4[6]);
      if (this.card != null && !this.card.post().isEmpty()) {
         PaperUi.field(var1, "Должность", this.card.post(), 102.0F, 221.0F, 95.0F, var4[7]);
      }

      PaperUi.signature(var1, this.signature, 106.0F, 264.0F, 84.0F, 36.0F, 1.1F, -14404257, PaperUi.part(var2, 420L, 900L));
      var1.hLine(102.0F, 303.0F, 92.0F, -9148337);
      var1.text(this.signature.isEmpty() ? "Подписи нет" : "Подпись владельца", 102.0F, 304.0F, 10.0F, 6.0F, -9148337);
      float var6 = PaperUi.part(var2, 1050L, 420L);
      PaperUi.seal(var1, 265.0F, 284.0F, 30.0F, -12.0F, -11899467, "ВООРУЖЁННЫЕ СИЛЫ", FLPVReportBookScreen.sideWord(side(this.doc)), var6);
      if (var6 >= 0.6F && !this.sealed) {
         this.sealed = true;
         if (this.closing == 0L) {
            PaperUi.stampSound();
         }
      }
   }

   private void records(FLPVPixelCanvas var1, int var2) {
      var1.text("Сведения о службе", 338.0F, 47.0F, 18.0F, 11.0F, -13949925);
      float var3 = 70.0F;
      float var4 = 17.6F;
      float var5 = 354.0F;
      float var6 = 379.0F;
      float var7 = 490.0F;
      float var8 = this.in(0, 420L);

      for (int var9 = 0; var9 <= 13; var9++) {
         var1.hLine(338.0F, var3 + var9 * var4, 200.0F * PaperUi.ease(Mth.clamp(var8 * 1.6F - var9 * 0.04F, 0.0F, 1.0F)), -4609140);
      }

      float var25 = 13.0F * var4 * PaperUi.ease(var8);

      for (float var13 : new float[]{338.0F, var5, var6, var7, 538.0F}) {
         var1.vLine(var13, var3, var25, -4609140);
      }

      String[] var26 = new String[]{"№", "Дата", "Запись", "Кто внёс"};
      float[] var27 = new float[]{338.0F, var5, var6, var7};

      for (int var28 = 0; var28 < 4; var28++) {
         var1.text(var26[var28], var27[var28] + 4.0F, var3, var4, 6.2F, PaperUi.a(7628879, var8));
      }

      List var29 = this.card == null ? List.of() : this.card.records();
      if (var29.isEmpty()) {
         PaperUi.text(
            var1,
            this.card == null
               ? "Сервер ещё старой версии: записей он не ведёт."
               : "Записей пока нет. Их вносят приказы: зачисление, звания, допуски, выговоры.",
            var6 + 4.0F,
            var3 + var4 + 4.0F,
            var7 - var6 - 8.0F,
            6.4F,
            9.0F,
            5,
            PaperUi.a(7628879, var8)
         );
      }

      for (int var30 = 0; var30 < 12; var30++) {
         int var14 = var2 * 12 + var30;
         if (var14 >= var29.size()) {
            break;
         }

         FLPVSoldierCard.Entry var15 = (FLPVSoldierCard.Entry)var29.get(var14);
         float var16 = var3 + (var30 + 1) * var4;
         float var17 = PaperUi.part(this.shown, 160L + var30 * 85L, 260L);
         if (var17 <= 0.0F) {
            break;
         }

         boolean var18 = var15.text().startsWith("Выговор:")
            || var15.text().startsWith("Арест")
            || var15.text().startsWith("Понижен")
            || var15.text().startsWith("Исключён");
         int var19 = var18 ? -5951446 : -13949925;
         var1.text(String.valueOf(var14 + 1), 338.0F, var16, 16.0F, var4, FLPVPixelCanvas.Align.CENTER, 6.2F, -9148337);
         var1.text(PaperUi.date(PaperUi.SHORT, var15.ts()), var5, var16, var6 - var5, var4, FLPVPixelCanvas.Align.CENTER, 6.2F, PaperUi.a(2827291, var17));
         String var20 = var15.text().substring(0, Math.max(1, Math.round(var15.text().length() * var17)));
         float var21 = var7 - var6 - 8.0F;
         boolean var22 = false;
         if (var1.textWidth(var15.text(), 6.8F) <= var21) {
            var1.text(var20, var6 + 4.0F, var16, var4, 6.8F, var19);
         } else {
            List var23 = PaperUi.wrap(var1, var20, 5.8F, var21, 2);

            for (int var24 = 0; var24 < var23.size(); var24++) {
               var1.text((String)var23.get(var24), var6 + 4.0F, var16 + 1.4F + var24 * 7.4F, 7.4F, 5.8F, var19);
            }

            var22 = true;
         }

         PaperUi.line(var1, var15.by(), var7 + 4.0F, var16, 538.0F - var7 - 7.0F, var4, FLPVPixelCanvas.Align.LEFT, 6.2F, PaperUi.a(2372959, var17));
         if (var22 && this.over(338.0F, var16, 200.0F, var4)) {
            this.tip(PaperUi.date(PaperUi.FULL, var15.ts()) + ". " + var15.text() + ". Внёс " + var15.by());
         }
      }

      if (this.pages() > 1) {
         var1.text("Колесо листает страницы, " + (var2 + 1) + " из " + this.pages(), 338.0F, 304.0F, 200.0F, 10.0F, FLPVPixelCanvas.Align.RIGHT, 6.0F, -9148337);
      }
   }

   public void turn(int var1) {
      this.go(Mth.clamp(this.spread + var1, 0, this.pages() - 1));
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      this.turn(var5 < 0.0 ? 1 : -1);
      return true;
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 263 || var1 == 262) {
         this.turn(var1 == 262 ? 1 : -1);
         return true;
      } else if (var1 == 258) {
         this.licences();
         return true;
      } else {
         return super.keyPressed(var1, var2, var3);
      }
   }

   @Override
   protected boolean closeKey(int var1) {
      return super.closeKey(var1) || var1 == 75;
   }
}
