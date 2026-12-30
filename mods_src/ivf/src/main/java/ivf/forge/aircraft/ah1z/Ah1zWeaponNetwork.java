package ivf.forge.aircraft.ah1z;

import ivf.aircraft.ah1z.Ah1zTss;
import ivf.physics.math.Vec3;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Ah1zWeaponNetwork {
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("ivf:ah1z_weapons"), () -> "2", "2"::equals, "2"::equals);
   public static Consumer<Ah1zWeaponNetwork.State> receiver = s -> {};

   private Ah1zWeaponNetwork() {
   }

   public static void register() {
      CHANNEL.messageBuilder(Ah1zWeaponNetwork.Input.class, 0, NetworkDirection.PLAY_TO_SERVER)
         .encoder(Ah1zWeaponNetwork::encodeInput)
         .decoder(Ah1zWeaponNetwork::decodeInput)
         .consumerMainThread((p, c) -> {
            ServerPlayer player = ((Context)c.get()).getSender();
            if (player != null && player.level().getEntity(p.entity()) instanceof Ah1zEntity e) {
               e.weapons().input(player, p);
            }

            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
      CHANNEL.messageBuilder(Ah1zWeaponNetwork.State.class, 1, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(Ah1zWeaponNetwork::encodeState)
         .decoder(Ah1zWeaponNetwork::decodeState)
         .consumerMainThread((p, c) -> {
            receiver.accept(p);
            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
   }

   public static void encodeInput(Ah1zWeaponNetwork.Input p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeVarLong(p.sequence());
      b.writeFloat(p.yaw());
      b.writeFloat(p.pitch());
      b.writeByte(p.weapon());
      b.writeByte(
         (p.sensor() ? 1 : 0)
            | (p.fire() ? 2 : 0)
            | (p.track() ? 4 : 0)
            | (p.laser() ? 8 : 0)
            | (p.armed() ? 16 : 0)
            | (p.cage() ? 32 : 0)
            | (p.flares() ? 64 : 0)
      );
   }

   public static Ah1zWeaponNetwork.Input decodeInput(FriendlyByteBuf b) {
      int e = b.readVarInt();
      long s = b.readVarLong();
      float y = b.readFloat();
      float p = b.readFloat();
      int w = b.readUnsignedByte();
      int f = b.readUnsignedByte();
      return new Ah1zWeaponNetwork.Input(e, s, y, p, w, (f & 1) != 0, (f & 2) != 0, (f & 4) != 0, (f & 8) != 0, (f & 16) != 0, (f & 32) != 0, (f & 64) != 0);
   }

   public static void encodeState(Ah1zWeaponNetwork.State p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeBoolean(p.owner() != null);
      if (p.owner() != null) {
         b.writeUUID(p.owner());
      }

      b.writeByte(p.weapon());
      b.writeVarInt(p.gun());
      b.writeVarInt(p.missiles());
      b.writeByte((p.laser() ? 1 : 0) | (p.armed() ? 2 : 0) | (p.tracked() ? 4 : 0) | (p.visible() ? 8 : 0) | (p.limited() ? 16 : 0));
      b.writeBoolean(p.point() != null);
      if (p.point() != null) {
         b.writeDouble(p.point().x());
         b.writeDouble(p.point().y());
         b.writeDouble(p.point().z());
      }

      b.writeFloat(p.azimuth());
      b.writeFloat(p.elevation());
      b.writeByte(p.refusal());
      b.writeVarInt(p.flares());
   }

   public static Ah1zWeaponNetwork.State decodeState(FriendlyByteBuf b) {
      int e = b.readVarInt();
      UUID owner = b.readBoolean() ? b.readUUID() : null;
      int w = b.readUnsignedByte();
      int g = b.readVarInt();
      int m = b.readVarInt();
      int f = b.readUnsignedByte();
      Vec3 p = b.readBoolean() ? new Vec3(b.readDouble(), b.readDouble(), b.readDouble()) : null;
      return new Ah1zWeaponNetwork.State(
         e,
         owner,
         w,
         g,
         m,
         (f & 1) != 0,
         (f & 2) != 0,
         (f & 4) != 0,
         (f & 8) != 0,
         (f & 16) != 0,
         p,
         b.readFloat(),
         b.readFloat(),
         b.readUnsignedByte(),
         b.isReadable() ? b.readVarInt() : 0
      );
   }

   public record Input(
      int entity,
      long sequence,
      float yaw,
      float pitch,
      int weapon,
      boolean sensor,
      boolean fire,
      boolean track,
      boolean laser,
      boolean armed,
      boolean cage,
      boolean flares
   ) {
      public Input(
         int entity, long sequence, float yaw, float pitch, int weapon, boolean sensor, boolean fire, boolean track, boolean laser, boolean armed, boolean cage
      ) {
         this(entity, sequence, yaw, pitch, weapon, sensor, fire, track, laser, armed, cage, false);
      }

      public Input(int entity, long sequence, float yaw, float pitch, int weapon, boolean sensor, boolean fire, boolean track, boolean laser, boolean armed) {
         this(entity, sequence, yaw, pitch, weapon, sensor, fire, track, laser, armed, false, false);
      }

      public Input(
         int entity,
         long sequence,
         float yaw,
         float pitch,
         int weapon,
         boolean sensor,
         boolean fire,
         boolean track,
         boolean laser,
         boolean armed,
         boolean cage,
         boolean flares
      ) {
         if (sequence >= 0L
            && Float.isFinite(yaw)
            && Float.isFinite(pitch)
            && !(Math.abs(yaw) > 180.0F)
            && !(Math.abs(pitch) > 90.0F)
            && weapon >= 0
            && weapon < Ah1zTss.Weapon.values().length) {
            this.entity = entity;
            this.sequence = sequence;
            this.yaw = yaw;
            this.pitch = pitch;
            this.weapon = weapon;
            this.sensor = sensor;
            this.fire = fire;
            this.track = track;
            this.laser = laser;
            this.armed = armed;
            this.cage = cage;
            this.flares = flares;
         } else {
            throw new IllegalArgumentException("AH-1Z weapon input");
         }
      }
   }

   public record State(
      int entity,
      UUID owner,
      int weapon,
      int gun,
      int missiles,
      boolean laser,
      boolean armed,
      boolean tracked,
      boolean visible,
      boolean limited,
      Vec3 point,
      float azimuth,
      float elevation,
      int refusal,
      int flares
   ) {
      public State(
         int entity,
         UUID owner,
         int weapon,
         int gun,
         int missiles,
         boolean laser,
         boolean armed,
         boolean tracked,
         boolean visible,
         boolean limited,
         Vec3 point,
         float azimuth,
         float elevation,
         int refusal
      ) {
         this(entity, owner, weapon, gun, missiles, laser, armed, tracked, visible, limited, point, azimuth, elevation, refusal, 0);
      }

      public State(
         int entity,
         UUID owner,
         int weapon,
         int gun,
         int missiles,
         boolean laser,
         boolean armed,
         boolean tracked,
         boolean visible,
         boolean limited,
         Vec3 point,
         float azimuth,
         float elevation,
         int refusal,
         int flares
      ) {
         if (weapon >= 0
            && weapon < Ah1zTss.Weapon.values().length
            && gun >= 0
            && gun <= 750
            && missiles >= 0
            && missiles <= 18
            && Float.isFinite(azimuth)
            && Float.isFinite(elevation)
            && !(Math.abs(azimuth) > 180.0F)
            && !(Math.abs(elevation) > 90.0F)
            && refusal >= 0
            && refusal <= 9
            && flares >= 0) {
            this.entity = entity;
            this.owner = owner;
            this.weapon = weapon;
            this.gun = gun;
            this.missiles = missiles;
            this.laser = laser;
            this.armed = armed;
            this.tracked = tracked;
            this.visible = visible;
            this.limited = limited;
            this.point = point;
            this.azimuth = azimuth;
            this.elevation = elevation;
            this.refusal = refusal;
            this.flares = flares;
         } else {
            throw new IllegalArgumentException("AH-1Z weapon state");
         }
      }
   }
}
