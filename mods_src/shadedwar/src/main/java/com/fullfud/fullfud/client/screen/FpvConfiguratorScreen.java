package com.fullfud.fullfud.client.screen;

import com.fullfud.fullfud.common.entity.drone.FpvDroneConfig;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.UpdateFpvDroneConfigPacket;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class FpvConfiguratorScreen extends Screen {
   private static final int MAX_CONTENT_WIDTH = 760;
   private static final int SCREEN_MARGIN = 24;
   private static final int PANEL_TOP = 44;
   private static final int PANEL_PADDING = 14;
   private static final int COLUMN_GAP = 16;
   private static final int TOP_PANEL_HEIGHT = 330;
   private static final int RIGHT_PANEL_HEIGHT = 268;
   private static final int PRESET_PANEL_HEIGHT = 54;
   private static final int CHART_HEIGHT = 128;
   private static final int ROW_HEIGHT = 20;
   private static final int ROW_GAP = 8;
   private final UUID droneId;
   private final FpvDroneConfig workingConfig;
   private FpvHudButton yawButton;
   private FpvHudButton pitchButton;
   private FpvHudButton rollButton;
   private FpvHudButton mode3dButton;
   private EditBox droneNameField;
   private int selectedAxis = 3;
   private boolean dirty;

   public FpvConfiguratorScreen(UUID droneId, FpvDroneConfig config) {
      super(Component.translatable("screen.fullfud.fpv_configurator.title"));
      this.droneId = droneId;
      this.workingConfig = config == null ? FpvDroneConfig.defaults() : config.copy();
   }

   protected void init() {
      FpvConfiguratorScreen.Layout layout = this.layout();
      int left = layout.leftInnerX();
      int right = layout.rightInnerX();
      int innerWidth = layout.innerWidth();
      int tabGap = 6;
      int tabWidth = (innerWidth - 12) / 3;
      int tabY = layout.top() + 32;
      this.yawButton = (FpvHudButton)this.addRenderableWidget(
         new FpvHudButton(left, tabY, tabWidth, 20, Component.translatable("screen.fullfud.fpv_configurator.rates.yaw"), () -> this.selectedAxis = 1)
      );
      this.pitchButton = (FpvHudButton)this.addRenderableWidget(
         new FpvHudButton(
            left + tabWidth + 6, tabY, tabWidth, 20, Component.translatable("screen.fullfud.fpv_configurator.rates.pitch"), () -> this.selectedAxis = 2
         )
      );
      this.rollButton = (FpvHudButton)this.addRenderableWidget(
         new FpvHudButton(
            left + (tabWidth + 6) * 2,
            tabY,
            innerWidth - (tabWidth + 6) * 2,
            20,
            Component.translatable("screen.fullfud.fpv_configurator.rates.roll"),
            () -> this.selectedAxis = 3
         )
      );
      this.addRenderableWidget(
         new FpvConfiguratorScreen.AxisSlider(
            left,
            layout.top() + 66,
            innerWidth,
            20,
            "screen.fullfud.fpv_configurator.rate",
            0.0F,
            2.55F,
            this.workingConfig::getRcRate,
            this.workingConfig::setRcRate
         )
      );
      this.addRenderableWidget(
         new FpvConfiguratorScreen.AxisSlider(
            left,
            layout.top() + 66 + 20 + 8,
            innerWidth,
            20,
            "screen.fullfud.fpv_configurator.super",
            0.0F,
            1.0F,
            this.workingConfig::getSuperRate,
            this.workingConfig::setSuperRate
         )
      );
      this.addRenderableWidget(
         new FpvConfiguratorScreen.AxisSlider(
            left,
            layout.top() + 66 + 56,
            innerWidth,
            20,
            "screen.fullfud.fpv_configurator.expo",
            0.0F,
            1.0F,
            this.workingConfig::getExpo,
            this.workingConfig::setExpo
         )
      );
      this.addRenderableWidget(
         new FpvConfiguratorScreen.PhysicsSlider(
            right,
            layout.top() + 36,
            innerWidth,
            20,
            "screen.fullfud.fpv_configurator.motor_kv",
            500.0F,
            30000.0F,
            this.workingConfig::getMotorKv,
            this.workingConfig::setMotorKv
         )
      );
      this.addRenderableWidget(
         new FpvConfiguratorScreen.PhysicsSlider(
            right,
            layout.top() + 36 + 20 + 8,
            innerWidth,
            20,
            "screen.fullfud.fpv_configurator.prop_diameter",
            1.0F,
            12.0F,
            this.workingConfig::getPropDiameterInch,
            this.workingConfig::setPropDiameterInch
         )
      );
      this.addRenderableWidget(
         new FpvConfiguratorScreen.PhysicsSlider(
            right,
            layout.top() + 36 + 56,
            innerWidth,
            20,
            "screen.fullfud.fpv_configurator.prop_pitch",
            0.8F,
            8.0F,
            this.workingConfig::getPropPitchInch,
            this.workingConfig::setPropPitchInch
         )
      );
      this.addRenderableWidget(
         new FpvConfiguratorScreen.PhysicsSlider(
            right,
            layout.top() + 36 + 84,
            innerWidth,
            20,
            "screen.fullfud.fpv_configurator.drag",
            0.5F,
            2.0F,
            this.workingConfig::getDragCoefficient,
            this.workingConfig::setDragCoefficient
         )
      );
      this.addRenderableWidget(
         new FpvConfiguratorScreen.PhysicsSlider(
            right,
            layout.top() + 36 + 112,
            innerWidth,
            20,
            "screen.fullfud.fpv_configurator.thrust",
            0.5F,
            2.0F,
            this.workingConfig::getThrustMultiplier,
            this.workingConfig::setThrustMultiplier
         )
      );
      this.mode3dButton = (FpvHudButton)this.addRenderableWidget(new FpvHudButton(right, layout.top() + 180, innerWidth, 20, Component.empty(), () -> {
         this.workingConfig.setFlightMode3d(!this.workingConfig.isFlightMode3d());
         this.dirty = true;
         this.updateMode3dLabel();
      }));
      this.droneNameField = (EditBox)this.addRenderableWidget(
         new EditBox(this.font, right + 8, layout.nameFieldY() + 5, innerWidth - 16, 14, Component.translatable("screen.fullfud.fpv_configurator.drone_name"))
      );
      this.droneNameField.setMaxLength(20);
      this.droneNameField.setValue(this.workingConfig.getDroneName());
      this.droneNameField.setBordered(false);
      this.droneNameField.setTextColor(15199734);
      this.droneNameField.setTextColorUneditable(10135738);
      this.droneNameField.setResponder(value -> {
         this.workingConfig.setDroneName(value);
         this.dirty = true;
      });
      int presetX = layout.presetInnerX();
      int presetY = layout.presetButtonY();
      int presetWidth = layout.presetButtonWidth();
      int presetGap = layout.presetGap();
      this.addRenderableWidget(new FpvHudButton(presetX, presetY, presetWidth, 20, Component.translatable("screen.fullfud.fpv_configurator.turn_preset.slow"), () -> {
         this.workingConfig.applyTurnPresetSlow();
         this.dirty = true;
      }));
      this.addRenderableWidget(
         new FpvHudButton(
            presetX + presetWidth + presetGap, presetY, presetWidth, 20, Component.translatable("screen.fullfud.fpv_configurator.turn_preset.balanced"), () -> {
               this.workingConfig.applyTurnPresetBalanced();
               this.dirty = true;
            }
         )
      );
      this.addRenderableWidget(
         new FpvHudButton(
            presetX + (presetWidth + presetGap) * 2, presetY, presetWidth, 20, Component.translatable("screen.fullfud.fpv_configurator.turn_preset.fast"), () -> {
               this.workingConfig.applyTurnPresetFast();
               this.dirty = true;
            }
         )
      );
      this.addRenderableWidget(
         new FpvHudButton(
            presetX + (presetWidth + presetGap) * 3,
            presetY,
            layout.lastPresetButtonWidth(),
            20,
            Component.translatable("screen.fullfud.fpv_configurator.turn_preset.extreme"),
            () -> {
               this.workingConfig.applyTurnPresetExtreme();
               this.dirty = true;
            }
         )
      );
      this.addRenderableWidget(new FpvHudButton(this.width / 2 - 50, layout.doneY(), 100, 20, Component.translatable("gui.done"), this::saveAndClose));
      this.updateMode3dLabel();
      this.updateAxisButtons();
      this.setInitialFocus(this.droneNameField);
   }

   public void tick() {
      super.tick();
      this.updateAxisButtons();
      this.updateMode3dLabel();
   }

   private void updateAxisButtons() {
      if (this.yawButton != null) {
         this.yawButton.setSelected(this.selectedAxis == 1);
         this.pitchButton.setSelected(this.selectedAxis == 2);
         this.rollButton.setSelected(this.selectedAxis == 3);
      }
   }

   private void updateMode3dLabel() {
      if (this.mode3dButton != null) {
         this.mode3dButton.setSelected(this.workingConfig.isFlightMode3d());
         this.mode3dButton
            .setMessage(
               Component.translatable(
                  "screen.fullfud.fpv_configurator.flight_mode_3d",
                  new Object[]{
                     Component.translatable(
                        this.workingConfig.isFlightMode3d() ? "screen.fullfud.fpv_configurator.state.on" : "screen.fullfud.fpv_configurator.state.off"
                     )
                  }
               )
            );
      }
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      FpvConfiguratorScreen.Layout layout = this.layout();
      int left = layout.leftInnerX();
      int right = layout.rightInnerX();
      int innerWidth = layout.innerWidth();
      FpvHudUi.renderBackdrop(graphics, this.width, this.height);
      FpvHudUi.renderPanel(graphics, layout.leftPanelX(), layout.top(), layout.columnWidth(), layout.leftPanelHeight());
      FpvHudUi.renderPanel(graphics, layout.rightPanelX(), layout.top(), layout.columnWidth(), 268);
      FpvHudUi.renderPanel(graphics, layout.leftPanelX(), layout.presetY(), layout.contentWidth(), 54);
      FpvHudUi.renderPanel(graphics, right, layout.nameFieldY(), innerWidth, 22);
      graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 15199734);
      FpvHudUi.drawMutedCentered(graphics, this.font, Component.translatable("screen.fullfud.fpv_configurator.subtitle"), this.width / 2, 30);
      FpvHudUi.renderSectionHeader(graphics, this.font, Component.translatable("screen.fullfud.fpv_configurator.rates"), left, layout.top() + 12, innerWidth);
      FpvHudUi.renderSectionHeader(
         graphics, this.font, Component.translatable("screen.fullfud.fpv_configurator.physics"), right, layout.top() + 12, innerWidth
      );
      FpvHudUi.renderSectionHeader(
         graphics, this.font, Component.translatable("screen.fullfud.fpv_configurator.chart"), left, layout.chartHeaderY(), innerWidth
      );
      graphics.drawString(this.font, Component.translatable("screen.fullfud.fpv_configurator.drone_name"), right, layout.nameLabelY(), 15199734);
      graphics.drawString(
         this.font, Component.translatable("screen.fullfud.fpv_configurator.turn_presets"), layout.presetInnerX(), layout.presetY() + 9, 10275071
      );
      this.renderRateChart(graphics, layout.chartX(), layout.chartY(), layout.chartWidth(), layout.chartHeight());
      Component liveInput = Component.translatable(
         "screen.fullfud.fpv_configurator.live_input",
         new Object[]{
            Component.translatable(this.axisTitleKey(this.selectedAxis)),
            String.format(
               Locale.ROOT,
               "%.0f",
               FpvDroneConfig.shapeRate(
                  1.0F,
                  this.workingConfig.getRcRate(this.selectedAxis),
                  this.workingConfig.getSuperRate(this.selectedAxis),
                  this.workingConfig.getExpo(this.selectedAxis)
               )
            )
         }
      );
      graphics.drawString(this.font, FpvHudUi.fitText(this.font, liveInput, innerWidth), left, layout.chartY() + layout.chartHeight() + 8, 10135738);
      super.render(graphics, mouseX, mouseY, partialTick);
   }

   private void renderRateChart(GuiGraphics graphics, int x, int y, int chartWidth, int chartHeight) {
      graphics.fill(x, y, x + chartWidth, y + chartHeight, -871492838);
      graphics.fill(x, y + chartHeight / 2, x + chartWidth, y + chartHeight / 2 + 1, 1715951210);
      graphics.fill(x + chartWidth / 2, y, x + chartWidth / 2 + 1, y + chartHeight, 860313194);
      graphics.fill(x, y, x + 1, y + chartHeight, 1715951210);
      graphics.fill(x + chartWidth - 1, y, x + chartWidth, y + chartHeight, 1715951210);
      graphics.fill(x, y, x + chartWidth, y + 1, 1715951210);
      graphics.fill(x, y + chartHeight - 1, x + chartWidth, y + chartHeight, 1715951210);
      float maxDeg = Math.max(
         1.0F,
         FpvDroneConfig.shapeRate(
            1.0F,
            this.workingConfig.getRcRate(this.selectedAxis),
            this.workingConfig.getSuperRate(this.selectedAxis),
            this.workingConfig.getExpo(this.selectedAxis)
         )
      );
      int previousX = x;
      int previousY = this.mapRateToChartY(
         y,
         chartHeight,
         maxDeg,
         FpvDroneConfig.shapeRate(
            -1.0F,
            this.workingConfig.getRcRate(this.selectedAxis),
            this.workingConfig.getSuperRate(this.selectedAxis),
            this.workingConfig.getExpo(this.selectedAxis)
         )
      );

      for (int i = 1; i <= chartWidth - 1; i++) {
         float input = (float)i / (chartWidth - 1) * 2.0F - 1.0F;
         float rate = FpvDroneConfig.shapeRate(
            input,
            this.workingConfig.getRcRate(this.selectedAxis),
            this.workingConfig.getSuperRate(this.selectedAxis),
            this.workingConfig.getExpo(this.selectedAxis)
         );
         int currentX = x + i;
         int currentY = this.mapRateToChartY(y, chartHeight, maxDeg, rate);
         this.drawLine(graphics, previousX, previousY, currentX, currentY, -9587969);
         previousX = currentX;
         previousY = currentY;
      }
   }

   private int mapRateToChartY(int chartY, int chartHeight, float maxDeg, float rate) {
      float normalized = 1.0F - (rate / maxDeg + 1.0F) * 0.5F;
      return chartY + Math.round(Mth.clamp(normalized, 0.0F, 1.0F) * (chartHeight - 1));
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
         case 1 -> "screen.fullfud.fpv_configurator.rates.yaw";
         case 2 -> "screen.fullfud.fpv_configurator.rates.pitch";
         default -> "screen.fullfud.fpv_configurator.rates.roll";
      };
   }

   private void saveAndClose() {
      this.workingConfig.setDroneName(this.droneNameField.getValue());
      if (this.dirty && this.droneId != null) {
         FullfudNetwork.getChannel().sendToServer(new UpdateFpvDroneConfigPacket(this.droneId, this.workingConfig.save()));
      }

      if (this.minecraft != null) {
         this.minecraft.setScreen(null);
      }
   }

   public void onClose() {
      this.saveAndClose();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private FpvConfiguratorScreen.Layout layout() {
      int contentWidth = Math.min(760, Math.max(360, this.width - 48));
      int columnGap = Math.min(16, Math.max(8, contentWidth / 48));
      int columnWidth = (contentWidth - columnGap) / 2;
      int leftPanelX = (this.width - contentWidth) / 2;
      int rightPanelX = leftPanelX + columnWidth + columnGap;
      int leftPanelHeight = Math.min(330, Math.max(286, this.height - 140));
      int chartHeight = Math.min(128, Math.max(84, leftPanelHeight - 202));
      int topPanelsBottom = 44 + Math.max(leftPanelHeight, 268);
      int presetY = Math.max(topPanelsBottom + 12, this.height - 54 - 34);
      int doneY = Math.min(this.height - 20 - 8, presetY + 54 + 8);
      return new FpvConfiguratorScreen.Layout(contentWidth, columnWidth, leftPanelX, rightPanelX, 44, leftPanelHeight, chartHeight, presetY, doneY);
   }

   private interface AxisFloatGetter {
      float get(int var1);
   }

   private interface AxisFloatSetter {
      void set(int var1, float var2);
   }

   private final class AxisSlider extends AbstractSliderButton {
      private final String labelKey;
      private final float minValue;
      private final float maxValue;
      private final FpvConfiguratorScreen.AxisFloatGetter getter;
      private final FpvConfiguratorScreen.AxisFloatSetter setter;

      private AxisSlider(
         int x,
         int y,
         int width,
         int height,
         String labelKey,
         float minValue,
         float maxValue,
         FpvConfiguratorScreen.AxisFloatGetter getter,
         FpvConfiguratorScreen.AxisFloatSetter setter
      ) {
         super(x, y, width, height, Component.empty(), 0.0);
         this.labelKey = labelKey;
         this.minValue = minValue;
         this.maxValue = maxValue;
         this.getter = getter;
         this.setter = setter;
         this.refresh();
      }

      public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
         this.refresh();
         FpvHudUi.renderSlider(
            graphics, this.getX(), this.getY(), this.width, this.height, this.isHoveredOrFocused(), this.active, this.value, this.getMessage()
         );
      }

      protected void updateMessage() {
         this.setMessage(Component.translatable(this.labelKey, new Object[]{String.format(Locale.ROOT, "%.2f", this.currentValue())}));
      }

      protected void applyValue() {
         this.setter.set(FpvConfiguratorScreen.this.selectedAxis, this.currentValue());
         FpvConfiguratorScreen.this.dirty = true;
      }

      private void refresh() {
         float current = this.getter.get(FpvConfiguratorScreen.this.selectedAxis);
         this.value = Mth.clamp((double)(current - this.minValue) / (this.maxValue - this.minValue), 0.0, 1.0);
         this.updateMessage();
      }

      private float currentValue() {
         return this.minValue + (float)this.value * (this.maxValue - this.minValue);
      }
   }

   private interface FloatGetter {
      float get();
   }

   private interface FloatSetter {
      void set(float var1);
   }

   private record Layout(
      int contentWidth, int columnWidth, int leftPanelX, int rightPanelX, int top, int leftPanelHeight, int chartHeight, int presetY, int doneY
   ) {
      private int innerWidth() {
         return this.columnWidth - 28;
      }

      private int leftInnerX() {
         return this.leftPanelX + 14;
      }

      private int rightInnerX() {
         return this.rightPanelX + 14;
      }

      private int chartHeaderY() {
         return this.top + 156;
      }

      private int chartX() {
         return this.leftInnerX();
      }

      private int chartY() {
         return this.top + 174;
      }

      private int chartWidth() {
         return this.innerWidth();
      }

      private int nameLabelY() {
         return this.top + 214;
      }

      private int nameFieldY() {
         return this.top + 230;
      }

      private int presetInnerX() {
         return this.leftPanelX + 14;
      }

      private int presetInnerWidth() {
         return this.contentWidth - 28;
      }

      private int presetGap() {
         return 10;
      }

      private int presetButtonY() {
         return this.presetY + 25;
      }

      private int presetButtonWidth() {
         return (this.presetInnerWidth() - this.presetGap() * 3) / 4;
      }

      private int lastPresetButtonWidth() {
         return this.presetInnerWidth() - (this.presetButtonWidth() + this.presetGap()) * 3;
      }
   }

   private final class PhysicsSlider extends AbstractSliderButton {
      private final String labelKey;
      private final float minValue;
      private final float maxValue;
      private final FpvConfiguratorScreen.FloatGetter getter;
      private final FpvConfiguratorScreen.FloatSetter setter;

      private PhysicsSlider(
         int x,
         int y,
         int width,
         int height,
         String labelKey,
         float minValue,
         float maxValue,
         FpvConfiguratorScreen.FloatGetter getter,
         FpvConfiguratorScreen.FloatSetter setter
      ) {
         super(x, y, width, height, Component.empty(), 0.0);
         this.labelKey = labelKey;
         this.minValue = minValue;
         this.maxValue = maxValue;
         this.getter = getter;
         this.setter = setter;
         this.refresh();
      }

      public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
         this.refresh();
         FpvHudUi.renderSlider(
            graphics, this.getX(), this.getY(), this.width, this.height, this.isHoveredOrFocused(), this.active, this.value, this.getMessage()
         );
      }

      protected void updateMessage() {
         this.setMessage(Component.translatable(this.labelKey, new Object[]{String.format(Locale.ROOT, "%.2f", this.currentValue())}));
      }

      protected void applyValue() {
         this.setter.set(this.currentValue());
         FpvConfiguratorScreen.this.dirty = true;
      }

      private void refresh() {
         float current = this.getter.get();
         this.value = Mth.clamp((double)(current - this.minValue) / (this.maxValue - this.minValue), 0.0, 1.0);
         this.updateMessage();
      }

      private float currentValue() {
         return this.minValue + (float)this.value * (this.maxValue - this.minValue);
      }
   }
}
