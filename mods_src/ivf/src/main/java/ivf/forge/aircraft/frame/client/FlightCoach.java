package ivf.forge.aircraft.frame.client;

import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.ah1z.client.Ah1zTssClient;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.mi8.client.Mi8WeaponsClient;
import ivf.forge.client.DashboardStyle;
import ivf.forge.client.SeatKeyMapping;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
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
public final class FlightCoach {
   public static final int TEXT = -1776412;
   public static final int GOLD = -1007600;
   public static final int MUTED = -7368817;
   public static final int BAD = -37024;
   public static final int GOOD = -8529089;
   public static final KeyMapping CARD = new SeatKeyMapping(
      "key.ivf_aircraft.controls_card", FlightCoach.CardContext.COACHED, Type.KEYSYM, 72, "key.categories.ivf_aircraft"
   );
   private static final List<FlightCoach.Coach> COACHES = new ArrayList<>();
   public static volatile String lastHint = "";
   public static volatile String lastPanel = "";
   public static volatile boolean cardDrawn;
   public static volatile boolean drawnElsewhere;
   public static volatile boolean readOffPanel;
   private static String seatKind = "";
   private static int cardTicks;

   public static void register(FlightCoach.Coach coach) {
      COACHES.add(coach);
   }

   public static Component hintNow() {
      Minecraft mc = Minecraft.getInstance();
      if (hintsOn() && mc.player != null && mc.level != null) {
         AircraftEntity e = flown(mc);
         if (e != null) {
            List<Component> lines = coach(e).hints(e);
            return lines.isEmpty() ? null : lines.get(0);
         } else {
            return mc.player.getVehicle() == null && mc.player.getMainHandItem().isEmpty() ? outside(mc) : null;
         }
      } else {
         return null;
      }
   }

   public static Object[] weaponsNow() {
      Minecraft mc = Minecraft.getInstance();
      AircraftEntity e = flown(mc);
      if (e != null) {
         return coach(e).weaponsNow(e);
      } else {
         Object[] heli = Mi8WeaponsClient.weaponsNow();
         return heli != null ? heli : Ah1zTssClient.weaponsNow();
      }
   }

   private FlightCoach() {
   }

   public static Component key(KeyMapping k) {
      Key key = k.getKey();
      if (k.getKeyModifier() == KeyModifier.NONE && key.getType() == Type.KEYSYM) {
         int c = key.getValue();
         if (c >= 65 && c <= 90 || c >= 48 && c <= 57 || c == 39 || c >= 44 && c <= 47 || c == 59 || c == 61 || c >= 91 && c <= 93 || c == 96) {
            return Component.literal(String.valueOf((char)c));
         }
      }

      return k.getTranslatedKeyMessage().copy();
   }

   private static float scale(float base) {
      double gui = Minecraft.getInstance().getWindow().getGuiScale();
      return (float)Math.max(base * 0.5, Math.min(base * 1.34, base * 2.0F / gui));
   }

   public static Component t(String key, Object... args) {
      return Component.translatable(key, args);
   }

