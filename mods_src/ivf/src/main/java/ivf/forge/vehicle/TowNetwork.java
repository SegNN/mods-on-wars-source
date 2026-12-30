package ivf.forge.vehicle;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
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
public final class TowNetwork {
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "tow"), () -> "2", "2"::equals, "2"::equals
   );
   private static boolean registered;

   private TowNetwork() {
   }

   @SubscribeEvent
   public static void setup(FMLCommonSetupEvent event) {
      event.enqueueWork(TowNetwork::register);
   }

   public static synchronized void register() {
      if (!registered) {
         registered = true;
         CHANNEL.registerMessage(
            0,
            TowNetwork.Sync.class,
            (p, b) -> {
               b.writeVarInt(p.a());
               b.writeVarInt(p.b());
               b.writeFloat(p.ax());
               b.writeFloat(p.ay());
               b.writeFloat(p.az());
               b.writeFloat(p.bx());
               b.writeFloat(p.by());
               b.writeFloat(p.bz());
               b.writeFloat(p.length());
            },
            b -> new TowNetwork.Sync(
               b.readVarInt(), b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat()
            ),
            (p, context) -> {
               Context c = (Context)context.get();
               c.enqueueWork(() -> TowRopes.received(p));
               c.setPacketHandled(true);
            },
            Optional.of(NetworkDirection.PLAY_TO_CLIENT)
         );
         CHANNEL.registerMessage(1, TowNetwork.Clear.class, (p, b) -> {
            b.writeVarInt(p.a());
            b.writeVarInt(p.b());
         }, b -> new TowNetwork.Clear(b.readVarInt(), b.readVarInt()), (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> TowRopes.received(p));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
         CHANNEL.registerMessage(2, TowNetwork.First.class, (p, b) -> {
            b.writeVarInt(p.vehicle());
            b.writeByte(p.side());
         }, b -> new TowNetwork.First(b.readVarInt(), b.readByte()), (p, context) -> {
            Context c = (Context)context.get();
            c.enqueueWork(() -> TowRopes.received(p));
            c.setPacketHandled(true);
         }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      }
   }

   public record Clear(int a, int b) {
   }

   public record First(int vehicle, int side) {
   }

   public record Sync(int a, int b, float ax, float ay, float az, float bx, float by, float bz, float length) {
   }
}
