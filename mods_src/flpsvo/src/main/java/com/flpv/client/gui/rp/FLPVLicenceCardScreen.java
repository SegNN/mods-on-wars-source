package com.flpv.client.gui.rp;

import com.flpv.client.gui.rp.paper.PaperPhoto;
import com.flpv.client.gui.rp.paper.PaperScreen;
import com.flpv.client.gui.rp.paper.PaperUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.FLPVSignatureRenderer;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVSoldierCard;
import com.flpv.network.interaction.FLPVDocumentSyncPacket;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

public class FLPVLicenceCardScreen extends PaperScreen {
   private static final float X = 108.0F;
   private static final float Y = 47.0F;
   private static final float W = 424.0F;
   private static final float H = 260.0F;
   private static final String[] LETTER = new String[]{"О", "Н", "В", "К"};
   private static final String[] NAME = new String[]{"Оружие", "Наземная техника", "Воздушная техника", "Офицерская"};
   private static final String[] GIVES = new String[]{
      "Стрельба и перезарядка огнестрельного оружия. Нужна и для вступления в подразделение.",
      "Место водителя в любой машине. Тяжёлую технику водит танковый батальон.",
      "Место пилота. На авиации летают военно-воздушные силы.",
      "Действует с младшего лейтенанта: офицер выписывает выговоры."
   };
   private static final long TURN = 420L;
   private final FLPVDocumentSyncPacket doc;
   private final FLPVSoldierCard card;
   private final List<int[]> signature;
   private final int[] state = new int[]{-1, -1, -1, 0};
   private final String[] by = new String[]{"", "", "", ""};
   private final String[] date = new String[]{"", "", "", ""};
   private final boolean donor;
   private final boolean silent;
   private boolean back;
   private boolean stamped;
   private long turned;
   private float tiltX;
   private float tiltY;

   public FLPVLicenceCardScreen(FLPVDocumentSyncPacket var1) {
      super("Удостоверение на допуск");
      this.doc = var1;
      this.card = var1.getCard();
      this.signature = this.card == null ? List.of() : FLPVSignatureRenderer.decode(this.card.signature());
      String var2 = var1.getPayload() == null ? "" : var1.getPayload();
      this.donor = var2.contains("\nДОНАТ: ВСЕ ЛИЦЕНЗИИ");

      for (String var6 : var2.split("\n")) {
         String[] var7 = var6.split("\\|", -1);
         if (var7.length >= 4) {
            String var9 = var7[0];

            byte var8 = switch (var9) {
               case "weapon" -> 0;
               case "ground" -> 1;
               case "air" -> 2;
               default -> -1;
            };
            if (var8 >= 0) {
               try {
                  this.state[var8] = Integer.parseInt(var7[1].trim());
               } catch (NumberFormatException var11) {
                  continue;
               }

               this.by[var8] = var7[2];
               this.date[var8] = var7[3];
            }
         }
      }

      this.silent = this.state[0] < 0 && this.state[1] < 0 && this.state[2] < 0;
      if (this.donor) {
         for (int var12 = 1; var12 < 3; var12++) {
            if (this.state[var12] < 0) {
               this.state[var12] = 2;
            }
         }
      }

      boolean var13 = this.card != null ? this.card.side() != 0 && this.card.rankLevel() >= FLPVRanks.Rank.JUNIOR_LIEUTENANT.level() : var1.getRankIndex() >= 3;
      this.state[3] = var13 ? 1 : 0;
      if (var13) {
         this.by[3] = "По званию";
      }
   }

   @Override
   protected long openMs() {
      return 460L;
   }

   @Override
   protected boolean still() {
      return System.currentTimeMillis() - this.turned >= 420L;
   }

   @Override
   protected boolean inside(float var1, float var2) {
      return var1 >= 108.0F && var1 < 532.0F && var2 >= 47.0F && var2 < 341.0F;
   }

   public void turnOver() {
      if (this.still()) {
         this.back = !this.back;
         this.turned = System.currentTimeMillis();
         PaperUi.sound(SoundEvents.UI_LOOM_SELECT_PATTERN, 1.1F, 0.5F);
      }
   }

