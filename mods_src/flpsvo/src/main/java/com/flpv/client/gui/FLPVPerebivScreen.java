package com.flpv.client.gui;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

public class FLPVPerebivScreen extends Screen {
   private static final int OK = 0;
   private static final int NO_CAR = 1;
   private static final int LOCKED = 2;
   private static final int NOT_YOURS = 3;
   private static final int WRECK = 4;
   private static final int OCCUPIED = 5;
   private static final int LIMIT = 6;
   private static final int COOLDOWN = 7;
   private static final int NO_MONEY = 8;
   private static final int NO_SIDE = 9;
   private static final int SYNC = 10;
   private static final int BUSY = 11;
   private static final int CHANGED = 12;
   private static final int MAIN = 0;
   private static final int HOW = 1;
   private static final int SURE = 2;
   private static final int DONE = 3;
   private static final int DW = 300;
   private static final int DH = 226;
   private static final double FRAC_W = 0.97;
   private static final double FRAC_H = 0.97;
   private static final float BTN_H = 18.0F;
   private static final float CLOSE = 12.0F;
   private static final String[] ICON_PLATE = new String[]{"#########", "#.......#", "#.#.#.#.#", "#.......#", "#########"};
   private static FLPVPerebivScreen open;
   private final int npcId;
   private int verdict;
   private int price;
   private int days;
   private int money;
   private int coolMin;
   private int active;
   private int maxActive;
   private int count;
   private int index;
   private int priceMin = 4000;
   private int priceMax = 5500;
   private String model = "";
   private String carId = "";
   private String carClass = "";
   private int stage = 0;
   private long until;
   private long openedAt;

