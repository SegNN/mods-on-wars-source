package ivf.forge.mixin;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import ivf.forge.ServerEmulation;
import java.util.ArrayDeque;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Connection.class})
public abstract class NetLagMixin {
   private static final double[] LAG = parse(System.getProperty("ivf.netLag", ""));
   private static final Random RANDOM = new Random(41L);
   private static final ThreadLocal<Boolean> REPLAY = ThreadLocal.withInitial(() -> false);
   private static long inbound;
   private static long outbound;
   private static long inboundSent;
   private static long outboundSent;
   private static final ArrayDeque<Runnable> INBOUND = new ArrayDeque<>();
   private static final ArrayDeque<Runnable> OUTBOUND = new ArrayDeque<>();
   private static long inboundQueued;
   private static long outboundQueued;
   private static long inboundReleased;
   private static long outboundReleased;
   @Shadow
   private Channel channel;

   @Shadow
   protected abstract void channelRead0(ChannelHandlerContext var1, Packet<?> var2);

   @Shadow
   private void sendPacket(Packet<?> packet, PacketSendListener listener) {
   }

   @Shadow
   public abstract PacketListener getPacketListener();

   private static double[] parse(String value) {
      if (value.isBlank()) {
         return null;
      } else {
         System.out.println("IVF NET LAG " + value + " (ping ms : jitter ms [: spikes %])");
         String[] parts = value.split("[,:]");
         return new double[]{
            Double.parseDouble(parts[0]) / 1000.0, Double.parseDouble(parts[1]) / 1000.0, parts.length > 2 ? Double.parseDouble(parts[2]) / 100.0 : 0.01
         };
      }
   }

   private static synchronized long[] admit(boolean in, Runnable delivery) {
      long now = System.nanoTime();
      (in ? INBOUND : OUTBOUND).addLast(delivery);
      long place = in ? ++inboundQueued : ++outboundQueued;
      if (now - (in ? inboundSent : outboundSent) < 2000000L) {
         if (in) {
            inboundSent = now;
            return new long[]{++inbound - now, place};
         } else {
            outboundSent = now;
            return new long[]{++outbound - now, place};
         }
      } else {
         double oneWay = LAG == null
            ? ServerEmulation.oneWay()
            : LAG[0] / 2.0 + Math.abs(RANDOM.nextGaussian()) * LAG[1] + (RANDOM.nextDouble() < LAG[2] ? 0.04 + 0.06 * RANDOM.nextDouble() : 0.0);
         long due = now + (long)(oneWay * 1.0E9);
         if (in) {
            inboundSent = now;
            inbound = Math.max(inbound + 1L, due);
            return new long[]{inbound - now, place};
         } else {
            outboundSent = now;
            outbound = Math.max(outbound + 1L, due);
            return new long[]{outbound - now, place};
         }
      }
   }

   private static synchronized Runnable next(boolean in, long place) {
      if ((in ? inboundReleased : outboundReleased) >= place) {
         return null;
      } else {
         if (in) {
            inboundReleased++;
         } else {
            outboundReleased++;
         }

         return (in ? INBOUND : OUTBOUND).pollFirst();
      }
   }

   private static void release(boolean in, long place) {
      Runnable delivery;
      while ((delivery = next(in, place)) != null) {
         REPLAY.set(true);

         try {
            delivery.run();
         } finally {
            REPLAY.set(false);
         }
      }
   }

   private boolean lagged() {
      return (LAG != null || ServerEmulation.ENABLED) && !REPLAY.get() && this.getPacketListener() instanceof ClientPacketListener;
   }

   @Inject(
      method = {"channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void ivf$delayInbound(ChannelHandlerContext context, Packet<?> packet, CallbackInfo info) {
      if (this.lagged()) {
         info.cancel();
         long[] queued = admit(true, () -> this.channelRead0(context, packet));
         context.channel().eventLoop().schedule(() -> release(true, queued[1]), Math.max(0L, queued[0]), TimeUnit.NANOSECONDS);
      }
   }

   @Inject(
      method = {"sendPacket"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void ivf$delayOutbound(Packet<?> packet, PacketSendListener listener, CallbackInfo info) {
      if (this.lagged() && this.channel != null) {
         info.cancel();
         long[] queued = admit(false, () -> this.sendPacket(packet, listener));
         this.channel.eventLoop().schedule(() -> release(false, queued[1]), Math.max(0L, queued[0]), TimeUnit.NANOSECONDS);
      }
   }
}
