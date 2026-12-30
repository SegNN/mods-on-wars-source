package ivf.forge.vehicle;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class PaintNetwork {
   public static final int MAX_PAINT_ID = 32;
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "paint"), () -> "1", "1"::equals, "1"::equals
   );
   public static Consumer<PaintNetwork.Open> clientReceiver = open -> {};
   public static BiConsumer<Player, Entity> opener = (player, vehicle) -> {
      if (player instanceof ServerPlayer server && server.connection != null) {
         CHANNEL.send(PacketDistributor.PLAYER.with(() -> server), new PaintNetwork.Open(vehicle.getId()));
      }
   };

   private PaintNetwork() {
   }

   public static void register() {
      CHANNEL.registerMessage(0, PaintNetwork.Open.class, (p, b) -> b.writeVarInt(p.entity()), b -> new PaintNetwork.Open(b.readVarInt()), (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> clientReceiver.accept(p));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(1, PaintNetwork.Choose.class, (p, b) -> {
         b.writeVarInt(p.entity());
         b.writeUtf(p.paint(), 32);
      }, b -> new PaintNetwork.Choose(b.readVarInt(), b.readUtf(32)), (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null) {
               VehicleCustomization.repaint(player, player.level().getEntity(p.entity()), p.paint());
            }
         });
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
   }

   public record Choose(int entity, String paint) {
      public Choose(int entity, String paint) {
         if (paint != null && !paint.isEmpty() && paint.length() <= 32) {
            this.entity = entity;
            this.paint = paint;
         } else {
            throw new IllegalArgumentException("Paint id");
         }
      }
   }

   public record Open(int entity) {
   }
}
