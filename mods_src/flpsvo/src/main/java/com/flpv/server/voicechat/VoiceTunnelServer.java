package com.flpv.server.voicechat;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.network.FLPVNetwork;
import com.flpv.voice.VoiceTunnelPackets;
import de.maxhenkel.voicechat.api.RawUdpPacket;
import de.maxhenkel.voicechat.api.VoicechatSocket;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartingEvent;
import io.netty.channel.Channel;
import java.net.BindException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketAddress;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.NetworkDirection;

public final class VoiceTunnelServer implements VoicechatSocket {
   private static final long ALIVE_MS = 5000L;
   private static final int PER_SECOND = 200;
   private static volatile VoiceTunnelServer current;
   private static final Map<UUID, VoiceTunnelServer.Man> IN = new ConcurrentHashMap<>();
   private static final Map<SocketAddress, UUID> CLAIMED = new ConcurrentHashMap<>();
   private static final Map<UUID, SocketAddress> VERIFIED = new ConcurrentHashMap<>();
   private static final Map<SocketAddress, UUID> OWNER = new ConcurrentHashMap<>();
   private final BlockingQueue<RawUdpPacket> queue = new ArrayBlockingQueue<>(4096);
   private volatile DatagramSocket socket;
   private volatile boolean closed;
   private int port = -1;

   public static void registerEvents(EventRegistration var0) {
      var0.registerEvent(VoicechatServerStartingEvent.class, var0x -> {
         VoiceTunnelPackets.server = VoiceTunnelServer::receive;
         var0x.setSocketImplementation(new VoiceTunnelServer());
      });
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && var1.connection != null && current != null) {
         FLPVApps.send(var1, "voice", 1);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      UUID var1 = var0.getEntity().getUUID();
      IN.remove(var1);
      SocketAddress var2 = VERIFIED.remove(var1);
      if (var2 != null) {
         OWNER.remove(var2);
         CLAIMED.remove(var2);
      }
   }

   private static void receive(ServerPlayer var0, byte[] var1) {
      VoiceTunnelServer var2 = current;
      if (var2 != null && var0.connection != null) {
         UUID var3 = var0.getUUID();
         long var4 = System.currentTimeMillis();
         Connection var6 = var0.connection.connection;
         VoiceTunnelServer.Man var7 = IN.get(var3);
         if (var7 == null || var7.connection != var6) {
            IN.put(var3, var7 = new VoiceTunnelServer.Man(var6));
            FLPV.LOGGER.info("[Voice] {}: the voice goes through the game connection now", var0.getGameProfile().getName());
         }

         if (var4 / 1000L != var7.second) {
            var7.second = var4 / 1000L;
            var7.count = 0;
         }

         if (++var7.count <= 200) {
            var7.last = var4;
            if (var1.length != 0 && var3.equals(sender(var1, var1.length))) {
               SocketAddress var8 = VERIFIED.get(var3);
               var2.queue.offer(new VoiceTunnelServer.Packet(var1, (SocketAddress)(var8 != null ? var8 : new VoiceTunnelServer.TunnelAddress(var3)), var4));
            }
         }
      }
   }

   private static UUID sender(byte[] var0, int var1) {
      if (var1 >= 18 && var0[0] == -1) {
         ByteBuffer var2 = ByteBuffer.wrap(var0, 1, 16);
         return new UUID(var2.getLong(), var2.getLong());
      } else {
         return null;
      }
   }

   public void open(int var1, String var2) throws Exception {
      this.port = var1;

      try {
         InetAddress var3 = var2 != null && !var2.isEmpty() ? InetAddress.getByName(var2) : null;

         try {
            this.socket = new DatagramSocket(var1, var3);
         } catch (BindException var5) {
            if (var3 == null) {
               throw var5;
            }

            FLPV.LOGGER.error("[Voice] could not bind to '{}', the wildcard address is taken", var2);
            this.socket = new DatagramSocket(var1);
         }
      } catch (Exception var6) {
         FLPV.LOGGER.error("[Voice] UDP port {} is not available, the voice goes only through the game connection", var1, var6);
      }

      current = this;
      DatagramSocket var7 = this.socket;
      if (var7 != null) {
         this.port = var7.getLocalPort();
         Thread var4 = new Thread(() -> this.listen(var7), "FLPV voice UDP");
         var4.setDaemon(true);
         var4.start();
      }
   }

