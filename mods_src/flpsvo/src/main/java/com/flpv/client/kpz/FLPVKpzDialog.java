package com.flpv.client.kpz;

import com.flpv.client.gui.rp.FLPVBlankScreen;
import com.flpv.client.kpk.app.AppsClient;

public class FLPVKpzDialog extends FLPVBlankScreen {
   private static final int[] TERMS = new int[]{5, 10, 15, 30, 60};
   public static final int TERM_MAX = 120;
   private final int targetEntityId;

   public FLPVKpzDialog(int var1, String var2) {
      super("Бланк задержания");
      this.targetEntityId = var1;
      String var3 = var2 != null && !var2.isBlank() ? var2 : "";
      this.fields.add(new FLPVBlankScreen.Field("ЗАДЕРЖАННЫЙ (ИМЯ / ИГРОВОЕ ИМЯ)", "имя или игровое имя", var3, 40, false, true, ""));
      this.fields.add(new FLPVBlankScreen.Field("ПРИЧИНА ЗАДЕРЖАНИЯ", "например: неподчинение приказу", "", 120, false, true, ""));
      this.fields.add(new FLPVBlankScreen.Field("СТАТЬЯ / ПУНКТ УСТАВА (ЕСЛИ ПРЕДУСМОТРЕНЫ)", "например: ст. 12 п. 3", "", 60, false, false, ""));
      this.fields
         .add(new FLPVBlankScreen.Field("СОТРУДНИК, ОФОРМИВШИЙ ЗАДЕРЖАНИЕ (ФИО / ИГРОВОЕ ИМЯ)", "ваше ФИО или игровое имя", playerName(), 40, false, true, ""));
      this.fields.add(new FLPVBlankScreen.Field("ДОКАЗАТЕЛЬСТВА / ПРИМЕЧАНИЯ (ЕСЛИ ЕСТЬ)", "свидетели, изъятое, обстоятельства", "", 200, false, false, ""));
      this.fields.add(new FLPVBlankScreen.Field("СРОК В КПЗ (ВВЕДИТЕ ЧИСЛО МИНУТ, 1–120)", "минуты", "", 3, true, true, "мин."));
      this.focus = 1;
   }

   @Override
   protected String headerTitle() {
      return "БЛАНК ЗАДЕРЖАНИЯ";
   }

   @Override
   protected String submitLabel() {
      return "ПОСТАВИТЬ ШТАМП";
   }

   @Override
   protected int[] presets() {
      return TERMS;
   }

   @Override
   protected String presetLabel(int var1) {
      return var1 + " МИН.";
   }

   @Override
   protected int numberMin() {
      return 1;
   }

   @Override
   protected int numberMax() {
      return 120;
   }

   @Override
   protected String numberProblem() {
      int var1 = this.number();
      return var1 >= 1 && var1 <= 120 ? null : "Срок в КПЗ: введите от 1 до 120 минут";
   }

   @Override
   protected String stampTop() {
      return "КПЗ";
   }

   @Override
   protected String stampBottom() {
      return this.number() + " МИН.";
   }

   @Override
   protected void send() {
      int var1 = this.number();
      String var2 = this.text(0);
      String var3 = this.text(1);
      String var4 = this.text(2);
      String var5 = this.text(3);
      String var6 = this.text(4);
      AppsClient.send("blank", 1, var7 -> {
         var7.writeInt(this.targetEntityId);
         var7.writeInt(var1);
         var7.writeUtf(var2, 40);
         var7.writeUtf(var3, 120);
         var7.writeUtf(var4, 60);
         var7.writeUtf(var5, 40);
         var7.writeUtf(var6, 200);
      });
   }

   public void testType(String var1, int var2) {
      this.fields.get(1).value = var1;
      this.numberField().value = String.valueOf(var2);
   }
}
