package com.fullfud.fullfud.client;

import com.fullfud.fullfud.client.input.FpvControllerInput;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderGuiEvent.Post;

@OnlyIn(Dist.CLIENT)
final class FpvOsdOverlay {
   private static final ResourceLocation FONT_DIGITAL_LOC = new ResourceLocation("fullfud", "digital");
   private static final Style DIGITAL_STYLE = Style.EMPTY.withFont(FONT_DIGITAL_LOC);
   private static final ResourceLocation TEX_PRICEL = new ResourceLocation("fullfud", "textures/gui/hud/pricel.png");
   private static final ResourceLocation TEX_VERT = new ResourceLocation("fullfud", "textures/gui/hud/vert.png");
   private static final ResourceLocation BATTERY_0 = new ResourceLocation("fullfud", "textures/gui/hud/battery/a0.png");
   private static final ResourceLocation BATTERY_25 = new ResourceLocation("fullfud", "textures/gui/hud/battery/a25.png");
   private static final ResourceLocation BATTERY_50 = new ResourceLocation("fullfud", "textures/gui/hud/battery/a50.png");
   private static final ResourceLocation BATTERY_75 = new ResourceLocation("fullfud", "textures/gui/hud/battery/a75.png");
   private static final ResourceLocation BATTERY_100 = new ResourceLocation("fullfud", "textures/gui/hud/battery/a100.png");
   private static final ResourceLocation SIGNAL_0 = new ResourceLocation("fullfud", "textures/gui/hud/signal/0.png");
   private static final ResourceLocation SIGNAL_25 = new ResourceLocation("fullfud", "textures/gui/hud/signal/25.png");
   private static final ResourceLocation SIGNAL_50 = new ResourceLocation("fullfud", "textures/gui/hud/signal/50.png");
   private static final ResourceLocation SIGNAL_75 = new ResourceLocation("fullfud", "textures/gui/hud/signal/75.png");
   private static final ResourceLocation SIGNAL_100 = new ResourceLocation("fullfud", "textures/gui/hud/signal/100.png");
   static double speedMs;
   static double groundSpeedKmh;
   static double distanceToPilot;

   private FpvOsdOverlay() {
   }

   static void onRenderGui(Post event) {
      if ((Boolean)FullfudClientConfig.CLIENT.fpvHudEnabled.get()) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.player != null) {
            FpvDroneEntity drone = FpvClientHandler.resolveFeedDrone(minecraft);
            if (drone != null) {
               if (FpvClientHandler.isFeedActive(minecraft, drone)) {
                  GuiGraphics g = event.getGuiGraphics();
                  if (FpvClientHandler.activeDrone == null) {
                     Vec3 velocity = drone.getDeltaMovement();
                     speedMs = velocity.length() * 20.0;
                     groundSpeedKmh = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0 * 3.6;
                  }

                  float pilotThrottle = FpvClientHandler.isDroneControlledByLocalPlayer(minecraft, drone) ? FpvPilotInput.throttleDemand : Float.NaN;
                  FpvOsdHudRenderer.render(g, minecraft, drone, speedMs, groundSpeedKmh, distanceToPilot, FpvPilotInput.throttleDisplayMax, pilotThrottle);
               }
            }
         }
      }
   }

   private static int displayedPowerPercent(FpvDroneEntity drone) {
      if (drone == null) {
         return 0;
      } else {
         float displayMax = Math.max(FpvPilotInput.throttleDisplayMax, 0.01F);
         float normalizedPower = Mth.clamp(drone.getThrust() / displayMax, 0.0F, 1.0F);
         return Mth.floor(normalizedPower * 100.0F);
      }
   }

   private static void renderControllerDebug(GuiGraphics graphics, Font font, int width, int height) {
      FpvControllerInput.DebugState debug = FpvControllerInput.getLastDebugState();
      if (debug != null) {
         String[] lines = new String[]{
            "CTRL dbg",
            "Ввод: " + (debug.inputEnabled() ? "вкл" : "выкл") + " | режим: " + debug.mode(),
            "Пульт: " + (debug.joystickName().isBlank() ? "-" : debug.joystickName()),
            "Калибровка: " + (debug.calibrationControllerName().isBlank() ? "-" : debug.calibrationControllerName()),
            "Совпадение: " + (debug.calibrationMatches() ? "да" : "нет") + " | готова: " + (debug.calibrationReady() ? "да" : "нет"),
            "Подключено: " + debug.connectedControllers() + " | jid: " + debug.joystickId(),
            "Взвод: " + debug.armBinding() + " | pressed=" + debug.armPressed() + " | click=" + debug.armClicked(),
            String.format("P %.2f | R %.2f | Y %.2f | T %.2f", debug.pitch(), debug.roll(), debug.yaw(), debug.throttle())
         };
         int maxWidth = 0;

         for (String line : lines) {
            maxWidth = Math.max(maxWidth, font.width(line));
         }

         int padding = 4;
         int lineHeight = 10;
         int boxWidth = maxWidth + 8;
         int boxHeight = lines.length * 10 + 8;
         int boxX = width - boxWidth - 10;
         int boxY = height - boxHeight - 40;
         graphics.fill(boxX, boxY, boxX + boxWidth, boxY + boxHeight, -2013265920);

         for (int i = 0; i < lines.length; i++) {
            int color = i == 0 ? -7798904 : -1;
            graphics.drawString(font, lines[i], boxX + 4, boxY + 4 + i * 10, color, false);
         }
      }
   }

   private static ResourceLocation getBatteryTexture(int percent) {
      if (percent >= 75) {
         return BATTERY_100;
      } else if (percent >= 50) {
         return BATTERY_75;
      } else if (percent >= 25) {
         return BATTERY_50;
      } else {
         return percent > 0 ? BATTERY_25 : BATTERY_0;
      }
   }

   private static ResourceLocation getSignalTexture(int percent) {
      if (percent >= 75) {
         return SIGNAL_100;
      } else if (percent >= 50) {
         return SIGNAL_75;
      } else if (percent >= 25) {
         return SIGNAL_50;
      } else {
         return percent > 0 ? SIGNAL_25 : SIGNAL_0;
      }
   }
}
