package ivf.forge.vehicle;

import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class InspectionNetwork {
   public static final int MAX_SEATS = 64;
   public static Consumer<InspectionNetwork.TrackedReplay> trackedReceiver = m -> {};
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "inspection"), () -> "3", "3"::equals, "3"::equals
   );
   public static Consumer<InspectionNetwork.Message> clientReceiver = m -> {};

   private InspectionNetwork() {
   }

   public static void register() {
      CHANNEL.registerMessage(0, InspectionNetwork.Action.class, (a, b) -> {
         b.writeVarInt(a.entity());
         b.writeUUID(a.uuid());
         b.writeByte(a.kind());
         b.writeByte(a.part());
      }, b -> new InspectionNetwork.Action(b.readVarInt(), b.readUUID(), b.readUnsignedByte(), b.readByte()), (a, c) -> {
         Context ctx = (Context)c.get();
         ctx.enqueueWork(() -> {
            if (ctx.getSender() != null) {
               InspectionService.intent(ctx.getSender(), a);
            }
         });
         ctx.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(
         1, InspectionNetwork.Message.class, (m, b) -> NetStats.counted("inspection", b, () -> encode(m, b)), InspectionNetwork::decode, (m, c) -> {
            Context ctx = (Context)c.get();
            ctx.enqueueWork(() -> clientReceiver.accept(m));
            ctx.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(
         2,
         InspectionNetwork.TrackedReplay.class,
         (m, b) -> NetStats.counted("inspection", b, () -> encodeTracked(m, b)),
         InspectionNetwork::decodeTracked,
         (m, c) -> {
            Context ctx = (Context)c.get();
            ctx.enqueueWork(() -> trackedReceiver.accept(m));
            ctx.setPacketHandled(true);
         },
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
   }

   public static void encodeTracked(InspectionNetwork.TrackedReplay m, FriendlyByteBuf b) {
      b.writeUtf(m.model(), 40);
      b.writeFloat(m.turretYaw());
      b.writeFloat(m.gunPitch());
      b.writeVarInt(m.damage());

      for (float v : m.integrity()) {
         b.writeFloat(v);
      }

      b.writeVarInt(m.seats());
      b.writeVarInt(m.affected());
      b.writeLong(m.shot());
      b.writeVarInt(m.path().size());

      for (InspectionNetwork.Impact p : m.path()) {
         b.writeDouble(p.point().x());
         b.writeDouble(p.point().y());
         b.writeDouble(p.point().z());
         b.writeByte(p.part());
         b.writeByte(p.outcome());
         b.writeByte(p.crew());
      }
   }

   public static InspectionNetwork.TrackedReplay decodeTracked(FriendlyByteBuf b) {
      String model = b.readUtf(40);
      float yaw = b.readFloat();
      float pitch = b.readFloat();
      int damage = b.readVarInt();
      ArrayList<Float> integrity = new ArrayList<>();

      for (int i = 0; i < TrackedBallistics.Module.values().length; i++) {
         integrity.add(b.readFloat());
      }

      int seats = b.readVarInt();
      int affected = b.readVarInt();
      long shot = b.readLong();
      int count = b.readVarInt();
      if (count >= 0 && count <= 32) {
         ArrayList<InspectionNetwork.Impact> path = new ArrayList<>();

         for (int i = 0; i < count; i++) {
            path.add(new InspectionNetwork.Impact(new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), b.readByte(), b.readByte(), b.readByte()));
         }

         return new InspectionNetwork.TrackedReplay(model, yaw, pitch, damage, integrity, seats, affected, shot, path);
      } else {
         throw new IllegalArgumentException("Tracked replay path size");
      }
   }

   public static void encode(InspectionNetwork.Message m, FriendlyByteBuf b) {
      b.writeByte(m.mode());
      b.writeVarInt(m.elapsed());
      b.writeVarInt(m.total());
      b.writeByte(m.part());
      b.writeLong(m.shot());
      b.writeBoolean(m.view() != null);
      if (m.view() != null) {
         VehicleNetwork.encodeState(m.view().state(), b);
         b.writeVarInt(m.view().damage().broken());
         b.writeVarInt(m.view().damage().punctured());

         for (double e : m.view().damage().energy()) {
            b.writeDouble(e);
         }

         b.writeNbt(m.view().ammunition());
         b.writeVarInt(m.view().affected());
         Map<Integer, CompoundTag> crew = m.view().crew();
         b.writeVarInt(crew.size());
         crew.forEach((seat, tag) -> {
            b.writeByte(seat);
            b.writeNbt(tag);
         });
      }

      b.writeVarInt(m.path().size());

      for (InspectionNetwork.Impact p : m.path()) {
         b.writeDouble(p.point().x());
         b.writeDouble(p.point().y());
         b.writeDouble(p.point().z());
         b.writeByte(p.part());
         b.writeByte(p.outcome());
         b.writeByte(p.crew());
      }
   }

   public static InspectionNetwork.Message decode(FriendlyByteBuf b) {
      int mode = b.readUnsignedByte();
      int elapsed = b.readVarInt();
      int total = b.readVarInt();
      int part = b.readByte();
      long shot = b.readLong();
      InspectionNetwork.View view = null;
      if (b.readBoolean()) {
         VehicleNetwork.State state = VehicleNetwork.decodeState(b);
         int broken = b.readVarInt();
         int flat = b.readVarInt();
         double[] e = new double[HumveeDamage.Part.values().length];

         for (int i = 0; i < e.length; i++) {
            e[i] = b.readDouble();
         }

         CompoundTag ammo = b.readNbt();
         if (ammo == null) {
            throw new IllegalArgumentException("Missing ammunition");
         }

         HumveeWeaponSystem system = HumveeWeaponSystem.forVariant(state.variant());
         WeaponPersistence.load(system, ammo);
         int affected = b.readVarInt();
         int crewCount = b.readVarInt();
         if (crewCount < 0 || crewCount > state.variant().seats().size()) {
            throw new IllegalArgumentException("Inspection crew count");
         }

         LinkedHashMap<Integer, CompoundTag> crew = new LinkedHashMap<>();

         for (int i = 0; i < crewCount; i++) {
            int seat = b.readUnsignedByte();
            CompoundTag tag = b.readNbt();
            if (tag == null || crew.put(seat, tag) != null) {
               throw new IllegalArgumentException("Duplicate crew seat");
            }
         }

         view = new InspectionNetwork.View(state, new HumveeDamage.Snapshot(broken, flat, e), WeaponPersistence.save(system), crew, affected);
      }

      int count = b.readVarInt();
      if (count >= 0 && count <= 32) {
         ArrayList<InspectionNetwork.Impact> path = new ArrayList<>();

         for (int ix = 0; ix < count; ix++) {
            path.add(new InspectionNetwork.Impact(new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), b.readByte(), b.readByte(), b.readByte()));
         }

         return new InspectionNetwork.Message(mode, view, elapsed, total, part, shot, path);
      } else {
         throw new IllegalArgumentException("Inspection path size");
      }
   }

   public record Action(int entity, UUID uuid, int kind, int part) {
      public Action(int entity, UUID uuid, int kind, int part) {
         Objects.requireNonNull(uuid);
         if (kind >= 0 && kind <= 3 && part >= -1 && part < HumveeDamage.Part.values().length) {
            this.entity = entity;
            this.uuid = uuid;
            this.kind = kind;
            this.part = part;
         } else {
            throw new IllegalArgumentException("Inspection intent");
         }
      }
   }

   public record Impact(Vec3 point, int part, int outcome, int crew) {
      public Impact(Vec3 point, int part, int outcome) {
         this(point, part, outcome, -1);
      }

      public Impact(Vec3 point, int part, int outcome, int crew) {
         Objects.requireNonNull(point);
         if (part >= -1 && part < HumveeDamage.Part.values().length && outcome >= -1 && outcome <= 2 && !(point.length() > 100.0) && crew >= -1 && crew < 64) {
            this.point = point;
            this.part = part;
            this.outcome = outcome;
            this.crew = crew;
         } else {
            throw new IllegalArgumentException("Inspection impact");
         }
      }
   }

   public record Message(int mode, InspectionNetwork.View view, int elapsed, int total, int part, long shot, List<InspectionNetwork.Impact> path) {
      public Message(int mode, InspectionNetwork.View view, int elapsed, int total, int part, long shot, List<InspectionNetwork.Impact> path) {
         path = List.copyOf(path);
         if (mode >= 0
            && mode <= 5
            && elapsed >= 0
            && elapsed <= 200
            && total >= 0
            && total <= 200
            && part >= -1
            && part < HumveeDamage.Part.values().length
            && path.size() <= 32
            && (mode < 1 || mode > 4 || view != null)) {
            this.mode = mode;
            this.view = view;
            this.elapsed = elapsed;
            this.total = total;
            this.part = part;
            this.shot = shot;
            this.path = path;
         } else {
            throw new IllegalArgumentException("Inspection message");
         }
      }
   }

   public record TrackedReplay(
      String model, float turretYaw, float gunPitch, int damage, List<Float> integrity, int seats, int affected, long shot, List<InspectionNetwork.Impact> path
   ) {
      public TrackedReplay(
         String model,
         float turretYaw,
         float gunPitch,
         int damage,
         List<Float> integrity,
         int seats,
         int affected,
         long shot,
         List<InspectionNetwork.Impact> path
      ) {
         Objects.requireNonNull(model);
         integrity = List.copyOf(integrity);
         path = List.copyOf(path);
         if (model.length() <= 40
            && integrity.size() == TrackedBallistics.Module.values().length
            && !integrity.stream().anyMatch(v -> v == null || !Float.isFinite(v) || v < 0.0F || v > 1.0F)
            && (damage & -64) == 0
            && (affected & -64) == 0
            && Float.isFinite(turretYaw)
            && Float.isFinite(gunPitch)
            && path.size() <= 32
            && !path.stream().anyMatch(i -> i.part() >= TrackedBallistics.Module.values().length)) {
            this.model = model;
            this.turretYaw = turretYaw;
            this.gunPitch = gunPitch;
            this.damage = damage;
            this.integrity = integrity;
            this.seats = seats;
            this.affected = affected;
            this.shot = shot;
            this.path = path;
         } else {
            throw new IllegalArgumentException("Tracked hit replay");
         }
      }
   }

   public record View(VehicleNetwork.State state, HumveeDamage.Snapshot damage, CompoundTag ammunition, Map<Integer, CompoundTag> crew, int affected) {
      public View(VehicleNetwork.State state, HumveeDamage.Snapshot damage, CompoundTag ammunition) {
         this(state, damage, ammunition, Map.of(), 0);
      }

      public View(VehicleNetwork.State state, HumveeDamage.Snapshot damage, CompoundTag ammunition, Map<Integer, CompoundTag> crew, int affected) {
         Objects.requireNonNull(state);
         Objects.requireNonNull(damage);
         ammunition = ammunition.copy();
         if (crew.size() <= state.variant().seats().size() && (affected & ~HumveeDamage.VALID_MASK) == 0) {
            LinkedHashMap<Integer, CompoundTag> copy = new LinkedHashMap<>();
            crew.forEach(
               (seat, tag) -> {
                  if (seat >= 0
                     && seat < state.variant().seats().size()
                     && tag.hasUUID("UUID")
                     && tag.getList("Equipment", 10).size() <= 6
                     && Float.isFinite(tag.getFloat("BodyYaw"))
                     && Float.isFinite(tag.getFloat("HeadYaw"))
                     && Float.isFinite(tag.getFloat("Pitch"))) {
                     copy.put(seat, tag.copy());
                  } else {
                     throw new IllegalArgumentException("Inspection appearance");
                  }
               }
            );
            crew = Collections.unmodifiableMap(copy);
            this.state = state;
            this.damage = damage;
            this.ammunition = ammunition;
            this.crew = crew;
            this.affected = affected;
         } else {
            throw new IllegalArgumentException("Inspection crew/damage");
         }
      }

      public CompoundTag ammunition() {
         return this.ammunition.copy();
      }

      public Map<Integer, CompoundTag> crew() {
         LinkedHashMap<Integer, CompoundTag> copy = new LinkedHashMap<>();
         this.crew.forEach((seat, tag) -> copy.put(seat, tag.copy()));
         return Collections.unmodifiableMap(copy);
      }
   }
}
