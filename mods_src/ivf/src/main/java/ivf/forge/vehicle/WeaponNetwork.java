package ivf.forge.vehicle;

import ivf.humvee.HumveeTurretAim;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.math.Vec3;
import ivf.render.projectile.ProjectilePath;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
import net.minecraftforge.network.simple.SimpleChannel;

public final class WeaponNetwork {
   public static Consumer<WeaponNetwork.State> clientReceiver = state -> {};
   public static Consumer<WeaponNetwork.Effects> effectsReceiver = effects -> {};
   public static Consumer<WeaponNetwork.ProjectileFrame> projectileReceiver = frame -> {};
   public static Consumer<WeaponNetwork.Late> lateReceiver = late -> {};
   public static Consumer<WeaponNetwork.Marks> marksReceiver = marks -> {};
   public static Consumer<WeaponNetwork.Glass> glassReceiver = glass -> {};
   public static Consumer<WeaponNetwork.EntityHit> entityHitReceiver = hit -> {};
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "weapons"), () -> "14", "14"::equals, "14"::equals
   );
   public static final double RADIUS = 160.0;
   public static final double BURST_RADIUS = 512.0;
   private static final Map<HumveeEntity, WeaponNetwork.Sent> SENT = new WeakHashMap<>();
   public static final int KEEP_ALIVE_TICKS = 10;
   public static final int SKIP = 0;
   public static final int SEND = 1;
   public static final int HOLD_THEN_SEND = 2;

   private WeaponNetwork() {
   }

   public static void register() {
      CHANNEL.registerMessage(0, WeaponNetwork.Controls.class, WeaponNetwork::encodeControls, WeaponNetwork::decodeControls, (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null && player.level().getEntity(p.entity()) instanceof HumveeEntity vehicle) {
               vehicle.weaponControl(player, p);
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(
         1, WeaponNetwork.State.class, (p, b) -> NetStats.counted("weapon.state", b, () -> encodeState(p, b)), WeaponNetwork::decodeState, (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> clientReceiver.accept(p));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         2, WeaponNetwork.SeatRequest.class, (p, b) -> b.writeVarInt(p.entity()), b -> new WeaponNetwork.SeatRequest(b.readVarInt()), (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> {
               ServerPlayer player = c.getSender();
               if (player != null && player.getVehicle() instanceof HumveeEntity vehicle && vehicle.getId() == p.entity()) {
                  String refusal = vehicle.seatRefusal(player, -1);
                  if (refusal != null || !vehicle.cycleSeat(player)) {
                     player.displayClientMessage(Component.translatable(refusal == null ? "message.ivf.seat_none_free" : refusal), true);
                  }
               }
            });
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         3,
         WeaponNetwork.Effects.class,
         (p, b) -> NetStats.counted("weapon.effects", b, () -> encodeEffects(p, b)),
         WeaponNetwork::decodeEffects,
         (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> effectsReceiver.accept(p));
            c.setPacketHandled(true);
         },
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         4,
         WeaponNetwork.ProjectileFrame.class,
         (p, b) -> NetStats.counted("weapon.projectile", b, () -> encodeProjectile(p, b)),
         WeaponNetwork::decodeProjectile,
         (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> projectileReceiver.accept(p));
            c.setPacketHandled(true);
         },
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         5,
         WeaponNetwork.SeatSelect.class,
         (p, b) -> {
            b.writeVarInt(p.entity());
            b.writeVarInt(p.seat());
         },
         b -> new WeaponNetwork.SeatSelect(b.readVarInt(), b.readVarInt()),
         (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(
               () -> {
                  ServerPlayer player = c.getSender();
                  if (player != null && player.getVehicle() != null && player.getVehicle().getId() == p.entity()) {
                     String refusal = player.getVehicle() instanceof HumveeEntity h
                        ? h.seatRefusal(player, p.seat())
                        : (player.getVehicle() instanceof Bmp2Entity b ? b.seatRefusal(player, p.seat()) : "message.ivf.seat_not_inside");
                     if (refusal != null
                        || !(
                           player.getVehicle() instanceof HumveeEntity hx
                              ? hx.moveToSeat(player, p.seat())
                              : ((Bmp2Entity)player.getVehicle()).moveToSeat(player, p.seat())
                        )) {
                        player.displayClientMessage(Component.translatable(refusal == null ? "message.ivf.seat_taken" : refusal), true);
                     }
                  }
               }
            );
            c.setPacketHandled(true);
         },
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(6, WeaponNetwork.Late.class, (p, b) -> {
         encodeEffects(new WeaponNetwork.Effects(p.effect()), b);
         b.writeVarInt(p.elapsed());
      }, b -> new WeaponNetwork.Late(decodeEffects(b).effect(), b.readVarInt()), (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> lateReceiver.accept(p));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(7, WeaponNetwork.BeltToggle.class, (p, b) -> {}, b -> new WeaponNetwork.BeltToggle(), (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> SeatBelts.toggle(c.getSender()));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(
         8, WeaponNetwork.Marks.class, (p, b) -> NetStats.counted("weapon.marks", b, () -> encodeMarks(p, b)), WeaponNetwork::decodeMarks, (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> marksReceiver.accept(p));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         9,
         WeaponNetwork.EntityHit.class,
         (p, b) -> {
            b.writeVarInt(p.entity());
            b.writeBoolean(p.humanoid());
            b.writeFloat(p.width());
            b.writeFloat(p.height());
            b.writeFloat(p.across());
            b.writeFloat(p.up());
            b.writeBoolean(p.killed());
         },
         b -> new WeaponNetwork.EntityHit(b.readVarInt(), b.readBoolean(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readBoolean()),
         (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> entityHitReceiver.accept(p));
            c.setPacketHandled(true);
         },
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(10, WeaponNetwork.Glass.class, (p, b) -> NetStats.counted("weapon.glass", b, () -> {
         b.writeVarInt(p.entity());
         b.writeByteArray(p.state());
      }), b -> new WeaponNetwork.Glass(b.readVarInt(), b.readByteArray(5569)), (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> glassReceiver.accept(p));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      MountedWeapons.effects = (vehicle, effect) -> {
         Vec3 point = effect.hit() != null ? effect.hit() : effect.muzzle();
         MountedWeapons.Effect stamped = stamped(vehicle, effect);
         double range = range(effect);
         CHANNEL.send(
            PacketDistributor.NEAR.with(() -> new TargetPoint(point.x(), point.y(), point.z(), range, vehicle.level().dimension())),
            new WeaponNetwork.Effects(stamped)
         );
         LingeringEffects.happened(vehicle.level(), stamped, false, range);
      };
      MountedWeapons.projectiles = (vehicle, frame) -> {
         Vec3 point = frame.path().nodes().get(0).point();
         CHANNEL.send(PacketDistributor.NEAR.with(() -> new TargetPoint(point.x(), point.y(), point.z(), 160.0, vehicle.level().dimension())), frame);
      };
   }

   public static void entityHit(LivingEntity shooter, Entity target, Vec3 point, Vec3 incoming) {
      if (shooter instanceof ServerPlayer player && target != null && target != player) {
         AABB box = target.getBoundingBox();
         double width = box.getXsize();
         double height = box.getYsize();
         double cx = (box.minX + box.maxX) / 2.0;
         double cz = (box.minZ + box.maxZ) / 2.0;
         double length = Math.hypot(incoming.x(), incoming.z());
         double rx = length > 1.0E-6 ? -incoming.z() / length : 1.0;
         double rz = length > 1.0E-6 ? incoming.x() / length : 0.0;
         float across = (float)((point.x() - cx) * rx + (point.z() - cz) * rz);
         float up = (float)(point.y() - box.minY);
         boolean humanoid = height > 1.3 && width < 0.9;
         CHANNEL.send(
            PacketDistributor.PLAYER.with(() -> player),
            new WeaponNetwork.EntityHit(target.getId(), humanoid, (float)width, (float)height, across, up, !target.isAlive())
         );
      }
   }

   static double range(MountedWeapons.Effect effect) {
      return effect.impact() && effect.explosive() && effect.hitKind() < 3 ? 512.0 : 160.0;
   }

   public static MountedWeapons.Effect stamped(Entity vehicle, MountedWeapons.Effect effect) {
      if (effect.step() >= 0L) {
         return effect;
      } else {
         VehicleWorld world = VehicleWorld.find(vehicle.level());
         return effect.at(world == null ? 0L : world.physics().stepIndex());
      }
   }

   public static void encodeControls(WeaponNetwork.Controls p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeVarLong(p.sequence());
      b.writeVarInt(p.selected().ordinal());
      b.writeDouble(p.yaw());
      b.writeFloat(p.elevation());
      b.writeBoolean(p.trigger());
      b.writeBoolean(p.reload());
      b.writeBoolean(p.target() != null);
      if (p.target() != null) {
         b.writeDouble(p.target().x());
         b.writeDouble(p.target().y());
         b.writeDouble(p.target().z());
      }

      b.writeBoolean(!Double.isNaN(p.laidYaw()));
      if (!Double.isNaN(p.laidYaw())) {
         b.writeDouble(p.laidYaw());
         b.writeFloat(p.laidElevation());
      }
   }

   public static WeaponNetwork.Controls decodeControls(FriendlyByteBuf b) {
      int entity = b.readVarInt();
      long sequence = b.readVarLong();
      HumveeWeaponSystem.Weapon selected = HumveeWeaponSystem.Weapon.byId(b.readVarInt());
      double yaw = b.readDouble();
      float elevation = b.readFloat();
      boolean trigger = b.readBoolean();
      boolean reload = b.readBoolean();
      Vec3 target = b.readBoolean() ? new Vec3(b.readDouble(), b.readDouble(), b.readDouble()) : null;
      double laidYaw = Double.NaN;
      float laidElevation = 0.0F;
      if (b.readBoolean()) {
         laidYaw = b.readDouble();
         laidElevation = b.readFloat();
      }

      return new WeaponNetwork.Controls(entity, sequence, selected, yaw, elevation, trigger, reload, target, laidYaw, laidElevation);
   }

   public static void encodeProjectile(WeaponNetwork.ProjectileFrame p, FriendlyByteBuf b) {
      b.writeUUID(p.vehicle());
      b.writeLong(p.id());
      b.writeVarInt(p.weapon());
      b.writeVarInt(p.age());
      b.writeVarLong(p.launch());
      b.writeBoolean(p.path().alive());
      b.writeVarInt(p.path().nodes().size());

      for (ProjectilePath.Node node : p.path().nodes()) {
         b.writeDouble(node.time());
         vector(b, node.point());
         vector(b, node.velocity());
      }
   }

   public static WeaponNetwork.ProjectileFrame decodeProjectile(FriendlyByteBuf b) {
      UUID vehicle = b.readUUID();
      long id = b.readLong();
      int weapon = b.readVarInt();
      int age = b.readVarInt();
      long launch = b.readVarLong();
      boolean alive = b.readBoolean();
      int count = b.readVarInt();
      if (count >= 1 && count <= 72) {
         ArrayList<ProjectilePath.Node> nodes = new ArrayList<>(count);

         for (int i = 0; i < count; i++) {
            nodes.add(new ProjectilePath.Node(b.readDouble(), vector(b), vector(b)));
         }

         return new WeaponNetwork.ProjectileFrame(vehicle, id, weapon, age, launch, new ProjectilePath(nodes, alive));
      } else {
         throw new IllegalArgumentException("Projectile path budget");
      }
   }

   public static void encodeEffects(WeaponNetwork.Effects p, FriendlyByteBuf b) {
      MountedWeapons.Effect effect = p.effect();
      b.writeUUID(effect.vehicle());
      b.writeVarInt(effect.weapon());
      vector(b, effect.muzzle());
      vector(b, effect.direction());
      vector(b, effect.velocity());
      b.writeBoolean(effect.hit() != null);
      if (effect.hit() != null) {
         vector(b, effect.hit());
      }

      b.writeBoolean(effect.impact());
      b.writeBoolean(effect.explosive());
      b.writeLong(effect.projectile());
      b.writeVarInt(effect.age());
      b.writeBoolean(effect.normal() != null);
      if (effect.normal() != null) {
         vector(b, effect.normal());
      }

      b.writeInt(effect.blockState());
      b.writeVarInt(effect.hitKind());
      b.writeBoolean(effect.flight());
      b.writeVarInt(effect.cooldownTicks());
      b.writeVarInt(effect.detachedPart());
      b.writeLong(effect.step());
   }

   public static WeaponNetwork.Effects decodeEffects(FriendlyByteBuf b) {
      UUID uuid = b.readUUID();
      int weapon = b.readVarInt();
      Vec3 muzzle = vector(b);
      Vec3 direction = vector(b);
      Vec3 velocity = vector(b);
      Vec3 hit = b.readBoolean() ? vector(b) : null;
      boolean impact = b.readBoolean();
      boolean explosive = b.readBoolean();
      long projectile = b.readLong();
      int age = b.readVarInt();
      Vec3 normal = b.readBoolean() ? vector(b) : null;
      return new WeaponNetwork.Effects(
         new MountedWeapons.Effect(
            uuid,
            weapon,
            muzzle,
            direction,
            velocity,
            hit,
            impact,
            explosive,
            projectile,
            age,
            normal,
            b.readInt(),
            b.readVarInt(),
            b.readBoolean(),
            b.readVarInt(),
            b.readVarInt(),
            b.readLong()
         )
      );
   }

   public static void encodeMarks(WeaponNetwork.Marks p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      HitMarks.write(b, p.marks());
   }

   public static WeaponNetwork.Marks decodeMarks(FriendlyByteBuf b) {
      return new WeaponNetwork.Marks(b.readVarInt(), HitMarks.read(b));
   }

   private static void vector(FriendlyByteBuf b, Vec3 point) {
      b.writeDouble(point.x());
      b.writeDouble(point.y());
      b.writeDouble(point.z());
   }

   private static Vec3 vector(FriendlyByteBuf b) {
      return new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
   }

   public static void publish(HumveeEntity vehicle) {
      long now = vehicle.level().getGameTime();
      HumveeWeaponSystem.Snapshot snapshot = vehicle.weaponSystem().snapshot();
      double yaw = vehicle.weaponSystem().continuousYaw();
      WeaponNetwork.Sent last = SENT.get(vehicle);
      int plan = last == null ? 1 : plan(last.snapshot(), last.yaw(), last.tick(), snapshot, yaw, now);
      if (plan != 0) {
         if (plan == 2) {
            CHANNEL.send(
               PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> vehicle),
               new WeaponNetwork.State(vehicle.getId(), vehicle.getUUID(), now - 1L, last.snapshot(), last.yaw())
            );
         }

         SENT.put(vehicle, new WeaponNetwork.Sent(snapshot, yaw, now));
         CHANNEL.send(
            PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> vehicle), new WeaponNetwork.State(vehicle.getId(), vehicle.getUUID(), now, snapshot, yaw)
         );
      }
   }

   public static int plan(HumveeWeaponSystem.Snapshot lastSnapshot, double lastYaw, long lastTick, HumveeWeaponSystem.Snapshot snapshot, double yaw, long now) {
      if (now <= lastTick) {
         return 1;
      } else {
         boolean same = lastSnapshot.equals(snapshot) && Double.compare(lastYaw, yaw) == 0;
         if (same) {
            return now - lastTick < 10L ? 0 : 1;
         } else {
            return now - lastTick > 1L ? 2 : 1;
         }
      }
   }

   public static void publishTo(ServerPlayer player, HumveeEntity vehicle) {
      CHANNEL.send(
         PacketDistributor.PLAYER.with(() -> player),
         new WeaponNetwork.State(
            vehicle.getId(), vehicle.getUUID(), vehicle.level().getGameTime(), vehicle.weaponSystem().snapshot(), vehicle.weaponSystem().continuousYaw()
         )
      );
   }

   public static void encodeState(WeaponNetwork.State state, FriendlyByteBuf buffer) {
      buffer.writeVarInt(state.entity());
      buffer.writeUUID(state.uuid());
      buffer.writeVarLong(state.tick());
      HumveeWeaponSystem.Snapshot p = state.snapshot();
      buffer.writeVarInt(p.selected().ordinal());
      buffer.writeVarInt(p.ammo());
      buffer.writeVarInt(p.reserve());
      buffer.writeVarInt(p.reloadTicks());
      buffer.writeVarInt(p.cooldownTicks());
      buffer.writeFloat(p.yaw());
      buffer.writeFloat(p.elevation());
      buffer.writeFloat(p.heat());
      buffer.writeBoolean(p.overheated());
      buffer.writeVarLong(p.shots());
      buffer.writeVarInt(p.installedAmmo());
      buffer.writeVarInt(p.installedReloadTicks());
      buffer.writeDouble(state.continuousYaw());
   }

   public static WeaponNetwork.State decodeState(FriendlyByteBuf buffer) {
      return new WeaponNetwork.State(
         buffer.readVarInt(),
         buffer.readUUID(),
         buffer.readVarLong(),
         new HumveeWeaponSystem.Snapshot(
            HumveeWeaponSystem.Weapon.byId(buffer.readVarInt()),
            buffer.readVarInt(),
            buffer.readVarInt(),
            buffer.readVarInt(),
            buffer.readVarInt(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readFloat(),
            buffer.readBoolean(),
            buffer.readVarLong(),
            buffer.readVarInt(),
            buffer.readVarInt()
         ),
         buffer.readDouble()
      );
   }

   public record BeltToggle() {
   }

   public record Controls(
      int entity,
      long sequence,
      HumveeWeaponSystem.Weapon selected,
      double yaw,
      float elevation,
      boolean trigger,
      boolean reload,
      Vec3 target,
      double laidYaw,
      float laidElevation
   ) {
      public Controls(int entity, long sequence, HumveeWeaponSystem.Weapon selected, double yaw, float elevation, boolean trigger, boolean reload) {
         this(entity, sequence, selected, yaw, elevation, trigger, reload, null);
      }

      public Controls(int entity, long sequence, HumveeWeaponSystem.Weapon selected, double yaw, float elevation, boolean trigger, boolean reload, Vec3 target) {
         this(entity, sequence, selected, yaw, elevation, trigger, reload, target, Double.NaN, 0.0F);
      }

      public Controls(
         int entity,
         long sequence,
         HumveeWeaponSystem.Weapon selected,
         double yaw,
         float elevation,
         boolean trigger,
         boolean reload,
         Vec3 target,
         double laidYaw,
         float laidElevation
      ) {
         Objects.requireNonNull(selected);
         if (sequence >= 0L && Double.isFinite(yaw) && !(Math.abs(yaw) > 1.0E9) && Float.isFinite(elevation) && !(Math.abs(elevation) > 90.0F)) {
            if (Double.isNaN(laidYaw)
               || Double.isFinite(laidYaw) && !(Math.abs(laidYaw) > 1.0E9) && Float.isFinite(laidElevation) && !(Math.abs(laidElevation) > 90.0F)) {
               if (target == null || !(Math.abs(target.x()) > 3.0E7) && !(Math.abs(target.y()) > 100000.0) && !(Math.abs(target.z()) > 3.0E7)) {
                  this.entity = entity;
                  this.sequence = sequence;
                  this.selected = selected;
                  this.yaw = yaw;
                  this.elevation = elevation;
                  this.trigger = trigger;
                  this.reload = reload;
                  this.target = target;
                  this.laidYaw = laidYaw;
                  this.laidElevation = laidElevation;
               } else {
                  throw new IllegalArgumentException("Weapon target");
               }
            } else {
               throw new IllegalArgumentException("Weapon laying");
            }
         } else {
            throw new IllegalArgumentException("Weapon controls");
         }
      }
   }

   public record Effects(MountedWeapons.Effect effect) {
      public Effects(MountedWeapons.Effect effect) {
         Objects.requireNonNull(effect);
         HumveeWeaponSystem.Weapon.byId(effect.weapon());
         Objects.requireNonNull(effect.vehicle());
         Objects.requireNonNull(effect.muzzle());
         Objects.requireNonNull(effect.direction());
         Objects.requireNonNull(effect.velocity());
         this.effect = effect;
      }
   }

   public record EntityHit(int entity, boolean humanoid, float width, float height, float across, float up, boolean killed) {
   }

   public record Glass(int entity, byte[] state) {
      public Glass(int entity, byte[] state) {
         if (state.length > 5569) {
            throw new IllegalArgumentException("Windows");
         } else {
            this.entity = entity;
            this.state = state;
         }
      }
   }

   public record Late(MountedWeapons.Effect effect, int elapsed) {
      public Late(MountedWeapons.Effect effect, int elapsed) {
         new WeaponNetwork.Effects(effect);
         if (elapsed >= 0 && elapsed <= 2000) {
            this.effect = effect;
            this.elapsed = elapsed;
         } else {
            throw new IllegalArgumentException("Late effect");
         }
      }
   }

   public record Marks(int entity, List<HitMarks.Mark> marks) {
      public Marks(int entity, List<HitMarks.Mark> marks) {
         marks = List.copyOf(marks);
         if (marks.size() > 128) {
            throw new IllegalArgumentException("Hit marks");
         } else {
            this.entity = entity;
            this.marks = marks;
         }
      }
   }

   public record ProjectileFrame(UUID vehicle, long id, int weapon, int age, long launch, ProjectilePath path) {
      public ProjectileFrame(UUID vehicle, long id, int weapon, int age, long launch, ProjectilePath path) {
         Objects.requireNonNull(vehicle);
         Objects.requireNonNull(path);
         HumveeWeaponSystem.Weapon type = HumveeWeaponSystem.Weapon.byId(weapon);
         if (id >= 0L && age >= 0 && age <= 2000 && launch >= 0L && type != HumveeWeaponSystem.Weapon.NONE) {
            this.vehicle = vehicle;
            this.id = id;
            this.weapon = weapon;
            this.age = age;
            this.launch = launch;
            this.path = path;
         } else {
            throw new IllegalArgumentException("Projectile frame");
         }
      }
   }

   public record SeatRequest(int entity) {
   }

   public record SeatSelect(int entity, int seat) {
   }

   private record Sent(HumveeWeaponSystem.Snapshot snapshot, double yaw, long tick) {
   }

   public record State(int entity, UUID uuid, long tick, HumveeWeaponSystem.Snapshot snapshot, double continuousYaw) {
      public State(int entity, UUID uuid, long tick, HumveeWeaponSystem.Snapshot snapshot) {
         this(entity, uuid, tick, snapshot, snapshot.yaw());
      }

      public State(int entity, UUID uuid, long tick, HumveeWeaponSystem.Snapshot snapshot, double continuousYaw) {
         Objects.requireNonNull(uuid);
         Objects.requireNonNull(snapshot);
         if (tick >= 0L
            && Double.isFinite(continuousYaw)
            && !(Math.abs(continuousYaw) > 1.0E9)
            && !(Math.abs(HumveeTurretAim.wrap(continuousYaw - snapshot.yaw())) > 0.001)) {
            this.entity = entity;
            this.uuid = uuid;
            this.tick = tick;
            this.snapshot = snapshot;
            this.continuousYaw = continuousYaw;
         } else {
            throw new IllegalArgumentException("Weapon tick/angle");
         }
      }
   }
}
