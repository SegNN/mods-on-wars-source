package com.flpv.client.kpk.app;

import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.kpk.TabletScreen;
import com.flpv.client.patch.DrawnPatchClient;
import com.flpv.look.LookData;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class DrawnPatchEditorApp extends StyledApp {
   private static final int N = 16;
   private static final int[] PALETTE = new int[]{
      0, -1, -16777216, -8621469, -1098954, -29696, -6656, -13904822, -16721409, -13665281, -8766224, -49976, -6266836, -19276, -6362960, -4667137
   };
   private static final int MAX_UNDO = 30;
   private static final int SV_COLS = 16;
   private static final int SV_ROWS = 6;
   private static final int HUE_CELLS = 32;
   private final int daysLeft;
   private final int[] canvas = new int[256];
   private final List<int[]> undo = new ArrayList<>();
   private int[] pending;
   private DrawnPatchEditorApp.Tool tool = DrawnPatchEditorApp.Tool.BRUSH;
   private int color = -1;
   private boolean symmetry;
   private boolean strokeDown;
   private boolean waiting;
   private int lastX = -1;
   private int lastY = -1;
   private float hue = 0.58F;
   private float sat = 0.9F;
   private float val = 0.95F;
   private int custom = 0xFF000000 | LookData.hsv(0.58F, 0.9F, 0.95F);
   private int spot;
   private final int spotWas;

   public static void open(int var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.screen instanceof TabletScreen var4) {
         var4.openChild(var1x -> new DrawnPatchEditorApp(var1x, var0));
      } else {
         Screen var2 = var1.screen;
         var1.setScreen(new AppHostScreen(Component.literal("Патч"), var3 -> new DrawnPatchEditorApp(() -> {
            var3.run();
            var1.setScreen(var2);
         }, var0)));
      }
   }

   private DrawnPatchEditorApp(Runnable var1, int var2) {
      super(var1);
      this.daysLeft = var2;
      Minecraft var3 = Minecraft.getInstance();
      int[] var4 = var3.player == null ? null : DrawnPatchClient.pixelsOf(var3.player.getUUID());
      if (var4 != null) {
         System.arraycopy(var4, 0, this.canvas, 0, this.canvas.length);
      }

      this.spotWas = var3.player == null ? 0 : DrawnPatchClient.spotOf(var3.player.getUUID());
      this.spot = this.spotWas == 0 ? 1 : this.spotWas;
      DrawnPatchClient.takeResult();
   }

   private void set(int var1, int var2, int var3) {
      this.canvas[var2 * 16 + var1] = var3;
      if (this.symmetry) {
         this.canvas[var2 * 16 + (15 - var1)] = var3;
      }
   }

   private void apply(int var1, int var2, boolean var3) {
      if (var1 >= 0 && var2 >= 0 && var1 < 16 && var2 < 16) {
         DrawnPatchEditorApp.Tool var4 = var3 ? DrawnPatchEditorApp.Tool.ERASER : this.tool;
         if (var4 == DrawnPatchEditorApp.Tool.FILL) {
            this.flood(var1, var2, this.color);
            if (this.symmetry) {
               this.flood(15 - var1, var2, this.color);
            }
         } else {
            this.set(var1, var2, var4 == DrawnPatchEditorApp.Tool.ERASER ? 0 : this.color);
         }
      }
   }

   private void flood(int var1, int var2, int var3) {
      int var4 = this.canvas[var2 * 16 + var1];
      if (var4 != var3) {
         ArrayDeque var5 = new ArrayDeque();
         var5.add(new int[]{var1, var2});
         this.canvas[var2 * 16 + var1] = var3;
         int[] var6 = new int[]{1, -1, 0, 0};
         int[] var7 = new int[]{0, 0, 1, -1};

         while (!var5.isEmpty()) {
            int[] var8 = (int[])var5.poll();

            for (int var9 = 0; var9 < 4; var9++) {
               int var10 = var8[0] + var6[var9];
               int var11 = var8[1] + var7[var9];
               if (var10 >= 0 && var11 >= 0 && var10 < 16 && var11 < 16 && this.canvas[var11 * 16 + var10] == var4) {
                  this.canvas[var11 * 16 + var10] = var3;
                  var5.add(new int[]{var10, var11});
               }
            }
         }
      }
   }

   private void pushUndo(int[] var1) {
      if (!Arrays.equals(var1, this.canvas)) {
         this.undo.add(var1);
         if (this.undo.size() > 30) {
            this.undo.remove(0);
         }
      }
   }

   private void undoStep() {
      if (!this.undo.isEmpty()) {
         System.arraycopy(this.undo.remove(this.undo.size() - 1), 0, this.canvas, 0, this.canvas.length);
      }
   }

   private void clearAll() {
      int[] var1 = (int[])this.canvas.clone();
      Arrays.fill(this.canvas, 0);
      this.pushUndo(var1);
   }

   private void pick(int var1) {
      this.color = var1;
      if (this.tool == DrawnPatchEditorApp.Tool.ERASER) {
         this.tool = DrawnPatchEditorApp.Tool.BRUSH;
      }
   }

   private void save() {
      if (!this.waiting) {
         if (this.daysLeft < 0) {
            this.say("Патч не куплен: купите «ПАТЧ» в «Маркете»", false);
         } else {
            this.waiting = true;
            if (this.spot != this.spotWas) {
               int var1 = this.spot;
               AppsClient.send("look", 3, var1x -> {
                  var1x.writeLong(0L);
                  var1x.writeByte(var1);
               });
            }

            int[] var2 = (int[])this.canvas.clone();
            AppsClient.send("look", 2, var1x -> {
               var1x.writeVarInt(var2.length);

               for (int var5 : var2) {
                  var1x.writeInt(var5);
               }
            });
         }
      }
   }

   @Override
   protected void update(float var1) {
      String var2 = DrawnPatchClient.takeResult();
      if (var2 != null) {
         this.waiting = false;
         boolean var3 = DrawnPatchClient.lastResultOk();
         this.say(var2, var3);
         if (var3) {
            Minecraft var4 = Minecraft.getInstance();
            if (var4.player != null) {
               var4.player.displayClientMessage(Component.literal("§a" + var2), true);
            }

            this.closeApp();
         }
      }
   }

   @Override
   protected void draw() {
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      this.header("Патч", this.daysLeft >= 0 ? "осталось дней: " + this.daysLeft : "патч не куплен", 0.0F);
      float var1 = 78.0F;
      float var2 = this.H - 48.0F;
      float var3 = 14.0F;
      float var4 = Math.max(480.0F, this.W * 0.47F);
      this.panel(18.0F, var1, 18.0F + var4, var2, -15265008, -13423838);
      this.textMid("Левая кнопка рисует, правая стирает", 38.0F, var1 + 26.0F, 16.0F, -6056318, 0);
      float var5 = var4 - 44.0F;
      float var6 = var2 - var1 - 66.0F;
      float var7 = (float)Math.floor(Math.min(var5, var6) / 16.0F);
      float var8 = var7 * 16.0F;
      float var9 = 18.0F + (var4 - var8) / 2.0F;
      float var10 = var1 + 48.0F + (var6 - var8) / 2.0F;

      for (int var11 = 0; var11 < 16; var11++) {
         for (int var12 = 0; var12 < 16; var12++) {
            int var13 = this.canvas[var11 * 16 + var12];
            this.fill(
               var9 + var12 * var7,
               var10 + var11 * var7,
               var9 + (var12 + 1) * var7,
               var10 + (var11 + 1) * var7,
               var13 != 0 ? var13 : ((var12 + var11 & 1) == 0 ? -14344166 : -14804459)
            );
         }
      }

      if (this.symmetry) {
         this.fill(var9 + var8 / 2.0F - 1.0F, var10, var9 + var8 / 2.0F + 1.0F, var10 + var8, 1727054411);
      }

      boolean var44 = this.mx >= var9 && this.mx < var9 + var8 && this.my >= var10 && this.my < var10 + var8;
      this.click(var9, var10, var9 + var8, var10 + var8, () -> {});
      this.mark("canvas", var9, var10, var9 + var8, var10 + var8);
      boolean var45 = this.isPressed(var9, var10, var9 + var8, var10 + var8);
      int var46 = var44 ? (int)((this.mx - var9) / var7) : -1;
      int var14 = var44 ? (int)((this.my - var10) / var7) : -1;
      if (var45 && var44) {
         boolean var15 = this.heldButton() == 1;
         if (!this.strokeDown) {
            this.strokeDown = true;
            this.pending = (int[])this.canvas.clone();
            this.lastX = this.lastY = -1;
         }

         if (var46 != this.lastX || var14 != this.lastY) {
            this.apply(var46, var14, var15);
            this.lastX = var46;
            this.lastY = var14;
         }
      } else if (!var45) {
         if (this.strokeDown && this.pending != null) {
            this.pushUndo(this.pending);
         }

         this.pending = null;
         this.strokeDown = false;
         this.lastX = this.lastY = -1;
      }

      if (var44) {
         this.outline(var9 + var46 * var7, var10 + var14 * var7, var9 + (var46 + 1) * var7, var10 + (var14 + 1) * var7, 2.0F, -1);
      }

      this.outline(var9 - 2.0F, var10 - 2.0F, var9 + var8 + 2.0F, var10 + var8 + 2.0F, 2.0F, -13423838);
      float var47 = 18.0F + var4 + var3;
      float var16 = this.W - 18.0F;
      this.panel(var47, var1, var16, var2, -15265008, -13423838);
      float var17 = var47 + 18.0F;
      float var18 = var16 - 18.0F;
      float var19 = var1 + 16.0F;
      float var20 = 60.0F;
      float var21 = Math.min(44.0F, (var18 - var17 - var20 - 18.0F - 56.0F) / 8.0F);

      for (int var22 = 0; var22 < PALETTE.length; var22++) {
         float var23 = var17 + var22 % 8 * (var21 + 8.0F);
         float var24 = var19 + var22 / 8 * (var21 + 8.0F);
         int var25 = PALETTE[var22];
         boolean var26 = this.click(var23, var24, var23 + var21, var24 + var21, () -> this.pick(var25));
         if (var25 == 0) {
            this.fill(var23, var24, var23 + var21, var24 + var21, -13094617);
            this.icon("cross", (var23 * 2.0F + var21) / 2.0F, var24 + var21 / 2.0F, var21 * 0.5F, -2765892);
         } else {
            this.fill(var23, var24, var23 + var21, var24 + var21, var25);
         }

         if (this.color == var25 && this.tool != DrawnPatchEditorApp.Tool.ERASER) {
            this.outline(var23 - 3.0F, var24 - 3.0F, var23 + var21 + 3.0F, var24 + var21 + 3.0F, 3.0F, -998837);
         } else {
            this.outline(var23, var24, var23 + var21, var24 + var21, var26 ? 2.0F : 1.0F, var26 ? -1 : -12042702);
         }

         this.mark("pal:" + var22, var23, var24, var23 + var21, var24 + var21);
      }

      float var56 = var18 - var20 + 6.0F;
      float var57 = var19 + 2.0F;
      boolean var58 = this.click(var56, var57, var56 + var20 - 12.0F, var57 + var20 - 12.0F, () -> this.pick(this.custom));
      this.fill(var56, var57, var56 + var20 - 12.0F, var57 + var20 - 12.0F, this.custom);
      this.outline(
         var56 - 3.0F,
         var57 - 3.0F,
         var56 + var20 - 9.0F,
         var57 + var20 - 9.0F,
         3.0F,
         this.color == this.custom && this.tool != DrawnPatchEditorApp.Tool.ERASER ? -998837 : (var58 ? -1 : -9807312)
      );
      this.textMid("свой", var56 + (var20 - 12.0F) / 2.0F, var57 + var20 + 2.0F, 14.0F, -6056318, 1);
      this.mark("own", var56, var57, var56 + var20 - 12.0F, var57 + var20 - 12.0F);
      var19 += 2.0F * (var21 + 8.0F) + 14.0F;
      float var59 = var18 - var17;
      float var60 = 54.0F;
      float var27 = var59 / 16.0F;
      float var28 = var60 / 6.0F;

      for (int var29 = 0; var29 < 6; var29++) {
         float var30 = 1.0F - var29 / 5.0F * 0.85F;

         for (int var31 = 0; var31 < 16; var31++) {
            float var32 = var31 / 15.0F;
            this.fill(
               var17 + var31 * var27,
               var19 + var29 * var28,
               var17 + (var31 + 1) * var27,
               var19 + (var29 + 1) * var28,
               0xFF000000 | LookData.hsv(this.hue, var32, var30)
            );
         }
      }

      this.click(var17, var19, var18, var19 + var60, () -> {});
      if (this.isPressed(var17, var19, var18, var19 + var60) && this.over(var17, var19, var18, var19 + var60)) {
         this.sat = Math.max(0.0F, Math.min(1.0F, (this.mx - var17) / var59));
         this.val = 1.0F - Math.max(0.0F, Math.min(1.0F, (this.my - var19) / var60)) * 0.85F;
         this.custom = 0xFF000000 | LookData.hsv(this.hue, this.sat, this.val);
         this.pick(this.custom);
      }

      this.outline(
         var17 + this.sat * (var59 - 8.0F),
         var19 + (1.0F - this.val) / 0.85F * (var60 - 8.0F),
         var17 + this.sat * (var59 - 8.0F) + 8.0F,
         var19 + (1.0F - this.val) / 0.85F * (var60 - 8.0F) + 8.0F,
         2.0F,
         this.val > 0.5F ? -16777216 : -1
      );
      this.mark("sv", var17, var19, var18, var19 + var60);
      var19 += var60 + 8.0F;
      float var61 = var59 / 32.0F;

      for (int var62 = 0; var62 < 32; var62++) {
         this.fill(var17 + var62 * var61, var19, var17 + (var62 + 1) * var61, var19 + 14.0F, 0xFF000000 | LookData.hsv((var62 + 0.5F) / 32.0F, 1.0F, 1.0F));
      }

      this.click(var17, var19, var18, var19 + 14.0F, () -> {});
      if (this.isPressed(var17, var19, var18, var19 + 14.0F) && this.over(var17, var19, var18, var19 + 14.0F)) {
         this.hue = Math.max(0.0F, Math.min(1.0F, (this.mx - var17) / var59));
         this.custom = 0xFF000000 | LookData.hsv(this.hue, this.sat, this.val);
         this.pick(this.custom);
      }

      this.fill(var17 + this.hue * (var59 - 4.0F), var19 - 3.0F, var17 + this.hue * (var59 - 4.0F) + 4.0F, var19 + 17.0F, -1);
      this.mark("hue", var17, var19, var18, var19 + 14.0F);
      var19 += 32.0F;
      float var63 = (var18 - var17 - 16.0F) / 3.0F;
      float var64 = 40.0F;
      DrawnPatchEditorApp.Tool[] var65 = DrawnPatchEditorApp.Tool.values();
      String[] var33 = new String[]{"Кисть", "Ластик", "Заливка"};
      String[] var34 = new String[]{"brush", "cross", "drop"};

      for (int var35 = 0; var35 < var65.length; var35++) {
         DrawnPatchEditorApp.Tool var36 = var65[var35];
         float var37 = var17 + var35 * (var63 + 8.0F);
         boolean var38 = this.tool == var36;
         boolean var39 = this.click(var37, var19, var37 + var63, var19 + var64, () -> this.tool = var36);
         this.toolPlate(var37, var19, var37 + var63, var19 + var64, var38, var39);
         this.icon(var34[var35], var37 + 24.0F, var19 + var64 / 2.0F, 18.0F, var38 ? -2307672 : -6056318);
         this.textMid(var33[var35], var37 + 40.0F, var19 + var64 / 2.0F, 15.0F, var38 ? -1055018 : -6056318, 0);
         this.mark("tool:" + var36.name(), var37, var19, var37 + var63, var19 + var64);
      }

      var19 += var64 + 10.0F;
      this.pickBtn(
         this.symmetry ? "Симметрия вкл." : "Симметрия",
         var17,
         var19,
         var17 + var63,
         var19 + var64,
         this.symmetry,
         15.0F,
         "sym",
         () -> this.symmetry = !this.symmetry
      );
      this.btn(
         "Отменить",
         var17 + var63 + 8.0F,
         var19,
         var17 + 2.0F * var63 + 8.0F,
         var19 + var64,
         this.undo.isEmpty() ? mix(-14936044, -16777216, 0.3F) : -14936044,
         this.undo.isEmpty() ? -11253445 : -1055018,
         15.0F,
         "undo",
         this::undoStep
      );
      this.btn("Очистить", var17 + 2.0F * (var63 + 8.0F), var19, var18, var19 + var64, -14936044, -1055018, 15.0F, "clear", this::clearAll);
      var19 += var64 + 16.0F;
      this.textMid("Так она выглядит на броне", var17, var19 + 8.0F, 15.0F, -6056318, 0);
      var19 += 22.0F;
      float var66 = Math.max(40.0F, Math.min(80.0F, var2 - 18.0F - 50.0F - 14.0F - var19 - 70.0F));
      this.panel(var17, var19, var18, var19 + var66, -7570594, -10595776);
      float var67 = (float)Math.floor(Math.min(64.0F, var66 - 8.0F) / 16.0F);
      this.preview(var17 + 20.0F, var19 + (var66 - var67 * 16.0F) / 2.0F, var67);
      this.preview(var17 + 20.0F + var67 * 16.0F + 24.0F, var19 + (var66 - 32.0F) / 2.0F, 2.0F);
      this.preview(var17 + 20.0F + var67 * 16.0F + 24.0F + 32.0F + 24.0F, var19 + (var66 - 16.0F) / 2.0F, 1.0F);
      var19 += var66 + 12.0F;
      this.textMid("Где носить", var17, var19 + 8.0F, 15.0F, -6056318, 0);
      var19 += 20.0F;
      float var68 = (var18 - var17 - 30.0F) / 6.0F;
      float var69 = 34.0F;
      String[] var70 = new String[]{"Снять", "Л. грудь", "П. грудь", "Л. плечо", "П. плечо", "Спина"};

      for (int var40 = 0; var40 < var70.length; var40++) {
         int var41 = var40;
         float var42 = var17 + var40 * (var68 + 6.0F);
         boolean var43 = this.spot == var40;
         this.pickBtn(var70[var40], var42, var19, var42 + var68, var19 + var69, var43, 14.0F, "spot:" + var40, () -> this.spot = var41);
      }

      float var71 = (var18 - var17 - 10.0F) / 2.0F;
      float var72 = var2 - 18.0F;
      float var73 = var72 - 46.0F;
      this.btn("Отмена", var17, var73, var17 + var71, var72, -14936044, -1055018, 16.0F, "back", () -> this.closeApp());
      if (this.waiting) {
         this.dead("Сохранение…", var17 + var71 + 10.0F, var73, var18, var72, -6056318, 16.0F);
      } else {
         this.btn("Сохранить", var17 + var71 + 10.0F, var73, var18, var72, -2307672, -15068147, 16.0F, "save", this::save);
      }

      this.textMid(
         this.fit("Патч видят все игроки рядом. Неприличные рисунки модераторы стирают", 15.0F, this.W - 36.0F - 12.0F),
         22.0F,
         this.H - 24.0F,
         15.0F,
         -6056318,
         0
      );
      this.drawToast();
   }

   private void preview(float var1, float var2, float var3) {
      for (int var4 = 0; var4 < 16; var4++) {
         for (int var5 = 0; var5 < 16; var5++) {
            int var6 = this.canvas[var4 * 16 + var5];
            if (var6 != 0) {
               this.fill(var1 + var5 * var3, var2 + var4 * var3, var1 + (var5 + 1) * var3, var2 + (var4 + 1) * var3, var6);
            }
         }
      }
   }

   public void paintForTests(int var1, int var2, int var3) {
      this.color = var3;
      this.tool = DrawnPatchEditorApp.Tool.BRUSH;
      this.apply(var1, var2, false);
   }

   public int[] canvasForTests() {
      return (int[])this.canvas.clone();
   }

   static enum Tool {
      BRUSH,
      ERASER,
      FILL;
   }
}
