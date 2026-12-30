package com.fullfud.fullfud.client.screen;

import com.fullfud.fullfud.client.input.ControllerCalibration;
import com.fullfud.fullfud.client.input.FpvControllerInput;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ControllerRatesScreen extends ControllerScreen {
   private static final int CHART_WIDTH = 170;
   private static final int CHART_HEIGHT = 120;
   private final ControllerCalibrationScreen parentScreen;
   private final ControllerCalibration calibration;
   private ControllerButton yawButton;
   private ControllerButton pitchButton;
   private ControllerButton rollButton;
   private int selectedAxis = 0;
   private float previewInput;

   public ControllerRatesScreen(ControllerCalibrationScreen parentScreen, ControllerCalibration calibration) {
      super(Component.translatable("screen.fullfud.calibration.rates.title"));
      this.parentScreen = parentScreen;
      this.calibration = calibration;
   }

   @Override
   protected void initController() {
      int left = this.width / 2 - 178;
      int top = (this.height - 272) / 2 + 38;
      int sliderWidth = 160;
      this.yawButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(left, top, 56, 20, Component.translatable("screen.fullfud.calibration.axis.yaw"), () -> this.selectedAxis = 2)
      );
      this.pitchButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(left + 60, top, 54, 20, Component.translatable("screen.fullfud.calibration.axis.pitch"), () -> this.selectedAxis = 1)
      );
      this.rollButton = (ControllerButton)this.addRenderableWidget(
         new ControllerButton(left + 118, top, 42, 20, Component.translatable("screen.fullfud.calibration.axis.roll"), () -> this.selectedAxis = 0)
      );
      this.addRenderableWidget(
         new ControllerRatesScreen.RateSlider(
            left,
            top + 38,
            160,
            26,
            "screen.fullfud.calibration.rates.rate",
            0.0F,
            2.55F,
            axis -> this.calibration.getRcRate(axis),
            (axis, value) -> this.calibration.setRcRate(axis, value)
         )
      );
      this.addRenderableWidget(
         new ControllerRatesScreen.RateSlider(
            left,
            top + 70,
            160,
            26,
            "screen.fullfud.calibration.rates.super",
            0.0F,
            1.0F,
            axis -> this.calibration.getSuperRate(axis),
            (axis, value) -> this.calibration.setSuperRate(axis, value)
         )
      );
      this.addRenderableWidget(
         new ControllerRatesScreen.RateSlider(
            left,
            top + 102,
            160,
            26,
            "screen.fullfud.calibration.rates.expo",
            0.0F,
            1.0F,
            axis -> this.calibration.getExpo(axis),
            (axis, value) -> this.calibration.setExpo(axis, value)
         )
      );
      this.addRenderableWidget(new ControllerButton(left, top + 150, 76, 22, Component.translatable("screen.fullfud.calibration.rates.slow"), () -> {
         this.calibration.applySlowPreset();
         this.parentScreen.persistWorkingCalibration();
         this.initSelectedAxisButtons();
      }));
      this.addRenderableWidget(new ControllerButton(left + 84, top + 150, 76, 22, Component.translatable("screen.fullfud.calibration.rates.fast"), () -> {
         this.calibration.applyFastPreset();
         this.parentScreen.persistWorkingCalibration();
         this.initSelectedAxisButtons();
      }));
      this.addRenderableWidget(new ControllerButton(this.width / 2 + 66, top + 206, 112, 22, Component.translatable("gui.done"), this::closeToParent));
      this.initSelectedAxisButtons();
   }

   public void tick() {
      super.tick();
      this.initSelectedAxisButtons();
      this.previewInput = this.samplePreviewInput();
   }

   private void initSelectedAxisButtons() {
      if (this.yawButton != null) {
         this.yawButton.setSelected(this.selectedAxis == 2);
         this.pitchButton.setSelected(this.selectedAxis == 1);
         this.rollButton.setSelected(this.selectedAxis == 0);
      }
   }

   private float samplePreviewInput() {
      FpvControllerInput.RawJoystickState rawState = FpvControllerInput.snapshotRawState(this.calibration);
      if (rawState == null) {
         return 0.0F;
      } else {
         return switch (this.selectedAxis) {
            case 1 -> this.calibration.normalizeMappedAxis(rawState.axes(), 1);
            case 2 -> this.calibration.normalizeMappedAxis(rawState.axes(), 2);
            default -> this.calibration.normalizeMappedAxis(rawState.axes(), 0);
         };
      }
   }

   @Override
   protected void renderController(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      int left = this.width / 2 - 190;
      int top = (this.height - 272) / 2;
      int chartX = left + 198;
      int chartY = top + 76;
      ControllerUi.renderBackdrop(graphics, this.width, this.height);
      ControllerUi.renderPanel(graphics, left, top, 380, 272);
      ControllerUi.header(graphics, this.font, this.title, left, top, 380);
      ControllerUi.text(graphics, this.font, Component.translatable("screen.fullfud.calibration.rates.preview"), chartX, top + 50, 170, -6051665);
      this.renderRateChart(graphics, chartX, chartY);
      ControllerUi.paragraph(
         graphics,
         this.font,
         Component.translatable(
            "screen.fullfud.calibration.rates.live_input",
            new Object[]{
               Component.translatable(this.axisTitleKey(this.selectedAxis)),
               String.format(Locale.ROOT, "%.2f", this.previewInput),
               String.format(Locale.ROOT, "%.0f", this.calibration.computeRateDegrees(this.selectedAxis, this.previewInput))
            }
         ),
         left + 12,
         top + 218,
         356
      );
      this.renderControls(graphics, mouseX, mouseY, partialTick);
   }

   private void renderRateChart(GuiGraphics graphics, int x, int y) {
      graphics.fill(x, y, x + 170, y + 120, -871492838);
      graphics.fill(x, y + 60, x + 170, y + 60 + 1, 687865855);
      graphics.fill(x, y, x + 1, y + 120, 687865855);
      graphics.fill(x + 170 - 1, y, x + 170, y + 120, 687865855);
      graphics.fill(x, y, x + 170, y + 1, 687865855);
      graphics.fill(x, y + 120 - 1, x + 170, y + 120, 687865855);
      float maxDeg = Math.max(1.0F, this.calibration.computeRateDegrees(this.selectedAxis, 1.0F));
      int previousX = x;
      int previousY = this.mapRateToChartY(y, maxDeg, this.calibration.computeRateDegrees(this.selectedAxis, -1.0F));

      for (int i = 1; i <= 169; i++) {
         float input = i / 169.0F * 2.0F - 1.0F;
         float rate = this.calibration.computeRateDegrees(this.selectedAxis, input);
         int currentX = x + i;
         int currentY = this.mapRateToChartY(y, maxDeg, rate);
         this.drawLine(graphics, previousX, previousY, currentX, currentY, -4404524);
         previousX = currentX;
         previousY = currentY;
      }

      int markerX = x + Math.round((Mth.clamp(this.previewInput, -1.0F, 1.0F) + 1.0F) * 0.5F * 169.0F);
      int markerY = this.mapRateToChartY(y, maxDeg, this.calibration.computeRateDegrees(this.selectedAxis, this.previewInput));
      graphics.fill(markerX - 2, markerY - 2, markerX + 2, markerY + 2, -3164275);
   }

   private int mapRateToChartY(int chartY, float maxDeg, float rate) {
      float normalized = 1.0F - (rate / maxDeg + 1.0F) * 0.5F;
      return chartY + Math.round(Mth.clamp(normalized, 0.0F, 1.0F) * 119.0F);
   }

   private void drawLine(GuiGraphics graphics, int x0, int y0, int x1, int y1, int color) {
      int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
      if (steps <= 0) {
         graphics.fill(x0, y0, x0 + 1, y0 + 1, color);
      } else {
         for (int i = 0; i <= steps; i++) {
            float t = (float)i / steps;
            int px = Math.round(Mth.lerp(t, x0, x1));
            int py = Math.round(Mth.lerp(t, y0, y1));
            graphics.fill(px, py, px + 1, py + 1, color);
         }
      }
   }

   private String axisTitleKey(int axis) {
      return switch (axis) {
         case 1 -> "screen.fullfud.calibration.axis.pitch";
         case 2 -> "screen.fullfud.calibration.axis.yaw";
         default -> "screen.fullfud.calibration.axis.roll";
      };
   }

   private void closeToParent() {
      this.parentScreen.persistWorkingCalibration();
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parentScreen);
      }
   }

   public void onClose() {
      this.closeToParent();
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private interface AxisFloatGetter {
      float get(int var1);
   }

   private interface AxisFloatSetter {
      void set(int var1, float var2);
   }

   private final class RateSlider extends AbstractSliderButton {
      private final String labelKey;
      private final float minValue;
      private final float maxValue;
      private final ControllerRatesScreen.AxisFloatGetter getter;
      private final ControllerRatesScreen.AxisFloatSetter setter;

      private RateSlider(
         int x,
         int y,
         int width,
         int height,
         String labelKey,
         float minValue,
         float maxValue,
         ControllerRatesScreen.AxisFloatGetter getter,
         ControllerRatesScreen.AxisFloatSetter setter
      ) {
         super(x, y, width, height, Component.empty(), 0.0);
         this.labelKey = labelKey;
         this.minValue = minValue;
         this.maxValue = maxValue;
         this.getter = getter;
         this.setter = setter;
         this.refreshFromSelectedAxis();
      }

      public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
         this.refreshFromSelectedAxis();
         ControllerUi.renderSlider(
            graphics, this.getX(), this.getY(), this.width, this.height, this.isHoveredOrFocused(), this.active, this.value, this.getMessage()
         );
      }

      protected void updateMessage() {
         float currentValue = this.currentValue();
         this.setMessage(Component.translatable(this.labelKey, new Object[]{String.format(Locale.ROOT, "%.2f", currentValue)}));
      }

      protected void applyValue() {
         float currentValue = this.currentValue();
         this.setter.set(ControllerRatesScreen.this.selectedAxis, currentValue);
         ControllerRatesScreen.this.parentScreen.persistWorkingCalibration();
      }

      private void refreshFromSelectedAxis() {
         float current = this.getter.get(ControllerRatesScreen.this.selectedAxis);
         this.value = (double)(current - this.minValue) / (this.maxValue - this.minValue);
         this.value = Mth.clamp(this.value, 0.0, 1.0);
         this.updateMessage();
      }

      private float currentValue() {
         return this.minValue + (float)this.value * (this.maxValue - this.minValue);
      }
   }
}