   private void listen(DatagramSocket var1) {
      byte[] var2 = new byte[4096];

      while (!this.closed && !var1.isClosed()) {
         try {
            DatagramPacket var3 = new DatagramPacket(var2, var2.length);
            var1.receive(var3);
            if (var3.getLength() < var2.length) {
               byte[] var4 = Arrays.copyOfRange(var3.getData(), var3.getOffset(), var3.getOffset() + var3.getLength());
               SocketAddress var5 = var3.getSocketAddress();
               if (!OWNER.containsKey(var5)) {
                  UUID var6 = sender(var4, var4.length);
                  if (var6 != null) {
                     if (CLAIMED.size() > 2048) {
                        CLAIMED.clear();
                     }

                     CLAIMED.put(var5, var6);
                  }
               }

               this.queue.offer(new VoiceTunnelServer.Packet(var4, var5, System.currentTimeMillis()));
            }
         } catch (Exception var7) {
            if (this.closed || var1.isClosed()) {
               return;
            }
         }
      }
   }

   public RawUdpPacket read() throws Exception {
      while (!this.closed) {
         RawUdpPacket var1 = this.queue.poll(1L, TimeUnit.SECONDS);
         if (var1 != null) {
            return var1;
         }
      }

      throw new SocketException("Socket closed");
   }

   public void send(byte[] var1, SocketAddress var2) throws Exception {
      if (!this.closed) {
         UUID var3 = var2 instanceof VoiceTunnelServer.TunnelAddress var4 ? var4.id : OWNER.get(var2);
         if (var3 == null) {
            var3 = CLAIMED.remove(var2);
            if (var3 != null) {
               SocketAddress var6 = VERIFIED.put(var3, var2);
               if (var6 != null && !var6.equals(var2)) {
                  OWNER.remove(var6);
               }

               if (OWNER.size() > 1024) {
                  OWNER.clear();
               }

               OWNER.put(var2, var3);
            }
         }

         VoiceTunnelServer.Man var7 = var3 == null ? null : IN.get(var3);
         if (var7 != null && System.currentTimeMillis() - var7.last < 5000L) {
            Channel var8 = var7.connection.channel();
            if (var8 != null && var8.isActive() && var8.isWritable()) {
               var7.connection.send(FLPVNetwork.CHANNEL.toVanillaPacket(new VoiceTunnelPackets.Down(var1), NetworkDirection.PLAY_TO_CLIENT));
            }
         } else {
            DatagramSocket var5 = this.socket;
            if (!(var2 instanceof VoiceTunnelServer.TunnelAddress) && var5 != null && !var5.isClosed()) {
               var5.send(new DatagramPacket(var1, var1.length, var2));
            }
         }
      }
   }

   public int getLocalPort() {
      return this.port;
   }

   public void close() {
      this.closed = true;
      if (current == this) {
         current = null;
      }

      DatagramSocket var1 = this.socket;
      if (var1 != null) {
         var1.close();
      }
   }

   public boolean isClosed() {
      return this.closed;
   }

   private static final class Man {
      final Connection connection;
      volatile long last;
      long second;
      int count;

      private Man(Connection var1) {
         this.connection = var1;
      }
   }

   private record Packet(byte[] getData, SocketAddress getSocketAddress, long getTimestamp) implements RawUdpPacket {
   }

   private static final class TunnelAddress extends SocketAddress {
      private static final long serialVersionUID = 1L;
      private final UUID id;

      private TunnelAddress(UUID var1) {
         this.id = var1;
      }

      @Override
      public boolean equals(Object var1) {
         return var1 instanceof VoiceTunnelServer.TunnelAddress var2 && var2.id.equals(this.id);
      }

      @Override
      public int hashCode() {
         return this.id.hashCode();
      }

      @Override
      public String toString() {
         return "tunnel/" + this.id;
      }
   }
}
