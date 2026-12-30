package ivf.forge.vehicle;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntListIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import ivf.forge.IvfServerConfig;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.api.IvfFleetApi;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf"
)
public final class FarVehicles {
   private static final Logger LOG = LoggerFactory.getLogger(FarVehicles.class);
   private static final String VERSION = "1";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "far"), () -> "1", NetworkRegistry.acceptMissingOr("1"), NetworkRegistry.acceptMissingOr("1")
   );
   public static final int PERIOD = 5;
   private static final int MOST = 64;
   private static final int LEFT_MOST = 512;
   private static final int MISSING_TICKS = 100;
   private static final int OVERLAP = 32;
   public static final int AIR = 1;
   public static final int WRECK = 2;
   public static final int FLIES = 4;
   public static final int LOOK = 8;
   public static final int LEFT = 16;
   public static Consumer<FarVehicles.Update> receiver = u -> {};
   public static BiConsumer<ServerPlayer, FarVehicles.Update> watch;
   private static final Map<ServerLevel, FarVehicles.Fleet> FLEETS = new IdentityHashMap<>();
   private static final Map<ServerPlayer, FarVehicles.Viewer> VIEWERS = new IdentityHashMap<>();
   private static boolean broken;
   private static final List<FarVehicles.Seen> CHOSEN = new ArrayList<>();
   private static final Map<FarVehicles.Seen, Double> DISTANCE = new IdentityHashMap<>();

   private FarVehicles() {
   }

   public static void register() {
      CHANNEL.messageBuilder(FarVehicles.Update.class, 0, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FarVehicles::encode)
         .decoder(FarVehicles::decode)
         .consumerMainThread((u, c) -> receiver.accept(u))
         .add();
   }

   static void encode(FarVehicles.Update u, FriendlyByteBuf b) {
      b.writeBoolean(u.reset());
      b.writeVarInt(u.gone().length);

      for (int key : u.gone()) {
         b.writeVarInt(key);
      }

      b.writeVarInt(u.entries().size());

      for (FarVehicles.Entry e : u.entries()) {
         b.writeVarInt(e.key());
         b.writeVarInt(e.entity());
         b.writeByte(e.flags() | (e.look() != null ? 8 : 0));
         if (e.look() != null) {
            b.writeUtf(e.look().model(), 64);
            b.writeUtf(e.look().paint(), 64);
            b.writeVarInt(e.look().kits());
         }

         b.writeInt((int)Math.round(e.x() * 32.0));
         b.writeInt((int)Math.round(e.y() * 32.0));
         b.writeInt((int)Math.round(e.z() * 32.0));
         float sign = e.qw() < 0.0F ? -1.0F : 1.0F;
         unit(b, e.qx() * sign);
         unit(b, e.qy() * sign);
         unit(b, e.qz() * sign);
         b.writeByte(Math.round(e.turret() / (float) (Math.PI * 2) * 256.0F));
      }
   }

   private static void unit(ByteBuf b, float v) {
      b.writeShort(Math.round(Math.max(-1.0F, Math.min(1.0F, v)) * 32767.0F));
   }

   static FarVehicles.Update decode(FriendlyByteBuf b) {
      boolean reset = b.readBoolean();
      int gone = b.readVarInt();
      if (gone >= 0 && gone <= 4096) {
         int[] keys = new int[gone];

         for (int i = 0; i < gone; i++) {
            keys[i] = b.readVarInt();
         }

         int n = b.readVarInt();
         if (n >= 0 && n <= 64) {
            ArrayList<FarVehicles.Entry> entries = new ArrayList<>(n);

            for (int i = 0; i < n; i++) {
               int key = b.readVarInt();
               int entity = b.readVarInt();
               int flags = b.readUnsignedByte();
               FarVehicles.Look look = (flags & 8) != 0 ? new FarVehicles.Look(b.readUtf(64), b.readUtf(64), b.readVarInt()) : null;
               double x = b.readInt() / 32.0;
               double y = b.readInt() / 32.0;
               double z = b.readInt() / 32.0;
               float qx = b.readShort() / 32767.0F;
               float qy = b.readShort() / 32767.0F;
               float qz = b.readShort() / 32767.0F;
               float qw = (float)Math.sqrt(Math.max(0.0F, 1.0F - qx * qx - qy * qy - qz * qz));
               entries.add(new FarVehicles.Entry(key, entity, flags & -9, look, x, y, z, qx, qy, qz, qw, (float)(b.readByte() / 256.0 * 2.0 * Math.PI)));
            }

            return new FarVehicles.Update(reset, entries, keys);
         } else {
            throw new IllegalArgumentException("Far vehicles: " + n);
         }
      } else {
         throw new IllegalArgumentException("Far vehicles gone: " + gone);
      }
   }

   @SubscribeEvent
   public static void levelTick(LevelTickEvent e) {
      if (e.phase == Phase.END && !broken && e.level instanceof ServerLevel level && !level.players().isEmpty()) {
         int ground = IvfServerConfig.farVehicles();
         int air = IvfServerConfig.farAircraft();
         if (ground > 0 || air > 0) {
            try {
               tick(level, ground, air);
            } catch (RuntimeException var5) {
               broken = true;
               LOG.error("IVF: the distant vehicles are off until the restart", var5);
            }
         }
      }
   }

   private static void tick(ServerLevel level, int ground, int air) {
      long now = level.getGameTime();
      FarVehicles.Fleet fleet = null;

      for (ServerPlayer player : level.players()) {
         if ((now + player.getId()) % 5L == 0L) {
            FarVehicles.Viewer viewer = VIEWERS.get(player);
            if (viewer == null) {
               VIEWERS.put(player, viewer = new FarVehicles.Viewer());
            }

            if (!viewer.asked) {
               viewer.asked = true;
               viewer.present = player.connection != null && CHANNEL.isRemotePresent(player.connection.connection);
            }

            if (viewer.present || watch != null) {
               if (fleet == null) {
                  fleet = FLEETS.computeIfAbsent(level, l -> new FarVehicles.Fleet());
                  if (now - fleet.looked >= 5L || now < fleet.looked) {
                     look(level, fleet, now);
                  }
               }

               tell(level, fleet, player, viewer, ground, air);
            }
         }
      }
   }

   private static void look(ServerLevel level, FarVehicles.Fleet fleet, long now) {
      fleet.looked = now;

      for (Entity entity : VehicleWorld.vehicles(level)) {
         if (!entity.isRemoved() && !IvfFleetApi.isExhibit(entity)) {
            Quat turret = null;
            int flags = 0;
            PhysicsWorld physics = VehicleWorld.get(level).physics();
            if (physics.faulted()) {
               return;
            }

            BodyState root;
            if (entity instanceof HumveeEntity h) {
               root = VehicleWorld.get(level).rootIfPresent(h);
               if (root == null) {
                  continue;
               }
            } else if (entity instanceof Bmp2Entity b) {
               root = b.hullPose();
               turret = root.rotation().conjugate().multiply(physics.state(b.rig().turret()).rotation());
            } else {
               if (!(entity instanceof AircraftEntity a)) {
                  continue;
               }

               root = physics.state(a.assembly().binding().root());
               flags |= 1;
               if (!a.standsOnWheels() || root.linearVelocity().length() > 2.0) {
                  flags |= 4;
               }
            }

            if (IvfFleetApi.isWreck(entity)) {
               flags |= 2;
            }

            FarVehicles.Seen seen = fleet.seen.computeIfAbsent(entity.getUUID(), u -> new FarVehicles.Seen(fleet.next++));
            Vec3 p = root.position();
            Quat q = root.rotation();
            float bearing = turret == null ? 0.0F : (float)(2.0 * Math.atan2(turret.y(), turret.w()));
            FarVehicles.Look look = seen.look;
            int kits = entity instanceof Kitted k ? k.kitMask() : 0;
            String model = IvfFleetApi.modelId(entity);
            String paint = IvfFleetApi.paintId(entity);
            if (look == null || look.kits() != kits || !look.model().equals(model) || !look.paint().equals(paint)) {
               seen.look = new FarVehicles.Look(model, paint == null ? "" : paint, kits);
               seen.lookRevision++;
               seen.revision++;
            }

            double turned = q.x() * seen.rotation.x() + q.y() * seen.rotation.y() + q.z() * seen.rotation.z() + q.w() * seen.rotation.w();
            boolean moved = sq(p.x() - seen.x) + sq(p.y() - seen.y) + sq(p.z() - seen.z) > 0.01
               || Math.abs(turned) < 0.99997
               || Math.abs(Math.IEEEremainder(bearing - seen.turret, Math.PI * 2)) > 0.03;
            if (moved || flags != seen.flags || seen.id != entity.getId()) {
               seen.x = p.x();
               seen.y = p.y();
               seen.z = p.z();
               seen.rotation = q;
               seen.turret = bearing;
               seen.flags = flags;
               seen.id = entity.getId();
               seen.revision++;
            }

            seen.entity = entity;
            seen.tick = now;
            seen.missing = -1L;
         }
      }

      Iterator<FarVehicles.Seen> it = fleet.seen.values().iterator();

      while (it.hasNext()) {
         FarVehicles.Seen seenx = it.next();
         if (seenx.tick != now) {
            if (seenx.entity != null) {
               boolean left = seenx.entity.getRemovalReason() == RemovalReason.UNLOADED_TO_CHUNK && (seenx.flags & 4) == 0 && fleet.seen.size() < 512;
               seenx.entity = null;
               if (!left) {
                  it.remove();
                  continue;
               }

               seenx.flags |= 16;
               seenx.revision++;
            }

            if (level.getChunkSource().getChunkNow(floor(seenx.x) >> 4, floor(seenx.z) >> 4) == null) {
               seenx.missing = -1L;
            } else if (seenx.missing < 0L) {
               seenx.missing = now;
            } else if (now - seenx.missing > 100L) {
               it.remove();
            }
         }
      }
   }

   private static void tell(ServerLevel level, FarVehicles.Fleet fleet, ServerPlayer player, FarVehicles.Viewer viewer, int ground, int air) {
      boolean reset = viewer.level != level;
      if (reset) {
         viewer.level = level;
         viewer.known.clear();
         viewer.looks.clear();
      }

      net.minecraft.world.phys.Vec3 eye = player.getCamera() != null && player.getCamera().level() == level ? player.getCamera().position() : player.position();
      double view = level.getServer().getPlayerList().getViewDistance() * 16.0;
      CHOSEN.clear();
      DISTANCE.clear();

      for (FarVehicles.Seen seen : fleet.seen.values()) {
         double d2 = sq(seen.x - eye.x) + sq(seen.z - eye.z);
         int most = (seen.flags & 1) != 0 ? air : ground;
         double near = seen.entity == null ? 0.0 : Math.min(view, (double)level.getServer().getScaledTrackingDistance(seen.entity.getType().clientTrackingRange() * 16)) - 32.0;
         if (!(d2 > (double)most * most) && (!(near > 0.0) || !(d2 < near * near))) {
            CHOSEN.add(seen);
            DISTANCE.put(seen, d2);
         }
      }

      if (CHOSEN.size() > 64) {
         CHOSEN.sort(Comparator.comparingDouble(DISTANCE::get));
         CHOSEN.subList(64, CHOSEN.size()).clear();
      }

      List<FarVehicles.Entry> entries = null;
      IntOpenHashSet stay = new IntOpenHashSet(CHOSEN.size());

      for (FarVehicles.Seen seenx : CHOSEN) {
         stay.add(seenx.key);
         boolean known = viewer.known.containsKey(seenx.key);
         if (!known || viewer.known.get(seenx.key) != seenx.revision) {
            boolean look = !known || viewer.looks.get(seenx.key) != seenx.lookRevision;
            if (entries == null) {
               entries = new ArrayList<>();
            }

            entries.add(seenx.entry(look));
            viewer.known.put(seenx.key, seenx.revision);
            viewer.looks.put(seenx.key, seenx.lookRevision);
         }
      }

      IntArrayList gone = null;
      IntIterator it = viewer.known.keySet().iterator();

      while (it.hasNext()) {
         int key = it.nextInt();
         if (!stay.contains(key)) {
            if (gone == null) {
               gone = new IntArrayList();
            }

            gone.add(key);
         }
      }

      if (gone != null) {
         IntListIterator var22 = gone.iterator();

         while (var22.hasNext()) {
            int key = (Integer)var22.next();
            viewer.known.remove(key);
            viewer.looks.remove(key);
         }
      }

      CHOSEN.clear();
      DISTANCE.clear();
      if (entries != null || gone != null || reset) {
         FarVehicles.Update update = new FarVehicles.Update(reset, entries == null ? List.of() : entries, gone == null ? new int[0] : gone.toIntArray());
         if (watch != null) {
            watch.accept(player, update);
         }

         if (viewer.present) {
            Packet<?> packet = CHANNEL.toVanillaPacket(update, NetworkDirection.PLAY_TO_CLIENT);
            player.connection.send(packet);
            if (packet instanceof ClientboundCustomPayloadPacket c) {
               NetStats.add("wire.far", c.getData().readableBytes());
            }
         }
      }
   }

   private static double sq(double v) {
      return v * v;
   }

   private static int floor(double v) {
      return Mth.floor(v);
   }

   public static int bytes(FarVehicles.Update u) {
      FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer());

      int var2;
      try {
         encode(u, b);
         var2 = b.readableBytes();
      } finally {
         b.release();
      }

      return var2;
   }

   public static FarVehicles.Update roundTrip(FarVehicles.Update u) {
      FriendlyByteBuf b = new FriendlyByteBuf(Unpooled.buffer());

      FarVehicles.Update var2;
      try {
         encode(u, b);
         var2 = decode(b);
      } finally {
         b.release();
      }

      return var2;
   }

   @SubscribeEvent
   public static void left(PlayerLoggedOutEvent e) {
      VIEWERS.keySet().removeIf(p -> p == e.getEntity() || p.isRemoved());
   }

   @SubscribeEvent
   public static void respawned(PlayerRespawnEvent e) {
      VIEWERS.keySet().removeIf(p -> p.getUUID().equals(e.getEntity().getUUID()));
   }

   @SubscribeEvent
   public static void unloaded(Unload e) {
      if (e.getLevel() instanceof ServerLevel level) {
         FLEETS.remove(level);
         VIEWERS.values().removeIf(v -> v.level == level);
      }
   }

   public record Entry(
      int key, int entity, int flags, FarVehicles.Look look, double x, double y, double z, float qx, float qy, float qz, float qw, float turret
   ) {
   }

   private static final class Fleet {
      final Map<UUID, FarVehicles.Seen> seen = new HashMap<>();
      long looked = -1000L;
      int next;
   }

   public record Look(String model, String paint, int kits) {
   }

   private static final class Seen {
      final int key;
      Entity entity;
      int id;
      int flags;
      int revision;
      int lookRevision;
      FarVehicles.Look look;
      double x;
      double y;
      double z;
      Quat rotation = Quat.IDENTITY;
      float turret;
      long tick;
      long missing = -1L;

      Seen(int key) {
         this.key = key;
      }

      FarVehicles.Entry entry(boolean withLook) {
         return new FarVehicles.Entry(
            this.key,
            this.id,
            this.flags,
            withLook ? this.look : null,
            this.x,
            this.y,
            this.z,
            (float)this.rotation.x(),
            (float)this.rotation.y(),
            (float)this.rotation.z(),
            (float)this.rotation.w(),
            this.turret
         );
      }
   }

   public record Update(boolean reset, List<FarVehicles.Entry> entries, int[] gone) {
   }

   private static final class Viewer {
      ServerLevel level;
      boolean asked;
      boolean present;
      final Int2IntOpenHashMap known = new Int2IntOpenHashMap();
      final Int2IntOpenHashMap looks = new Int2IntOpenHashMap();
   }
}
