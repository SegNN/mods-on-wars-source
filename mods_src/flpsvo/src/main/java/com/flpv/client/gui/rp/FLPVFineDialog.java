package com.flpv.client.gui.rp;

import com.flpv.client.kpk.app.AppsClient;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

public class FLPVFineDialog extends FLPVBlankScreen {
   private static final int[] PRESETS = new int[]{250, 500, 1000, 2500, 5000};
   private final int targetEntityId;
   private final UUID targetUuid;
   private boolean partner;
   private static final int OFFICER = 3;
   private static final int PARTNER = 4;

   public FLPVFineDialog(int var1, UUID var2, String var3) {
      super("Штрафной бланк");
      this.targetEntityId = var1;
      this.targetUuid = var2;
      String var4 = var3 != null && !var3.isBlank() ? var3 : "";
      this.fields.add(new FLPVBlankScreen.Field("НАРУШИТЕЛЬ (ИМЯ / ИГРОВОЕ ИМЯ)", "имя или игровое имя", var4, 40, false, true, ""));
      this.fields.add(new FLPVBlankScreen.Field("ПРИЧИНА НАРУШЕНИЯ", "например: неподчинение приказу", "", 120, false, true, ""));
      this.fields.add(new FLPVBlankScreen.Field("СТАТЬЯ / ПУНКТ УСТАВА (ЕСЛИ ПРЕДУСМОТРЕНЫ)", "например: ст. 12 п. 3", "", 60, false, false, ""));
      this.fields
         .add(new FLPVBlankScreen.Field("СОТРУДНИК, ВЫПИСАВШИЙ ШТРАФ (ФИО / ИГРОВОЕ ИМЯ)", "ваше ФИО или игровое имя", playerName(), 40, false, true, ""));
      this.fields.add(new FLPVBlankScreen.Field("ДОКАЗАТЕЛЬСТВА / ПРИМЕЧАНИЯ (ЕСЛИ ЕСТЬ)", "свидетели, изъятое, обстоятельства", "", 200, false, false, ""));
      this.fields.add(new FLPVBlankScreen.Field("СУММА ШТРАФА (ВВЕДИТЕ ЧИСЛО, 50–50000)", "сумма", "500", 5, true, true, "$"));
      this.focus = 1;
   }

   @Override
   protected int plusField() {
      return this.partner ? 4 : 3;
   }

   @Override
   protected String plusLabel() {
      return this.partner ? "−" : "+";
   }

   @Override
   protected void onPlus() {
      if (this.partner) {
         this.fields.remove(4);
         this.partner = false;
         if (this.focus >= 4) {
            this.focus = Math.max(0, this.focus - 1);
         }
      } else {
         this.fields
            .add(
               4,
               new FLPVBlankScreen.Field(
                  "НАПАРНИК (ИГРОВОЕ ИМЯ, ВП ВАШЕЙ СТОРОНЫ, РЯДОМ)", "игровое имя напарника", this.nearestPartner(), 40, false, false, ""
               )
            );
         this.partner = true;
         this.focus = 4;
      }
   }

   private String nearestPartner() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null) {
         String var2 = "";
         double var3 = 256.0;

         for (Player var6 : var1.level.players()) {
            if (var6 != var1.player && var6.getId() != this.targetEntityId && !var6.isSpectator()) {
               double var7 = var6.distanceToSqr(var1.player);
               if (var7 <= var3) {
                  var3 = var7;
                  var2 = var6.getGameProfile().getName();
               }
            }
         }

         return var2;
      } else {
         return "";
      }
   }

   @Override
   protected String headerTitle() {
      return "БЛАНК ПОСТАНОВЛЕНИЯ О ВЗЫСКАНИИ";
   }

   @Override
   protected String submitLabel() {
      return "ВЫПИСАТЬ ШТРАФ";
   }

   @Override
   protected int[] presets() {
      return PRESETS;
   }

   @Override
   protected String presetLabel(int var1) {
      return var1 + " $";
   }

   @Override
   protected int numberMin() {
      return 50;
   }

   @Override
   protected int numberMax() {
      return 50000;
   }

   @Override
   protected String numberProblem() {
      int var1 = this.number();
      return var1 >= 50 && var1 <= 50000 ? null : "Сумма штрафа: от 50 до 50000 $";
   }

   @Override
   protected int noteHeight() {
      return 20;
   }

   @Override
   protected int drawNote(GuiGraphics var1, PoseStack var2, int var3, int var4) {
      this.fontLabel.draw(var2, "ВАША ДОЛЯ В PAY DAY: 20 %, ОФИЦЕР 30 %, КОМАНДИР ВП 40 %.", var3, var4, -12102295);
      this.fontLabel.draw(var2, "ОСТАЛЬНОЕ УХОДИТ В КАЗНУ ВОЕННОЙ ПОЛИЦИИ.", var3, var4 + 9, -12102295);
      return var4 + 20;
   }

   @Override
   protected void send() {
      int var1 = this.number();
      String var2 = this.text(0);
      String var3 = this.text(1);
      String var4 = this.text(2);
      String var5 = this.text(3);
      String var6 = this.text(this.partner ? 5 : 4);
      String var7 = this.partner ? this.text(4) : "";
      AppsClient.send("blank", 2, var8 -> {
         var8.writeInt(this.targetEntityId);
         var8.writeInt(var1);
         var8.writeUtf(var2, 40);
         var8.writeUtf(var3, 120);
         var8.writeUtf(var4, 60);
         var8.writeUtf(var5, 40);
         var8.writeUtf(var6, 200);
         var8.writeUtf(var7, 40);
      });
   }

   public void testType(String var1, String var2) {
      this.numberField().value = var1;
      this.fields.get(1).value = var2;
   }

   public void testSubmit() {
      this.submit();
   }
}
