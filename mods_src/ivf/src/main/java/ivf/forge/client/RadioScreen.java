package ivf.forge.client;

import ivf.forge.IvfClientConfig;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleRadio;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;

public final class RadioScreen extends Screen {
   static final String FIND_URL = "https://1cascade.github.io/zhiroba-covers/";
   private static final int W = 320;
   private static final int KX = 40;
   private static final int KY = 36;
   private static final int LCD_X = 80;
   private static final int LCD_Y = 8;
   private static final int LCD_W = 178;
   private static final int LCD_H = 62;
   private static final int RX = 264;
   private static final int PRESET_Y = 77;
   private static final int DIV_Y = 97;
   private static final int HEAD_Y = 100;
   private static final int LIST_Y = 117;
   private static final int ROW = 13;
   private static final int FIXED = 158;
   private static final int GOOD = -8529089;
   private static final int BAD = -37024;
   private static final int GOLD = -1007600;
   private static final int TEXT = -1776412;
   private static final int MUTED = -7368817;
   private static final int EDGE = -12632257;
   private static final int LCD_BG = -16116726;
   private static final int LCD_DIM = -12621012;
   private static final int LCD_OFF = -15062250;
   private static final int LCD_SCAN = 335544320;
   private static final int WELL = -15461356;
   private static final int ROW_HOVER = -14277082;
   private static final int ROW_ON = -14931432;
   private static final int PRESETS = 6;
   private static final int DOTS = 25;
   private static final int RING = 24;
   private static final int[] DOT_X = new int[25];
   private static final int[] DOT_Y = new int[25];
   private static final int[] DISC_RIM = halves(18);
   private static final int[] DISC_BODY = halves(17);
   private static final int[] DISC_CAP = halves(12);
   private static final int[] DISC_JACK = halves(3);
   private static final int[] DISC_HOLE = halves(1);
   private static final int[] PREV;
   private static final int[] NEXT;
   private static final int[] POWER;
   private static final int[] PLAY;
   private static final int[] NOTE;
   private static final int[] SEARCH;
   private static final int[] CHECK;
   private final Entity vehicle;
   private EditBox address;
   private float volume = 0.7F;
   private boolean aux;
   private boolean dragging;
   private boolean dragMoved;
   private double dragX;
   private double dragY;
   private float dragVolume;
   private int scroll;
   private int rows = 6;
   private int volumeSendTicks;
   private final String[] presets = new String[6];
   private final RadioScreen.Key[] presetKeys = new RadioScreen.Key[6];
   private RadioScreen.Key powerKey;
   private RadioScreen.Key playKey;
   private RadioScreen.Key fm;
   private RadioScreen.Key auxKey;
   private VehicleRadio.State seenState;
   private String seenStatus;
   private String seenTitle;
   private List<String> seenStations;
   private boolean seenAux;
   private boolean cached;
   private Component badge;
   private Component freq;
   private Component station;
   private Component track;
   private Component volumeText;
   private Component othersText;
   private Component header;
   private Component auxHeader;
   private Component vol;
   private Component auxIn;
   private Component othersLabel;
   private Component urlLabel;
   private Component noStations;
   private Component hints;
   private Component flash;
   private int badgeWidth;
   private int trackWidth;
   private int trackColor;
   private int volumeShown = -1;
   private int volumeTextWidth;
   private int othersTextWidth;
   private int signal;
   private int playingRow = -1;
   private int othersLabelWidth;
   private boolean on;
   private boolean trackIcon;
   private long flashUntil;
   private Component[] rowFreq = new Component[0];
   private Component[] rowName = new Component[0];
   private Component[] rowPreset = new Component[0];
   private List<FormattedCharSequence> auxHint = List.of();
   private List<FormattedCharSequence> othersTip = List.of();

   RadioScreen(Entity vehicle) {
      super(Component.translatable("screen.ivf.radio.title"));
      this.vehicle = vehicle;
      VehicleRadio.State s = RadioClient.state(vehicle);
      if (s != null) {
         this.volume = s.volume();
      }

      this.aux = s != null && !s.url().isEmpty() ? !s.url().startsWith("station:") : RadioClient.stations.isEmpty();
      List<? extends String> saved = (List<? extends String>)IvfClientConfig.RADIO_PRESETS.get();

      for (int i = 0; i < 6; i++) {
         String p = i < saved.size() ? saved.get(i) : null;
         this.presets[i] = p != null && p.length() <= 2000 ? p.trim() : "";
      }

      int index = stationIndex(s);
      if (index >= 0) {
         this.scroll = Math.max(0, index - 2);
      }
   }

   private int panelHeight() {
      return 158 + this.rows * 13;
   }

