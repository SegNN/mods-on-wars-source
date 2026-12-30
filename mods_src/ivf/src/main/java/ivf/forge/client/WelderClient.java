package ivf.forge.client;

import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.launcher.Zu23Entity;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.Welder;
import ivf.forge.vehicle.WelderService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

public final class WelderClient {
   private static WelderService.Status status = new WelderService.Status(-1, "", 0.0F, 0);
   private static long statusAt;
   private static boolean sentDown;
   private static int ticks;
   private static boolean registered;

   private WelderClient() {
   }

   static void register() {
      if (!registered) {
         registered = true;
         WelderService.clientReceiver = s -> {
            status = s;
            statusAt = System.nanoTime();
         };
         IEventBus bus = MinecraftForge.EVENT_BUS;
         bus.addListener(EventPriority.HIGHEST, WelderClient::use);
         bus.addListener(WelderClient::tick);
         bus.addListener(WelderClient::overlay);
      }
   }

   private static boolean holding() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && Welder.is(mc.player.getMainHandItem()) && !mc.player.isPassenger();
   }

   private static boolean onVehicle() {
      Minecraft mc = Minecraft.getInstance();
      return status.vehicle() >= 0 && System.nanoTime() - statusAt < 1000000000L
         ? true
         : mc.hitResult instanceof EntityHitResult hit
            && (
               hit.getEntity() instanceof HumveeEntity
                  || hit.getEntity() instanceof Bmp2Entity
                  || hit.getEntity() instanceof AircraftEntity
                  || hit.getEntity() instanceof Zu23Entity
            );
   }

   private static void use(InteractionKeyMappingTriggered e) {
      if (e.isUseItem() && Minecraft.getInstance().screen == null && holding() && onVehicle()) {
         e.setCanceled(true);
         e.setSwingHand(false);
      }
   }

   private static void tick(ClientTickEvent e) {
      if (e.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;
         if (mc.player != null && mc.level != null) {
            boolean down = mc.screen == null && holding() && mc.options.keyUse.isDown() && onVehicle();
            if (!down || sentDown && ticks % 2 != 0) {
               if (!down && sentDown) {
                  WelderService.CHANNEL.sendToServer(new WelderService.Pulse(false));
               }
            } else {
               WelderService.CHANNEL.sendToServer(new WelderService.Pulse(true));
            }

            sentDown = down;
         } else {
            sentDown = false;
            status = new WelderService.Status(-1, "", 0.0F, 0);
         }
      }
   }

   private static void overlay(Post e) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null
         && !mc.options.hideGui
         && mc.screen == null
         && holding()
         && status.vehicle() >= 0
         && System.nanoTime() - statusAt <= 1000000000L) {
         GuiGraphics g = e.getGuiGraphics();
         Font font = mc.font;
         int w = mc.getWindow().getGuiScaledWidth();
         int h = mc.getWindow().getGuiScaledHeight();
         int percent = (int)Math.floor(status.health() * 100.0F + 1.0E-6);
         MutableComponent name = Component.translatable("welder.ivf.zone." + status.zone());

         MutableComponent line = switch (status.state()) {
            case 2 -> Component.translatable("welder.ivf.moving");
            case 3 -> Component.translatable("welder.ivf.crew");
            case 4 -> Component.translatable("welder.ivf.wreck");
            default -> percent >= 100
               ? Component.translatable("welder.ivf.whole")
               : Component.translatable(status.state() == 1 ? "welder.ivf.welding" : "welder.ivf.damaged", new Object[]{percent});
         };
         int width = Math.max(font.width(name), font.width(line)) + 16;
         int x = w / 2 - width / 2;
         int y = h / 2 + 14;
         DashboardStyle.plate(g, x, y, width, 34, 3, true);
         int color = status.state() >= 2 ? -37024 : (status.state() == 1 ? -1007600 : (percent >= 100 ? -8529089 : -1776412));
         g.drawString(font, name, w / 2 - font.width(name) / 2, y + 4, -1776412, false);
         g.drawString(font, line, w / 2 - font.width(line) / 2, y + 14, color, false);
         int bar = width - 12;
         g.fill(x + 6, y + 26, x + 6 + bar, y + 29, -12632257);
         int fill = Math.round(bar * Math.max(0.0F, Math.min(1.0F, status.health())));
         int barColor = status.state() == 1
            ? (ticks / 2 % 2 == 0 ? -1007600 : -12192)
            : (percent >= 100 ? -8529089 : (status.health() < 0.35 ? -37024 : -1007600));
         g.fill(x + 6, y + 26, x + 6 + fill, y + 29, barColor);
      }
   }
}
