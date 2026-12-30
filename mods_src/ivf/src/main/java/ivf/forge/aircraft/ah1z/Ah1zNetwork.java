package ivf.forge.aircraft.ah1z;

import ivf.aircraft.ah1z.Ah1zLoadout;
import ivf.aircraft.ah1z.Ah1zPart;
import ivf.forge.aircraft.Su25Network;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Ah1zNetwork {
   static final int CREW = 2;
   static final int MAX_BODIES = 8;
   private static final double PART_BOUND = 4096.0;
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("ivf:ah1z"), () -> "1", "1"::equals, "1"::equals);
   public static Consumer<Ah1zNetwork.State> clientReceiver = s -> {};

   private Ah1zNetwork() {
   }

   public static void register() {
      CHANNEL.messageBuilder(Ah1zNetwork.State.class, 0, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(Ah1zNetwork::encodeState)
         .decoder(Ah1zNetwork::decodeState)
         .consumerMainThread((p, c) -> {
            clientReceiver.accept(p);
            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
   }

   public static void encodeState(Ah1zNetwork.State p, FriendlyByteBuf b) {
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

      for (Optional<UUID> c : p.crew) {
         b.writeBoolean(c.isPresent());
         c.ifPresent(b::writeUUID);
      }

      for (float v : new float[]{p.rotorRpm, p.tailRpm, p.flapLongitudinal, p.flapLateral, p.gas[0], p.gas[1], p.turretAzimuth, p.turretElevation, p.fuel}) {
         b.writeFloat(v);
      }

      b.writeByte(p.engines[0] | p.engines[1] << 2);

      for (Su25Network.Station s : p.stations) {
         b.writeUtf(s.store(), 32);
         b.writeVarInt(s.rounds());
         b.writeFloat(s.fuel());
      }

      b.writeByte(p.broken);
   }

   public static Ah1zNetwork.State decodeState(FriendlyByteBuf b) {
      int entity = b.readVarInt();
      UUID uuid = b.readUUID();
      int frames = b.readVarInt();
      int count = b.readVarInt();
      if (frames >= 1 && frames <= 7 && count >= 1 && count <= 8) {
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

         ArrayList<Optional<UUID>> crew = new ArrayList<>();

         for (int i = 0; i < 2; i++) {
            crew.add(b.readBoolean() ? Optional.of(b.readUUID()) : Optional.empty());
         }

         float[] t = new float[9];

         for (int i = 0; i < t.length; i++) {
            t[i] = b.readFloat();
         }

         int engines = b.readUnsignedByte();
         ArrayList<Su25Network.Station> stations = new ArrayList<>();

         for (int i = 0; i < Ah1zLoadout.STATIONS; i++) {
            stations.add(new Su25Network.Station(b.readUtf(32), b.readVarInt(), b.readFloat()));
         }

         int broken = b.readUnsignedByte();
         return new Ah1zNetwork.State(
            entity,
            uuid,
            poses,
            crew,
            t[0],
            t[1],
            t[2],
            t[3],
            new int[]{engines & 3, engines >> 2 & 3},
            new float[]{t[4], t[5]},
            t[6],
            t[7],
            t[8],
            stations,
            broken
         );
      } else {
         throw new IllegalArgumentException("AH-1Z packet budget");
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

   public record State(
      int entity,
      UUID uuid,
      List<Su25Network.Pose> poses,
      List<Optional<UUID>> crew,
      float rotorRpm,
      float tailRpm,
      float flapLongitudinal,
      float flapLateral,
      int[] engines,
      float[] gas,
      float turretAzimuth,
      float turretElevation,
      float fuel,
      List<Su25Network.Station> stations,
      int broken
   ) {
      public State(
         int entity,
         UUID uuid,
         List<Su25Network.Pose> poses,
         List<Optional<UUID>> crew,
         float rotorRpm,
         float tailRpm,
         float flapLongitudinal,
         float flapLateral,
         int[] engines,
         float[] gas,
         float turretAzimuth,
         float turretElevation,
         float fuel,
         List<Su25Network.Station> stations,
         int broken
      ) {
         poses = List.copyOf(poses);
         crew = List.copyOf(crew);
         stations = List.copyOf(stations);
         engines = (int[])engines.clone();
         gas = (float[])gas.clone();
         if (!poses.isEmpty()
            && poses.size() <= 7
            && crew.size() == 2
            && engines.length == 2
            && gas.length == 2
            && stations.size() == Ah1zLoadout.STATIONS
            && broken >= 0
            && broken < 1 << Ah1zPart.values().length) {
            long prior = -1L;

            for (Su25Network.Pose p : poses) {
               if (p.step() <= prior || p.parts().size() != poses.get(0).parts().size()) {
                  throw new IllegalArgumentException("AH-1Z timeline");
               }

               prior = p.step();
            }

            for (float v : new float[]{rotorRpm, tailRpm, flapLongitudinal, flapLateral, turretAzimuth, turretElevation, fuel, gas[0], gas[1]}) {
               if (!Float.isFinite(v) || Math.abs(v) > 5000.0F) {
                  throw new IllegalArgumentException("AH-1Z telemetry");
               }
            }

            for (int e : engines) {
               if (e < 0 || e > 3) {
                  throw new IllegalArgumentException("AH-1Z engines");
               }
            }

            this.entity = entity;
            this.uuid = uuid;
            this.poses = poses;
            this.crew = crew;
            this.rotorRpm = rotorRpm;
            this.tailRpm = tailRpm;
            this.flapLongitudinal = flapLongitudinal;
            this.flapLateral = flapLateral;
            this.engines = engines;
            this.gas = gas;
            this.turretAzimuth = turretAzimuth;
            this.turretElevation = turretElevation;
            this.fuel = fuel;
            this.stations = stations;
            this.broken = broken;
         } else {
            throw new IllegalArgumentException("AH-1Z state");
         }
      }

      public UUID crew(int station) {
         return this.crew.get(station).orElse(null);
      }
   }
}