   private int left() {
      LocalPlayer rider = Minecraft.getInstance().player;
      double x = 0.0;
      if (rider != null && this.vehicle instanceof HumveeEntity h && h.seat(rider) >= 0) {
         x = h.variant().seats().get(h.seat(rider)).x();
      } else if (rider == null || rider.getVehicle() != this.vehicle) {
         return (this.width - 320) / 2;
      }

      return x < -0.15 ? this.width - 320 - Math.min(24, (this.width - 320) / 2) : Math.min(24, (this.width - 320) / 2);
   }

   private int top() {
      return (this.height - this.panelHeight()) / 2;
   }

   private int footY() {
      return 117 + this.rows * 13 + 3;
   }

   private static Component label(String key, Object... args) {
      return DashboardStyle.translated(key, args);
   }

   protected void init() {
      this.rows = Math.max(3, Math.min(6, (this.height - 16 - 158) / 13));
      int left = this.left();
      int top = this.top();
      String old = this.address == null ? null : this.address.getValue();
      this.address = new EditBox(this.font, left + 12, top + 117 + 14, 226, 10, Component.translatable("screen.ivf.radio.url"));
      this.address.setMaxLength(2000);
      this.address.setBordered(false);
      this.address.setTextColor(-1776412);
      VehicleRadio.State s = RadioClient.state(this.vehicle);
      this.address.setValue(old != null ? old : (s != null && !s.url().startsWith("station:") ? s.url() : ""));
      this.addRenderableWidget(this.address);
      this.playKey = (RadioScreen.Key)this.addRenderableWidget(
         new RadioScreen.Key(left + 320 - 8 - 66, top + 117 + 10, 66, 16, label("screen.ivf.radio.play"), PLAY, this::playAddress)
      );
      this.playKey.visible = this.aux;
      this.address.visible = this.aux;
      if (this.aux) {
         this.setInitialFocus(this.address);
      }

      for (int i = 0; i < 6; i++) {
         int n = i;
         this.presetKeys[i] = (RadioScreen.Key)this.addRenderableWidget(
            new RadioScreen.Key(left + 80 + i * 30, top + 77, 27, 14, DashboardStyle.literal(String.valueOf(i + 1)), null, () -> this.preset(n))
         );
         this.presetKeys[i].lamp = true;
      }

      ((RadioScreen.Key)this.addRenderableWidget(new RadioScreen.Key(left + 264, top + 8, 23, 16, DashboardStyle.literal("<<"), PREV, () -> this.step(-1))))
         .setTooltip(Tooltip.create(Component.translatable("screen.ivf.radio.prev")));
      ((RadioScreen.Key)this.addRenderableWidget(new RadioScreen.Key(left + 264 + 25, top + 8, 23, 16, DashboardStyle.literal(">>"), NEXT, () -> this.step(1))))
         .setTooltip(Tooltip.create(Component.translatable("screen.ivf.radio.next")));
      this.fm = (RadioScreen.Key)this.addRenderableWidget(new RadioScreen.Key(left + 264, top + 33, 23, 14, DashboardStyle.literal("FM"), null, () -> this.mode(false)));
      this.fm.lamp = true;
      this.auxKey = (RadioScreen.Key)this.addRenderableWidget(
         new RadioScreen.Key(left + 264 + 25, top + 33, 23, 14, DashboardStyle.literal("AUX"), null, () -> this.mode(true))
      );
      this.auxKey.lamp = true;
      this.powerKey = (RadioScreen.Key)this.addRenderableWidget(new RadioScreen.Key(left + 264, top + 77, 48, 14, DashboardStyle.literal("PWR"), POWER, this::power));
      this.powerKey.lamp = true;
      this.powerKey.setTooltip(Tooltip.create(Component.translatable("screen.ivf.radio.power")));
      Component findLabel = label("screen.ivf.radio.find");
      int findWidth = this.font.width(findLabel) + 22;
      ((RadioScreen.Key)this.addRenderableWidget(new RadioScreen.Key(left + 320 - 8 - findWidth, top + 100, findWidth, 14, findLabel, SEARCH, this::openFinder)))
         .setTooltip(Tooltip.create(Component.translatable("screen.ivf.radio.find_tip")));
      this.othersLabel = label("screen.ivf.radio.others");
      this.othersLabelWidth = this.font.width(this.othersLabel);
      int fy = top + this.footY() + 5;
      int lessX = left + 22 + this.othersLabelWidth + 8;
      this.addRenderableWidget(new RadioScreen.Key(lessX, fy, 14, 14, DashboardStyle.literal("-"), null, () -> this.othersVolume(-0.1)));
      this.addRenderableWidget(new RadioScreen.Key(lessX + 46, fy, 14, 14, DashboardStyle.literal("+"), null, () -> this.othersVolume(0.1)));
      Component done = label("gui.done");
      this.addRenderableWidget(new RadioScreen.Key(left + 320 - 8 - 56, fy, 56, 14, done, null, this::onClose));
      this.vol = DashboardStyle.literal("VOL");
      this.auxIn = DashboardStyle.literal("AUX IN");
      this.urlLabel = label(RadioClient.youtube ? "screen.ivf.radio.url_youtube" : "screen.ivf.radio.url");
      this.auxHeader = label("screen.ivf.radio.aux");
      this.noStations = this.fitted(Component.translatable("screen.ivf.radio.no_stations").getString(), 292, false);
      this.hints = this.fitted(Component.translatable("screen.ivf.radio.hints").getString(), 304, false);
      this.auxHint = this.font.split(Component.translatable("screen.ivf.radio.aux_hint"), 304);
      this.othersTip = this.font.split(Component.translatable("screen.ivf.radio.others_tip"), 200);
      this.othersText = null;
      this.cached = false;
      this.presetTooltips();
   }

