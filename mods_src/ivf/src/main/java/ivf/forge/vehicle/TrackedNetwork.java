package ivf.forge.vehicle;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Crew;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
import net.minecraftforge.network.simple.SimpleChannel;

public final class TrackedNetwork {
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("ivf:tracks"), () -> "14", "14"::equals, "14"::equals);
   static final int MAX_SEATS = 16;
   static final int MAX_HATCHES = 31;
   public static Consumer<TrackedNetwork.State> clientReceiver = s -> {};
   public static Consumer<WeaponNetwork.Effects> effectsReceiver = e -> {};
   public static Consumer<WeaponNetwork.ProjectileFrame> projectileReceiver = e -> {};
   public static Consumer<WeaponNetwork.Late> lateReceiver = e -> {};

   private TrackedNetwork() {
   }

   public static void register() {
      CHANNEL.messageBuilder(TrackedNetwork.HatchControl.class, 4, NetworkDirection.PLAY_TO_SERVER)
         .encoder((p, b) -> b.writeVarInt(p.entity()))
         .decoder(b -> new TrackedNetwork.HatchControl(b.readVarInt()))
         .consumerMainThread((p, c) -> {
            ServerPlayer sender = ((Context)c.get()).getSender();
            if (sender != null && sender.level().getEntity(p.entity()) instanceof Bmp2Entity vehicle) {
               vehicle.toggleSeatHatch(sender);
            }

            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
      CHANNEL.messageBuilder(TrackedNetwork.Controls.class, 0, NetworkDirection.PLAY_TO_SERVER)
         .encoder(TrackedNetwork::encodeControls)
         .decoder(TrackedNetwork::decodeControls)
         .consumerMainThread((p, c) -> {
            ServerPlayer sender = ((Context)c.get()).getSender();
            if (sender != null && sender.level().getEntity(p.entity()) instanceof Bmp2Entity vehicle) {
               vehicle.control(sender, p);
            }

            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
      CHANNEL.messageBuilder(TrackedNetwork.State.class, 1, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(TrackedNetwork::encodeState)
         .decoder(TrackedNetwork::decodeState)
         .consumerMainThread((p, c) -> {
            clientReceiver.accept(p);
            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
      CHANNEL.messageBuilder(WeaponNetwork.Effects.class, 2, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(WeaponNetwork::encodeEffects)
         .decoder(WeaponNetwork::decodeEffects)
         .consumerMainThread((p, c) -> {
            effectsReceiver.accept(p);
            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
      CHANNEL.messageBuilder(WeaponNetwork.ProjectileFrame.class, 3, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(WeaponNetwork::encodeProjectile)
         .decoder(WeaponNetwork::decodeProjectile)
         .consumerMainThread((p, c) -> {
            projectileReceiver.accept(p);
            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
      MountedWeapons.trackedEffects = (vehicle, effect) -> {
         Vec3 p = effect.hit() == null ? effect.muzzle() : effect.hit();
         MountedWeapons.Effect stamped = WeaponNetwork.stamped(vehicle, effect);
         CHANNEL.send(
            PacketDistributor.NEAR.with(() -> new TargetPoint(p.x(), p.y(), p.z(), WeaponNetwork.range(effect), vehicle.level().dimension())),
            new WeaponNetwork.Effects(stamped)
         );
         LingeringEffects.happened(vehicle.level(), stamped, true, WeaponNetwork.range(effect));
      };
      CHANNEL.messageBuilder(WeaponNetwork.Late.class, 5, NetworkDirection.PLAY_TO_CLIENT).encoder((p, b) -> {
         WeaponNetwork.encodeEffects(new WeaponNetwork.Effects(p.effect()), b);
         b.writeVarInt(p.elapsed());
      }).decoder(b -> new WeaponNetwork.Late(WeaponNetwork.decodeEffects(b).effect(), b.readVarInt())).consumerMainThread((p, c) -> {
         lateReceiver.accept(p);
         ((Context)c.get()).setPacketHandled(true);
      }).add();
      MountedWeapons.trackedProjectiles = (vehicle, frame) -> {
         Vec3 p = frame.path().nodes().get(0).point();
         CHANNEL.send(PacketDistributor.NEAR.with(() -> new TargetPoint(p.x(), p.y(), p.z(), 160.0, vehicle.level().dimension())), frame);
      };
   }

   private static void encodeControls(TrackedNetwork.Controls p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity);
      b.writeVarLong(p.sequence);
      b.writeFloat(p.throttle);
      b.writeFloat(p.steer);
      b.writeBoolean(p.brake);
      b.writeBoolean(p.toggleEngine);
      b.writeBoolean(p.cycleSeat);
      b.writeFloat(p.yaw);
      b.writeFloat(p.elevation);
      b.writeBoolean(p.trigger);
      b.writeByte(p.ammo);
      b.writeBoolean(p.reload);
      b.writeBoolean(p.target != null);
      if (p.target != null) {
         b.writeDouble(p.target.x());
         b.writeDouble(p.target.y());
         b.writeDouble(p.target.z());
      }
   }

   private static TrackedNetwork.Controls decodeControls(FriendlyByteBuf b) {
      int entity = b.readVarInt();
      long sequence = b.readVarLong();
      float throttle = b.readFloat();
      float steer = b.readFloat();
      boolean brake = b.readBoolean();
      boolean engine = b.readBoolean();
      boolean seat = b.readBoolean();
      float yaw = b.readFloat();
      float elevation = b.readFloat();
      boolean trigger = b.readBoolean();
      int ammo = b.readByte();
      boolean reload = b.readBoolean();
      Vec3 target = b.readBoolean() ? new Vec3(b.readDouble(), b.readDouble(), b.readDouble()) : null;
      return new TrackedNetwork.Controls(entity, sequence, throttle, steer, brake, engine, seat, yaw, elevation, trigger, ammo, reload, target);
   }

   public static void encodeState(TrackedNetwork.State p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity);
      b.writeUUID(p.uuid);
      b.writeVarInt(p.poses.size());
      b.writeVarInt(p.poses.get(0).parts.size());

      for (TrackedNetwork.Pose pose : p.poses) {
         b.writeVarLong(pose.step);
         vector(b, pose.velocity);
         vector(b, pose.omega);
         TrackedNetwork.Part root = pose.parts.get(0);
         b.writeDouble(root.position.x());
         b.writeDouble(root.position.y());
         b.writeDouble(root.position.z());
         rotation(b, root.rotation);
         Quat inverse = root.rotation.conjugate();

         for (int i = 1; i < pose.parts.size(); i++) {
            TrackedNetwork.Part part = pose.parts.get(i);
            Vec3 local = inverse.rotate(part.position.subtract(root.position));

            for (double v : new double[]{local.x(), local.y(), local.z()}) {
               if (Math.abs(v) > 7.99) {
                  throw new IllegalArgumentException("Tracked assembly escaped packet bounds");
               }

               b.writeShort((int)Math.round(v * 4096.0));
            }

            rotation(b, inverse.multiply(part.rotation));
         }
      }

      b.writeVarInt(p.seats.size());
      p.seats.forEach((id, seat) -> {
         b.writeUUID(id);
         b.writeByte(seat);
      });
      b.writeBoolean(p.running);
      b.writeBoolean(p.parking);
      b.writeByte(p.selected);

      for (int load : p.loads) {
         b.writeVarInt(load);
      }

      for (int reload : p.reloads) {
         b.writeVarInt(reload);
      }

      b.writeVarInt(p.damage);
      b.writeVarInt(p.hatches);
      b.writeVarInt(p.hatchTimes.size());

      for (float t : p.hatchTimes) {
         b.writeFloat(t);
      }

      b.writeVarInt(p.jam);
   }

   public static TrackedNetwork.State decodeState(FriendlyByteBuf b) {
      int entity = b.readVarInt();
      UUID uuid = b.readUUID();
      int frames = b.readVarInt();
      int count = b.readVarInt();
      if (frames >= 1 && frames <= 7 && count >= 3 && count <= 256) {
         ArrayList<TrackedNetwork.Pose> poses = new ArrayList<>();

         for (int n = 0; n < frames; n++) {
            long step = b.readVarLong();
            Vec3 velocity = vector(b);
            Vec3 omega = vector(b);
            Vec3 root = new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
            Quat q = rotation(b);
            ArrayList<TrackedNetwork.Part> parts = new ArrayList<>();
            parts.add(new TrackedNetwork.Part(root, q));

            for (int i = 1; i < count; i++) {
               Vec3 local = new Vec3(b.readShort() / 4096.0, b.readShort() / 4096.0, b.readShort() / 4096.0);
               parts.add(new TrackedNetwork.Part(root.add(q.rotate(local)), q.multiply(rotation(b))));
            }

            poses.add(new TrackedNetwork.Pose(step, velocity, omega, parts));
         }

         int seats = b.readVarInt();
         if (seats >= 0 && seats <= 16) {
            LinkedHashMap<UUID, Integer> map = new LinkedHashMap<>();

            for (int i = 0; i < seats; i++) {
               if (map.put(b.readUUID(), Integer.valueOf(b.readUnsignedByte())) != null) {
                  throw new IllegalArgumentException("Repeated tracked passenger");
               }
            }

            boolean running = b.readBoolean();
            boolean parking = b.readBoolean();
            int selected = b.readUnsignedByte();
            ArrayList<Integer> loads = new ArrayList<>();

            for (int ix = 0; ix < Bmp2Weapons.Ammo.values().length; ix++) {
               loads.add(b.readVarInt());
            }

            ArrayList<Integer> reloads = new ArrayList<>();

            for (int ix = 0; ix < Bmp2Weapons.Ammo.values().length; ix++) {
               reloads.add(b.readVarInt());
            }

            int damage = b.readVarInt();
            int mask = b.readVarInt();
            int hatchCount = b.readVarInt();
            if (hatchCount >= 0 && hatchCount <= 31) {
               ArrayList<Float> times = new ArrayList<>();

               for (int ix = 0; ix < hatchCount; ix++) {
                  times.add(b.readFloat());
               }

               return new TrackedNetwork.State(
                  entity, uuid, poses, map, running, parking, selected, loads, reloads, damage, mask, times, b.isReadable() ? b.readVarInt() : 0
               );
            } else {
               throw new IllegalArgumentException("Tracked hatch budget");
            }
         } else {
            throw new IllegalArgumentException("Tracked seat budget");
         }
      } else {
         throw new IllegalArgumentException("Tracked packet budget");
      }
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
      float throttle,
      float steer,
      boolean brake,
      boolean toggleEngine,
      boolean cycleSeat,
      float yaw,
      float elevation,
      boolean trigger,
      int ammo,
      boolean reload,
      Vec3 target
   ) {
      public Controls(
         int entity,
         long sequence,
         float throttle,
         float steer,
         boolean brake,
         boolean toggleEngine,
         boolean cycleSeat,
         float yaw,
         float elevation,
         boolean trigger
      ) {
         this(entity, sequence, throttle, steer, brake, toggleEngine, cycleSeat, yaw, elevation, trigger, -1, false);
      }

      public Controls(
         int entity,
         long sequence,
         float throttle,
         float steer,
         boolean brake,
         boolean toggleEngine,
         boolean cycleSeat,
         float yaw,
         float elevation,
         boolean trigger,
         int ammo,
         boolean reload
      ) {
         this(entity, sequence, throttle, steer, brake, toggleEngine, cycleSeat, yaw, elevation, trigger, ammo, reload, null);
      }

      public Controls(
         int entity,
         long sequence,
         float throttle,
         float steer,
         boolean brake,
         boolean toggleEngine,
         boolean cycleSeat,
         float yaw,
         float elevation,
         boolean trigger,
         int ammo,
         boolean reload,
         Vec3 target
      ) {
         if (target == null || !(Math.abs(target.x()) > 3.0E7) && !(Math.abs(target.y()) > 100000.0) && !(Math.abs(target.z()) > 3.0E7)) {
            if (ammo >= -1
               && ammo < Bmp2Weapons.Ammo.values().length
               && sequence >= 0L
               && Float.isFinite(throttle)
               && !(Math.abs(throttle) > 1.0F)
               && Float.isFinite(steer)
               && !(Math.abs(steer) > 1.0F)
               && Float.isFinite(yaw)
               && !(Math.abs(yaw) > 180.01)
               && Float.isFinite(elevation)
               && !(elevation < -20.01)
               && !(elevation > 80.01)) {
               this.entity = entity;
               this.sequence = sequence;
               this.throttle = throttle;
               this.steer = steer;
               this.brake = brake;
               this.toggleEngine = toggleEngine;
               this.cycleSeat = cycleSeat;
               this.yaw = yaw;
               this.elevation = elevation;
               this.trigger = trigger;
               this.ammo = ammo;
               this.reload = reload;
               this.target = target;
            } else {
               throw new IllegalArgumentException("Tracked controls");
            }
         } else {
            throw new IllegalArgumentException("Tracked target");
         }
      }
   }

   public record HatchControl(int entity) {
   }

   public record Part(Vec3 position, Quat rotation) {
   }

   public record Pose(long step, Vec3 velocity, Vec3 omega, List<TrackedNetwork.Part> parts) {
      public Pose(long step, Vec3 velocity, Vec3 omega, List<TrackedNetwork.Part> parts) {
         parts = List.copyOf(parts);
         if (step >= 0L && parts.size() >= 3 && parts.size() <= 256) {
            this.step = step;
            this.velocity = velocity;
            this.omega = omega;
            this.parts = parts;
         } else {
            throw new IllegalArgumentException("Tracked pose budget");
         }
      }
   }

   public record State(
      int entity,
      UUID uuid,
      List<TrackedNetwork.Pose> poses,
      Map<UUID, Integer> seats,
      boolean running,
      boolean parking,
      int selected,
      List<Integer> loads,
      List<Integer> reloads,
      int damage,
      int hatches,
      List<Float> hatchTimes,
      int jam
   ) {
      public State(
         int entity,
         UUID uuid,
         List<TrackedNetwork.Pose> poses,
         Map<UUID, Integer> seats,
         boolean running,
         boolean parking,
         int selected,
         List<Integer> loads,
         List<Integer> reloads,
         int damage,
         int hatches,
         List<Float> hatchTimes
      ) {
         this(entity, uuid, poses, seats, running, parking, selected, loads, reloads, damage, hatches, hatchTimes, 0);
      }

      public State(
         int entity, UUID uuid, List<TrackedNetwork.Pose> poses, Map<UUID, Integer> seats, boolean running, boolean parking, int ammunition, int damage
      ) {
         this(
            entity,
            uuid,
            poses,
            seats,
            running,
            parking,
            0,
            fullLoads(ammunition),
            Collections.nCopies(Bmp2Weapons.Ammo.values().length, 0),
            damage,
            0,
            Collections.nCopies(Bmp2Crew.HATCHES.size(), 0.0F)
         );
      }

      public State(
         int entity,
         UUID uuid,
         List<TrackedNetwork.Pose> poses,
         Map<UUID, Integer> seats,
         boolean running,
         boolean parking,
         int selected,
         List<Integer> loads,
         List<Integer> reloads,
         int damage,
         int hatches,
         List<Float> hatchTimes,
         int jam
      ) {
         hatchTimes = List.copyOf(hatchTimes);
         loads = List.copyOf(loads);
         reloads = List.copyOf(reloads);
         Bmp2Weapons.validate(selected, loads, reloads);
         if (hatchTimes.size() <= 31
            && (hatches & ~((1 << hatchTimes.size()) - 1)) == 0
            && !hatchTimes.stream().anyMatch(v -> v == null || !Float.isFinite(v) || v < 0.0F || v > 120.0F)) {
            poses = List.copyOf(poses);
            seats = Map.copyOf(seats);
            if (!poses.isEmpty() && poses.size() <= 7 && seats.size() <= 16 && (damage & -64) == 0) {
               long prior = -1L;

               for (TrackedNetwork.Pose p : poses) {
                  if (p.step() <= prior || p.parts().size() != poses.get(0).parts().size()) {
                     throw new IllegalArgumentException("Tracked timeline");
                  }

                  prior = p.step();
               }

               if (new HashSet<>(seats.values()).size() == seats.size() && !seats.values().stream().anyMatch(i -> i < 0 || i >= 16)) {
                  this.entity = entity;
                  this.uuid = uuid;
                  this.poses = poses;
                  this.seats = seats;
                  this.running = running;
                  this.parking = parking;
                  this.selected = selected;
                  this.loads = loads;
                  this.reloads = reloads;
                  this.damage = damage;
                  this.hatches = hatches;
                  this.hatchTimes = hatchTimes;
                  this.jam = jam;
               } else {
                  throw new IllegalArgumentException("Tracked seats");
               }
            } else {
               throw new IllegalArgumentException("Tracked state");
            }
         } else {
            throw new IllegalArgumentException("Tracked hatches");
         }
      }

      public int ammunition() {
         return this.loads.get(this.selected);
      }

      private static List<Integer> fullLoads(int ammunition) {
         ArrayList<Integer> list = new ArrayList<>();

         for (Bmp2Weapons.Ammo a : Bmp2Weapons.Ammo.values()) {
            list.add(a == Bmp2Weapons.Ammo.AP ? ammunition : a.capacity);
         }

         return List.copyOf(list);
      }
   }
}
