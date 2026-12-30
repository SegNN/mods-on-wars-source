package ivf.forge.vehicle;

import ivf.physics.math.Vec3;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

@EventBusSubscriber(
   modid = "ivf"
)
public final class HandNetwork {
   public static final int DOOR = 0;
   public static final int RADIO_ON = 1;
   public static final int RADIO_OFF = 2;
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "hands"), () -> "1", "1"::equals, "1"::equals
   );
   public static Consumer<HandNetwork.Gesture> clientReceiver = g -> {};
   private static final Map<UUID, Integer> AT_RADIO = new HashMap<>();
   private static final Map<UUID, Long> OPENED = new HashMap<>();

   private HandNetwork() {
   }

   public static void register() {
      CHANNEL.registerMessage(
         0,
         HandNetwork.Gesture.class,
         (g, b) -> {
            b.writeVarInt(g.player());
            b.writeVarInt(g.vehicle());
            b.writeByte(g.kind());
            b.writeByte(g.part());
            b.writeBoolean(g.point() != null);
            if (g.point() != null) {
               b.writeFloat((float)g.point().x());
               b.writeFloat((float)g.point().y());
               b.writeFloat((float)g.point().z());
            }
         },
         b -> new HandNetwork.Gesture(
            b.readVarInt(), b.readVarInt(), b.readByte(), b.readByte(), b.readBoolean() ? new Vec3(b.readFloat(), b.readFloat(), b.readFloat()) : null
         ),
         (g, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> clientReceiver.accept(g));
            c.setPacketHandled(true);
         },
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CHANNEL.registerMessage(1, HandNetwork.Radio.class, (r, b) -> b.writeBoolean(r.open()), b -> new HandNetwork.Radio(b.readBoolean()), (r, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null) {
               radio(player, r.open());
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
   }

   static void door(Player player, Entity vehicle, int part, Vec3 point) {
      if (player instanceof ServerPlayer p) {
         send(p, new HandNetwork.Gesture(p.getId(), vehicle.getId(), 0, part, point));
      }
   }

   private static void send(ServerPlayer player, HandNetwork.Gesture gesture) {
      CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), gesture);
   }

   private static void radio(ServerPlayer player, boolean open) {
      UUID id = player.getUUID();
      Entity vehicle = player.getVehicle();
      if (!open) {
         release(player);
      } else {
         long now = player.level().getGameTime();
         Long last = OPENED.get(id);
         if (VehicleRadio.fitted(vehicle) && !AT_RADIO.containsKey(id) && (last == null || now < last || now - last >= 4L)) {
            OPENED.put(id, now);
            AT_RADIO.put(id, vehicle.getId());
            send(player, new HandNetwork.Gesture(player.getId(), vehicle.getId(), 1, -1, null));
         }
      }
   }

   private static void release(ServerPlayer player) {
      Integer vehicle = AT_RADIO.remove(player.getUUID());
      if (vehicle != null) {
         send(player, new HandNetwork.Gesture(player.getId(), vehicle, 2, -1, null));
      }
   }

   @SubscribeEvent
   public static void dismounted(EntityMountEvent event) {
      if (event.isDismounting() && event.getEntityMounting() instanceof ServerPlayer p) {
         release(p);
      }
   }

   @SubscribeEvent
   public static void seen(StartTracking event) {
      if (event.getTarget() instanceof ServerPlayer rider && event.getEntity() instanceof ServerPlayer watcher) {
         Integer vehicle = AT_RADIO.get(rider.getUUID());
         if (vehicle != null) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> watcher), new HandNetwork.Gesture(rider.getId(), vehicle, 1, -1, null));
         }
      }
   }

   @SubscribeEvent
   public static void left(PlayerLoggedOutEvent event) {
      AT_RADIO.remove(event.getEntity().getUUID());
      OPENED.remove(event.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void stopped(ServerStoppingEvent event) {
      AT_RADIO.clear();
      OPENED.clear();
   }

   public record Gesture(int player, int vehicle, int kind, int part, Vec3 point) {
   }

   public record Radio(boolean open) {
   }
}
