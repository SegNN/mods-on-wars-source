package ivf.forge.vehicle;

import ivf.humvee.light.LightMode;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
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
public final class VehicleLightsNetwork {
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "lights"), () -> "1", "1"::equals, "1"::equals
   );
   private static boolean registered;

   private VehicleLightsNetwork() {
   }

   @SubscribeEvent
   public static void setup(FMLCommonSetupEvent event) {
      event.enqueueWork(VehicleLightsNetwork::register);
   }

   public static synchronized void register() {
      if (!registered) {
         registered = true;
         CHANNEL.registerMessage(0, VehicleLightsNetwork.Switch.class, VehicleLightsNetwork::encode, VehicleLightsNetwork::decode, (s, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> {
               ServerPlayer player = c.getSender();
               if (player != null) {
                  VehicleLights.request(player, s.entity(), s.mode());
               }
            });
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
      }
   }

   public static void encode(VehicleLightsNetwork.Switch s, FriendlyByteBuf b) {
      b.writeVarInt(s.entity());
      b.writeByte(s.mode().id());
   }

   public static VehicleLightsNetwork.Switch decode(FriendlyByteBuf b) {
      return new VehicleLightsNetwork.Switch(b.readVarInt(), LightMode.of(b.readByte()));
   }

   public record Switch(int entity, LightMode mode) {
   }
}
