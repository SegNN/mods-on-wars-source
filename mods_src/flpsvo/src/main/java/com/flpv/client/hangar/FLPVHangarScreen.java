package com.flpv.client.hangar;

import com.flpv.client.graffiti.GraffitiSync;
import com.flpv.client.graffiti.IvfPaintSource;
import com.flpv.client.graffiti.PaintEditor;
import com.flpv.client.graffiti.PaintOverlay;
import com.flpv.client.graffiti.PaintRegistry;
import com.flpv.client.graffiti.PaintSource;
import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.ui.FLPVWorldProjection;
import com.mojang.blaze3d.platform.Window;
import java.util.Arrays;
import java.util.List;
import java.util.zip.CRC32;
import mcinterface1201.BuilderEntityExisting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class FLPVHangarScreen extends Screen {
   final HangarUi ui = new HangarUi(this);
   boolean customizing;
   int tab;
   String pickedKey = "";
   final PaintEditor editor = new PaintEditor();
   private String editKey = "";
   private boolean painting;
   private boolean dragOrbit;
   private long exitAskedAt;
   private long lastFrame;
   private long editorAskedAt;
   private boolean inEditor;
   private int afterEditor = -1;
   private int orbitButton = -1;
   private double polledX = Double.NaN;
   private double polledY = Double.NaN;
   boolean noModel;
   private long noModelAt;
   private long askedAt;
   private String keptKey = "";
   private byte[] kept;
   private long keptVersion;
   private double lastX = Double.NaN;
   private double lastY = Double.NaN;

   public FLPVHangarScreen() {
      super(Component.literal("Ангар"));
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   void afterEditor(int var1) {
      this.afterEditor = var1;
   }

   protected void init() {
      if (this.inEditor) {
         this.inEditor = false;
         int var1 = this.afterEditor;
         this.afterEditor = -1;
         if (var1 < 0) {
            this.closeCustom();
         } else {
            this.openTab(var1);
         }
      }
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      if (FLPVHangarClient.state() != null) {
         if (this.exitAskedAt != 0L && System.currentTimeMillis() - this.exitAskedAt > 3000L) {
            FLPVHangarClient.close();
         } else {
            if (this.customizing
               && this.editorPage()
               && (
                  System.currentTimeMillis() - this.editorAskedAt > 4000L
                     || FLPVHangarClient.lastResultAt() > this.editorAskedAt && !FLPVHangarClient.lastResultOk()
               )) {
               this.openCustom(0);
            }

            this.pollOrbit();
            long var5 = System.nanoTime();
            float var7 = this.lastFrame == 0L ? 0.016F : Math.min(0.1F, (float)(var5 - this.lastFrame) / 1.0E9F);
            this.lastFrame = var5;
            if (!this.painting) {
               keyOrbit(var7);
            }

            double[] var8 = cursor();
            AppHostScreen.draw(this.ui, var1, var8[0], var8[1], var7);
         }
      }
   }

   static double[] cursor() {
      Minecraft var0 = Minecraft.getInstance();
      Window var1 = var0.getWindow();
      return new double[]{
         var0.mouseHandler.xpos() * var1.getGuiScaledWidth() / Math.max(1, var1.getScreenWidth()), var0.mouseHandler.ypos() * var1.getGuiScaledHeight() / Math.max(1, var1.getScreenHeight())
      };
   }

   static double deskX(double var0) {
      return var0 * 800.0 / Math.max(1, Minecraft.getInstance().getWindow().getGuiScaledWidth());
   }

   static double deskY(double var0) {
      return var0 * 528.0 / Math.max(1, Minecraft.getInstance().getWindow().getGuiScaledHeight());
   }

   boolean turning() {
      return this.dragOrbit;
   }

   private void pollOrbit() {
      Minecraft var1 = Minecraft.getInstance();
      if (this.dragOrbit && this.orbitButton >= 0 && !this.painting) {
         long var2 = var1.getWindow().getWindow();
         if (GLFW.glfwGetMouseButton(var2, this.orbitButton) != 1) {
            this.stopOrbit();
         } else {
            double[] var4 = new double[1];
            double[] var5 = new double[1];
            GLFW.glfwGetCursorPos(var2, var4, var5);
            if (!Double.isNaN(this.polledX)) {
               double var6 = (double)var1.getWindow().getGuiScaledWidth() / Math.max(1, var1.getWindow().getScreenWidth());
               double var8 = (var4[0] - this.polledX) * var6;
               double var10 = (var5[0] - this.polledY) * var6;
               if (var8 != 0.0 || var10 != 0.0) {
                  FLPVHangarClient.orbit(var8, var10);
               }
            }

            this.polledX = var4[0];
            this.polledY = var5[0];
         }
      } else {
         this.polledX = Double.NaN;
      }
   }

   private void startOrbit(int var1) {
      this.dragOrbit = true;
      this.orbitButton = var1;
      this.polledX = Double.NaN;
   }

   private void stopOrbit() {
      if (this.dragOrbit) {
         FLPVHangarClient.releaseOrbit();
      }

      this.dragOrbit = false;
      this.orbitButton = -1;
      this.polledX = Double.NaN;
   }

   static void keyOrbit(float var0) {
      long var1 = Minecraft.getInstance().getWindow().getWindow();
      float var3 = 0.0F;
      float var4 = 0.0F;
      if (GLFW.glfwGetKey(var1, 81) == 1) {
         var3--;
      }

      if (GLFW.glfwGetKey(var1, 69) == 1) {
         var3++;
      }

      if (GLFW.glfwGetKey(var1, 87) == 1) {
         var4++;
      }

      if (GLFW.glfwGetKey(var1, 83) == 1) {
         var4--;
      }

      if (var3 != 0.0F || var4 != 0.0F) {
         FLPVHangarClient.turn(var3 * 75.0F * var0, var4 * 45.0F * var0);
      }
   }

   private static boolean canPay(FLPVHangarClient.State var0, FLPVHangarClient.Entry var1) {
      boolean var2 = var0.battleCoins >= var1.battle();
      return var2
         && (
            var0.payFaction
               ? var0.factionDollars >= var1.priceDollars() && var0.factionMaterials >= var1.priceMaterials()
               : var0.dollars >= var1.priceDollars() && var0.materials >= var1.priceMaterials()
         );
   }

   FLPVHangarScreen.Act action(FLPVHangarClient.State var1, FLPVHangarClient.Entry var2) {
      return switch (var2.kind()) {
         case 0, 4, 5 -> !var2.rankOk()
            ? new FLPVHangarScreen.Act("Нужно звание", false)
            : (
               !var2.unitOk()
                  ? new FLPVHangarScreen.Act("Только " + var2.unit(), false)
                  : new FLPVHangarScreen.Act("Выехать", var2.kind() != 4 || canPay(var1, var2))
            );
         case 1 -> new FLPVHangarScreen.Act("На карте", false);
         case 2 -> new FLPVHangarScreen.Act("В ремонте", false);
         case 3 -> !var2.rankOk()
            ? new FLPVHangarScreen.Act("Нужно звание", false)
            : (
               !var2.unitOk()
                  ? new FLPVHangarScreen.Act("Только " + var2.unit(), false)
                  : (
                     var1.dollars < var2.priceDollars()
                        ? new FLPVHangarScreen.Act("Не хватает $ " + HangarBase.num(var2.priceDollars() - var1.dollars), false)
                        : (
                           var1.materials < var2.priceMaterials()
                              ? new FLPVHangarScreen.Act("Не хватает трофеев", false)
                              : new FLPVHangarScreen.Act(var2.priceMaterials() > 0 ? "Купить" : "Купить за $ " + HangarBase.num(var2.priceDollars()), true)
                        )
                  )
            );
         default -> new FLPVHangarScreen.Act("Не изучена", false);
      };
   }

   void select(FLPVHangarClient.State var1, String var2) {
      if (!var2.equals(var1.selected)) {
         for (FLPVHangarClient.Entry var4 : var1.entries) {
            if (var4.ref().equals(var2)) {
               this.stopEditor();
               this.customizing = false;
               var1.selected = var2;
               FLPVHangarClient.aimAt(var4);
               FLPVHangarClient.send(2, var1x -> var1x.writeUtf(var2, 80));
               this.ui.reveal(var2);
               return;
            }
         }
      }
   }

   private void step(FLPVHangarClient.State var1, int var2) {
      List var3 = this.ui.shown(var1);
      if (!var3.isEmpty()) {
         int var4 = -1;

         for (int var5 = 0; var5 < var3.size(); var5++) {
            if (((FLPVHangarClient.Entry)var3.get(var5)).ref().equals(var1.selected)) {
               var4 = var5;
            }
         }

         this.select(var1, ((FLPVHangarClient.Entry)var3.get(Math.max(0, Math.min(var3.size() - 1, var4 < 0 ? 0 : var4 + var2)))).ref());
      }
   }

   void primary(FLPVHangarClient.State var1) {
      FLPVHangarClient.Entry var2 = var1.selectedEntry();
      if (var2 != null && this.action(var1, var2).enabled()) {
         switch (var2.kind()) {
            case 0:
            case 4:
            case 5:
               FLPVHangarClient.send(6, var1x -> var1x.writeUtf(var2.ref(), 80));
            case 1:
            case 2:
            default:
               break;
            case 3:
               FLPVHangarClient.send(4, var1x -> var1x.writeUtf(var2.ref(), 80));
         }
      }
   }

   void exit() {
      this.stopEditor();
      if (this.exitAskedAt == 0L) {
         this.exitAskedAt = System.currentTimeMillis();
         FLPVHangarClient.send(7);
      }
   }

   void openTab(int var1) {
      if (var1 != 1 && var1 != 4) {
         this.openCustom(var1);
      } else {
         this.stopEditor();
         this.customizing = true;
         this.tab = var1;
         this.pickedKey = "";
         this.ui.pageChanged();
         this.editorAskedAt = System.currentTimeMillis();
         FLPVHangarClient.send(var1 == 1 ? 18 : 19);
      }
   }

   boolean editorPage() {
      return this.tab == 1 || this.tab == 4;
   }

   void openCustom(int var1) {
      this.stopEditor();
      this.customizing = true;
      this.tab = var1;
      this.pickedKey = "";
      this.ui.pageChanged();
   }

   void closeCustom() {
      this.stopEditor();
      this.customizing = false;
      this.pickedKey = "";
      this.ui.pageChanged();
      FLPVHangarClient.State var1 = FLPVHangarClient.state();
      if (var1 != null && var1.custom != null) {
         boolean var2 = !var1.custom.previewSub.isEmpty() && !var1.custom.previewSub.equals(var1.custom.currentSub);

         for (FLPVHangarClient.Kit var4 : var1.custom.kits) {
            var2 |= var4.preview();
         }

         if (var2) {
            FLPVHangarClient.send(2, var1x -> var1x.writeUtf(var1.selected, 80));
         }
      }
   }

   String picked(FLPVHangarClient.Custom var1) {
      return !this.pickedKey.isEmpty() ? this.pickedKey : (!var1.previewSub.isEmpty() ? var1.previewSub : var1.currentSub);
   }

   FLPVHangarScreen.Act customAction(FLPVHangarClient.State var1) {
      FLPVHangarClient.Custom var2 = var1.custom;
      if (this.tab == 0) {
         for (FLPVHangarClient.Skin var4 : var2.skins) {
            if (var4.sub().equals(this.picked(var2))) {
               return var4.sub().equals(var2.currentSub)
                  ? new FLPVHangarScreen.Act("Стоит", false)
                  : (var4.owned() ? new FLPVHangarScreen.Act("Покрасить", true) : buy(var1, var4.price()));
            }
         }
      } else if (this.tab == 3 || this.tab == 5) {
         for (FLPVHangarClient.Kit var6 : var2.kits) {
            if (var6.key().equals(this.pickedKey)) {
               return var6.owned() ? new FLPVHangarScreen.Act(var6.active() ? "Снять" : "Поставить", true) : buy(var1, var6.price());
            }
         }
      }

      return new FLPVHangarScreen.Act("Выберите слева", false);
   }

   private static FLPVHangarScreen.Act buy(FLPVHangarClient.State var0, long var1) {
      return var0.dollars < var1
         ? new FLPVHangarScreen.Act("Не хватает $ " + HangarBase.num(var1 - var0.dollars), false)
         : new FLPVHangarScreen.Act("Купить за $ " + HangarBase.num(var1), true);
   }

   void pickRow(int var1) {
      FLPVHangarClient.State var2 = FLPVHangarClient.state();
      if (var2 != null && var2.custom != null && var1 >= 0) {
         FLPVHangarClient.Custom var3 = var2.custom;
         if (this.tab == 0 && var1 < var3.skins.size()) {
            String var6 = var3.skins.get(var1).sub();
            if (var6.equals(this.picked(var3))) {
               return;
            }

            this.pickedKey = var6;
            sendSkin(var6, 0);
         } else if ((this.tab == 3 || this.tab == 5) && var1 < var3.kits.size()) {
            FLPVHangarClient.Kit var4 = var3.kits.get(var1);
            boolean var5 = var4.key().equals(this.pickedKey);
            this.pickedKey = var4.key();
            if (!var4.owned() && (var5 || !var4.preview())) {
               sendKit(var4.key(), 0);
            }
         }
      }
   }

   String cabinView() {
      if (this.customizing && this.tab == 5) {
         return this.pickedKey.startsWith("ivf|") ? this.pickedKey.substring(4) : "";
      } else {
         return null;
      }
   }

   void dropPreview() {
      FLPVHangarClient.State var1 = FLPVHangarClient.state();
      if (var1 != null && var1.custom != null) {
         if (this.tab == 0) {
            sendSkin(var1.custom.currentSub, 0);
         } else {
            for (FLPVHangarClient.Kit var3 : var1.custom.kits) {
               if (var3.key().equals(this.pickedKey) && var3.preview()) {
                  sendKit(var3.key(), 0);
               }
            }
         }

         this.pickedKey = "";
      }
   }

   void customPrimary() {
      FLPVHangarClient.State var1 = FLPVHangarClient.state();
      if (var1 != null && var1.custom != null && this.customAction(var1).enabled()) {
         if (this.tab == 0) {
            sendSkin(this.picked(var1.custom), 1);
         } else if (this.tab == 3 || this.tab == 5) {
            sendKit(this.pickedKey, 1);
         }
      }
   }

   private static void sendSkin(String var0, int var1) {
      FLPVHangarClient.send(9, var2 -> {
         var2.writeUtf(var0, 40);
         var2.writeByte(var1);
      });
   }

   private static void sendKit(String var0, int var1) {
      FLPVHangarClient.send(10, var2 -> {
         var2.writeUtf(var0, 80);
         var2.writeByte(var1);
      });
   }

   static Entity standEntity(FLPVHangarClient.State var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.level == null) {
         return null;
      } else {
         Entity var2 = null;
         double var3 = 1.0E9;

         for (Entity var6 : var1.level
            .getEntitiesOfClass(
               Entity.class,
               new AABB(var0.stageX - 5.0, var0.stageY - 3.0, var0.stageZ - 5.0, var0.stageX + 5.0, var0.stageY + 6.0, var0.stageZ + 5.0),
               var0x -> var0x instanceof BuilderEntityExisting || IvfPaintSource.of(var0x) != null
            )) {
            double var7 = var6.position().distanceToSqr(var0.stageX, var0.stageY, var0.stageZ);
            if (var7 < var3) {
               var3 = var7;
               var2 = var6;
            }
         }

         return var2;
      }
   }

   boolean startEditor(FLPVHangarClient.State var1) {
      if (this.editor.overlay() != null) {
         return true;
      } else if (this.noModel && System.currentTimeMillis() - this.noModelAt < 2000L) {
         return false;
      } else {
         Entity var2 = standEntity(var1);
         PaintSource var3 = var2 == null ? null : GraffitiSync.sourceOf(var2);
         if (var3 == null) {
            return false;
         } else {
            String var4 = var2.getUUID().toString();
            boolean var5 = var4.equals(this.keptKey);
            byte[] var6 = var5 ? this.kept : null;
            long var7 = var5 ? this.keptVersion : 0L;
            if (!var5 && var1.custom.hasGraffiti) {
               String var9 = GraffitiSync.idFor(var4);
               if (var9 == null) {
                  return false;
               }

               var7 = GraffitiSync.versionFor(var4);
               var6 = GraffitiSync.png(var9, var7);
               if (var6 == null) {
                  if (System.currentTimeMillis() - this.askedAt > 3000L) {
                     this.askedAt = System.currentTimeMillis();
                     FLPVHangarClient.send(16, var1x -> var1x.writeUtf(var9, 16));
                  }

                  return false;
               }
            }

            GraffitiSync.setEditing(var4, true);
            PaintOverlay var10 = PaintRegistry.attach(var4, var3, var6);
            if (var10 != null && !var10.objects.isEmpty()) {
               this.noModel = false;
               if (var6 != null) {
                  var10.version = var7;
               }

               this.editKey = var4;
               this.editor.bind(var10);
               FLPVHangarClient.closeUp(0.8);
               return true;
            } else {
               PaintRegistry.detach(var4);
               GraffitiSync.setEditing(var4, false);
               this.noModel = true;
               this.noModelAt = System.currentTimeMillis();
               return false;
            }
         }
      }
   }

   void stopEditor() {
      this.endStroke();
      if (this.editor.overlay() != null) {
         if (this.editor.hasUnsaved()) {
            this.uploadGraffiti();
         }

         GraffitiSync.setEditing(this.editKey, false);
         this.editor.bind(null);
      }

      this.editKey = "";
   }

   void cancelGraffiti() {
      this.endStroke();
      if (this.editor.overlay() != null) {
         PaintRegistry.detach(this.editKey);
         GraffitiSync.setEditing(this.editKey, false);
         this.editor.bind(null);
         this.editKey = "";
      }
   }

   void uploadGraffiti() {
      PaintOverlay var1 = this.editor.overlay();
      if (var1 != null) {
         if (!var1.hasPaint()) {
            FLPVHangarClient.send(15);
            var1.version = 0L;
            this.keep(null, 0L);
         } else {
            byte[] var2 = var1.export();
            if (var2.length >= 8) {
               FLPVHangarClient.send(12, var1x -> var1x.writeInt(var2.length));

               for (short var3 = 0; var3 < var2.length; var3 += 20000) {
                  byte[] var4 = Arrays.copyOfRange(var2, var3, Math.min(var2.length, var3 + 20000));
                  FLPVHangarClient.send(13, var1x -> var1x.writeByteArray(var4));
               }

               FLPVHangarClient.send(14);
               CRC32 var5 = new CRC32();
               var5.update(var2);
               var1.version = var5.getValue();
               this.keep(var2, var1.version);
            }
         }
      }
   }

   private void keep(byte[] var1, long var2) {
      this.keptKey = this.editKey;
      this.kept = var1;
      this.keptVersion = var2;
      this.editor.markSaved();
   }

   static double[][] screenRay(double var0, double var2) {
      Minecraft var4 = Minecraft.getInstance();
      int var5 = var4.getWindow().getGuiScaledWidth();
      int var6 = var4.getWindow().getGuiScaledHeight();
      Vec3[] var7 = FLPVWorldProjection.ray(var0, var2, var5, var6);
      Vec3[] var8 = FLPVWorldProjection.ray(var0 + 8.0, var2, var5, var6);
      Vec3[] var9 = FLPVWorldProjection.ray(var0, var2 - 8.0, var5, var6);
      if (var7 != null && var8 != null && var9 != null) {
         Vec3 var10 = var8[1].subtract(var7[1]).normalize();
         Vec3 var11 = var9[1].subtract(var7[1]).normalize();
         return new double[][]{
            {var7[0].x, var7[0].y, var7[0].z},
            {var7[1].x, var7[1].y, var7[1].z},
            {var10.x, var10.y, var10.z},
            {var11.x, var11.y, var11.z}
         };
      } else {
         return null;
      }
   }

   private void paintAt(double var1, double var3) {
      double[][] var5 = screenRay(var1, var3);
      if (var5 != null) {
         this.editor.stamp(var5[0], var5[1], var5[2], var5[3]);
      }
   }

   private void paintTo(double var1, double var3) {
      this.editor.refresh();
      if (Double.isNaN(this.lastX)) {
         this.paintAt(var1, var3);
      } else {
         double var5 = Math.hypot(var1 - this.lastX, var3 - this.lastY);
         int var7 = (int)Math.max(1.0, Math.ceil(var5 / 1.5));

         for (int var8 = 1; var8 <= var7; var8++) {
            this.paintAt(this.lastX + (var1 - this.lastX) * var8 / var7, this.lastY + (var3 - this.lastY) * var8 / var7);
         }
      }

      this.lastX = var1;
      this.lastY = var3;
   }

   private void endStroke() {
      if (this.painting) {
         this.editor.end();
      }

      this.painting = false;
      this.lastX = this.lastY = Double.NaN;
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      FLPVHangarClient.State var4 = FLPVHangarClient.state();
      if (var1 == 256) {
         if (this.ui.asking()) {
            this.ui.askOver();
         } else if (this.customizing && var4 != null && var4.custom != null) {
            this.closeCustom();
         } else {
            this.exit();
         }

         return true;
      } else if (this.ui.asking()) {
         return true;
      } else if (this.customizing && this.tab == 2 && this.editor.overlay() != null && (var3 & 2) != 0 && var1 == 90) {
         this.endStroke();
         this.editor.undo();
         return true;
      } else if (zoomKey(var1)) {
         return true;
      } else {
         if (var4 != null && !var4.entries.isEmpty() && !this.customizing) {
            if (var1 == 264 || var1 == 262 || var1 == 68) {
               this.step(var4, 1);
               return true;
            }

            if (var1 == 265 || var1 == 263 || var1 == 65) {
               this.step(var4, -1);
               return true;
            }

            if (var1 == 257 || var1 == 335) {
               this.primary(var4);
               return true;
            }
         }

         return super.keyPressed(var1, var2, var3);
      }
   }

   static boolean zoomKey(int var0) {
      if (var0 != 61 && var0 != 334 && var0 != 266) {
         if (var0 != 45 && var0 != 333 && var0 != 267) {
            return false;
         }

         FLPVHangarClient.zoom(-1.0);
      } else {
         FLPVHangarClient.zoom(1.0);
      }

      return true;
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      FLPVHangarClient.State var6 = FLPVHangarClient.state();
      if (var6 == null) {
         return true;
      } else if (this.ui.onUi(var1, var3)) {
         this.ui.mouseClicked(deskX(var1), deskY(var3), var5);
         return true;
      } else if (var5 == 0 && this.customizing && var6.custom != null && this.tab == 2 && this.editor.overlay() != null) {
         this.painting = true;
         this.editor.begin();
         this.lastX = this.lastY = Double.NaN;
         this.paintTo(var1, var3);
         return true;
      } else {
         this.startOrbit(var5);
         return true;
      }
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (this.painting && var5 == 0) {
         this.paintTo(var1, var3);
      }

      return true;
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      if (this.painting && var5 == 0) {
         this.endStroke();
      }

      if (this.dragOrbit && var5 == this.orbitButton) {
         this.stopOrbit();
      }

      this.ui.mouseReleased(deskX(var1), deskY(var3), var5);
      return true;
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      if (this.ui.onUi(var1, var3)) {
         this.ui.mouseScrolled(deskX(var1), deskY(var3), var5);
      } else {
         FLPVHangarClient.zoom(var5);
      }

      return true;
   }

   public void removed() {
      super.removed();
      this.stopOrbit();
      this.stopEditor();
      this.inEditor = System.currentTimeMillis() - this.editorAskedAt <= 10000L;
      if (FLPVHangarClient.active() && this.exitAskedAt == 0L && System.currentTimeMillis() - this.editorAskedAt > 10000L) {
         this.exitAskedAt = System.currentTimeMillis();
         FLPVHangarClient.send(7);
      }
   }

   record Act(String label, boolean enabled) {
   }
}