   private FLPVPerebivScreen(int var1) {
      super(Component.literal("Перебойщик"));
      this.npcId = var1;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         int var2 = var1.readInt();
         FLPVPerebivScreen var3 = open != null && open.npcId == var2 && Minecraft.getInstance().screen == open ? open : new FLPVPerebivScreen(var2);
         var3.verdict = var1.readByte();
         var3.model = var1.readUtf(60);
         var3.carId = var1.readUtf(40);
         var3.price = var1.readVarInt();
         var3.days = var1.readVarInt();
         var3.money = var1.readVarInt();
         var3.coolMin = var1.readVarInt();
         var3.active = var1.readVarInt();
         var3.maxActive = var1.readVarInt();
         var3.count = var1.readVarInt();
         var3.index = var1.readVarInt();
         if (var1.isReadable()) {
            var3.carClass = var1.readUtf(24);
            var3.priceMin = var1.readVarInt();
            var3.priceMax = var1.readVarInt();
         }

         if (var3 != open) {
            open = var3;
            Minecraft.getInstance().setScreen(var3);
         } else if (var3.stage == 2 && var3.verdict != 0) {
            var3.stage = 0;
         }
      } else if (var0 == 2) {
         int var5 = var1.readInt();
         long var6 = var1.readLong();
         if (open != null && open.npcId == var5) {
            open.until = var6;
            open.stage = 3;
         }
      }
   }

   protected void init() {
      super.init();
      this.openedAt = System.currentTimeMillis();
   }

   public void onClose() {
      if (open == this) {
         open = null;
      }

      super.onClose();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private String line() {
      return switch (this.stage) {
         case 1 -> "Пригнал угонку, вышел, подошёл ко мне. Я забиваю новые номера и пишу тебя владельцем. Машина твоя на "
            + this.days
            + " сут.: катай, ставь в свой ангар. Потом номера «сгорают», машину заберут. "
            + (
               this.priceMin == this.priceMax
                  ? "Цена за любую: " + this.priceMax + " $"
                  : "Цена по классу: легковушка, джип или грузовичок, от " + this.priceMin + " до " + this.priceMax + " $"
            )
            + ". Покрасить и разрисовать её можно в своём ангаре. Одну машину перебиваю один раз.";
         case 2 -> "Уверен? Заберу " + this.price + " $. Назад не отыграть, а сдавать её за награду уже не получится.";
         case 3 -> "Готово. Номера чистые, документы на тебя. До "
            + date(this.until)
            + " она твоя. Найдёшь её в приложении «Техника» и в своём ангаре. Ключ у тебя.";
         default -> switch (this.verdict) {
            case 0 -> "Хм… «" + this.model + "». Неплохая. Перебью за " + this.price + " $. Деньги вперёд.";
            case 2 -> "Она ещё заперта. Вскрой замок, потом ко мне.";
            case 3 -> "Эту вскрыл не ты. Чужие тачки я не бью.";
            case 4 -> "Это металлолом. Такое не бью.";
            case 5 -> "Пусть сначала вылезут. Не при свидетелях.";
            case 6 -> "У тебя уже " + this.maxActive + " перебитых. Подожди, пока сгорят.";
            case 7 -> "Не гони, дай остыть. Приходи через " + this.coolMin + " мин.";
            case 8 -> "Не хватает " + Math.max(0, this.price - this.money) + " $. С пустыми карманами ко мне не ходят.";
            case 9 -> "Ты ни за кого. Сначала определись, потом приходи.";
            case 10 -> "Бумаги не готовы. Зайди через минуту.";
            case 11 -> "Не так быстро. Сначала выйди из драки.";
            case 12 -> "Цена поменялась. Смотри ещё раз.";
            default -> "Номера перебиваю, документы рисую. Пригони тачку в круг у меня за спиной: только со вскрытым замком, чужие не беру. Потом выйди и подойди.";
         };
      };
   }

   private static String date(long var0) {
      return LocalDateTime.ofInstant(Instant.ofEpochMilli(var0), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd.MM HH:mm"));
   }

   private List<FLPVPerebivScreen.Btn> buttons() {
      ArrayList var1 = new ArrayList();
      switch (this.stage) {
         case 1:
            var1.add(new FLPVPerebivScreen.Btn("НАЗАД", -11976653, () -> this.stage = 0));
            break;
         case 2:
            var1.add(new FLPVPerebivScreen.Btn("ДА, ПЕРЕБИВАЙ — " + this.price + " $", -2307672, () -> AppsClient.send("perebiv", 3, var1x -> {
               var1x.writeInt(this.npcId);
               var1x.writeUtf(this.carId, 40);
               var1x.writeVarInt(this.price);
            })));
            var1.add(new FLPVPerebivScreen.Btn("ПЕРЕДУМАЛ", -11976653, () -> this.stage = 0));
            break;
         case 3:
            var1.add(new FLPVPerebivScreen.Btn("СПАСИБО", -11870106, this::onClose));
            break;
         default:
            if (this.verdict == 0) {
               var1.add(new FLPVPerebivScreen.Btn("ПЕРЕБИТЬ НОМЕРА — " + this.price + " $", -2307672, () -> this.stage = 2));
            }

            if (this.count > 1) {
               var1.add(
                  new FLPVPerebivScreen.Btn(
                     "СЛЕДУЮЩАЯ МАШИНА (" + (this.index + 1) + " из " + this.count + ")", -10727879, () -> AppsClient.send("perebiv", 2, var1x -> {
                        var1x.writeInt(this.npcId);
                        var1x.writeVarInt(this.index);
                     })
                  )
               );
            }

            var1.add(new FLPVPerebivScreen.Btn("КАК ЭТО РАБОТАЕТ?", -12174031, () -> this.stage = 1));
            var1.add(new FLPVPerebivScreen.Btn("УЙТИ", -11976653, this::onClose));
      }

      return var1;
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      float var5 = Math.min(1.0F, (float)(System.currentTimeMillis() - this.openedAt) / 160.0F);
      var1.fill(0, 0, this.width, this.height, Math.round(160.0F * var5) << 24 | 657415);
      FLPVPixelCanvas var6 = FLPVPixelCanvas.ofHalf(var1, 300, 226, 0.97, 0.97);
      var6.alpha = var5;
      var6.begin();

      try {
         this.draw(var6, var2, var3);
      } finally {
         var6.end();
      }
   }

   private List<String> wrap(FLPVPixelCanvas var1, String var2, float var3, float var4) {
      ArrayList var5 = new ArrayList();
      StringBuilder var6 = new StringBuilder();

      for (String var10 : var2.split(" ")) {
         String var11 = var6.length() == 0 ? var10 : var6 + " " + var10;
         if (var1.textWidth(var11, var3) > var4 && var6.length() > 0) {
            var5.add(var6.toString());
            var6 = new StringBuilder(var10);
         } else {
            var6 = new StringBuilder(var11);
         }
      }

      if (var6.length() > 0) {
         var5.add(var6.toString());
      }

      return var5;
   }

   private float buttonsTop() {
      return 214.0F - this.buttons().size() * 22.0F;
   }

   private void draw(FLPVPixelCanvas var1, int var2, int var3) {
      FLPVMilUi.plate(var1, 0.0F, 0.0F, 300.0F, 226.0F, 3, FLPVMilUi.TONE_PANEL);
      FLPVMilUi.tile(var1, 8.0F, 7.0F, 18, -2307672, ICON_PLATE, null, 1);
      var1.text("ПЕРЕБОЙЩИК", 32.0F, 6.0F, 11.0F, 7.0F, -3094857);
      var1.text("НОМЕРА · ДОКУМЕНТЫ · БЕЗ ВОПРОСОВ", 32.0F, 16.0F, 8.0F, 4.6F, -7634833);
      boolean var4 = var1.hit(var2, var3, 282.0F, 6.0F, 12.0F, 12.0F);
      FLPVMilUi.plate(var1, 282.0F, 6.0F, 12.0F, 12.0F, 1, var4 ? FLPVMilUi.toneOf(-1687492) : FLPVMilUi.TONE_TRACK);
      FLPVMilUi.icon(var1, FLPVMilUi.ICON_CROSS, 284.5F, 8.5F, var4 ? -1 : -7634833);
      var1.hLine(6.0F, 29.0F, 288.0F, -14146272);
      float var5 = 36.0F;

      for (String var7 : this.wrap(var1, "— " + this.line(), 5.2F, 272.0F)) {
         var1.text(var7, 14.0F, var5, 272.0F, 9.0F, FLPVPixelCanvas.Align.LEFT, 5.2F, -3094857);
         var5 += 9.0F;
      }

      if (this.stage == 0 && !this.model.isEmpty() && (this.verdict == 0 || this.verdict == 8 || this.verdict == 6 || this.verdict == 7)) {
         float var12 = Math.max(var5 + 6.0F, 92.0F);
         FLPVMilUi.plate(var1, 14.0F, var12, 272.0F, 38.0F, 1, FLPVMilUi.TONE_TRACK);
         var1.text(this.model.toUpperCase(Locale.ROOT), 20.0F, var12 + 3.0F, 260.0F, 9.0F, FLPVPixelCanvas.Align.LEFT, 6.0F, -3094857);
         var1.text(
            (this.carClass.isEmpty() ? "" : this.carClass + "  ·  ") + "ЦЕНА " + this.price + " $  ·  СРОК " + this.days + " СУТ.",
            20.0F,
            var12 + 14.0F,
            260.0F,
            8.0F,
            FLPVPixelCanvas.Align.LEFT,
            4.8F,
            -2307672
         );
         var1.text(
            "У ТЕБЯ " + this.money + " $  ·  ПЕРЕБИТЫХ " + this.active + " ИЗ " + this.maxActive,
            20.0F,
            var12 + 24.0F,
            260.0F,
            8.0F,
            FLPVPixelCanvas.Align.LEFT,
            4.4F,
            -7634833
         );
      }

      List var13 = this.buttons();
      float var14 = this.buttonsTop();

      for (int var8 = 0; var8 < var13.size(); var8++) {
         FLPVPerebivScreen.Btn var9 = (FLPVPerebivScreen.Btn)var13.get(var8);
         float var10 = var14 + var8 * 22.0F;
         boolean var11 = var1.hit(var2, var3, 14.0F, var10, 272.0F, 18.0F);
         FLPVMilUi.plate(
            var1, 14.0F, var10, 272.0F, 18.0F, 2, var11 ? FLPVMilUi.toneOf(FLPVPixelCanvas.mix(var9.accent(), -1, 0.15F)) : FLPVMilUi.toneOf(var9.accent())
         );
         var1.text(var9.label(), 14.0F, var10, 272.0F, 18.0F, FLPVPixelCanvas.Align.CENTER, 5.4F, -1);
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 != 0) {
         return super.mouseClicked(var1, var3, var5);
      } else {
         FLPVPixelCanvas var6 = FLPVPixelCanvas.forInputHalf(300, 226, 0.97, 0.97);
         if (var6.hit(var1, var3, 282.0F, 6.0F, 12.0F, 12.0F)) {
            this.onClose();
            return true;
         } else {
            List var7 = this.buttons();
            float var8 = this.buttonsTop();

            for (int var9 = 0; var9 < var7.size(); var9++) {
               float var10 = var8 + var9 * 22.0F;
               if (var6.hit(var1, var3, 14.0F, var10, 272.0F, 18.0F)) {
                  FLPVMenusDesign.playClickSound();
                  ((FLPVPerebivScreen.Btn)var7.get(var9)).action().run();
                  return true;
               }
            }

            return true;
         }
      }
   }

   private record Btn(String label, int accent, Runnable action) {
   }
}
