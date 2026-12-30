package com.flpv.client.gui.rp;

import com.flpv.client.FLPVLicenceClient;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.interaction.FLPVPlayerInteractionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class FLPVLicenseIssueDialog extends Screen {
   private final int targetEntityId;
   private final String targetName;
   private final String licenceId;
   private final String title;
   private Checkbox exam;
   private Button issue;

   public FLPVLicenseIssueDialog(int var1, String var2, String var3, String var4) {
      super(Component.literal("Выдача лицензии"));
      this.targetEntityId = var1;
      this.targetName = var2 == null ? "" : var2;
      this.licenceId = var3;
      this.title = var4;
   }

   private String examName() {
      String var1 = this.licenceId;

      return switch (var1) {
         case "weapon" -> "стрельба на полигоне";
         case "air" -> "пилотирование";
         default -> "вождение на полигоне";
      };
   }

   protected void init() {
      int var1 = this.width / 2;
      int var2 = this.height / 2 - 10;
      this.exam = (Checkbox)this.addRenderableWidget(new Checkbox(var1 - 100, var2, 200, 20, Component.literal("Экзамен сдан"), false) {
         public void onPress() {
            super.onPress();
            if (FLPVLicenseIssueDialog.this.issue != null) {
               FLPVLicenseIssueDialog.this.issue.active = this.selected();
            }
         }
      });
      this.issue = (Button)this.addRenderableWidget(
         Button.builder(Component.literal("ВЫДАТЬ"), var1x -> this.send()).bounds(var1 - 153, var2 + 30, 100, 20).build()
      );
      this.issue.active = false;
      this.addRenderableWidget(Button.builder(Component.literal("§cПОРВАТЬ"), var1x -> {
         FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(20, this.targetEntityId, this.licenceId + ":tear"));
         this.onClose();
      }).bounds(var1 - 50, var2 + 30, 100, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("ОТМЕНА"), var1x -> this.onClose()).bounds(var1 + 53, var2 + 30, 100, 20).build());
   }

   private void send() {
      if (this.exam != null && this.exam.selected()) {
         FLPVNetwork.sendToServerSafe(new FLPVPlayerInteractionPacket(20, this.targetEntityId, this.licenceId + ":exam"));
         this.onClose();
      }
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      this.renderBackground(var1);
      int var5 = this.width / 2;
      int var6 = this.height / 2 - 78;
      var1.drawCenteredString(this.font, "§l" + this.title, var5, var6, 16777215);
      var1.drawCenteredString(this.font, "Экзаменуемый: §e" + this.targetName, var5, var6 + 16, 14077117);
      var1.drawCenteredString(this.font, "Экзамен: §f" + this.examName() + " §7(проводите лично)", var5, var6 + 28, 10852484);
      int var7 = FLPVLicenceClient.price();
      String var8 = var7 < 0 ? "по прейскуранту ВП" : (var7 == 0 ? "бесплатно" : var7 + " $");
      var1.drawCenteredString(this.font, "Стоимость: §a" + var8 + " §7(списывается с экзаменуемого)", var5, var6 + 40, 10852484);
      super.render(var1, var2, var3, var4);
   }

   public boolean isPauseScreen() {
      return false;
   }
}
