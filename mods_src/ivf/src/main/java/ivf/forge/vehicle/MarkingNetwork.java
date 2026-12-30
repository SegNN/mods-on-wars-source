package ivf.forge.vehicle;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

@EventBusSubscriber(
   modid = "ivf",
   bus = Bus.MOD
)
public final class MarkingNetwork {
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "markings"), () -> "1", "1"::equals, "1"::equals
   );
   public static Consumer<MarkingNetwork.Open> openReceiver = o -> {};
   public static Consumer<MarkingNetwork.Sync> syncReceiver = s -> {};
   private static boolean registered;

   private MarkingNetwork() {
   }

   @SubscribeEvent
   public static void setup(FMLCommonSetupEvent event) {
      event.enqueueWork(MarkingNetwork::register);
   }

   public static synchronized void register() {
      if (!registered) {
         registered = true;
         CHANNEL.registerMessage(0, MarkingNetwork.Open.class, (p, b) -> {
            b.writeVarInt(p.entity());
            VehicleMarkings.write(b, p.signs());
         }, b -> new MarkingNetwork.Open(b.readVarInt(), VehicleMarkings.read(b)), (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> openReceiver.accept(p));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
         CHANNEL.registerMessage(1, MarkingNetwork.Set.class, (p, b) -> {
            b.writeVarInt(p.entity());
            VehicleMarkings.write(b, p.signs());
         }, b -> new MarkingNetwork.Set(b.readVarInt(), VehicleMarkings.read(b)), (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> {
               ServerPlayer player = c.getSender();
               if (player != null) {
                  VehicleMarkings.request(player, p.entity(), p.signs());
               }
            });
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
         CHANNEL.registerMessage(2, MarkingNetwork.Sync.class, (p, b) -> {
            b.writeVarInt(p.entity());
            VehicleMarkings.write(b, p.signs());
         }, b -> new MarkingNetwork.Sync(b.readVarInt(), VehicleMarkings.read(b)), (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> syncReceiver.accept(p));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      }
   }

   public record Open(int entity, List<VehicleMarkings.Marking> signs) {
   }

   public record Set(int entity, List<VehicleMarkings.Marking> signs) {
   }

   public record Sync(int entity, List<VehicleMarkings.Marking> signs) {
   }
}
