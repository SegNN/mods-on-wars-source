package com.fullfud.fullfud.client.screen;

import com.fullfud.fullfud.client.input.ControllerAxisDetector;
import com.fullfud.fullfud.client.input.ControllerCalibration;
import com.fullfud.fullfud.client.input.FpvControllerInput;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ControllerArmWizardScreen extends ControllerScreen {
   private final ControllerCalibrationScreen parentScreen;
   private final ControllerCalibration calibration;
   private ControllerButton backButton;
   private ControllerButton proceedButton;
   private ControllerButton retryButton;
   private ControllerButton flipButton;
   private ControllerButton modeButton;
   private final ControllerAxisDetector axisDetector = new ControllerAxisDetector();
   private float[] baselineAxes = new float[0];
   private byte[] baselineButtons = new byte[0];
   private float[] liveAxes = new float[0];
   private byte[] liveButtons = new byte[0];
   private String liveControllerName = "";
   private ControllerArmWizardScreen.Step step = ControllerArmWizardScreen.Step.BEGIN;
   private boolean sawArmOn;
   private boolean sawArmOff;
   private boolean bindingFound;
   private boolean stickMoved;
   private long armOnSince = -1L;
   private long longestArmOn;
   private final ControllerInstruction instruction = new ControllerInstruction();

   public ControllerArmWizardScreen(ControllerCalibrationScreen parentScreen, ControllerCalibration calibration) {
      super(Component.translatable("screen.fullfud.calibration.wizard.arm.title"));
      this.parentScreen = parentScreen;
      this.calibration = calibration;
   }

   @Override
   protected void initController() {
      int bottom = (this.height - 254) / 2 + 226;
      this.backButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(this.width / 2 - 155, bottom, 100, 20, Component.translatable("gui.back"), this::onBack)
      );
      this.proceedButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(this.width / 2 + 55, bottom, 100, 20, Component.empty(), this::onProceed)
      );
      this.retryButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(
            this.width / 2 - 50, bottom - 24, 100, 20, Component.translatable("screen.fullfud.calibration.wizard.retry"), this::restartListening
         )
      );
      this.flipButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(
            this.width / 2 - 145, bottom - 24, 140, 20, Component.translatable("screen.fullfud.calibration.wizard.arm.flip_button"), this::flipArmDirection
         )
      );
      this.modeButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(this.width / 2 + 5, bottom - 24, 140, 20, Component.empty(), this::toggleArmMode)
      );
      this.refreshLiveState();
      this.restartListening();
      this.refreshButtons();
   }

   public void tick() {
      super.tick();
      this.refreshLiveState();
      if (this.step == ControllerArmWizardScreen.Step.BEGIN && !this.bindingFound && !this.liveControllerName.isBlank()) {
         this.detectArmBinding();
      }

      if (this.step == ControllerArmWizardScreen.Step.VERIFY && !this.liveControllerName.isBlank()) {
         long now = System.nanoTime();
         if (this.isArmPressed()) {
            this.sawArmOn = true;
            if (this.armOnSince < 0L) {
               this.armOnSince = now;
            }

            this.longestArmOn = Math.max(this.longestArmOn, now - this.armOnSince);
         } else {
            this.sawArmOff = this.sawArmOff | this.sawArmOn;
            this.armOnSince = -1L;
         }
      }

      this.refreshButtons();
   }

   private void refreshLiveState() {
      FpvControllerInput.RawJoystickState rawState = FpvControllerInput.snapshotRawState(this.calibration);
      if (rawState == null) {
         this.baselineAxes = new float[0];
         this.axisDetector.reset(this.baselineAxes);
         this.liveAxes = new float[0];
         this.liveButtons = new byte[0];
         this.liveControllerName = "";
         this.restartListening();
      } else {
         if (this.baselineAxes.length != rawState.axes().length) {
            this.baselineAxes = (float[])rawState.axes().clone();
            this.axisDetector.reset(this.baselineAxes);
         }

         this.liveAxes = rawState.axes();
         this.liveButtons = rawState.buttons();
         if (this.baselineButtons.length != this.liveButtons.length) {
            this.baselineButtons = (byte[])this.liveButtons.clone();
         }

         this.liveControllerName = rawState.name();
      }
   }

   private void restartListening() {
      this.step = ControllerArmWizardScreen.Step.BEGIN;
      this.sawArmOn = false;
      this.sawArmOff = false;
      this.bindingFound = false;
      this.stickMoved = false;
      this.armOnSince = -1L;
      this.longestArmOn = 0L;
      this.baselineAxes = (float[])this.liveAxes.clone();
      this.axisDetector.reset(this.baselineAxes);
      this.baselineButtons = (byte[])this.liveButtons.clone();
   }

   private void detectArmBinding() {
      int buttonIndex = this.detectPressedButton();
      if (buttonIndex >= 0) {
         this.calibration.setArmBinding(buttonIndex, false);
         this.parentScreen.persistWorkingCalibration();
         this.bindingFound = true;
      } else {
         this.stickMoved = false;

         for (int i = 0; i < Math.min(this.liveAxes.length, this.baselineAxes.length); i++) {
            this.stickMoved = this.stickMoved | (this.calibration.isStickAxis(i) && Math.abs(this.liveAxes[i] - this.baselineAxes[i]) > 0.3F);
         }

         int axisIndex = this.axisDetector.update(this.liveAxes, System.nanoTime(), this.calibration::isStickAxis);
         if (axisIndex >= 0) {
            this.calibration.setArmAxis(axisIndex, this.baselineAxes[axisIndex], this.liveAxes[axisIndex]);
            this.parentScreen.persistWorkingCalibration();
            this.bindingFound = true;
         }
      }
   }

   private void onProceed() {
      if (this.proceedButton.active) {
         switch (this.step) {
            case BEGIN:
               this.step = ControllerArmWizardScreen.Step.VERIFY;
               break;
            case VERIFY:
               if (!this.calibration.isArmBindingAxis()) {
                  this.calibration.setArmSwitch(this.longestArmOn > 1500000000L);
                  this.parentScreen.persistWorkingCalibration();
               }

               this.step = ControllerArmWizardScreen.Step.FLIP;
               break;
            case FLIP:
               this.closeToParent();
         }
      }
   }

   private void onBack() {
      switch (this.step) {
         case BEGIN:
            this.closeToParent();
            break;
         case VERIFY:
            this.restartListening();
            break;
         case FLIP:
            this.step = ControllerArmWizardScreen.Step.VERIFY;
      }
   }

   private void flipArmDirection() {
      if (this.calibration.hasArmBinding()) {
         this.calibration.setArmBinding(this.calibration.getArmBinding(), !this.calibration.isArmInverted());
         this.parentScreen.persistWorkingCalibration();
      }
   }

   private void toggleArmMode() {
      if (this.calibration.hasArmBinding()) {
         this.calibration.setArmSwitch(!this.calibration.isArmSwitch());
         this.parentScreen.persistWorkingCalibration();
      }
   }

   private void closeToParent() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parentScreen);
      }
   }

   private int detectPressedButton() {
      int count = Math.min(this.liveButtons.length, this.baselineButtons.length);

      for (int i = 0; i < count; i++) {
         if (this.liveButtons[i] != this.baselineButtons[i] && this.liveButtons[i] != 0) {
            return i;
         }
      }

      return -1;
   }

   private boolean isArmPressed() {
      return this.calibration.isArmActive(this.liveAxes, this.liveButtons);
   }

   private void refreshButtons() {
      if (this.proceedButton != null) {
         this.proceedButton.setMessage(Component.translatable(this.step == ControllerArmWizardScreen.Step.FLIP ? "gui.done" : "gui.continue"));
         this.proceedButton.active = !this.liveControllerName.isBlank()
            && (
               this.step == ControllerArmWizardScreen.Step.BEGIN && this.bindingFound
                  || this.step == ControllerArmWizardScreen.Step.FLIP
                  || this.step == ControllerArmWizardScreen.Step.VERIFY && this.sawArmOn && this.sawArmOff
            );
         this.retryButton.visible = this.step == ControllerArmWizardScreen.Step.VERIFY;
         this.flipButton.visible = this.step == ControllerArmWizardScreen.Step.FLIP;
         this.modeButton.visible = this.step == ControllerArmWizardScreen.Step.FLIP;
         this.modeButton
            .setMessage(
               Component.translatable(
                  this.calibration.isArmSwitch() ? "screen.fullfud.calibration.wizard.arm.mode_switch" : "screen.fullfud.calibration.wizard.arm.mode_button"
               )
            );
      }
   }

   private Component currentInstruction() {
      if (this.liveControllerName.isBlank()) {
         return Component.translatable("screen.fullfud.controller.instruction.connect");
      } else if (this.step == ControllerArmWizardScreen.Step.BEGIN && this.stickMoved && !this.bindingFound) {
         return Component.translatable("screen.fullfud.controller.instruction.arm_not_stick");
      } else {
         return Component.translatable("screen.fullfud.controller.instruction." + switch (this.step) {
            case BEGIN -> "arm_bind";
            case VERIFY -> "arm_verify";
            case FLIP -> "arm_finish";
         });
      }
   }

   @Override
   protected void renderController(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      int left = this.width / 2 - 190;
      int top = (this.height - 254) / 2;
      ControllerUi.renderBackdrop(graphics, this.width, this.height);
      ControllerUi.renderPanel(graphics, left, top, 380, 254);
      ControllerUi.steps(graphics, left + 175, top + 18, this.step.ordinal(), 3);
      ControllerUi.instruction(graphics, this.font, this.instruction, this.currentInstruction(), left + 28, top + 42, 324);
      ControllerUi.pixelPanel(graphics, left + 125, top + 106, 130, 52, 3, this.isArmPressed() ? -1338093240 : -2144522187);
      Component state = Component.translatable(this.isArmPressed() ? "screen.fullfud.controller.arm.on" : "screen.fullfud.controller.arm.off");
      graphics.drawCenteredString(this.font, state, left + 190, top + 127, this.isArmPressed() ? -5586513 : -6051665);
      this.renderControls(graphics, mouseX, mouseY, partialTick);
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
      VERIFY,
      FLIP;
   }
}
