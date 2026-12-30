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
public final class CageNetwork {
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "cages"), () -> "1", "1"::equals, "1"::equals
   );
   public static Consumer<CageNetwork.Open> openReceiver = o -> {};
   public static Consumer<CageNetwork.Sync> syncReceiver = s -> {};
   private static boolean registered;

   private CageNetwork() {
   }

   @SubscribeEvent
   public static void setup(FMLCommonSetupEvent event) {
      event.enqueueWork(CageNetwork::register);
   }

   public static synchronized void register() {
      if (!registered) {
         registered = true;
         CHANNEL.registerMessage(0, CageNetwork.Open.class, (p, b) -> {
            b.writeVarInt(p.entity());
            VehicleCages.write(b, p.panels());
         }, b -> new CageNetwork.Open(b.readVarInt(), VehicleCages.read(b)), (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> openReceiver.accept(p));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
         CHANNEL.registerMessage(1, CageNetwork.Set.class, (p, b) -> {
            b.writeVarInt(p.entity());
            VehicleCages.write(b, p.panels());
         }, b -> new CageNetwork.Set(b.readVarInt(), VehicleCages.read(b)), (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> {
               ServerPlayer player = c.getSender();
               if (player != null) {
                  VehicleCages.request(player, p.entity(), p.panels());
               }
            });
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
         CHANNEL.registerMessage(2, CageNetwork.Sync.class, (p, b) -> {
            b.writeVarInt(p.entity());
            VehicleCages.write(b, p.panels());
         }, b -> new CageNetwork.Sync(b.readVarInt(), VehicleCages.read(b)), (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> syncReceiver.accept(p));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      }
   }

   public record Open(int entity, List<VehicleCages.Panel> panels) {
   }

   public record Set(int entity, List<VehicleCages.Panel> panels) {
   }

   public record Sync(int entity, List<VehicleCages.Panel> panels) {
   }
}
