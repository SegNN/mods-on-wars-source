package ivf.forge.vehicle;

import ivf.forge.ForgeCollisionScene;
import ivf.physics.math.Vec3;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class StandingNetwork {
   static final double REACH = 16.0;
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "standing"), () -> "1", "1"::equals, "1"::equals
   );
   public static Consumer<StandingNetwork.Stood> clientReceiver = stood -> {};
   private static final WeakHashMap<ServerPlayer, StandingNetwork.Stand> PENDING = new WeakHashMap<>();

   private StandingNetwork() {
   }

   public static void register() {
      CHANNEL.registerMessage(0, StandingNetwork.Stand.class, (p, b) -> {
         b.writeVarInt(p.vehicle());
         local(b, p.local());
         b.writeDouble(p.x());
         b.writeDouble(p.y());
         b.writeDouble(p.z());
      }, b -> new StandingNetwork.Stand(b.readVarInt(), local(b), b.readDouble(), b.readDouble(), b.readDouble()), (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null && p.local() != null) {
               PENDING.put(player, p);
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      CHANNEL.registerMessage(1, StandingNetwork.Stood.class, (p, b) -> NetStats.counted("standing", b, () -> {
         b.writeVarInt(p.entity());
         b.writeVarInt(p.vehicle());
         local(b, p.local());
      }), b -> new StandingNetwork.Stood(b.readVarInt(), b.readVarInt(), local(b)), (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            if (p.local() != null) {
               clientReceiver.accept(p);
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
   }

   private static void local(FriendlyByteBuf b, Vec3 v) {
      b.writeFloat((float)v.x());
      b.writeFloat((float)v.y());
      b.writeFloat((float)v.z());
   }

   private static Vec3 local(FriendlyByteBuf b) {
      Vec3 v = new Vec3(b.readFloat(), b.readFloat(), b.readFloat());
      return valid(v) ? v : null;
   }

   private static boolean valid(Vec3 v) {
      return Double.isFinite(v.x()) && Double.isFinite(v.y()) && Double.isFinite(v.z()) && v.length() <= 64.0;
   }

   public static void beforeMovement(Entity player) {
      ForgeCollisionScene.Footing footing = ForgeCollisionScene.footing(player);
      if (footing != null && valid(footing.local())) {
         CHANNEL.sendToServer(new StandingNetwork.Stand(footing.vehicle().getId(), footing.local(), player.getX(), player.getY(), player.getZ()));
      }
   }

   public static net.minecraft.world.phys.Vec3 movement(ServerPlayer player, ServerboundMovePlayerPacket packet, boolean hasPosition) {
      StandingNetwork.Stand stand = PENDING.remove(player);
      if (stand != null && hasPosition) {
         double x = packet.getX(Double.NaN);
         double y = packet.getY(Double.NaN);
         double z = packet.getZ(Double.NaN);
         if (stand.x() == x && stand.y() == y && stand.z() == z) {
            net.minecraft.world.phys.Vec3 target = ForgeCollisionScene.onVehicle(player, player.level().getEntity(stand.vehicle()), stand.local());
            return target != null && !(target.distanceTo(new net.minecraft.world.phys.Vec3(x, y, z)) > 16.0) ? target : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static void broadcast(ForgeCollisionScene scene) {
      scene.standingOnMoving(
         (entity, footing) -> CHANNEL.send(
            PacketDistributor.TRACKING_ENTITY.with(() -> entity), new StandingNetwork.Stood(entity.getId(), footing.vehicle().getId(), footing.local())
         )
      );
   }

   public record Stand(int vehicle, Vec3 local, double x, double y, double z) {
   }

   public record Stood(int entity, int vehicle, Vec3 local) {
   }
}