   private void send(String url, boolean play) {
      VehicleRadio.CHANNEL.sendToServer(new VehicleRadio.Set(this.vehicle.getId(), url, play, this.volume));
      this.volumeSendTicks = 0;
   }

   private void playAddress() {
      String url = this.address.getValue().trim();
      if (!url.isEmpty()) {
         this.send(url, true);
      }
   }

   private void playStation(int index) {
      List<String> names = RadioClient.stations;
      if (index >= 0 && index < names.size()) {
         this.mode(false);
         this.send("station:" + names.get(index), true);
         if (index < this.scroll) {
            this.scroll = index;
         } else if (index >= this.scroll + this.rows) {
            this.scroll = index - this.rows + 1;
         }
      }
   }

   private void step(int direction) {
      int count = RadioClient.stations.size();
      if (count != 0) {
         int now = stationIndex(RadioClient.state(this.vehicle));
         this.playStation(now < 0 ? (direction > 0 ? 0 : count - 1) : Math.floorMod(now + direction, count));
      }
   }

   private void power() {
      VehicleRadio.State s = RadioClient.state(this.vehicle);
      if (s != null && s.playing()) {
         this.send(s.url(), false);
      } else if (this.aux) {
         String url = this.address.getValue().trim();
         if (url.isEmpty() && s != null && !s.url().startsWith("station:")) {
            url = s.url();
         }

         if (!url.isEmpty()) {
            this.send(url, true);
         }
      } else {
         int index = stationIndex(s);
         if (index >= 0) {
            this.playStation(index);
         } else if (!this.presetUrl(0).isEmpty()) {
            this.preset(0);
         } else {
            this.playStation(0);
         }
      }
   }

   private void mode(boolean toAux) {
      this.aux = toAux;
      this.address.visible = this.aux;
      this.playKey.visible = this.aux;
      if (this.aux) {
         this.setFocused(this.address);
      } else {
         this.address.setFocused(false);
         if (this.getFocused() == this.address) {
            this.setFocused(null);
         }
      }

      this.cached = false;
   }

   private String presetUrl(int i) {
      if (!this.presets[i].isEmpty()) {
         return this.presets[i];
      } else {
         List<String> names = RadioClient.stations;
         return i < names.size() ? "station:" + names.get(i) : "";
      }
   }

   private void preset(int i) {
      String url = this.presetUrl(i);
      if (url.isEmpty()) {
         this.flash(Component.translatable("screen.ivf.radio.preset_empty", new Object[]{i + 1}));
      } else {
         if (url.startsWith("station:")) {
            this.mode(false);
         } else {
            this.mode(true);
            this.address.setValue(url);
         }

         this.send(url, true);
      }
   }

   private void pin(int i) {
      VehicleRadio.State s = RadioClient.state(this.vehicle);
      String url = s != null && s.playing() && !s.url().isEmpty() ? s.url() : (this.aux ? this.address.getValue().trim() : "");
      if (!url.isEmpty()) {
         this.presets[i] = url;
         IvfClientConfig.RADIO_PRESETS.set(List.of(this.presets));
         IvfClientConfig.SPEC.save();
         this.presetTooltips();
         this.cached = false;
         this.flash(Component.translatable("screen.ivf.radio.saved", new Object[]{i + 1}));
      }
   }

   private void flash(Component text) {
      this.flash = this.fitted(text.getString(), 158, false);
      this.flashUntil = Util.getMillis() + 2000L;
   }

   private void openFinder() {
      this.minecraft.setScreen(new ConfirmLinkScreen(open -> {
         if (open) {
            Util.getPlatform().openUri("https://1cascade.github.io/zhiroba-covers/");
         }

         this.minecraft.setScreen(this);
      }, "https://1cascade.github.io/zhiroba-covers/", true));
   }

   private void othersVolume(double delta) {
      double next = Math.max(0.0, Math.min(1.0, Math.round(((Double)IvfClientConfig.RADIO_OTHERS_VOLUME.get() + delta) * 10.0) / 10.0));
      IvfClientConfig.RADIO_OTHERS_VOLUME.set(next);
      IvfClientConfig.SPEC.save();
      this.othersText = null;
   }

