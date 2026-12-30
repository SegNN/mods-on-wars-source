package com.flpv.client.kpk.app;

import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.kpk.TabletScreen;
import com.flpv.org.OrgFlag;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class FlagEditorApp extends StyledApp {
   private static final int MAX_UNDO = 30;
   private final byte[] canvas;
   private final List<byte[]> undo = new ArrayList<>();
   private final Consumer<byte[]> onSave;
   private FlagEditorApp.Tool tool = FlagEditorApp.Tool.PENCIL;
   private int color = 7;
   private boolean mirror;
   private boolean strokeDown;
   private int lastX = -1;
   private int lastY = -1;
   private byte[] pending;

   public static void open(byte[] var0, Consumer<byte[]> var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.screen instanceof TabletScreen var5) {
         var5.openChild(var2x -> new FlagEditorApp(var2x, var0, var1));
      } else {
         Screen var3 = var2.screen;
         var2.setScreen(new AppHostScreen(Component.literal("Флаг"), var4 -> new FlagEditorApp(() -> {
            var4.run();
            var2.setScreen(var3);
         }, var0, var1)));
      }
   }

   private FlagEditorApp(Runnable var1, byte[] var2, Consumer<byte[]> var3) {
      super(var1);
      this.onSave = var3;
      this.canvas = OrgFlag.valid(var2) ? (byte[])var2.clone() : OrgFlag.blank();
   }

   private void commitStroke() {
      if (this.pending != null) {
         this.undo.add(this.pending);
         if (this.undo.size() > 30) {
            this.undo.remove(0);
         }

         this.pending = null;
      }
   }

   private void undoStep() {
      if (!this.undo.isEmpty()) {
         byte[] var1 = this.undo.remove(this.undo.size() - 1);
         System.arraycopy(var1, 0, this.canvas, 0, 384);
      }
   }

   private void clearAll() {
      this.undo.add((byte[])this.canvas.clone());
      Arrays.fill(this.canvas, (byte)this.color);
   }

   private void set(int var1, int var2, byte var3) {
      if (var1 >= 0 && var1 < 24 && var2 >= 0 && var2 < 16) {
         this.canvas[var2 * 24 + var1] = var3;
      }
   }

   private byte get(int var1, int var2) {
      return this.canvas[var2 * 24 + var1];
   }

   void apply(int var1, int var2) {
      if (var1 >= 0 && var1 < 24 && var2 >= 0 && var2 < 16) {
         if (this.tool == FlagEditorApp.Tool.PICK) {
            this.color = this.get(var1, var2);
            this.tool = FlagEditorApp.Tool.PENCIL;
         } else {
            if (this.tool == FlagEditorApp.Tool.PENCIL) {
               if (this.get(var1, var2) != this.color || this.mirror && this.get(23 - var1, var2) != this.color) {
                  if (this.pending != null) {
                     this.commitStroke();
                  }

                  this.set(var1, var2, (byte)this.color);
                  if (this.mirror) {
                     this.set(23 - var1, var2, (byte)this.color);
                  }
               }
            } else if (this.tool == FlagEditorApp.Tool.FILL) {
               byte var3 = this.get(var1, var2);
               if (var3 != this.color && this.pending != null) {
                  this.commitStroke();
                  this.flood(var1, var2, var3, (byte)this.color);
               }
            }
         }
      }
   }

   private void flood(int var1, int var2, byte var3, byte var4) {
      ArrayDeque var5 = new ArrayDeque();
      var5.add(new int[]{var1, var2});
      this.set(var1, var2, var4);
      int[] var6 = new int[]{1, -1, 0, 0};
      int[] var7 = new int[]{0, 0, 1, -1};

      while (!var5.isEmpty()) {
         int[] var8 = (int[])var5.poll();

         for (int var9 = 0; var9 < 4; var9++) {
            int var10 = var8[0] + var6[var9];
            int var11 = var8[1] + var7[var9];
            if (var10 >= 0 && var10 < 24 && var11 >= 0 && var11 < 16 && this.get(var10, var11) == var3) {
               this.set(var10, var11, var4);
               var5.add(new int[]{var10, var11});
            }
         }
      }

      if (this.mirror) {
         int var12 = 23 - var1;
         byte var13 = this.get(var12, var2);
         if (var13 != var4) {
            this.flood(var12, var2, var13, var4);
         }
      }
   }

   private void done() {
      this.onSave.accept((byte[])this.canvas.clone());
      this.closeApp();
   }

   @Override
   protected void draw() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      this.header("Флаг организации", "24 на 16 клеток, зеркало рисует сразу обе половины", 0.0F);
      float var1 = 78.0F;
      float var2 = this.H - 16.0F;
      float var3 = 14.0F;
      float var4 = Math.max(520.0F, this.W * 0.58F);
      this.panel(18.0F, var1, 18.0F + var4, var2, -15265008, -13423838);
      float var5 = var4 - 44.0F;
      float var6 = var2 - var1 - 44.0F;
      float var7 = (float)Math.floor(Math.min(var5 / 24.0F, var6 / 16.0F));
      float var8 = var7 * 24.0F;
      float var9 = var7 * 16.0F;
      float var10 = 18.0F + (var4 - var8) / 2.0F;
      float var11 = var1 + 22.0F + (var6 - var9) / 2.0F;
      this.fill(var10 - 6.0F, var11 - 6.0F, var10 + var8 + 6.0F, var11 + var9 + 6.0F, -16053752);
      this.outline(var10 - 6.0F, var11 - 6.0F, var10 + var8 + 6.0F, var11 + var9 + 6.0F, 1.0F, -10793409);

      for (int var12 = 0; var12 < 16; var12++) {
         for (int var13 = 0; var13 < 24; var13++) {
            this.fill(var10 + var13 * var7, var11 + var12 * var7, var10 + (var13 + 1) * var7, var11 + (var12 + 1) * var7, OrgFlag.color(this.get(var13, var12)));
         }
      }

      for (int var36 = 1; var36 < 24; var36++) {
         this.fill(var10 + var36 * var7, var11, var10 + var36 * var7 + 1.0F, var11 + var9, 570425344);
      }

      for (int var37 = 1; var37 < 16; var37++) {
         this.fill(var10, var11 + var37 * var7, var10 + var8, var11 + var37 * var7 + 1.0F, 570425344);
      }

      if (this.mirror) {
         this.fill(var10 + var8 / 2.0F - 1.0F, var11, var10 + var8 / 2.0F + 1.0F, var11 + var9, -1996488705);
      }

      boolean var38 = this.mx >= var10 && this.mx < var10 + var8 && this.my >= var11 && this.my < var11 + var9;
      this.click(var10, var11, var10 + var8, var11 + var9, () -> {});
      this.mark("canvas", var10, var11, var10 + var8, var11 + var9);
      boolean var39 = this.isPressed(var10, var11, var10 + var8, var11 + var9);
      int var14 = var38 ? (int)((this.mx - var10) / var7) : -1;
      int var15 = var38 ? (int)((this.my - var11) / var7) : -1;
      if (var39 && var38) {
         if (!this.strokeDown) {
            this.strokeDown = true;
            this.pending = (byte[])this.canvas.clone();
            this.lastX = this.lastY = -1;
         }

         if (var14 != this.lastX || var15 != this.lastY) {
            this.apply(var14, var15);
            this.lastX = var14;
            this.lastY = var15;
         }
      } else if (!var39) {
         if (this.strokeDown) {
            this.commitStroke();
         }

         this.pending = null;
         this.strokeDown = false;
         this.lastX = this.lastY = -1;
      }

      if (var38) {
         this.outline(var10 + var14 * var7, var11 + var15 * var7, var10 + (var14 + 1) * var7, var11 + (var15 + 1) * var7, 2.0F, -1);
      }

      float var16 = 18.0F + var4 + var3;
      float var17 = this.W - 18.0F;
      this.panel(var16, var1, var17, var2, -15265008, -13423838);
      float var18 = var16 + 18.0F;
      float var19 = var17 - 18.0F;
      float var20 = var1 + 16.0F;
      this.textMid("Так его увидят", var18, var20 + 8.0F, 15.0F, -6056318, 0);
      var20 += 20.0F;
      float var21 = Math.min(var19 - var18, 150.0F);
      float var22 = var21 * 16.0F / 24.0F;

      for (int var23 = 0; var23 < 16; var23++) {
         for (int var24 = 0; var24 < 24; var24++) {
            this.fill(
               var18 + var24 * var21 / 24.0F,
               var20 + var23 * var22 / 16.0F,
               var18 + (var24 + 1) * var21 / 24.0F,
               var20 + (var23 + 1) * var22 / 16.0F,
               OrgFlag.color(this.get(var24, var23))
            );
         }
      }

      this.outline(var18 - 1.0F, var20 - 1.0F, var18 + var21 + 1.0F, var20 + var22 + 1.0F, 2.0F, -16053752);
      float var46 = 30.800001F;
      float var47 = 17.6F;
      float var25 = var18 + var21 + 14.0F;

      for (int var26 = 0; var26 < 8; var26++) {
         for (int var27 = 0; var27 < 14; var27++) {
            int var28 = Math.min(23, var27 * 24 / 14);
            int var29 = Math.min(15, var26 * 16 / 8);
            this.fill(
               var25 + var27 * var46 / 14.0F,
               var20 + var26 * var47 / 8.0F,
               var25 + (var27 + 1) * var46 / 14.0F,
               var20 + (var26 + 1) * var47 / 8.0F,
               OrgFlag.color(this.get(var28, var29))
            );
         }
      }

      this.textMid("в списке", var25, var20 + var47 + 14.0F, 14.0F, -6056318, 0);
      var20 += Math.max(var22, var47 + 22.0F) + 14.0F;
      float var48 = (var19 - var18 - 16.0F) / 3.0F;

      for (int var49 = 0; var49 < FlagEditorApp.Tool.values().length; var49++) {
         FlagEditorApp.Tool var51 = FlagEditorApp.Tool.values()[var49];
         float var54 = var18 + var49 * (var48 + 8.0F);
         boolean var30 = this.tool == var51;
         boolean var31 = this.click(var54, var20, var54 + var48, var20 + 44.0F, () -> this.tool = var51);
         this.toolPlate(var54, var20, var54 + var48, var20 + 44.0F, var30, var31);
         this.icon(var51.icon, var54 + 20.0F, var20 + 22.0F, 18.0F, var30 ? -2307672 : -6056318);
         this.textMid(this.fit(var51.label, 14.0F, var48 - 38.0F), var54 + 36.0F, var20 + 22.0F, 14.0F, var30 ? -1055018 : -6056318, 0);
         this.mark("tool:" + var51.name(), var54, var20, var54 + var48, var20 + 44.0F);
      }

      var20 += 56.0F;
      this.pickBtn(
         this.mirror ? "Зеркало включено" : "Зеркало выключено",
         var18,
         var20,
         var19,
         var20 + 38.0F,
         this.mirror,
         15.0F,
         "mirror",
         () -> this.mirror = !this.mirror
      );
      var20 += 50.0F;
      this.textMid("Цвет", var18, var20 + 6.0F, 15.0F, -6056318, 0);
      var20 += 22.0F;
      byte var50 = 8;
      float var52 = (var19 - var18 - (var50 - 1) * 6) / var50;
      var52 = Math.min(var52, 34.0F);
      float var55 = var50 * var52 + (var50 - 1) * 6;
      float var56 = var18 + (var19 - var18 - var55) / 2.0F;

      for (int var57 = 0; var57 < 32; var57++) {
         float var32 = var56 + var57 % var50 * (var52 + 6.0F);
         float var33 = var20 + var57 / var50 * (var52 + 6.0F);
         int var34 = var57;
         boolean var35 = this.click(var32, var33, var32 + var52, var33 + var52, () -> {
            this.color = var34;
            if (this.tool == FlagEditorApp.Tool.PICK) {
               this.tool = FlagEditorApp.Tool.PENCIL;
            }
         });
         this.fill(var32, var33, var32 + var52, var33 + var52, OrgFlag.PALETTE[var57]);
         if (this.color == var57) {
            this.outline(var32 - 3.0F, var33 - 3.0F, var32 + var52 + 3.0F, var33 + var52 + 3.0F, 3.0F, -998837);
         } else {
            this.outline(var32, var33, var32 + var52, var33 + var52, var35 ? 2.0F : 1.0F, var35 ? -1 : -12042702);
         }

         this.mark("pal:" + var57, var32, var33, var32 + var52, var33 + var52);
      }

      var20 += 4.0F * (var52 + 6.0F) + 6.0F;
      float var58 = (var19 - var18 - 10.0F) / 2.0F;
      this.btn("Шаг назад", var18, var20, var18 + var58, var20 + 36.0F, -14936044, -1055018, 15.0F, "undo", this::undoStep);
      this.btn("Залить всё", var18 + var58 + 10.0F, var20, var19, var20 + 36.0F, -14936044, -1055018, 15.0F, "clear", this::clearAll);
      float var59 = var2 - 16.0F;
      float var60 = var59 - 46.0F;
      this.btn("Назад", var18, var60, var18 + var58, var59, -14936044, -1055018, 17.0F, "back", () -> this.closeApp());
      this.btn("Готово", var18 + var58 + 10.0F, var60, var19, var59, -2307672, -15068147, 17.0F, "save", this::done);
   }

   public void paintForTests(int var1, int var2, int var3) {
      this.color = var3;
      this.tool = FlagEditorApp.Tool.PENCIL;
      this.pending = (byte[])this.canvas.clone();
      this.apply(var1, var2);
      this.commitStroke();
   }

   public byte[] canvasForTests() {
      return (byte[])this.canvas.clone();
   }

   private static enum Tool {
      PENCIL("КАРАНДАШ", "brush"),
      FILL("ЗАЛИВКА", "drop"),
      PICK("ПИПЕТКА", "crosshair");

      final String label;
      final String icon;

      private Tool(String var3, String var4) {
         this.label = var3;
         this.icon = var4;
      }
   }
}
