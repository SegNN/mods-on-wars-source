package com.flpv.client.kpk.app;

import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.TabletScreen;
import com.flpv.client.patch.FLPVPatchManager;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.SaveCustomPatchPacket;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class PatchEditorApp extends StyledApp {
   private static final int[] PALETTE = new int[]{
      -15066598,
      -13290960,
      -11906726,
      -7699846,
      -3355444,
      -1,
      -1096636,
      -4645860,
      -8446691,
      -13787655,
      -14452030,
      -15315332,
      -1395960,
      -14385206,
      -15448207,
      -14498466,
      -15368131,
      -15445203,
      -12877066,
      -14856488,
      -14796150,
      -10262799,
      -12371766,
      -13554047
   };
   private static final int MAX_UNDO = 20;
   private final String patchId;
   private final int[][] canvas;
   private final List<int[][]> undo = new ArrayList<>();
   private int[][] pending;
   private PatchEditorApp.Tool tool = PatchEditorApp.Tool.BRUSH;
   private int color = -1096636;
   private final AppWindow.Field nameField = new AppWindow.Field("название нашивки", 24);
   private boolean nameError;
   private boolean confirming;
   private boolean strokeDown;
   private int lastX = -1;
   private int lastY = -1;
   private boolean saved;

   public static void open(String var0, String var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.screen instanceof TabletScreen var5) {
         var5.openChild(var2x -> new PatchEditorApp(var2x, var0, var1));
      } else {
         Screen var3 = var2.screen;
         var2.setScreen(new AppHostScreen(Component.literal("Нашивка"), var4 -> new PatchEditorApp(() -> {
            var4.run();
            var2.setScreen(var3);
         }, var0, var1)));
      }
   }

   private PatchEditorApp(Runnable var1, String var2, String var3) {
      super(var1);
      this.patchId = var2 != null && !var2.isEmpty() ? var2 : "custom_patch_1";
      this.canvas = FLPVPatchManager.getOrCreateDraft(this.patchId);
      if (var3 != null && !var3.isBlank() && !var3.contains("Кастомная нашивка") && !var3.contains("Пустая нашивка")) {
         this.nameField.set(var3.trim());
      }
   }

   private int[][] copyOfCanvas() {
      int[][] var1 = new int[15][22];

      for (int var2 = 0; var2 < 15; var2++) {
         System.arraycopy(this.canvas[var2], 0, var1[var2], 0, 22);
      }

      return var1;
   }

   private void commitStroke() {
      if (this.pending != null) {
         this.undo.add(this.pending);
         if (this.undo.size() > 20) {
            this.undo.remove(0);
         }

         this.pending = null;
      }
   }

   private void undoStep() {
      if (!this.undo.isEmpty()) {
         int[][] var1 = this.undo.remove(this.undo.size() - 1);

         for (int var2 = 0; var2 < 15; var2++) {
            System.arraycopy(var1[var2], 0, this.canvas[var2], 0, 22);
         }

         FLPVPatchManager.saveDraft(this.patchId, this.canvas);
      }
   }

   private void clearAll() {
      this.undo.add(this.copyOfCanvas());
      int[][] var1 = FLPVPatchManager.createDefaultCanvas();

      for (int var2 = 0; var2 < 15; var2++) {
         System.arraycopy(var1[var2], 0, this.canvas[var2], 0, 22);
      }

      FLPVPatchManager.saveDraft(this.patchId, this.canvas);
   }

   void apply(int var1, int var2) {
      if (FLPVPatchManager.isInsideFlag(var1, var2)) {
         if (this.tool == PatchEditorApp.Tool.BRUSH) {
            if (this.canvas[var2][var1] != this.color) {
               if (this.pending != null) {
                  this.commitStroke();
               }

               this.canvas[var2][var1] = this.color;
            }
         } else if (this.tool == PatchEditorApp.Tool.ERASER) {
            int var3 = FLPVPatchManager.isFlagBorder(var1, var2) ? -15067114 : -14014426;
            if (this.canvas[var2][var1] != var3) {
               if (this.pending != null) {
                  this.commitStroke();
               }

               this.canvas[var2][var1] = var3;
            }
         } else if (this.tool == PatchEditorApp.Tool.FILL) {
            int var4 = this.canvas[var2][var1];
            if (var4 != this.color && this.pending != null) {
               this.commitStroke();
               this.flood(var1, var2, var4, this.color);
            }
         }

         FLPVPatchManager.saveDraft(this.patchId, this.canvas);
      }
   }

   private void flood(int var1, int var2, int var3, int var4) {
      ArrayDeque var5 = new ArrayDeque();
      var5.add(new int[]{var1, var2});
      this.canvas[var2][var1] = var4;
      int[] var6 = new int[]{1, -1, 0, 0};
      int[] var7 = new int[]{0, 0, 1, -1};

      while (!var5.isEmpty()) {
         int[] var8 = (int[])var5.poll();

         for (int var9 = 0; var9 < 4; var9++) {
            int var10 = var8[0] + var6[var9];
            int var11 = var8[1] + var7[var9];
            if (FLPVPatchManager.isInsideFlag(var10, var11) && this.canvas[var11][var10] == var3) {
               this.canvas[var11][var10] = var4;
               var5.add(new int[]{var10, var11});
            }
         }
      }
   }

   private String cleanName() {
      return this.nameField.text.replaceAll("[^\\p{L}\\p{N} \\-_«»\"']", "").trim();
   }

   private void askSave() {
      if (this.cleanName().isEmpty()) {
         this.nameError = true;
         this.focus(this.nameField);
      } else {
         this.confirming = true;
      }
   }

   private void doSave() {
      byte[] var1 = FLPVPatchManager.convertCanvasToPngBytes(this.canvas);
      FLPVPatchManager.registerCustomPatchFromBytes(this.patchId, var1);
      FLPVNetwork.sendToServerSafe(new SaveCustomPatchPacket(this.patchId, this.cleanName(), var1));
      this.saved = true;
      this.closeApp();
   }

   @Override
   protected boolean backInApp() {
      if (this.confirming) {
         this.confirming = false;
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected void draw() {
      this.setModal(this.confirming);
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      this.header("Нашивка", "рисуется один раз, потом лежит в «Инвентаре» и носится на броне", 0.0F);
      float var1 = 78.0F;
      float var2 = this.H - 16.0F;
      float var3 = 14.0F;
      float var4 = Math.max(520.0F, this.W * 0.55F);
      this.panel(18.0F, var1, 18.0F + var4, var2, -15265008, -13423838);
      this.textMid("22 на 15 точек", 38.0F, var1 + 24.0F, 15.0F, -6056318, 0);
      float var5 = var4 - 44.0F;
      float var6 = var2 - var1 - 70.0F;
      float var7 = (float)Math.floor(Math.min(var5 / 22.0F, var6 / 15.0F));
      float var8 = var7 * 22.0F;
      float var9 = var7 * 15.0F;
      float var10 = 18.0F + (var4 - var8) / 2.0F;
      float var11 = var1 + 46.0F + (var6 - var9) / 2.0F;
      this.fill(var10 - 6.0F, var11 - 6.0F, var10 + var8 + 6.0F, var11 + var9 + 6.0F, -16053752);
      this.outline(var10 - 6.0F, var11 - 6.0F, var10 + var8 + 6.0F, var11 + var9 + 6.0F, 1.0F, -10793409);

      for (int var12 = 0; var12 < 15; var12++) {
         for (int var13 = 0; var13 < 22; var13++) {
            this.fill(
               var10 + var13 * var7, var11 + var12 * var7, var10 + (var13 + 1) * var7, var11 + (var12 + 1) * var7, this.canvas[var12][var13] | 0xFF000000
            );
         }
      }

      for (int var31 = 1; var31 < 22; var31++) {
         this.fill(var10 + var31 * var7, var11, var10 + var31 * var7 + 1.0F, var11 + var9, 570425344);
      }

      for (int var32 = 1; var32 < 15; var32++) {
         this.fill(var10, var11 + var32 * var7, var10 + var8, var11 + var32 * var7 + 1.0F, 570425344);
      }

      boolean var33 = this.mx >= var10 && this.mx < var10 + var8 && this.my >= var11 && this.my < var11 + var9;
      this.click(var10, var11, var10 + var8, var11 + var9, () -> {});
      this.mark("canvas", var10, var11, var10 + var8, var11 + var9);
      boolean var34 = !this.confirming && this.isPressed(var10, var11, var10 + var8, var11 + var9);
      int var14 = var33 ? (int)((this.mx - var10) / var7) : -1;
      int var15 = var33 ? (int)((this.my - var11) / var7) : -1;
      if (var34 && var33) {
         if (!this.strokeDown) {
            this.strokeDown = true;
            this.pending = this.copyOfCanvas();
            this.lastX = this.lastY = -1;
         }

         if (var14 != this.lastX || var15 != this.lastY) {
            this.apply(var14, var15);
            this.lastX = var14;
            this.lastY = var15;
         }
      } else if (!var34) {
         if (this.strokeDown) {
            this.commitStroke();
         }

         this.pending = null;
         this.strokeDown = false;
         this.lastX = this.lastY = -1;
      }

      if (var33 && !this.confirming) {
         this.outline(var10 + var14 * var7, var11 + var15 * var7, var10 + (var14 + 1) * var7, var11 + (var15 + 1) * var7, 2.0F, -1);
      }

      float var16 = 18.0F + var4 + var3;
      float var17 = this.W - 18.0F;
      this.panel(var16, var1, var17, var2, -15265008, -13423838);
      float var18 = var16 + 18.0F;
      float var19 = var17 - 18.0F;
      float var20 = var1 + 18.0F;
      this.textMid("Инструмент", var18, var20 + 8.0F, 15.0F, -6056318, 0);
      var20 += 24.0F;
      float var21 = (var19 - var18 - 16.0F) / 3.0F;

      for (int var22 = 0; var22 < PatchEditorApp.Tool.values().length; var22++) {
         PatchEditorApp.Tool var23 = PatchEditorApp.Tool.values()[var22];
         float var24 = var18 + var22 * (var21 + 8.0F);
         boolean var25 = this.tool == var23;
         boolean var26 = this.click(var24, var20, var24 + var21, var20 + 52.0F, () -> this.tool = var23);
         this.toolPlate(var24, var20, var24 + var21, var20 + 52.0F, var25, var26);
         this.icon(var23.icon, var24 + 24.0F, var20 + 26.0F, 20.0F, var25 ? -2307672 : -6056318);
         this.textMid(this.fit(var23.label, 15.0F, var21 - 46.0F), var24 + 42.0F, var20 + 26.0F, 15.0F, var25 ? -1055018 : -6056318, 0);
         this.mark("tool:" + var23.name(), var24, var20, var24 + var21, var20 + 52.0F);
      }

      var20 += 70.0F;
      this.textMid("Цвет", var18, var20 + 8.0F, 15.0F, -6056318, 0);
      var20 += 24.0F;
      byte var41 = 6;
      float var42 = (var19 - var18 - (var41 - 1) * 8) / var41;
      var42 = Math.min(var42, 44.0F);
      float var44 = var41 * var42 + (var41 - 1) * 8;
      float var45 = var18 + (var19 - var18 - var44) / 2.0F;

      for (int var46 = 0; var46 < PALETTE.length; var46++) {
         float var27 = var45 + var46 % var41 * (var42 + 8.0F);
         float var28 = var20 + var46 / var41 * (var42 + 8.0F);
         int var29 = PALETTE[var46];
         boolean var30 = this.click(var27, var28, var27 + var42, var28 + var42, () -> {
            this.color = var29;
            if (this.tool == PatchEditorApp.Tool.ERASER) {
               this.tool = PatchEditorApp.Tool.BRUSH;
            }
         });
         this.fill(var27, var28, var27 + var42, var28 + var42, var29);
         if (this.color == var29) {
            this.outline(var27 - 3.0F, var28 - 3.0F, var27 + var42 + 3.0F, var28 + var42 + 3.0F, 3.0F, -998837);
         } else {
            this.outline(var27, var28, var27 + var42, var28 + var42, var30 ? 2.0F : 1.0F, var30 ? -1 : -12042702);
         }

         this.mark("pal:" + var46, var27, var28, var27 + var42, var28 + var42);
      }

      var20 += 4.0F * (var42 + 8.0F) + 6.0F;
      float var47 = (var19 - var18 - 10.0F) / 2.0F;
      this.btn("Шаг назад", var18, var20, var18 + var47, var20 + 40.0F, -14936044, -1055018, 15.0F, "undo", this::undoStep);
      this.btn("Очистить", var18 + var47 + 10.0F, var20, var19, var20 + 40.0F, -14936044, -1055018, 15.0F, "clear", this::clearAll);
      var20 += 58.0F;
      this.textMid(this.nameError ? "Сначала назовите нашивку" : "Название", var18, var20 + 8.0F, 15.0F, this.nameError ? -2070182 : -6056318, 0);
      var20 += 24.0F;
      this.field(
         this.nameField,
         var18,
         var20,
         var19,
         var20 + 44.0F,
         16.0F,
         -1055018,
         -6056318,
         mix(-14936044, -16777216, 0.3F),
         this.nameError ? -2070182 : -13423838,
         -2307672
      );
      this.mark("name", var18, var20, var19, var20 + 44.0F);
      if (this.hasFocus(this.nameField)) {
         this.nameError = false;
      }

      float var48 = var2 - 18.0F;
      float var49 = var48 - 50.0F;
      this.btn("Назад", var18, var49, var18 + var47, var48, -14936044, -1055018, 17.0F, "back", () -> this.closeApp());
      this.btn("Сохранить", var18 + var47 + 10.0F, var49, var19, var48, -2307672, -15068147, 17.0F, "save", this::askSave);
      if (this.confirming) {
         this.drawConfirm();
      }

      this.drawToast();
   }

   private void drawConfirm() {
      this.popupLayer();
      this.absorb(0.0F, 0.0F, this.W, this.H, () -> {});
      this.fill(0.0F, 0.0F, this.W, this.H, -938800889);
      float var1 = 560.0F;
      float var2 = 250.0F;
      float var3 = (this.W - var1) / 2.0F;
      float var4 = (this.H - var2) / 2.0F;
      this.panel(var3, var4, var3 + var1, var4 + var2, -15265008, -10793409);
      this.textMid("Сохранить нашивку?", var3 + 36.0F, var4 + 42.0F, 24.0F, -1055018, 0);
      this.textMid(this.fit("«" + this.cleanName() + "»", 18.0F, var1 - 72.0F), var3 + 36.0F, var4 + 76.0F, 18.0F, -2307672, 0);
      this.paragraph("Нашивка красится один раз. После сохранения перекрасить её уже нельзя.", var3 + 36.0F, var4 + 116.0F, 16.0F, var1 - 72.0F, -6056318, 3);
      float var5 = (var1 - 72.0F - 12.0F) / 2.0F;
      this.btn(
         "Ещё поправлю",
         var3 + 36.0F,
         var4 + var2 - 70.0F,
         var3 + 36.0F + var5,
         var4 + var2 - 22.0F,
         -14936044,
         -1055018,
         17.0F,
         "confirm-back",
         () -> this.confirming = false
      );
      this.btn(
         "Сохранить",
         var3 + 36.0F + var5 + 12.0F,
         var4 + var2 - 70.0F,
         var3 + var1 - 36.0F,
         var4 + var2 - 22.0F,
         -2307672,
         -15068147,
         17.0F,
         "confirm-save",
         this::doSave
      );
   }

   @Override
   protected void onClosed() {
      if (this.saved) {
         FLPVPatchManager.markPatchSaved(this.patchId);
      }
   }

   public void setToolForTests(PatchEditorApp.Tool var1, int var2) {
      this.tool = var1;
      this.color = 0xFF000000 | var2;
   }

   public void paintCellForTests(int var1, int var2) {
      this.pending = this.copyOfCanvas();
      this.apply(var1, var2);
      this.commitStroke();
   }

   public void setNameForTests(String var1) {
      this.nameField.set(var1.toUpperCase(Locale.ROOT).equals(var1) ? var1 : var1);
   }

   public boolean confirmingForTests() {
      return this.confirming;
   }

   public static enum Tool {
      BRUSH("КИСТЬ", "brush"),
      FILL("ЗАЛИВКА", "drop"),
      ERASER("ЛАСТИК", "cross");

      final String label;
      final String icon;

      private Tool(String var3, String var4) {
         this.label = var3;
         this.icon = var4;
      }
   }
}
