package ivf.forge.aircraft;

import ivf.aircraft.stores.Loadout;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Su25Network {
   static final int MAX_BODIES = 32;
   static final int SURFACES = 7;
   static final int TANKS = 4;
   static final int MAX_DROPPED = 16;
   static final int MAX_ID = 32;
   private static final double PART_BOUND = 4096.0;
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("ivf:su25"), () -> "3", "3"::equals, "3"::equals);
   public static Consumer<Su25Network.State> clientReceiver = s -> {};

   private Su25Network() {
   }

   public static void register() {
      CHANNEL.messageBuilder(Su25Network.Controls.class, 0, NetworkDirection.PLAY_TO_SERVER)
         .encoder(Su25Network::encodeControls)
         .decoder(Su25Network::decodeControls)
         .consumerMainThread((p, c) -> {
            ServerPlayer sender = ((Context)c.get()).getSender();
            if (sender != null && sender.level().getEntity(p.entity()) instanceof Su25Entity aircraft) {
               aircraft.control(sender, p);
            }

            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
      CHANNEL.messageBuilder(Su25Network.State.class, 1, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(Su25Network::encodeState)
         .decoder(Su25Network::decodeState)
         .consumerMainThread((p, c) -> {
            clientReceiver.accept(p);
            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
   }

   private static void encodeControls(Su25Network.Controls p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity);
      b.writeVarLong(p.sequence);
      b.writeFloat(p.stickPitch);
      b.writeFloat(p.stickRoll);
      b.writeFloat(p.pedals);
      b.writeFloat(p.throttle);
      b.writeBoolean(p.engines);
      b.writeFloat(p.flaps);
      b.writeBoolean(p.airbrake);
      b.writeBoolean(p.gearDown);
      b.writeFloat(p.brakes);
      b.writeFloat(p.trim);
      b.writeBoolean(p.release);
      b.writeBoolean(p.jettison);
   }

   private static Su25Network.Controls decodeControls(FriendlyByteBuf b) {
      return new Su25Network.Controls(
         b.readVarInt(),
         b.readVarLong(),
         b.readFloat(),
         b.readFloat(),
         b.readFloat(),
         b.readFloat(),
         b.readBoolean(),
         b.readFloat(),
         b.readBoolean(),
         b.readBoolean(),
         b.readFloat(),
         b.readFloat(),
         b.readBoolean(),
         b.readBoolean()
      );
   }

   public static void encodeState(Su25Network.State p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity);
      b.writeUUID(p.uuid);
      b.writeVarInt(p.poses.size());
      b.writeVarInt(p.poses.get(0).parts.size());

      for (Su25Network.Pose pose : p.poses) {
         b.writeVarLong(pose.step);
         vector(b, pose.velocity);
         vector(b, pose.omega);
         Su25Network.Part root = pose.parts.get(0);
         b.writeDouble(root.position.x());
         b.writeDouble(root.position.y());
         b.writeDouble(root.position.z());
         rotation(b, root.rotation);
         Quat inverse = root.rotation.conjugate();

         for (int i = 1; i < pose.parts.size(); i++) {
            Su25Network.Part part = pose.parts.get(i);
            Vec3 local = inverse.rotate(part.position.subtract(root.position));
            local = new Vec3(clamp(local.x()), clamp(local.y()), clamp(local.z()));
            vector(b, local);
            rotation(b, inverse.multiply(part.rotation));
         }
      }

      b.writeBoolean(p.pilot != null);
      if (p.pilot != null) {
         b.writeUUID(p.pilot);
      }

      b.writeByte(p.gearPhase);

      for (float v : p.surfaces) {
         b.writeFloat(v);
      }

      for (float v : new float[]{
         p.gearProgress, p.slat, p.airbrake, p.trim, p.throttle, p.spoolLeft, p.spoolRight, p.loadFactor, p.indicatedAirspeed, p.angleOfAttack
      }) {
         b.writeFloat(v);
      }

      b.writeBoolean(p.enginesOn);
      b.writeBoolean(p.clearAir);

      for (float v : p.fuel) {
         b.writeFloat(v);
      }

      for (Su25Network.Station s : p.stations) {
         b.writeUtf(s.store(), 32);
         b.writeVarInt(s.rounds());
         b.writeFloat(s.fuel());
      }

      b.writeVarInt(p.dropped.size());

      for (Su25Network.Dropped d : p.dropped) {
         b.writeVarInt(d.id());
         b.writeUtf(d.store(), 32);
         b.writeDouble(d.position().x());
         b.writeDouble(d.position().y());
         b.writeDouble(d.position().z());
         rotation(b, d.rotation());
      }

      b.writeVarInt(p.gunRounds);
   }

   public static Su25Network.State decodeState(FriendlyByteBuf b) {
      int entity = b.readVarInt();
      UUID uuid = b.readUUID();
      int frames = b.readVarInt();
      int count = b.readVarInt();
      if (frames >= 1 && frames <= 7 && count >= 1 && count <= 32) {
         ArrayList<Su25Network.Pose> poses = new ArrayList<>();

         for (int n = 0; n < frames; n++) {
            long step = b.readVarLong();
            Vec3 velocity = vector(b);
            Vec3 omega = vector(b);
            Vec3 root = new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
            Quat q = rotation(b);
            ArrayList<Su25Network.Part> parts = new ArrayList<>();
            parts.add(new Su25Network.Part(root, q));

            for (int i = 1; i < count; i++) {
               Vec3 local = vector(b);
               parts.add(new Su25Network.Part(root.add(q.rotate(local)), q.multiply(rotation(b))));
            }

            poses.add(new Su25Network.Pose(step, velocity, omega, parts));
         }

         UUID pilot = b.readBoolean() ? b.readUUID() : null;
         int phase = b.readUnsignedByte();
         float[] surfaces = new float[7];

         for (int i = 0; i < 7; i++) {
            surfaces[i] = b.readFloat();
         }

         float[] t = new float[10];

         for (int i = 0; i < t.length; i++) {
            t[i] = b.readFloat();
         }

         boolean engines = b.readBoolean();
         boolean clear = b.readBoolean();
         float[] fuel = new float[4];

         for (int i = 0; i < 4; i++) {
            fuel[i] = b.readFloat();
         }

         ArrayList<Su25Network.Station> stations = new ArrayList<>();

         for (int i = 0; i < 10; i++) {
            stations.add(new Su25Network.Station(b.readUtf(32), b.readVarInt(), b.readFloat()));
         }

         int n = b.readVarInt();
         if (n >= 0 && n <= 16) {
            ArrayList<Su25Network.Dropped> dropped = new ArrayList<>();

            for (int i = 0; i < n; i++) {
               dropped.add(new Su25Network.Dropped(b.readVarInt(), b.readUtf(32), new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), rotation(b)));
            }

            return new Su25Network.State(
               entity,
               uuid,
               poses,
               pilot,
               phase,
               t[0],
               surfaces,
               t[1],
               t[2],
               t[3],
               t[4],
               t[5],
               t[6],
               engines,
               t[7],
               t[8],
               t[9],
               clear,
               fuel,
               stations,
               dropped,
               b.readVarInt()
            );
         } else {
            throw new IllegalArgumentException("Su-25 packet budget");
         }
      } else {
         throw new IllegalArgumentException("Su-25 packet budget");
      }
   }

   private static double clamp(double v) {
      return Math.max(-4096.0, Math.min(4096.0, v));
   }

   private static void vector(FriendlyByteBuf b, Vec3 v) {
      b.writeFloat((float)v.x());
      b.writeFloat((float)v.y());
      b.writeFloat((float)v.z());
   }

   private static Vec3 vector(FriendlyByteBuf b) {
      return new Vec3(b.readFloat(), b.readFloat(), b.readFloat());
   }

   private static void rotation(FriendlyByteBuf b, Quat q) {
      for (double v : new double[]{q.x(), q.y(), q.z(), q.w()}) {
         b.writeShort((int)Math.round(v * 32767.0));
      }
   }

   private static Quat rotation(FriendlyByteBuf b) {
      return new Quat(b.readShort() / 32767.0, b.readShort() / 32767.0, b.readShort() / 32767.0, b.readShort() / 32767.0);
   }

   public record Controls(
      int entity,
      long sequence,
      float stickPitch,
      float stickRoll,
      float pedals,
      float throttle,
      boolean engines,
      float flaps,
      boolean airbrake,
      boolean gearDown,
      float brakes,
      float trim,
      boolean release,
      boolean jettison
   ) {
      public Controls(
         int entity,
         long sequence,
         float stickPitch,
         float stickRoll,
         float pedals,
         float throttle,
         boolean engines,
         float flaps,
         boolean airbrake,
         boolean gearDown,
         float brakes,
         float trim
      ) {
         this(entity, sequence, stickPitch, stickRoll, pedals, throttle, engines, flaps, airbrake, gearDown, brakes, trim, false, false);
      }

      public Controls(
         int entity,
         long sequence,
         float stickPitch,
         float stickRoll,
         float pedals,
         float throttle,
         boolean engines,
         float flaps,
         boolean airbrake,
         boolean gearDown,
         float brakes,
         float trim,
         boolean release,
         boolean jettison
      ) {
         if (sequence < 0L) {
            throw new IllegalArgumentException("Su-25 controls");
         } else {
            for (float v : new float[]{stickPitch, stickRoll, pedals, trim}) {
               if (!Float.isFinite(v) || Math.abs(v) > 1.0F) {
                  throw new IllegalArgumentException("Su-25 controls");
               }
            }

            for (float vx : new float[]{throttle, flaps, brakes}) {
               if (!Float.isFinite(vx) || vx < 0.0F || vx > 1.0F) {
                  throw new IllegalArgumentException("Su-25 controls");
               }
            }

            this.entity = entity;
            this.sequence = sequence;
            this.stickPitch = stickPitch;
            this.stickRoll = stickRoll;
            this.pedals = pedals;
            this.throttle = throttle;
            this.engines = engines;
            this.flaps = flaps;
            this.airbrake = airbrake;
            this.gearDown = gearDown;
            this.brakes = brakes;
            this.trim = trim;
            this.release = release;
            this.jettison = jettison;
         }
      }
   }

   public record Dropped(int id, String store, Vec3 position, Quat rotation) {
      public Dropped(int id, String store, Vec3 position, Quat rotation) {
         if (store != null && !store.isEmpty() && store.length() <= 32) {
            this.id = id;
            this.store = store;
            this.position = position;
            this.rotation = rotation;
         } else {
            throw new IllegalArgumentException("Su-25 dropped store");
         }
      }
   }

   public record Part(Vec3 position, Quat rotation) {
   }

   public record Pose(long step, Vec3 velocity, Vec3 omega, List<Su25Network.Part> parts) {
      public Pose(long step, Vec3 velocity, Vec3 omega, List<Su25Network.Part> parts) {
         parts = List.copyOf(parts);
         if (step >= 0L && !parts.isEmpty() && parts.size() <= 32) {
            this.step = step;
            this.velocity = velocity;
            this.omega = omega;
            this.parts = parts;
         } else {
            throw new IllegalArgumentException("Su-25 pose budget");
         }
      }
   }

   public record State(
      int entity,
      UUID uuid,
      List<Su25Network.Pose> poses,
      UUID pilot,
      int gearPhase,
      float gearProgress,
      float[] surfaces,
      float slat,
      float airbrake,
      float trim,
      float throttle,
      float spoolLeft,
      float spoolRight,
      boolean enginesOn,
      float loadFactor,
      float indicatedAirspeed,
      float angleOfAttack,
      boolean clearAir,
      float[] fuel,
      List<Su25Network.Station> stations,
      List<Su25Network.Dropped> dropped,
      int gunRounds
   ) {
      public State(
         int entity,
         UUID uuid,
         List<Su25Network.Pose> poses,
         UUID pilot,
         int gearPhase,
         float gearProgress,
         float[] surfaces,
         float slat,
         float airbrake,
         float trim,
         float throttle,
         float spoolLeft,
         float spoolRight,
         boolean enginesOn,
         float loadFactor,
         float indicatedAirspeed,
         float angleOfAttack,
         boolean clearAir,
         float[] fuel,
         List<Su25Network.Station> stations,
         List<Su25Network.Dropped> dropped,
         int gunRounds
      ) {
         poses = List.copyOf(poses);
         stations = List.copyOf(stations);
         dropped = List.copyOf(dropped);
         surfaces = (float[])surfaces.clone();
         fuel = (float[])fuel.clone();
         if (!poses.isEmpty()
            && poses.size() <= 7
            && gearPhase >= 0
            && gearPhase <= 3
            && surfaces.length == 7
            && fuel.length == 4
            && stations.size() == 10
            && dropped.size() <= 16
            && gunRounds >= 0
            && gunRounds <= 10000) {
            long prior = -1L;

            for (Su25Network.Pose p : poses) {
               if (p.step() <= prior || p.parts().size() != poses.get(0).parts().size()) {
                  throw new IllegalArgumentException("Su-25 timeline");
               }

               prior = p.step();
            }

            for (float v : new float[]{gearProgress, slat, airbrake, trim, throttle, spoolLeft, spoolRight, loadFactor, indicatedAirspeed, angleOfAttack}) {
               if (!Float.isFinite(v) || Math.abs(v) > 1000.0F) {
                  throw new IllegalArgumentException("Su-25 telemetry");
               }
            }

            for (float vx : surfaces) {
               if (!Float.isFinite(vx) || Math.abs(vx) > 90.0F) {
                  throw new IllegalArgumentException("Su-25 telemetry");
               }
            }

            for (float vxx : fuel) {
               if (!Float.isFinite(vxx) || vxx < 0.0F || vxx > 5000.0F) {
                  throw new IllegalArgumentException("Su-25 telemetry");
               }
            }

            this.entity = entity;
            this.uuid = uuid;
            this.poses = poses;
            this.pilot = pilot;
            this.gearPhase = gearPhase;
            this.gearProgress = gearProgress;
            this.surfaces = surfaces;
            this.slat = slat;
            this.airbrake = airbrake;
            this.trim = trim;
            this.throttle = throttle;
            this.spoolLeft = spoolLeft;
            this.spoolRight = spoolRight;
            this.enginesOn = enginesOn;
            this.loadFactor = loadFactor;
            this.indicatedAirspeed = indicatedAirspeed;
            this.angleOfAttack = angleOfAttack;
            this.clearAir = clearAir;
            this.fuel = fuel;
            this.stations = stations;
            this.dropped = dropped;
            this.gunRounds = gunRounds;
         } else {
            throw new IllegalArgumentException("Su-25 state");
         }
      }

      public float surface(String object) {
         int k = object.length() == 2 && object.charAt(0) == 'w' ? object.charAt(1) - '1' : -1;
         if (k >= 0 && k < 7) {
            return this.surfaces[k];
         } else {
            throw new IllegalArgumentException(object);
         }
      }

      public float fuel(int tank) {
         return this.fuel[tank];
      }

      public double internalFuel() {
         double sum = 0.0;

         for (float v : this.fuel) {
            sum += v;
         }

         return sum;
      }

      public double externalFuel() {
         double sum = 0.0;

         for (Su25Network.Station s : this.stations) {
            sum += s.fuel();
         }

         return sum;
      }
   }

   public record Station(String store, int rounds, float fuel) {
      public static final Su25Network.Station EMPTY = new Su25Network.Station("", 0, 0.0F);

      public Station(String store, int rounds, float fuel) {
         if (store != null && store.length() <= 32 && rounds >= 0 && rounds <= 10000 && Float.isFinite(fuel) && !(fuel < 0.0F) && !(fuel > 5000.0F)) {
            this.store = store;
            this.rounds = rounds;
            this.fuel = fuel;
         } else {
            throw new IllegalArgumentException("Su-25 station");
         }
      }

      public static Su25Network.Station of(Loadout.Slot slot) {
         return slot.empty() ? EMPTY : new Su25Network.Station(slot.type().id(), slot.rounds(), (float)slot.fuel());
      }
   }
}
