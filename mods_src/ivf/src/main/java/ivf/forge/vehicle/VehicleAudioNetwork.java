package ivf.forge.vehicle;

import ivf.humvee.VehicleAcoustics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
import net.minecraftforge.network.simple.SimpleChannel;

public final class VehicleAudioNetwork {
   public static Consumer<VehicleAudioNetwork.Cue> receiver = cue -> {};
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "audio"), () -> "6", "6"::equals, "6"::equals
   );
   public static Consumer<VehicleAudioNetwork.Cue> sent;

   private VehicleAudioNetwork() {
   }

   public static void register() {
      CHANNEL.registerMessage(
         0, VehicleAudioNetwork.Cue.class, (p, b) -> NetStats.counted("audio", b, () -> encode(p, b)), VehicleAudioNetwork::decode, (p, ctx) -> {
            Context c = (Context)ctx.get();
            c.enqueueWork(() -> receiver.accept(p));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
   }

   public static void encode(VehicleAudioNetwork.Cue p, FriendlyByteBuf b) {
      b.writeResourceLocation(p.dimension());
      b.writeEnum(p.kind());
      b.writeDouble(p.position().x());
      b.writeDouble(p.position().y());
      b.writeDouble(p.position().z());
      b.writeFloat(p.pitch());
      b.writeLong(p.seed());
      b.writeLong(p.step());
      if (p.step() >= 0L) {
         b.writeUUID(p.clock());
      }

      if (p.kind().isEngine()) {
         b.writeUUID(p.engine());
         b.writeFloat(p.rpm());
         b.writeBoolean(p.running());
         b.writeFloat((float)p.velocity().x());
         b.writeFloat((float)p.velocity().y());
         b.writeFloat((float)p.velocity().z());
      }
   }

   public static VehicleAudioNetwork.Cue decode(FriendlyByteBuf b) {
      ResourceLocation dim = b.readResourceLocation();
      VehicleAcoustics.Kind kind = (VehicleAcoustics.Kind)b.readEnum(VehicleAcoustics.Kind.class);
      Vec3 pos = new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
      float pitch = b.readFloat();
      long seed = b.readLong();
      long step = b.readLong();
      UUID clock = step >= 0L ? b.readUUID() : null;
      UUID engine = kind.isEngine() ? b.readUUID() : null;
      float rpm = kind.isEngine() ? b.readFloat() : 0.0F;
      boolean running = kind.isEngine() && b.readBoolean();
      return new VehicleAudioNetwork.Cue(
         dim, kind, pos, pitch, seed, engine, rpm, running, clock, step, kind.isEngine() ? new Vec3(b.readFloat(), b.readFloat(), b.readFloat()) : Vec3.ZERO
      );
   }

   private static void send(ServerLevel level, VehicleAudioNetwork.Cue cue) {
      if (sent != null) {
         sent.accept(cue);
      }

      Vec3 p = cue.position();
      CHANNEL.send(PacketDistributor.NEAR.with(() -> new TargetPoint(p.x(), p.y(), p.z(), cue.kind().range() + 64.0, level.dimension())), cue);
   }

   public static void emit(ServerLevel level, VehicleAudioNetwork.Cue cue) {
      send(level, cue);
   }

   public static void emit(ServerLevel level, VehicleAcoustics.Kind kind, Vec3 position, float pitch) {
      send(level, new VehicleAudioNetwork.Cue(level.dimension().location(), kind, position, pitch, level.random.nextLong(), null, 0.0F, false));
   }

   public static void emit(ServerLevel level, VehicleAcoustics.Kind kind, Vec3 position, float pitch, UUID vehicle, long step) {
      send(
         level, new VehicleAudioNetwork.Cue(level.dimension().location(), kind, position, pitch, level.random.nextLong(), null, 0.0F, false, vehicle, step)
      );
   }

   public static void engine(HumveeEntity h) {
      engine(h, h.rig().engine().running());
   }

   public static void engine(HumveeEntity h, boolean running) {
      if (h.level() instanceof ServerLevel level) {
         send(level, engineCue(h, level, running));
      }
   }

   public static VehicleAudioNetwork.Cue engineCue(HumveeEntity h, ServerLevel level, boolean running) {
      BodyState r = VehicleWorld.get(level).root(h);
      Vec3 at = r.worldPoint(h.variant().enginePoint());
      return new VehicleAudioNetwork.Cue(
         level.dimension().location(),
         h.variant().bike() ? VehicleAcoustics.Kind.BIKE_ENGINE : VehicleAcoustics.Kind.ENGINE,
         at,
         1.0F,
         level.random.nextLong(),
         h.getUUID(),
         (float)h.rig().output().rpm(),
         running,
         null,
         -1L,
         running ? wire(r.pointVelocity(at)) : Vec3.ZERO
      );
   }

   private static Vec3 wire(Vec3 v) {
      return v != null && Double.isFinite(v.length()) ? (v.length() > 1900.0 ? v.multiply(1900.0 / v.length()) : v) : Vec3.ZERO;
   }

   public static void trackedEngine(Bmp2Entity entity, boolean running) {
      if (entity.level() instanceof ServerLevel level) {
         BodyState var7 = entity.assembly().owner().physics().state(entity.rig().hull());
         Vec3 deck = entity.spec() == TrackedSpec.BMP2 ? new Vec3(-0.28, 1.34, 2.88) : entity.enginePoint();
         Vec3 at = var7.worldPoint(deck);
         float rpm = entity.rpm(entity.rig().speed());
         send(
            level,
            new VehicleAudioNetwork.Cue(
               level.dimension().location(),
               VehicleAcoustics.Kind.trackedEngine(entity.spec().model().sounds()),
               at,
               1.0F,
               level.random.nextLong(),
               entity.getUUID(),
               rpm,
               running,
               null,
               -1L,
               running ? wire(var7.pointVelocity(at)) : Vec3.ZERO
            )
         );
      }
   }

   public record Cue(
      ResourceLocation dimension,
      VehicleAcoustics.Kind kind,
      Vec3 position,
      float pitch,
      long seed,
      UUID engine,
      float rpm,
      boolean running,
      UUID clock,
      long step,
      Vec3 velocity
   ) {
      public Cue(
         ResourceLocation dimension,
         VehicleAcoustics.Kind kind,
         Vec3 position,
         float pitch,
         long seed,
         UUID engine,
         float rpm,
         boolean running,
         UUID clock,
         long step
      ) {
         this(dimension, kind, position, pitch, seed, engine, rpm, running, clock, step, Vec3.ZERO);
      }

      public Cue(ResourceLocation dimension, VehicleAcoustics.Kind kind, Vec3 position, float pitch, long seed, UUID engine, float rpm, boolean running) {
         this(dimension, kind, position, pitch, seed, engine, rpm, running, null, -1L, Vec3.ZERO);
      }

      public Cue(
         ResourceLocation dimension,
         VehicleAcoustics.Kind kind,
         Vec3 position,
         float pitch,
         long seed,
         UUID engine,
         float rpm,
         boolean running,
         UUID clock,
         long step,
         Vec3 velocity
      ) {
         if (velocity != null && Double.isFinite(velocity.length()) && !(velocity.length() > 2000.0)) {
            velocity = new Vec3((float)velocity.x(), (float)velocity.y(), (float)velocity.z());
            if (step >= 0L != (clock != null)) {
               throw new IllegalArgumentException("Vehicle audio packet");
            } else if (dimension != null
               && kind != null
               && position != null
               && !(Math.abs(position.x()) > 3.0E7)
               && !(Math.abs(position.z()) > 3.0E7)
               && !(Math.abs(position.y()) > 4096.0)
               && Float.isFinite(pitch)
               && !(pitch < 0.25)
               && !(pitch > 4.0F)
               && Float.isFinite(rpm)
               && !(rpm < 0.0F)
               && !(rpm > 20000.0F)
               && kind.isEngine() == (engine != null)) {
               this.dimension = dimension;
               this.kind = kind;
               this.position = position;
               this.pitch = pitch;
               this.seed = seed;
               this.engine = engine;
               this.rpm = rpm;
               this.running = running;
               this.clock = clock;
               this.step = step;
               this.velocity = velocity;
            } else {
               throw new IllegalArgumentException("Vehicle audio packet");
            }
         } else {
            throw new IllegalArgumentException("Vehicle audio packet");
         }
      }
   }
}