   private void toggleOthers() {
      IvfClientConfig.RADIO_OTHERS.set(!(Boolean)IvfClientConfig.RADIO_OTHERS.get());
      IvfClientConfig.SPEC.save();
      this.othersText = null;
   }

   private void setVolume(float next) {
      this.volume = Math.max(0.0F, Math.min(1.0F, next));
      this.volumeSendTicks = 6;
   }

   private void sendVolume() {
      this.volumeSendTicks = 0;
      VehicleRadio.State s = RadioClient.state(this.vehicle);
      if (s != null && s.playing()) {
         VehicleRadio.CHANNEL.sendToServer(new VehicleRadio.Set(this.vehicle.getId(), s.url(), true, this.volume));
      }
   }

   public void tick() {
      this.address.tick();
      if (this.volumeSendTicks > 0 && --this.volumeSendTicks == 0 && !this.dragging) {
         this.sendVolume();
      }

      if (this.vehicle.isRemoved() || this.minecraft.player == null || this.minecraft.player.getVehicle() != this.vehicle) {
         this.onClose();
      }
   }

   public void added() {
      super.added();
      HandGestures.radio(true);
   }

   public void removed() {
      super.removed();
      HandGestures.radio(false);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void onClose() {
      if (this.volumeSendTicks > 0) {
         this.sendVolume();
      }

      super.onClose();
   }

   private boolean onKnob(double x, double y) {
      double dx = x - this.left() - 40.0;
      double dy = y - this.top() - 36.0;
      return dx * dx + dy * dy <= 729.0;
   }

   private boolean onList(double x, double y) {
      return !this.aux && x >= this.left() + 8 && x < this.left() + 320 - 8 && y >= this.top() + 117 && y < this.top() + 117 + this.rows * 13;
   }

   private boolean onCheckbox(double x, double y) {
      int fy = this.top() + this.footY() + 5;
      return x >= this.left() + 8 && x < this.left() + 22 + this.othersLabelWidth && y >= fy && y < fy + 14;
   }

   public boolean mouseClicked(double x, double y, int button) {
      if (button == 1) {
         for (int i = 0; i < 6; i++) {
            if (this.presetKeys[i].isMouseOver(x, y)) {
               this.pin(i);
               return true;
            }
         }
      }

      if (button == 0) {
         if (this.onKnob(x, y)) {
            this.dragging = true;
            this.dragMoved = false;
            this.dragX = x;
            this.dragY = y;
            this.dragVolume = this.volume;
            return true;
         }

         if (this.onList(x, y)) {
            int index = this.scroll + (int)((y - this.top() - 117.0) / 13.0);
            if (index < RadioClient.stations.size()) {
               this.playStation(index);
            }

            return true;
         }

         if (this.onCheckbox(x, y)) {
            this.toggleOthers();
            return true;
         }
      }

      return super.mouseClicked(x, y, button);
   }

   public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
      if (this.dragging) {
         double moved = this.dragY - y + (x - this.dragX);
         if (Math.abs(moved) > 2.0) {
            this.dragMoved = true;
         }

         if (this.dragMoved) {
            this.volume = (float)Math.max(0.0, Math.min(1.0, this.dragVolume + moved / 100.0));
         }

         return true;
      } else {
         return super.mouseDragged(x, y, button, dx, dy);
      }
   }

   public boolean mouseReleased(double x, double y, int button) {
      if (this.dragging) {
         this.dragging = false;
         if (this.dragMoved) {
            this.sendVolume();
         } else {
            this.power();
         }

         return true;
      } else {
         return super.mouseReleased(x, y, button);
      }
   }

   public boolean mouseScrolled(double x, double y, double delta) {
      int count = RadioClient.stations.size();
      if (this.onList(x, y)) {
         this.scroll = Math.max(0, Math.min(Math.max(0, count - this.rows), this.scroll - (int)Math.signum(delta)));
         return true;
      } else {
         this.setVolume(this.volume + 0.05F * (float)Math.signum(delta));
         return true;
      }
   }

   public boolean keyPressed(int key, int scan, int modifiers) {
      if (key == 256) {
         return super.keyPressed(key, scan, modifiers);
      } else if (this.aux && this.address.isFocused()) {
         if (key != 257 && key != 335) {
            return super.keyPressed(key, scan, modifiers);
         } else {
            this.playAddress();
            return true;
         }
      } else if (key >= 49 && key < 55) {
         this.preset(key - 49);
         return true;
      } else if (key >= 321 && key < 327) {
         this.preset(key - 321);
         return true;
      } else {
         switch (key) {
            case 32:
               this.power();
               return true;
            case 262:
               this.step(1);
               return true;
            case 263:
               this.step(-1);
               return true;
            case 264:
               this.setVolume(this.volume - 0.05F);
               return true;
            case 265:
               this.setVolume(this.volume + 0.05F);
               return true;
            default:
               return super.keyPressed(key, scan, modifiers);
         }
      }
   }

