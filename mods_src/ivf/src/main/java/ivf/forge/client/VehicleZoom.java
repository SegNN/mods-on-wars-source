package ivf.forge.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.aircraft.frame.client.AircraftZoom;
import ivf.forge.client.launcher.LauncherClient;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class VehicleZoom {
   public static final KeyMapping KEY = new SeatKeyMapping("key.ivf.zoom", VehicleKeyContext.ANY_VEHICLE, Type.KEYSYM, 67, "key.categories.ivf");
   static final double[] POWERS = new double[]{1.0, 2.0, 4.0, 6.0};
   private static final double EASE_TAU = 0.06;
   static final IKeyConflictContext ON_FOOT = new IKeyConflictContext() {
      public boolean isActive() {
         return !VehicleKeyContext.ANY_VEHICLE.isActive();
      }

      public boolean conflicts(IKeyConflictContext other) {
         return !(other instanceof VehicleKeyContext);
      }
   };
   private static int level;
   private static int seat = -1;
   private static double shown = 1.0;
   private static Entity vehicle;
   private static long lastNanos;
   static double lastFov = Double.NaN;
   static double lastBaseFov = Double.NaN;
   static double lastPower = 1.0;

   private VehicleZoom() {
   }

   private static int vehicleSeat(Minecraft mc) {
      if (mc.player == null) {
         return -1;
      } else {
         return mc.player.getVehicle() instanceof HumveeEntity h
            ? h.seat(mc.player)
            : (mc.player.getVehicle() instanceof Bmp2Entity b ? b.seat(mc.player) : -1);
      }
   }

   private static int seat(Minecraft mc) {
      return Bmp2Optics.mode() < 0 && !GunScope.active() ? vehicleSeat(mc) : -1;
   }

   public static double power() {
      return seat(Minecraft.getInstance()) >= 0 ? shown : 1.0;
   }

   static int level() {
      return level;
   }

   public static double mouseScale() {
      return 1.0 / power() * Bmp2Client.opticsMouseScale() * GunScope.mouseScale() * LauncherClient.mouseScale() * AircraftZoom.mouseScale();
   }

   static double zoomed(double fov, double power) {
      return Math.toDegrees(2.0 * Math.atan(Math.tan(Math.toRadians(fov) / 2.0) / power));
   }

   private static void choose(Minecraft mc, int next) {
      level = Math.max(0, Math.min(POWERS.length - 1, next));
      mc.gui.setOverlayMessage(Component.translatable("message.ivf.zoom", new Object[]{String.format(Locale.ROOT, "%.0f", POWERS[level])}), false);
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         Entity ride = mc.player == null ? null : mc.player.getVehicle();
         KeyMapping save = mc.options.keySaveHotbarActivator;
         if (save.getKeyConflictContext() != ON_FOOT) {
            save.setKeyConflictContext(ON_FOOT);
         }

         int now = vehicleSeat(mc);
         if (ride != vehicle || now != seat) {
            vehicle = ride;
            seat = now;
            level = 0;
            shown = 1.0;
         }

         while (KEY.consumeClick()) {
            if (mc.screen == null && seat(mc) >= 0) {
               choose(mc, (level + 1) % POWERS.length);
            } else if (mc.screen == null && GunScope.active()) {
               GunScope.nextPower(mc);
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void scroll(MouseScrollingEvent event) {
      Minecraft mc = Minecraft.getInstance();
      if (level != 0 && mc.screen == null && seat(mc) >= 0 && event.getScrollDelta() != 0.0) {
         choose(mc, level + (event.getScrollDelta() > 0.0 ? 1 : -1));
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         long now = System.nanoTime();
         double dt = lastNanos == 0L ? 0.016 : Math.max(0.0, Math.min(0.1, (now - lastNanos) / 1.0E9));
         lastNanos = now;
         double target = POWERS[level];
         shown = Math.abs(target - shown) < 0.002 ? target : shown + (target - shown) * (1.0 - Math.exp(-dt / 0.06));
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void fov(ComputeFov event) {
      if (event.usedConfiguredFov()) {
         double base = event.getFOV();
         double p = power();
         if (p > 1.0) {
            event.setFOV(zoomed(base, p));
         }

         lastBaseFov = base;
         lastFov = event.getFOV();
         lastPower = p;
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   static final class Setup {
      private Setup() {
      }

      @SubscribeEvent
      public static void keys(RegisterKeyMappingsEvent event) {
         event.register(VehicleZoom.KEY);
      }
   }
}
