package ivf.forge.aircraft.preflight.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.aircraft.preflight.BrakeChute;
import ivf.aircraft.preflight.CoverSpot;
import ivf.aircraft.preflight.F16Startup;
import ivf.aircraft.preflight.F16StoresCategory;
import ivf.aircraft.preflight.Su25Startup;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.client.AircraftClient;
import ivf.forge.aircraft.frame.client.CollimatorHud;
import ivf.forge.aircraft.frame.client.MouseAimClient;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.preflight.PreflightItems;
import ivf.forge.aircraft.preflight.PreflightNetwork;
import ivf.forge.aircraft.preflight.PreflightState;
import ivf.forge.client.SeatKeyMapping;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class PreflightClient {
   public static final KeyMapping SU_BATTERY = su("battery", 66);
   public static final KeyMapping SU_PUMPS = su("pumps", 85);
   public static final KeyMapping SU_LEFT = su("engine_left", 75);
   public static final KeyMapping SU_RIGHT = su("engine_right", 76);
   public static final KeyMapping SU_GENERATORS = su("generators", 71);
   public static final KeyMapping SU_MASTER = su("master", 86);
   public static final KeyMapping SU_CHUTE = su("chute", 74);
   public static final KeyMapping SU_BOARD = su("kneeboard", 92);
   public static final KeyMapping F_POWER = f16("power", 66);
   public static final KeyMapping F_JFS = f16("jfs", 85);
   public static final KeyMapping F_THROTTLE = f16("throttle", 75);
   public static final KeyMapping F_INS = f16("ins", 73);
   public static final KeyMapping F_MASTER = f16("master", 86);
   public static final KeyMapping F_CAT = f16("cat", 67);
   public static final KeyMapping F_BOARD = f16("kneeboard", 92);
   private static final List<KeyMapping> KEYS = List.of(
      SU_BATTERY, SU_PUMPS, SU_LEFT, SU_RIGHT, SU_GENERATORS, SU_MASTER, SU_CHUTE, SU_BOARD, F_POWER, F_JFS, F_THROTTLE, F_INS, F_MASTER, F_CAT, F_BOARD
   );
   static final int AUTOSTART_HOLD = 20;
   static final int FAST_ALIGN_HOLD = 20;
   private static int homeHeld;
   private static int insHeld;
   private static boolean homeSent;
   private static boolean insSent;
   static boolean board = true;
   private static boolean layers;
   private static final Map<KeyMapping, Boolean> WAS_DOWN = new HashMap<>();
   private static final double WORDS = 14.0;
   private static final double LEFT = -188.0;
   private static final double BOTTOM = -236.0;
   private static final int GREEN = 8191868;
   private static final int AMBER = 16760896;
   private static final int GREY = 10526880;

   private static KeyMapping su(String name, int code) {
      return new SeatKeyMapping("key.ivf_su25.startup_" + name, PreflightClient.Su25Seat.PILOT, Type.KEYSYM, code, "key.categories.ivf_su25");
   }

   private static KeyMapping f16(String name, int code) {
      return new SeatKeyMapping("key.ivf_f16.startup_" + name, PreflightClient.F16Seat.PILOT, Type.KEYSYM, code, "key.categories.ivf_f16");
   }

   private PreflightClient() {
   }

   @SubscribeEvent
   public static void keys(RegisterKeyMappingsEvent event) {
      KEYS.forEach(event::register);
   }

   @SubscribeEvent
   public static void renderers(RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)PreflightItems.CHUTE.get(), ChuteRenderer::create);
      PreflightNetwork.clientReceiver = (id, tag) -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.level.getEntity(id) instanceof AircraftEntity e) {
            PreflightNetwork.receive(e, tag);
         }
      };
   }

   @SubscribeEvent
   public static void overlays(RegisterGuiOverlaysEvent event) {
      event.registerAboveAll("preflight_checklist", (gui, graphics, partial, width, height) -> {
         Minecraft mc = Minecraft.getInstance();
         if (!mc.options.hideGui) {
            checklist(graphics, width, height);
         }
      });
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> MinecraftForge.EVENT_BUS.addListener(PreflightClient::tick));
   }

   static AircraftEntity piloted() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return null;
      } else if (mc.player.getVehicle() instanceof Su25Entity e && mc.player.getUUID().equals(e.pilotId())) {
         return e;
      } else {
         return mc.player.getVehicle() instanceof F16Entity e && mc.player.getUUID().equals(e.pilotId()) ? e : null;
      }
   }

   private static boolean pressed(KeyMapping k) {
      while (k.consumeClick()) {
      }

      boolean down = k.isDown();
      boolean was = WAS_DOWN.getOrDefault(k, false);
      WAS_DOWN.put(k, down);
      return down && !was;
   }

   private static KeyMapping named(String name) {
      for (KeyMapping k : Minecraft.getInstance().options.keyMappings) {
         if (k.getName().equals(name)) {
            return k;
         }
      }

      return null;
   }

   private static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         if (!layers) {
            layers = appendLayers();
         }

         AircraftEntity e = piloted();
         if (e == null) {
            KEYS.forEach(PreflightClient::pressed);
            insHeld = 0;
            homeHeld = 0;
            insSent = false;
            homeSent = false;
         } else {
            PreflightState s = Preflight.state(e);
            if (s != null) {
               if (e instanceof Su25Entity) {
                  if (pressed(SU_BATTERY)) {
                     send(e, PreflightNetwork.Switch.BATTERY, 0);
                  }

                  if (pressed(SU_PUMPS)) {
                     send(e, PreflightNetwork.Switch.PUMPS, 0);
                  }

                  if (pressed(SU_LEFT)) {
                     send(e, PreflightNetwork.Switch.ENGINE_LEFT, 0);
                  }

                  if (pressed(SU_RIGHT)) {
                     send(e, PreflightNetwork.Switch.ENGINE_RIGHT, 0);
                  }

                  if (pressed(SU_GENERATORS)) {
                     send(e, PreflightNetwork.Switch.GENERATORS, 0);
                  }

                  if (pressed(SU_MASTER)) {
                     send(e, PreflightNetwork.Switch.MASTER, 0);
                  }

                  if (pressed(SU_CHUTE)) {
                     send(e, PreflightNetwork.Switch.CHUTE, 0);
                  }

                  if (pressed(SU_BOARD)) {
                     board = !board;
                  }

                  autostart(e, s, named("key.ivf_su25.engines"));
               } else {
                  if (pressed(F_POWER)) {
                     send(e, PreflightNetwork.Switch.BATTERY, 0);
                  }

                  if (pressed(F_JFS)) {
                     send(e, PreflightNetwork.Switch.JFS, 0);
                  }

                  if (pressed(F_THROTTLE)) {
                     send(e, PreflightNetwork.Switch.THROTTLE, 0);
                  }

                  if (pressed(F_MASTER)) {
                     send(e, PreflightNetwork.Switch.MASTER, 0);
                  }

                  if (pressed(F_CAT)) {
                     send(e, PreflightNetwork.Switch.CAT, 0);
                  }

                  if (pressed(F_BOARD)) {
                     board = !board;
                  }

                  boolean down = F_INS.isDown();

                  while (F_INS.consumeClick()) {
                  }

                  if (down) {
                     if (++insHeld >= 20 && !insSent) {
                        insSent = true;
                        send(e, PreflightNetwork.Switch.INS, 1);
                     }
                  } else {
                     if (insHeld > 0 && !insSent) {
                        send(e, PreflightNetwork.Switch.INS, 0);
                     }

                     insHeld = 0;
                     insSent = false;
                  }

                  autostart(e, s, named("key.ivf_f16.engine"));
               }
            }
         }
      }
   }

   private static void autostart(AircraftEntity e, PreflightState s, KeyMapping home) {
      if (home != null && s.procedure && !MouseAimClient.ARCADE) {
         if (home.isDown()) {
            if (++homeHeld >= 20 && !homeSent) {
               homeSent = true;
               if (s.running == 0 || autostarting(s)) {
                  send(e, PreflightNetwork.Switch.AUTOSTART, 0);
               }
            }
         } else {
            homeHeld = 0;
            homeSent = false;
         }
      }
   }

   private static boolean autostarting(PreflightState s) {
      return s.su25 != null ? s.su25.autostarting() : s.f16.autostarting();
   }

   private static void send(AircraftEntity e, PreflightNetwork.Switch which, int arg) {
      PreflightNetwork.send(e, which, arg);
   }

   public static double[] insError(double[] angles) {
      AircraftEntity e = piloted();
      if (!(e instanceof F16Entity)) {
         return angles;
      } else {
         PreflightState s = Preflight.state(e);
         if (s != null && s.procedure) {
            double err = s.f16.error();
            if (err <= 0.0) {
               return angles;
            } else {
               double t = System.nanoTime() * 1.0E-9;
               double a = e.getUUID().getLeastSignificantBits() % 628L / 100.0 + t * 0.03;
               return new double[]{angles[0] + err * Math.cos(a), angles[1] + err * Math.sin(a)};
            }
         } else {
            return angles;
         }
      }
   }

   private static boolean appendLayers() {
      List<CollimatorHud.Layer> su = CollimatorHud.layers("su25");
      List<CollimatorHud.Layer> f = CollimatorHud.layers("f16");
      if (!su.isEmpty() && !f.isEmpty()) {
         ArrayList<CollimatorHud.Layer> a = new ArrayList<>(su);
         a.add(PreflightClient::sightWords);
         CollimatorHud.layers("su25", a);
         ArrayList<CollimatorHud.Layer> b = new ArrayList<>(f);
         b.add(PreflightClient::sightWords);
         CollimatorHud.layers("f16", b);
         return true;
      } else {
         return false;
      }
   }

   static void sightWords(CollimatorHud.SymbolSink sink, AircraftEntity e, float partial) {
      PreflightState s = Preflight.state(e);
      if (s != null) {
         ArrayList<String> lines = new ArrayList<>();
         if (s.f16 != null && s.f16.catIII()) {
            lines.add("CAT III");
         }

         if (s.covers.pitotCovered() && s.f16 != null) {
            lines.add("STBY GAINS");
         }

         if (s.procedure) {
            String arm = Preflight.armLabel(e);
            if (arm.equals("OFF")) {
               lines.add(Component.translatable(s.su25 != null ? "preflight.ivf.hud.safe_su25" : "preflight.ivf.hud.safe").getString());
            } else if (arm.equals("SIM")) {
               lines.add("SIM");
            } else if (e.standsOnWheels()) {
               lines.add(Component.translatable("preflight.ivf.hud.wow").getString());
            }

            for (int i = 0; i < s.covers.spots().size(); i++) {
               if (s.covers.installed(i) && s.covers.spots().get(i).kind() == CoverSpot.Kind.PYLON_PIN) {
                  lines.add(Component.translatable("preflight.ivf.hud.pinned").getString());
                  break;
               }
            }

            if (s.f16 != null && (s.f16.ins() == F16Startup.Ins.ALIGN || s.f16.ins() == F16Startup.Ins.ALIGN_FAST)) {
               lines.add(s.f16.alignReady() ? "ALIGN RDY" : String.format(Locale.ROOT, "ALIGN %d", (int)s.f16.alignment()));
            }
         }

         if (s.su25 != null && s.chute.stage() == BrakeChute.Stage.TOWED) {
            lines.add(Component.translatable("preflight.ivf.hud.chute").getString());
         }

         for (int ix = 0; ix < lines.size(); ix++) {
            sink.text(-188.0, -236.0 - ix * 18, 14.0, lines.get(ix), CollimatorHud.Align.LEFT);
         }
      }
   }

   private static boolean hasBoard() {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer p = mc.player;
      return p != null && mc.options.getCameraType().isFirstPerson()
         ? p.getMainHandItem().is((Item)PreflightItems.KNEEBOARD.get()) || p.getOffhandItem().is((Item)PreflightItems.KNEEBOARD.get())
         : false;
   }

   private static void checklist(GuiGraphics g, int width, int height) {
      AircraftEntity e = piloted();
      if (e != null && board && hasBoard()) {
         PreflightState s = Preflight.state(e);
         if (s != null) {
            Font font = Minecraft.getInstance().font;
            List<String> keys = new ArrayList<>();
            List<Boolean> done = new ArrayList<>();
            if (s.su25 != null) {
               for (Su25Startup.Item i : s.su25.checklist(s.covers.clear(), s.chute.packed())) {
                  keys.add(i.key());
                  done.add(i.done());
               }
            } else {
               boolean matches = s.f16.catIII() == F16StoresCategory.catIII(((F16Entity)e).loadout());

               for (F16Startup.Item i : s.f16.checklist(s.covers.clear(), matches)) {
                  keys.add(i.key());
                  done.add(i.done());
               }
            }

            MutableComponent title = Component.translatable(s.su25 != null ? "startup.ivf.su25.checklist" : "startup.ivf.f16.checklist");
            float k = 0.75F;
            int x = (int)(Math.max(4, width / 2 - 200) / k);
            int y = (int)(Math.max(4, height / 2 - 110) / k);
            int next = done.indexOf(false);
            g.pose().pushPose();
            g.pose().scale(k, k, 1.0F);
            g.drawString(font, title, x, y, 8191868, true);
            y += 12;

            for (int i = 0; i < keys.size(); i++) {
               boolean ok = done.get(i);
               g.drawString(
                  font, (ok ? "+ " : "- ") + Component.translatable(keys.get(i)).getString(), x, y, ok ? 8191868 : (i == next ? 16760896 : 10526880), true
               );
               y += 10;
            }

            g.pose().popPose();
         }
      }
   }

   static enum F16Seat implements AircraftClient.TypeContext {
      PILOT;

      public boolean isActive() {
         Minecraft mc = Minecraft.getInstance();
         return mc.screen == null && mc.player != null && mc.player.getVehicle() instanceof F16Entity e && mc.player.getUUID().equals(e.pilotId());
      }
   }

   static enum Su25Seat implements AircraftClient.TypeContext {
      PILOT;

      public boolean isActive() {
         Minecraft mc = Minecraft.getInstance();
         return mc.screen == null && mc.player != null && mc.player.getVehicle() instanceof Su25Entity e && mc.player.getUUID().equals(e.pilotId());
      }
   }
}
