package com.fullfud.fullfud.client.screen;

import com.fullfud.fullfud.common.entity.Geran5Entity;
import com.fullfud.fullfud.common.menu.Fp5MonitorMenu;
import com.fullfud.fullfud.core.network.FullfudNetwork;
import com.fullfud.fullfud.core.network.packet.Fp5LaunchPacket;
import com.fullfud.fullfud.core.network.packet.Fp5TargetPacket;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class Fp5MonitorScreen extends AbstractContainerScreen<Fp5MonitorMenu> {
   private static final int PANEL_WIDTH = 248;
   private static final int PANEL_HEIGHT = 178;
   private static final int PAD = 10;
   private static final int HEADER_Y = 4;
   private static final int HEADER_HEIGHT = 22;
   private static final int STATUS_Y = 32;
   private static final int STATUS_HEIGHT = 18;
   private static final int SECTION_Y = 58;
   private static final int ROWS_Y = 71;
   private static final int ROW_HEIGHT = 18;
   private static final int ROW_GAP = 6;
   private static final int CHIP_WIDTH = 18;
   private static final int FIELD_BOX_X = 32;
   private static final int FIELD_BOX_WIDTH = 206;
   private static final int FIELD_TEXT_INSET = 6;
   private static final int BUTTON_Y = 147;
   private static final int BUTTON_HEIGHT = 20;
   private static final int SHADOW_OFFSET = 3;
   private static final int OVERLAY_FILL = -1879048192;
   private static final int SHADOW_FILL = -1879048192;
   private static final int OUTLINE = -16119027;
   private static final int PANEL_FILL = -13947597;
   private static final int PANEL_LIGHT = -12631478;
   private static final int PANEL_DARK = -14803164;
   private static final int WELL_FILL = -15263716;
   private static final int WELL_DARK = -15921648;
   private static final int WELL_LIGHT = -13420995;
   private static final int CHIP_FILL = -12960443;
   private static final int CHIP_LIGHT = -11775911;
   private static final int CHIP_DARK = -14276563;
   private static final int TEXT_COLOR = -1;
   private static final int TEXT_MUTED = -5657162;
   private static final int TEXT_DISABLED = -9539206;
   private static final int DISABLED_FILL = -13092287;
   private static final int DISABLED_LIGHT = -12170927;
   private static final int DISABLED_DARK = -14276563;
   private static final int STATE_READY = -4602932;
   private static final int STATE_OK = -6367580;
   private static final int STATE_BAD = -2065541;
   private static final int STATE_FLIGHT = -2047126;
   private static final Fp5MonitorScreen.Palette FLAMINGO = new Fp5MonitorScreen.Palette(-4892050, -3374960, -9029562);
   private static final Fp5MonitorScreen.Palette GERAN = new Fp5MonitorScreen.Palette(-4687826, -3170978, -8959718);
   private static final int AXIS_X = -2061686;
   private static final int AXIS_Y = -6893668;
   private static final int AXIS_Z = -7359269;
   private EditBox xField;
   private EditBox yField;
   private EditBox zField;
   private Fp5MonitorScreen.PixelButton launchButton;
   private Fp5MonitorScreen.Palette accent = FLAMINGO;

   public Fp5MonitorScreen(Fp5MonitorMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title);
      this.imageWidth = 0;
      this.imageHeight = 0;
      this.titleLabelX = 0;
      this.titleLabelY = 0;
      this.inventoryLabelX = 0;
      this.inventoryLabelY = 0;
   }

   protected void init() {
      super.init();
      this.accent = this.isGeran() ? GERAN : FLAMINGO;
      int panelX = this.panelX();
      int panelY = this.panelY();
      this.xField = this.createField(panelX, rowY(panelY, 0), ((Fp5MonitorMenu)this.menu).getTargetPos().getX());
      this.yField = this.createField(panelX, rowY(panelY, 1), ((Fp5MonitorMenu)this.menu).getTargetPos().getY());
      this.zField = this.createField(panelX, rowY(panelY, 2), ((Fp5MonitorMenu)this.menu).getTargetPos().getZ());
      this.addRenderableWidget(this.xField);
      this.addRenderableWidget(this.yField);
      this.addRenderableWidget(this.zField);
      this.launchButton = (Fp5MonitorScreen.PixelButton)this.addRenderableWidget(
         new Fp5MonitorScreen.PixelButton(panelX + 10, panelY + 147, 228, 20, Component.translatable("screen.fullfud.fp5_monitor.launch"), this::launch)
      );
      this.setInitialFocus(this.xField);
      this.updateLaunchButton();
   }

   protected void containerTick() {
      super.containerTick();
      this.xField.tick();
      this.yField.tick();
      this.zField.tick();
      this.updateLaunchButton();
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      int panelX = this.panelX();
      int panelY = this.panelY();
      graphics.fill(0, 0, this.width, this.height, -1879048192);
      pixelShape(graphics, panelX + 3, panelY + 3, 248, 178, -1879048192);
      pixelBox(graphics, panelX, panelY, 248, 178, -13947597, -12631478, -14803164);
      this.renderHeader(graphics, panelX + 4, panelY + 4, 240);
      this.renderStatus(graphics, panelX + 10, panelY + 32, 228);
      this.renderSectionLabel(graphics, panelX + 10, panelY + 58, 228);
      this.renderCoordinateRow(graphics, panelX, rowY(panelY, 0), "screen.fullfud.fp5_monitor.coord_x", -2061686, this.xField);
      this.renderCoordinateRow(graphics, panelX, rowY(panelY, 1), "screen.fullfud.fp5_monitor.coord_y", -6893668, this.yField);
      this.renderCoordinateRow(graphics, panelX, rowY(panelY, 2), "screen.fullfud.fp5_monitor.coord_z", -7359269, this.zField);
      super.render(graphics, mouseX, mouseY, partialTick);
      this.renderTooltip(graphics, mouseX, mouseY);
   }

   protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
   }

   protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      int panelX = this.panelX();
      int panelY = this.panelY();
      EditBox[] fields = new EditBox[]{this.xField, this.yField, this.zField};

      for (int i = 0; i < fields.length; i++) {
         int boxX = panelX + 32;
         int boxY = rowY(panelY, i);
         boolean insideBox = mouseX >= boxX && mouseX < boxX + 206 && mouseY >= boxY && mouseY < boxY + 18;
         if (insideBox && !fields[i].isMouseOver(mouseX, mouseY)) {
            this.setFocused(fields[i]);
            fields[i].moveCursorToEnd();
            return true;
         }
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 257 && this.launchButton.active) {
         this.launch();
         return true;
      } else {
         return super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void onClose() {
      Integer x = this.parseField(this.xField);
      Integer y = this.parseField(this.yField);
      Integer z = this.parseField(this.zField);
      if (x != null && y != null && z != null && ((Fp5MonitorMenu)this.menu).getFlamingoId() != null && !((Fp5MonitorMenu)this.menu).isLaunched()) {
         FullfudNetwork.getChannel().sendToServer(new Fp5TargetPacket(((Fp5MonitorMenu)this.menu).getFlamingoId(), x, y, z));
      }

      super.onClose();
   }

   private void renderHeader(GuiGraphics graphics, int x, int y, int headerWidth) {
      pixelBox(graphics, x, y, headerWidth, 22, this.accent.fill(), this.accent.light(), this.accent.dark());
      int textX = x + 8;
      int maxWidth = x + headerWidth - 8 - textX;
      String titleText = this.title.getString().toUpperCase(Locale.ROOT);
      graphics.drawString(this.font, this.fit(titleText, maxWidth), textX, y + 7, -1, true);
   }

   private void renderStatus(GuiGraphics graphics, int x, int y, int boxWidth) {
      double targetDist = this.calculateTargetDistance();
      Component text;
      int color;
      if (((Fp5MonitorMenu)this.menu).isLaunched()) {
         text = Component.translatable("screen.fullfud.fp5_monitor.state_in_flight");
         color = -2047126;
      } else if (targetDist >= 0.0 && targetDist < 400.0) {
         text = Component.translatable("screen.fullfud.fp5_monitor.too_close", new Object[]{(int)Math.round(targetDist), (int)Math.round(400.0)});
         color = -2065541;
      } else if (targetDist >= 400.0) {
         text = Component.translatable("screen.fullfud.fp5_monitor.distance", new Object[]{(int)Math.round(targetDist)});
         color = -6367580;
      } else {
         text = Component.translatable("screen.fullfud.fp5_monitor.state_ready");
         color = -4602932;
      }

      this.pixelWell(graphics, x, y, boxWidth, 18, false);
      lamp(graphics, x + 6, y + 6, color);
      int textX = x + 18;
      graphics.drawString(this.font, this.fit(text.getString(), x + boxWidth - 6 - textX), textX, y + 5, color, true);
   }

   private void renderSectionLabel(GuiGraphics graphics, int x, int y, int sectionWidth) {
      String label = Component.translatable("screen.fullfud.fp5_monitor.target").getString().toUpperCase(Locale.ROOT);
      String fitted = this.fit(label, sectionWidth / 2);
      graphics.drawString(this.font, fitted, x, y, -5657162, true);
      int ruleStart = x + this.font.width(fitted) + 6;
      int ruleY = y + 3;

      for (int dotX = ruleStart; dotX + 2 <= x + sectionWidth; dotX += 4) {
         graphics.fill(dotX, ruleY, dotX + 2, ruleY + 2, -12631478);
      }
   }

   private void renderCoordinateRow(GuiGraphics graphics, int panelX, int y, String labelKey, int letterColor, EditBox field) {
      int chipX = panelX + 10;
      pixelBox(graphics, chipX, y, 18, 18, -12960443, -11775911, -14276563);
      Component label = Component.translatable(labelKey);
      graphics.drawString(this.font, label, chipX + (18 - this.font.width(label) + 1) / 2, y + 5, letterColor, true);
      int boxX = panelX + 32;
      this.pixelWell(graphics, boxX, y, 206, 18, field.isFocused());
      if (field.isFocused()) {
         int markX = boxX + 206 - 9;
         int markY = y + 6;
         graphics.fill(markX, markY, markX + 2, markY + 6, this.accent.light());
         graphics.fill(markX + 2, markY + 1, markX + 4, markY + 5, this.accent.light());
      }
   }

   private EditBox createField(int panelX, int rowY, int value) {
      EditBox field = new EditBox(this.font, panelX + 32 + 6, rowY + 5, 186, 9, Component.empty());
      field.setValue(Integer.toString(value));
      field.setMaxLength(12);
      field.setBordered(false);
      field.setTextColor(-1);
      field.setTextColorUneditable(-5657162);
      field.setFilter(text -> text.matches("-?\\d*"));
      field.setResponder(ignored -> this.updateLaunchButton());
      return field;
   }

   private boolean isGeran() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null) {
         Entity entity = minecraft.level.getEntity(((Fp5MonitorMenu)this.menu).getFlamingoEntityId());
         if (entity != null) {
            return entity instanceof Geran5Entity;
         }
      }

      return this.title.getContents() instanceof TranslatableContents contents && contents.getKey().contains("geran");
   }

   private double calculateTargetDistance() {
      Integer targetX = this.parseField(this.xField);
      Integer targetZ = this.parseField(this.zField);
      if (targetX != null && targetZ != null) {
         double dx = targetX.intValue() + 0.5 - ((Fp5MonitorMenu)this.menu).getFlamingoX();
         double dz = targetZ.intValue() + 0.5 - ((Fp5MonitorMenu)this.menu).getFlamingoZ();
         return Math.sqrt(dx * dx + dz * dz);
      } else {
         return -1.0;
      }
   }

   private boolean isTargetTooClose() {
      double dist = this.calculateTargetDistance();
      return dist >= 0.0 && dist < 400.0;
   }

   private void updateLaunchButton() {
      if (this.launchButton != null) {
         boolean coordsValid = this.parseField(this.xField) != null && this.parseField(this.yField) != null && this.parseField(this.zField) != null;
         this.launchButton.active = !((Fp5MonitorMenu)this.menu).isLaunched() && coordsValid && !this.isTargetTooClose();
      }
   }

   private void launch() {
      Integer targetX = this.parseField(this.xField);
      Integer targetY = this.parseField(this.yField);
      Integer targetZ = this.parseField(this.zField);
      if (targetX != null && targetY != null && targetZ != null && ((Fp5MonitorMenu)this.menu).getFlamingoId() != null) {
         FullfudNetwork.getChannel().sendToServer(new Fp5LaunchPacket(((Fp5MonitorMenu)this.menu).getFlamingoId(), targetX, targetY, targetZ));
         this.onClose();
      }
   }

   private Integer parseField(EditBox field) {
      if (field == null) {
         return null;
      } else {
         String text = field.getValue();
         if (text != null && !text.isBlank() && !"-".equals(text)) {
            try {
               return Mth.clamp(Integer.parseInt(text), -30000000, 30000000);
            } catch (NumberFormatException var4) {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   private String fit(String text, int maxWidth) {
      if (this.font.width(text) <= maxWidth) {
         return text;
      } else {
         String ellipsis = "...";
         return this.font.plainSubstrByWidth(text, Math.max(0, maxWidth - this.font.width("..."))) + "...";
      }
   }

   private static void pixelShape(GuiGraphics graphics, int x, int y, int w, int h, int color) {
      graphics.fill(x + 2, y, x + w - 2, y + h, color);
      graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
      graphics.fill(x, y + 2, x + w, y + h - 2, color);
   }

   private static void pixelBox(GuiGraphics graphics, int x, int y, int w, int h, int fill, int light, int dark) {
      pixelShape(graphics, x, y, w, h, -16119027);
      graphics.fill(x + 2, y + 1, x + w - 2, y + h - 1, fill);
      graphics.fill(x + 1, y + 2, x + w - 1, y + h - 2, fill);
      graphics.fill(x + 2, y + 1, x + w - 2, y + 2, light);
      graphics.fill(x + 1, y + 2, x + 2, y + h - 2, light);
      graphics.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, dark);
      graphics.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, dark);
      graphics.fill(x + 1, y + 1, x + 2, y + 2, -16119027);
      graphics.fill(x + w - 2, y + 1, x + w - 1, y + 2, -16119027);
      graphics.fill(x + 1, y + h - 2, x + 2, y + h - 1, -16119027);
      graphics.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, -16119027);
   }

   private void pixelWell(GuiGraphics graphics, int x, int y, int w, int h, boolean focused) {
      pixelBox(graphics, x, y, w, h, -15263716, -15921648, -13420995);
      if (focused) {
         graphics.fill(x + 2, y, x + w - 2, y + 1, this.accent.fill());
         graphics.fill(x + 2, y + h - 1, x + w - 2, y + h, this.accent.fill());
         graphics.fill(x, y + 2, x + 1, y + h - 2, this.accent.fill());
         graphics.fill(x + w - 1, y + 2, x + w, y + h - 2, this.accent.fill());
      }
   }

   private static void lamp(GuiGraphics graphics, int x, int y, int color) {
      pixelShape(graphics, x - 1, y - 1, 8, 8, -16119027);
      graphics.fill(x, y, x + 6, y + 6, color);
      graphics.fill(x + 1, y + 1, x + 3, y + 2, -1325400065);
      graphics.fill(x + 1, y + 2, x + 2, y + 3, -1325400065);
   }

   private static int rowY(int panelY, int row) {
      return panelY + 71 + row * 24;
   }

   private int panelX() {
      return (this.width - 248) / 2;
   }

   private int panelY() {
      return Math.max(2, (this.height - 178) / 2);
   }

   private record Palette(int fill, int light, int dark) {
   }

   private final class PixelButton extends AbstractWidget {
      private final Runnable onPress;

      private PixelButton(int x, int y, int width, int height, Component message, Runnable onPress) {
         super(x, y, width, height, message);
         this.onPress = onPress;
      }

      public void onClick(double mouseX, double mouseY) {
         if (this.active) {
            this.onPress.run();
         }
      }

      protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
         boolean hovered = this.active && this.isHoveredOrFocused();
         int fill;
         int light;
         int dark;
         int textColor;
         if (!this.active) {
            fill = -13092287;
            light = -12170927;
            dark = -14276563;
            textColor = -9539206;
         } else if (hovered) {
            fill = Fp5MonitorScreen.this.accent.light();
            light = Fp5MonitorScreen.this.accent.light();
            dark = Fp5MonitorScreen.this.accent.fill();
            textColor = -1;
         } else {
            fill = Fp5MonitorScreen.this.accent.fill();
            light = Fp5MonitorScreen.this.accent.light();
            dark = Fp5MonitorScreen.this.accent.dark();
            textColor = -1;
         }

         int press = hovered ? 1 : 0;
         Fp5MonitorScreen.pixelShape(
            graphics,
            this.getX() + 1,
            this.getY() + 2,
            this.width,
            this.height - 1,
            this.active ? Fp5MonitorScreen.this.accent.dark() : -14276563
         );
         Fp5MonitorScreen.pixelBox(graphics, this.getX(), this.getY() + press, this.width, this.height - 1, fill, light, dark);
         Font currentFont = Minecraft.getInstance().font;
         String label = this.getMessage().getString().toUpperCase(Locale.ROOT);
         String arrowed = this.active ? "> " + label + " <" : label;
         String text = currentFont.width(arrowed) <= this.width - 12 ? arrowed : Fp5MonitorScreen.this.fit(label, this.width - 12);
         int textX = this.getX() + (this.width - currentFont.width(text)) / 2;
         int textY = this.getY() + press + (this.height - 1 - 8) / 2;
         graphics.drawString(currentFont, text, textX, textY, textColor, true);
      }

      protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
         this.defaultButtonNarrationText(narrationElementOutput);
      }

      public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
         if (!this.active || !this.visible) {
            return false;
         } else if (keyCode != 257 && keyCode != 32) {
            return super.keyPressed(keyCode, scanCode, modifiers);
         } else {
            this.onPress.run();
            return true;
         }
      }
   }
}
