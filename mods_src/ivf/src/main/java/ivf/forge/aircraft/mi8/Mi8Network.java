package ivf.forge.aircraft.mi8;

import ivf.aircraft.mi8.Mi8Definition;
import ivf.aircraft.mi8.Mi8Loadout;
import ivf.aircraft.mi8.Mi8Part;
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

public final class Mi8Network {
   static final int CREW = Mi8Definition.INSTANCE.crew().size();
   static final int MAX_BODIES = 8;
   static final int MAX_ID = 32;
   private static final double PART_BOUND = 4096.0;
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("ivf:mi8"), () -> "2", "2"::equals, "2"::equals);
   public static Consumer<Mi8Network.State> clientReceiver = s -> {};

   private Mi8Network() {
   }

   public static void register() {
      CHANNEL.messageBuilder(Mi8Network.State.class, 0, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(Mi8Network::encodeState)
         .decoder(Mi8Network::decodeState)
         .consumerMainThread((p, c) -> {
            clientReceiver.accept(p);
            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
   }

   public static void encodeState(Mi8Network.State p, FriendlyByteBuf b) {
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

      for (float v : new float[]{p.rotorRpm, p.tailRpm, p.flapLongitudinal, p.flapLateral, p.gas[0], p.gas[1], p.fuel}) {
         b.writeFloat(v);
      }

      b.writeByte(p.engines[0] | p.engines[1] << 2);
      b.writeByte(p.broken);

      for (Su25Network.Station st : p.stations) {
         b.writeUtf(st.store(), 32);
         b.writeVarInt(st.rounds());
      }
   }

   public static Mi8Network.State decodeState(FriendlyByteBuf b) {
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

         for (int i = 0; i < CREW; i++) {
            crew.add(b.readBoolean() ? Optional.of(b.readUUID()) : Optional.empty());
         }

         float[] t = new float[7];

         for (int i = 0; i < t.length; i++) {
            t[i] = b.readFloat();
         }

         int engines = b.readUnsignedByte();
         int broken = b.readUnsignedByte();
         ArrayList<Su25Network.Station> stations = new ArrayList<>();

         for (int i = 0; i < Mi8Loadout.SLOTS; i++) {
            stations.add(new Su25Network.Station(b.readUtf(32), b.readVarInt(), 0.0F));
         }

         return new Mi8Network.State(
            entity, uuid, poses, crew, t[0], t[1], t[2], t[3], new int[]{engines & 3, engines >> 2 & 3}, new float[]{t[4], t[5]}, t[6], broken, stations
         );
      } else {
         throw new IllegalArgumentException("Mi-8 packet budget");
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
      float fuel,
      int broken,
      List<Su25Network.Station> stations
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
         float fuel,
         int broken,
         List<Su25Network.Station> stations
      ) {
         poses = List.copyOf(poses);
         crew = List.copyOf(crew);
         engines = (int[])engines.clone();
         gas = (float[])gas.clone();
         stations = List.copyOf(stations);
         if (stations.size() != Mi8Loadout.SLOTS) {
            throw new IllegalArgumentException("Mi-8 stations");
         } else if (!poses.isEmpty()
            && poses.size() <= 7
            && crew.size() == Mi8Network.CREW
            && engines.length == 2
            && gas.length == 2
            && broken >= 0
            && broken < 1 << Mi8Part.values().length) {
            long prior = -1L;

            for (Su25Network.Pose p : poses) {
               if (p.step() <= prior || p.parts().size() != poses.get(0).parts().size()) {
                  throw new IllegalArgumentException("Mi-8 timeline");
               }

               prior = p.step();
            }

            for (float v : new float[]{rotorRpm, tailRpm, flapLongitudinal, flapLateral, fuel, gas[0], gas[1]}) {
               if (!Float.isFinite(v) || Math.abs(v) > 5000.0F) {
                  throw new IllegalArgumentException("Mi-8 telemetry");
               }
            }

            for (int e : engines) {
               if (e < 0 || e > 3) {
                  throw new IllegalArgumentException("Mi-8 engines");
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
            this.fuel = fuel;
            this.broken = broken;
            this.stations = stations;
         } else {
            throw new IllegalArgumentException("Mi-8 state");
         }
      }

      public UUID crew(int station) {
         return this.crew.get(station).orElse(null);
      }
   }
}