   private void book() {
      PaperUi.sound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.25F, 0.25F);
      this.close(() -> Minecraft.getInstance().setScreen(new FLPVWorkBookScreen(this.doc)));
   }

   @Override
   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      float var5 = Mth.clamp((float)var2 / Math.max(1, this.width) * 2.0F - 1.0F, -1.0F, 1.0F);
      float var6 = Mth.clamp((float)var3 / Math.max(1, this.height) * 2.0F - 1.0F, -1.0F, 1.0F);
      this.tiltX = this.tiltX + (var5 - this.tiltX) * 0.14F;
      this.tiltY = this.tiltY + (var6 - this.tiltY) * 0.14F;
      super.render(var1, var2, var3, var4);
   }

   @Override
   protected void paint(FLPVPixelCanvas var1, float var2) {
      float var3 = PaperUi.ease(var2);
      var1.alpha = Mth.clamp(var2 * 3.0F, 0.0F, 1.0F);
      float var4 = Mth.clamp((float)(System.currentTimeMillis() - this.turned) / 420.0F, 0.0F, 1.0F);
      float var5 = PaperUi.smooth(var4) * 180.0F;
      boolean var6 = var5 < 90.0F ? !this.back : this.back;
      if (this.turned == 0L) {
         var6 = this.back;
      }

      float var7 = this.turned == 0L ? 1.0F : Math.max(0.01F, Math.abs(Mth.cos(var5 * (float) (Math.PI / 180.0))));
      PaperUi.push(var1, 320.0F, 177.0F, var7 * (0.92F + 0.08F * var3), 0.92F + 0.08F * var3, -7.0F * (1.0F - var3) + this.tiltX * 0.9F);
      PaperUi.shift(var1, this.tiltX * 4.0F, 46.0F * (1.0F - var3) + this.tiltY * 3.0F);
      PaperUi.shadow(var1, 108.0F, 47.0F, 424.0F, 260.0F, 10.0F, 1.1F);
      PaperUi.box(var1, 108.0F, 47.0F, 424.0F, 260.0F, 10.0F, 0, 0, -1778746);
      PaperUi.quad(var1, 108.0F, 95.0F, 424.0F, 202.0F, -923174, -923174, -1778746, -1778746);
      this.zone(108.0F, 47.0F, 424.0F, 260.0F, this::turnOver);
      PaperUi.box(var1, 108.0F, 47.0F, 424.0F, 48.0F, 10.0F, 0, 0, -11904459);
      var1.rect(108.0F, 85.0F, 424.0F, 10.0F, -923174);
      var1.rect(108.0F, 71.0F, 424.0F, 14.0F, -11904459);
      String var8 = FLPVReportBookScreen.sideWord(FLPVWorkBookScreen.side(this.doc));
      PaperUi.seal(var1, 138.0F, 66.0F, 14.0F, 0.0F, -790817, "ВООРУЖЁННЫЕ СИЛЫ", var8, 1.0F);
      if (var6) {
         this.backSide(var1);
      } else {
         this.front(var1, var8);
      }

      this.glare(var1);
      PaperUi.pop(var1);
      PaperUi.pop(var1);
      float var9 = PaperUi.part(this.opened, 260L, 240L) * var2;
      var1.alpha = var9;
      boolean var10 = this.zone(414.0F, 315.0F, 118.0F, 18.0F, this::book);
      PaperUi.button(var1, "lic book", "Трудовая книжка", 414.0F, 315.0F, 118.0F, 18.0F, var10, -14273761, -988714);
      boolean var11 = this.zone(108.0F, 315.0F, 118.0F, 18.0F, this::turnOver);
      PaperUi.button(var1, "lic turn", this.back ? "Лицевая сторона" : "Что даёт допуск", 108.0F, 315.0F, 118.0F, 18.0F, var11, -12963544, -988714);
      PaperUi.hint(var1, 320.0F, 318.0F, "Esc", "закрыть");
      var1.alpha = 1.0F;
   }

   private float in(int var1, long var2) {
      return PaperUi.part(this.opened, 330L + var1 * 70L, var2);
   }

   private void front(FLPVPixelCanvas var1, String var2) {
      var1.text("Удостоверение на допуск", 159.0F, 53.0F, 17.0F, 11.6F, -1);
      String var3 = var2.equals("ЧВК")
         ? FLPVWorkBookScreen.side(this.doc)
         : (var2.equals("ТАВРИДА") ? "Тавридская Федерация" : (var2.equals("НАТО") ? "Вооружённые силы НАТО" : "Вооружённые силы России"));
      var1.text(var3, 159.0F, 68.0F, 11.0F, 7.0F, -2498615);
      var1.text(this.card == null ? "" : this.card.number(), 108.0F, 47.0F, 409.0F, 38.0F, FLPVPixelCanvas.Align.RIGHT, 10.0F, -1);
      PaperPhoto.of(this.doc.getOwnerUuid(), this.doc.getOwnerName()).draw(var1, 123.0F, 98.0F, 96.0F, 123.0F);
      PaperUi.box(var1, 123.0F, 98.0F, 96.0F, 123.0F, 0.0F, PaperUi.thin(var1), PaperUi.a(7628879, 0.7F), 0);
      PaperUi.signature(var1, this.signature, 127.0F, 227.0F, 88.0F, 28.0F, 1.1F, -14404257, this.in(4, 900L));
      var1.hLine(123.0F, 258.0F, 96.0F, -9148337);
      var1.text(this.signature.isEmpty() ? "Подписи нет" : "Подпись владельца", 123.0F, 259.0F, 10.0F, 6.0F, -9148337);
      var1.text("Имя", 234.0F, 97.0F, 9.0F, 6.2F, -9148337);
      PaperUi.line(
         var1, this.card == null ? this.doc.getOwnerName() : this.card.fullName(), 234.0F, 106.0F, 150.0F, 15.0F, FLPVPixelCanvas.Align.LEFT, 10.6F, -13949925
      );
      var1.text("Звание", 396.0F, 97.0F, 9.0F, 6.2F, -9148337);
      PaperUi.line(
         var1, this.card == null ? this.doc.getRankName() : this.card.rank(), 396.0F, 106.0F, 121.0F, 15.0F, FLPVPixelCanvas.Align.LEFT, 10.6F, -13949925
      );
      var1.text("Категория", 262.0F, 130.0F, 14.0F, 6.8F, -9148337);
      var1.text("Выдана", 405.0F, 130.0F, 14.0F, 6.8F, -9148337);
      var1.text("Кем", 448.0F, 130.0F, 14.0F, 6.8F, -9148337);
      var1.hLine(234.0F, 148.0F, 283.0F, -4609140);

      for (int var4 = 0; var4 < 4; var4++) {
         float var5 = 148.0F + var4 * 25.2F;
         float var6 = this.in(var4, 260L);
         float var7 = var1.alpha;
         boolean var8 = this.state[var4] > 0;
         int var9 = var8 ? -13949925 : -5793154;
         var1.alpha = var7 * var6;
         var1.text(LETTER[var4], 236.0F, var5, 12.0F, 25.0F, FLPVPixelCanvas.Align.CENTER, 10.6F, var9);
         var1.text(NAME[var4], 262.0F, var5, 25.0F, 8.2F, var9);
         if (var8) {
            var1.text(this.date[var4].isBlank() ? (this.state[var4] == 2 ? "донат" : "бессрочно") : this.date[var4], 405.0F, var5, 25.0F, 6.4F, -13949925);
            PaperUi.line(
               var1,
               this.state[var4] == 2 && this.by[var4].isBlank() ? "Донат" : (this.by[var4].isBlank() ? "ВП" : this.by[var4]),
               448.0F,
               var5,
               50.0F,
               25.0F,
               FLPVPixelCanvas.Align.LEFT,
               6.4F,
               -13949925
            );
         } else {
            var1.text(this.state[var4] < 0 ? "нет данных" : "нет", 405.0F, var5, 25.0F, 6.4F, -5793154);
         }

         var1.alpha = var7;
         if (var8) {
            PaperUi.tick(var1, 502.0F, var5 + 8.0F, 10.0F, -12617163, this.in(var4 + 3, 320L));
         }

         var1.hLine(234.0F, var5 + 25.2F, 283.0F, -4609140);
      }

      if (this.silent) {
         PaperUi.text(var1, "Сервер не прислал лицензии: на нём старая версия мода.", 234.0F, 256.0F, 200.0F, 6.6F, 9.0F, 2, -5951446);
      } else if (this.donor) {
         PaperUi.box(var1, 234.0F, 259.0F, 168.0F, 15.0F, 7.5F, PaperUi.thin(var1), -4879828, 871418172);
         var1.text("Допуск к технике открыт донатом", 234.0F, 259.0F, 168.0F, 15.0F, FLPVPixelCanvas.Align.CENTER, 6.6F, -8758766);
      } else if (this.doc.isSelf() && (this.state[0] <= 0 || this.state[1] <= 0 || this.state[2] <= 0)) {
         PaperUi.text(var1, "Экзамен принимают Лицензиар и военная полиция.", 234.0F, 256.0F, 200.0F, 6.6F, 9.0F, 2, -9148337);
      }

      float var10 = this.in(9, 380L);
      if (!this.silent && this.state[0] + this.state[1] + this.state[2] > 0) {
         PaperUi.word(var1, var2.equals("ЧВК") ? "КОМПАНИЯ ДОПУСКАЕТ" : "ВОЕННАЯ ПОЛИЦИЯ", 456.0F, 288.0F, 9.4F, -7.0F, -12623192, var10);
         if (var10 >= 0.6F && !this.stamped && this.closing == 0L) {
            this.stamped = true;
            PaperUi.stampSound();
         }
      }
   }

   private void backSide(FLPVPixelCanvas var1) {
      var1.text("Что даёт допуск", 159.0F, 47.0F, 38.0F, 11.6F, -1);

      for (int var2 = 0; var2 < 4; var2++) {
         float var3 = 96 + var2 * 43;
         boolean var4 = this.state[var2] > 0;
         PaperUi.box(var1, 124.0F, var3 + 3.0F, 26.0F, 26.0F, 13.0F, 0, 0, var4 ? -11904459 : -4609140);
         var1.text(LETTER[var2], 124.0F, var3 + 3.0F, 26.0F, 26.0F, FLPVPixelCanvas.Align.CENTER, 12.0F, -593696);
         var1.text(NAME[var2], 162.0F, var3, 13.0F, 8.6F, -13949925);
         var1.text(var4 ? "есть" : "нет", 108.0F, var3, 408.0F, 13.0F, FLPVPixelCanvas.Align.RIGHT, 7.4F, var4 ? -12617163 : -5951446);
         PaperUi.text(var1, GIVES[var2], 162.0F, var3 + 14.0F, 344.0F, 6.9F, 10.0F, 2, -9148337);
         if (var2 < 3) {
            var1.hLine(124.0F, var3 + 39.0F, 392.0F, -4609140);
         }
      }

      PaperUi.text(var1, "Допуск выдают после экзамена. Нарушителя его лишает военная полиция.", 124.0F, 276.0F, 392.0F, 6.9F, 10.0F, 2, -9148337);
   }

   private void glare(FLPVPixelCanvas var1) {
      float var2 = 108.0F + 424.0F * (0.5F - this.tiltX * 0.55F);
      float var3 = 60.0F;
      float var4 = Mth.clamp(var2 - var3, 111.0F, 529.0F);
      float var5 = Mth.clamp(var2 + var3, 111.0F, 529.0F);
      float var6 = Mth.clamp(var2, 111.0F, 529.0F);
      int var7 = PaperUi.a(16777215, 0.1F + 0.05F * Math.abs(this.tiltY));
      int var8 = PaperUi.a(16777215, 0.0F);
      if (var6 > var4) {
         PaperUi.quad(var1, var4, 50.0F, var6 - var4, 254.0F, var8, var7, var7, var8);
      }

      if (var5 > var6) {
         PaperUi.quad(var1, var6, 50.0F, var5 - var6, 254.0F, var7, var8, var8, var7);
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256 || var1 == 89 || var1 == 80 || var1 == 75) {
         this.close();
         return true;
      } else if (var1 == 258) {
         this.book();
         return true;
      } else if (var1 != 263 && var1 != 262 && var1 != 32) {
         return super.keyPressed(var1, var2, var3);
      } else {
         this.turnOver();
         return true;
      }
   }
}