   @SubscribeEvent
   public static void keys(RegisterKeyMappingsEvent event) {
      event.register(CARD);
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> MinecraftForge.EVENT_BUS.addListener(FlightCoach::tick));
   }

   @SubscribeEvent
   public static void overlays(RegisterGuiOverlaysEvent event) {
      event.registerAboveAll("aircraft_coach", (gui, g, partial, width, height) -> {
         Minecraft mc = Minecraft.getInstance();
         if (!mc.options.hideGui && mc.screen == null) {
            render(g, mc, width, height);
         }
      });
   }

   private static FlightCoach.Coach coach(AircraftEntity e) {
      for (FlightCoach.Coach c : COACHES) {
         if (c.owns(e)) {
            return c;
         }
      }

      return null;
   }

   private static boolean hintsOn() {
      try {
         return (Boolean)IvfClientConfig.FLIGHT_HINTS.get();
      } catch (IllegalStateException var1) {
         return true;
      }
   }

   private static AircraftEntity flown(Minecraft mc) {
      if (mc.player != null && mc.player.getVehicle() instanceof AircraftEntity e) {
         FlightCoach.Coach c = coach(e);
         return c != null && e.getControllingPassenger() == mc.player ? e : null;
      } else {
         return null;
      }
   }

   private static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         AircraftEntity e = flown(mc);
         String kind = e == null ? "" : e.getType().toString();

         while (CARD.consumeClick()) {
         }

         if (!kind.equals(seatKind)) {
            seatKind = kind;
            cardTicks = 0;
            if (!kind.isEmpty() && firstTime("aircraft:" + kind)) {
               cardTicks = 220;
            }
         } else if (cardTicks > 0 && !mc.isPaused()) {
            cardTicks--;
         }

         if (CARD.isDown()) {
            cardTicks = 0;
         }
      }
   }

   private static boolean firstTime(String role) {
      try {
         if (!(Boolean)IvfClientConfig.BOARDING_HELP.get()) {
            return false;
         } else {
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
      } catch (IllegalStateException var3) {
         return false;
      }
   }

   private static void render(GuiGraphics g, Minecraft mc, int width, int height) {
      Font font = mc.font;
      lastHint = "";
      lastPanel = "";
      cardDrawn = false;
      if (!drawnElsewhere) {
         AircraftEntity e = flown(mc);
         if (e == null) {
            if (hintsOn() && mc.player != null && mc.player.getVehicle() == null && mc.player.getMainHandItem().isEmpty()) {
               Component line = outside(mc);
               if (line != null) {
                  hint(g, font, width, height, List.of(line));
               }
            }
         } else {
            FlightCoach.Coach c = coach(e);
            if (CARD.isDown() || cardTicks > 0) {
               card(g, font, c.card(e), width, height, CARD.isDown() ? 1.0F : Math.min(1.0F, cardTicks / 20.0F));
            }

            if (hintsOn()) {
               List<Component> lines = c.hints(e);
               if (!lines.isEmpty()) {
                  hint(g, font, width, height, lines);
               }

               FlightCoach.Panel panel = c.weapons(e);
               if (panel != null) {
                  panel(g, font, panel, width, height);
               }
            }
         }
      }
   }

   private static Component outside(Minecraft mc) {
      for (AircraftEntity other : mc.level.getEntitiesOfClass(AircraftEntity.class, mc.player.getBoundingBox().inflate(10.0))) {
         FlightCoach.Coach c = coach(other);
         Component line = c == null ? null : c.outside(other);
         if (line != null) {
            return line;
         }
      }

      return null;
   }

   private static void hint(GuiGraphics g, Font font, int width, int height, List<Component> lines) {
      lastHint = String.join(" | ", lines.stream().map(Component::getString).toList());
      float main = scale(1.0F);
      int y = height - 84 - (int)Math.ceil(9.0F * main);

      for (int i = 0; i < lines.size(); i++) {
         float k = i == 0 ? main : main * 0.8F;
         Component text = lines.get(i);
         float fit = Math.min(1.0F, (width - 12) / Math.max(1.0F, font.width(text) * k));
         k *= fit;
         int w = (int)Math.ceil(font.width(text) * k);
         int h = (int)Math.ceil(9.0F * k);
         int x = (width - w) / 2;
         g.fill(x - 3, y - 2, x + w + 3, y + h + 1, -1879048192);
         g.pose().pushPose();
         g.pose().translate(x, y, 0.0F);
         g.pose().scale(k, k, 1.0F);
         g.drawString(font, text, 0, 0, i == 0 ? -1 : -3618616, false);
         g.pose().popPose();
         y -= (int)Math.ceil(9.0F * main * 0.8F) + 4;
      }
   }

   private static void card(GuiGraphics g, Font font, List<FlightCoach.Line> lines, int width, int height, float alpha) {
      if (!lines.isEmpty() && !(alpha < 0.08F)) {
         cardDrawn = true;
         Component title = t("hud.ivf_aircraft.card.title");
         Component foot = t("hud.ivf_aircraft.card.hold", key(CARD));
         float k = scale(0.75F);
         int room = height - 110;
         int columns = 1;

         int perColumn;
         for (perColumn = lines.size(); columns < 3 && (perColumn * 10 + 30) * k > room; perColumn = (lines.size() + columns - 1) / columns) {
            columns++;
         }

         int[] keyW = new int[columns];
         int[] actW = new int[columns];

         for (int i = 0; i < lines.size(); i++) {
            int c = i / perColumn;
            keyW[c] = Math.max(keyW[c], font.width(lines.get(i).keys()));
            actW[c] = Math.max(actW[c], font.width(lines.get(i).action()));
         }

         int natural = 0;

         for (int c = 0; c < columns; c++) {
            natural += keyW[c] + 6 + actW[c] + (c > 0 ? 14 : 0);
         }

         natural = Math.max(natural, Math.max(font.width(title), font.width(foot)));
         k = Math.min(k, Math.min((float)(width - 28) / natural, (float)room / (perColumn * 10 + 30)));
         int w = (int)Math.ceil(natural * k) + 14;
         int h = (int)Math.ceil((perColumn * 10 + 30) * k) + 8;
         int x = 6;
         int y = Math.max(4, (height - 100 - h) / 2);
         DashboardStyle.alpha = alpha;

         try {
            DashboardStyle.plate(g, x, y, w, h, 3, true);
            text(g, font, title, x + 7, y + 5, DashboardStyle.a(-1776412), k);
            float cx = x + 7;

            for (int c = 0; c < columns; c++) {
               int r = 0;

               while (true) {
                  if (r < perColumn) {
                     int i = c * perColumn + r;
                     if (i < lines.size()) {
                        FlightCoach.Line l = lines.get(i);
                        int ly = y + 5 + (int)((14 + r * 10) * k);
                        text(g, font, l.keys(), (int)cx, ly, DashboardStyle.a(-1007600), k);
                        text(g, font, l.action(), (int)(cx + (keyW[c] + 6) * k), ly, DashboardStyle.a(-1776412), k);
                        r++;
                        continue;
                     }
                  }

                  cx += (keyW[c] + 6 + actW[c] + 14) * k;
                  break;
               }
            }

            text(g, font, foot, x + 7, y + 5 + (int)((16 + perColumn * 10) * k), DashboardStyle.a(-7368817), k);
         } finally {
            DashboardStyle.alpha = 1.0F;
         }
      }
   }

   private static void panel(GuiGraphics g, Font font, FlightCoach.Panel p, int width, int height) {
      float k = scale(0.6F);
      int w = 0;
      ArrayList<Component> all = new ArrayList<>();

      for (FlightCoach.Row r : p.rows()) {
         all.add(r.text());
      }

      all.addAll(p.keys());
      if (p.blocked() != null) {
         all.add(p.blocked());
      }

      lastPanel = String.join(" | ", all.stream().map(Component::getString).toList());

      for (Component c : all) {
         w = Math.max(w, font.width(c));
      }

      k = Math.min(k, width * 0.3F / Math.max(1, w));
      float row = 10.0F * k;
      int n = all.size();
      int pw = (int)Math.ceil(w * k) + 12;
      int h = (int)Math.ceil(n * row + (p.keys().isEmpty() ? 0.0F : 3.0F * k)) + 9;
      int x = width - pw - 4;
      int y = Math.max(4, height - 110 - h);
      DashboardStyle.plate(g, x, y, pw, h, 3, true);
      float ly = y + 5;

      for (FlightCoach.Row r : p.rows()) {
         text(g, font, r.text(), x + 6, ly, r.colour(), k);
         ly += row;
      }

      if (!p.keys().isEmpty()) {
         ly += 3.0F * k;
      }

      for (Component c : p.keys()) {
         text(g, font, c, x + 6, ly, -7368817, k);
         ly += row;
      }

      if (p.blocked() != null) {
         text(g, font, p.blocked(), x + 6, ly, -37024, k);
      }
   }

   private static void text(GuiGraphics g, Font font, Component text, int x, float y, int colour, float k) {
      double gui = Minecraft.getInstance().getWindow().getGuiScale();
      y = (float)(Math.round(y * gui) / gui);
      g.pose().pushPose();
      g.pose().translate(x, y, 0.0F);
      g.pose().scale(k, k, 1.0F);
      g.drawString(font, text, 0, 0, colour, false);
      g.pose().popPose();
   }

   static enum CardContext implements IKeyConflictContext {
      COACHED;

      public boolean isActive() {
         Minecraft mc = Minecraft.getInstance();
         return mc.screen == null && mc.player != null && mc.player.getVehicle() instanceof AircraftEntity a && FlightCoach.coach(a) != null;
      }

      public boolean conflicts(IKeyConflictContext other) {
         return other == this || other == AircraftClient.SHARED;
      }
   }

   public interface Coach {
      boolean owns(AircraftEntity var1);

      List<Component> hints(AircraftEntity var1);

      default Component outside(AircraftEntity e) {
         return null;
      }

      List<FlightCoach.Line> card(AircraftEntity var1);

      FlightCoach.Panel weapons(AircraftEntity var1);

      default Object[] weaponsNow(AircraftEntity e) {
         return null;
      }
   }

   public record Line(Component keys, Component action) {
   }

   public record Panel(List<FlightCoach.Row> rows, List<Component> keys, Component blocked) {
   }

   public record Row(Component text, int colour) {
   }
}
