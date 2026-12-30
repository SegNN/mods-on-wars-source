package com.flpv.client.gui.economy;

import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.ui.FLPVUi;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

public class FLPVBotCheckScreen extends Screen {
   private static final int W = 210;
   private static final int H = 150;
   private static final int TILE_W = 48;
   private static final int TILE_H = 26;
   private static final Random RANDOM = new Random();
   private final int id;
   private final String prompt;
   private final int[] tiles;
   private final long endsAt;
   private final int attempt;
   private final int attempts;
   private int left;
   private int top;
   private final int[] tileX;
   private final int[] tileY;
   private boolean sent;

   private FLPVBotCheckScreen(int var1, String var2, int[] var3, int var4, int var5, int var6) {
      super(Component.literal("Проверка на бота"));
      this.id = var1;
      this.prompt = var2;
      this.tiles = var3;
      this.endsAt = System.currentTimeMillis() + var4;
      this.attempt = var5;
      this.attempts = var6;
      this.tileX = new int[var3.length];
      this.tileY = new int[var3.length];
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var0 == 1) {
         int var3 = var1.readVarInt();
         String var4 = var1.readUtf(32);
         int var5 = Math.min(var1.readVarInt(), 12);
         int[] var6 = new int[var5];

         for (int var7 = 0; var7 < var5; var7++) {
            var6[var7] = var1.readVarInt();
         }

         int var12 = var1.readVarInt();
         int var8 = var1.readVarInt();
         int var9 = var1.readVarInt();
         var2.setScreen(new FLPVBotCheckScreen(var3, var4, var6, var12, var8, var9));
      } else if (var0 == 2) {
         boolean var10 = var1.readBoolean();
         String var11 = var1.readUtf(200);
         if (var2.screen instanceof FLPVBotCheckScreen) {
            var2.setScreen(null);
         }

         if (var2.player != null) {
            var2.player.displayClientMessage(Component.literal((var10 ? "§a" : "§c") + var11), true);
         }
      }
   }

   protected void init() {
      int var1 = Math.max(0, this.width - 210 - 20);
      int var2 = Math.max(0, this.height - 150 - 20);
      this.left = 10 + (var1 == 0 ? 0 : RANDOM.nextInt(var1 + 1));
      this.top = 10 + (var2 == 0 ? 0 : RANDOM.nextInt(var2 + 1));
      int[] var3 = new int[this.tiles.length];
      int var4 = 0;

      while (var4 < var3.length) {
         var3[var4] = var4++;
      }

      for (int var10 = var3.length - 1; var10 > 0; var10--) {
         int var5 = RANDOM.nextInt(var10 + 1);
         int var6 = var3[var10];
         var3[var10] = var3[var5];
         var3[var5] = var6;
      }

      byte var11 = 66;
      byte var12 = 38;

      for (int var13 = 0; var13 < this.tiles.length; var13++) {
         int var7 = var3[var13];
         int var8 = this.left + 6 + var7 % 3 * var11;
         int var9 = this.top + 54 + var7 / 3 * var12;
         this.tileX[var13] = var8 + RANDOM.nextInt(Math.max(1, var11 - 48));
         this.tileY[var13] = var9 + RANDOM.nextInt(Math.max(1, var12 - 26));
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private int tileAt(double var1, double var3) {
      for (int var5 = 0; var5 < this.tiles.length; var5++) {
         if (var1 >= this.tileX[var5] && var1 < this.tileX[var5] + 48 && var3 >= this.tileY[var5] && var3 < this.tileY[var5] + 26) {
            return var5;
         }
      }

      return -1;
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      var1.fill(0, 0, this.width, this.height, -2013265920);
      FLPVUi.panel(var1, this.left, this.top, 210, 150, -2307672);
      var1.fill(this.left, this.top, this.left + 210, this.top + 16, -14607081);
      FLPVUi.text(var1, this.font, "ПРОВЕРКА НА БОТА", this.left + 6, this.top + 4, -998837);
      String var5 = this.attempt + "/" + this.attempts;
      FLPVUi.text(var1, this.font, var5, this.left + 210 - 6 - this.font.width(var5), this.top + 4, -7699842);
      FLPVUi.text(var1, this.font, "Нажмите на число:", this.left + 6, this.top + 22, -856342);
      String var6 = this.prompt + " = ?";
      var1.pose().pushPose();
      var1.pose().translate(this.left + 6, this.top + 33, 0.0F);
      var1.pose().scale(1.5F, 1.5F, 1.0F);
      var1.drawString(this.font, var6, 0, 0, -998837, true);
      var1.pose().popPose();
      int var7 = this.sent ? -1 : this.tileAt(var2, var3);

      for (int var8 = 0; var8 < this.tiles.length; var8++) {
         FLPVUi.control(var1, this.tileX[var8], this.tileY[var8], 48, 26, var8 == var7, false);
         String var9 = String.valueOf(this.tiles[var8]);
         var1.drawString(this.font, var9, this.tileX[var8] + (48 - this.font.width(var9)) / 2, this.tileY[var8] + 9, -856342, true);
      }

      long var11 = Math.max(0L, this.endsAt - System.currentTimeMillis());
      float var10 = Math.min(1.0F, (float)var11 / 60000.0F);
      var1.fill(this.left + 6, this.top + 150 - 8, this.left + 210 - 6, this.top + 150 - 5, -16119545);
      var1.fill(this.left + 6, this.top + 150 - 8, this.left + 6 + (int)(198.0F * var10), this.top + 150 - 5, var11 < 10000L ? -1096636 : -2307672);
      super.render(var1, var2, var3, var4);
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 == 0 && !this.sent) {
         int var6 = this.tileAt(var1, var3);
         if (var6 >= 0) {
            this.sent = true;
            AppsClient.send("bot", 1, var2 -> {
               var2.writeVarInt(this.id);
               var2.writeVarInt(var6);
            });
            return true;
         }
      }

      return super.mouseClicked(var1, var3, var5);
   }
}
