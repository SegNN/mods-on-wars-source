package ivf.forge.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.IvfClientConfig;
import ivf.forge.client.light.LightClientSetup;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.physics.tracks.TrackedSpec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class ControlsHelp {
   public static final KeyMapping KEY = new SeatKeyMapping("key.ivf.controls", VehicleKeyContext.ANY_VEHICLE, Type.KEYSYM, 75, "key.categories.ivf");
   private static final int SHOW_TICKS = 200;
   private static final int FADE_TICKS = 20;
   private static String role = "";
   private static int boardingTicks;
   static List<ControlsHelp.Line> lastCard = List.of();
   private static final boolean FLPV = ModList.get().isLoaded("flpv");

   private ControlsHelp() {
   }

   private static Component key(KeyMapping k) {
      return k.getTranslatedKeyMessage();
   }

   private static Component keys(KeyMapping... k) {
      MutableComponent out = Component.empty();

      for (int i = 0; i < k.length; i++) {
         if (i > 0) {
            out.append(" ");
         }

         out.append(key(k[i]));
      }

      return out;
   }

   private static ControlsHelp.Line line(String action, Component keys) {
      return new ControlsHelp.Line(keys, Component.translatable("hud.ivf.help." + action));
   }

   static List<ControlsHelp.Line> card(Minecraft mc) {
      Options o = mc.options;
      ArrayList<ControlsHelp.Line> lines = new ArrayList<>();
      if (mc.player == null) {
         return lines;
      } else {
         if (mc.player.getVehicle() instanceof HumveeEntity h && h.seat(mc.player) >= 0) {
            int seat = h.seat(mc.player);
            if (h.isGunner(mc.player)) {
               lines.add(line("fire", key(o.keyAttack)));
               lines.add(line("aim", Component.translatable("hud.ivf.help.mouse")));
               if (GradClient.launcher(h)) {
                  lines.add(line("optics", key(GunScope.OPTICS_KEY)));
               }

               lines.add(line("weapon", keys(WeaponClient.SELECT)));
               lines.add(line("weapon_number", Component.literal("1–9")));
               lines.add(line("reload", key(WeaponClient.RELOAD)));
            } else if (seat == 0) {
               lines.add(line("throttle", keys(o.keyUp, o.keyDown)));
               lines.add(line("steer", keys(o.keyLeft, o.keyRight)));
               lines.add(line("engine", key(HumveeClient.ENGINE)));
               lines.add(line("park", key(HumveeClient.PARK)));
               lines.add(line("reverse", key(HumveeClient.REVERSE)));
               lines.add(line("range", key(HumveeClient.RANGE)));
               lines.add(line("lights", key(LightClientSetup.LIGHTS)));
               if (h.variant().bike()) {
                  lines.add(line("stunt", key(HumveeClient.STUNT)));
               }

               if (WeaponClient.operating(h)) {
                  lines.add(line("weapon", keys(WeaponClient.SELECT)));
               }
            }

            if (!h.variant().bike()) {
               lines.add(line("doors", key(HumveeClient.DOORS)));
            }
         } else {
            if (!(mc.player.getVehicle() instanceof Bmp2Entity b) || b.seat(mc.player) < 0) {
               return lines;
            }

            int seatx = b.seat(mc.player);
            if (seatx == 0) {
               lines.add(line("throttle", keys(o.keyUp, o.keyDown)));
               lines.add(line("steer", keys(o.keyLeft, o.keyRight)));
               lines.add(line("engine", key(HumveeClient.ENGINE)));
               lines.add(line("brake", key(o.keyJump)));
            } else if (seatx == b.gunnerSeat()) {
               lines.add(line("fire", key(o.keyAttack)));
               lines.add(line("aim", Component.translatable("hud.ivf.help.mouse")));
               lines.add(line("ammo", keys(WeaponClient.SELECT)));
               lines.add(line("ammo_number", Component.literal("1–" + b.weapons().carried().size())));
               lines.add(line("reload", key(WeaponClient.RELOAD)));
            } else if (b.spec().roofGun(seatx) != null) {
               lines.add(line("fire", key(o.keyAttack)));
               lines.add(line("aim", Component.translatable("hud.ivf.help.mouse")));
               lines.add(line("reload", key(WeaponClient.RELOAD)));
            }

            lines.add(line("hatch", key(Bmp2Client.HATCH)));
            if (b.spec().optics().periscopes().containsKey(seatx) || seatx == b.gunnerSeat() || b.spec().seat(seatx).role() == TrackedSpec.SeatRole.COMMANDER) {
               lines.add(line("optics", key(Bmp2Client.OPTICS_KEY)));
            }
         }

         lines.add(line("seat", key(WeaponClient.SEAT)));
         if (SeatScreen.offered(mc.player.getVehicle())) {
            lines.add(line("seat_menu", key(SeatScreen.KEY)));
         }

         lines.add(line("view", key(ChaseCamera.VIEW)));
         lines.add(line("zoom", key(VehicleZoom.KEY)));
         lines.add(line("dismount", key(o.keyShift)));
         return lines;
      }
   }

   private static String role(Minecraft mc) {
      if (mc.player == null) {
         return "";
      } else if (mc.player.getVehicle() instanceof HumveeEntity h && h.seat(mc.player) >= 0) {
         return (h.variant().bike() ? "bike" : "car") + ":" + (h.isGunner(mc.player) ? "gunner" : (h.seat(mc.player) == 0 ? "driver" : "passenger"));
      } else if (mc.player.getVehicle() instanceof Bmp2Entity b && b.seat(mc.player) >= 0) {
         int seat = b.seat(mc.player);
         TrackedSpec.SeatRole role = b.spec().seat(seat).role();
         return "bmp2:"
            + (
               seat == 0
                  ? 0
                  : (seat == b.gunnerSeat() ? 1 : (role == TrackedSpec.SeatRole.COMMANDER ? 2 : (role == TrackedSpec.SeatRole.PASSENGER && seat < 4 ? 3 : 4)))
            );
      } else {
         return "";
      }
   }

   private static boolean firstTime(String role) {
      List<? extends String> seen = (List<? extends String>)IvfClientConfig.BOARDING_SEEN.get();
      if (seen.contains(role)) {
         return false;
      } else {
         ArrayList<String> more = new ArrayList<>(seen);
         more.add(role);
         IvfClientConfig.BOARDING_SEEN.set(more);
         return true;
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END && !FLPV) {
         Minecraft mc = Minecraft.getInstance();
         String now = role(mc);
         boolean pressed = false;

         while (KEY.consumeClick()) {
            pressed = true;
         }

         if (pressed && boardingTicks > 0) {
            boardingTicks = 0;
            IvfClientConfig.BOARDING_HELP.set(false);
         }

         if (!now.equals(role)) {
            role = now;
            boardingTicks = 0;
            if (!now.isEmpty() && (Boolean)IvfClientConfig.BOARDING_HELP.get() && firstTime(now)) {
               boardingTicks = 200;
            }
         } else if (boardingTicks > 0 && !mc.isPaused()) {
            boardingTicks--;
         }
      }
   }

   @SubscribeEvent
   public static void overlay(Post event) {
      Minecraft mc = Minecraft.getInstance();
      lastCard = List.of();
      if (!FLPV && !mc.options.hideGui && mc.screen == null) {
         boolean held = KEY.isDown();
         if (held || boardingTicks > 0) {
            List<ControlsHelp.Line> lines = card(mc);
            if (!lines.isEmpty()) {
               float alpha = held ? 1.0F : Math.min(1.0F, boardingTicks / 20.0F);
               if (!(alpha < 0.08F)) {
                  GuiGraphics g = event.getGuiGraphics();
                  Font font = mc.font;
                  float scale = 0.75F;
                  int keyWidth = 0;
                  int actionWidth = 0;

                  for (ControlsHelp.Line l : lines) {
                     keyWidth = Math.max(keyWidth, font.width(l.keys()));
                     actionWidth = Math.max(actionWidth, font.width(l.action()));
                  }

                  MutableComponent title = Component.translatable("hud.ivf.help.title");
                  MutableComponent footer = held
                     ? Component.translatable("hud.ivf.help.hold", new Object[]{key(KEY)})
                     : Component.translatable("hud.ivf.help.close", new Object[]{key(KEY)});
                  int w = (int)Math.ceil(Math.max(keyWidth + actionWidth + 12, Math.max(font.width(title), font.width(footer))) * scale) + 16;
                  int rowH = 10;
                  int h = 20 + lines.size() * rowH + 14;
                  int x = 6;
                  int y = Math.max(6, (g.guiHeight() - h) / 2 - 20);
                  DriverDashboard.Frame dash = DriverDashboard.lastFrame;
                  if (dash != null) {
                     double gui = mc.getWindow().getGuiScale();
                     double top = dash.y() / gui;
                     double bottom = (dash.y() + 74 * dash.scale()) / gui;
                     double left = dash.x() / gui;
                     double right = (dash.x() + 160 * dash.scale()) / gui;
                     if (left < x + w && right > x && y < bottom && y + h > top) {
                        double banner = 20 * dash.scale() / gui;
                        if (top - banner - h - 4.0 >= 6.0) {
                           y = (int)Math.floor(top - banner - h - 4.0);
                        } else if (top - h - 4.0 >= 6.0) {
                           y = (int)Math.floor(top - h - 4.0);
                        } else if (bottom + 4.0 + h <= g.guiHeight() - 6) {
                           y = (int)Math.ceil(bottom + 4.0);
                        } else {
                           y = top + bottom > g.guiHeight() ? 6 : Math.max(6, g.guiHeight() - h - 6);
                        }
                     }
                  }

                  DashboardStyle.alpha = alpha;

                  try {
                     DashboardStyle.plate(g, x, y, w, h, 3, true);
                     IvfUi.text(g, font, title.getString(), x + 8, y + 6, DashboardStyle.a(-1776412), scale);

                     for (int i = 0; i < lines.size(); i++) {
                        ControlsHelp.Line l = lines.get(i);
                        int ly = y + 20 + i * rowH;
                        IvfUi.text(g, font, l.keys().getString(), x + 8, ly, DashboardStyle.a(-1007600), scale);
                        IvfUi.text(g, font, l.action().getString(), x + 8 + (int)Math.ceil((keyWidth + 12) * scale), ly, DashboardStyle.a(-1776412), scale);
                     }

                     IvfUi.text(g, font, footer.getString(), x + 8, y + h - 11, DashboardStyle.a(-7368817), scale);
                  } finally {
                     DashboardStyle.alpha = 1.0F;
                  }

                  lastCard = lines;
               }
            }
         }
      }
   }

   record Line(Component keys, Component action) {
   }
}
