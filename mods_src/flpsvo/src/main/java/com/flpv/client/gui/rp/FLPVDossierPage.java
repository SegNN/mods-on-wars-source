package com.flpv.client.gui.rp;

import com.flpv.client.gui.rp.paper.PaperPhoto;
import com.flpv.client.gui.rp.paper.PaperUi;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.fpsvo.client.intro.IntroUi;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class FLPVDossierPage {
   private static final String APP = "dos";
   private static final int MAX_REASON = 60;
   private static final String[] READY = new String[]{"НЕПОДЧИНЕНИЕ ПРИКАЗУ", "ОГОНЬ ПО СВОИМ", "ПРОГУЛ СЛУЖБЫ"};
   private static final String[] SHORT = new String[]{"Приказ", "По своим", "Прогул"};
   private static FLPVDossierPage.State state;
   private static String note = "";
   private static boolean noteOk;
   private static long noteUntil;
   private final String who;
   private String reason = "";
   private boolean focused;
   private static long freshTs;
   private static long freshAt;
   private static boolean freshHeard;

   FLPVDossierPage(String var1) {
      this.who = var1;
      state = null;
      note = "";
      this.ask();
   }

   private void ask() {
      AppsClient.send("dos", 1, var1 -> var1.writeUtf(this.who, 40));
   }

   static FLPVDossierPage.State state() {
      return state;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 2) {
         noteOk = var1.readBoolean();
         note = var1.readUtf(160);
         noteUntil = System.currentTimeMillis() + 5000L;
      } else if (var0 == 1) {
         FLPVDossierPage.State var2 = new FLPVDossierPage.State();
         var2.uuid = var1.readUtf(40);
         var2.name = var1.readUtf(32);
         var2.id = var1.readInt();
         var2.faction = var1.readUtf(40);
         var2.rank = var1.readUtf(40);
         var2.unit = var1.readUtf(8);
         var2.post = var1.readUtf(40);
         var2.played = var1.readLong();
         var2.kills = var1.readInt();
         var2.deaths = var1.readInt();
         var2.kpzCount = var1.readInt();
         var2.kpzSeconds = var1.readLong();
         var2.joined = var1.readLong();
         var2.seen = var1.readLong();
         var2.max = var1.readByte();
         int var3 = Math.min(var1.readVarInt(), 10);

         for (int var4 = 0; var4 < var3; var4++) {
            var2.lines.add(new FLPVDossierPage.Line(var1.readLong(), var1.readUtf(32), var1.readUtf(60)));
         }

         var2.rights = var1.readByte();
         if (var1.isReadable()) {
            var2.family = var1.readUtf(64);
            var2.familySince = var1.readUtf(40);
         }

         if (state != null && state.uuid.equals(var2.uuid) && var2.lines.size() > state.lines.size()) {
            freshTs = var2.lines.get(var2.lines.size() - 1).ts();
            freshAt = System.currentTimeMillis();
            freshHeard = false;
         }

         state = var2;
      }
   }

   void left(FLPVReportBookScreen var1, FLPVPixelCanvas var2, PaperPhoto var3, String var4) {
      var2.text("Досье", 102.0F, 47.0F, 18.0F, 12.0F, -13949925);
      FLPVDossierPage.State var5 = state;
      if (var5 == null) {
         boolean var10 = !note.isEmpty() && System.currentTimeMillis() < noteUntil;
         PaperUi.text(var2, var10 ? note : "Дело ищут в архиве…", 102.0F, 76.0F, 196.0F, 7.6F, 11.0F, 4, var10 && !noteOk ? -5951446 : -9148337);
      } else {
         var2.text("№ " + var5.id, 102.0F, 48.0F, 200.0F, 16.0F, FLPVPixelCanvas.Align.RIGHT, 7.4F, -9148337);
         FLPVReportBookScreen.photo(var2, var3, 102.0F, 70.0F, 52.0F, 64.0F, 1.6F, var1.line(0));
         PaperUi.field(var2, "Боец", var5.name.isEmpty() ? var4 : var5.name, 164.0F, 71.0F, 138.0F, var1.line(1));
         PaperUi.field(var2, "Звание", var5.rank.isEmpty() ? var5.faction : var5.rank, 164.0F, 98.0F, 138.0F, var1.line(2));
         if (var5.seen < 0L) {
            var2.ring(166.5F, 128.5F, 0.0F, 2.0F, -12617163);
            var2.text("Сейчас в сети", 172.0F, 122.0F, 13.0F, 6.6F, -12617163);
         } else {
            var2.text("Был в игре " + PaperUi.date(PaperUi.MOMENT, var5.seen), 164.0F, 122.0F, 13.0F, 6.6F, -9148337);
         }

         String[][] var6 = new String[][]{
            {"Фракция", var5.faction, "Подразделение", var5.unit.isEmpty() ? "Нет" : var5.unit},
            {"Должность", var5.post, "В составе с", PaperUi.date(PaperUi.DAY, var5.joined)},
            {"Наиграно", PaperUi.played(var5.played), "КПЗ", var5.kpzCount == 0 ? "Не сидел" : var5.kpzCount + " раз, " + PaperUi.played(var5.kpzSeconds)},
            {"Убийств", String.valueOf(var5.kills), "Смертей", String.valueOf(var5.deaths)}
         };

         for (int var7 = 0; var7 < var6.length; var7++) {
            PaperUi.field(var2, var6[var7][0], var6[var7][1], 102.0F, 144 + var7 * 27, 94.0F, var1.line(3 + var7));
            PaperUi.field(var2, var6[var7][2], var6[var7][3], 208.0F, 144 + var7 * 27, 94.0F, var1.line(4 + var7));
         }

         double var11 = (double)var5.kills / Math.max(1, var5.deaths);
         var2.text("Убийств на смерть", 102.0F, 256.0F, 10.0F, 6.2F, -9148337);
         var2.text(String.format(Locale.ROOT, "%.2f", var11), 102.0F, 254.0F, 200.0F, 13.0F, FLPVPixelCanvas.Align.RIGHT, 9.0F, -13949925);
         PaperUi.box(var2, 102.0F, 271.0F, 200.0F, 5.0F, 1.0F, 0, 0, PaperUi.a(7628879, 0.22F));
         float var9 = (float)Math.min(1.0, var11 / 3.0) * 200.0F * PaperUi.ease(PaperUi.part(var1.since(), 350L, 800L));
         if (var9 > 1.0F) {
            PaperUi.box(var2, 102.0F, 271.0F, var9, 5.0F, 1.0F, 0, 0, var11 >= 1.0 ? -12617163 : -5951446);
         }

         if (!var5.family.isEmpty()) {
            PaperUi.field(
               var2,
               "Семейное положение",
               var5.familySince.isEmpty() ? var5.family : var5.family + ", " + var5.familySince,
               102.0F,
               281.0F,
               200.0F,
               var1.line(8)
            );
         }

         if (var5.lines.size() >= var5.max) {
            PaperUi.word(
               var2, "ПОВЫШЕНИЕ ЗАКРЫТО", 214.0F, var5.family.isEmpty() ? 298.0F : 313.0F, 9.0F, -4.0F, -5951446, PaperUi.part(var1.since(), 700L, 380L)
            );
         }
      }
   }

   void right(FLPVReportBookScreen var1, FLPVPixelCanvas var2) {
      float var3 = 338.0F;
      float var4 = 200.0F;
      float var5 = 70.0F;
      var2.text("Выговоры", var3, 47.0F, 18.0F, 11.0F, -13949925);
      FLPVDossierPage.State var6 = state;
      if (var6 != null) {
         int var7 = var6.lines.size();
         var2.text(
            var7 == 0 ? "чисто" : var7 + " из " + var6.max, var3, 48.0F, var4, 16.0F, FLPVPixelCanvas.Align.RIGHT, 7.4F, var7 == 0 ? -12617163 : -5951446
         );

         for (int var8 = 0; var8 < var6.max; var5 += 41.0F) {
            if (var8 >= var7) {
               PaperUi.dashed(var2, var3, var5, var4, 36.0F, PaperUi.a(10984062, 0.75F));
               var2.text("нет записи", var3, var5, var4, 36.0F, FLPVPixelCanvas.Align.CENTER, 7.0F, -5793154);
            } else {
               FLPVDossierPage.Line var9 = var6.lines.get(var8);
               float var10 = var9.ts() == freshTs ? PaperUi.part(freshAt, 0L, 420L) : PaperUi.part(var1.since(), 200L + var8 * 110L, 420L);
               if (!(var10 <= 0.0F)) {
                  if (var10 >= 0.6F && var9.ts() == freshTs && !freshHeard) {
                     freshHeard = true;
                     PaperUi.stampSound();
                  }

                  float var11 = PaperUi.slam(var10);
                  float var12 = var2.alpha;
                  var2.alpha = var12 * Math.min(1.0F, var10 * 2.2F);
                  PaperUi.push(var2, var3 + var4 / 2.0F, var5 + 18.0F, var11, var11, 0.0F);
                  PaperUi.box(var2, var3, var5, var4, 36.0F, 0.8F, Math.max(1, Math.round(var2.k * 0.8F)), -5951446, PaperUi.a(10825770, 0.05F));
                  List var13 = PaperUi.wrap(var2, var9.reason(), 7.4F, var4 - 14.0F, 2);

                  for (int var14 = 0; var14 < var13.size(); var14++) {
                     var2.text((String)var13.get(var14), var3 + 7.0F, var5 + 4.0F + var14 * 9.5F, 10.0F, 7.4F, -13949925);
                  }

                  PaperUi.line(
                     var2,
                     PaperUi.date(PaperUi.MOMENT, var9.ts()) + ", выписал " + var9.by(),
                     var3 + 7.0F,
                     var5 + 24.0F,
                     var4 - 14.0F,
                     9.0F,
                     FLPVPixelCanvas.Align.LEFT,
                     6.0F,
                     -5951446
                  );
                  PaperUi.pop(var2);
                  var2.alpha = var12;
               }
            }

            var8++;
         }

         boolean var18 = (var6.rights & 1) != 0 && var7 < var6.max;
         boolean var19 = (var6.rights & 2) != 0 && var7 > 0;
         var5 = 197.0F;
         if (var18) {
            float var20 = (var4 - 8.0F) / 3.0F;

            for (int var22 = 0; var22 < READY.length; var22++) {
               int var22idx = var22;
               float var28 = var3 + var22 * (var20 + 4.0F);
               boolean var29 = var1.place(var28, var5, var20, 15.0F, () -> {
                  PaperUi.sound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.25F, 0.25F);
                  this.reason = PaperUi.sentence(READY[var22idx]);
                  this.focused = true;
               });
               float var15 = IntroUi.hover("dos chip" + var22, var29);
               PaperUi.box(var2, var28, var5, var20, 15.0F, 7.5F, PaperUi.thin(var2), -9148337, PaperUi.a(7628879, 0.06F + 0.16F * var15));
               var2.text(SHORT[var22], var28, var5, var20, 15.0F, FLPVPixelCanvas.Align.CENTER, PaperUi.fit(var2, SHORT[var22], 6.6F, var20 - 8.0F), -13949925);
            }

            var5 += 20.0F;
            var1.place(var3, var5, var4, 18.0F, () -> this.focused = true);
            PaperUi.box(var2, var3, var5, var4, 18.0F, 1.5F, PaperUi.thin(var2) * (this.focused ? 2 : 1), this.focused ? -13676657 : -9148337, 1728053247);
            boolean var23 = this.focused && System.currentTimeMillis() / 500L % 2L == 0L;
            if (this.reason.isEmpty() && !this.focused) {
               var2.text("Причина выговора", var3 + 6.0F, var5, 18.0F, 7.4F, -5793154);
            } else {
               String var26 = this.reason;

               while (var26.length() > 1 && var2.textWidth(var26, 7.4F) > var4 - 16.0F) {
                  var26 = var26.substring(1);
               }

               var2.text(var26, var3 + 6.0F, var5, 18.0F, 7.4F, -14404257);
               if (var23) {
                  var2.rect(var3 + 7.0F + var2.textWidth(var26, 7.4F), var5 + 4.0F, 0.8F, 10.0F, -14404257);
               }
            }

            var5 += 23.0F;
         }

         float var21 = var18 && var19 ? (var4 - 6.0F) / 2.0F : var4;
         if (var18) {
            boolean var24 = var1.place(var3, var5, var21, 20.0F, () -> {
               PaperUi.sound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.25F, 0.25F);
               this.send();
            });
            PaperUi.button(var2, "dos give", "Выписать выговор", var3, var5, var21, 20.0F, var24, -5951446, -3096);
         }

         if (var19) {
            String var25 = var6.uuid;
            boolean var27 = var1.place(var3 + var4 - var21, var5, var21, 20.0F, () -> {
               PaperUi.sound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.25F, 0.25F);
               AppsClient.send("dos", 3, var1x -> var1x.writeUtf(var25, 40));
            });
            PaperUi.button(var2, "dos clear", "Снять все", var3 + var4 - var21, var5, var21, 20.0F, var27, -12617163, -786456);
         }

         if (var18 || var19) {
            var5 += 27.0F;
         }

         if (!note.isEmpty() && System.currentTimeMillis() < noteUntil) {
            PaperUi.text(var2, note, var3, var5, var4, 7.0F, 9.0F, 3, noteOk ? -12617163 : -5951446);
         } else {
            PaperUi.text(
               var2,
               var7 >= var6.max
                  ? "Повышение закрыто, военная полиция извещена. Срок в КПЗ снимает все выговоры."
                  : "Три выговора закрывают повышение. Срок в КПЗ снимает все.",
               var3,
               var5,
               var4,
               6.4F,
               8.6F,
               3,
               -9148337
            );
         }
      }
   }

   void unfocus() {
      this.focused = false;
   }

   private void send() {
      String var1 = state.uuid;
      String var2 = this.reason.trim();
      if (var2.length() < 5) {
         noteOk = false;
         note = "Напишите причину (от 5 букв).";
         noteUntil = System.currentTimeMillis() + 4000L;
         this.focused = true;
      } else {
         AppsClient.send("dos", 2, var2x -> {
            var2x.writeUtf(var1, 40);
            var2x.writeUtf(var2, 120);
         });
         this.reason = "";
         this.focused = false;
      }
   }

   boolean typed(char var1) {
      if (!this.focused) {
         return false;
      } else {
         if (this.reason.length() < 60 && var1 >= ' ' && var1 != 167 && var1 != '&') {
            this.reason = this.reason + var1;
         }

         return true;
      }
   }

   boolean key(int var1) {
      if (!this.focused) {
         return false;
      } else {
         if (var1 == 256) {
            this.focused = false;
         } else if (var1 == 257 || var1 == 335) {
            this.send();
         } else if (var1 == 259 && !this.reason.isEmpty()) {
            this.reason = this.reason.substring(0, this.reason.length() - 1);
         } else if (var1 == 86 && Screen.hasControlDown()) {
            for (char var5 : Minecraft.getInstance().keyboardHandler.getClipboard().toCharArray()) {
               this.typed(var5);
            }
         }

         return true;
      }
   }

   private record Line(long ts, String by, String reason) {
   }

   static final class State {
      String uuid = "";
      String name = "";
      String faction = "";
      String rank = "";
      String unit = "";
      String post = "";
      String family = "";
      String familySince = "";
      int id;
      int kills;
      int deaths;
      int kpzCount;
      int max = 3;
      int rights;
      long played;
      long kpzSeconds;
      long joined;
      long seen;
      final List<FLPVDossierPage.Line> lines = new ArrayList<>();
   }
}
