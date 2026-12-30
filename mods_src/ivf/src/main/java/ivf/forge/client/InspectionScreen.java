package ivf.forge.client;

import ivf.forge.vehicle.InspectionNetwork;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class InspectionScreen extends Screen {
   InspectionNetwork.View data;
   final InspectionRenderer renderer = new InspectionRenderer();
   private HumveeDamage.Part selected;
   private int x;
   private int y;
   private int w;
   private int h;
   private int previousMouseX = Integer.MIN_VALUE;
   private int previousMouseY = Integer.MIN_VALUE;

   InspectionScreen(InspectionNetwork.View data) {
      super(Component.translatable("screen.ivf.inspection"));
      this.data = data;
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void render(GuiGraphics g, int mx, int my, float partial) {
      this.renderBackground(g);
      this.w = Math.min(340, this.width - 24);
      this.h = Math.min(228, this.height - 24);
      this.x = (this.width - this.w) / 2;
      this.y = (this.height - this.h) / 2;
      DashboardStyle.plate(g, this.x, this.y, this.w, this.h, 4, true);
      if (mx != this.previousMouseX || my != this.previousMouseY) {
         HumveeDamage.Part hovered = this.renderer.hovered(mx, my);
         if (hovered != null) {
            this.selected = hovered;
         }

         this.previousMouseX = mx;
         this.previousMouseY = my;
      }

      this.renderer
         .render(g, this.x + 6, this.y + 6, this.w - 12, this.h - 30, this.data, InspectionClient.live(this.data.state().uuid()), this.selected, List.of(), 0.0);
      DashboardStyle.plate(g, this.x + this.w - 30, this.y + this.h - 24, 20, 18, 2, -11908534, -13619152, -12698050, -14277082, false);
      InspectionClient.wrench(g, this.x + this.w - 26, this.y + this.h - 21, this.repairable() ? -1776412 : -7368817);
      if (this.repairable()) {
         int cost = (this.data.damage().broken() & this.selected.bit()) != 0 ? 6 : 2;

         for (int i = 0; i < cost; i++) {
            g.renderItem(new ItemStack(Items.IRON_INGOT), this.x + 8 + i * 17, this.y + this.h - 23);
         }
      }
   }

   public boolean mouseClicked(double mx, double my, int button) {
      if (button == 0
         && mx >= this.x + this.w - 30
         && mx <= this.x + this.w - 10
         && my >= this.y + this.h - 24
         && my <= this.y + this.h - 6
         && this.repairable()) {
         InspectionClient.selectRepair(this.data.state().uuid(), this.selected);
         this.onClose();
         return true;
      } else if (button == 1 && this.repairable()) {
         InspectionClient.selectRepair(this.data.state().uuid(), this.selected);
         this.onClose();
         return true;
      } else {
         return super.mouseClicked(mx, my, button);
      }
   }

   public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
      if (button == 0) {
         this.renderer.rotate(dx, dy);
         return true;
      } else {
         return super.mouseDragged(mx, my, button, dx, dy);
      }
   }

   public boolean mouseScrolled(double mx, double my, double delta) {
      this.renderer.zoom(delta);
      return true;
   }

   private boolean repairable() {
      return this.selected != null
         && (
            (this.data.damage().broken() & this.selected.bit()) != 0
               || (this.data.damage().punctured() & this.selected.bit()) != 0
               || this.data.damage().energy()[this.selected.ordinal()] > 0.0
         );
   }

   public boolean keyPressed(int key, int scan, int modifiers) {
      if (key == 263 || key == 262) {
         this.renderer.rotate(key == 263 ? -12.0 : 12.0, 0.0);
         return true;
      } else if (key == 265 || key == 264) {
         this.renderer.rotate(0.0, key == 265 ? -12.0 : 12.0);
         return true;
      } else if (key == 258) {
         List<HumveeDamage.Part> parts = Arrays.stream(HumveeDamage.Part.values())
            .filter(p -> HumveeInspectionLayout.anchor(this.data.state().variant(), p) != null)
            .toList();
         int index = this.selected == null ? -1 : parts.indexOf(this.selected);
         this.selected = parts.get((index + 1) % parts.size());
         this.MinecraftNarration(this.selected);
         return true;
      } else if (key == 257 && this.repairable()) {
         InspectionClient.selectRepair(this.data.state().uuid(), this.selected);
         this.onClose();
         return true;
      } else {
         return super.keyPressed(key, scan, modifiers);
      }
   }

   private void MinecraftNarration(HumveeDamage.Part part) {
      this.minecraft.getNarrator().sayNow(Component.translatable("part.ivf." + part.id));
   }

   public void removed() {
      this.renderer.close();
   }
}
