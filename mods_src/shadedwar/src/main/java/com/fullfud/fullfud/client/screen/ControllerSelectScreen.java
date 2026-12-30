package com.fullfud.fullfud.client.screen;

import com.fullfud.fullfud.client.input.FpvControllerInput;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

public final class ControllerSelectScreen extends ControllerScreen {
   private final ControllerCalibrationScreen parentScreen;
   private List<FpvControllerInput.ConnectedController> controllers = List.of();
   private int firstDevice;
   private int refreshTicks;
   private static final int VISIBLE_DEVICES = 8;

   public ControllerSelectScreen(ControllerCalibrationScreen parentScreen) {
      super(Component.translatable("screen.fullfud.calibration.controller.title"));
      this.parentScreen = parentScreen;
   }

   @Override
   protected void initController() {
      this.controllers = FpvControllerInput.listConnectedControllers();
      this.firstDevice = Math.min(this.firstDevice, Math.max(0, this.controllers.size() - 8));
      int left = this.width / 2 - 190;
      int top = (this.height - 286) / 2;

      for (int i = this.firstDevice; i < Math.min(this.controllers.size(), this.firstDevice + 8); i++) {
         FpvControllerInput.ConnectedController device = this.controllers.get(i);
         ControllerButton button = (ControllerButton)this.addRenderableWidget(
            new ControllerButton(left + 12, top + 64 + (i - this.firstDevice) * 23, 356, 20, Component.literal(device.name()), () -> this.choose(device))
         );
         boolean selected = !this.parentScreen.getSelectedControllerGuid().isBlank()
            ? device.guid().equalsIgnoreCase(this.parentScreen.getSelectedControllerGuid())
            : device.name().equalsIgnoreCase(this.parentScreen.getSelectedControllerName());
         button.setSelected(selected);
         button.setTooltip(
            Tooltip.create(Component.translatable("screen.fullfud.controller.device_channels", new Object[]{device.axisCount(), device.buttonCount()}))
         );
      }

      this.addRenderableWidget(new ControllerButton(left + 256, top + 258, 112, 20, Component.translatable("gui.back"), this::onClose));
   }

   public void tick() {
      if (++this.refreshTicks >= 10) {
         this.refreshTicks = 0;
         if (!FpvControllerInput.listConnectedControllers().equals(this.controllers)) {
            this.rebuildDevices();
         }
      }
   }

   private void rebuildDevices() {
      this.setFocused(null);
      this.clearWidgets();
      this.initController();
   }

   @Override
   public boolean mouseScrolled(double x, double y, double amount) {
      int next = Math.max(0, Math.min(Math.max(0, this.controllers.size() - 8), this.firstDevice - (int)Math.signum(amount)));
      if (next == this.firstDevice) {
         return super.mouseScrolled(x, y, amount);
      } else {
         this.firstDevice = next;
         this.rebuildDevices();
         return true;
      }
   }

   private void choose(FpvControllerInput.ConnectedController controller) {
      this.parentScreen.handleControllerChosen(controller);
      if (this.minecraft != null && this.minecraft.screen == this) {
         this.minecraft.setScreen(this.parentScreen);
      }
   }

   @Override
   protected void renderController(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      int left = this.width / 2 - 190;
      int top = (this.height - 286) / 2;
      ControllerUi.renderBackdrop(g, this.width, this.height);
      ControllerUi.renderPanel(g, left, top, 380, 286);
      ControllerUi.header(g, this.font, this.title, left, top, 380);
      if (this.controllers.isEmpty()) {
         ControllerUi.paragraph(g, this.font, Component.translatable("screen.fullfud.controller.connect_hint"), left + 12, top + 64, 356);
      } else {
         ControllerUi.text(
            g,
            this.font,
            Component.translatable("screen.fullfud.controller.device_count", new Object[]{this.controllers.size()}),
            left + 12,
            top + 44,
            356,
            -6051665
         );
      }

      if (this.controllers.size() > 8) {
         int track = 181;
         int thumb = Math.max(12, track * 8 / this.controllers.size());
         int y = top + 64 + (track - thumb) * this.firstDevice / (this.controllers.size() - 8);
         g.fill(left + 373, top + 64, left + 375, top + 64 + track, 687865855);
         g.fill(left + 373, y, left + 375, y + thumb, -6051665);
      }

      this.renderControls(g, mouseX, mouseY, partialTick);
   }

   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parentScreen);
      }
   }
}