   private static int stationIndex(VehicleRadio.State s) {
      return s != null && s.url().startsWith("station:") ? RadioClient.stations.indexOf(s.url().substring("station:".length())) : -1;
   }

   private static String frequency(int index) {
      int tenths = 879 + index * 17 % 200;
      return tenths / 10 + "." + tenths % 10;
   }

   private static String host(String url) {
      try {
         String h = URI.create(url).getHost();
         return h == null ? url : (h.startsWith("www.") ? h.substring(4) : h);
      } catch (IllegalArgumentException var2) {
         return url;
      }
   }

   private Component fitted(String text, int width, boolean bold) {
      Style style = bold ? Style.EMPTY.withBold(true) : Style.EMPTY;
      MutableComponent whole = Component.literal(text).withStyle(style);
      if (this.font.width(whole) <= width) {
         return whole;
      } else {
         String cut = this.font.plainSubstrByWidth(text, width);

         while (!cut.isEmpty() && this.font.width(Component.literal(cut + "…").withStyle(style)) > width) {
            cut = cut.substring(0, cut.length() - 1);
         }

         return Component.literal(cut + "…").withStyle(style);
      }
   }

   private void presetTooltips() {
      for (int i = 0; i < 6; i++) {
         if (this.presetKeys[i] != null) {
            String url = this.presetUrl(i);
            String name = url.isEmpty() ? null : (url.startsWith("station:") ? url.substring("station:".length()) : host(url));
            MutableComponent head = name == null
               ? Component.translatable("screen.ivf.radio.preset_empty", new Object[]{i + 1})
               : Component.translatable("screen.ivf.radio.preset", new Object[]{i + 1, name});
            this.presetKeys[i].setTooltip(Tooltip.create(head.copy().append("\n").append(Component.translatable("screen.ivf.radio.preset_help"))));
         }
      }
   }

