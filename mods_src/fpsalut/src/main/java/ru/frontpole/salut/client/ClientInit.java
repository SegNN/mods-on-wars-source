package ru.frontpole.salut.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import ru.frontpole.salut.DeviceEntity;
import ru.frontpole.salut.Kind;
import ru.frontpole.salut.Salut;
import ru.frontpole.salut.StashEntity;

public final class ClientInit {
   private static boolean on;
   static int sx;
   static int sy;
   static int sz;
   private static final String[] ARROWS = new String[]{"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

   public static void init(IEventBus bus) {
      bus.addListener((net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers e) -> {
         e.registerEntityRenderer((EntityType)Salut.DEVICE.get(), DeviceRenderer::new);
         e.registerEntityRenderer((EntityType)Salut.STASH.get(), StashRenderer::new);
      });
      DeviceEntity.sparks = Shows::burn;
      StashEntity.glitter = Shows::stash;
      MinecraftForge.EVENT_BUS.addListener(ClientInit::level);
      MinecraftForge.EVENT_BUS.addListener(ClientInit::shake);
      MinecraftForge.EVENT_BUS.addListener(ClientInit::hud);
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> {
         on = false;
         Shows.clear();
      });
      MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent e) -> {
         if (e.phase == Phase.END) {
            Shows.tick();
         }
      });
      if (ModList.get().isLoaded("flpv")) {
         SantaButton.init();
      }
   }

   public static void receive(int op, CompoundTag t) {
      if (op == 1) {
         Shows.start(Kind.of(t.getByte("Kind")), new Vec3(t.getDouble("X"), t.getDouble("Y"), t.getDouble("Z")), t.getLong("Seed"));
      } else if (op == 3) {
         on = t.getBoolean("On");
         sx = t.getInt("X");
         sy = t.getInt("Y");
         sz = t.getInt("Z");
      } else if (op == 2 && ModList.get().isLoaded("flpv")) {
         SantaButton.shop(t);
      }
   }

   private static void level(RenderLevelStageEvent e) {
      Stage s = e.getStage();
      boolean pack = Shows.pack();
      if (s == Stage.AFTER_SKY && !pack) {
         Shows.draw(e, true, false);
      } else if (s == Stage.AFTER_PARTICLES && !pack) {
         Shows.draw(e, false, false);
      } else if (s == Stage.AFTER_LEVEL && pack) {
         Shows.draw(e, true, true);
         Shows.draw(e, false, true);
      }
   }

   private static void shake(ComputeCameraAngles e) {
      float s = Shows.shake();
      if (!(s <= 0.0F)) {
         double t = (double)System.nanoTime() * 1.0E-9;
         e.setPitch(e.getPitch() + (float)Math.sin(t * 61.0) * s);
         e.setYaw(e.getYaw() + (float)Math.sin(t * 47.0 + 1.0) * s * 0.8F);
         e.setRoll(e.getRoll() + (float)Math.sin(t * 53.0 + 2.0) * s * 0.7F);
      }
   }

   private static void hud(Post e) {
      Minecraft mc = Minecraft.getInstance();
      if (on && mc.player != null && !mc.options.hideGui) {
         double dx = (double)sx + 0.5 - mc.player.getX();
         double dz = (double)sz + 0.5 - mc.player.getZ();
         int d = (int)Math.hypot(dx, dz);
         double a = Math.toDegrees(Math.atan2(-dx, dz)) - (double)mc.player.getViewYRot(e.getPartialTick());
         String s = ARROWS[Math.floorMod((int)Math.round(a / 45.0), 8)] + "  Закладка: " + d + " м";
         GuiGraphics g = e.getGuiGraphics();
         int w = mc.font.width(s) + 16;
         int x = (e.getWindow().getGuiScaledWidth() - w) / 2;
         int y = Math.max(26, (int)((double)e.getWindow().getGuiScaledHeight() * 0.155));
         g.fill(x, y, x + w, y + 15, -1072689653);
         g.fill(x, y, x + 2, y + 15, -998837);
         g.drawString(mc.font, s, x + 9, y + 4, -923173, false);
      }
   }
}
