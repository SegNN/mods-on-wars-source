package ivf.forge.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.IvfClientConfig;
import ivf.forge.client.radio.RadioStream;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleRadio;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeSpec;
import ivf.humvee.dash.CabinDash;
import ivf.humvee.dash.DashPainter;
import ivf.humvee.dash.RadioPanel;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import java.nio.ShortBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.InputEvent.MouseButton.Pre;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Vector3f;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.EXTEfx;
import org.lwjgl.system.MemoryUtil;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class RadioClient {
   public static final KeyMapping KEY = new KeyMapping(
      "key.ivf.radio", VehicleKeyContext.ANY_VEHICLE, Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories.ivf"
   );
   static final int MAX_VOICES = 4;
   static final int BUFFERS = 8;
   static final double AIM_REACH = 2.6;
   static final double AIM_RADIUS = 0.2;
   private static final Map<Integer, RadioClient.Known> STATES = new HashMap<>();
   private static final Map<Integer, RadioClient.Voice> VOICES = new HashMap<>();
   private static boolean aimed;
   private static int pointed;
   private static long pointedMs;
   private static long clickMs;
   private static long handMs;
   private static float volume = -1.0F;
   private static int volumeTicks;
   private static int ticks;
   static List<String> stations = List.of();
   static boolean youtube;
   static final double RADIO_HYSTERESIS = 8.0;

   private RadioClient() {
   }

   static void receive(VehicleRadio.State s) {
      STATES.put(s.entity(), new RadioClient.Known(s, System.currentTimeMillis()));
   }

   static void audio(VehicleRadio.Audio a) {
      RadioClient.Voice v = VOICES.get(a.entity());
      if (v != null && v.push != null && v.session == a.session()) {
         v.push.offer(a.start(), a.data());
      }
   }

   static VehicleRadio.State state(Entity vehicle) {
      RadioClient.Known k = vehicle == null ? null : STATES.get(vehicle.getId());
      return k == null ? null : k.state();
   }

   static String status(Entity vehicle) {
      VehicleRadio.State s = state(vehicle);
      if (s != null && !s.note().isEmpty()) {
         return s.note();
      } else if (s != null && s.playing()) {
         RadioClient.Voice v = VOICES.get(vehicle.getId());
         if (v == null) {
            return "radio.ivf.status.far";
         } else if (v.stream.error() != null) {
            return v.stream.error();
         } else {
            return v.playing ? "radio.ivf.status.playing" : "radio.ivf.status.buffering";
         }
      } else {
         return "radio.ivf.status.off";
      }
   }

   static String title(Entity vehicle) {
      RadioClient.Voice v = VOICES.get(vehicle.getId());
      if (v != null && v.stream.title() != null) {
         return v.stream.title();
      } else {
         VehicleRadio.State s = state(vehicle);
         return s != null && !s.title().isEmpty() ? s.title() : null;
      }
   }

   static Vec3 headUnit(Entity vehicle, float partial) {
      try {
         Vec3 panel = RadioPanel.centre(cluster(vehicle));
         if (panel != null) {
            return (vehicle instanceof HumveeEntity h
                  ? VehicleWorld.get(h.level()).rendered(h, partial).snapshot().bodies().get(h.rig().car().chassis().id())
                  : ((Bmp2Entity)vehicle).assembly().binding().renderFrame(partial).snapshot().bodies().get(((Bmp2Entity)vehicle).rig().hull().id()))
               .worldPoint(panel);
         }

         if (vehicle instanceof HumveeEntity h) {
            Vec3 seat = h.variant().seats().get(0);
            BodyState root = VehicleWorld.get(h.level()).rendered(h, partial).snapshot().bodies().get(h.rig().car().chassis().id());
            return root.worldPoint(new Vec3(0.0, seat.y() + 0.45, seat.z() + 0.6));
         }

         if (vehicle instanceof Bmp2Entity b) {
            TrackedSpec spec = b.spec();
            int driver = 0;

            for (int i = 0; i < spec.seats().size(); i++) {
               if (spec.seat(i).role() == TrackedSpec.SeatRole.DRIVER && !spec.seat(i).turret()) {
                  driver = i;
                  break;
               }
            }

            Vec3 seat = spec.seat(driver).position();
            BodyState hull = b.assembly().binding().renderFrame(partial).snapshot().bodies().get(b.rig().hull().id());
            return hull.worldPoint(new Vec3(seat.x() * 0.5, seat.y() + 0.45, seat.z() + 0.6));
         }
      } catch (RuntimeException var8) {
      }

      net.minecraft.world.phys.Vec3 p = vehicle.getPosition(partial);
      return new Vec3(p.x, p.y + 1.2, p.z);
   }

   static CabinDash.Cluster cluster(Entity vehicle) {
      if (vehicle instanceof HumveeEntity h) {
         return CabinDash.of(h.variant().family());
      } else if (vehicle instanceof Bmp2Entity b) {
         String model = b.spec().modelId();
         int colon = model.indexOf(58);
         return CabinDash.of("track:" + (colon < 0 ? model : model.substring(0, colon)));
      } else {
         return null;
      }
   }

   public static void pointed(int part) {
      pointed = part;
      pointedMs = System.currentTimeMillis();
   }

   private static int under() {
      return aimed ? (System.currentTimeMillis() - pointedMs < 250L ? pointed : 2) : 0;
   }

   public static void panel(Entity vehicle, DashPainter.Readings r) {
      VehicleRadio.State s = state(vehicle);
      Minecraft mc = Minecraft.getInstance();
      boolean own = mc.player != null && mc.player.getVehicle() == vehicle;
      r.tuned = s != null && s.playing();
      r.volume = own && volume >= 0.0F ? volume : (s == null ? 0.7F : s.volume());
      if (own) {
         r.pointed = under();
      }

      if (r.tuned) {
         for (int i = 0; i < 6 && r.station == 0; i++) {
            if (preset(i).equals(s.url())) {
               r.station = i + 1;
            }
         }

         if (r.station == 0 && s.url().startsWith("station:")) {
            r.station = 1 + Math.max(0, stations.indexOf(s.url().substring("station:".length())));
         }
      }
   }

   private static String preset(int i) {
      List<? extends String> saved = (List<? extends String>)IvfClientConfig.RADIO_PRESETS.get();
      String p = i < saved.size() ? saved.get(i) : null;
      if (p != null && !p.isBlank() && p.trim().length() <= 2000) {
         return p.trim();
      } else {
         return i < stations.size() ? "station:" + stations.get(i) : "";
      }
   }

   private static void send(Entity vehicle, String url, boolean play) {
      VehicleRadio.State s = state(vehicle);
      VehicleRadio.CHANNEL.sendToServer(new VehicleRadio.Set(vehicle.getId(), url, play, volume >= 0.0F ? volume : (s == null ? 0.7F : s.volume())));
      volumeTicks = 0;
   }

   private static void open(Minecraft mc) {
      mc.setScreen(new RadioScreen(mc.player.getVehicle()));
   }

   private static void press(Minecraft mc, boolean open) {
      long now = System.currentTimeMillis();
      if (now - clickMs >= 200L) {
         clickMs = now;
         Entity vehicle = mc.player.getVehicle();
         int part = under();
         VehicleRadio.State s = state(vehicle);
         mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.LEVER_CLICK, 1.7F, 0.25F));
         if (!open && part != 2 && part != 0) {
            HandGestures.radio(true);
            handMs = now + 520L;
            if (part != 1) {
               String url = preset(part - 3);
               if (url.isEmpty()) {
                  open(mc);
               } else {
                  send(vehicle, url, true);
               }
            } else {
               if (s != null && s.playing()) {
                  send(vehicle, s.url(), false);
               } else {
                  String url = s != null && !s.url().isEmpty() ? s.url() : preset(0);
                  if (url.isEmpty()) {
                     open(mc);
                  } else {
                     send(vehicle, url, true);
                  }
               }
            }
         } else {
            open(mc);
         }
      }
   }

   static double openness(Entity vehicle) {
      if (vehicle instanceof HumveeEntity h) {
         List<HumveeSpec.Panel> panels = h.variant().panels();
         int doors = 0;
         int open = 0;
         int mask = h.telemetry == null ? 0 : h.telemetry.doors();

         for (int i = 0; i < panels.size(); i++) {
            if (!panels.get(i).mesh().equals("stand")) {
               doors++;
               if ((mask & 1 << i) != 0) {
                  open++;
               }
            }
         }

         return doors == 0 ? 1.0 : (open == 0 ? 0.0 : 0.5 + 0.5 * open / doors);
      } else if (vehicle instanceof Bmp2Entity b) {
         int hatches = b.spec().hatches().size();
         int open = 0;

         for (int ix = 0; ix < hatches; ix++) {
            if (b.crew().open(ix)) {
               open++;
            }
         }

         return hatches == 0 ? 1.0 : (open == 0 ? 0.0 : 0.5 + 0.5 * open / hatches);
      } else {
         return 1.0;
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.player != null) {
            while (KEY.consumeClick()) {
               if (mc.screen == null && VehicleRadio.fitted(mc.player.getVehicle())) {
                  mc.setScreen(new RadioScreen(mc.player.getVehicle()));
               }
            }

            aimed = aim(mc);
            if (handMs != 0L && System.currentTimeMillis() > handMs) {
               handMs = 0L;
               if (!(mc.screen instanceof RadioScreen)) {
                  HandGestures.radio(false);
               }
            }

            if (volumeTicks > 0 && --volumeTicks == 0) {
               Entity v = mc.player.getVehicle();
               VehicleRadio.State s = v == null ? null : state(v);
               if (s != null && s.playing()) {
                  send(v, s.url(), true);
               }
            }

            if (volume >= 0.0F && volumeTicks == 0) {
               Entity v = mc.player.getVehicle();
               VehicleRadio.State s = v == null ? null : state(v);
               if (s == null || Math.abs(s.volume() - volume) < 0.005F) {
                  volume = -1.0F;
               }
            }

            boolean update = ++ticks % 2 == 0;
            if (update) {
               choose(mc);
            }

            for (RadioClient.Voice v : VOICES.values()) {
               v.feed();
               if (update) {
                  v.place(mc);
               }
            }
         } else {
            if (!VOICES.isEmpty() || !STATES.isEmpty()) {
               stopAll();
            }
         }
      }
   }

   private static void choose(Minecraft mc) {
      ArrayList<Entity> wanted = new ArrayList<>();
      ArrayList<Integer> gone = new ArrayList<>();

      for (Entry<Integer, RadioClient.Known> e : STATES.entrySet()) {
         Entity vehicle = mc.level.getEntity(e.getKey());
         VehicleRadio.State s = e.getValue().state();
         if (vehicle == null || vehicle.isRemoved() || !VehicleRadio.fitted(vehicle)) {
            gone.add(e.getKey());
         } else if (s.playing() && !s.url().isEmpty() && s.note().isEmpty()) {
            boolean own = mc.player.getVehicle() == vehicle;
            if ((own || (Boolean)IvfClientConfig.RADIO_OTHERS.get())
               && (own || mc.player.distanceTo(vehicle) < s.radius() + 8.0F + (VOICES.containsKey(e.getKey()) ? 8.0 : 0.0))) {
               wanted.add(vehicle);
            }
         }
      }

      for (int id : gone) {
         STATES.remove(id);
      }

      wanted.sort(Comparator.comparingDouble(v -> v == mc.player.getVehicle() ? -1.0 : mc.player.distanceToSqr(v)));
      HashSet<Integer> keep = new HashSet<>();

      for (int i = 0; i < Math.min(4, wanted.size()); i++) {
         keep.add(wanted.get(i).getId());
      }

      Iterator<Entry<Integer, RadioClient.Voice>> it = VOICES.entrySet().iterator();

      while (it.hasNext()) {
         Entry<Integer, RadioClient.Voice> ex = it.next();
         RadioClient.Known s = STATES.get(ex.getKey());
         if (!keep.contains(ex.getKey()) || s == null || s.state().session() != ex.getValue().session || !s.state().url().equals(ex.getValue().url)) {
            ex.getValue().close();
            it.remove();
         }
      }

      for (int id : keep) {
         if (!VOICES.containsKey(id)) {
            RadioClient.Known k = STATES.get(id);
            RadioClient.Voice voice = RadioClient.Voice.open(k.state(), k.state().elapsedMs() + System.currentTimeMillis() - k.receivedMs());
            if (voice != null) {
               VOICES.put(id, voice);
            }
         }
      }
   }

   static void stopAll() {
      for (RadioClient.Voice v : VOICES.values()) {
         v.close();
      }

      VOICES.clear();
      STATES.clear();
      aimed = false;
      stations = List.of();
      youtube = false;
      volume = -1.0F;
      volumeTicks = 0;
      handMs = 0L;
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut event) {
      stopAll();
   }

   @SubscribeEvent
   public static void unloaded(Unload event) {
      if (event.getLevel().isClientSide()) {
         stopAll();
      }
   }

   private static boolean aim(Minecraft mc) {
      Entity vehicle = mc.player.getVehicle();
      if (mc.screen == null && VehicleRadio.fitted(vehicle)) {
         if (System.currentTimeMillis() - pointedMs < 250L) {
            return pointed != 0;
         } else if (RadioPanel.item(cluster(vehicle)) != null && !Boolean.getBoolean("ivf.dash.off")) {
            return false;
         } else {
            Camera camera = mc.gameRenderer.getMainCamera();
            net.minecraft.world.phys.Vec3 eye = camera.getPosition();
            Vector3f look = camera.getLookVector();
            Vec3 unit = headUnit(vehicle, 1.0F);
            double dx = unit.x() - eye.x;
            double dy = unit.y() - eye.y;
            double dz = unit.z() - eye.z;
            double along = dx * look.x() + dy * look.y() + dz * look.z();
            if (!(along <= 0.0) && !(along > 2.6)) {
               double off2 = dx * dx + dy * dy + dz * dz - along * along;
               return off2 < 0.04000000000000001;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void use(InteractionKeyMappingTriggered event) {
      Minecraft mc = Minecraft.getInstance();
      if ((event.isUseItem() || event.isAttack()) && pressable(mc)) {
         event.setCanceled(true);
         event.setSwingHand(false);
         press(mc, event.isUseItem());
      }
   }

   private static boolean pressable(Minecraft mc) {
      return aimed && mc.screen == null && mc.player != null && mc.getOverlay() == null && VehicleRadio.fitted(mc.player.getVehicle());
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void button(Pre event) {
      Minecraft mc = Minecraft.getInstance();
      if (event.getAction() == 1 && event.getButton() <= 1 && pressable(mc)) {
         event.setCanceled(true);
         press(mc, event.getButton() == 1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void wheel(MouseScrollingEvent event) {
      Minecraft mc = Minecraft.getInstance();
      if (pressable(mc) && event.getScrollDelta() != 0.0) {
         event.setCanceled(true);
         VehicleRadio.State s = state(mc.player.getVehicle());
         float now = volume >= 0.0F ? volume : (s == null ? 0.7F : s.volume());
         volume = Math.max(0.0F, Math.min(1.0F, Math.round((now + 0.05F * (float)Math.signum(event.getScrollDelta())) * 20.0F) / 20.0F));
         volumeTicks = 6;
      }
   }

   @SubscribeEvent
   public static void overlay(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (aimed && mc.player != null && !mc.options.hideGui && mc.screen == null) {
         int part = under();
         GuiGraphics g = event.getGuiGraphics();
         boolean on = state(mc.player.getVehicle()) != null && state(mc.player.getVehicle()).playing();
         Component text = part == 1
            ? DashboardStyle.translated(on ? "hint.ivf.radio.off" : "hint.ivf.radio.on")
            : (part >= 3 ? DashboardStyle.translated("hint.ivf.radio.preset", part - 3 + 1) : DashboardStyle.translated("hint.ivf.radio"));
         int w = mc.font.width(text) + 12;
         int h = 14;
         int x = event.getWindow().getGuiScaledWidth() / 2 - w / 2;
         int y = event.getWindow().getGuiScaledHeight() / 2 + 10;
         DashboardStyle.plate(g, x, y, w, h, 1, true);
         g.drawString(mc.font, text, x + 6, y + 3, -1776412, false);
      }
   }

   static {
      VehicleRadio.clientReceiver = RadioClient::receive;
      VehicleRadio.clientAudio = RadioClient::audio;
      VehicleRadio.clientStations = s -> {
         stations = List.copyOf(s.names());
         youtube = s.youtube();
      };
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   static final class Keys {
      @SubscribeEvent
      static void keys(RegisterKeyMappingsEvent e) {
         e.register(RadioClient.KEY);
      }
   }

   private record Known(VehicleRadio.State state, long receivedMs) {
   }

   private static final class Voice {
      final String url;
      final int session;
      final RadioStream stream;
      final RadioStream.Push push;
      final int source;
      int filter;
      final ArrayDeque<Integer> free = new ArrayDeque<>();
      final int[] buffers;
      final ShortBuffer upload;
      final Entity vehicle;
      float volume;
      boolean playing;

      private Voice(VehicleRadio.State s, Entity vehicle, long skipMs, int source, int[] buffers) {
         this.url = s.url();
         this.session = s.session();
         this.volume = s.volume();
         this.vehicle = vehicle;
         this.source = source;
         this.buffers = buffers;

         for (int b : buffers) {
            this.free.add(b);
         }

         this.upload = MemoryUtil.memAllocShort(48000);
         this.push = s.source() == 0 ? null : new RadioStream.Push();
         this.stream = this.push == null ? new RadioStream(this.url, skipMs) : new RadioStream(this.push);
         this.stream.start();
         if (this.push != null) {
            VehicleRadio.CHANNEL.sendToServer(new VehicleRadio.Listen(s.entity(), this.session, true));
         }

         if (ALC.getCapabilities().ALC_EXT_EFX) {
            this.filter = EXTEfx.alGenFilters();
            EXTEfx.alFilteri(this.filter, 32769, 1);
            EXTEfx.alFilterf(this.filter, 1, 1.0F);
            EXTEfx.alFilterf(this.filter, 2, 1.0F);
            AL10.alSourcei(source, 131077, this.filter);
            if (AL10.alGetError() != 0) {
               EXTEfx.alDeleteFilters(this.filter);
               this.filter = 0;
            }
         }

         AL10.alSourcef(source, 4129, 0.0F);
         AL10.alSourcef(source, 4106, 0.0F);
         AL10.alSourcei(source, 4103, 0);
      }

      static RadioClient.Voice open(VehicleRadio.State s, long skipMs) {
         Minecraft mc = Minecraft.getInstance();
         Entity vehicle = mc.level == null ? null : mc.level.getEntity(s.entity());
         if (vehicle == null) {
            return null;
         } else {
            AL10.alGetError();
            int source = AL10.alGenSources();
            if (AL10.alGetError() != 0) {
               return null;
            } else {
               int[] buffers = new int[8];
               AL10.alGenBuffers(buffers);
               if (AL10.alGetError() != 0) {
                  AL10.alDeleteSources(source);
                  return null;
               } else {
                  return new RadioClient.Voice(s, vehicle, skipMs, source, buffers);
               }
            }
         }
      }

      void feed() {
         int processed = AL10.alGetSourcei(this.source, 4118);

         for (int i = 0; i < processed; i++) {
            this.free.add(AL10.alSourceUnqueueBuffers(this.source));
         }

         RadioStream.Chunk chunk;
         while (!this.free.isEmpty() && (chunk = this.stream.queue.poll()) != null) {
            int buffer = this.free.poll();
            this.upload.clear();
            this.upload.put(chunk.pcm(), 0, Math.min(chunk.length(), this.upload.capacity())).flip();
            AL10.alBufferData(buffer, 4353, this.upload, chunk.rate());
            AL10.alSourceQueueBuffers(this.source, buffer);
         }

         int queued = AL10.alGetSourcei(this.source, 4117);
         boolean running = AL10.alGetSourcei(this.source, 4112) == 4114;
         if (!running && (queued >= 2 || queued > 0 && this.stream.finished())) {
            AL10.alSourcePlay(this.source);
            running = true;
         }

         this.playing = running && queued > 0;
      }

      void place(Minecraft mc) {
         RadioClient.Known k = RadioClient.STATES.get(this.vehicle.getId());
         if (k != null) {
            this.volume = k.state().volume();
         }

         float category = mc.options.getSoundSourceVolume(SoundSource.RECORDS);
         boolean inside = mc.player.getVehicle() == this.vehicle;
         double high = 1.0;
         double gain;
         if (inside) {
            AL10.alSourcei(this.source, 514, 1);
            AL10.alSource3f(this.source, 4100, 0.0F, 0.0F, 0.0F);
            gain = 1.0;
         } else {
            Vec3 unit = RadioClient.headUnit(this.vehicle, 1.0F);
            net.minecraft.world.phys.Vec3 listener = mc.gameRenderer.getMainCamera().getPosition();
            AL10.alSourcei(this.source, 514, 0);
            AL10.alSource3f(this.source, 4100, (float)unit.x(), (float)unit.y(), (float)unit.z());
            double open = RadioClient.openness(this.vehicle);
            double radius = (k == null ? 32.0F : k.state().radius()) * (0.5 + 0.5 * open);
            double distance = Math.sqrt(
               Math.pow(unit.x() - listener.x, 2.0) + Math.pow(unit.y() - listener.y, 2.0) + Math.pow(unit.z() - listener.z, 2.0)
            );
            gain = (0.35 + 0.5 * open) * Math.max(0.0, 1.0 - distance / radius) * (Double)IvfClientConfig.RADIO_OTHERS_VOLUME.get();
            high = 0.15 + 0.75 * open;
         }

         AL10.alSourcef(this.source, 4106, (float)Math.max(0.0, Math.min(1.0, gain * this.volume * category)));
         if (this.filter != 0) {
            EXTEfx.alFilterf(this.filter, 2, (float)high);
            AL10.alSourcei(this.source, 131077, this.filter);
         }
      }

      void close() {
         this.stream.stop();
         if (this.push != null && Minecraft.getInstance().getConnection() != null) {
            try {
               VehicleRadio.CHANNEL.sendToServer(new VehicleRadio.Listen(this.vehicle.getId(), this.session, false));
            } catch (RuntimeException var2) {
            }
         }

         AL10.alSourceStop(this.source);
         AL10.alSourcei(this.source, 4105, 0);
         if (this.filter != 0) {
            AL10.alSourcei(this.source, 131077, 0);
            EXTEfx.alDeleteFilters(this.filter);
         }

         AL10.alDeleteSources(this.source);
         AL10.alDeleteBuffers(this.buffers);
         MemoryUtil.memFree(this.upload);
      }
   }
}