   private void refresh() {
      VehicleRadio.State s = RadioClient.state(this.vehicle);
      String status = RadioClient.status(this.vehicle);
      String title = RadioClient.title(this.vehicle);
      List<String> names = RadioClient.stations;
      int shown = Math.round(this.volume * 100.0F);
      if (shown != this.volumeShown) {
         this.volumeShown = shown;
         this.volumeText = DashboardStyle.literal("VOL " + shown);
         this.volumeTextWidth = this.font.width(this.volumeText);
      }

      if (this.othersText == null) {
         this.othersText = DashboardStyle.literal(Math.round((Double)IvfClientConfig.RADIO_OTHERS_VOLUME.get() * 100.0) + "%");
         this.othersTextWidth = this.font.width(this.othersText);
      }

      if (!this.cached || s != this.seenState || status != this.seenStatus || title != this.seenTitle || names != this.seenStations || this.aux != this.seenAux
         )
       {
         if (s != this.seenState && s != null && !this.dragging && this.volumeSendTicks == 0) {
            this.volume = s.volume();
         }

         if (names != this.seenStations) {
            this.rowFreq = new Component[names.size()];
            this.rowName = new Component[names.size()];
            this.rowPreset = new Component[names.size()];

            for (int i = 0; i < names.size(); i++) {
               this.rowFreq[i] = DashboardStyle.literal(frequency(i));
               this.rowName[i] = this.fitted(names.get(i), 224, false);
            }

            this.header = label("screen.ivf.radio.stations_count", names.size());
            this.presetTooltips();
         }

         this.cached = true;
         this.seenState = s;
         this.seenStatus = status;
         this.seenTitle = title;
         this.seenStations = names;
         this.seenAux = this.aux;

         for (int i = 0; i < names.size(); i++) {
            this.rowPreset[i] = null;

            for (int p = 0; p < 6; p++) {
               if (this.presetUrl(p).equals("station:" + names.get(i))) {
                  this.rowPreset[i] = DashboardStyle.literal("P" + (p + 1));
                  break;
               }
            }
         }

         String url = s == null ? "" : s.url();
         int index = stationIndex(s);
         this.on = s != null && s.playing();
         this.playingRow = this.on ? index : -1;
         boolean isStation = url.startsWith("station:");
         boolean youtube = s != null && s.source() == 2;
         String badgeText = isStation ? "FM" : (youtube ? "YT" : (url.isEmpty() ? (this.aux ? "AUX" : "FM") : "AUX"));
         this.badge = DashboardStyle.literal(badgeText);
         this.badgeWidth = this.font.width(this.badge) + 4;
         String freqText = isStation ? (index < 0 ? "--.-" : frequency(index)) + " MHz" : (youtube ? "YOUTUBE" : (url.isEmpty() ? "--.- MHz" : null));
         this.freq = freqText != null ? DashboardStyle.literal(freqText) : label("screen.ivf.radio.link");
         String stationText = isStation ? url.substring("station:".length()) : (youtube ? "YouTube" : (url.isEmpty() ? null : host(url)));
         this.station = stationText == null
            ? this.fitted(Component.translatable("screen.ivf.radio.no_source").getString(), 166, false)
            : this.fitted(stationText, 166, true);
         boolean playing = status.equals("radio.ivf.status.playing");
         boolean error = status.startsWith("radio.ivf.error");
         boolean titled = title != null && !title.isBlank() && !title.equals(stationText);
         this.trackIcon = this.on && !error && titled;
         this.track = (Component)(this.trackIcon ? Component.literal(title) : this.fitted(Component.translatable(status).getString(), 166, false));
         this.trackWidth = this.font.width(this.track);
         this.trackColor = error ? -37024 : (!playing && !this.trackIcon ? (this.on ? -1007600 : -12621012) : -8529089);
         this.signal = !error && this.on ? (playing ? 4 : (status.equals("radio.ivf.status.far") ? 1 : 2)) : 0;

         for (int i = 0; i < 6; i++) {
            this.presetKeys[i].lit = this.on && this.presetUrl(i).equals(url);
         }

         this.fm.lit = !this.aux;
         this.auxKey.lit = this.aux;
         this.powerKey.lit = this.on;
      }
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      long now = Util.getMillis();
      this.refresh();
      int left = this.left();
      int top = this.top();
      int h = this.panelHeight();
      DashboardStyle.plate(g, left, top, 320, h, 4, true);
      this.drawKnob(g, left + 40, top + 36, this.onKnob(mouseX, mouseY));
      drawIcon(g, POWER, left + 40 - 14, top + 36 + 27, this.on ? -8529089 : -7368817);
      DashboardStyle.text(g, this.vol, left + 40 - 4, top + 36 + 28, -7368817, 1);
      this.drawLcd(g, left + 80, top + 8, now);
      disc(g, left + 264 + 4, top + 59, DISC_JACK, -12632257);
      disc(g, left + 264 + 4, top + 59, DISC_HOLE, -16777216);
      DashboardStyle.text(g, this.auxIn, left + 264 + 11, top + 57, -7368817, 1);
      g.fill(left + 8, top + 97, left + 320 - 8, top + 97 + 1, -12632257);
      DashboardStyle.text(g, this.aux ? this.auxHeader : this.header, left + 8, top + 100 + 4, -1776412, 1);
      if (this.aux) {
         this.drawAux(g, left, top);
      } else {
         this.drawList(g, left, top, mouseX, mouseY, now);
      }

      int fy = top + this.footY();
      g.fill(left + 8, fy, left + 320 - 8, fy + 1, -12632257);
      int row = fy + 5;
      boolean others = (Boolean)IvfClientConfig.RADIO_OTHERS.get();
      DashboardStyle.plate(g, left + 8, row + 2, 10, 10, 1, -12632257, -15461356, -15461356, -15461356, false);
      if (others) {
         drawIcon(g, CHECK, left + 9, row + 4, -8529089);
      }

      DashboardStyle.text(g, this.othersLabel, left + 22, row + 4, others ? -1776412 : -7368817, 1);
      int lessX = left + 22 + this.othersLabelWidth + 8;
      DashboardStyle.text(g, this.othersText, lessX + 14 + (32 - this.othersTextWidth) / 2, row + 4, others ? -1776412 : -7368817, 1);
      g.drawString(this.font, this.hints, left + 8, fy + 24, -7368817, false);
      super.render(g, mouseX, mouseY, partialTick);
      if (this.onCheckbox(mouseX, mouseY)) {
         this.setTooltipForNextRenderPass(this.othersTip);
      }
   }

   private void drawKnob(GuiGraphics g, int cx, int cy, boolean hover) {
      int lit = this.volume <= 0.0F ? -1 : Math.round(this.volume * 24.0F);

      for (int i = 0; i < 25; i++) {
         g.fill(cx + DOT_X[i] - 1, cy + DOT_Y[i] - 1, cx + DOT_X[i] + 1, cy + DOT_Y[i] + 1, i <= lit ? (this.on ? -8529089 : -12621012) : -13882324);
      }

      disc(g, cx, cy + 2, DISC_RIM, 1711276032);
      disc(g, cx, cy, DISC_RIM, !hover && !this.dragging ? -11908534 : -9803158);
      disc(g, cx, cy, DISC_BODY, -14277082);
      disc(g, cx, cy, DISC_CAP, !hover && !this.dragging ? -13421773 : -12698050);
      double a = Math.toRadians(225.0F - 270.0F * this.volume);
      double ca = Math.cos(a);
      double sa = Math.sin(a);

      for (int d = 4; d <= 10; d += 2) {
         int px = cx + (int)Math.round(ca * d);
         int py = cy - (int)Math.round(sa * d);
         g.fill(px - 1, py - 1, px + 1, py + 1, this.on ? -8529089 : -1776412);
      }
   }

