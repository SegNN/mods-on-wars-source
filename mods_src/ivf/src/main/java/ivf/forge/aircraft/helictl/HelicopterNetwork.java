package ivf.forge.aircraft.helictl;

import ivf.aircraft.helictl.HelicopterControls;
import ivf.aircraft.helictl.HelicopterInstruments;
import java.util.function.Consumer;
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

public final class HelicopterNetwork {
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("ivf:helicopter"), () -> "1", "1"::equals, "1"::equals);
   public static Consumer<HelicopterNetwork.Sync> syncReceiver = s -> {};
   public static Consumer<HelicopterNetwork.Instruments> instrumentsReceiver = s -> {};
   private static boolean registered;

   private HelicopterNetwork() {
   }

   static synchronized void register() {
      if (!registered) {
         registered = true;
         CHANNEL.messageBuilder(HelicopterNetwork.Controls.class, 0, NetworkDirection.PLAY_TO_SERVER)
            .encoder(HelicopterNetwork::encode)
            .decoder(HelicopterNetwork::decodeControls)
            .consumerMainThread((p, c) -> {
               ServerPlayer sender = ((Context)c.get()).getSender();
               if (sender != null) {
                  HelicopterControlServer.receive(sender, p);
               }

               ((Context)c.get()).setPacketHandled(true);
            })
            .add();
         CHANNEL.messageBuilder(HelicopterNetwork.Sync.class, 1, NetworkDirection.PLAY_TO_CLIENT).encoder((p, b) -> {
            b.writeVarInt(p.entity());
            controls(b, p.controls());
         }).decoder(b -> new HelicopterNetwork.Sync(b.readVarInt(), controls(b))).consumerMainThread((p, c) -> {
            syncReceiver.accept(p);
            ((Context)c.get()).setPacketHandled(true);
         }).add();
         CHANNEL.messageBuilder(HelicopterNetwork.Instruments.class, 2, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(HelicopterNetwork::encode)
            .decoder(HelicopterNetwork::decodeInstruments)
            .consumerMainThread((p, c) -> {
               instrumentsReceiver.accept(p);
               ((Context)c.get()).setPacketHandled(true);
            })
            .add();
      }
   }

   public static void encode(HelicopterNetwork.Controls p, FriendlyByteBuf b) {
      b.writeVarInt(p.entity());
      b.writeVarLong(p.sequence());
      b.writeBoolean(p.hello());
      controls(b, p.controls());
   }

   public static HelicopterNetwork.Controls decodeControls(FriendlyByteBuf b) {
      return new HelicopterNetwork.Controls(b.readVarInt(), b.readVarLong(), b.readBoolean(), controls(b));
   }

   static void controls(FriendlyByteBuf b, HelicopterControls c) {
      for (float v : new float[]{c.collective(), c.cyclicPitch(), c.cyclicRoll(), c.pedals(), c.trimPitch(), c.trimRoll(), c.trimPedals()}) {
         b.writeFloat(v);
      }

      b.writeByte(c.engineCount());

      for (int i = 0; i < c.engineCount(); i++) {
         b.writeFloat(c.lever(i));
      }

      b.writeByte(c.engines());
      b.writeByte(c.aids());
      b.writeByte((c.rotorBrake() ? 1 : 0) | (c.trimRelease() ? 2 : 0));
   }

   static HelicopterControls controls(FriendlyByteBuf b) {
      float[] v = new float[7];

      for (int i = 0; i < 7; i++) {
         v[i] = b.readFloat();
      }

      int n = b.readUnsignedByte();
      if (n >= 1 && n <= 4) {
         float[] levers = new float[n];

         for (int i = 0; i < n; i++) {
            levers[i] = b.readFloat();
         }

         int engines = b.readUnsignedByte();
         int aids = b.readUnsignedByte();
         int flags = b.readUnsignedByte();
         return new HelicopterControls(v[0], v[1], v[2], v[3], v[4], v[5], v[6], levers, engines, aids, (flags & 1) != 0, (flags & 2) != 0);
      } else {
         throw new IllegalArgumentException("Helicopter packet budget");
      }
   }

   public static void encode(HelicopterNetwork.Instruments p, FriendlyByteBuf b) {
      HelicopterInstruments i = p.instruments();
      b.writeVarInt(p.entity());

      for (float v : i.scalars()) {
         b.writeFloat(v);
      }

      int n = i.engineCount();
      b.writeByte(n);

      for (int e = 0; e < n; e++) {
         b.writeFloat(i.powerTurbine(e));
         b.writeFloat(i.gasGenerator(e));
         b.writeFloat(i.torque(e));
         b.writeFloat(i.turbineTemp(e));
      }

      b.writeByte(i.enginesRunning());
      b.writeByte(i.enginesStarting());
      b.writeByte(i.engineFires());
      b.writeByte(i.afcsEngaged());
      b.writeBoolean(i.onGround());
      b.writeBoolean(i.controls() != null);
      if (i.controls() != null) {
         controls(b, i.controls());
      }
   }

   public static HelicopterNetwork.Instruments decodeInstruments(FriendlyByteBuf b) {
      int entity = b.readVarInt();
      float[] s = new float[17];

      for (int k = 0; k < s.length; k++) {
         s[k] = b.readFloat();
      }

      int n = b.readUnsignedByte();
      if (n >= 1 && n <= 4) {
         float[] np = new float[n];
         float[] ng = new float[n];
         float[] q = new float[n];
         float[] tgt = new float[n];

         for (int e = 0; e < n; e++) {
            np[e] = b.readFloat();
            ng[e] = b.readFloat();
            q[e] = b.readFloat();
            tgt[e] = b.readFloat();
         }

         int running = b.readUnsignedByte();
         int starting = b.readUnsignedByte();
         int fires = b.readUnsignedByte();
         int afcs = b.readUnsignedByte();
         boolean ground = b.readBoolean();
         HelicopterControls controls = b.readBoolean() ? controls(b) : null;
         return new HelicopterNetwork.Instruments(entity, HelicopterInstruments.of(s, np, ng, q, tgt, running, starting, fires, controls, afcs, ground));
      } else {
         throw new IllegalArgumentException("Helicopter packet budget");
      }
   }

   public record Controls(int entity, long sequence, boolean hello, HelicopterControls controls) {
      public Controls(int entity, long sequence, boolean hello, HelicopterControls controls) {
         if (sequence >= 0L && controls != null) {
            this.entity = entity;
            this.sequence = sequence;
            this.hello = hello;
            this.controls = controls;
         } else {
            throw new IllegalArgumentException("Helicopter controls");
         }
      }
   }

   public record Instruments(int entity, HelicopterInstruments instruments) {
   }

   @EventBusSubscriber(
      modid = "ivf",
      bus = Bus.MOD
   )
   static final class Setup {
      @SubscribeEvent
      static void setup(FMLCommonSetupEvent event) {
         event.enqueueWork(HelicopterNetwork::register);
      }
   }

   public record Sync(int entity, HelicopterControls controls) {
   }
}
