package ivf.forge.aircraft.rotorwash;

import ivf.aircraft.rotorwash.RotorWashField;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
import net.minecraftforge.network.simple.SimpleChannel;

@EventBusSubscriber(
   modid = "ivf",
   bus = Bus.MOD
)
public final class RotorWashNetwork {
   public static final double RANGE = 420.0;
   static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "rotorwash"), () -> "1", "1"::equals, "1"::equals
   );

   private RotorWashNetwork() {
   }

   @SubscribeEvent
   public static void setup(FMLCommonSetupEvent event) {
   }

   private static void write(RotorWashNetwork.Visual m, FriendlyByteBuf b) {
      b.writeDouble(m.x);
      b.writeDouble(m.y);
      b.writeDouble(m.z);
      b.writeFloat(m.ax);
      b.writeFloat(m.ay);
      b.writeFloat(m.az);
      b.writeFloat(m.radius);
      b.writeFloat(m.thrust);
      b.writeFloat(m.density);
      b.writeFloat(m.vx);
      b.writeFloat(m.vy);
      b.writeFloat(m.vz);
   }

   private static RotorWashNetwork.Visual readVisual(FriendlyByteBuf b) {
      RotorWashNetwork.Visual v = new RotorWashNetwork.Visual(
         b.readDouble(),
         b.readDouble(),
         b.readDouble(),
         b.readFloat(),
         b.readFloat(),
         b.readFloat(),
         b.readFloat(),
         b.readFloat(),
         b.readFloat(),
         b.readFloat(),
         b.readFloat(),
         b.readFloat()
      );
      if (v.radius > 0.0F
         && v.radius < 100.0F
         && v.thrust > 0.0F
         && v.density > 0.0F
         && Double.isFinite(v.x + v.y + v.z + v.ax + v.ay + v.az + v.vx + v.vy + v.vz)) {
         return v;
      } else {
         throw new IllegalArgumentException("Rotor wash packet");
      }
   }

   private static void write(RotorWashNetwork.Wind m, FriendlyByteBuf b) {
      b.writeFloat(m.x);
      b.writeFloat(m.y);
      b.writeFloat(m.z);
      b.writeFloat(m.density);
   }

   private static RotorWashNetwork.Wind readWind(FriendlyByteBuf b) {
      RotorWashNetwork.Wind w = new RotorWashNetwork.Wind(b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat());
      if (Double.isFinite(w.x + w.y + w.z)
         && !(Math.abs(w.x) > 200.0F)
         && !(Math.abs(w.y) > 200.0F)
         && !(Math.abs(w.z) > 200.0F)
         && w.density > 0.0F
         && w.density < 5.0F) {
         return w;
      } else {
         throw new IllegalArgumentException("Rotor wash wind packet");
      }
   }

   private static void receive(RotorWashNetwork.Visual m) {
      RotorWashClient.visual(m.x, m.y, m.z, m.ax, m.ay, m.az, m.radius, m.thrust, m.density, m.vx, m.vy, m.vz);
   }

   private static void receive(RotorWashNetwork.Wind m) {
      RotorWashClient.wind(m.x, m.y, m.z, m.density);
   }

   static void broadcast(ServerLevel level, RotorWashField f, double vx, double vy, double vz) {
      RotorWashNetwork.Visual message = new RotorWashNetwork.Visual(
         f.hubX,
         f.hubY,
         f.hubZ,
         (float)f.axisX,
         (float)f.axisY,
         (float)f.axisZ,
         (float)f.radius,
         (float)f.thrust,
         (float)f.density,
         (float)vx,
         (float)vy,
         (float)vz
      );
      CHANNEL.send(PacketDistributor.NEAR.with(() -> new TargetPoint(f.footX, f.groundY, f.footZ, 420.0, level.dimension())), message);
   }

   static boolean live(ServerPlayer player) {
      return player.connection != null && player.connection.connection != null && player.connection.connection.isConnected();
   }

   static void wind(ServerPlayer player, double x, double y, double z, double density) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new RotorWashNetwork.Wind((float)x, (float)y, (float)z, (float)density));
   }

   static {
      CHANNEL.registerMessage(0, RotorWashNetwork.Visual.class, RotorWashNetwork::write, RotorWashNetwork::readVisual, (m, ctx) -> {
         Context c = (Context)ctx.get();
         c.enqueueWork(() -> receive(m));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      CHANNEL.registerMessage(1, RotorWashNetwork.Wind.class, RotorWashNetwork::write, RotorWashNetwork::readWind, (m, ctx) -> {
         Context c = (Context)ctx.get();
         c.enqueueWork(() -> receive(m));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
   }

   record Visual(double x, double y, double z, float ax, float ay, float az, float radius, float thrust, float density, float vx, float vy, float vz) {
   }

   record Wind(float x, float y, float z, float density) {
   }
}
