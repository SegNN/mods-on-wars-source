package ivf.forge.vehicle;

import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeSnapshotLayout;
import ivf.humvee.HumveeVariant;
import ivf.humvee.ImpactWatch;
import ivf.humvee.RiderCrash;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class VehicleNetwork {
   public static final int MAX_AUX_BODIES = 255;
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "vehicles"), () -> "25", "25"::equals, "25"::equals
   );
   public static Consumer<VehicleNetwork.State> clientReceiver = packet -> {};
   public static Consumer<VehicleNetwork.Kick> kickReceiver = packet -> {};
   public static Consumer<VehicleNetwork.Authority> authorityReceiver = packet -> {};
   public static Consumer<VehicleNetwork.Settings> settingsReceiver = packet -> {};
   public static Consumer<VehicleNetwork.Impact> impactReceiver = packet -> {};

   private static boolean finite(Vec3 v) {
      return Double.isFinite(v.x()) && Double.isFinite(v.y()) && Double.isFinite(v.z());
   }

   private VehicleNetwork() {
   }

   public static void register() {
      CHANNEL.registerMessage(0, VehicleNetwork.Controls.class, VehicleNetwork::encodeControls, VehicleNetwork::decodeControls, (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null && player.level().getEntity(p.entity()) instanceof HumveeEntity e) {
               e.control(player, p);
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(
         1, VehicleNetwork.State.class, (p, b) -> NetStats.counted("vehicle.state", b, () -> encodeState(p, b)), VehicleNetwork::decodeState, (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> clientReceiver.accept(p));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(2, VehicleNetwork.Settings.class, (p, b) -> {
         b.writeVarInt(p.mode());
         b.writeVarInt(p.tracks());
         b.writeBoolean(p.canEdit());
         b.writeBoolean(p.open());
      }, b -> new VehicleNetwork.Settings(b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readBoolean()), (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> settingsReceiver.accept(p));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(
         3, VehicleNetwork.SetMode.class, (p, b) -> b.writeVarInt(p.mode()), b -> new VehicleNetwork.SetMode(b.readVarInt()), (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> {
               ServerPlayer player = c.getSender();
               if (player != null) {
                  VehicleSettingsService.change(player, VehicleMode.ofIndex(p.mode()));
               }
            });
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         4, VehicleNetwork.SetTracks.class, (p, b) -> b.writeVarInt(p.tracks()), b -> new VehicleNetwork.SetTracks(b.readVarInt()), (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> {
               ServerPlayer player = c.getSender();
               if (player != null) {
                  VehicleSettingsService.changeTracks(player, TrackMode.ofIndex(p.tracks()));
               }
            });
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(5, VehicleNetwork.Doors.class, (p, b) -> b.writeVarInt(p.entity()), b -> new VehicleNetwork.Doors(b.readVarInt()), (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null && player.level().getEntity(p.entity()) instanceof HumveeEntity e) {
               e.toggleDoors(player);
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(
         6, VehicleNetwork.Drive.class, (p, b) -> NetStats.counted("vehicle.drive", b, () -> encodeDrive(p, b)), VehicleNetwork::decodeDrive, (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> {
               ServerPlayer player = c.getSender();
               if (player != null && player.level().getEntity(p.entity()) instanceof HumveeEntity e) {
                  e.drive(player, p);
               }
            });
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(
         9,
         VehicleNetwork.AuxDrive.class,
         (p, b) -> NetStats.counted("vehicle.auxdrive", b, () -> encodeAuxDrive(p, b)),
         VehicleNetwork::decodeAuxDrive,
         (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> {
               ServerPlayer player = c.getSender();
               if (player != null) {
                  VehicleWorld world = VehicleWorld.find(player.level());
                  if (world != null) {
                     world.acceptDrive(player, p);
                  }
               }
            });
            c.setPacketHandled(true);
         },
         Optional.of(NetworkDirection.PLAY_TO_SERVER)
      );
      CHANNEL.registerMessage(7, VehicleNetwork.Kick.class, VehicleNetwork::encodeKick, VehicleNetwork::decodeKick, (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> kickReceiver.accept(p));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(8, VehicleNetwork.Authority.class, (p, b) -> {
         b.writeVarInt(p.entity());
         b.writeBoolean(p.granted());
         b.writeBoolean(p.climbAssist());
      }, b -> new VehicleNetwork.Authority(b.readVarInt(), b.readBoolean(), b.readBoolean()), (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> authorityReceiver.accept(p));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(
         10,
         VehicleNetwork.Impact.class,
         (p, b) -> NetStats.counted("vehicle.impact", b, () -> encodeImpact(p, b)),
         VehicleNetwork::decodeImpact,
         (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> impactReceiver.accept(p));
            c.setPacketHandled(true);
         },
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(11, VehicleNetwork.ImpactReport.class, VehicleNetwork::encodeReport, VehicleNetwork::decodeReport, (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null) {
               VehicleImpacts.report(player, p);
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(12, VehicleNetwork.Lean.class, (p, b) -> {
         b.writeVarInt(p.entity());
         b.writeFloat(p.dx());
         b.writeFloat(p.dz());
      }, b -> new VehicleNetwork.Lean(b.readVarInt(), b.readFloat(), b.readFloat()), (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null && player.level().getEntity(p.entity()) instanceof HumveeEntity e) {
               e.pushedBy(player, p.dx(), p.dz());
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(13, VehicleNetwork.Shove.class, (p, b) -> {
         b.writeVarInt(p.entity());
         b.writeFloat(p.dx());
         b.writeFloat(p.dz());
      }, b -> new VehicleNetwork.Shove(b.readVarInt(), b.readFloat(), b.readFloat()), (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null && player.level().getEntity(p.entity()) instanceof HumveeEntity e) {
               e.shovedBy(player, p.dx(), p.dz());
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(14, VehicleNetwork.Ice.class, (p, b) -> {
         b.writeVarInt(p.entity());
         b.writeLongArray(p.at());
      }, b -> new VehicleNetwork.Ice(b.readVarInt(), b.readLongArray(null, 128)), (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null) {
               WinterGround.accept(player, p);
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
   }

   public static void encodeImpact(VehicleNetwork.Impact p, FriendlyByteBuf b) {
      b.writeByte(p.code());
      b.writeByte(p.strength());
      b.writeInt(p.x());
      b.writeInt(p.y());
      b.writeInt(p.z());
      b.writeByte(p.heading());
   }

   public static VehicleNetwork.Impact decodeImpact(FriendlyByteBuf b) {
      return new VehicleNetwork.Impact(b.readUnsignedByte(), b.readUnsignedByte(), b.readInt(), b.readInt(), b.readInt(), b.readUnsignedByte());
   }

   public static void encodeReport(VehicleNetwork.ImpactReport p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeByte(p.code());
      b.writeByte(p.strength());
      b.writeFloat(p.dx());
      b.writeFloat(p.dy());
      b.writeFloat(p.dz());
      b.writeByte(p.heading());
   }

   public static VehicleNetwork.ImpactReport decodeReport(FriendlyByteBuf b) {
      return new VehicleNetwork.ImpactReport(
         b.readVarInt(), b.readUnsignedByte(), b.readUnsignedByte(), b.readFloat(), b.readFloat(), b.readFloat(), b.readUnsignedByte()
      );
   }

   private static void encodeControls(VehicleNetwork.Controls p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeVarLong(p.sequence());
      b.writeFloat(p.throttle());
      b.writeFloat(p.brake());
      b.writeFloat(p.steering());
      b.writeBoolean(p.parking());
      b.writeBoolean(p.engineToggle());
      b.writeBoolean(p.reverseToggle());
      b.writeBoolean(p.rangeToggle());
      b.writeBoolean(p.stunt());
      b.writeByte(p.gearbox());
   }

   private static VehicleNetwork.Controls decodeControls(FriendlyByteBuf b) {
      return new VehicleNetwork.Controls(
         b.readVarInt(),
         b.readVarLong(),
         b.readFloat(),
         b.readFloat(),
         b.readFloat(),
         b.readBoolean(),
         b.readBoolean(),
         b.readBoolean(),
         b.readBoolean(),
         b.readBoolean(),
         b.isReadable() ? b.readUnsignedByte() : 0
      );
   }

   private static void vector(FriendlyByteBuf b, Vec3 v) {
      b.writeDouble(v.x());
      b.writeDouble(v.y());
      b.writeDouble(v.z());
   }

   private static Vec3 vector(FriendlyByteBuf b) {
      return new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
   }

   private static void smallVector(FriendlyByteBuf b, Vec3 v) {
      b.writeFloat((float)v.x());
      b.writeFloat((float)v.y());
      b.writeFloat((float)v.z());
   }

   private static Vec3 smallVector(FriendlyByteBuf b) {
      return new Vec3(b.readFloat(), b.readFloat(), b.readFloat());
   }

   private static void rotation(FriendlyByteBuf b, Quat q) {
      b.writeFloat((float)q.x());
      b.writeFloat((float)q.y());
      b.writeFloat((float)q.z());
      b.writeFloat((float)q.w());
   }

   private static Quat rotation(FriendlyByteBuf b) {
      return new Quat(b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat());
   }

   public static void encodeDrive(VehicleNetwork.Drive p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeUUID(p.uuid());
      b.writeVarInt(p.variant().ordinal());
      b.writeVarLong(p.sequence());
      List<String> ids = HumveeSnapshotLayout.ids(p.uuid(), p.variant());
      BodyState root = p.bodies().get(ids.get(0));
      if (root == null) {
         throw new IllegalArgumentException("Vehicle drive root");
      } else {
         vector(b, root.position());
         rotation(b, root.rotation());
         smallVector(b, root.pointVelocity(root.position()));
         smallVector(b, root.angularVelocity());
         int count = 0;

         for (int i = 1; i < ids.size(); i++) {
            if (p.bodies().containsKey(ids.get(i))) {
               count++;
            }
         }

         if (count + 1 != p.bodies().size()) {
            throw new IllegalArgumentException("Vehicle drive inventory");
         } else {
            b.writeByte(count);

            for (int ix = 1; ix < ids.size(); ix++) {
               BodyState s = p.bodies().get(ids.get(ix));
               if (s != null) {
                  b.writeByte(ix);
                  smallVector(b, s.position().subtract(root.position()));
                  rotation(b, s.rotation());
                  smallVector(b, s.pointVelocity(s.position()));
                  smallVector(b, s.angularVelocity());
               }
            }

            b.writeByte(p.crash() + 1);
            if (p.crash() >= 0) {
               b.writeFloat(p.crashSpeed());
               b.writeFloat(p.crashDeltaV());
               smallVector(b, p.crashVelocity());
            }
         }
      }
   }

   public static VehicleNetwork.Drive decodeDrive(FriendlyByteBuf b) {
      int entity = b.readVarInt();
      UUID uuid = b.readUUID();
      int variantIndex = b.readVarInt();
      long sequence = b.readVarLong();
      if (variantIndex >= 0 && variantIndex < HumveeVariant.values().length) {
         HumveeVariant variant = HumveeVariant.values()[variantIndex];
         List<String> ids = HumveeSnapshotLayout.ids(uuid, variant);
         LinkedHashMap<String, BodyState> bodies = new LinkedHashMap<>();
         Vec3 rootP = vector(b);
         Quat rootQ = rotation(b);
         Vec3 rootV = smallVector(b);
         Vec3 rootOmega = smallVector(b);
         bodies.put(ids.get(0), new BodyState(rootP, rootQ, rootP, rootV, rootOmega, true));
         int count = b.readUnsignedByte();
         if (count >= ids.size()) {
            throw new IllegalArgumentException("Vehicle drive budget");
         } else {
            for (int k = 0; k < count; k++) {
               int index = b.readUnsignedByte();
               if (index < 1 || index >= ids.size() || bodies.containsKey(ids.get(index))) {
                  throw new IllegalArgumentException("Vehicle drive index");
               }

               Vec3 p = rootP.add(smallVector(b));
               Quat q = rotation(b);
               Vec3 v = smallVector(b);
               Vec3 omega = smallVector(b);
               bodies.put(ids.get(index), new BodyState(p, q, p, v, omega, true));
            }

            int crash = b.readUnsignedByte() - 1;
            float speed = 0.0F;
            float deltaV = 0.0F;
            Vec3 before = Vec3.ZERO;
            if (crash >= 0) {
               speed = b.readFloat();
               deltaV = b.readFloat();
               before = smallVector(b);
            }

            return new VehicleNetwork.Drive(entity, uuid, variant, sequence, bodies, crash, speed, deltaV, before);
         }
      } else {
         throw new IllegalArgumentException("Vehicle drive variant");
      }
   }

   private static void encodeAuxDrive(VehicleNetwork.AuxDrive p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeUUID(p.uuid());
      b.writeVarLong(p.sequence());
      b.writeVarInt(p.flags());
      BodyState root = p.bodies().get(0);
      vector(b, root.position());
      rotation(b, root.rotation());
      smallVector(b, root.pointVelocity(root.position()));
      smallVector(b, root.angularVelocity());
      b.writeByte(p.bodies().size() - 1);

      for (Entry<Integer, BodyState> item : p.bodies().entrySet()) {
         if (item.getKey() != 0) {
            BodyState s = item.getValue();
            b.writeByte(item.getKey());
            smallVector(b, s.position().subtract(root.position()));
            rotation(b, s.rotation());
            smallVector(b, s.pointVelocity(s.position()));
            smallVector(b, s.angularVelocity());
         }
      }
   }

   private static VehicleNetwork.AuxDrive decodeAuxDrive(FriendlyByteBuf b) {
      int entity = b.readVarInt();
      UUID uuid = b.readUUID();
      long sequence = b.readVarLong();
      int flags = b.readVarInt();
      LinkedHashMap<Integer, BodyState> bodies = new LinkedHashMap<>();
      Vec3 rootP = vector(b);
      Quat rootQ = rotation(b);
      Vec3 rootV = smallVector(b);
      Vec3 rootOmega = smallVector(b);
      bodies.put(0, new BodyState(rootP, rootQ, rootP, rootV, rootOmega, true));
      int count = b.readUnsignedByte();

      for (int k = 0; k < count; k++) {
         int index = b.readUnsignedByte();
         if (index < 1 || bodies.containsKey(index)) {
            throw new IllegalArgumentException("Vehicle aux drive index");
         }

         Vec3 p = rootP.add(smallVector(b));
         Quat q = rotation(b);
         Vec3 v = smallVector(b);
         Vec3 omega = smallVector(b);
         bodies.put(index, new BodyState(p, q, p, v, omega, true));
      }

      return new VehicleNetwork.AuxDrive(entity, uuid, sequence, bodies, flags);
   }

   private static void encodeKick(VehicleNetwork.Kick p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeByte(p.pushes().size());

      for (VehicleNetwork.Push push : p.pushes()) {
         b.writeByte(push.index());
         smallVector(b, push.impulse());
         b.writeBoolean(push.localPoint() != null);
         if (push.localPoint() != null) {
            smallVector(b, push.localPoint());
         }
      }
   }

   private static VehicleNetwork.Kick decodeKick(FriendlyByteBuf b) {
      int entity = b.readVarInt();
      int count = b.readUnsignedByte();
      ArrayList<VehicleNetwork.Push> pushes = new ArrayList<>(count);

      for (int i = 0; i < count; i++) {
         int index = b.readUnsignedByte();
         Vec3 impulse = smallVector(b);
         pushes.add(new VehicleNetwork.Push(index, impulse, b.readBoolean() ? smallVector(b) : null));
      }

      return new VehicleNetwork.Kick(entity, pushes);
   }

   public static void encodeState(VehicleNetwork.State p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeUUID(p.uuid());
      b.writeVarLong(p.step());
      b.writeVarInt(p.variant().ordinal());
      b.writeVarInt(p.livery().ordinal());
      List<String> ids = indexedIds(p.uuid(), p.variant());
      int required = HumveeSnapshotLayout.ids(p.uuid(), p.variant()).size();
      boolean indexed = p.bodies().keySet().containsAll(ids.subList(0, required)) && ids.containsAll(p.bodies().keySet());
      b.writeBoolean(indexed);
      if (indexed) {
         BodyState root = p.bodies().get(ids.get(0));
         vector(b, root.position());
         rotation(b, root.rotation());
         smallVector(b, root.linearVelocity());
         smallVector(b, root.angularVelocity());
         Quat inverse = root.rotation().conjugate();
         b.writeVarInt(p.bodies().size() - 1);

         for (int i = 1; i < ids.size(); i++) {
            BodyState s = p.bodies().get(ids.get(i));
            if (s != null) {
               b.writeByte(i);
               smallVector(b, inverse.rotate(s.position().subtract(root.position())));
               rotation(b, inverse.multiply(s.rotation()));
               smallVector(b, inverse.rotate(s.linearVelocity().subtract(root.linearVelocity())));
               smallVector(b, inverse.rotate(s.angularVelocity().subtract(root.angularVelocity())));
            }
         }
      } else {
         b.writeVarInt(p.bodies().size());
         p.bodies().forEach((id, sx) -> {
            b.writeUtf(id, 160);
            vector(b, sx.position());
            b.writeDouble(sx.rotation().x());
            b.writeDouble(sx.rotation().y());
            b.writeDouble(sx.rotation().z());
            b.writeDouble(sx.rotation().w());
            vector(b, sx.centerOfMass());
            vector(b, sx.linearVelocity());
            vector(b, sx.angularVelocity());
         });
      }

      b.writeVarInt(p.seats().size());
      p.seats().forEach((id, seat) -> {
         b.writeUUID(id);
         b.writeVarInt(seat);
      });
      b.writeBoolean(p.running());
      b.writeFloat(p.rpm());
      b.writeVarInt(p.gear());
      b.writeBoolean(p.reverse());
      b.writeBoolean(p.parking());
      b.writeFloat(p.speed());
      b.writeVarInt(p.doors());
      b.writeBoolean(p.lowRange());
      b.writeFloat(p.throttle());
      b.writeFloat(p.brake());
      b.writeVarInt(p.broken());
      b.writeVarInt(p.punctured());
      encodePoses(p, b);
   }

   public static VehicleNetwork.State decodeState(FriendlyByteBuf b) {
      int entity = b.readVarInt();
      UUID uuid = b.readUUID();
      long step = b.readVarLong();
      if (step < 0L) {
         throw new IllegalArgumentException("Vehicle snapshot budget");
      } else {
         int variantIndex = b.readVarInt();
         int liveryIndex = b.readVarInt();
         if (variantIndex >= 0 && variantIndex < HumveeVariant.values().length && liveryIndex >= 0 && liveryIndex < HumveeLivery.values().length) {
            HumveeVariant variant = HumveeVariant.values()[variantIndex];
            HumveeLivery livery = HumveeLivery.values()[liveryIndex];
            Map<String, BodyState> poses = new LinkedHashMap<>();
            if (b.readBoolean()) {
               List<String> ids = indexedIds(uuid, variant);
               ArrayList<HumveeSnapshotLayout.Part> parts = new ArrayList<>(HumveeSnapshotLayout.parts(variant));
               int required = parts.size();
               parts.addAll(HumveeSnapshotLayout.loose(variant));
               Vec3 rootP = vector(b);
               Quat rootQ = rotation(b);
               Vec3 rootV = smallVector(b);
               Vec3 rootOmega = smallVector(b);
               poses.put(ids.get(0), new BodyState(rootP, rootQ, rootP.add(rootQ.rotate(parts.get(0).center())), rootV, rootOmega, true));
               int count = b.readVarInt();
               if (count < required - 1 || count > ids.size() - 1) {
                  throw new IllegalArgumentException("Vehicle body count");
               }

               for (int i = 0; i < count; i++) {
                  int index = b.readUnsignedByte();
                  if (index < 1 || index >= ids.size() || poses.containsKey(ids.get(index))) {
                     throw new IllegalArgumentException("Vehicle body index");
                  }

                  Vec3 p = rootP.add(rootQ.rotate(smallVector(b)));
                  Quat q = rootQ.multiply(rotation(b));
                  Vec3 v = rootV.add(rootQ.rotate(smallVector(b)));
                  Vec3 omega = rootOmega.add(rootQ.rotate(smallVector(b)));
                  poses.put(ids.get(index), new BodyState(p, q, p.add(q.rotate(parts.get(index).center())), v, omega, true));
               }

               if (!poses.keySet().containsAll(ids.subList(0, required))) {
                  throw new IllegalArgumentException("Vehicle body index");
               }
            } else {
               int countx = b.readVarInt();
               if (countx < 1 || countx > 32) {
                  throw new IllegalArgumentException("Vehicle snapshot budget");
               }

               for (int i = 0; i < countx; i++) {
                  String id = b.readUtf(160);
                  Vec3 p = vector(b);
                  Quat q = new Quat(b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble());
                  Vec3 center = vector(b);
                  Vec3 v = vector(b);
                  Vec3 omega = vector(b);
                  if (poses.put(id, new BodyState(p, q, center, v, omega, true)) != null) {
                     throw new IllegalArgumentException("Duplicate vehicle body");
                  }
               }
            }

            int n = b.readVarInt();
            if (n >= 0 && n <= variant.seats().size()) {
               LinkedHashMap<UUID, Integer> seats = new LinkedHashMap<>();

               for (int ix = 0; ix < n; ix++) {
                  UUID id = b.readUUID();
                  int seat = b.readVarInt();
                  if (seat < 0 || seat >= variant.seats().size() || seats.containsValue(seat) || seats.put(id, seat) != null) {
                     throw new IllegalArgumentException("Seat map");
                  }
               }

               boolean running = b.readBoolean();
               float rpm = b.readFloat();
               int gear = b.readVarInt();
               boolean reverse = b.readBoolean();
               boolean parking = b.readBoolean();
               float speed = b.readFloat();
               int doors = b.readVarInt();
               boolean lowRange = b.readBoolean();
               float throttle = b.readFloat();
               float brake = b.readFloat();
               int broken = b.readVarInt();
               int punctured = b.readVarInt();
               return new VehicleNetwork.State(
                  entity,
                  uuid,
                  step,
                  poses,
                  seats,
                  running,
                  rpm,
                  gear,
                  reverse,
                  parking,
                  speed,
                  doors,
                  lowRange,
                  variant,
                  livery,
                  throttle,
                  brake,
                  broken,
                  punctured,
                  decodePoses(uuid, variant, step, poses, b)
               );
            } else {
               throw new IllegalArgumentException("Seat snapshot budget");
            }
         } else {
            throw new IllegalArgumentException("Vehicle appearance");
         }
      }
   }

   private static List<String> indexedIds(UUID uuid, HumveeVariant variant) {
      List<String> loose = HumveeSnapshotLayout.looseIds(uuid, variant);
      List<String> ids = HumveeSnapshotLayout.ids(uuid, variant);
      if (loose.isEmpty()) {
         return ids;
      } else {
         ArrayList<String> all = new ArrayList<>(ids.size() + loose.size());
         all.addAll(ids);
         all.addAll(loose);
         return all;
      }
   }

   private static Vec3 localCenter(BodyState state) {
      return state.rotation().conjugate().rotate(state.centerOfMass().subtract(state.position()));
   }

   private static List<String> poseIds(UUID uuid, HumveeVariant variant, Map<String, BodyState> bodies) {
      String root = HumveeSnapshotLayout.ids(uuid, variant).get(0);
      if (!bodies.containsKey(root)) {
         throw new IllegalArgumentException("Pose history root");
      } else {
         ArrayList<String> ids = new ArrayList<>(bodies.keySet());
         ids.remove(root);
         Collections.sort(ids);
         ids.add(0, root);
         return ids;
      }
   }

   private static BodyState carried(BodyState end, BodyState endRoot, BodyState root) {
      Quat delta = root.rotation().multiply(endRoot.rotation().conjugate());
      Vec3 position = root.position().add(delta.rotate(end.position().subtract(endRoot.position())));
      Quat q = delta.multiply(end.rotation());
      Vec3 com = position.add(q.rotate(localCenter(end)));
      return new BodyState(position, q, com, root.pointVelocity(com), root.angularVelocity(), root.active());
   }

   private static boolean samePose(BodyState a, BodyState b) {
      double dot = Math.abs(
         a.rotation().x() * b.rotation().x() + a.rotation().y() * b.rotation().y() + a.rotation().z() * b.rotation().z() + a.rotation().w() * b.rotation().w()
      );
      return a.position().subtract(b.position()).length() < 1.0E-7 && dot > 0.99999999999999 && a.active() == b.active();
   }

   private static void pose(FriendlyByteBuf b, BodyState state, BodyState reference, boolean velocities) {
      smallVector(b, state.position().subtract(reference.position()));
      rotation(b, state.rotation());
      if (velocities) {
         smallVector(b, state.linearVelocity());
         smallVector(b, state.angularVelocity());
      }

      b.writeBoolean(state.active());
   }

   private static BodyState pose(FriendlyByteBuf b, BodyState reference, boolean velocities) {
      Vec3 position = reference.position().add(smallVector(b));
      Quat q = rotation(b);
      Vec3 linear = velocities ? smallVector(b) : reference.linearVelocity();
      Vec3 angular = velocities ? smallVector(b) : reference.angularVelocity();
      return new BodyState(position, q, position.add(q.rotate(localCenter(reference))), linear, angular, b.readBoolean());
   }

   private static BodyState ownVelocity(BodyState pose, BodyState end, BodyState endRoot, BodyState root) {
      Quat delta = root.rotation().multiply(endRoot.rotation().conjugate());
      return new BodyState(pose.position(), pose.rotation(), pose.centerOfMass(), delta.rotate(end.linearVelocity()), pose.angularVelocity(), pose.active());
   }

   private static void encodePoses(VehicleNetwork.State state, FriendlyByteBuf b) {
      b.writeByte(state.poses().size());
      if (!state.poses().isEmpty()) {
         List<String> ids = poseIds(state.uuid(), state.variant(), state.bodies());
         BodyState endRoot = state.bodies().get(ids.get(0));

         for (VehicleNetwork.Pose frame : state.poses()) {
            b.writeByte((int)(state.step() - frame.step()));
            BodyState root = frame.bodies().get(ids.get(0));
            pose(b, root, endRoot, true);
            int mask = 0;
            BodyState[] reference = new BodyState[ids.size()];

            for (int i = 1; i < ids.size(); i++) {
               reference[i] = carried(state.bodies().get(ids.get(i)), endRoot, root);
               if (!samePose(frame.bodies().get(ids.get(i)), reference[i])) {
                  mask |= 1 << i;
               }
            }

            b.writeVarInt(mask);

            for (int ix = 1; ix < ids.size(); ix++) {
               if ((mask & 1 << ix) != 0) {
                  pose(b, frame.bodies().get(ids.get(ix)), reference[ix], false);
               }
            }
         }
      }
   }

   private static List<VehicleNetwork.Pose> decodePoses(UUID uuid, HumveeVariant variant, long step, Map<String, BodyState> end, FriendlyByteBuf b) {
      int count = b.readUnsignedByte();
      if (count > 6) {
         throw new IllegalArgumentException("Pose history budget");
      } else if (count == 0) {
         return List.of();
      } else {
         List<String> ids = poseIds(uuid, variant, end);
         BodyState endRoot = end.get(ids.get(0));
         ArrayList<VehicleNetwork.Pose> result = new ArrayList<>(count);
         int prior = 7;

         for (int frame = 0; frame < count; frame++) {
            int back = b.readUnsignedByte();
            if (back < 1 || back > 6 || back >= prior || back > step) {
               throw new IllegalArgumentException("Pose history order");
            }

            prior = back;
            BodyState root = pose(b, endRoot, true);
            int mask = b.readVarInt();
            long allowed = (1L << ids.size()) - 1L & -2L;
            if ((Integer.toUnsignedLong(mask) & ~allowed) != 0L) {
               throw new IllegalArgumentException("Pose body mask");
            }

            LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>();
            poses.put(ids.get(0), root);

            for (int i = 1; i < ids.size(); i++) {
               BodyState reference = carried(end.get(ids.get(i)), endRoot, root);
               poses.put(ids.get(i), (mask & 1 << i) == 0 ? reference : ownVelocity(pose(b, reference, false), end.get(ids.get(i)), endRoot, root));
            }

            result.add(new VehicleNetwork.Pose(step - back, poses));
         }

         return result;
      }
   }

   public record Authority(int entity, boolean granted, boolean climbAssist) {
   }

   public record AuxDrive(int entity, UUID uuid, long sequence, Map<Integer, BodyState> bodies, int flags) {
      public AuxDrive(int entity, UUID uuid, long sequence, Map<Integer, BodyState> bodies, int flags) {
         Objects.requireNonNull(uuid);
         bodies = Map.copyOf(bodies);
         if (sequence >= 0L && flags >= 0 && !bodies.isEmpty() && bodies.size() <= 255 && bodies.containsKey(0)) {
            for (Entry<Integer, BodyState> b : bodies.entrySet()) {
               if (b.getKey() < 0
                  || b.getKey() >= 255
                  || !VehicleNetwork.finite(b.getValue().position())
                  || !VehicleNetwork.finite(b.getValue().linearVelocity())
                  || !VehicleNetwork.finite(b.getValue().angularVelocity())) {
                  throw new IllegalArgumentException("Vehicle aux drive pose");
               }
            }

            this.entity = entity;
            this.uuid = uuid;
            this.sequence = sequence;
            this.bodies = bodies;
            this.flags = flags;
         } else {
            throw new IllegalArgumentException("Vehicle aux drive");
         }
      }
   }

   public record Controls(
      int entity,
      long sequence,
      float throttle,
      float brake,
      float steering,
      boolean parking,
      boolean engineToggle,
      boolean reverseToggle,
      boolean rangeToggle,
      boolean stunt,
      int gearbox
   ) {
      public static final int OWN = 1;
      public static final int REVERSE = 2;
      public static final int LOW = 4;

      public Controls(
         int entity,
         long sequence,
         float throttle,
         float brake,
         float steering,
         boolean parking,
         boolean engineToggle,
         boolean reverseToggle,
         boolean rangeToggle,
         boolean stunt
      ) {
         this(entity, sequence, throttle, brake, steering, parking, engineToggle, reverseToggle, rangeToggle, stunt, 0);
      }

      public Controls(
         int entity,
         long sequence,
         float throttle,
         float brake,
         float steering,
         boolean parking,
         boolean engineToggle,
         boolean reverseToggle,
         boolean rangeToggle
      ) {
         this(entity, sequence, throttle, brake, steering, parking, engineToggle, reverseToggle, rangeToggle, false);
      }

      public Controls(int entity, long sequence, float throttle, float brake, float steering, boolean parking, boolean engineToggle, boolean reverseToggle) {
         this(entity, sequence, throttle, brake, steering, parking, engineToggle, reverseToggle, false, false);
      }

      public Controls(
         int entity,
         long sequence,
         float throttle,
         float brake,
         float steering,
         boolean parking,
         boolean engineToggle,
         boolean reverseToggle,
         boolean rangeToggle,
         boolean stunt,
         int gearbox
      ) {
         if (sequence >= 0L
            && Float.isFinite(throttle)
            && !(throttle < 0.0F)
            && !(throttle > 1.0F)
            && Float.isFinite(brake)
            && !(brake < 0.0F)
            && !(brake > 1.0F)
            && Float.isFinite(steering)
            && !(Math.abs(steering) > 1.0F)) {
            this.entity = entity;
            this.sequence = sequence;
            this.throttle = throttle;
            this.brake = brake;
            this.steering = steering;
            this.parking = parking;
            this.engineToggle = engineToggle;
            this.reverseToggle = reverseToggle;
            this.rangeToggle = rangeToggle;
            this.stunt = stunt;
            this.gearbox = gearbox;
         } else {
            throw new IllegalArgumentException("Vehicle controls");
         }
      }
   }

   public record Doors(int entity) {
   }

   public record Drive(
      int entity,
      UUID uuid,
      HumveeVariant variant,
      long sequence,
      Map<String, BodyState> bodies,
      int crash,
      float crashSpeed,
      float crashDeltaV,
      Vec3 crashVelocity
   ) {
      public static final int BIKE_CRASH = RiderCrash.Kind.values().length;

      public Drive(
         int entity,
         UUID uuid,
         HumveeVariant variant,
         long sequence,
         Map<String, BodyState> bodies,
         int crash,
         float crashSpeed,
         float crashDeltaV,
         Vec3 crashVelocity
      ) {
         Objects.requireNonNull(uuid);
         Objects.requireNonNull(variant);
         Objects.requireNonNull(crashVelocity);
         bodies = Map.copyOf(bodies);
         if (sequence >= 0L
            && !bodies.isEmpty()
            && bodies.size() <= 32
            && crash >= -1
            && crash <= BIKE_CRASH
            && Float.isFinite(crashSpeed)
            && Float.isFinite(crashDeltaV)) {
            for (BodyState b : bodies.values()) {
               if (!VehicleNetwork.finite(b.position()) || !VehicleNetwork.finite(b.linearVelocity()) || !VehicleNetwork.finite(b.angularVelocity())) {
                  throw new IllegalArgumentException("Vehicle drive pose");
               }
            }

            this.entity = entity;
            this.uuid = uuid;
            this.variant = variant;
            this.sequence = sequence;
            this.bodies = bodies;
            this.crash = crash;
            this.crashSpeed = crashSpeed;
            this.crashDeltaV = crashDeltaV;
            this.crashVelocity = crashVelocity;
         } else {
            throw new IllegalArgumentException("Vehicle drive");
         }
      }
   }

   public record Ice(int entity, long[] at) {
      public Ice(int entity, long[] at) {
         if (at.length != 0 && at.length <= 128) {
            this.entity = entity;
            this.at = at;
         } else {
            throw new IllegalArgumentException("Broken ice");
         }
      }
   }

   public record Impact(int code, int strength, int x, int y, int z, int heading) {
      public Impact(int code, int strength, int x, int y, int z, int heading) {
         if ((code & -256) == 0 && (code & 3) < ImpactWatch.Kind.values().length && strength >= 0 && strength <= 255 && heading >= 0 && heading <= 255) {
            this.code = code;
            this.strength = strength;
            this.x = x;
            this.y = y;
            this.z = z;
            this.heading = heading;
         } else {
            throw new IllegalArgumentException("Vehicle impact");
         }
      }
   }

   public record ImpactReport(int entity, int code, int strength, float dx, float dy, float dz, int heading) {
      public ImpactReport(int entity, int code, int strength, float dx, float dy, float dz, int heading) {
         if ((code & -256) == 0
            && (code & 3) < ImpactWatch.Kind.values().length
            && strength >= 0
            && strength <= 255
            && heading >= 0
            && heading <= 255
            && Float.isFinite(dx)
            && Float.isFinite(dy)
            && Float.isFinite(dz)) {
            this.entity = entity;
            this.code = code;
            this.strength = strength;
            this.dx = dx;
            this.dy = dy;
            this.dz = dz;
            this.heading = heading;
         } else {
            throw new IllegalArgumentException("Vehicle impact report");
         }
      }
   }

   public record Kick(int entity, List<VehicleNetwork.Push> pushes) {
      public Kick(int entity, List<VehicleNetwork.Push> pushes) {
         pushes = List.copyOf(pushes);
         if (!pushes.isEmpty() && pushes.size() <= 64) {
            this.entity = entity;
            this.pushes = pushes;
         } else {
            throw new IllegalArgumentException("Vehicle kick budget");
         }
      }
   }

   public record Lean(int entity, float dx, float dz) {
   }

   public record Pose(long step, Map<String, BodyState> bodies) {
      public Pose(long step, Map<String, BodyState> bodies) {
         if (step >= 0L && !bodies.isEmpty() && bodies.size() <= 32) {
            bodies = Map.copyOf(bodies);
            this.step = step;
            this.bodies = bodies;
         } else {
            throw new IllegalArgumentException("Pose budget");
         }
      }
   }

   public record Push(int index, Vec3 impulse, Vec3 localPoint) {
   }

   public record SetMode(int mode) {
      public SetMode(int mode) {
         VehicleMode.ofIndex(mode);
         this.mode = mode;
      }
   }

   public record SetTracks(int tracks) {
      public SetTracks(int tracks) {
         TrackMode.ofIndex(tracks);
         this.tracks = tracks;
      }
   }

   public record Settings(int mode, int tracks, boolean canEdit, boolean open) {
      public Settings(int mode, int tracks, boolean canEdit, boolean open) {
         VehicleMode.ofIndex(mode);
         TrackMode.ofIndex(tracks);
         this.mode = mode;
         this.tracks = tracks;
         this.canEdit = canEdit;
         this.open = open;
      }
   }

   public record Shove(int entity, float dx, float dz) {
   }

   public record State(
      int entity,
      UUID uuid,
      long step,
      Map<String, BodyState> bodies,
      Map<UUID, Integer> seats,
      boolean running,
      float rpm,
      int gear,
      boolean reverse,
      boolean parking,
      float speed,
      int doors,
      boolean lowRange,
      HumveeVariant variant,
      HumveeLivery livery,
      float throttle,
      float brake,
      int broken,
      int punctured,
      List<VehicleNetwork.Pose> poses
   ) {
      public State(
         int entity,
         UUID uuid,
         long step,
         Map<String, BodyState> bodies,
         Map<UUID, Integer> seats,
         boolean running,
         float rpm,
         int gear,
         boolean reverse,
         boolean parking,
         float speed,
         int doors,
         boolean lowRange,
         HumveeVariant variant,
         HumveeLivery livery,
         float throttle,
         float brake,
         int broken,
         int punctured
      ) {
         this(
            entity,
            uuid,
            step,
            bodies,
            seats,
            running,
            rpm,
            gear,
            reverse,
            parking,
            speed,
            doors,
            lowRange,
            variant,
            livery,
            throttle,
            brake,
            broken,
            punctured,
            List.of()
         );
      }

      public State(
         int entity,
         UUID uuid,
         long step,
         Map<String, BodyState> bodies,
         Map<UUID, Integer> seats,
         boolean running,
         float rpm,
         int gear,
         boolean reverse,
         boolean parking,
         float speed,
         int doors,
         boolean lowRange,
         HumveeVariant variant,
         HumveeLivery livery,
         float throttle,
         float brake
      ) {
         this(entity, uuid, step, bodies, seats, running, rpm, gear, reverse, parking, speed, doors, lowRange, variant, livery, throttle, brake, 0, 0);
      }

      public State(
         int entity,
         UUID uuid,
         long step,
         Map<String, BodyState> bodies,
         Map<UUID, Integer> seats,
         boolean running,
         float rpm,
         int gear,
         boolean reverse,
         boolean parking,
         float speed,
         int doors,
         boolean lowRange,
         HumveeVariant variant,
         HumveeLivery livery
      ) {
         this(entity, uuid, step, bodies, seats, running, rpm, gear, reverse, parking, speed, doors, lowRange, variant, livery, 0.0F, 0.0F);
      }

      public State(
         int entity,
         UUID uuid,
         long step,
         Map<String, BodyState> bodies,
         Map<UUID, Integer> seats,
         boolean running,
         float rpm,
         int gear,
         boolean reverse,
         boolean parking,
         float speed,
         int doors,
         boolean lowRange
      ) {
         this(entity, uuid, step, bodies, seats, running, rpm, gear, reverse, parking, speed, doors, lowRange, HumveeVariant.M1167, HumveeLivery.GREEN);
      }

      public State(
         int entity,
         UUID uuid,
         long step,
         Map<String, BodyState> bodies,
         Map<UUID, Integer> seats,
         boolean running,
         float rpm,
         int gear,
         boolean reverse,
         boolean parking,
         float speed,
         int doors
      ) {
         this(entity, uuid, step, bodies, seats, running, rpm, gear, reverse, parking, speed, doors, false);
      }

      public State(
         int entity,
         UUID uuid,
         long step,
         Map<String, BodyState> bodies,
         Map<UUID, Integer> seats,
         boolean running,
         float rpm,
         int gear,
         boolean reverse,
         boolean parking,
         float speed,
         int doors,
         boolean lowRange,
         HumveeVariant variant,
         HumveeLivery livery,
         float throttle,
         float brake,
         int broken,
         int punctured,
         List<VehicleNetwork.Pose> poses
      ) {
         if ((broken & ~HumveeDamage.VALID_MASK) == 0 && (punctured & ~HumveeDamage.WHEEL_MASK) == 0) {
            Objects.requireNonNull(uuid);
            Objects.requireNonNull(variant);
            Objects.requireNonNull(livery);
            bodies = Map.copyOf(bodies);
            seats = Map.copyOf(seats);
            poses = List.copyOf(poses);
            if (poses.size() > 6) {
               throw new IllegalArgumentException("Pose history budget");
            } else {
               long prior = -1L;

               for (VehicleNetwork.Pose pose : poses) {
                  if (pose.step() <= prior || pose.step() >= step || pose.step() < step - 6L || !pose.bodies().keySet().equals(bodies.keySet())) {
                     throw new IllegalArgumentException("Pose history order/inventory");
                  }

                  for (String id : bodies.keySet()) {
                     if (VehicleNetwork.localCenter(pose.bodies().get(id)).subtract(VehicleNetwork.localCenter(bodies.get(id))).length() > 1.0E-5) {
                        throw new IllegalArgumentException("Pose history mass layout");
                     }
                  }

                  prior = pose.step();
               }

               if (!Float.isFinite(throttle) || throttle < 0.0F || throttle > 1.0F || !Float.isFinite(brake) || brake < 0.0F || brake > 1.0F) {
                  throw new IllegalArgumentException("Vehicle effect controls");
               } else if (step < 0L
                  || bodies.isEmpty()
                  || bodies.size() > 32
                  || seats.size() > variant.seats().size()
                  || !Float.isFinite(rpm)
                  || rpm < 0.0F
                  || rpm > variant.profile().powertrain().limitRpm() + 1.0
                  || !Float.isFinite(speed)
                  || Math.abs(speed) > 1000.0F
                  || gear != -1 && (gear < 1 || gear > variant.profile().powertrain().gears())
                  || gear == -1 != reverse
                  || (doors & ~((1 << variant.panels().size()) - 1)) != 0) {
                  throw new IllegalArgumentException("Vehicle state metadata");
               } else if (new HashSet<>(seats.values()).size() == seats.size() && !seats.values().stream().anyMatch(s -> s < 0 || s >= variant.seats().size())) {
                  this.entity = entity;
                  this.uuid = uuid;
                  this.step = step;
                  this.bodies = bodies;
                  this.seats = seats;
                  this.running = running;
                  this.rpm = rpm;
                  this.gear = gear;
                  this.reverse = reverse;
                  this.parking = parking;
                  this.speed = speed;
                  this.doors = doors;
                  this.lowRange = lowRange;
                  this.variant = variant;
                  this.livery = livery;
                  this.throttle = throttle;
                  this.brake = brake;
                  this.broken = broken;
                  this.punctured = punctured;
                  this.poses = poses;
               } else {
                  throw new IllegalArgumentException("Seat map");
               }
            }
         } else {
            throw new IllegalArgumentException("Vehicle damage masks");
         }
      }
   }
}
