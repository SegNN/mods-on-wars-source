package com.flpv.client.kpk.app;

import com.flpv.client.gunskin.GunSkinClient;
import com.flpv.client.gunskin.GunSkinPreview;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.TabletScreen;
import com.mojang.blaze3d.platform.NativeImage;
import com.tacz.guns.api.TimelessAPI;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public final class GunSkinEditorApp extends StyledApp {
   private static final int[] PALETTE = new int[]{
      -15658735,
      -13948117,
      -11908534,
      -8750470,
      -4868683,
      -1,
      -12894406,
      -11840736,
      -9733574,
      -7693733,
      -13481636,
      -12752757,
      -8872510,
      -6637096,
      -1384248,
      -13747378,
      -12623990,
      -9659439,
      -8446691,
      -4645860,
      -1096636,
      -14452030,
      -13787655,
      -1395960,
      -15445203,
      -15368131,
      -14498466,
      -13554047,
      -10262799,
      -8510770,
      -2414729,
      -415532,
      -15763858,
      -13773633,
      -15448207,
      -278748
   };
   private static final int MAX_UNDO = 40;
   private static final int MAX_UNDO_INTS = 3000000;
   private static final int[] BRUSH_SIZES = new int[]{1, 2, 3, 5};
   private static final int[] TOLERANCES = new int[]{0, 60, 160};
   private static final String[] TOLERANCE_NAMES = new String[]{"ТОЧНО", "СРЕДНЕ", "ШИРОКО"};
   private final String couponId;
   private final GunSkinClient.Weapon weapon;
   private final ResourceLocation editId = new ResourceLocation("flpv", "gunskin/edit");
   private NativeImage image;
   private DynamicTexture dyn;
   private int[] base;
   private int[] px;
   private int tw;
   private int th;
   private String error = "";
   private GunSkinPreview preview;
   private boolean dirty;
   private boolean view3d = true;
   private GunSkinEditorApp.Tool tool = GunSkinEditorApp.Tool.BRUSH;
   private int brush = 0;
   private int tolerance = 1;
   private int color = -1096636;
   private final AppWindow.Field hex = new AppWindow.Field("#RRGGBB", 7);
   private final AppWindow.Field nameField = new AppWindow.Field("название скина", 24);
   private boolean confirming;
   private final ArrayDeque<int[]> undo = new ArrayDeque<>();
   private int undoInts;
   private int[] stroke = new int[256];
   private int strokeLen;
   private boolean strokeDown;
   private int lastFx = -1;
   private int lastFy = -1;
   private int lastTx = -1;
   private int lastTy = -1;
   private float zoom2d = 1.0F;
   private float panX;
   private float panY;
   private float lastMx;
   private float lastMy;
   private GunSkinEditorApp.Phase phase = GunSkinEditorApp.Phase.EDIT;
   private byte[] png;
   private int sentChunks;
   private long phaseAt;
   private int seenAck = -1;
   private String hoverInfo = "";
   private boolean closedOk;

   public static void open(String var0, GunSkinClient.Weapon var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.screen instanceof TabletScreen var3) {
         var3.openChild(var2x -> new GunSkinEditorApp(var2x, var0, var1));
      }
   }

   private GunSkinEditorApp(Runnable var1, String var2, GunSkinClient.Weapon var3) {
      super(var1);
      this.couponId = var2;
      this.weapon = var3;
      this.nameField.set(var3.name().length() > 24 ? var3.name().substring(0, 24) : var3.name());
      this.hex.set(hexOf(this.color));

      try {
         this.load();
      } catch (Throwable var5) {
         this.error = "Не удалось открыть текстуру этого оружия: " + var5.getClass().getSimpleName();
      }
   }

   private void load() throws Exception {
      ResourceLocation var1 = TimelessAPI.getClientGunIndex(new ResourceLocation(this.weapon.gunId()))
         .map(var0 -> var0.getDefaultDisplay().getModelTexture())
         .orElse(null);
      if (var1 == null) {
         throw new IllegalStateException("gun pack not loaded");
      } else {
         NativeImage var2;
         try (InputStream var3 = Minecraft.getInstance().getResourceManager().open(var1)) {
            var2 = NativeImage.read(var3);
         }

         if (var2.getWidth() <= GunSkinClient.maxSide && var2.getHeight() <= GunSkinClient.maxSide) {
            this.image = var2;
            this.tw = this.image.getWidth();
            this.th = this.image.getHeight();
            this.base = new int[this.tw * this.th];
            this.px = new int[this.tw * this.th];

            for (int var9 = 0; var9 < this.th; var9++) {
               for (int var10 = 0; var10 < this.tw; var10++) {
                  int var5 = this.image.getPixelRGBA(var10, var9);
                  this.base[var9 * this.tw + var10] = var5;
                  this.px[var9 * this.tw + var10] = var5;
               }
            }

            this.dyn = new DynamicTexture(this.image);
            this.dyn.setFilter(false, false);
            Minecraft.getInstance().getTextureManager().register(this.editId, this.dyn);
            GunSkinClient.setEditTexture(this.editId);
            this.preview = GunSkinPreview.open(this.weapon.gunId(), this.tw, this.th);
            if (this.preview == null) {
               this.view3d = false;
            }
         } else {
            int var8 = var2.getWidth();
            int var4 = var2.getHeight();
            var2.close();
            throw new IllegalStateException("texture " + var8 + "x" + var4 + " is too large");
         }
      }
   }

   private static int abgr(int var0) {
      return var0 & -16711936 | var0 >> 16 & 0xFF | (var0 & 0xFF) << 16;
   }

   private static String hexOf(int var0) {
      return String.format(Locale.ROOT, "#%06X", var0 & 16777215);
   }

   private boolean setPx(int var1, int var2, int var3) {
      if (var1 >= 0 && var2 >= 0 && var1 < this.tw && var2 < this.th) {
         int var4 = var2 * this.tw + var1;
         int var5 = this.px[var4];
         int var6 = var5 & 0xFF000000 | var3 & 16777215;
         return this.writePx(var4, var1, var2, var5, var6);
      } else {
         return false;
      }
   }

   private boolean writePx(int var1, int var2, int var3, int var4, int var5) {
      if (var4 == var5) {
         return false;
      } else {
         if (this.strokeLen + 2 > this.stroke.length) {
            this.stroke = Arrays.copyOf(this.stroke, Math.min(this.stroke.length * 2, 3000000));
         }

         if (this.strokeLen + 2 > this.stroke.length) {
            return false;
         } else {
            this.stroke[this.strokeLen++] = var1;
            this.stroke[this.strokeLen++] = var4;
            this.px[var1] = var5;
            this.image.setPixelRGBA(var2, var3, var5);
            this.dirty = true;
            return true;
         }
      }
   }

   private void beginStroke() {
      this.strokeDown = true;
      this.strokeLen = 0;
   }

   private void endStroke() {
      this.strokeDown = false;
      if (this.strokeLen > 0) {
         this.undo.addLast(Arrays.copyOf(this.stroke, this.strokeLen));
         this.undoInts = this.undoInts + this.strokeLen;

         while (this.undo.size() > 40 || this.undoInts > 3000000) {
            this.undoInts = this.undoInts - this.undo.removeFirst().length;
         }
      }

      this.strokeLen = 0;
      this.lastFx = this.lastFy = this.lastTx = this.lastTy = -1;
   }

   private void undoStep() {
      if (!this.strokeDown && !this.undo.isEmpty()) {
         int[] var1 = this.undo.removeLast();
         this.undoInts -= var1.length;

         for (int var2 = var1.length - 2; var2 >= 0; var2 -= 2) {
            int var3 = var1[var2];
            this.px[var3] = var1[var2 + 1];
            this.image.setPixelRGBA(var3 % this.tw, var3 / this.tw, var1[var2 + 1]);
         }

         this.dirty = true;
      }
   }

   private void resetAll() {
      if (!this.strokeDown) {
         this.beginStroke();

         for (int var1 = 0; var1 < this.px.length; var1++) {
            if (this.px[var1] != this.base[var1]) {
               this.writePx(var1, var1 % this.tw, var1 / this.tw, this.px[var1], this.base[var1]);
            }
         }

         this.endStroke();
      }
   }

   private void use(int var1, int var2, boolean var3) {
      if (var1 >= 0 && var2 >= 0 && var1 < this.tw && var2 < this.th) {
         switch (this.tool) {
            case BRUSH:
            case ERASER:
               int var11 = BRUSH_SIZES[this.brush];
               int var5 = -(var11 - 1) / 2;

               for (int var6 = 0; var6 < var11; var6++) {
                  for (int var7 = 0; var7 < var11; var7++) {
                     int var8 = var1 + var5 + var7;
                     int var9 = var2 + var5 + var6;
                     if (var8 >= 0 && var9 >= 0 && var8 < this.tw && var9 < this.th) {
                        if (this.tool == GunSkinEditorApp.Tool.BRUSH) {
                           this.setPx(var8, var9, abgr(this.color));
                        } else {
                           int var10 = var9 * this.tw + var8;
                           this.writePx(var10, var8, var9, this.px[var10], this.base[var10]);
                        }
                     }
                  }
               }
               break;
            case FILL:
               if (var3) {
                  this.flood(var1, var2);
               }
            case VIEW:
            default:
               break;
            case PIPETTE:
               if (var3) {
                  int var4 = this.px[var2 * this.tw + var1];
                  this.color = 0xFF000000 | (var4 & 0xFF) << 16 | var4 & 0xFF00 | var4 >> 16 & 0xFF;
                  this.hex.set(hexOf(this.color));
                  this.tool = GunSkinEditorApp.Tool.BRUSH;
               }
         }
      }
   }

   private void flood(int var1, int var2) {
      int var3 = this.px[var2 * this.tw + var1];
      int var4 = TOLERANCES[this.tolerance];
      int var5 = abgr(this.color) & 16777215;
      boolean[] var6 = new boolean[this.tw * this.th];
      ArrayDeque var7 = new ArrayDeque();
      var7.add(var2 * this.tw + var1);
      var6[var2 * this.tw + var1] = true;
      int var8 = 0;

      while (!var7.isEmpty() && var8 < 1100000) {
         int var9 = (Integer)var7.poll();
         int var10 = var9 % this.tw;
         int var11 = var9 / this.tw;
         this.setPx(var10, var11, var5);
         var8++;
         int[] var12 = new int[]{var10 + 1, var10 - 1, var10, var10};
         int[] var13 = new int[]{var11, var11, var11 + 1, var11 - 1};

         for (int var14 = 0; var14 < 4; var14++) {
            if (var12[var14] >= 0 && var13[var14] >= 0 && var12[var14] < this.tw && var13[var14] < this.th) {
               int var15 = var13[var14] * this.tw + var12[var14];
               if (!var6[var15] && similar(this.px[var15], var3, var4)) {
                  var6[var15] = true;
                  var7.add(var15);
               }
            }
         }
      }
   }

   private static boolean similar(int var0, int var1, int var2) {
      if (var0 >>> 24 != var1 >>> 24) {
         return false;
      } else {
         int var3 = Math.abs((var0 & 0xFF) - (var1 & 0xFF))
            + Math.abs((var0 >> 8 & 0xFF) - (var1 >> 8 & 0xFF))
            + Math.abs((var0 >> 16 & 0xFF) - (var1 >> 16 & 0xFF));
         return var3 <= var2;
      }
   }

   private String cleanName() {
      return this.nameField.text.replaceAll("[^\\p{L}\\p{N} \\-_«»\"'.]", "").trim();
   }

   private void askSave() {
      if (this.image != null) {
         try {
            this.png = this.image.asByteArray();
         } catch (Exception var2) {
            this.say("Не удалось собрать картинку: " + var2.getMessage(), false);
            return;
         }

         if (this.png.length > GunSkinClient.maxPng) {
            this.say(
               "Картинка слишком тяжёлая (" + this.png.length / 1000 + " КБ, можно " + GunSkinClient.maxPng / 1000 + " КБ). Закрасьте меньше деталей.", false
            );
         } else {
            this.confirming = true;
            this.phase = GunSkinEditorApp.Phase.CONFIRM;
         }
      }
   }

   private void doSave() {
      this.confirming = false;
      this.phase = GunSkinEditorApp.Phase.SENDING;
      this.phaseAt = System.currentTimeMillis();
      this.sentChunks = 0;
      this.seenAck = -1;
      GunSkinClient.ackNext = -1;
      GunSkinClient.lastAt = 0L;
      byte[] var1 = this.png;
      AppsClient.send("gskin", 3, var2 -> {
         var2.writeUtf(this.couponId, 24);
         var2.writeUtf(this.weapon.gunId(), 80);
         var2.writeVarInt(var1.length);
         var2.writeVarInt(this.tw);
         var2.writeVarInt(this.th);
      });
   }

   @Override
   protected void update(float var1) {
      if (this.phase == GunSkinEditorApp.Phase.SENDING) {
         long var2 = System.currentTimeMillis();
         if (GunSkinClient.lastAt >= this.phaseAt) {
            boolean var9 = GunSkinClient.lastOk;
            String var10 = GunSkinClient.lastText;
            if (var9) {
               this.closedOk = true;
               GunSkinClient.askState();
               this.closeApp();
            } else {
               this.phase = GunSkinEditorApp.Phase.EDIT;
               this.say(var10, false);
            }
         } else if (var2 - this.phaseAt > 25000L) {
            this.phase = GunSkinEditorApp.Phase.EDIT;
            this.say("Сервер не ответил. Купон не потрачен, попробуйте ещё раз.", false);
            AppsClient.send("gskin", 7);
         } else {
            int var4 = GunSkinClient.ackNext;
            if (var4 >= 0 && var4 != this.seenAck) {
               this.seenAck = var4;
               this.phaseAt = var2;
               int var5 = var4 * 24000;
               if (var5 >= this.png.length) {
                  AppsClient.send("gskin", 5, var1x -> var1x.writeUtf(this.cleanName(), 64));
               } else {
                  int var6 = Math.min(this.png.length, var5 + 24000);
                  byte[] var7 = Arrays.copyOfRange(this.png, var5, var6);
                  AppsClient.send("gskin", 4, var2x -> {
                     var2x.writeVarInt(var4);
                     var2x.writeByteArray(var7);
                  });
                  this.sentChunks = var4 + 1;
               }
            }
         }
      }
   }

   @Override
   protected boolean backInApp() {
      if (this.confirming) {
         this.confirming = false;
         this.phase = GunSkinEditorApp.Phase.EDIT;
         return true;
      } else {
         return this.phase == GunSkinEditorApp.Phase.SENDING;
      }
   }

   @Override
   protected void onClosed() {
      if (this.preview != null) {
         GunSkinPreview.close();
      }

      GunSkinClient.setEditTexture(null);
      if (this.dyn != null) {
         Minecraft.getInstance().getTextureManager().release(this.editId);
      } else if (this.image != null) {
         this.image.close();
      }

      this.dyn = null;
      this.image = null;
      if (!this.closedOk && this.phase == GunSkinEditorApp.Phase.SENDING) {
         AppsClient.send("gskin", 7);
      }
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 90 && (var3 & 2) != 0 && !this.hasFocus(this.hex) && !this.hasFocus(this.nameField)) {
         this.undoStep();
         return true;
      } else {
         return super.keyPressed(var1, var2, var3);
      }
   }

   @Override
   protected void draw() {
      this.setModal(this.confirming || this.phase == GunSkinEditorApp.Phase.SENDING);
      this.baseLayer();
      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      this.header("Скин: " + this.weapon.name(), "рисуется один раз, потом лежит в «Инвентаре» навсегда", 0.0F);
      float var1 = 78.0F;
      float var2 = this.H - 16.0F;
      float var3 = 14.0F;
      float var4 = Math.min(410.0F, Math.max(340.0F, this.W * 0.31F));
      float var5 = this.W - 18.0F - var4 - var3;
      if (this.image == null) {
         this.panel(18.0F, var1, this.W - 18.0F, var2, -15265008, -13423838);
         this.textMid(
            this.error.isEmpty() ? "Загрузка…" : this.error, this.W / 2.0F, this.H / 2.0F - 20.0F, 18.0F, this.error.isEmpty() ? -6056318 : -2070182, 1
         );
         this.btn(
            "Назад",
            this.W / 2.0F - 100.0F,
            this.H / 2.0F + 10.0F,
            this.W / 2.0F + 100.0F,
            this.H / 2.0F + 56.0F,
            -14936044,
            -1055018,
            17.0F,
            "back",
            () -> this.closeApp()
         );
         this.drawToast();
      } else {
         if (this.dirty && this.dyn != null) {
            this.dyn.upload();
            this.dirty = false;
            if (this.preview != null) {
               this.preview.markDirty();
            }
         }

         this.drawCanvas(18.0F, var1, var5, var2);
         this.drawTools(var5 + var3, var1, this.W - 18.0F, var2);
         if (this.confirming) {
            this.drawConfirm();
         } else if (this.phase == GunSkinEditorApp.Phase.SENDING) {
            this.drawSending();
         }

         this.drawToast();
      }
   }

   private void drawCanvas(float var1, float var2, float var3, float var4) {
      this.panel(var1, var2, var3, var4, -15265008, -13423838);
      float var5 = 38.0F;
      float var6 = var1 + 14.0F;
      this.pickBtn("На модели", var6, var2 + 12.0F, var6 + 140.0F, var2 + 12.0F + var5, this.view3d, 16.0F, "view3d", () -> this.setView(true));
      this.pickBtn("На развёртке", var6 + 150.0F, var2 + 12.0F, var6 + 310.0F, var2 + 12.0F + var5, !this.view3d, 16.0F, "view2d", () -> this.setView(false));
      this.textMid(this.tw + " на " + this.th + " точек", var3 - 16.0F, var2 + 12.0F + var5 / 2.0F, 14.0F, -6056318, 2);
      float var7 = var1 + 14.0F;
      float var8 = var2 + 12.0F + var5 + 12.0F;
      float var9 = var3 - 14.0F;
      float var10 = var4 - 40.0F;
      this.textMid(this.hoverInfo, var1 + 16.0F, var4 - 20.0F, 14.0F, -6056318, 0);
      this.hoverInfo = "";
      String var11 = this.view3d ? "Ctrl и левая кнопка вращают, Shift двигает, колесо приближает" : "правая кнопка двигает, колесо приближает";
      this.textMid(this.fit(var11, 14.0F, var3 - var1 - 200.0F), var3 - 16.0F, var4 - 20.0F, 14.0F, -8227222, 2);
      this.fill(var7 - 4.0F, var8 - 4.0F, var9 + 4.0F, var10 + 4.0F, -15725301);
      this.outline(var7 - 4.0F, var8 - 4.0F, var9 + 4.0F, var10 + 4.0F, 1.0F, -10793409);
      if (this.view3d && this.preview != null) {
         this.draw3d(var7, var8, var9, var10);
      } else {
         this.draw2d(var7, var8, var9, var10);
      }
   }

   private void setView(boolean var1) {
      if (!var1 || this.preview != null) {
         if (this.strokeDown) {
            this.endStroke();
         }

         this.view3d = var1;
         if (this.preview != null) {
            this.preview.pickWanted = var1;
         }
      }
   }

   private static boolean ctrlHeld() {
      return Screen.hasControlDown();
   }

   private static boolean shiftHeld() {
      return Screen.hasShiftDown();
   }

   private void draw3d(float var1, float var2, float var3, float var4) {
      this.preview.pickWanted = true;
      this.preview.touch();
      float var5 = var3 - var1;
      float var6 = var4 - var2;
      float var7 = (float)this.preview.w / this.preview.h;
      float var8 = Math.min(var5, var6 * var7);
      float var9 = var8 / var7;
      float var10 = var1 + (var5 - var8) / 2.0F;
      float var11 = var2 + (var6 - var9) / 2.0F;
      float var12 = var10 + var8;
      float var13 = var11 + var9;
      int var14 = this.preview.viewTexture();
      if (var14 == 0) {
         this.textMid("Готовим модель…", (var1 + var3) / 2.0F, (var2 + var4) / 2.0F, 18.0F, -6056318, 1);
      } else {
         this.texId(var14, var10, var11, var12, var13, -1);
         if (this.preview.pickBroken) {
            this.fill(var10 + 10.0F, var11 + 10.0F, var10 + 10.0F + Math.min(var8 - 20.0F, 560.0F), var11 + 54.0F, -14019310);
            this.outline(var10 + 10.0F, var11 + 10.0F, var10 + 10.0F + Math.min(var8 - 20.0F, 560.0F), var11 + 54.0F, 1.0F, -2070182);
            this.textMid(
               this.fit("На этой модели рисовать нельзя, рисуйте на развёртке", 15.0F, Math.min(var8 - 20.0F, 560.0F) - 24.0F),
               var10 + 22.0F,
               var11 + 32.0F,
               15.0F,
               -1055018,
               0
            );
         }

         this.click(var10, var11, var12, var13, () -> {});
         this.mark("canvas3d", var10, var11, var12, var13);
         this.wheel(var10, var11, var12, var13, var1x -> this.preview.zoomBy(var1x > 0 ? 1.12F : 0.89285713F));
         float var15 = var12 - 10.0F;
         this.btn(
            "Сбросить вид", var15 - 150.0F, var13 - 46.0F, var15, var13 - 10.0F, mix(-14936044, -16777216, 0.2F), -1055018, 15.0F, "refit", this.preview::refit
         );
         this.btn(
            this.preview.roll180 ? "Перевёрнуто" : "Перевернуть",
            var15 - 150.0F - 10.0F - 150.0F,
            var13 - 46.0F,
            var15 - 160.0F,
            var13 - 10.0F,
            mix(-14936044, -16777216, 0.2F),
            -1055018,
            15.0F,
            "roll",
            () -> {
               this.preview.roll180 = !this.preview.roll180;
               this.preview.invalidatePick();
            }
         );
         this.btn(
            "+",
            var10 + 10.0F,
            var13 - 46.0F,
            var10 + 46.0F,
            var13 - 10.0F,
            mix(-14936044, -16777216, 0.2F),
            -1055018,
            18.0F,
            "zoom-in",
            () -> this.preview.zoomBy(1.25F)
         );
         this.btn(
            "−",
            var10 + 54.0F,
            var13 - 46.0F,
            var10 + 90.0F,
            var13 - 10.0F,
            mix(-14936044, -16777216, 0.2F),
            -1055018,
            18.0F,
            "zoom-out",
            () -> this.preview.zoomBy(0.8F)
         );
         boolean var16 = this.mx >= var10 && this.mx < var12 && this.my >= var11 && this.my < var13;
         int var17 = var16 ? (int)((this.mx - var10) / var8 * this.preview.w) : -1;
         int var18 = var16 ? (int)((this.my - var11) / var9 * this.preview.h) : -1;
         int var19 = var16 ? this.preview.texelAt(var17, var18) : -1;
         if (var19 >= 0) {
            this.hoverInfo = "ПИКСЕЛЬ " + (var19 & 65535) + " : " + (var19 >>> 16);
         }

         boolean var20 = !this.confirming && this.phase == GunSkinEditorApp.Phase.EDIT && this.isPressed(var10, var11, var12, var13);
         int var21 = this.heldButton();
         float var22 = this.mx - this.lastMx;
         float var23 = this.my - this.lastMy;
         this.lastMx = this.mx;
         this.lastMy = this.my;
         boolean var24 = var21 == 1 || var21 == 0 && (this.tool == GunSkinEditorApp.Tool.VIEW || ctrlHeld());
         if (var20 && var24) {
            if (this.strokeDown) {
               this.endStroke();
            }

            if (shiftHeld()) {
               this.preview.pan(var22 / var8 * this.preview.w, var23 / var9 * this.preview.h);
            } else if (var22 != 0.0F || var23 != 0.0F) {
               this.preview.rotate(var22, var23);
            }
         } else if (var20 && var21 == 2) {
            this.preview.pan(var22 / var8 * this.preview.w, var23 / var9 * this.preview.h);
         } else if (this.tool != GunSkinEditorApp.Tool.VIEW) {
            if (var20 && var21 == 0 && var16) {
               if (!this.strokeDown) {
                  if (!this.preview.pickFresh) {
                     return;
                  }

                  this.beginStroke();
                  this.lastFx = var17;
                  this.lastFy = var18;
                  this.useAt(this.preview.texelAt(var17, var18), true);
               } else if (var17 != this.lastFx || var18 != this.lastFy) {
                  this.line3d(this.lastFx, this.lastFy, var17, var18);
                  this.lastFx = var17;
                  this.lastFy = var18;
               }
            } else if (this.strokeDown && !var20) {
               this.endStroke();
            }
         }
      }
   }

   private void line3d(int var1, int var2, int var3, int var4) {
      int var5 = Math.max(Math.abs(var3 - var1), Math.abs(var4 - var2));

      for (int var6 = 1; var6 <= var5; var6++) {
         int var7 = var1 + (var3 - var1) * var6 / var5;
         int var8 = var2 + (var4 - var2) * var6 / var5;
         this.useAt(this.preview.texelAt(var7, var8), false);
      }
   }

   private void useAt(int var1, boolean var2) {
      if (var1 >= 0) {
         int var3 = var1 & 65535;
         int var4 = var1 >>> 16;
         if (var3 != this.lastTx || var4 != this.lastTy || var2) {
            this.lastTx = var3;
            this.lastTy = var4;
            this.use(var3, var4, var2);
         }
      }
   }

   private void draw2d(float var1, float var2, float var3, float var4) {
      float var5 = var3 - var1;
      float var6 = var4 - var2;
      float var7 = Math.min(var5 / this.tw, var6 / this.th);
      float var8 = var7 * this.zoom2d;
      float var9 = var1 + (var5 - this.tw * var8) / 2.0F + this.panX;
      float var10 = var2 + (var6 - this.th * var8) / 2.0F + this.panY;
      this.click(var1, var2, var3, var4, () -> {});
      this.mark("canvas2d", var1, var2, var3, var4);
      this.wheel(var1, var2, var3, var4, var5x -> {
         float var6x = this.zoom2d;
         float var7x = Math.max(1.0F, Math.min(32.0F, this.zoom2d * (var5x > 0 ? 1.25F : 0.8F)));
         float var8x = var7x / var6x;
         float var9x = this.mx - (var1 + var5 / 2.0F);
         float var10x = this.my - (var2 + var6 / 2.0F);
         this.panX = (this.panX - var9x) * var8x + var9x;
         this.panY = (this.panY - var10x) * var8x + var10x;
         this.zoom2d = var7x;
         if (var7x <= 1.001F) {
            this.panX = this.panY = 0.0F;
         }
      });
      this.clip(var1, var2, var3, var4);
      this.fill(var1, var2, var3, var4, -15396337);
      this.tex(this.editId, var9, var10, var9 + this.tw * var8, var10 + this.th * var8, -1);
      if (var8 >= 7.0F) {
         int var11 = Math.max(0, (int)((var1 - var9) / var8));
         int var12 = Math.min(this.tw, (int)((var3 - var9) / var8) + 1);
         int var13 = Math.max(0, (int)((var2 - var10) / var8));
         int var14 = Math.min(this.th, (int)((var4 - var10) / var8) + 1);

         for (int var15 = var11; var15 <= var12; var15++) {
            this.fill(var9 + var15 * var8, Math.max(var2, var10), var9 + var15 * var8 + 1.0F, Math.min(var4, var10 + this.th * var8), 637534208);
         }

         for (int var24 = var13; var24 <= var14; var24++) {
            this.fill(Math.max(var1, var9), var10 + var24 * var8, Math.min(var3, var9 + this.tw * var8), var10 + var24 * var8 + 1.0F, 637534208);
         }
      }

      boolean var20 = this.mx >= var1 && this.mx < var3 && this.my >= var2 && this.my < var4;
      int var21 = var20 ? (int)Math.floor((this.mx - var9) / var8) : -1;
      int var22 = var20 ? (int)Math.floor((this.my - var10) / var8) : -1;
      boolean var23 = var21 >= 0 && var22 >= 0 && var21 < this.tw && var22 < this.th;
      if (var23 && !this.confirming) {
         int var25 = this.tool != GunSkinEditorApp.Tool.BRUSH && this.tool != GunSkinEditorApp.Tool.ERASER ? 1 : BRUSH_SIZES[this.brush];
         int var16 = -(var25 - 1) / 2;
         this.outline(
            var9 + (var21 + var16) * var8,
            var10 + (var22 + var16) * var8,
            var9 + (var21 + var16 + var25) * var8,
            var10 + (var22 + var16 + var25) * var8,
            2.0F,
            -1
         );
         this.hoverInfo = "ПИКСЕЛЬ " + var21 + " : " + var22;
      }

      this.unclip();
      boolean var26 = !this.confirming && this.phase == GunSkinEditorApp.Phase.EDIT && this.isPressed(var1, var2, var3, var4);
      int var27 = this.heldButton();
      float var17 = this.mx - this.lastMx;
      float var18 = this.my - this.lastMy;
      this.lastMx = this.mx;
      this.lastMy = this.my;
      if (!var26 || var27 != 1 && (var27 != 0 || this.tool != GunSkinEditorApp.Tool.VIEW)) {
         if (var26 && var27 == 0 && var23 && this.tool != GunSkinEditorApp.Tool.VIEW) {
            boolean var19 = !this.strokeDown;
            if (var19) {
               this.beginStroke();
            }

            if (var19 || var21 != this.lastTx || var22 != this.lastTy) {
               if (!var19 && this.lastTx >= 0) {
                  this.line2d(this.lastTx, this.lastTy, var21, var22);
               }

               this.lastTx = var21;
               this.lastTy = var22;
               this.use(var21, var22, var19);
            }
         } else if (this.strokeDown && !var26) {
            this.endStroke();
         }
      } else {
         this.panX += var17;
         this.panY += var18;
      }
   }

   private void line2d(int var1, int var2, int var3, int var4) {
      int var5 = Math.max(Math.abs(var3 - var1), Math.abs(var4 - var2));

      for (int var6 = 1; var6 < var5; var6++) {
         this.use(var1 + (var3 - var1) * var6 / var5, var2 + (var4 - var2) * var6 / var5, false);
      }
   }

   private void drawTools(float var1, float var2, float var3, float var4) {
      this.panel(var1, var2, var3, var4, -15265008, -13423838);
      float var5 = var1 + 16.0F;
      float var6 = var3 - 16.0F;
      float var7 = var2 + 14.0F;
      this.textMid("Инструмент", var5, var7 + 8.0F, 15.0F, -6056318, 0);
      var7 += 22.0F;
      float var8 = (var6 - var5 - 18.0F) / 4.0F;
      int var9 = GunSkinEditorApp.Tool.values().length;
      float var10 = (var6 - var5 - (var9 - 1) * 4) / var9;

      for (int var11 = 0; var11 < var9; var11++) {
         GunSkinEditorApp.Tool var12 = GunSkinEditorApp.Tool.values()[var11];
         float var13 = var5 + var11 * (var10 + 4.0F);
         boolean var14 = this.tool == var12;
         boolean var15 = this.click(var13, var7, var13 + var10, var7 + 54.0F, () -> this.tool = var12);
         this.toolPlate(var13, var7, var13 + var10, var7 + 54.0F, var14, var15);
         this.icon(var12.icon, var13 + var10 / 2.0F, var7 + 18.0F, 20.0F, var14 ? -2307672 : -6056318);
         this.textMid(this.fit(var12.label, 13.0F, var10 - 4.0F), var13 + var10 / 2.0F, var7 + 41.0F, 13.0F, var14 ? -1055018 : -6056318, 1);
         this.mark("tool:" + var12.name(), var13, var7, var13 + var10, var7 + 54.0F);
      }

      var7 += 66.0F;
      this.textMid("Размер кисти", var5, var7 + 8.0F, 15.0F, -6056318, 0);
      var7 += 22.0F;

      for (int var26 = 0; var26 < BRUSH_SIZES.length; var26++) {
         int brushIdx = var26;
         float var28 = var5 + var26 * (var8 + 6.0F);
         this.pickBtn(
            String.valueOf(BRUSH_SIZES[var26]), var28, var7, var28 + var8, var7 + 34.0F, this.brush == var26, 16.0F, "brush" + var26, () -> this.brush = brushIdx
         );
      }

      var7 += 42.0F;
      this.btn(
         "ЗАЛИВКА: " + TOLERANCE_NAMES[this.tolerance],
         var5,
         var7,
         var6,
         var7 + 32.0F,
         -14936044,
         -1055018,
         15.0F,
         "tol",
         () -> this.tolerance = (this.tolerance + 1) % TOLERANCES.length
      );
      var7 += 44.0F;
      this.textMid("Цвет", var5, var7 + 8.0F, 15.0F, -6056318, 0);
      this.fill(var6 - 70.0F, var7 - 2.0F, var6, var7 + 20.0F, this.color);
      this.outline(var6 - 70.0F, var7 - 2.0F, var6, var7 + 20.0F, 1.0F, -4217476);
      var7 += 22.0F;
      this.field(this.hex, var5, var7, var5 + 130.0F, var7 + 36.0F, 15.0F, -1055018, -6056318, mix(-14936044, -16777216, 0.3F), -13423838, -2511252);
      this.mark("hex", var5, var7, var5 + 130.0F, var7 + 36.0F);
      if (this.hasFocus(this.hex)) {
         this.applyHex();
      }

      var7 += 46.0F;
      byte var27 = 12;
      float var29 = (var6 - var5 - (var27 - 1) * 4) / var27;

      for (int var30 = 0; var30 < PALETTE.length; var30++) {
         float var32 = var5 + var30 % var27 * (var29 + 4.0F);
         float var34 = var7 + var30 / var27 * (var29 + 4.0F);
         int var16 = PALETTE[var30];
         boolean var17 = this.click(var32, var34, var32 + var29, var34 + var29, () -> {
            this.color = var16;
            this.hex.set(hexOf(this.color));
            if (this.tool == GunSkinEditorApp.Tool.ERASER || this.tool == GunSkinEditorApp.Tool.PIPETTE) {
               this.tool = GunSkinEditorApp.Tool.BRUSH;
            }
         });
         this.fill(var32, var34, var32 + var29, var34 + var29, var16);
         if (this.color == var16) {
            this.outline(var32 - 2.0F, var34 - 2.0F, var32 + var29 + 2.0F, var34 + var29 + 2.0F, 2.0F, -998837);
         } else {
            this.outline(var32, var34, var32 + var29, var34 + var29, var17 ? 2.0F : 1.0F, var17 ? -1 : -12042702);
         }

         this.mark("pal:" + var30, var32, var34, var32 + var29, var34 + var29);
      }

      var7 += 3.0F * (var29 + 4.0F) + 10.0F;
      float var31 = (var6 - var5 - 8.0F) / 2.0F;
      this.btn("Шаг назад", var5, var7, var5 + var31, var7 + 36.0F, -14936044, -1055018, 15.0F, "undo", this::undoStep);
      this.btn("Вернуть всё", var5 + var31 + 8.0F, var7, var6, var7 + 36.0F, -14936044, -1055018, 15.0F, "reset", this::resetAll);
      float var33 = var4 - 14.0F;
      float var35 = var33 - 46.0F;
      this.btn("Назад", var5, var35, var5 + var31, var33, -14936044, -1055018, 17.0F, "back", () -> this.closeApp());
      this.btn("Готово", var5 + var31 + 8.0F, var35, var6, var33, -2307672, -15068147, 17.0F, "save", this::askSave);
   }

   private void applyHex() {
      String var1 = this.hex.text.trim();
      if (var1.startsWith("#")) {
         var1 = var1.substring(1);
      }

      if (var1.length() == 6) {
         try {
            this.color = 0xFF000000 | Integer.parseInt(var1, 16);
         } catch (NumberFormatException var3) {
         }
      }
   }

   private void drawConfirm() {
      this.popupLayer();
      this.absorb(0.0F, 0.0F, this.W, this.H, () -> {});
      this.fill(0.0F, 0.0F, this.W, this.H, -938800889);
      float var1 = 620.0F;
      float var2 = 330.0F;
      float var3 = (this.W - var1) / 2.0F;
      float var4 = (this.H - var2) / 2.0F;
      this.panel(var3, var4, var3 + var1, var4 + var2, -15265008, -10793409);
      this.textMid("Сохранить скин навсегда?", var3 + 36.0F, var4 + 42.0F, 24.0F, -1055018, 0);
      this.textMid(this.fit(this.weapon.name(), 18.0F, var1 - 72.0F), var3 + 36.0F, var4 + 76.0F, 18.0F, -2307672, 0);
      this.paragraph(
         "Скин делается один раз. После сохранения его нельзя ни изменить, ни нарисовать заново: купон тратится, скин остаётся в «Инвентаре».",
         var3 + 36.0F,
         var4 + 112.0F,
         16.0F,
         var1 - 72.0F,
         -6056318,
         3
      );
      this.textMid("Название скина", var3 + 36.0F, var4 + 192.0F, 15.0F, -6056318, 0);
      this.field(
         this.nameField,
         var3 + 36.0F,
         var4 + 208.0F,
         var3 + var1 - 36.0F,
         var4 + 250.0F,
         16.0F,
         -1055018,
         -6056318,
         mix(-14936044, -16777216, 0.3F),
         -13423838,
         -2307672
      );
      this.mark("name", var3 + 36.0F, var4 + 208.0F, var3 + var1 - 36.0F, var4 + 250.0F);
      float var5 = (var1 - 72.0F - 12.0F) / 2.0F;
      this.btn("Ещё поправлю", var3 + 36.0F, var4 + var2 - 64.0F, var3 + 36.0F + var5, var4 + var2 - 18.0F, -14936044, -1055018, 17.0F, "confirm-back", () -> {
         this.confirming = false;
         this.phase = GunSkinEditorApp.Phase.EDIT;
      });
      this.btn(
         "Сохранить",
         var3 + 36.0F + var5 + 12.0F,
         var4 + var2 - 64.0F,
         var3 + var1 - 36.0F,
         var4 + var2 - 18.0F,
         -2307672,
         -15068147,
         17.0F,
         "confirm-save",
         this::doSave
      );
   }

   private void drawSending() {
      this.popupLayer();
      this.absorb(0.0F, 0.0F, this.W, this.H, () -> {});
      this.fill(0.0F, 0.0F, this.W, this.H, -938800889);
      float var1 = 460.0F;
      float var2 = 150.0F;
      float var3 = (this.W - var1) / 2.0F;
      float var4 = (this.H - var2) / 2.0F;
      this.panel(var3, var4, var3 + var1, var4 + var2, -15265008, -10793409);
      this.textMid("Отправляем скин на сервер…", this.W / 2.0F, var4 + 46.0F, 20.0F, -1055018, 1);
      int var5 = Math.max(1, (this.png.length + 24000 - 1) / 24000);
      float var6 = Math.min(1.0F, (float)this.sentChunks / var5);
      this.progress(var3 + 36.0F, var4 + 88.0F, var3 + var1 - 36.0F, var4 + 94.0F, var6, -2307672);
      this.textMid(this.png.length / 1000 + " КБ", this.W / 2.0F, var4 + 120.0F, 15.0F, -6056318, 1);
   }

   public void paintForTests(int var1, int var2) {
      this.beginStroke();
      this.use(var1, var2, true);
      this.endStroke();
   }

   public void setColorForTests(int var1) {
      this.color = 0xFF000000 | var1;
   }

   public byte[] pngForTests() throws Exception {
      return this.image.asByteArray();
   }

   private static enum Phase {
      EDIT,
      CONFIRM,
      SENDING;
   }

   public static enum Tool {
      BRUSH("КИСТЬ", "brush"),
      ERASER("ЛАСТИК", "cross"),
      FILL("ЗАЛИВКА", "drop"),
      PIPETTE("ПИПЕТКА", "crosshair"),
      VIEW("ОБЗОР", "orbit");

      final String label;
      final String icon;

      private Tool(String var3, String var4) {
         this.label = var3;
         this.icon = var4;
      }
   }
}
