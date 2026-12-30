package ivf.forge.vehicle;

import ivf.forge.IvfServerConfig;
import ivf.forge.vehicle.radio.RadioLibrary;
import ivf.forge.vehicle.radio.RadioPacer;
import ivf.forge.vehicle.radio.RadioTimeline;
import ivf.forge.vehicle.radio.YoutubeFetch;
import ivf.humvee.HumveeVariant;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf",
   bus = Bus.MOD
)
public final class VehicleRadio {
   public static final int MAX_URL = 2000;
   public static final int URL = 0;
   public static final int STATION = 1;
   public static final int YOUTUBE = 2;
   public static final int MAX_AUDIO = 262144;
   public static final String STATION_PREFIX = "station:";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "radio"), () -> "2", "2"::equals, "2"::equals
   );
   public static Consumer<VehicleRadio.State> clientReceiver = s -> {};
   public static Consumer<VehicleRadio.Audio> clientAudio = a -> {};
   public static Consumer<VehicleRadio.Stations> clientStations = s -> {};
   private static final Map<Entity, VehicleRadio.Stored> RADIOS = new WeakHashMap<>();
   private static final Map<Entity, VehicleRadio.Feed> FEEDS = new WeakHashMap<>();
   private static int pumpTicks;
   private static final Map<UUID, Long> LAST_SET = new HashMap<>();
   private static int sessions;
   private static boolean registered;

   private VehicleRadio() {
   }

   @SubscribeEvent
   public static void setup(FMLCommonSetupEvent event) {
      event.enqueueWork(VehicleRadio::register);
   }

   public static synchronized void register() {
      if (!registered) {
         registered = true;
         CHANNEL.registerMessage(0, VehicleRadio.Set.class, VehicleRadio::encode, VehicleRadio::decode, (s, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> {
               ServerPlayer player = c.getSender();
               if (player != null) {
                  request(player, s);
               }
            });
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
         CHANNEL.registerMessage(1, VehicleRadio.State.class, VehicleRadio::encodeState, VehicleRadio::decodeState, (s, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> clientReceiver.accept(s));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
         CHANNEL.registerMessage(2, VehicleRadio.Listen.class, (l, b) -> {
            b.writeVarInt(l.entity());
            b.writeVarInt(l.session());
            b.writeBoolean(l.on());
         }, b -> new VehicleRadio.Listen(b.readVarInt(), b.readVarInt(), b.readBoolean()), (l, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> {
               ServerPlayer player = c.getSender();
               if (player != null) {
                  listen(player, l);
               }
            });
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
         CHANNEL.registerMessage(3, VehicleRadio.Audio.class, (a, b) -> {
            b.writeVarInt(a.entity());
            b.writeVarInt(a.session());
            b.writeBoolean(a.start());
            b.writeByteArray(a.data());
         }, b -> new VehicleRadio.Audio(b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readByteArray(262144)), (a, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> clientAudio.accept(a));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
         CHANNEL.registerMessage(4, VehicleRadio.Stations.class, (s, b) -> {
            b.writeCollection(s.names(), (w, n) -> w.writeUtf(n, 64));
            b.writeBoolean(s.youtube());
         }, b -> new VehicleRadio.Stations(b.readList(r -> r.readUtf(64)), b.readBoolean()), (s, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> clientStations.accept(s));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      }
   }

   public static boolean fitted(Entity vehicle) {
      return vehicle instanceof HumveeEntity h && !h.variant().bike() && h.variant() != HumveeVariant.QUAD || vehicle instanceof Bmp2Entity;
   }

   static void request(ServerPlayer player, VehicleRadio.Set s) {
      Entity vehicle = player.level().getEntity(s.entity());
      if (vehicle != null && player.getVehicle() == vehicle && fitted(vehicle)) {
         if (!IvfServerConfig.radioEnabled()) {
            player.displayClientMessage(Component.translatable("message.ivf.radio.disabled"), true);
         } else {
            long now = player.level().getGameTime();
            Long last = LAST_SET.get(player.getUUID());
            if (last == null || now - last >= 5L || now < last) {
               LAST_SET.put(player.getUUID(), now);
               String url = s.url() == null ? "" : s.url().trim();
               int source = 0;
               String refusal;
               if (url.startsWith("station:")) {
                  source = 1;
                  refusal = RadioLibrary.station(url.substring("station:".length())) == null ? "message.ivf.radio.no_station" : null;
               } else if (YoutubeFetch.isYoutube(url)) {
                  source = 2;
                  String id = url.length() > Math.min(2000, IvfServerConfig.radioMaxUrlLength()) ? null : YoutubeFetch.videoId(url);
                  refusal = id == null ? "message.ivf.radio.url_youtube" : (!RadioLibrary.youtubeAvailable() ? "message.ivf.radio.youtube_off" : null);
                  if (id != null) {
                     url = YoutubeFetch.canonical(id);
                  }
               } else {
                  refusal = refusal(url);
               }

               if (s.playing() && refusal != null) {
                  player.displayClientMessage(Component.translatable(refusal), true);
               } else {
                  float volume = Math.max(0.0F, Math.min(1.0F, Float.isFinite(s.volume()) ? s.volume() : 1.0F));
                  VehicleRadio.Stored old = RADIOS.get(vehicle);
                  VehicleRadio.Stored next;
                  if (!s.playing() || old != null && old.playing() && old.url().equals(url)) {
                     if (old == null) {
                        next = new VehicleRadio.Stored(
                           refusal == null ? url : "", s.playing() && refusal == null, volume, ++sessions, System.currentTimeMillis(), source, "", ""
                        );
                     } else {
                        next = new VehicleRadio.Stored(
                           old.url(), s.playing(), volume, old.session(), old.startedMs(), old.source(), s.playing() ? old.note() : "", old.title()
                        );
                        if (!s.playing()) {
                           FEEDS.remove(vehicle);
                        }
                     }
                  } else {
                     long started = System.currentTimeMillis();

                     next = switch (source) {
                        case 1 -> new VehicleRadio.Stored(url, true, volume, ++sessions, started, 1, "", url.substring("station:".length()));
                        case 2 -> new VehicleRadio.Stored(url, true, volume, ++sessions, started, 2, "radio.ivf.status.youtube_loading", "");
                        default -> new VehicleRadio.Stored(url, true, volume, ++sessions, started, 0, "", "");
                     };
                     FEEDS.remove(vehicle);
                     if (source == 1) {
                        FEEDS.put(vehicle, new VehicleRadio.Feed(next.title()));
                     }

                     if (source == 2) {
                        FEEDS.put(vehicle, new VehicleRadio.Feed(null));
                        fetch(player.server, vehicle, next);
                     }
                  }

                  RADIOS.put(vehicle, next);
                  CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> vehicle), state(vehicle, next));
               }
            }
         }
      }
   }

   private static void fetch(MinecraftServer server, Entity vehicle, VehicleRadio.Stored asked) {
      String id = asked.url().substring(asked.url().indexOf("v=") + 2);
      RadioLibrary.youtube(server, id, r -> {
         VehicleRadio.Stored now = RADIOS.get(vehicle);
         if (now != null && now.session() == asked.session() && now.playing() && !vehicle.isRemoved()) {
            VehicleRadio.Stored next;
            if (r.error() != null) {
               FEEDS.remove(vehicle);
               next = new VehicleRadio.Stored(now.url(), false, now.volume(), now.session(), now.startedMs(), 2, r.error(), "");
            } else {
               long start = System.currentTimeMillis();
               VehicleRadio.Feed feed = FEEDS.computeIfAbsent(vehicle, v -> new VehicleRadio.Feed(null));
               feed.own = RadioTimeline.playlist(List.of(new RadioTimeline.Entry(r.file(), r.durationMs(), r.title())), start);
               next = new VehicleRadio.Stored(now.url(), now.playing(), now.volume(), now.session(), start, 2, "", r.title() == null ? "" : r.title());
            }

            RADIOS.put(vehicle, next);
            CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> vehicle), state(vehicle, next));
         }
      });
   }

   static void listen(ServerPlayer player, VehicleRadio.Listen l) {
      Entity vehicle = player.level().getEntity(l.entity());
      VehicleRadio.Feed feed = vehicle == null ? null : FEEDS.get(vehicle);
      VehicleRadio.Stored stored = vehicle == null ? null : RADIOS.get(vehicle);
      if (feed != null && stored != null) {
         if (!l.on()) {
            feed.listeners.remove(player);
         } else if (stored.session() == l.session() && stored.playing() && near(player, vehicle) && feed.listeners.size() < 128) {
            feed.listeners.put(player, new RadioPacer());
         }
      }
   }

   private static boolean near(ServerPlayer player, Entity vehicle) {
      double r = IvfServerConfig.radioRadius() + 24.0;
      return player.level() == vehicle.level() && player.distanceToSqr(vehicle) <= r * r;
   }

   static void pump() {
      if (!FEEDS.isEmpty() && ++pumpTicks % 2 == 0) {
         long now = System.currentTimeMillis();
         int cap = IvfServerConfig.radioPlayerKilobytes() * 1024 / 10;
         HashMap<ServerPlayer, int[]> budgets = new HashMap<>();

         for (Entry<Entity, VehicleRadio.Feed> e : new ArrayList<>(FEEDS.entrySet())) {
            Entity vehicle = e.getKey();
            VehicleRadio.Feed feed = e.getValue();
            VehicleRadio.Stored stored = RADIOS.get(vehicle);
            if (vehicle.isRemoved() || stored == null || !stored.playing()) {
               FEEDS.remove(vehicle);
            } else if (!feed.listeners.isEmpty()) {
               RadioTimeline timeline = feed.timeline();
               int id = vehicle.getId();
               int session = stored.session();
               Iterator<Entry<ServerPlayer, RadioPacer>> it = feed.listeners.entrySet().iterator();

               while (it.hasNext()) {
                  Entry<ServerPlayer, RadioPacer> l = it.next();
                  ServerPlayer player = l.getKey();
                  if (player.hasDisconnected() || !near(player, vehicle)) {
                     it.remove();
                  } else if (timeline != null) {
                     int[] budget = budgets.computeIfAbsent(player, p -> new int[]{cap});
                     if (budget[0] > 0) {
                        budget[0] -= l.getValue()
                           .step(
                              now,
                              timeline,
                              RadioLibrary::track,
                              budget[0],
                              (start, data, from, length) -> CHANNEL.send(
                                 PacketDistributor.PLAYER.with(() -> player),
                                 new VehicleRadio.Audio(id, session, start, Arrays.copyOfRange(data, from, from + length))
                              )
                           );
                     }
                  }
               }
            }
         }
      }
   }

   static VehicleRadio.Stations stations() {
      return new VehicleRadio.Stations(RadioLibrary.stationNames(), RadioLibrary.youtubeAvailable());
   }

   public static int reload(CommandSourceStack source) {
      RadioLibrary.reload(source.getServer(), report -> {
         source.sendSuccess(() -> Component.translatable("command.ivf.radio.reloaded", new Object[]{report}), true);
         CHANNEL.send(PacketDistributor.ALL.noArg(), stations());
      });
      return 1;
   }

   public static String refusal(String url) {
      if (url.isEmpty()) {
         return "message.ivf.radio.url_empty";
      } else if (url.length() > Math.min(2000, IvfServerConfig.radioMaxUrlLength())) {
         return "message.ivf.radio.url_long";
      } else {
         URI uri;
         try {
            uri = new URI(url);
         } catch (Exception var8) {
            return "message.ivf.radio.url_bad";
         }

         String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
         if ((scheme.equals("http") || scheme.equals("https")) && uri.getHost() != null) {
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            List<? extends String> allowed = IvfServerConfig.radioAllowedHosts();
            if (allowed.isEmpty()) {
               return null;
            } else {
               for (String entry : allowed) {
                  String a = entry.trim().toLowerCase(Locale.ROOT);
                  if (!a.isEmpty() && (host.equals(a) || host.endsWith("." + a))) {
                     return null;
                  }
               }

               return "message.ivf.radio.host_denied";
            }
         } else {
            return "message.ivf.radio.url_bad";
         }
      }
   }

   private static VehicleRadio.State state(Entity vehicle, VehicleRadio.Stored s) {
      return new VehicleRadio.State(
         vehicle.getId(),
         s.url(),
         s.playing(),
         s.volume(),
         s.session(),
         Math.max(0L, System.currentTimeMillis() - s.startedMs()),
         (float)IvfServerConfig.radioRadius(),
         s.source(),
         s.note(),
         s.title()
      );
   }

   private static void encode(VehicleRadio.Set s, FriendlyByteBuf b) {
      b.writeVarInt(s.entity());
      b.writeUtf(s.url(), 2000);
      b.writeBoolean(s.playing());
      b.writeFloat(s.volume());
   }

   private static VehicleRadio.Set decode(FriendlyByteBuf b) {
      return new VehicleRadio.Set(b.readVarInt(), b.readUtf(2000), b.readBoolean(), b.readFloat());
   }

   private static void encodeState(VehicleRadio.State s, FriendlyByteBuf b) {
      b.writeVarInt(s.entity());
      b.writeUtf(s.url(), 2000);
      b.writeBoolean(s.playing());
      b.writeFloat(s.volume());
      b.writeVarInt(s.session());
      b.writeVarLong(s.elapsedMs());
      b.writeFloat(s.radius());
      b.writeByte(s.source());
      b.writeUtf(s.note(), 128);
      b.writeUtf(s.title(), 256);
   }

   private static VehicleRadio.State decodeState(FriendlyByteBuf b) {
      return new VehicleRadio.State(
         b.readVarInt(),
         b.readUtf(2000),
         b.readBoolean(),
         b.readFloat(),
         b.readVarInt(),
         b.readVarLong(),
         b.readFloat(),
         b.readByte(),
         b.readUtf(128),
         b.readUtf(256)
      );
   }

   public record Audio(int entity, int session, boolean start, byte[] data) {
   }

   @EventBusSubscriber(
      modid = "ivf"
   )
   static final class Events {
      @SubscribeEvent
      static void track(StartTracking event) {
         VehicleRadio.Stored s = VehicleRadio.RADIOS.get(event.getTarget());
         if (s != null && (s.playing() || !s.note().isEmpty()) && event.getEntity() instanceof ServerPlayer player) {
            VehicleRadio.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), VehicleRadio.state(event.getTarget(), s));
         }
      }

      @SubscribeEvent
      static void left(EntityLeaveLevelEvent event) {
         if (!event.getLevel().isClientSide()) {
            VehicleRadio.RADIOS.remove(event.getEntity());
            VehicleRadio.FEEDS.remove(event.getEntity());
         }
      }

      @SubscribeEvent
      static void logout(PlayerLoggedOutEvent event) {
         VehicleRadio.LAST_SET.remove(event.getEntity().getUUID());

         for (VehicleRadio.Feed f : VehicleRadio.FEEDS.values()) {
            f.listeners.remove(event.getEntity());
         }
      }

      @SubscribeEvent
      static void login(PlayerLoggedInEvent event) {
         if (event.getEntity() instanceof ServerPlayer p) {
            VehicleRadio.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), VehicleRadio.stations());
         }
      }

      @SubscribeEvent
      static void tick(ServerTickEvent event) {
         if (event.phase == Phase.END) {
            VehicleRadio.pump();
         }
      }

      @SubscribeEvent
      static void started(ServerStartedEvent event) {
         MinecraftServer server = event.getServer();
         RadioLibrary.reload(server, report -> {
            LoggerFactory.getLogger("IVF radio").info("IVF radio: {}", report);
            VehicleRadio.CHANNEL.send(PacketDistributor.ALL.noArg(), VehicleRadio.stations());
         });
      }

      @SubscribeEvent
      static void stopping(ServerStoppingEvent event) {
         VehicleRadio.FEEDS.clear();
         VehicleRadio.RADIOS.clear();
      }
   }

   private static final class Feed {
      final String station;
      RadioTimeline own;
      final Map<ServerPlayer, RadioPacer> listeners = new HashMap<>();

      Feed(String station) {
         this.station = station;
      }

      RadioTimeline timeline() {
         if (this.station == null) {
            return this.own;
         } else {
            RadioLibrary.Station s = RadioLibrary.station(this.station);
            return s == null ? null : s.timeline();
         }
      }
   }

   public record Listen(int entity, int session, boolean on) {
   }

   public record Set(int entity, String url, boolean playing, float volume) {
   }

   public record State(int entity, String url, boolean playing, float volume, int session, long elapsedMs, float radius, int source, String note, String title) {
   }

   public record Stations(List<String> names, boolean youtube) {
   }

   private record Stored(String url, boolean playing, float volume, int session, long startedMs, int source, String note, String title) {
   }
}
