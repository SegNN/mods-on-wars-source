package ivf.forge.aircraft.f16;

import ivf.forge.aircraft.Su25Network;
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

public final class F16Network {
   public static final List<String> SURFACES = List.of("flaperon_left", "flaperon_right", "stab_left", "stab_right", "rudder");
   static final int MAX_BODIES = 32;
   private static final double PART_BOUND = 4096.0;
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("ivf:f16"), () -> "2", "2"::equals, "2"::equals);
   public static Consumer<F16Network.State> clientReceiver = s -> {};

   private F16Network() {
   }

   public static void register() {
      CHANNEL.messageBuilder(F16Network.Controls.class, 0, NetworkDirection.PLAY_TO_SERVER)
         .encoder(F16Network::encodeControls)
         .decoder(F16Network::decodeControls)
         .consumerMainThread((p, c) -> {
            ServerPlayer sender = ((Context)c.get()).getSender();
            if (sender != null && sender.level().getEntity(p.entity()) instanceof F16Entity aircraft) {
               aircraft.control(sender, p);
            }

            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
      CHANNEL.messageBuilder(F16Network.State.class, 1, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(F16Network::encodeState)
         .decoder(F16Network::decodeState)
         .consumerMainThread((p, c) -> {
            clientReceiver.accept(p);
            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
   }

   private static void encodeControls(F16Network.Controls p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity);
      b.writeVarLong(p.sequence);

      for (float v : new float[]{p.stickPitch, p.stickRoll, p.pedals, p.throttle, p.afterburner, p.speedbrake, p.brakes, p.pitchTrim, p.rollTrim}) {
         b.writeFloat(v);
      }

      b.writeByte((p.engine ? 1 : 0) | (p.gearDown ? 2 : 0) | (p.nws ? 4 : 0) | (p.altFlaps ? 8 : 0) | (p.eject ? 16 : 0));
   }

   private static F16Network.Controls decodeControls(FriendlyByteBuf b) {
      int entity = b.readVarInt();
      long sequence = b.readVarLong();
      float[] v = new float[9];

      for (int i = 0; i < v.length; i++) {
         v[i] = b.readFloat();
      }

      int f = b.readUnsignedByte();
      return new F16Network.Controls(
         entity, sequence, v[0], v[1], v[2], v[3], v[4], (f & 1) != 0, v[5], (f & 2) != 0, v[6], (f & 4) != 0, v[7], v[8], (f & 8) != 0, (f & 16) != 0
      );
   }

   public static void encodeState(F16Network.State p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity);
      b.writeUUID(p.uuid);
      b.writeVarInt(p.poses.size());
      b.writeVarInt(p.poses.get(0).parts().size());

      for (Su25Network.Pose pose : p.poses) {
         b.writeVarLong(pose.step());
         vector(b, pose.velocity());
         vector(b, pose.omega());
         Su25Network.Part root = pose.parts().get(0);
         b.writeDouble(root.position().x());
         b.writeDouble(root.position().y());
         b.writeDouble(root.position().z());
         rotation(b, root.rotation());
         Quat inverse = root.rotation().conjugate();

         for (int i = 1; i < pose.parts().size(); i++) {
            Su25Network.Part part = pose.parts().get(i);
            Vec3 local = inverse.rotate(part.position().subtract(root.position()));
            vector(b, new Vec3(clamp(local.x()), clamp(local.y()), clamp(local.z())));
            rotation(b, inverse.multiply(part.rotation()));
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
         p.gearProgress,
         p.lef,
         p.speedbrake,
         p.throttle,
         p.afterburnerLever,
         p.rpm,
         p.afterburner,
         p.loadFactor,
         p.indicatedAirspeed,
         p.angleOfAttack,
         p.mach,
         p.fuel,
         p.brakes
      }) {
         b.writeFloat(v);
      }

      b.writeByte((p.engineOn ? 1 : 0) | (p.nws ? 2 : 0) | (p.clearAir ? 4 : 0));

      for (Su25Network.Station st : p.stations) {
         b.writeUtf(st.store(), 32);
         b.writeVarInt(st.rounds());
         b.writeFloat(st.fuel());
      }
   }

   public static F16Network.State decodeState(FriendlyByteBuf b) {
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
         float[] surfaces = new float[SURFACES.size()];

         for (int i = 0; i < surfaces.length; i++) {
            surfaces[i] = b.readFloat();
         }

         float[] t = new float[13];

         for (int i = 0; i < t.length; i++) {
            t[i] = b.readFloat();
         }

         int f = b.readUnsignedByte();
         ArrayList<Su25Network.Station> stations = new ArrayList<>();

         for (int i = 0; i < 9; i++) {
            stations.add(new Su25Network.Station(b.readUtf(32), b.readVarInt(), b.readFloat()));
         }

         return new F16Network.State(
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
            (f & 1) != 0,
            t[7],
            t[8],
            t[9],
            t[10],
            t[11],
            t[12],
            (f & 2) != 0,
            (f & 4) != 0,
            stations
         );
      } else {
         throw new IllegalArgumentException("F-16 packet budget");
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
      float afterburner,
      boolean engine,
      float speedbrake,
      boolean gearDown,
      float brakes,
      boolean nws,
      float pitchTrim,
      float rollTrim,
      boolean altFlaps,
      boolean eject
   ) {
      public Controls(
         int entity,
         long sequence,
         float stickPitch,
         float stickRoll,
         float pedals,
         float throttle,
         float afterburner,
         boolean engine,
         float speedbrake,
         boolean gearDown,
         float brakes,
         boolean nws,
         float pitchTrim,
         float rollTrim,
         boolean altFlaps,
         boolean eject
      ) {
         if (sequence < 0L) {
            throw new IllegalArgumentException("F-16 controls");
         } else {
            for (float v : new float[]{stickPitch, stickRoll, pedals, pitchTrim, rollTrim}) {
               if (!Float.isFinite(v) || Math.abs(v) > 1.0F) {
                  throw new IllegalArgumentException("F-16 controls");
               }
            }

            for (float vx : new float[]{throttle, afterburner, speedbrake, brakes}) {
               if (!Float.isFinite(vx) || vx < 0.0F || vx > 1.0F) {
                  throw new IllegalArgumentException("F-16 controls");
               }
            }

            this.entity = entity;
            this.sequence = sequence;
            this.stickPitch = stickPitch;
            this.stickRoll = stickRoll;
            this.pedals = pedals;
            this.throttle = throttle;
            this.afterburner = afterburner;
            this.engine = engine;
            this.speedbrake = speedbrake;
            this.gearDown = gearDown;
            this.brakes = brakes;
            this.nws = nws;
            this.pitchTrim = pitchTrim;
            this.rollTrim = rollTrim;
            this.altFlaps = altFlaps;
            this.eject = eject;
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
      float lef,
      float speedbrake,
      float throttle,
      float afterburnerLever,
      float rpm,
      float afterburner,
      boolean engineOn,
      float loadFactor,
      float indicatedAirspeed,
      float angleOfAttack,
      float mach,
      float fuel,
      float brakes,
      boolean nws,
      boolean clearAir,
      List<Su25Network.Station> stations
   ) {
      public State(
         int entity,
         UUID uuid,
         List<Su25Network.Pose> poses,
         UUID pilot,
         int gearPhase,
         float gearProgress,
         float[] surfaces,
         float lef,
         float speedbrake,
         float throttle,
         float afterburnerLever,
         float rpm,
         float afterburner,
         boolean engineOn,
         float loadFactor,
         float indicatedAirspeed,
         float angleOfAttack,
         float mach,
         float fuel,
         float brakes,
         boolean nws,
         boolean clearAir,
         List<Su25Network.Station> stations
      ) {
         poses = List.copyOf(poses);
         surfaces = (float[])surfaces.clone();
         stations = List.copyOf(stations);
         if (stations.size() != 9) {
            throw new IllegalArgumentException("F-16 stations");
         } else if (!poses.isEmpty() && poses.size() <= 7 && gearPhase >= 0 && gearPhase <= 3 && surfaces.length == F16Network.SURFACES.size()) {
            long prior = -1L;

            for (Su25Network.Pose p : poses) {
               if (p.step() <= prior || p.parts().size() != poses.get(0).parts().size()) {
                  throw new IllegalArgumentException("F-16 timeline");
               }

               prior = p.step();
            }

            for (float v : new float[]{
               gearProgress, lef, speedbrake, throttle, afterburnerLever, rpm, afterburner, loadFactor, indicatedAirspeed, angleOfAttack, mach, brakes
            }) {
               if (!Float.isFinite(v) || Math.abs(v) > 1000.0F) {
                  throw new IllegalArgumentException("F-16 telemetry");
               }
            }

            for (float vx : surfaces) {
               if (!Float.isFinite(vx) || Math.abs(vx) > 90.0F) {
                  throw new IllegalArgumentException("F-16 telemetry");
               }
            }

            if (Float.isFinite(fuel) && !(fuel < 0.0F) && !(fuel > 10000.0F)) {
               this.entity = entity;
               this.uuid = uuid;
               this.poses = poses;
               this.pilot = pilot;
               this.gearPhase = gearPhase;
               this.gearProgress = gearProgress;
               this.surfaces = surfaces;
               this.lef = lef;
               this.speedbrake = speedbrake;
               this.throttle = throttle;
               this.afterburnerLever = afterburnerLever;
               this.rpm = rpm;
               this.afterburner = afterburner;
               this.engineOn = engineOn;
               this.loadFactor = loadFactor;
               this.indicatedAirspeed = indicatedAirspeed;
               this.angleOfAttack = angleOfAttack;
               this.mach = mach;
               this.fuel = fuel;
               this.brakes = brakes;
               this.nws = nws;
               this.clearAir = clearAir;
               this.stations = stations;
            } else {
               throw new IllegalArgumentException("F-16 telemetry");
            }
         } else {
            throw new IllegalArgumentException("F-16 state");
         }
      }

      public float surface(String name) {
         int k = F16Network.SURFACES.indexOf(name);
         if (k < 0) {
            throw new IllegalArgumentException(name);
         } else {
            return this.surfaces[k];
         }
      }
   }
}
