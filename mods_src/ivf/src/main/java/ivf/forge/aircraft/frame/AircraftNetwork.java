package ivf.forge.aircraft.frame;

import ivf.aircraft.damage.AirframeContacts;
import ivf.aircraft.frame.AnimationState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class AircraftNetwork {
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("ivf:aircraft"), () -> "2", "2"::equals, "2"::equals);
   public static Consumer<AircraftNetwork.Animations> clientReceiver = a -> {};
   public static Consumer<AircraftNetwork.Scrape> scrapeReceiver = a -> {};
   private static boolean registered;

   private AircraftNetwork() {
   }

   static synchronized void register() {
      if (!registered) {
         registered = true;
         CHANNEL.messageBuilder(AircraftNetwork.Animations.class, 0, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(AircraftNetwork::encode)
            .decoder(AircraftNetwork::decode)
            .consumerMainThread((p, c) -> {
               clientReceiver.accept(p);
               ((Context)c.get()).setPacketHandled(true);
            })
            .add();
         CHANNEL.messageBuilder(AircraftNetwork.Canopy.class, 1, NetworkDirection.PLAY_TO_SERVER)
            .encoder((p, b) -> b.writeVarInt(p.entity()))
            .decoder(b -> new AircraftNetwork.Canopy(b.readVarInt()))
            .consumerMainThread((p, c) -> {
               ServerPlayer sender = ((Context)c.get()).getSender();
               if (sender != null && sender.level().getEntity(p.entity()) instanceof AircraftEntity aircraft) {
                  aircraft.pilotCanopy(sender);
               }

               ((Context)c.get()).setPacketHandled(true);
            })
            .add();
         CHANNEL.messageBuilder(AircraftNetwork.Scrape.class, 2, NetworkDirection.PLAY_TO_CLIENT).encoder((p, b) -> {
            writeVector(b, p.point());
            writeVector(b, p.normal());
            writeVector(b, p.velocity());
            b.writeFloat(p.speed());
         }).decoder(b -> new AircraftNetwork.Scrape(readVector(b), readVector(b), readVector(b), b.readFloat())).consumerMainThread((p, c) -> {
            scrapeReceiver.accept(p);
            ((Context)c.get()).setPacketHandled(true);
         }).add();
      }
   }

   private static void writeVector(FriendlyByteBuf b, Vec3 v) {
      b.writeDouble(v.x());
      b.writeDouble(v.y());
      b.writeDouble(v.z());
   }

   private static Vec3 readVector(FriendlyByteBuf b) {
      return new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
   }

   public static void scrapes(AircraftEntity entity, AirframeContacts contacts) {
      List<AirframeContacts.Scrape> events = contacts.drainScrapes();
      if (!entity.level().isClientSide && !events.isEmpty()) {
         ArrayList<Vec3> sent = new ArrayList<>();

         for (AirframeContacts.Scrape e : events) {
            if (sent.size() >= 3) {
               break;
            }

            if (!sent.stream().anyMatch(p -> p.subtract(e.point()).lengthSquared() < 1.0)) {
               sent.add(e.point());
               CHANNEL.send(
                  PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity),
                  new AircraftNetwork.Scrape(e.point(), e.normal(), e.velocity(), (float)Math.min(500.0, e.speed()))
               );
            }
         }
      }
   }

   static AircraftNetwork.Animations state(AircraftEntity e) {
      AnimationState a = e.animations();
      return new AircraftNetwork.Animations(e.getId(), a.mask(), a.goneMask(), a.amounts());
   }

   static void send(AircraftEntity e) {
      if (!e.level().isClientSide && e.animations().size() != 0) {
         CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> e), state(e));
      }
   }

   private static void encode(AircraftNetwork.Animations p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeInt(p.targets());
      b.writeInt(p.gone());
      b.writeVarInt(p.amounts().length);

      for (float v : p.amounts()) {
         b.writeFloat(v);
      }
   }

   private static AircraftNetwork.Animations decode(FriendlyByteBuf b) {
      int entity = b.readVarInt();
      int targets = b.readInt();
      int gone = b.readInt();
      int n = b.readVarInt();
      if (n >= 0 && n <= 31) {
         float[] amounts = new float[n];

         for (int i = 0; i < n; i++) {
            amounts[i] = b.readFloat();
         }

         return new AircraftNetwork.Animations(entity, targets, gone, amounts);
      } else {
         throw new IllegalArgumentException("Aircraft animation budget");
      }
   }

   public record Animations(int entity, int targets, int gone, float[] amounts) {
      public Animations(int entity, int targets, int gone, float[] amounts) {
         amounts = (float[])amounts.clone();
         if (amounts.length > 31) {
            throw new IllegalArgumentException("Aircraft animation budget");
         } else {
            for (float v : amounts) {
               if (!Float.isFinite(v) || v < 0.0F || v > 1.0F) {
                  throw new IllegalArgumentException("Aircraft animation");
               }
            }

            this.entity = entity;
            this.targets = targets;
            this.gone = gone;
            this.amounts = amounts;
         }
      }
   }

   public record Canopy(int entity) {
   }

   public record Scrape(Vec3 point, Vec3 normal, Vec3 velocity, float speed) {
      public Scrape(Vec3 point, Vec3 normal, Vec3 velocity, float speed) {
         if (Float.isFinite(speed)
            && !(speed < 0.0F)
            && !(speed > 500.0F)
            && !(normal.lengthSquared() < 0.5)
            && !(normal.lengthSquared() > 1.5)
            && !(velocity.length() > 2000.0)) {
            this.point = point;
            this.normal = normal;
            this.velocity = velocity;
            this.speed = speed;
         } else {
            throw new IllegalArgumentException("Aircraft scrape");
         }
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      bus = Bus.MOD
   )
   static final class Setup {
      @SubscribeEvent
      static void setup(FMLCommonSetupEvent event) {
         event.enqueueWork(AircraftNetwork::register);
      }
   }

   @EventBusSubscriber(
      modid = "ivf"
   )
   static final class Tracking {
      @SubscribeEvent
      static void track(StartTracking event) {
         if (event.getTarget() instanceof AircraftEntity e && event.getEntity() instanceof ServerPlayer player && e.animations().size() > 0) {
            AircraftNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), AircraftNetwork.state(e));
         }
      }
   }
}
