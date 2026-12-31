package ru.frontpole.salut.client;

import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.ui.UiFont;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.MinecraftForge;
import ru.frontpole.salut.Net;
import ru.frontpole.salut.Salut;

final class SantaButton {
   private static SantaButton.Overlay overlay;
   private static ShopWindow shop;
   private static long last;
   private static boolean failed;

   static void init() {
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.Render.Post e) -> {
         if (!failed && e.getScreen().getClass().getName().equals("com.flpv.client.gui.FLPVSantaScreen")) {
            try {
               if (overlay == null) {
                  overlay = new SantaButton.Overlay();
               }

               long now = System.nanoTime();
               float dt = Math.min(0.1F, (float)(now - last) / 1.0E9F);
               last = now;
               AppHostScreen.draw(overlay, e.getGuiGraphics(), (double)e.getMouseX(), (double)e.getMouseY(), dt);
            } catch (Throwable var4) {
               failed = true;
               Salut.LOG.error("[Salut] кнопка у Деда Мороза не рисуется", var4);
            }
         }
      });
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.MouseButtonPressed.Pre e) -> {
         if (!failed && overlay != null && e.getScreen().getClass().getName().equals("com.flpv.client.gui.FLPVSantaScreen") && e.getButton() == 0) {
            if (overlay.hovered) {
               e.setCanceled(true);
               Net.up(1, new CompoundTag());
            }
         }
      });
   }

   static void shop(CompoundTag t) {
      Minecraft mc = Minecraft.getInstance();
      if (t.getBoolean("Open")) {
         mc.setScreen(new AppHostScreen(Component.literal("Фейерверки"), c -> shop = new ShopWindow(c)));
      }

      if (shop != null) {
         shop.state(t);
      }
   }

   private static final class Overlay extends AppWindow {
      boolean hovered;

      Overlay() {
         super(() -> {
         });
         this.showAtOnce();
      }

      protected float designHeight() {
         return 720.0F;
      }

      protected void draw() {
         UiFont.enterCaps();
         float w = 380.0F;
         float h = 38.0F;
         float a = (this.W - w) / 2.0F;
         float b = 6.0F;
         this.hovered = this.over(a, b, a + w, b + h);
         float k = 0.5F + 0.5F * (float)Math.sin(this.time * 3.0);
         this.fill(a, b, a + w, b + h, this.hovered ? -990520 : -2307672);
         this.outline(a - 2.0F, b - 2.0F, a + w + 2.0F, b + h + 2.0F, 2.0F, mix(-998837, -1096636, k));
         this.textMid("Фейерверки и петарды", a + w / 2.0F, b + h / 2.0F, 20.0F, -15068147, 1);
         UiFont.exitCaps();
      }
   }
}