   private void drawLcd(GuiGraphics g, int x, int y, long now) {
      g.fill(x, y, x + 178, y + 62, -12632257);
      g.fill(x + 1, y + 1, x + 178 - 1, y + 62 - 1, -16116726);
      int ink = this.on ? -8529089 : -12621012;
      g.fill(x + 6, y + 5, x + 6 + this.badgeWidth, y + 14, ink);
      DashboardStyle.text(g, this.badge, x + 8, y + 7, -16116726, 1);
      DashboardStyle.text(g, this.freq, x + 10 + this.badgeWidth, y + 7, ink, 1);
      boolean blink = this.signal == 2 && now / 400L % 2L == 0L;

      for (int i = 0; i < 4; i++) {
         int bx = x + 178 - 21 + i * 4;
         int bh = 2 + i * 2;
         g.fill(bx, y + 14 - bh, bx + 3, y + 14, i < this.signal && !blink ? -8529089 : -15062250);
      }

      g.drawString(this.font, this.station, x + 6, y + 18, this.on ? -8529089 : -12621012, false);
      if (this.flash != null && now < this.flashUntil) {
         g.drawString(this.font, this.flash, x + 6, y + 31, -1007600, false);
      } else if (this.trackIcon) {
         drawIcon(g, NOTE, x + 6, y + 31, -8529089);
         int tx = x + 14;
         int tw = 158;
         if (this.trackWidth <= tw) {
            g.drawString(this.font, this.track, tx, y + 31, this.trackColor, false);
         } else {
            int gap = 30;
            int offset = (int)(now / 40L % (this.trackWidth + gap));
            g.enableScissor(tx, y + 29, tx + tw, y + 41);
            g.drawString(this.font, this.track, tx - offset, y + 31, this.trackColor, false);
            g.drawString(this.font, this.track, tx - offset + this.trackWidth + gap, y + 31, this.trackColor, false);
            g.disableScissor();
         }
      } else {
         g.drawString(this.font, this.track, x + 6, y + 31, this.trackColor, false);
      }

      int lit = Math.round(this.volume * 20.0F);

      for (int i = 0; i < 20; i++) {
         int sx = x + 6 + i * 5;
         g.fill(sx, y + 46, sx + 4, y + 52, i < lit ? (i >= 16 ? -1007600 : ink) : -15062250);
      }

      DashboardStyle.text(g, this.volumeText, x + 178 - 6 - this.volumeTextWidth, y + 46, ink, 1);

      for (int sy = y + 2; sy < y + 62 - 1; sy += 2) {
         g.fill(x + 1, sy, x + 178 - 1, sy + 1, 335544320);
      }
   }

   private void drawList(GuiGraphics g, int left, int top, int mouseX, int mouseY, long now) {
      int x = left + 8;
      int y = top + 117;
      int w = 304;
      int count = this.rowName.length;
      g.fill(x, y, x + w, y + this.rows * 13, -15461356);
      if (count == 0) {
         g.drawString(this.font, this.noStations, x + 6, y + 3, -7368817, false);
      } else {
         this.scroll = Math.max(0, Math.min(Math.max(0, count - this.rows), this.scroll));

         for (int r = 0; r < this.rows && this.scroll + r < count; r++) {
            int i = this.scroll + r;
            int ry = y + r * 13;
            boolean playing = i == this.playingRow;
            boolean hover = mouseX >= x && mouseX < x + w && mouseY >= ry && mouseY < ry + 13;
            if (playing || hover) {
               g.fill(x, ry, x + w, ry + 13, playing ? -14931432 : -14277082);
            }

            if (playing) {
               g.fill(x, ry, x + 2, ry + 13, -8529089);
            }

            DashboardStyle.text(g, this.rowFreq[i], x + 8, ry + 4, playing ? -8529089 : -7368817, 1);
            g.drawString(this.font, this.rowName[i], x + 44, ry + 3, playing ? -8529089 : -1776412, false);
            if (this.rowPreset[i] != null) {
               DashboardStyle.text(g, this.rowPreset[i], x + w - 30, ry + 4, -7368817, 1);
            }

            if (playing) {
               for (int b = 0; b < 3; b++) {
                  int bh = 2 + (int)((Math.sin(now * 0.012 + b * 1.7) + 1.0) * 2.5);
                  int bx = x + w - 14 + b * 3;
                  g.fill(bx, ry + 10 - bh, bx + 2, ry + 10, -8529089);
               }
            }
         }

         if (count > this.rows) {
            int track = this.rows * 13;
            int thumb = Math.max(8, track * this.rows / count);
            int ty = y + (track - thumb) * this.scroll / Math.max(1, count - this.rows);
            g.fill(x + w - 3, y, x + w - 1, y + track, -14277082);
            g.fill(x + w - 3, ty, x + w - 1, ty + thumb, -7368817);
         }
      }
   }

