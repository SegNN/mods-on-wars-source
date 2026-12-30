package ivf.forge.aircraft.client;

import ivf.aircraft.escape.K36Ejection;
import ivf.forge.aircraft.Su25Ejection;
import ivf.forge.aircraft.frame.client.AircraftGForce;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Su25EjectionBlackout {
   static final int BLACK = 260;
   static final int CAP = 300;
   private static final float FULL = 1.95F;
   private static final float ONSET_G = 3.0F;
   private static final float FULL_G = 8.0F;
   private static final float DAZED = 0.3F;
   private static final double ON = 0.06;
   private static final double OFF = 0.8;
   private static final float SHAKE_PER_G = 0.25F;
   private static final float SHAKE_MAX = 4.0F;
   private static int ejection = -1;
   private static int ticks;
   private static boolean over;
   private static float dark;
   private static long lastNanos;
   static long drawn;

   static float dark() {
      return dark;
   }

   private Su25EjectionBlackout() {
   }

   private static Su25Ejection window() {
      Minecraft mc = Minecraft.getInstance();
      Su25Ejection e = mc.player != null && !mc.player.isDeadOrDying() ? Su25EjectionClient.riding(mc.player) : null;
      return e == null || e.getId() != ejection || ticks > 260 && (over || ticks > 300) ? null : e;
   }

   static boolean active() {
      return window() != null;
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         Su25Ejection e = mc.player == null ? null : Su25EjectionClient.riding(mc.player);
         if (e == null) {
            ejection = -1;
            ticks = 0;
            over = false;
         } else {
            if (e.getId() != ejection) {
               ejection = e.getId();
               ticks = 0;
               over = false;
            }

            ticks++;
            if (ticks > 300 || e.phase() == K36Ejection.Phase.LANDED || e.phase() == K36Ejection.Phase.CANOPY && e.shown(1.0).deploy() >= 1.95F) {
               over = true;
            }
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         long now = System.nanoTime();
         double dt = lastNanos == 0L ? 0.0 : Math.min(0.1, (now - lastNanos) / 1.0E9);
         lastNanos = now;
         Su25Ejection e = window();
         float target = e == null ? 0.0F : (ticks <= 260 ? 1.0F : Math.max(0.3F, Math.min(1.0F, (e.load() - 3.0F) / 5.0F)));
         dark = dark + (target - dark) * (float)(1.0 - Math.exp(-dt / (target > dark ? 0.06 : 0.8)));
         if (dark < 0.002F && target == 0.0F) {
            dark = 0.0F;
         }

         if (dark != 0.0F && mc.level != null && mc.screen == null && Su25EjectionClient.watch == null) {
            AircraftGForce.draw(mc.getWindow().getWidth(), mc.getWindow().getHeight(), dark, 0.8F * dark * (1.0F - dark));
            drawn++;
         }
      }
   }

   @SubscribeEvent
   public static void hud(Pre event) {
      if (active() || dark > 0.3F) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void screens(Opening event) {
      Screen s = event.getNewScreen();
      if ((s instanceof PauseScreen || s instanceof ChatScreen || s instanceof AbstractContainerScreen) && active()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void shake(ComputeCameraAngles event) {
      Su25Ejection e = window();
      if (e != null && Su25EjectionClient.watch == null) {
         float a = Math.min(4.0F, e.load() * 0.25F);
         if (!(a < 0.05F)) {
            double t = System.nanoTime() / 1.0E9;
            event.setYaw(event.getYaw() + a * (float)(Math.sin(t * 41.0) * 0.6 + Math.sin(t * 67.0) * 0.4));
            event.setPitch(event.getPitch() + a * (float)(Math.sin(t * 53.0 + 1.0) * 0.6 + Math.sin(t * 29.0) * 0.4));
            event.setRoll(event.getRoll() + a * 0.5F * (float)Math.sin(t * 37.0 + 2.0));
         }
      }
   }
}
