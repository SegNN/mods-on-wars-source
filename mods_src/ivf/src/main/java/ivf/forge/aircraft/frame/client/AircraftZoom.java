package ivf.forge.aircraft.frame.client;

import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.aircraft.ah1z.client.Ah1zTssClient;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.client.SeatKeyMapping;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class AircraftZoom {
   public static final KeyMapping KEY = new SeatKeyMapping("key.ivf_aircraft.focus", AircraftClient.SHARED, Type.MOUSE, 1, "key.categories.ivf_aircraft");
   private static final double POWER = 3.0;
   private static final double EASE = 0.07;
   private static double shown = 1.0;
   private static long nanos;
   private static boolean moved;
   public static volatile boolean scripted;

   private AircraftZoom() {
   }

   private static boolean seated(Minecraft mc) {
      return mc.player != null && mc.player.getVehicle() instanceof AircraftEntity && !Ah1zTssClient.viewing();
   }

   private static boolean held(Minecraft mc) {
      if (mc.screen != null) {
         return false;
      } else if (!scripted && !KEY.isDown()) {
         Key key = KEY.getKey();
         return key.getType() == Type.MOUSE && mc.mouseHandler.isMouseGrabbed() && GLFW.glfwGetMouseButton(mc.getWindow().getWindow(), key.getValue()) == 1;
      } else {
         return true;
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft mc = Minecraft.getInstance();
         long now = System.nanoTime();
         double dt = nanos == 0L ? 0.0 : Math.min(0.1, (now - nanos) / 1.0E9);
         nanos = now;
         if (!seated(mc)) {
            shown = 1.0;
         } else {
            if (!moved) {
               moved = true;
               moveOldKeys(mc);
            }

            double goal = held(mc) ? 3.0 : 1.0;
            shown = Math.abs(goal - shown) < 0.004 ? goal : shown + (goal - shown) * -Math.expm1(-dt / 0.07);
         }
      }
   }

   private static void moveOldKeys(Minecraft mc) {
      Key right = Type.MOUSE.getOrCreate(1);
      if (KEY.getKey().equals(right)) {
         Map<String, Integer> to = Map.of("key.ivf_su25.release", 32, "key.ivf_f16.release", 32, "key.ivf_mi8.release", 71, "key.ivf_ah1z.release", 71);
         Key space = Type.KEYSYM.getOrCreate(32);
         boolean any = false;
         boolean f16 = false;

         for (KeyMapping k : mc.options.keyMappings) {
            Integer next = to.get(k.getName());
            if (next != null && k.getKey().equals(right)) {
               k.setKey(Type.KEYSYM.getOrCreate(next));
               any = true;
               f16 |= k.getName().equals("key.ivf_f16.release");
            }
         }

         if (f16) {
            for (KeyMapping kx : mc.options.keyMappings) {
               if (kx.getName().equals("key.ivf_f16.brakes") && kx.getKey().equals(space)) {
                  kx.setKey(Type.KEYSYM.getOrCreate(259));
               }
            }
         }

         if (any) {
            KeyMapping.resetMapping();
            mc.options.save();
         }
      }
   }

   public static double power() {
      return shown;
   }

   public static double amount() {
      return Mth.clamp((shown - 1.0) / 2.0, 0.0, 1.0);
   }

   public static double mouseScale() {
      return 1.0 / shown;
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void aircraftFov(ComputeFov event) {
      if (shown > 1.0 && event.usedConfiguredFov()) {
         event.setFOV(Math.toDegrees(2.0 * Math.atan(Math.tan(Math.toRadians(event.getFOV()) / 2.0) / shown)));
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   static final class AircraftZoomSetup {
      @SubscribeEvent
      public static void aircraftZoomKeys(RegisterKeyMappingsEvent event) {
         event.register(AircraftZoom.KEY);
      }
   }
}
