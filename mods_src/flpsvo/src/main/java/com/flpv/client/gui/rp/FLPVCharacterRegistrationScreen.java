package com.flpv.client.gui.rp;

import com.flpv.client.FLPVClientData;
import com.flpv.client.dialogue.FLPVNpcDialogueClient;
import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.FLPVSignatureRenderer;
import com.flpv.client.ui.FLPVStampRenderer;
import com.flpv.client.ui.UiFont;
import com.flpv.data.FLPVSignatureData;
import com.flpv.data.FLPVTeam;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVRegisterRPC2SPacket;
import com.fpsvo.client.intro.IntroUi;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public class FLPVCharacterRegistrationScreen extends Screen {
   private static final int DW = 640;
   private static final int DH = 360;
   private static final int AGE_MIN = 18;
   private static final int AGE_MAX = 63;
   private static final int NAME = 0;
   private static final int SURNAME = 1;
   private static final int AGE = 2;
   private static final int GENDER = 3;
   private static final int SIGN = 4;
   private static final int STEPS = 5;
   private static final String[] SHORT = new String[]{"Имя", "Фамилия", "Возраст", "Пол", "Подпись"};
   private static final int C_BG = -15856630;
   private static final int C_PANEL = -15396336;
   private static final int C_ON = -12963806;
   private static final int C_LINE = -12963544;
   private static final int C_SAND = -2307672;
   private static final int C_SAND_HI = -990520;
   private static final int C_INK = -15068147;
   private static final int C_TEXT = -923173;
   private static final int C_TEXT2 = -5003631;
   private static final int C_TEXT3 = -8161174;
   private static final int C_OK = -7552913;
   private static final int C_BAD = -2070182;
   private static final int C_WHITE = -1;
   private static final float X = 276.0F;
   private static final float W = 296.0F;
   private static final float DOT_Y = 46.0F;
   private static final float NO_Y = 54.0F;
   private static final float TITLE_Y = 72.0F;
   private static final float TITLE_H = 28.0F;
   private static final float SUB_Y = 101.0F;
   private static final float FIELD_Y = 134.0F;
   private static final float FIELD_H = 42.0F;
   private static final float AGE_Y = 124.0F;
   private static final float AGE_BOX = 38.0F;
   private static final float AGE_W = 104.0F;
   private static final float SLIDE_Y = 188.0F;
   private static final float GEN_Y = 128.0F;
   private static final float GEN_W = 143.0F;
   private static final float GEN_H = 74.0F;
   private static final float SIGN_Y = 120.0F;
   private static final float SIGN_H = 100.0F;
   private static final float ERR_Y = 226.0F;
   private static final float BTN_Y = 244.0F;
   private static final float BTN_H = 28.0F;
   private static final float BACK_W = 76.0F;
   private static final float GAP = 6.0F;
   private static final float ANS_Y = 284.0F;
   private String firstName = "";
   private String lastName = "";
   private String ageText = "21";
   private String gender = "";
   private int step = 0;
   private boolean ageFresh = true;
   private boolean sliding = false;
   private long nextAt = 0L;
   private final List<int[]> strokes = new ArrayList<>();
   private List<Integer> currentStroke = null;
   private final String dateText = new SimpleDateFormat("dd.MM.yyyy").format(new Date());
   private FLPVCharacterRegistrationScreen.Phase phase = FLPVCharacterRegistrationScreen.Phase.EDITING;
   private long openedAt = 0L;
   private long phaseStart = 0L;
   private long stepAt = 0L;
   private int stepDir = 1;
   private boolean impactPlayed = false;
   private boolean submitted = false;
   private boolean finishedHandled = false;
   private long typedAt = 0L;
   private String error = "";
   private long errorAt = 0L;
   private float knob = -1.0F;
   private long lastFrame = 0L;
   private final Object[] keys = new Object[16];
   private final Quaternionf poseQ = new Quaternionf();
   private final Quaternionf camQ = new Quaternionf();
   private static final float ANS_W = 74.0F;
   private static final String NOTE_SHORT = "Минимум 2 буквы";
   private static final String NOTE_HYPHEN = "Дефис не в конце";
   private static final String NOTE_LETTERS = "Только буквы и дефис";
   private static final String NOTE_HYPHEN_PLACE = "Дефис только между частями";
   private static final String NOTE_LONG = "Не больше 16 букв";
   private static final String[] I_MALE = new String[]{".....###", "......##", ".###.#.#", "#...#...", "#...#...", "#...#...", ".###...."};
   private static final String[] I_FEMALE = new String[]{".###.", "#...#", "#...#", "#...#", ".###.", "..#..", ".###.", "..#.."};
   private static final String[] I_CHECK = FLPVMilUi.ICON_CHECK;

   public FLPVCharacterRegistrationScreen() {
      super(Component.literal("Анкета бойца"));

      for (int var1 = 0; var1 < this.keys.length; var1++) {
         this.keys[var1] = new Object();
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void init() {
      super.init();
      if (this.openedAt == 0L) {
         this.openedAt = System.nanoTime();
         this.stepAt = System.currentTimeMillis();
      }
   }

   private static String normalizeName(String var0) {
      StringBuilder var1 = new StringBuilder(var0.length());
      boolean var2 = true;

      for (int var3 = 0; var3 < var0.length(); var3++) {
         char var4 = var0.charAt(var3);
         if (var4 == '-') {
            var1.append('-');
            var2 = true;
         } else {
            var1.append(var2 ? Character.toUpperCase(var4) : Character.toLowerCase(var4));
            var2 = false;
         }
      }

      return var1.toString();
   }

   private static boolean nameOk(String var0) {
      int var1 = var0.length();
      if (var1 >= 2 && var1 <= 16) {
         if (var0.charAt(0) != '-' && var0.charAt(var1 - 1) != '-' && !var0.contains("--")) {
            for (int var2 = 0; var2 < var1; var2++) {
               char var3 = var0.charAt(var2);
               if (var3 != '-' && !Character.isLetter(var3)) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private int ageValue() {
      if (this.ageText.isEmpty()) {
         return 0;
      } else {
         try {
            return Integer.parseInt(this.ageText);
         } catch (NumberFormatException var2) {
            return 0;
         }
      }
   }

   private boolean ageOk() {
      int var1 = this.ageValue();
      return var1 >= 18 && var1 <= 63;
   }

   private boolean namesOk() {
      return nameOk(this.lastName) && nameOk(this.firstName);
   }

   private boolean signatureOk() {
      return this.currentStroke == null && FLPVSignatureData.isValid(FLPVSignatureRenderer.encode(this.strokes));
   }

   private boolean canSign() {
      return this.namesOk() && this.ageOk() && !this.gender.isEmpty() && this.signatureOk();
   }

   private boolean ok(int var1) {
      return switch (var1) {
         case 0 -> nameOk(this.firstName);
         case 1 -> nameOk(this.lastName);
         case 2 -> this.ageOk();
         case 3 -> !this.gender.isEmpty();
         default -> this.signatureOk();
      };
   }

   private String why(int var1) {
      if (var1 != 0 && var1 != 1) {
         if (var1 == 2) {
            return "Возраст от 18 до 63";
         } else if (var1 == 3) {
            return "Выберите один из двух вариантов";
         } else {
            return this.strokes.isEmpty() ? "Поставьте подпись в рамке" : "Подпись слишком короткая, проведите ещё";
         }
      } else {
         String var2 = var1 == 0 ? this.firstName : this.lastName;
         if (var2.isEmpty()) {
            return var1 == 0 ? "Введите имя" : "Введите фамилию";
         } else {
            return var2.length() < 2 ? "Минимум 2 буквы" : "Дефис не в конце";
         }
      }
   }

   private void setAge(int var1) {
      this.ageText = String.valueOf(Mth.clamp(var1, 18, 63));
      this.ageFresh = true;
      this.typedAt = System.currentTimeMillis();
   }

   private void complain(String var1) {
      this.error = var1;
      this.errorAt = System.currentTimeMillis();
   }

   private void go(int var1) {
      if (var1 != this.step && var1 >= 0 && var1 < 5) {
         this.endStroke();
         this.sliding = false;
         this.nextAt = 0L;
         this.error = "";
         this.stepDir = var1 > this.step ? 1 : -1;
         this.step = var1;
         this.stepAt = System.currentTimeMillis();
         this.ageFresh = true;
      }
   }

   private void next() {
      if (!this.ok(this.step)) {
         this.complain(this.why(this.step));
         FLPVMenusDesign.playClickSound();
      } else {
         if (this.step < 4) {
            FLPVMenusDesign.playClickSound();
            this.go(this.step + 1);
         } else if (this.canSign()) {
            this.sign();
         } else {
            for (int var1 = 0; var1 < 5; var1++) {
               if (!this.ok(var1)) {
                  this.go(var1);
                  this.complain(this.why(var1));
                  return;
               }
            }
         }
      }
   }

   private void back() {
      if (this.step != 0) {
         FLPVMenusDesign.playClickSound();
         this.go(this.step - 1);
      }
   }

   private static FLPVPixelCanvas canvas(GuiGraphics var0) {
      Window var1 = Minecraft.getInstance().getWindow();
      float var2 = Math.max(1.0F, Math.min(var1.getWidth() / 640.0F, var1.getHeight() / 360.0F));
      return FLPVPixelCanvas.anchored(
         var0, Math.round((var1.getWidth() - 640.0F * var2) / 2.0F), Math.round((var1.getHeight() - 360.0F * var2) / 2.0F), 640, 360, var2
      );
   }

   public static double[] guiPoint(double var0, double var2) {
      FLPVPixelCanvas var4 = canvas(null);
      double var5 = Minecraft.getInstance().getWindow().getGuiScale();
      return new double[]{(var4.originX + var0 * var4.k) / var5, (var4.originY + var2 * var4.k) / var5};
   }

   public int testStep() {
      return this.step;
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (this.phase != FLPVCharacterRegistrationScreen.Phase.EDITING) {
         return true;
      } else {
         switch (var1) {
            case 256:
               this.cancel();
               break;
            case 257:
            case 335:
               this.next();
               break;
            case 258:
               if ((var3 & 1) != 0) {
                  this.back();
               } else {
                  this.next();
               }
               break;
            case 259:
               this.typedAt = System.currentTimeMillis();
               if (this.step == 0 && !this.firstName.isEmpty()) {
                  this.firstName = this.firstName.substring(0, this.firstName.length() - 1);
               } else if (this.step == 1 && !this.lastName.isEmpty()) {
                  this.lastName = this.lastName.substring(0, this.lastName.length() - 1);
               } else if (this.step == 2 && !this.ageText.isEmpty()) {
                  this.ageText = this.ageText.substring(0, this.ageText.length() - 1);
                  this.ageFresh = false;
               }
               break;
            case 262:
            case 265:
               this.arrow(1);
               break;
            case 263:
            case 264:
               this.arrow(-1);
               break;
            default:
               return super.keyPressed(var1, var2, var3);
         }

         return true;
      }
   }

   private void arrow(int var1) {
      if (this.step == 2) {
         this.setAge((this.ageOk() ? this.ageValue() : 21) + var1);
      } else if (this.step == 3) {
         this.gender = var1 > 0 ? "ЖЕНСКИЙ" : "МУЖСКОЙ";
      }
   }

   public boolean charTyped(char var1, int var2) {
      if (this.phase != FLPVCharacterRegistrationScreen.Phase.EDITING) {
         return true;
      } else if (this.step != 0 && this.step != 1) {
         if (this.step == 2 && var1 >= '0' && var1 <= '9') {
            if (this.ageFresh) {
               this.ageText = "";
            }

            this.ageFresh = false;
            if (this.ageText.length() < 2) {
               this.ageText = this.ageText + var1;
            }

            this.typedAt = System.currentTimeMillis();
            this.error = "";
            return true;
         } else {
            return super.charTyped(var1, var2);
         }
      } else {
         String var3 = this.step == 0 ? this.firstName : this.lastName;
         boolean var4 = var1 == '-' && !var3.isEmpty() && !var3.endsWith("-");
         if ((Character.isLetter(var1) || var4) && var3.length() < 16) {
            if (this.step == 0) {
               this.firstName = this.firstName + var1;
            } else {
               this.lastName = this.lastName + var1;
            }

            this.typedAt = System.currentTimeMillis();
            this.error = "";
         } else if (!Character.isISOControl(var1)) {
            this.complain(var3.length() >= 16 ? "Не больше 16 букв" : (var1 == '-' ? "Дефис только между частями" : "Только буквы и дефис"));
         }

         return true;
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      if (this.phase == FLPVCharacterRegistrationScreen.Phase.EDITING && this.step == 2 && var5 != 0.0) {
         this.setAge((this.ageOk() ? this.ageValue() : 21) + (var5 > 0.0 ? 1 : -1));
         return true;
      } else {
         return super.mouseScrolled(var1, var3, var5);
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (this.phase == FLPVCharacterRegistrationScreen.Phase.EDITING && var5 == 0) {
         FLPVPixelCanvas var6 = canvas(null);
         float var7 = this.step == 0 ? 276.0F : 358.0F;
         if (var6.hit(var1, var3, var7, 244.0F, 572.0F - var7, 28.0F)) {
            this.next();
            return true;
         } else if (this.step > 0 && var6.hit(var1, var3, 276.0F, 244.0F, 76.0F, 28.0F)) {
            this.back();
            return true;
         } else {
            for (int var8 = 0; var8 < 4; var8++) {
               if (var8 != this.step && this.ok(var8) && var6.hit(var1, var3, ansX(var8), 282.0F, 70.0F, 24.0F)) {
                  FLPVMenusDesign.playClickSound();
                  this.go(var8);
                  return true;
               }
            }

            if (this.step == 2) {
               if (var6.hit(var1, var3, 276.0F, 124.0F, 38.0F, 38.0F)) {
                  FLPVMenusDesign.playClickSound();
                  this.setAge((this.ageOk() ? this.ageValue() : 21) - 1);
               } else if (var6.hit(var1, var3, 418.0F, 124.0F, 38.0F, 38.0F)) {
                  FLPVMenusDesign.playClickSound();
                  this.setAge((this.ageOk() ? this.ageValue() : 21) + 1);
               } else if (var6.hit(var1, var3, 268.0F, 180.0F, 312.0F, 20.0F)) {
                  this.sliding = true;
                  this.slide(var6, var1);
               }
            } else if (this.step == 3) {
               int var9 = var6.hit(var1, var3, 276.0F, 128.0F, 143.0F, 74.0F) ? 0 : (var6.hit(var1, var3, 429.0F, 128.0F, 143.0F, 74.0F) ? 1 : -1);
               if (var9 >= 0) {
                  this.gender = var9 == 0 ? "МУЖСКОЙ" : "ЖЕНСКИЙ";
                  this.error = "";
                  this.nextAt = System.currentTimeMillis() + 320L;
                  FLPVMenusDesign.playClickSound();
               }
            } else if (this.step == 4) {
               if (!this.strokes.isEmpty() && var6.hit(var1, var3, 522.0F, 99.0F, 50.0F, 14.0F)) {
                  this.strokes.clear();
                  this.error = "";
                  FLPVMenusDesign.playClickSound();
               } else if (var6.hit(var1, var3, 276.0F, 120.0F, 296.0F, 100.0F)) {
                  this.error = "";
                  this.beginStroke(var6, var1, var3);
               }
            }

            return true;
         }
      } else {
         return true;
      }
   }

   private void slide(FLPVPixelCanvas var1, double var2) {
      this.setAge(18 + Math.round((float)((var1.toDesignX(var2) - 276.0) / 296.0) * 45.0F));
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (this.phase == FLPVCharacterRegistrationScreen.Phase.EDITING && var5 == 0) {
         if (this.sliding) {
            this.slide(canvas(null), var1);
            return true;
         }

         if (this.currentStroke != null) {
            this.addPoint(canvas(null), var1, var3);
            return true;
         }
      }

      return super.mouseDragged(var1, var3, var5, var6, var8);
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      if (var5 == 0) {
         this.sliding = false;
         if (this.currentStroke != null) {
            this.addPoint(canvas(null), var1, var3);
            this.endStroke();
            return true;
         }
      }

      return super.mouseReleased(var1, var3, var5);
   }

   private void beginStroke(FLPVPixelCanvas var1, double var2, double var4) {
      if (this.strokes.size() >= 12) {
         this.complain("Слишком много линий, сотрите и начните заново");
      } else {
         this.currentStroke = new ArrayList<>();
         this.addPoint(var1, var2, var4);
      }
   }

   private void addPoint(FLPVPixelCanvas var1, double var2, double var4) {
      if (this.currentStroke != null) {
         float var6 = Math.min(1.15625F, 1.0416666F);
         float var7 = 276.0F + (296.0F - 256.0F * var6) / 2.0F;
         float var8 = 120.0F + (100.0F - 96.0F * var6) / 2.0F;
         int var9 = Mth.clamp(Math.round((float)((var1.toDesignX(var2) - var7) / var6)), 0, 255);
         int var10 = Mth.clamp(Math.round((float)((var1.toDesignY(var4) - var8) / var6)), 0, 95);
         int var11 = this.currentStroke.size() / 2;
         if (var11 > 0) {
            int var12 = this.currentStroke.get(var11 * 2 - 2);
            int var13 = this.currentStroke.get(var11 * 2 - 1);
            if (Math.abs(var9 - var12) + Math.abs(var10 - var13) < 3) {
               return;
            }
         }

         int var14 = FLPVSignatureRenderer.totalPoints(this.strokes) + var11;
         if (var11 < 96 && var14 < 360) {
            this.currentStroke.add(var9);
            this.currentStroke.add(var10);
         } else {
            this.complain("Подпись слишком длинная");
         }
      }
   }

   private void endStroke() {
      if (this.currentStroke != null && !this.currentStroke.isEmpty()) {
         int[] var1 = new int[this.currentStroke.size()];

         for (int var2 = 0; var2 < var1.length; var2++) {
            var1[var2] = this.currentStroke.get(var2);
         }

         this.strokes.add(var1);
      }

      this.currentStroke = null;
   }

   private void cancel() {
      this.submitted = false;
      this.phase = FLPVCharacterRegistrationScreen.Phase.CLOSING;
      this.phaseStart = System.nanoTime();
   }

   private void sign() {
      FLPVMenusDesign.playClickSound();
      this.phase = FLPVCharacterRegistrationScreen.Phase.STAMPING;
      this.phaseStart = System.nanoTime();
      this.impactPlayed = false;
   }

   private void finish() {
      if (!this.finishedHandled) {
         this.finishedHandled = true;
         this.submitted = true;
         FLPVNetwork.CHANNEL
            .sendToServer(
               new FLPVRegisterRPC2SPacket(
                  normalizeName(this.firstName), normalizeName(this.lastName), this.ageValue(), this.gender, FLPVSignatureRenderer.encode(this.strokes)
               )
            );
         FLPVNpcDialogueClient.onPassportSubmitted();
         this.phase = FLPVCharacterRegistrationScreen.Phase.CLOSING;
         this.phaseStart = System.nanoTime();
      }
   }

   public void onClose() {
      if (this.phase == FLPVCharacterRegistrationScreen.Phase.EDITING) {
         this.cancel();
      }
   }

   private void closeNow() {
      if (!this.finishedHandled) {
         this.finishedHandled = true;
         Minecraft var1 = Minecraft.getInstance();
         if (var1.screen == this) {
            var1.setScreen(null);
         }

         if (!this.submitted) {
            FLPVNpcDialogueClient.onPassportCancelled();
         }
      }
   }

   private static float ease(float var0) {
      float var1 = 1.0F - Mth.clamp(var0, 0.0F, 1.0F);
      return 1.0F - var1 * var1 * var1;
   }

   private static int teamInk() {
      FLPVTeam var0 = FLPVClientData.team();
      if (var0 == FLPVTeam.BLUE) {
         return 6984678;
      } else {
         return var0 == FLPVTeam.RED ? 14438726 : 9224303;
      }
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      long var5 = System.nanoTime();
      long var7 = System.currentTimeMillis();
      float var9 = this.lastFrame == 0L ? 0.0F : Math.min(0.1F, (float)(var7 - this.lastFrame) / 1000.0F);
      this.lastFrame = var7;
      if (this.nextAt != 0L && var7 >= this.nextAt && this.phase == FLPVCharacterRegistrationScreen.Phase.EDITING) {
         this.nextAt = 0L;
         if (this.step == 3) {
            this.go(4);
         }
      }

      float var10 = (float)(var5 - this.phaseStart) / 1.0E9F;
      float var11 = ease((float)(var5 - this.openedAt) / 1.0E9F / 0.25F);
      float var12 = 1.0F;
      if (this.phase == FLPVCharacterRegistrationScreen.Phase.CLOSING) {
         var12 = 1.0F - Mth.clamp(var10 / 0.14F, 0.0F, 1.0F);
         if (var12 <= 0.0F) {
            if (this.submitted) {
               this.finishedHandled = true;
               Minecraft var24 = Minecraft.getInstance();
               if (var24.screen == this) {
                  var24.setScreen(null);
               }
            } else {
               this.closeNow();
            }

            return;
         }
      }

      float var13 = var11 * var12;
      float var14 = 1.0F;
      float var15 = 0.0F;
      float var16 = 0.0F;
      float var17 = 0.0F;
      if (this.phase == FLPVCharacterRegistrationScreen.Phase.STAMPING || this.phase == FLPVCharacterRegistrationScreen.Phase.CLOSING && this.submitted) {
         float var18 = this.phase == FLPVCharacterRegistrationScreen.Phase.STAMPING ? var10 : 10.0F;
         float var19 = Mth.clamp((var18 - 0.15F) / 0.2F, 0.0F, 1.0F);
         var14 = 1.0F + 1.7F * (1.0F - var19 * var19);
         var15 = var19 * 0.95F;
         if (var19 >= 1.0F && !this.impactPlayed && this.phase == FLPVCharacterRegistrationScreen.Phase.STAMPING) {
            this.impactPlayed = true;
            Minecraft var20 = Minecraft.getInstance();
            if (var20.player != null) {
               var20.player.playSound(SoundEvents.ANVIL_PLACE, 0.35F, 1.9F);
               var20.player.playSound(SoundEvents.WOOD_PLACE, 0.7F, 0.6F);
            }
         }

         if (var18 > 0.35F && var18 < 0.55F) {
            float var27 = 1.0F - (var18 - 0.35F) / 0.2F;
            var16 = Mth.sin(var18 * 90.0F) * 2.0F * var27;
            var17 = Mth.cos(var18 * 70.0F) * 1.5F * var27;
         }

         if (this.phase == FLPVCharacterRegistrationScreen.Phase.STAMPING && var18 >= 1.3F) {
            this.finish();
         }
      }

      FLPVPixelCanvas var25 = canvas(var1);
      UiFont.enterCaps();

      try {
         var25.begin();
         var25.alpha = var13;
         var1.fill(0, 0, var25.fbW, var25.fbH, FLPVPixelCanvas.withAlpha(-15856630, 0.97F * var13));
         glow(var25, 148.0F, 190.0F, 210.0F, 190.0F, 4864806, 0.85F * var13);
         var25.end();
         var1.pose().pushPose();
         var1.pose().translate(0.0F, 0.0F, 150.0F);
         this.drawPlayer(var1, var25, var13, var2, var3);
         var1.pose().popPose();
         var25.begin();
         PoseStack var26 = var1.pose();
         var26.pushPose();
         var26.translate(var16 * var25.k, var17 * var25.k, 500.0F);
         this.drawQuestion(var25, var2, var3, var13, var9);
         if (var15 > 0.0F) {
            var25.alpha = 1.0F;
            FLPVStampRenderer.draw(var25, 510.0F, 170.0F, 40.0F, -13.0F, var14, var15 * var13, teamInk(), "ШТАБ", "ЗАЧИСЛЕН", this.dateText);
         }

         var26.popPose();
         var25.end();
      } finally {
         UiFont.exitCaps();
      }
   }

   private static void glow(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, int var5, float var6) {
      var0.graphics().flush();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      Matrix4f var7 = var0.pose().last().pose();
      BufferBuilder var8 = Tesselator.getInstance().getBuilder();
      var8.begin(Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
      int var9 = var5 >> 16 & 0xFF;
      int var10 = var5 >> 8 & 0xFF;
      int var11 = var5 & 0xFF;
      float var12 = var0.originX + var1 * var0.k;
      float var13 = var0.originY + var2 * var0.k;
      var8.vertex(var7, var12, var13, 0.0F).color(var9, var10, var11, Math.round(255.0F * var6)).endVertex();

      for (int var14 = 0; var14 <= 48; var14++) {
         double var15 = -var14 * Math.PI / 24.0;
         var8.vertex(var7, var12 + (float)Math.cos(var15) * var3 * var0.k, var13 + (float)Math.sin(var15) * var4 * var0.k, 0.0F)
            .color(var9, var10, var11, 0)
            .endVertex();
      }

      BufferUploader.drawWithShader(var8.end());
   }

   private void drawPlayer(GuiGraphics var1, FLPVPixelCanvas var2, float var3, int var4, int var5) {
      LocalPlayer var6 = Minecraft.getInstance().player;
      if (var6 != null && !(var3 < 0.4F)) {
         double var7 = Minecraft.getInstance().getWindow().getGuiScale();
         float var9 = (float)((var2.originX + 148.0F * var2.k) / var7);
         float var10 = (float)((var2.originY + 388.0F * var2.k) / var7);
         float var11 = (float)(168.0F * var2.k / var7);
         float var12 = var6.yBodyRot;
         float var13 = var6.yBodyRotO;
         float var14 = var6.getYRot();
         float var15 = var6.yRotO;
         float var16 = var6.getXRot();
         float var17 = var6.xRotO;
         float var18 = var6.yHeadRot;
         float var19 = var6.yHeadRotO;
         float var20 = 158.0F;
         float var21 = Mth.clamp((var4 - var9) / Math.max(1, this.width), -0.4F, 0.8F) * -30.0F;
         float var22 = Mth.clamp((var5 - this.height * 0.4F) / Math.max(1, this.height), -0.5F, 0.6F) * 16.0F;
         var6.yBodyRot = var6.yBodyRotO = var20;
         var6.setYRot(var20);
         var6.yRotO = var20;
         var6.setXRot(var22);
         var6.xRotO = var22;
         var6.yHeadRot = var6.yHeadRotO = var20 + var21;
         this.camQ.identity();
         this.poseQ.identity().rotateZ((float) Math.PI).mul(this.camQ);

         try {
            InventoryScreen.renderEntityInInventory(var1, Math.round(var9), Math.round(var10), Math.round(var11), this.poseQ, this.camQ, var6);
         } finally {
            var6.yBodyRot = var12;
            var6.yBodyRotO = var13;
            var6.setYRot(var14);
            var6.yRotO = var15;
            var6.setXRot(var16);
            var6.xRotO = var17;
            var6.yHeadRot = var18;
            var6.yHeadRotO = var19;
         }
      }
   }

   private static float ansX(int var0) {
      return 276.0F + var0 * 74.0F;
   }

   private String title() {
      String var1 = nameOk(this.firstName) ? ", " + normalizeName(this.firstName) : "";

      return switch (this.step) {
         case 0 -> "Как вас зовут?";
         case 1 -> "Ваша фамилия" + var1 + "?";
         case 2 -> "Сколько вам лет" + var1 + "?";
         case 3 -> "Ваш пол?";
         default -> "Распишитесь" + var1;
      };
   }

   private String sub() {
      return switch (this.step) {
         case 0, 1 -> "От 2 до 16 букв. Так вас будут видеть другие игроки.";
         case 2 -> "От 18 до 63. Крутите колесо мыши или введите число.";
         case 3 -> "Нажмите на один из вариантов.";
         default -> "Зажмите левую кнопку мыши и ведите.";
      };
   }

   private static float fit(FLPVPixelCanvas var0, String var1, float var2, float var3) {
      float var4 = var0.textWidth(var1, var2);
      return var4 <= var3 ? var2 : Math.max(var2 * 0.45F, var2 * var3 / var4);
   }

   private void drawQuestion(FLPVPixelCanvas var1, int var2, int var3, float var4, float var5) {
      boolean var6 = this.phase == FLPVCharacterRegistrationScreen.Phase.EDITING;
      long var7 = System.currentTimeMillis();
      float var9 = 56.0F;

      for (int var10 = 0; var10 < 5; var10++) {
         boolean var11 = var10 != this.step && this.ok(var10) && (var10 != 2 || this.step > 2 || this.ok(3));
         box(var1, 276.0F + var10 * (var9 + 4.0F), 46.0F, var9, 2.6F, 1.3F, 0, 0, var10 == this.step ? -2307672 : (!var11 && var6 ? -12963544 : -7552913));
      }

      var1.text("Вопрос " + (this.step + 1) + " из 5", 276.0F, 54.0F, 14.0F, 7.4F, -5003631);
      var1.text("Esc: прервать", 276.0F, 54.0F, 296.0F, 14.0F, FLPVPixelCanvas.Align.RIGHT, 6.4F, -8161174);
      float var24 = ease((float)(var7 - this.stepAt) / 220.0F);
      var1.alpha = var4 * var24;
      PoseStack var25 = var1.pose();
      var25.pushPose();
      var25.translate((1.0F - var24) * 14.0F * this.stepDir * var1.k, 0.0F, 0.0F);
      var1.text(this.title(), 276.0F, 72.0F, 28.0F, fit(var1, this.title(), 19.0F, 296.0F), -923173);
      var1.text(this.sub(), 276.0F, 101.0F, 12.0F, fit(var1, this.sub(), 7.6F, this.step == 4 ? 236.0F : 296.0F), -5003631);
      switch (this.step) {
         case 0:
            this.field(var1, this.firstName, "Имя", var6);
            break;
         case 1:
            this.field(var1, this.lastName, "Фамилия", var6);
            break;
         case 2:
            this.age(var1, var2, var3, var6, var5);
            break;
         case 3:
            this.gender(var1, var2, var3, var6);
            break;
         default:
            this.pad(var1, var2, var3, var6);
      }

      var25.popPose();
      var1.alpha = var4;
      float var12 = (float)(var7 - this.errorAt) / 1000.0F;
      if (!this.error.isEmpty() && var12 < 4.0F) {
         float var13 = var12 < 0.3F ? Mth.sin(var12 * 60.0F) * 2.0F * (1.0F - var12 / 0.3F) : 0.0F;
         var1.text(this.error, 276.0F + var13, 226.0F, 14.0F, 7.6F, withA(-2070182, 255.0F * Mth.clamp((4.0F - var12) * 2.0F, 0.0F, 1.0F)));
      }

      boolean var26 = this.ok(this.step);
      float var14 = 276.0F;
      if (this.step > 0) {
         float var15 = IntroUi.hover(this.keys[0], var6 && var1.hit(var2, var3, 276.0F, 244.0F, 76.0F, 28.0F));
         box(var1, 276.0F, 244.0F, 76.0F, 28.0F, 2.0F, thin(var1), IntroUi.mix(-12963544, -2307672, var15), IntroUi.mix(-15396336, -12963806, var15));
         var1.text("Назад", 276.0F, 244.0F, 76.0F, 28.0F, FLPVPixelCanvas.Align.CENTER, 9.0F, IntroUi.mix(-5003631, -1, var15));
         var14 = 358.0F;
      }

      float var27 = 572.0F - var14;
      float var16 = IntroUi.hover(this.keys[1], var26 || !var6);
      float var17 = IntroUi.hover(this.keys[2], var6 && var26 && var1.hit(var2, var3, var14, 244.0F, var27, 28.0F));
      box(var1, var14, 244.0F, var27, 28.0F, 2.0F, 0, 0, IntroUi.mix(-14015459, IntroUi.mix(-2307672, -990520, var17), var16));
      var1.text(
         this.step == 4 ? "Подписать и вступить" : "Дальше · Enter",
         var14,
         244.0F,
         var27,
         28.0F,
         FLPVPixelCanvas.Align.CENTER,
         9.4F,
         IntroUi.mix(-8161174, -15068147, var16)
      );

      for (int var18 = 0; var18 < 4; var18++) {
         if (var18 != this.step && this.ok(var18) && (var18 != 2 || this.step >= 2 || this.ok(3))) {
            float var19 = ansX(var18);
            float var20 = IntroUi.hover(this.keys[4 + var18], var6 && var1.hit(var2, var3, var19, 282.0F, 70.0F, 24.0F));
            int var21 = Math.max(1, Math.round(var1.k * 0.55F));
            bits(
               var1,
               I_CHECK,
               var1.originX + Math.round(var19 * var1.k),
               var1.originY + Math.round(289.5F * var1.k) - I_CHECK.length * var21 / 2,
               var21,
               -7552913
            );
            float var22 = var19 + iconW(I_CHECK) * var21 / var1.k + 3.0F;

            String var23 = switch (var18) {
               case 0 -> normalizeName(this.firstName);
               case 1 -> normalizeName(this.lastName);
               case 2 -> this.ageText;
               default -> "МУЖСКОЙ".equals(this.gender) ? "Мужской" : "Женский";
            };
            var1.text(SHORT[var18], var22, 284.0F, 11.0F, 6.2F, IntroUi.mix(-8161174, -5003631, var20));
            var1.text(var23, var22, 294.0F, 12.0F, fit(var1, var23, 7.6F, 74.0F - (var22 - var19) - 6.0F), IntroUi.mix(-5003631, -1, var20));
         }
      }
   }

   private void field(FLPVPixelCanvas var1, String var2, String var3, boolean var4) {
      boolean var5 = !this.error.isEmpty() && System.currentTimeMillis() - this.errorAt < 1200L;
      int var6 = var5 ? -2070182 : -2307672;
      box(var1, 274.0F, 132.0F, 300.0F, 46.0F, 4.0F, 0, 0, withA(var6, 32.0F));
      box(var1, 276.0F, 134.0F, 296.0F, 42.0F, 2.0F, thin(var1), var6, -15396336);
      String var7 = normalizeName(var2);
      float var8 = 234.0F;
      float var9 = fit(var1, var7, 15.0F, var8);
      if (var7.isEmpty()) {
         var1.text(var3, 289.0F, 134.0F, 42.0F, 15.0F, -10858428);
      } else {
         var1.text(var7, 289.0F, 134.0F, 42.0F, var9, -923173);
      }

      if (var4) {
         this.caret(var1, 289.0F + (var7.isEmpty() ? -4.0F : var1.textWidth(var7, var9) + 1.5F), 155.0F, 18.0F);
      }

      var1.text(var2.length() + "/16", 276.0F, 134.0F, 268.0F, 42.0F, FLPVPixelCanvas.Align.RIGHT, 6.8F, -8161174);
      if (nameOk(var2)) {
         int var10 = Math.max(1, Math.round(var1.k * 0.9F));
         bits(
            var1,
            I_CHECK,
            var1.originX + Math.round(559.0F * var1.k) - iconW(I_CHECK) * var10 / 2,
            var1.originY + Math.round(155.0F * var1.k) - I_CHECK.length * var10 / 2,
            var10,
            -7552913
         );
      }
   }

   private void caret(FLPVPixelCanvas var1, float var2, float var3, float var4) {
      long var5 = System.currentTimeMillis() - this.typedAt;
      float var7 = var5 < 500L ? 1.0F : Mth.clamp(0.5F + 1.4F * Mth.cos((float)(var5 - 500L) / 530.0F * (float) Math.PI), 0.0F, 1.0F);
      if (var7 > 0.02F) {
         var1.rect(var2, var3 - var4 / 2.0F, 1.0F, var4, withA(-2307672, 255.0F * var7));
      }
   }

   private void age(FLPVPixelCanvas var1, int var2, int var3, boolean var4, float var5) {
      boolean var6 = this.ageOk();
      this.square(var1, 8, 276.0F, false, var4 && var1.hit(var2, var3, 276.0F, 124.0F, 38.0F, 38.0F));
      this.square(var1, 9, 418.0F, true, var4 && var1.hit(var2, var3, 418.0F, 124.0F, 38.0F, 38.0F));
      var1.text(this.ageText, 314.0F, 120.0F, 104.0F, 46.0F, FLPVPixelCanvas.Align.CENTER, 38.0F, !var6 && this.ageText.length() >= 2 ? -2070182 : -923173);
      if (var4 && !this.ageFresh) {
         this.caret(var1, 314.0F + (104.0F + var1.textWidth(this.ageText, 38.0F)) / 2.0F + 3.0F, 143.0F, 30.0F);
      }

      float var7 = var6 ? (this.ageValue() - 18) / 45.0F : Math.max(0.0F, this.knob);
      if (this.knob < 0.0F) {
         this.knob = var7;
      }

      this.knob = this.knob + (var7 - this.knob) * Math.min(1.0F, var5 * 18.0F);
      box(var1, 276.0F, 188.0F, 296.0F, 3.0F, 1.5F, 0, 0, -12963544);
      box(var1, 276.0F, 188.0F, Math.max(3.0F, 296.0F * this.knob), 3.0F, 1.5F, 0, 0, -2307672);
      float var8 = IntroUi.hover(this.keys[10], var4 && (this.sliding || var1.hit(var2, var3, 268.0F, 180.0F, 312.0F, 20.0F)));
      float var9 = 5.5F + 1.2F * var8;
      box(var1, 276.0F + 296.0F * this.knob - var9, 189.5F - var9, 2.0F * var9, 2.0F * var9, var9, 0, 0, IntroUi.mix(-2307672, -990520, var8));
      var1.text(String.valueOf(18), 276.0F, 198.0F, 10.0F, 6.4F, -8161174);
      var1.text(String.valueOf(63), 276.0F, 198.0F, 296.0F, 10.0F, FLPVPixelCanvas.Align.RIGHT, 6.4F, -8161174);
   }

   private void square(FLPVPixelCanvas var1, int var2, float var3, boolean var4, boolean var5) {
      float var6 = IntroUi.hover(this.keys[var2], var5);
      box(var1, var3, 124.0F, 38.0F, 38.0F, 2.0F, thin(var1), IntroUi.mix(-12963544, -2307672, var6), IntroUi.mix(-15396336, -12963806, var6));
      int var7 = IntroUi.mix(-923173, -1, var6);
      float var8 = var3 + 19.0F;
      float var9 = 143.0F;
      var1.rect(var8 - 6.0F, var9 - 0.9F, 12.0F, 1.8F, var7);
      if (var4) {
         var1.rect(var8 - 0.9F, var9 - 6.0F, 1.8F, 12.0F, var7);
      }
   }

   private void gender(FLPVPixelCanvas var1, int var2, int var3, boolean var4) {
      for (int var5 = 0; var5 < 2; var5++) {
         float var6 = var5 == 0 ? 276.0F : 429.0F;
         boolean var7 = (var5 == 0 ? "МУЖСКОЙ" : "ЖЕНСКИЙ").equals(this.gender);
         float var8 = IntroUi.hover(this.keys[11 + var5], var4 && var1.hit(var2, var3, var6, 128.0F, 143.0F, 74.0F));
         float var9 = IntroUi.hover(this.keys[13 + var5], var7);
         box(
            var1,
            var6,
            128.0F,
            143.0F,
            74.0F,
            3.0F,
            thin(var1),
            IntroUi.mix(-12963544, -2307672, Math.max(var9, var8 * 0.6F)),
            IntroUi.mix(-15396336, -12963806, Math.max(var9, var8 * 0.5F))
         );
         int var10 = IntroUi.mix(-5003631, -1, Math.max(var9, var8));
         String[] var11 = var5 == 0 ? I_MALE : I_FEMALE;
         int var12 = Math.max(1, Math.round(var1.k * 2.6F));
         bits(
            var1,
            var11,
            var1.originX + Math.round((var6 + 71.5F) * var1.k) - iconW(var11) * var12 / 2,
            var1.originY + Math.round(155.0F * var1.k) - var11.length * var12 / 2,
            var12,
            var10
         );
         var1.text(var5 == 0 ? "Мужской" : "Женский", var6, 174.0F, 143.0F, 20.0F, FLPVPixelCanvas.Align.CENTER, 10.5F, var10);
      }
   }

   private void pad(FLPVPixelCanvas var1, int var2, int var3, boolean var4) {
      boolean var5 = var4 && var1.hit(var2, var3, 276.0F, 120.0F, 296.0F, 100.0F);
      box(var1, 276.0F, 120.0F, 296.0F, 100.0F, 2.0F, 0, 0, -15396336);
      int var6 = IntroUi.mix(-8557230, -2307672, IntroUi.hover(this.keys[15], var5 || this.currentStroke != null));
      float var7 = Math.max(1.0F, var1.k * 0.5F) / var1.k;

      for (float var8 = 0.0F; var8 < 296.0F; var8 += 8.0F) {
         var1.rect(276.0F + var8, 120.0F, Math.min(5.0F, 296.0F - var8), var7, var6);
         var1.rect(276.0F + var8, 220.0F - var7, Math.min(5.0F, 296.0F - var8), var7, var6);
      }

      for (float var11 = 0.0F; var11 < 100.0F; var11 += 8.0F) {
         var1.rect(276.0F, 120.0F + var11, var7, Math.min(5.0F, 100.0F - var11), var6);
         var1.rect(572.0F - var7, 120.0F + var11, var7, Math.min(5.0F, 100.0F - var11), var6);
      }

      if (this.strokes.isEmpty() && this.currentStroke == null) {
         var1.text("Подпись", 276.0F, 120.0F, 296.0F, 100.0F, FLPVPixelCanvas.Align.CENTER, 13.0F, -11910857);
      }

      Object var12 = this.strokes;
      if (this.currentStroke != null && !this.currentStroke.isEmpty()) {
         var12 = new ArrayList<>(this.strokes);
         int[] var9 = new int[this.currentStroke.size()];

         for (int var10 = 0; var10 < var9.length; var10++) {
            var9[var10] = this.currentStroke.get(var10);
         }

         ((List<int[]>)var12).add(var9);
      }

      FLPVSignatureRenderer.draw(var1, (List<int[]>)var12, 276.0F, 120.0F, 296.0F, 100.0F, 2.6F, -2307672);
      if (!this.strokes.isEmpty() && var4) {
         boolean var13 = var1.hit(var2, var3, 522.0F, 99.0F, 50.0F, 14.0F);
         var1.text("Стереть", 276.0F, 101.0F, 296.0F, 12.0F, FLPVPixelCanvas.Align.RIGHT, 7.6F, var13 ? -1 : -2307672);
      }
   }

   private static int thin(FLPVPixelCanvas var0) {
      return Math.max(1, Math.round(var0.k * 0.6F));
   }

   private static void box(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, float var5, int var6, int var7, int var8) {
      int var9 = var0.originX + Math.round(var1 * var0.k);
      int var10 = var0.originY + Math.round(var2 * var0.k);
      IntroUi.boxPx(
         var0.graphics(),
         var9,
         var10,
         var0.originX + Math.round((var1 + var3) * var0.k) - var9,
         var0.originY + Math.round((var2 + var4) * var0.k) - var10,
         Math.round(var5 * var0.k),
         var6,
         FLPVPixelCanvas.withAlpha(var7, var0.alpha),
         FLPVPixelCanvas.withAlpha(var8, var0.alpha)
      );
   }

   private static int withA(int var0, float var1) {
      return Mth.clamp(Math.round(var1), 0, 255) << 24 | var0 & 16777215;
   }

   private static int iconW(String[] var0) {
      int var1 = 0;

      for (String var5 : var0) {
         var1 = Math.max(var1, var5.length());
      }

      return var1;
   }

   private static void bits(FLPVPixelCanvas var0, String[] var1, int var2, int var3, int var4, int var5) {
      var5 = FLPVPixelCanvas.withAlpha(var5, var0.alpha);
      if (var5 >>> 24 != 0) {
         GuiGraphics var6 = var0.graphics();

         for (int var7 = 0; var7 < var1.length; var7++) {
            String var8 = var1[var7];
            int var9 = -1;

            for (int var10 = 0; var10 <= var8.length(); var10++) {
               boolean var11 = var10 < var8.length() && var8.charAt(var10) == '#';
               if (var11 && var9 < 0) {
                  var9 = var10;
               }

               if (!var11 && var9 >= 0) {
                  var6.fill(var2 + var9 * var4, var3 + var7 * var4, var2 + var10 * var4, var3 + (var7 + 1) * var4, var5);
                  var9 = -1;
               }
            }
         }
      }
   }

   private static enum Phase {
      EDITING,
      STAMPING,
      CLOSING;
   }
}
