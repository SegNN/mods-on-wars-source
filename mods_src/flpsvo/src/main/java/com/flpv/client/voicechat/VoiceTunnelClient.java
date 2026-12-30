package com.flpv.client.voicechat;

import com.flpv.FLPV;
import com.flpv.network.FLPVNetwork;
import com.flpv.voice.VoiceTunnelPackets;
import de.maxhenkel.voicechat.api.ClientVoicechatSocket;
import de.maxhenkel.voicechat.api.RawUdpPacket;
import de.maxhenkel.voicechat.api.events.ClientVoicechatInitializationEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import io.netty.channel.Channel;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.NetworkDirection;

public final class VoiceTunnelClient implements ClientVoicechatSocket {
   private static final long SILENCE_MS = 3500L;
   private static final long REMEMBER_MS = 259200000L;
   private static final boolean FORCED = Boolean.getBoolean("flpv.voiceTunnel");
   private static volatile ClientPacketListener able;
   private static volatile VoiceTunnelClient current;
   private static long[] cuts;
   private final BlockingQueue<RawUdpPacket> queue = new ArrayBlockingQueue<>(1024);
   private volatile DatagramSocket socket;
   private volatile SocketAddress server = new InetSocketAddress(0);
   private volatile boolean opened;
   private volatile boolean closed;
   private volatile boolean tunnel;
   private volatile long heard;
   private long beat;

   public static void registerEvents(EventRegistration var0) {
      var0.registerEvent(ClientVoicechatInitializationEvent.class, var0x -> var0x.setSocketImplementation(new VoiceTunnelClient()));
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         able = Minecraft.getInstance().getConnection();
      }
   }

   public static boolean active() {
      VoiceTunnelClient var0 = current;
      return var0 != null && var0.tunnel && !var0.closed;
   }

   public void open() throws Exception {
      VoiceTunnelPackets.client = VoiceTunnelClient::down;
      DatagramSocket var1 = new DatagramSocket();
      var1.setSoTimeout(500);
      this.socket = var1;
      this.heard = System.currentTimeMillis();
      this.opened = true;
      current = this;
      if (this.closed) {
         var1.close();
      } else {
         Thread var2 = new Thread(() -> this.listen(var1), "FLPV voice UDP");
         var2.setDaemon(true);
         var2.start();
      }
   }

   private void listen(DatagramSocket var1) {
      byte[] var2 = new byte[4096];

      while (!this.closed && !var1.isClosed()) {
         try {
            DatagramPacket var3 = new DatagramPacket(var2, var2.length);
            var1.receive(var3);
            if (var3.getLength() >= var2.length) {
               continue;
            }

            this.heard = System.currentTimeMillis();
            this.queue
               .offer(
                  new VoiceTunnelClient.Packet(
                     Arrays.copyOfRange(var3.getData(), var3.getOffset(), var3.getOffset() + var3.getLength()), var3.getSocketAddress(), this.heard
                  )
               );
         } catch (SocketTimeoutException var7) {
         } catch (Exception var8) {
            if (this.closed || var1.isClosed()) {
               return;
            }

            try {
               Thread.sleep(200L);
            } catch (InterruptedException var6) {
               return;
            }
         }

         try {
            this.watch(System.currentTimeMillis());
         } catch (Throwable var5) {
            FLPV.LOGGER.debug("[Voice] tunnel: {}", var5.toString());
         }
      }
   }

   private void watch(long var1) {
      ClientPacketListener var3 = Minecraft.getInstance().getConnection();
      if (var3 != null && var3 == able) {
         if (!this.tunnel) {
            boolean var4 = var1 - this.heard > 3500L;
            if (!var4 && !FORCED && !remembered(var1)) {
               return;
            }

            this.tunnel = true;
            FLPV.LOGGER
               .info("[Voice] {}", var4 ? "no answer by UDP, the voice goes through the game connection" : "the voice starts through the game connection");
            if (var4) {
               remember(var1);
            }
         }

         if (var1 - this.beat >= 1000L) {
            this.beat = var1;
            up(VoiceTunnelPackets.BEAT);
         }
      }
   }

   private static void up(byte[] var0) {
      ClientPacketListener var1 = Minecraft.getInstance().getConnection();
      if (var1 != null && var1 == able && var0.length <= 2100) {
         Channel var2 = var1.getConnection().channel();
         if (var2 != null && var2.isActive() && var2.isWritable()) {
            var1.getConnection().send(FLPVNetwork.CHANNEL.toVanillaPacket(new VoiceTunnelPackets.Up(var0), NetworkDirection.PLAY_TO_SERVER));
         }
      }
   }

   private static void down(byte[] var0) {
      VoiceTunnelClient var1 = current;
      if (var1 != null && !var1.closed) {
         var1.queue.offer(new VoiceTunnelClient.Packet(var0, var1.server, System.currentTimeMillis()));
      }
   }

   public RawUdpPacket read() throws Exception {
      while (!this.closed) {
         RawUdpPacket var1 = this.queue.poll(500L, TimeUnit.MILLISECONDS);
         if (var1 != null) {
            return var1;
         }
      }

      throw new SocketException("Socket closed");
   }

   public void send(byte[] var1, SocketAddress var2) throws Exception {
      if (!this.closed) {
         this.server = var2;
         if (this.tunnel) {
            up(var1);
         } else {
            DatagramSocket var3 = this.socket;
            if (var3 != null) {
               try {
                  var3.send(new DatagramPacket(var1, var1.length, var2));
               } catch (IOException var5) {
                  if (able == null || able != Minecraft.getInstance().getConnection()) {
                     throw var5;
                  }
               }
            }
         }
      }
   }

   public void close() {
      this.closed = true;
      DatagramSocket var1 = this.socket;
      if (var1 != null) {
         var1.close();
      }
   }

   public boolean isClosed() {
      return !this.opened || this.closed;
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv/voice_tunnel.txt");
   }

   private static synchronized long[] cuts() {
      if (cuts == null) {
         cuts = new long[2];

         try {
            if (Files.exists(file())) {
               String[] var0 = Files.readString(file()).trim().split("\\s+");

               for (int var1 = 0; var1 < 2 && var1 < var0.length; var1++) {
                  cuts[var1] = Long.parseLong(var0[var1]);
               }
            }
         } catch (Exception var2) {
            cuts = new long[2];
         }
      }

      return cuts;
   }

   private static synchronized boolean remembered(long var0) {
      long[] var2 = cuts();
      return var2[0] > 0L && var2[1] > 0L && var0 - var2[0] < 259200000L && var0 - var2[1] < 259200000L;
   }

   private static synchronized void remember(long var0) {
      long[] var2 = cuts();
      var2[0] = var2[1];
      var2[1] = var0;

      try {
         Files.createDirectories(file().getParent());
         Files.writeString(file(), var2[0] + " " + var2[1]);
      } catch (Exception var4) {
         FLPV.LOGGER.debug("[Voice] {}", var4.toString());
      }
   }

   private record Packet(byte[] getData, SocketAddress getSocketAddress, long getTimestamp) implements RawUdpPacket {
   }
}
