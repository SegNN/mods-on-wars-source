package com.fullfud.fullfud.client.screen;

import com.fullfud.fullfud.client.input.ControllerAxisDetector;
import com.fullfud.fullfud.client.input.ControllerCalibration;
import com.fullfud.fullfud.client.input.ControllerCalibrationGuidance;
import com.fullfud.fullfud.client.input.FpvControllerInput;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ControllerStickWizardScreen extends ControllerScreen {
   private static final int[] STEP_AXES = new int[]{3, 2, 1, 0};
   private final ControllerCalibrationScreen parentScreen;
   private final ControllerCalibration calibration;
   private ControllerButton backButton;
   private ControllerButton proceedButton;
   private ControllerButton retryButton;
   private final ControllerAxisDetector axisDetector = new ControllerAxisDetector();
   private float[] baselineAxes = new float[0];
   private float[] liveAxes = new float[0];
   private String liveControllerName = "";
   private ControllerStickWizardScreen.Step step = ControllerStickWizardScreen.Step.BEGIN;
   private boolean showRecenter;
   private boolean returnPrompt;
   private final ControllerInstruction instruction = new ControllerInstruction();
   private boolean recenterReady;
   private boolean duplicateMovement;
   private final ControllerCalibrationGuidance guidance = new ControllerCalibrationGuidance();

   public ControllerStickWizardScreen(ControllerCalibrationScreen parentScreen, ControllerCalibration calibration) {
      super(Component.translatable("screen.fullfud.calibration.wizard.sticks.title"));
      this.parentScreen = parentScreen;
      this.calibration = calibration;
   }

   @Override
   protected void initController() {
      int bottom = (this.height - 254) / 2 + 226;
      this.backButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(this.width / 2 - 155, bottom, 100, 20, Component.translatable("screen.fullfud.calibration.cancel"), this::onBack)
      );
      this.proceedButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(this.width / 2 + 55, bottom, 100, 20, Component.empty(), this::onProceed)
      );
      this.retryButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(this.width / 2 - 50, bottom, 100, 20, Component.translatable("screen.fullfud.calibration.wizard.retry"), this::onRetry)
      );
      this.refreshLiveState();
      this.refreshButtons();
   }

   public void tick() {
      super.tick();
      this.refreshLiveState();
      if (this.showRecenter && this.returnPrompt) {
         this.recenterReady = this.guidance
            .returned(this.liveAxes, this.baselineAxes, this.calibration.getAxisMapping(logicalAxisForStep(this.step)), System.nanoTime());
         if (this.recenterReady && this.hasControllerInput()) {
            this.advanceToNextAxis();
         }
      } else if (this.step == ControllerStickWizardScreen.Step.RANGE && this.calibration.isSampling()) {
         this.calibration.sampleAxes(this.liveAxes);
      } else if (this.isListeningForAxis()) {
         this.detectAxisAssignment();
      }

      this.refreshButtons();
   }

   private void refreshLiveState() {
      FpvControllerInput.RawJoystickState rawState = FpvControllerInput.snapshotRawState(this.calibration);
      if (rawState == null) {
         this.baselineAxes = new float[0];
         this.axisDetector.reset(this.baselineAxes);
         this.liveAxes = new float[0];
         this.liveControllerName = "";
         this.guidance.resetReturn();
         this.recenterReady = false;
         if (this.calibration.isSampling()) {
            this.calibration.cancelRangeSampling();
         }

         this.step = ControllerStickWizardScreen.Step.BEGIN;
         this.showRecenter = false;
         this.returnPrompt = false;
      } else {
         if (this.baselineAxes.length != rawState.axes().length) {
            this.baselineAxes = (float[])rawState.axes().clone();
            this.axisDetector.reset(this.baselineAxes);
         }

         this.liveAxes = rawState.axes();
         this.liveControllerName = rawState.name();
         if (this.calibration.getControllerName().isBlank()) {
            this.calibration.setController(this.liveControllerName, rawState.guid());
            this.parentScreen.persistWorkingCalibration();
         }
      }
   }

   private void onProceed() {
      if (this.canProceed()) {
         switch (this.step) {
            case BEGIN:
               this.step = ControllerStickWizardScreen.Step.LEFT_UP;
               this.showRecenter = false;
               this.startListening();
               break;
            case LEFT_UP:
            case LEFT_RIGHT:
            case RIGHT_UP:
            case RIGHT_RIGHT:
               this.advanceToNextAxis();
               break;
            case RANGE:
               if (!this.calibration.isSampling()) {
                  this.startRangeSampling();
                  return;
               }

               this.calibration.finishRangeSampling();
               this.parentScreen.persistWorkingCalibration();
               this.step = ControllerStickWizardScreen.Step.VERIFY;
               break;
            case VERIFY:
               this.parentScreen.persistWorkingCalibration();
               if (this.minecraft != null) {
                  this.minecraft.setScreen(new ControllerArmWizardScreen(this.parentScreen, this.calibration));
               }
         }
      }
   }

   private void advanceToNextAxis() {
      if (this.showRecenter) {
         this.showRecenter = false;
         this.returnPrompt = false;
         ControllerStickWizardScreen.Step next = nextStep(this.step);
         this.step = next;
         if (next == ControllerStickWizardScreen.Step.RANGE) {
            this.startRangeSampling();
         } else {
            this.startListening();
         }
      }
   }

   private void onBack() {
      this.returnPrompt = false;
      this.guidance.resetReturn();
      this.recenterReady = false;
      if (this.calibration.isSampling()) {
         this.calibration.cancelRangeSampling();
      }

      switch (this.step) {
         case BEGIN:
            this.closeToParent();
            break;
         case LEFT_UP:
            if (this.showRecenter) {
               this.showRecenter = false;
               this.startListening();
            } else {
               this.closeToParent();
            }
            break;
         case LEFT_RIGHT:
         case RIGHT_UP:
         case RIGHT_RIGHT:
            if (!this.showRecenter) {
               this.step = ControllerStickWizardScreen.Step.values()[this.step.ordinal() - 1];
            }

            this.showRecenter = false;
            this.startListening();
            break;
         case RANGE:
            this.step = ControllerStickWizardScreen.Step.RIGHT_RIGHT;
            this.showRecenter = false;
            this.startListening();
            break;
         case VERIFY:
            this.step = ControllerStickWizardScreen.Step.RANGE;
            this.startRangeSampling();
      }
   }

   private void onRetry() {
      this.returnPrompt = false;
      this.guidance.resetReturn();
      this.recenterReady = false;
      this.duplicateMovement = false;
      if (this.calibration.isSampling()) {
         this.calibration.cancelRangeSampling();
      }

      this.step = ControllerStickWizardScreen.Step.BEGIN;
      this.showRecenter = false;
      this.refreshButtons();
   }

   private void closeToParent() {
      if (this.calibration.isSampling()) {
         this.calibration.cancelRangeSampling();
      }

      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parentScreen);
      }
   }

   private boolean isListeningForAxis() {
      if (!this.showRecenter) {
         switch (this.step) {
            case LEFT_UP:
            case LEFT_RIGHT:
            case RIGHT_UP:
            case RIGHT_RIGHT:
               return true;
         }
      }

      return false;
   }

   private void startListening() {
      this.returnPrompt = false;
      this.guidance.resetReturn();
      this.recenterReady = false;
      this.duplicateMovement = false;
      this.baselineAxes = (float[])this.liveAxes.clone();
      this.axisDetector.reset(this.baselineAxes);
   }

   private void startRangeSampling() {
      this.calibration.startRangeSampling(this.liveAxes.length, this.liveAxes);
      this.parentScreen.persistWorkingCalibration();
   }

   private void detectAxisAssignment() {
      int axisIndex = this.detectMovedAxis();
      if (axisIndex >= 0) {
         float delta = this.deltaForAxis(axisIndex);
         int logicalAxis = logicalAxisForStep(this.step);
         if (logicalAxis >= 0) {
            for (int i = 0; i < this.step.ordinal() - 1 && i < STEP_AXES.length; i++) {
               if (this.calibration.getAxisMapping(STEP_AXES[i]) == axisIndex) {
                  this.duplicateMovement = true;
                  return;
               }
            }

            this.duplicateMovement = false;
            this.guidance.resetReturn();
            this.recenterReady = false;
            this.calibration.setAxisMapping(logicalAxis, axisIndex);
            this.calibration.setAxisInverted(logicalAxis, delta < 0.0F);
            this.parentScreen.persistWorkingCalibration();
            this.showRecenter = true;
            this.returnPrompt = true;
         }
      }
   }

   private int detectMovedAxis() {
      return this.axisDetector.update(this.liveAxes, System.nanoTime());
   }

   private float deltaForAxis(int axisIndex) {
      float current = axisIndex >= 0 && axisIndex < this.liveAxes.length && Float.isFinite(this.liveAxes[axisIndex]) ? this.liveAxes[axisIndex] : 0.0F;
      float baseline = axisIndex >= 0 && axisIndex < this.baselineAxes.length && Float.isFinite(this.baselineAxes[axisIndex])
         ? this.baselineAxes[axisIndex]
         : 0.0F;
      return current - baseline;
   }

   private void refreshButtons() {
      if (this.proceedButton != null) {
         this.proceedButton.setMessage(this.proceedLabel());
         this.proceedButton.active = this.canProceed();
         this.retryButton.visible = this.step == ControllerStickWizardScreen.Step.VERIFY;
         this.backButton.setMessage(Component.translatable(this.step == ControllerStickWizardScreen.Step.BEGIN ? "screen.fullfud.calibration.cancel" : "gui.back"));
      }
   }

   private Component proceedLabel() {
      return Component.translatable("gui.continue");
   }

   private boolean canProceed() {
      if (this.showRecenter) {
         return (!this.returnPrompt || this.recenterReady) && this.hasControllerInput();
      } else {
         return switch (this.step) {
            case BEGIN -> this.hasControllerInput();
            case RANGE -> this.hasControllerInput() && (!this.calibration.isSampling() || ControllerCalibrationGuidance.rangesReady(this.calibration));
            case VERIFY -> this.hasControllerInput() && this.calibration.isReady();
            default -> false;
         };
      }
   }

   private boolean hasControllerInput() {
      return this.liveAxes.length > 0 && !this.calibration.getControllerName().isBlank();
   }

   private Component currentInstruction() {
      if (!this.hasControllerInput()) {
         return Component.translatable("screen.fullfud.controller.instruction.connect");
      } else if (this.duplicateMovement) {
         return Component.translatable("screen.fullfud.controller.guidance.duplicate");
      } else if (this.showRecenter && this.returnPrompt) {
         return Component.translatable("screen.fullfud.controller.instruction.return");
      } else {
         return Component.translatable("screen.fullfud.controller.instruction." + switch (this.step) {
            case BEGIN -> "prepare";
            case LEFT_UP -> "left_up";
            case LEFT_RIGHT -> "left_right";
            case RIGHT_UP -> "right_up";
            case RIGHT_RIGHT -> "right_right";
            case RANGE -> "range";
            case VERIFY -> "verify";
         });
      }
   }

   private static ControllerStickWizardScreen.Step nextStep(ControllerStickWizardScreen.Step current) {
      return switch (current) {
         case LEFT_UP -> ControllerStickWizardScreen.Step.LEFT_RIGHT;
         case LEFT_RIGHT -> ControllerStickWizardScreen.Step.RIGHT_UP;
         case RIGHT_UP -> ControllerStickWizardScreen.Step.RIGHT_RIGHT;
         default -> ControllerStickWizardScreen.Step.RANGE;
      };
   }

   private static int logicalAxisForStep(ControllerStickWizardScreen.Step current) {
      return switch (current) {
         case LEFT_UP -> 3;
         case LEFT_RIGHT -> 2;
         case RIGHT_UP -> 1;
         case RIGHT_RIGHT -> 0;
         default -> -1;
      };
   }

   @Override
   protected void renderController(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      int left = this.width / 2 - 190;
      int top = (this.height - 254) / 2;
      ControllerUi.renderBackdrop(graphics, this.width, this.height);
      ControllerUi.renderPanel(graphics, left, top, 380, 254);
      ControllerUi.steps(graphics, left + 151, top + 18, this.step.ordinal(), 7);
      ControllerUi.instruction(graphics, this.font, this.instruction, this.currentInstruction(), left + 28, top + 42, 324);
      ControllerUi.text(graphics, this.font, Component.translatable("screen.fullfud.controller.stick.left"), left + 62, top + 84, 88, -6051665);
      ControllerUi.text(graphics, this.font, Component.translatable("screen.fullfud.controller.stick.right"), left + 232, top + 84, 88, -6051665);
      int logical = logicalAxisForStep(this.step);
      boolean leftActive = logical == 3 || logical == 2;
      boolean rightActive = logical == 1 || logical == 0;
      float tx = logical != 2 && logical != 0 ? 0.0F : 1.0F;
      float ty = logical != 3 && logical != 1 ? 0.0F : 1.0F;
      ControllerStickView.render(
         graphics,
         left + 62,
         top + 100,
         this.value(this.liveAxes, 2),
         this.value(this.liveAxes, 3),
         leftActive,
         this.showRecenter && this.returnPrompt ? this.value(this.baselineAxes, 2) : tx,
         this.showRecenter && this.returnPrompt ? this.value(this.baselineAxes, 3) : ty
      );
      ControllerStickView.render(
         graphics,
         left + 232,
         top + 100,
         this.value(this.liveAxes, 0),
         this.value(this.liveAxes, 1),
         rightActive,
         this.showRecenter && this.returnPrompt ? this.value(this.baselineAxes, 0) : tx,
         this.showRecenter && this.returnPrompt ? this.value(this.baselineAxes, 1) : ty
      );
      if (this.step == ControllerStickWizardScreen.Step.RANGE) {
         for (int i = 0; i < STEP_AXES.length; i++) {
            int x = left + 62 + i / 2 * 170;
            int y = top + 198 + i % 2 * 7;
            float progress = ControllerCalibrationGuidance.rangeProgress(this.calibration, STEP_AXES[i]);
            graphics.fill(x, y, x + 88, y + 3, -2144522187);
            graphics.fill(x, y, x + Math.round(progress * 88.0F), y + 3, progress >= 1.0F ? -5586513 : -4404524);
         }
      }

      this.renderControls(graphics, mouseX, mouseY, partialTick);
   }

   private float value(float[] axes, int logicalAxis) {
      return Mth.clamp(this.calibration.normalizeMappedAxis(axes, logicalAxis), -1.0F, 1.0F);
   }

   public void onClose() {
      this.closeToParent();
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private static enum Step {
      BEGIN,
      LEFT_UP,
      LEFT_RIGHT,
      RIGHT_UP,
      RIGHT_RIGHT,
      RANGE,
      VERIFY;
   }
}
