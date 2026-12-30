package ivf.forge.aircraft.weapons;

import ivf.forge.vehicle.LingeringEffects;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
import net.minecraftforge.network.simple.SimpleChannel;

public final class AircraftWeaponNetwork {
   public static final int LOCK_NONE = 0;
   public static final int LOCK_POINT = 1;
   public static final int LOCK_ENTITY = 2;
   public static final int LOCK_AIR = 3;
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf:aircraft_weapons"), () -> "4", "4"::equals, "4"::equals
   );
   public static Consumer<WeaponNetwork.Effects> effectsReceiver = e -> {};
   public static Consumer<WeaponNetwork.ProjectileFrame> projectileReceiver = e -> {};
   public static Consumer<AircraftWeaponNetwork.BlastFx> blastReceiver = e -> {};
   public static Consumer<AircraftWeaponNetwork.BlastLate> lateBlastReceiver = e -> {};
   public static Consumer<AircraftWeaponNetwork.Launch> launchReceiver = e -> {};
   public static Consumer<AircraftWeaponNetwork.Flares> flareReceiver = e -> {};
   public static Consumer<AircraftWeaponNetwork.Status> statusReceiver = e -> {};
   public static final double BLAST_RANGE = 2400.0;
   public static final int LATE_TICKS = 1300;
   public static final int LATE_SMALL = 360;
   static final int LATE_MAX = 48;
   private static boolean registered;

   private AircraftWeaponNetwork() {
   }

   public static synchronized void register() {
      if (!registered) {
         registered = true;
         CHANNEL.messageBuilder(WeaponNetwork.Effects.class, 0, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(WeaponNetwork::encodeEffects)
            .decoder(WeaponNetwork::decodeEffects)
            .consumerMainThread((p, c) -> {
               effectsReceiver.accept(p);
               ((Context)c.get()).setPacketHandled(true);
            })
            .add();
         CHANNEL.messageBuilder(WeaponNetwork.ProjectileFrame.class, 1, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(WeaponNetwork::encodeProjectile)
            .decoder(WeaponNetwork::decodeProjectile)
            .consumerMainThread((p, c) -> {
               projectileReceiver.accept(p);
               ((Context)c.get()).setPacketHandled(true);
            })
            .add();
         CHANNEL.messageBuilder(AircraftWeaponNetwork.BlastFx.class, 2, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(AircraftWeaponNetwork::encodeBlast)
            .decoder(AircraftWeaponNetwork::decodeBlast)
            .consumerMainThread((p, c) -> {
               blastReceiver.accept(p);
               ((Context)c.get()).setPacketHandled(true);
            })
            .add();
         CHANNEL.messageBuilder(AircraftWeaponNetwork.Flares.class, 3, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(AircraftWeaponNetwork::encodeFlares)
            .decoder(AircraftWeaponNetwork::decodeFlares)
            .consumerMainThread((p, c) -> {
               flareReceiver.accept(p);
               ((Context)c.get()).setPacketHandled(true);
            })
            .add();
         CHANNEL.messageBuilder(AircraftWeaponNetwork.Input.class, 4, NetworkDirection.PLAY_TO_SERVER)
            .encoder(AircraftWeaponNetwork::encodeInput)
            .decoder(AircraftWeaponNetwork::decodeInput)
            .consumerMainThread((p, c) -> {
               ServerPlayer sender = ((Context)c.get()).getSender();
               if (sender != null && sender.level().getEntity(p.entity()) instanceof AircraftWeaponNetwork.Armed armed) {
                  armed.weaponInput(sender, p);
               }

               ((Context)c.get()).setPacketHandled(true);
            })
            .add();
         CHANNEL.messageBuilder(AircraftWeaponNetwork.Status.class, 5, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(AircraftWeaponNetwork::encodeStatus)
            .decoder(AircraftWeaponNetwork::decodeStatus)
            .consumerMainThread((p, c) -> {
               statusReceiver.accept(p);
               ((Context)c.get()).setPacketHandled(true);
            })
            .add();
         CHANNEL.messageBuilder(AircraftWeaponNetwork.Launch.class, 6, NetworkDirection.PLAY_TO_CLIENT).encoder((p, b) -> {
            b.writeLong(p.projectile());
            b.writeByte(p.warhead());
            b.writeByte(p.visual());
         }).decoder(b -> new AircraftWeaponNetwork.Launch(b.readLong(), b.readByte(), b.readUnsignedByte())).consumerMainThread((p, c) -> {
            launchReceiver.accept(p);
            ((Context)c.get()).setPacketHandled(true);
         }).add();
         CHANNEL.messageBuilder(AircraftWeaponNetwork.BlastLate.class, 7, NetworkDirection.PLAY_TO_CLIENT).encoder((p, b) -> {
            encodeBlast(p.fx(), b);
            b.writeVarInt(p.elapsed());
         }).decoder(b -> new AircraftWeaponNetwork.BlastLate(decodeBlast(b), b.readVarInt())).consumerMainThread((p, c) -> {
            lateBlastReceiver.accept(p);
            ((Context)c.get()).setPacketHandled(true);
         }).add();
         MountedWeapons.aircraftEffects = (aircraft, effect) -> {
            Vec3 p = effect.hit() == null ? effect.muzzle() : effect.hit();
            MountedWeapons.Effect stamped = WeaponNetwork.stamped(aircraft, effect);
            double range = effect.impact() && effect.hit() != null ? 2400.0 : 160.0;
            CHANNEL.send(
               PacketDistributor.NEAR.with(() -> new TargetPoint(p.x(), p.y(), p.z(), range, aircraft.level().dimension())),
               new WeaponNetwork.Effects(stamped)
            );
            LingeringEffects.happened(aircraft.level(), stamped, true, range);
         };
         MountedWeapons.aircraftProjectiles = (aircraft, frame) -> {
            Vec3 p = frame.path().nodes().get(0).point();
            CHANNEL.send(PacketDistributor.NEAR.with(() -> new TargetPoint(p.x(), p.y(), p.z(), 160.0, aircraft.level().dimension())), frame);
         };
      }
   }

   public static void effect(Entity source, MountedWeapons.Effect effect) {
      MountedWeapons.aircraftEffects.accept(source, effect);
   }

   public static void frame(Entity source, WeaponNetwork.ProjectileFrame frame) {
      MountedWeapons.aircraftProjectiles.accept(source, frame);
   }

   public static void blast(ServerLevel level, AircraftWeaponNetwork.BlastFx fx) {
      Vec3 p = fx.point();
      CHANNEL.send(PacketDistributor.NEAR.with(() -> new TargetPoint(p.x(), p.y(), p.z(), 2400.0, level.dimension())), fx);
      AircraftWeaponNetwork.Late.happened(level, fx);
   }

   public static void launch(ServerLevel level, Vec3 at, long projectile, WeaponFx.Warhead warhead) {
      CHANNEL.send(
         PacketDistributor.NEAR.with(() -> new TargetPoint(at.x(), at.y(), at.z(), 2400.0, level.dimension())),
         new AircraftWeaponNetwork.Launch(projectile, warhead.ordinal())
      );
   }

   public static void launch(ServerLevel level, Vec3 at, long projectile, WeaponFx.Warhead warhead, int visual) {
      CHANNEL.send(
         PacketDistributor.NEAR.with(() -> new TargetPoint(at.x(), at.y(), at.z(), 2400.0, level.dimension())),
         new AircraftWeaponNetwork.Launch(projectile, warhead.ordinal(), visual)
      );
   }

   public static void flightVisual(ServerLevel level, Vec3 at, long projectile, WeaponFx.Warhead warhead, int visual) {
      CHANNEL.send(
         PacketDistributor.NEAR.with(() -> new TargetPoint(at.x(), at.y(), at.z(), 160.0, level.dimension())),
         new AircraftWeaponNetwork.Launch(projectile, warhead.ordinal(), visual)
      );
   }

   public static void flares(ServerLevel level, AircraftWeaponNetwork.Flares flares) {
      Vec3 p = flares.points().get(0);
      CHANNEL.send(PacketDistributor.NEAR.with(() -> new TargetPoint(p.x(), p.y(), p.z(), 2400.0, level.dimension())), flares);
   }

   public static void status(ServerPlayer player, AircraftWeaponNetwork.Status status) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), status);
   }

   private static void vector(FriendlyByteBuf b, Vec3 v) {
      b.writeDouble(v.x());
      b.writeDouble(v.y());
      b.writeDouble(v.z());
   }

   private static Vec3 vector(FriendlyByteBuf b) {
      return new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
   }

   static void encodeBlast(AircraftWeaponNetwork.BlastFx p, FriendlyByteBuf b) {
      vector(b, p.point());
      b.writeFloat(p.scale());
      b.writeBoolean(p.ground());
      b.writeBoolean(p.buried());
      b.writeByte(p.warhead());
      b.writeLong(p.step());
      if (p.step() >= 0L) {
         b.writeUUID(p.clock());
      }
   }

   static AircraftWeaponNetwork.BlastFx decodeBlast(FriendlyByteBuf b) {
      Vec3 point = vector(b);
      float scale = b.readFloat();
      boolean ground = b.readBoolean();
      boolean buried = b.readBoolean();
      int warhead = b.readByte();
      long step = b.readLong();
      return new AircraftWeaponNetwork.BlastFx(point, scale, ground, buried, warhead, step >= 0L ? b.readUUID() : null, step);
   }

   static void encodeFlares(AircraftWeaponNetwork.Flares p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeVarInt(p.points().size());

      for (Vec3 v : p.points()) {
         vector(b, v);
      }

      vector(b, p.velocity());
   }

   static AircraftWeaponNetwork.Flares decodeFlares(FriendlyByteBuf b) {
      int e = b.readVarInt();
      int n = b.readVarInt();
      if (n >= 1 && n <= 16) {
         ArrayList<Vec3> list = new ArrayList<>(n);

         for (int i = 0; i < n; i++) {
            list.add(vector(b));
         }

         return new AircraftWeaponNetwork.Flares(e, list, vector(b));
      } else {
         throw new IllegalArgumentException("Flares budget");
      }
   }

   static void encodeInput(AircraftWeaponNetwork.Input p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeVarLong(p.sequence());
      b.writeBoolean(p.gun());
      b.writeBoolean(p.store());
      b.writeByte(p.select());
      b.writeByte(p.mode());
      b.writeByte(p.fuze());
      b.writeBoolean(p.lock());
      b.writeBoolean(p.flares());
      b.writeFloat(p.lookYaw());
      b.writeFloat(p.lookPitch());
   }

   static AircraftWeaponNetwork.Input decodeInput(FriendlyByteBuf b) {
      return new AircraftWeaponNetwork.Input(
         b.readVarInt(),
         b.readVarLong(),
         b.readBoolean(),
         b.readBoolean(),
         b.readByte(),
         b.readByte(),
         b.readByte(),
         b.readBoolean(),
         b.readBoolean(),
         b.readFloat(),
         b.readFloat()
      );
   }

   static void encodeStatus(AircraftWeaponNetwork.Status p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeUtf(p.selected(), 32);
      b.writeVarInt(p.count());
      b.writeByte(p.mode());
      b.writeByte(p.fuze());
      b.writeVarInt(p.gunRounds());
      b.writeVarInt(p.flares());
      b.writeByte(p.lockKind());
      if (p.lockPoint() != null) {
         vector(b, p.lockPoint());
      }

      b.writeVarInt(p.lockEntity() + 1);
   }

   static AircraftWeaponNetwork.Status decodeStatus(FriendlyByteBuf b) {
      int e = b.readVarInt();
      String s = b.readUtf(32);
      int count = b.readVarInt();
      int mode = b.readByte();
      int fuze = b.readByte();
      int gun = b.readVarInt();
      int flares = b.readVarInt();
      int kind = b.readByte();
      Vec3 point = kind == 0 ? null : vector(b);
      return new AircraftWeaponNetwork.Status(e, s, count, mode, fuze, gun, flares, kind, point, b.readVarInt() - 1);
   }

   public interface Armed {
      void weaponInput(ServerPlayer var1, AircraftWeaponNetwork.Input var2);
   }

   public record BlastFx(Vec3 point, float scale, boolean ground, boolean buried, int warhead, UUID clock, long step) {
      public BlastFx(Vec3 point, float scale, boolean ground, boolean buried, int warhead, UUID clock, long step) {
         if (point != null
            && Float.isFinite(scale)
            && !(scale <= 0.0F)
            && !(scale > 16.0F)
            && warhead >= 0
            && warhead < WeaponFx.Warhead.values().length
            && clock == null == step < 0L) {
            this.point = point;
            this.scale = scale;
            this.ground = ground;
            this.buried = buried;
            this.warhead = warhead;
            this.clock = clock;
            this.step = step;
         } else {
            throw new IllegalArgumentException("Blast effect");
         }
      }

      public AircraftWeaponNetwork.BlastFx untimed() {
         return new AircraftWeaponNetwork.BlastFx(this.point, this.scale, this.ground, this.buried, this.warhead, null, -1L);
      }
   }

   public record BlastLate(AircraftWeaponNetwork.BlastFx fx, int elapsed) {
      public BlastLate(AircraftWeaponNetwork.BlastFx fx, int elapsed) {
         if (fx != null && elapsed >= 0 && elapsed <= 1300) {
            this.fx = fx;
            this.elapsed = elapsed;
         } else {
            throw new IllegalArgumentException("Late blast");
         }
      }
   }

   public record Flares(int entity, List<Vec3> points, Vec3 velocity) {
      public Flares(int entity, List<Vec3> points, Vec3 velocity) {
         points = List.copyOf(points);
         if (!points.isEmpty() && points.size() <= 16 && velocity != null) {
            this.entity = entity;
            this.points = points;
            this.velocity = velocity;
         } else {
            throw new IllegalArgumentException("Flares");
         }
      }
   }

   public record Input(
      int entity, long sequence, boolean gun, boolean store, int select, int mode, int fuze, boolean lock, boolean flares, float lookYaw, float lookPitch
   ) {
      public Input(
         int entity, long sequence, boolean gun, boolean store, int select, int mode, int fuze, boolean lock, boolean flares, float lookYaw, float lookPitch
      ) {
         if (sequence >= 0L
            && select >= 0
            && select <= 8
            && mode >= 0
            && mode <= 8
            && fuze >= 0
            && fuze <= 8
            && Float.isFinite(lookYaw)
            && !(Math.abs(lookYaw) > 360.0F)
            && Float.isFinite(lookPitch)
            && !(Math.abs(lookPitch) > 180.0F)) {
            this.entity = entity;
            this.sequence = sequence;
            this.gun = gun;
            this.store = store;
            this.select = select;
            this.mode = mode;
            this.fuze = fuze;
            this.lock = lock;
            this.flares = flares;
            this.lookYaw = lookYaw;
            this.lookPitch = lookPitch;
         } else {
            throw new IllegalArgumentException("Aircraft weapon input");
         }
      }
   }

   @EventBusSubscriber(
      modid = "ivf"
   )
   public static final class Late {
      private static final Map<ServerLevel, List<AircraftWeaponNetwork.Late.Entry>> RECENT = new IdentityHashMap<>();

      private Late() {
      }

      static void happened(ServerLevel level, AircraftWeaponNetwork.BlastFx fx) {
         HashSet<UUID> sent = new HashSet<>();

         for (ServerPlayer player : level.players()) {
            if (near(player, fx.point())) {
               sent.add(player.getUUID());
            }
         }

         List<AircraftWeaponNetwork.Late.Entry> list = RECENT.computeIfAbsent(level, k -> new ArrayList<>());
         list.add(new AircraftWeaponNetwork.Late.Entry(fx.untimed(), level.getGameTime(), fx.scale() >= 0.8 && fx.ground() ? 1300 : 360, sent));

         while (list.size() > 48) {
            list.remove(0);
         }
      }

      private static boolean near(ServerPlayer player, Vec3 p) {
         double x = player.getX() - p.x();
         double y = player.getY() - p.y();
         double z = player.getZ() - p.z();
         return x * x + y * y + z * z < 5760000.0;
      }

      public static int held(ServerLevel level) {
         List<AircraftWeaponNetwork.Late.Entry> list = RECENT.get(level);
         return list == null ? 0 : list.size();
      }

      @SubscribeEvent
      public static void tick(LevelTickEvent event) {
         if (event.phase == Phase.END && event.level instanceof ServerLevel level) {
            List<AircraftWeaponNetwork.Late.Entry> list = RECENT.get(level);
            if (list != null && level.getGameTime() % 5L == 0L) {
               long now = level.getGameTime();
               list.removeIf(
                  e -> {
                     long age = now - e.created();
                     if (age >= 0L && age < e.ticks()) {
                        for (ServerPlayer player : level.players()) {
                           if (!e.sent().contains(player.getUUID()) && near(player, e.fx().point())) {
                              e.sent().add(player.getUUID());
                              AircraftWeaponNetwork.CHANNEL
                                 .send(PacketDistributor.PLAYER.with(() -> player), new AircraftWeaponNetwork.BlastLate(e.fx(), (int)age));
                           }
                        }

                        return false;
                     } else {
                        return true;
                     }
                  }
               );
               if (list.isEmpty()) {
                  RECENT.remove(level);
               }
            }
         }
      }

      private static void forget(UUID player) {
         for (List<AircraftWeaponNetwork.Late.Entry> list : RECENT.values()) {
            for (AircraftWeaponNetwork.Late.Entry e : list) {
               e.sent().remove(player);
            }
         }
      }

      @SubscribeEvent
      public static void login(PlayerLoggedInEvent event) {
         forget(event.getEntity().getUUID());
      }

      @SubscribeEvent
      public static void dimension(PlayerChangedDimensionEvent event) {
         forget(event.getEntity().getUUID());
      }

      @SubscribeEvent
      public static void respawn(PlayerRespawnEvent event) {
         forget(event.getEntity().getUUID());
      }

      @SubscribeEvent
      public static void unloaded(Unload event) {
         RECENT.remove(event.getLevel());
      }

      private record Entry(AircraftWeaponNetwork.BlastFx fx, long created, int ticks, Set<UUID> sent) {
      }
   }

   public record Launch(long projectile, int warhead, int visual) {
      public Launch(long projectile, int warhead) {
         this(projectile, warhead, 0);
      }

      public Launch(long projectile, int warhead, int visual) {
         if (warhead >= 0 && warhead < WeaponFx.Warhead.values().length && visual >= 0 && visual <= 4) {
            this.projectile = projectile;
            this.warhead = warhead;
            this.visual = visual;
         } else {
            throw new IllegalArgumentException("Launch");
         }
      }
   }

   public record Status(int entity, String selected, int count, int mode, int fuze, int gunRounds, int flares, int lockKind, Vec3 lockPoint, int lockEntity) {
      public Status(int entity, String selected, int count, int mode, int fuze, int gunRounds, int flares, int lockKind, Vec3 lockPoint, int lockEntity) {
         if (selected != null
            && selected.length() <= 32
            && count >= 0
            && gunRounds >= 0
            && flares >= 0
            && lockKind >= 0
            && lockKind <= 3
            && lockKind == 0 == (lockPoint == null)) {
            this.entity = entity;
            this.selected = selected;
            this.count = count;
            this.mode = mode;
            this.fuze = fuze;
            this.gunRounds = gunRounds;
            this.flares = flares;
            this.lockKind = lockKind;
            this.lockPoint = lockPoint;
            this.lockEntity = lockEntity;
         } else {
            throw new IllegalArgumentException("Aircraft weapon status");
         }
      }
   }
}
