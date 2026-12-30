package com.fullfud.fullfud.client.screen;

import com.fullfud.fullfud.client.input.ControllerAxisDetector;
import com.fullfud.fullfud.client.input.ControllerCalibration;
import com.fullfud.fullfud.client.input.ControllerCalibrationGuidance;
import com.fullfud.fullfud.client.input.ControllerCalibrationStore;
import com.fullfud.fullfud.client.input.FpvControllerInput;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ControllerCalibrationScreen extends ControllerScreen {
   private static final Component TITLE = Component.translatable("screen.fullfud.calibration.title");
   private static final int BAR_WIDTH = 88;
   private static final int BAR_HEIGHT = 8;
   private static final int ROW_COUNT = 5;
   private static final int ARM_ROW = 4;
   private final ControllerCalibration targetCalibration;
   private final ControllerCalibration workingCalibration;
   private ControllerButton controllerButton;
   private ControllerButton stickWizardButton;
   private ControllerButton armWizardButton;
   private ControllerButton ratesButton;
   private ControllerButton rangeButton;
   private ControllerButton saveButton;
   private ControllerButton cancelButton;
   private final ControllerButton[] assignButtons = new ControllerButton[5];
   private final ControllerButton[] invertButtons = new ControllerButton[5];
   private final ControllerAxisDetector axisDetector = new ControllerAxisDetector();
   private float[] baselineAxes = new float[0];
   private byte[] baselineButtons = new byte[0];
   private float[] liveAxes = new float[0];
   private byte[] liveButtons = new byte[0];
   private String liveControllerName = "";
   private int activeAssignRow = -1;
   private boolean guidedSetupOpened;

   public ControllerCalibrationScreen(ControllerCalibration calibration) {
      super(TITLE);
      this.targetCalibration = calibration;
      this.workingCalibration = calibration.copy();
   }

   @Override
   protected void initController() {
      int left = this.width / 2 - 190;
      int top = (this.height - 304) / 2;
      this.controllerButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(left + 12, top + 38, 356, 22, Component.empty(), this::openControllerSelection)
      );
      this.stickWizardButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(left + 12, top + 66, 116, 22, Component.translatable("screen.fullfud.calibration.wizard.sticks"), this::openStickWizard)
      );
      this.armWizardButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(left + 132, top + 66, 116, 22, Component.translatable("screen.fullfud.calibration.wizard.arm"), this::openArmWizard)
      );
      this.rangeButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(left + 252, top + 66, 116, 22, Component.empty(), this::toggleRangeCalibration)
      );

      for (int row = 0; row < 5; row++) {
         int y = top + 112 + row * 26;
         int currentRow = row;
         this.assignButtons[row] = (ControllerButton)this.addRenderableWidget(
            new ControllerButton(left + 216, y, 90, 20, Component.empty(), () -> this.toggleAssignment(currentRow))
         );
         this.invertButtons[row] = (ControllerButton)this.addRenderableWidget(
            new ControllerButton(left + 312, y, 56, 20, Component.empty(), () -> this.toggleInversion(currentRow))
         );
      }

      this.ratesButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(left + 12, top + 272, 80, 22, Component.translatable("screen.fullfud.calibration.rates.button"), this::openRatesScreen)
      );
      this.cancelButton = (ControllerButton)this.addRenderableWidget(new ControllerButton(left + 98, top + 272, 90, 22, Component.translatable("gui.back"), this::onClose));
      this.saveButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(left + 194, top + 272, 174, 22, Component.translatable("screen.fullfud.calibration.save"), this::saveAndClose)
      );
      this.refreshLiveState();
      this.refreshButtons();
   }

   public void tick() {
      super.tick();
      this.refreshLiveState();
      if (!this.guidedSetupOpened
         && this.hasControllerInput()
         && (this.targetCalibration.getControllerName().isBlank() || !this.targetCalibration.isReady())
         && this.minecraft != null
         && this.minecraft.screen == this) {
         this.openStickWizard();
      } else {
         if (this.workingCalibration.isSampling()) {
            this.workingCalibration.sampleAxes(this.liveAxes);
         } else if (this.activeAssignRow >= 0) {
            if (this.activeAssignRow == 4) {
               this.detectArmAssignment();
            } else {
               this.detectAxisAssignment(this.activeAssignRow);
            }
         }

         this.refreshButtons();
      }
   }

   public void handleControllerChosen(FpvControllerInput.ConnectedController controller) {
      if (controller != null) {
         this.workingCalibration.setController(controller.name(), controller.guid());
         this.guidedSetupOpened = true;
         this.beginListening();
         this.persistWorkingCalibration();
         if (this.minecraft != null) {
            this.minecraft.setScreen(new ControllerStickWizardScreen(this, this.workingCalibration));
         }
      }
   }

   public String getSelectedControllerName() {
      return this.workingCalibration.getControllerName();
   }

   public String getSelectedControllerGuid() {
      return this.workingCalibration.getControllerGuid();
   }

   public void persistWorkingCalibration() {
      this.targetCalibration.copyFrom(this.workingCalibration);
      ControllerCalibrationStore.save(this.targetCalibration);
   }

   private void refreshLiveState() {
      FpvControllerInput.RawJoystickState rawState = FpvControllerInput.snapshotRawState(this.workingCalibration);
      if (rawState == null) {
         this.baselineAxes = new float[0];
         this.axisDetector.reset(this.baselineAxes);
         this.liveAxes = new float[0];
         this.liveButtons = new byte[0];
         this.liveControllerName = "";
      } else {
         if (this.baselineAxes.length != rawState.axes().length) {
            this.baselineAxes = (float[])rawState.axes().clone();
            this.axisDetector.reset(this.baselineAxes);
         }

         this.liveAxes = rawState.axes();
         this.liveButtons = rawState.buttons();
         this.liveControllerName = rawState.name();
         if (this.workingCalibration.getControllerName().isBlank()) {
            this.workingCalibration.setController(this.liveControllerName, rawState.guid());
         }
      }
   }

   private void openControllerSelection() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(new ControllerSelectScreen(this));
      }
   }

   public void openStickWizard() {
      if (this.minecraft != null && this.hasControllerInput()) {
         this.guidedSetupOpened = true;
         this.minecraft.setScreen(new ControllerStickWizardScreen(this, this.workingCalibration));
      }
   }

   public void openArmWizard() {
      if (this.minecraft != null && this.hasControllerInput()) {
         this.minecraft.setScreen(new ControllerArmWizardScreen(this, this.workingCalibration));
      }
   }

   public void openRatesScreen() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(new ControllerRatesScreen(this, this.workingCalibration));
      }
   }

   private void toggleAssignment(int row) {
      if (this.hasControllerInput()) {
         if (!this.workingCalibration.isSampling()) {
            if (this.activeAssignRow == row) {
               this.activeAssignRow = -1;
            } else {
               this.activeAssignRow = row;
               this.beginListening();
            }
         }
      }
   }

   private void detectAxisAssignment(int logicalAxis) {
      int axisIndex = this.detectMovedAxis();
      if (axisIndex >= 0) {
         float delta = this.deltaForAxis(axisIndex);
         int previous = this.workingCalibration.getAxisMapping(logicalAxis);

         for (int other = 0; other < 4; other++) {
            if (other != logicalAxis && this.workingCalibration.getAxisMapping(other) == axisIndex) {
               this.workingCalibration.setAxisMapping(other, previous);
            }
         }

         this.workingCalibration.setAxisMapping(logicalAxis, axisIndex);
         this.workingCalibration.setAxisInverted(logicalAxis, delta < 0.0F);
         this.activeAssignRow = -1;
         this.persistWorkingCalibration();
      }
   }

   private void detectArmAssignment() {
      int buttonIndex = this.detectPressedButton();
      if (buttonIndex >= 0) {
         this.workingCalibration.setArmBinding(buttonIndex, false);
         this.activeAssignRow = -1;
         this.persistWorkingCalibration();
      } else {
         int axisIndex = this.axisDetector.update(this.liveAxes, System.nanoTime(), this.workingCalibration::isStickAxis);
         if (axisIndex >= 0) {
            this.workingCalibration.setArmAxis(axisIndex, this.baselineAxes[axisIndex], this.liveAxes[axisIndex]);
            this.activeAssignRow = -1;
            this.persistWorkingCalibration();
         }
      }
   }

   private void toggleInversion(int row) {
      if (row == 4) {
         if (this.workingCalibration.hasArmBinding()) {
            this.workingCalibration.setArmBinding(this.workingCalibration.getArmBinding(), !this.workingCalibration.isArmInverted());
            this.persistWorkingCalibration();
         }
      } else if (this.workingCalibration.getAxisMapping(row) >= 0) {
         this.workingCalibration.setAxisInverted(row, !this.workingCalibration.isAxisInverted(row));
         this.persistWorkingCalibration();
      }
   }

   private void toggleRangeCalibration() {
      if (this.hasControllerInput() && this.workingCalibration.hasCompleteAxisMapping()) {
         if (this.workingCalibration.isSampling()) {
            if (ControllerCalibrationGuidance.rangesReady(this.workingCalibration)) {
               this.workingCalibration.finishRangeSampling();
               this.persistWorkingCalibration();
            }
         } else {
            this.workingCalibration.startRangeSampling(this.liveAxes.length, this.liveAxes);
            this.activeAssignRow = -1;
         }
      }
   }

   private void saveAndClose() {
      if (this.workingCalibration.isSampling()) {
         if (!ControllerCalibrationGuidance.rangesReady(this.workingCalibration)) {
            return;
         }

         this.workingCalibration.finishRangeSampling();
      }

      this.persistWorkingCalibration();
      this.onClose();
   }

   private void beginListening() {
      FpvControllerInput.RawJoystickState rawState = FpvControllerInput.snapshotRawState(this.workingCalibration);
      if (rawState == null) {
         this.baselineAxes = new float[0];
         this.baselineButtons = new byte[0];
      } else {
         this.baselineAxes = (float[])rawState.axes().clone();
         this.baselineButtons = (byte[])rawState.buttons().clone();
         this.axisDetector.reset(this.baselineAxes);
      }
   }

   private int detectMovedAxis() {
      return this.axisDetector.update(this.liveAxes, System.nanoTime());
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

   private float deltaForAxis(int axisIndex) {
      float current = axisIndex >= 0 && axisIndex < this.liveAxes.length && Float.isFinite(this.liveAxes[axisIndex]) ? this.liveAxes[axisIndex] : 0.0F;
      float baseline = axisIndex >= 0 && axisIndex < this.baselineAxes.length && Float.isFinite(this.baselineAxes[axisIndex])
         ? this.baselineAxes[axisIndex]
         : 0.0F;
      return current - baseline;
   }

   private boolean hasControllerInput() {
      return this.liveAxes.length > 0 && !this.workingCalibration.getControllerName().isBlank();
   }

   private void refreshButtons() {
      if (this.controllerButton != null) {
         this.controllerButton
            .setMessage(
               Component.translatable(
                  "screen.fullfud.calibration.controller.button",
                  new Object[]{this.workingCalibration.getControllerName().isBlank() ? "-" : this.workingCalibration.getControllerName()}
               )
            );
         this.stickWizardButton.active = this.hasControllerInput() && !this.workingCalibration.isSampling();
         this.armWizardButton.active = this.hasControllerInput() && !this.workingCalibration.isSampling();
         this.rangeButton
            .setMessage(
               Component.translatable(this.workingCalibration.isSampling() ? "screen.fullfud.calibration.range.finish" : "screen.fullfud.calibration.range.start")
            );
         this.rangeButton.active = this.hasControllerInput()
            && this.workingCalibration.hasCompleteAxisMapping()
            && (!this.workingCalibration.isSampling() || ControllerCalibrationGuidance.rangesReady(this.workingCalibration));
         this.ratesButton.active = !this.workingCalibration.isSampling();

         for (int row = 0; row < 5; row++) {
            ControllerButton assignButton = this.assignButtons[row];
            ControllerButton invertButton = this.invertButtons[row];
            assignButton.setMessage(this.bindingLabel(row));
            assignButton.active = this.hasControllerInput() && !this.workingCalibration.isSampling();
            assignButton.setSelected(this.activeAssignRow == row);
            invertButton.setMessage(this.invertLabel(row));
            invertButton.active = row == 4
               ? this.workingCalibration.hasArmBinding() && !this.workingCalibration.isSampling()
               : this.workingCalibration.getAxisMapping(row) >= 0 && !this.workingCalibration.isSampling();
         }

         this.saveButton.active = this.workingCalibration.isSampling()
            ? ControllerCalibrationGuidance.rangesReady(this.workingCalibration) && this.workingCalibration.hasArmBinding()
            : this.workingCalibration.isReady();
      }
   }

   private Component bindingLabel(int row) {
      boolean active = this.activeAssignRow == row;
      String key = active ? "screen.fullfud.calibration.assign.waiting" : "screen.fullfud.calibration.assign.button";
      return Component.translatable(key, new Object[]{this.describeBinding(row)});
   }

   private Component invertLabel(int row) {
      boolean inverted = row == 4 ? this.workingCalibration.isArmInverted() : this.workingCalibration.isAxisInverted(row);
      return Component.translatable(inverted ? "screen.fullfud.calibration.invert.on.short" : "screen.fullfud.calibration.invert.off.short");
   }

   private Component describeBinding(int row) {
      if (row == 4) {
         return !this.workingCalibration.hasArmBinding()
            ? Component.translatable("screen.fullfud.calibration.binding.none")
            : Component.literal(FpvControllerInput.describeArmBinding(this.workingCalibration, FpvControllerInput.findJoystickId(this.workingCalibration)));
      } else {
         int mapping = this.workingCalibration.getAxisMapping(row);
         return mapping < 0
            ? Component.translatable("screen.fullfud.calibration.binding.none")
            : Component.literal(FpvControllerInput.formatChannelLabel(mapping));
      }
   }

   private Component currentInstruction() {
      if (!this.hasControllerInput()) {
         return Component.translatable("screen.fullfud.calibration.controller_missing");
      } else if (this.workingCalibration.isSampling()) {
         return Component.translatable("screen.fullfud.calibration.range.instruction");
      } else {
         return switch (this.activeAssignRow) {
            case 0 -> Component.translatable("screen.fullfud.calibration.wait_roll");
            case 1 -> Component.translatable("screen.fullfud.calibration.wait_pitch");
            case 2 -> Component.translatable("screen.fullfud.calibration.wait_yaw");
            case 3 -> Component.translatable("screen.fullfud.calibration.wait_throttle");
            case 4 -> Component.translatable("screen.fullfud.calibration.wait_arm");
            default -> Component.translatable("screen.fullfud.calibration.instruction_main");
         };
      }
   }

   private static Component rowName(int row) {
      return switch (row) {
         case 0 -> Component.translatable("screen.fullfud.calibration.axis.roll");
         case 1 -> Component.translatable("screen.fullfud.calibration.axis.pitch");
         case 2 -> Component.translatable("screen.fullfud.calibration.axis.yaw");
         case 3 -> Component.translatable("screen.fullfud.calibration.axis.throttle");
         default -> Component.translatable("screen.fullfud.calibration.axis.arm");
      };
   }

   private static Component shortRowName(int row) {
      return switch (row) {
         case 0 -> Component.translatable("screen.fullfud.calibration.axis.roll.short");
         case 1 -> Component.translatable("screen.fullfud.calibration.axis.pitch.short");
         case 2 -> Component.translatable("screen.fullfud.calibration.axis.yaw.short");
         case 3 -> Component.translatable("screen.fullfud.calibration.axis.throttle.short");
         default -> Component.translatable("screen.fullfud.calibration.axis.arm.short");
      };
   }

   @Override
   protected void renderController(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      int left = this.width / 2 - 190;
      int top = (this.height - 304) / 2;
      ControllerUi.renderBackdrop(graphics, this.width, this.height);
      ControllerUi.renderPanel(graphics, left, top, 380, 304);
      ControllerUi.header(graphics, this.font, this.title, left, top, 380);
      String[] columns = new String[]{"axis", "signal", "channel", "direction"};
      int[] positions = new int[]{12, 84, 216, 312};
      int[] spans = new int[]{66, 120, 90, 56};

      for (int i = 0; i < columns.length; i++) {
         ControllerUi.text(
            graphics, this.font, Component.translatable("screen.fullfud.controller.column." + columns[i]), left + positions[i], top + 98, spans[i], -6051665
         );
      }

      for (int row = 0; row < 5; row++) {
         int y = top + 112 + row * 26;
         if (this.activeAssignRow == row) {
            graphics.fill(left + 8, y - 2, left + 372, y + 22, 407856501);
         }

         ControllerUi.text(graphics, this.font, shortRowName(row), left + 12, y + 6, 66, -1841689);
         if (row == 4) {
            ControllerUi.text(graphics, this.font, this.armPressedLabel(), left + 84, y + 6, 120, -6051665);
         } else {
            this.renderAxisPreview(graphics, left + 84, y + 6, row);
         }
      }

      Component status = this.activeAssignRow < 0 && !this.workingCalibration.isSampling() && this.hasControllerInput()
         ? this.statusLine()
         : this.currentInstruction();
      ControllerUi.text(graphics, this.font, status, left + 12, top + 248, 356, this.hasControllerInput() ? -6051665 : -3164275);
      this.renderControls(graphics, mouseX, mouseY, partialTick);
   }

   private Component armPressedLabel() {
      return Component.translatable(
         this.workingCalibration.isArmActive(this.liveAxes, this.liveButtons)
            ? "screen.fullfud.calibration.debug.pressed"
            : "screen.fullfud.calibration.debug.not_pressed"
      );
   }

   private Component statusLine() {
      MutableComponent status = Component.empty()
         .append(Component.translatable("screen.fullfud.calibration.status"))
         .append(": ")
         .append(
            Component.translatable(this.workingCalibration.isReady() ? "screen.fullfud.calibration.status_ok" : "screen.fullfud.calibration.status_need_range")
         );
      if (this.workingCalibration.isSampling()) {
         status.append(" | ").append(Component.translatable("screen.fullfud.calibration.range.running"));
      }

      return status;
   }

   private void renderAxisPreview(GuiGraphics graphics, int x, int y, int logicalAxis) {
      graphics.fill(x, y, x + 88, y + 8, -871295459);
      int physicalAxis = this.workingCalibration.getAxisMapping(logicalAxis);
      if (physicalAxis < 0) {
         graphics.drawString(this.font, "-", x + 88 + 8, y - 1, -6051665);
      } else {
         float value;
         if (this.workingCalibration.hasRangeForAxis(physicalAxis)) {
            value = this.workingCalibration.normalizeMappedAxis(this.liveAxes, logicalAxis);
         } else {
            value = this.workingCalibration.readMappedAxis(this.liveAxes, logicalAxis);
            value = Mth.clamp(value, -1.0F, 1.0F);
            if (this.workingCalibration.isAxisInverted(logicalAxis)) {
               value = -value;
            }
         }

         int centerX = x + 44;
         graphics.fill(centerX, y, centerX + 1, y + 8, 687865855);
         int indicatorX = x + (int)((value + 1.0F) * 0.5F * 88.0F);
         graphics.fill(indicatorX - 1, y, indicatorX + 1, y + 8, -5586513);
         if (this.workingCalibration.isSampling()) {
            float min = this.rangeToBar(this.workingCalibration.getSampleMin(physicalAxis));
            float max = this.rangeToBar(this.workingCalibration.getSampleMax(physicalAxis));
            graphics.fill(x + (int)min, y, x + (int)min + 1, y + 8, -3164275);
            graphics.fill(x + (int)max, y, x + (int)max + 1, y + 8, -4404524);
         }

         graphics.drawString(this.font, String.format(Locale.ROOT, "%.2f", value), x + 88 + 8, y - 1, -6051665, false);
      }
   }

   private float rangeToBar(float raw) {
      return Mth.clamp((raw + 1.0F) * 0.5F, 0.0F, 1.0F) * 88.0F;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