   private void drawAux(GuiGraphics g, int left, int top) {
      int x = left + 8;
      int y = top + 117;
      DashboardStyle.text(g, this.urlLabel, x, y + 1, -7368817, 1);
      DashboardStyle.plate(g, x, y + 10, 234, 16, 1, this.address.isFocused() ? -9803158 : -12632257, -15461356, -15461356, -15461356, false);
      int lines = Math.min(this.auxHint.size(), Math.max(1, (this.rows * 13 - 30) / 10));

      for (int i = 0; i < lines; i++) {
         g.drawString(this.font, this.auxHint.get(i), x, y + 30 + i * 10, -7368817, false);
      }
   }

   private static void drawIcon(GuiGraphics g, int[] icon, int x, int y, int color) {
      for (int i = 2; i < icon.length; i += 3) {
         g.fill(x + icon[i], y + icon[i + 1], x + icon[i] + icon[i + 2], y + icon[i + 1] + 1, color);
      }
   }

   private static void disc(GuiGraphics g, int cx, int cy, int[] half, int color) {
      int r = half.length / 2;

      for (int dy = -r; dy <= r; dy++) {
         g.fill(cx - half[dy + r], cy + dy, cx + half[dy + r], cy + dy + 1, color);
      }
   }

   private static int[] halves(int r) {
      int[] h = new int[2 * r + 1];

      for (int dy = -r; dy <= r; dy++) {
         h[dy + r] = (int)Math.round(Math.sqrt(r * r - dy * dy + 0.25));
      }

      return h;
   }

   private static int[] icon(String... rows) {
      ArrayList<Integer> runs = new ArrayList<>();
      runs.add(rows[0].length());
      runs.add(rows.length);

      for (int y = 0; y < rows.length; y++) {
         int x = 0;

         while (x < rows[y].length()) {
            if (rows[y].charAt(x) != '#') {
               x++;
            } else {
               int start = x;

               while (x < rows[y].length() && rows[y].charAt(x) == '#') {
                  x++;
               }

               runs.add(start);
               runs.add(y);
               runs.add(x - start);
            }
         }
      }

      return runs.stream().mapToInt(Integer::intValue).toArray();
   }

   static {
      for (int i = 0; i < 25; i++) {
         double a = Math.toRadians(225.0 - 270.0 * i / 24.0);
         DOT_X[i] = (int)Math.round(Math.cos(a) * 24.0);
         DOT_Y[i] = (int)(-Math.round(Math.sin(a) * 24.0));
      }

      PREV = icon("#.....#", "#....##", "#...###", "#..####", "#...###", "#....##", "#.....#");
      NEXT = icon("#.....#", "##....#", "###...#", "####..#", "###...#", "##....#", "#.....#");
      POWER = icon("...#...", ".#.#.#.", "#..#..#", "#.....#", "#.....#", ".#...#.", "..###..");
      PLAY = icon("#....", "##...", "###..", "####.", "###..", "##...", "#....");
      NOTE = icon("..##.", "..#.#", "..#..", "..#..", ".##..", "###..", ".#...");
      SEARCH = icon(".###...", "#...#..", "#...#..", "#...#..", ".###...", "....##.", ".....##");
      CHECK = icon("......#", ".....##", "#...##.", "##.##..", ".###...", "..#....");
   }

   static final class Key extends AbstractButton {
      private final Component label;
      private final int labelWidth;
      final int[] icon;
      private final Runnable action;
      boolean lamp;
      boolean lit;

      Key(int x, int y, int w, int h, Component label, int[] icon, Runnable action) {
         super(x, y, w, h, label);
         this.icon = icon;
         this.action = action;
         this.label = icon != null && w < 40 ? null : label;
         this.labelWidth = this.label == null ? 0 : Minecraft.getInstance().font.width(this.label);
      }

      public void onPress() {
         this.action.run();
      }

      protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
         boolean hover = this.active && this.isHoveredOrFocused();
         int x = this.getX();
         int y = this.getY();
         DashboardStyle.plate(
            g,
            x,
            y,
            this.width,
            this.height,
            2,
            hover ? -9803158 : -11908534,
            hover ? -12698050 : -13619152,
            hover ? -11513776 : -12698050,
            -14277082,
            false
         );
         if (this.lamp) {
            g.fill(x + 4, y - 3, x + this.width - 4, y - 2, this.lit ? -8529089 : -13882324);
         }

         int color = !this.active ? -7368817 : (this.lit ? -8529089 : -1776412);
         int iconWidth = this.icon == null ? 0 : this.icon[0];
         int content = iconWidth + (this.icon != null && this.label != null ? 4 : 0) + this.labelWidth;
         int cx = x + (this.width - content) / 2;
         if (this.icon != null) {
            RadioScreen.drawIcon(g, this.icon, cx, y + (this.height - this.icon[1]) / 2, color);
            cx += iconWidth + 4;
         }

         if (this.label != null) {
            DashboardStyle.text(g, this.label, cx, y + (this.height - 7) / 2 + 1, color, 1);
         }
      }

      protected void updateWidgetNarration(NarrationElementOutput output) {
         this.defaultButtonNarrationText(output);
      }
   }
}
