package com.fullfud.fullfud.core.network;

import com.fullfud.fullfud.core.network.packet.CameraDroneControlPacket;
import com.fullfud.fullfud.core.network.packet.DroneAudioLoopPacket;
import com.fullfud.fullfud.core.network.packet.DroneAudioOneShotPacket;
import com.fullfud.fullfud.core.network.packet.DroneExplosionPacket;
import com.fullfud.fullfud.core.network.packet.Fp5GhostUpdatePacket;
import com.fullfud.fullfud.core.network.packet.Fp5LaunchPacket;
import com.fullfud.fullfud.core.network.packet.Fp5TargetPacket;
import com.fullfud.fullfud.core.network.packet.FpvControlPacket;
import com.fullfud.fullfud.core.network.packet.FpvReleasePacket;
import com.fullfud.fullfud.core.network.packet.OpenFpvConfiguratorPacket;
import com.fullfud.fullfud.core.network.packet.QmpManpadStatePacket;
import com.fullfud.fullfud.core.network.packet.ShahedControlPacket;
import com.fullfud.fullfud.core.network.packet.ShahedGhostUpdatePacket;
import com.fullfud.fullfud.core.network.packet.ShahedLinkPacket;
import com.fullfud.fullfud.core.network.packet.ShahedStatusPacket;
import com.fullfud.fullfud.core.network.packet.ShahedStrikeOpenPacket;
import com.fullfud.fullfud.core.network.packet.ShahedStrikePacket;
import com.fullfud.fullfud.core.network.packet.UpdateFpvDroneConfigPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class FullfudNetwork {
   private static final String PROTOCOL_VERSION = "18";
   private static SimpleChannel channel;
   private static int packetId = 0;

   private FullfudNetwork() {
   }

   public static void init() {
      if (channel == null) {
         channel = NetworkRegistry.newSimpleChannel(new ResourceLocation("fullfud", "main"), () -> "18", "18"::equals, "18"::equals);
         registerPackets();
      }
   }

   public static SimpleChannel getChannel() {
      if (channel == null) {
         throw new IllegalStateException("Network channel accessed before initialization");
      } else {
         return channel;
      }
   }

   private static void registerPackets() {
      channel.registerMessage(nextId(), ShahedControlPacket.class, ShahedControlPacket::encode, ShahedControlPacket::decode, ShahedControlPacket::handle);
      channel.registerMessage(nextId(), ShahedStatusPacket.class, ShahedStatusPacket::encode, ShahedStatusPacket::decode, ShahedStatusPacket::handle);
      channel.registerMessage(
         nextId(), ShahedGhostUpdatePacket.class, ShahedGhostUpdatePacket::encode, ShahedGhostUpdatePacket::decode, ShahedGhostUpdatePacket::handle
      );
      channel.registerMessage(nextId(), ShahedLinkPacket.class, ShahedLinkPacket::encode, ShahedLinkPacket::decode, ShahedLinkPacket::handle);
      channel.registerMessage(nextId(), Fp5LaunchPacket.class, Fp5LaunchPacket::encode, Fp5LaunchPacket::decode, Fp5LaunchPacket::handle);
      channel.registerMessage(nextId(), Fp5TargetPacket.class, Fp5TargetPacket::encode, Fp5TargetPacket::decode, Fp5TargetPacket::handle);
      channel.registerMessage(nextId(), Fp5GhostUpdatePacket.class, Fp5GhostUpdatePacket::encode, Fp5GhostUpdatePacket::decode, Fp5GhostUpdatePacket::handle);
      channel.registerMessage(nextId(), FpvControlPacket.class, FpvControlPacket::encode, FpvControlPacket::decode, FpvControlPacket::handle);
      channel.registerMessage(nextId(), FpvReleasePacket.class, FpvReleasePacket::encode, FpvReleasePacket::decode, FpvReleasePacket::handle);
      channel.registerMessage(
         nextId(), OpenFpvConfiguratorPacket.class, OpenFpvConfiguratorPacket::encode, OpenFpvConfiguratorPacket::decode, OpenFpvConfiguratorPacket::handle
      );
      channel.registerMessage(
         nextId(), UpdateFpvDroneConfigPacket.class, UpdateFpvDroneConfigPacket::encode, UpdateFpvDroneConfigPacket::decode, UpdateFpvDroneConfigPacket::handle
      );
      channel.registerMessage(nextId(), DroneAudioLoopPacket.class, DroneAudioLoopPacket::encode, DroneAudioLoopPacket::decode, DroneAudioLoopPacket::handle);
      channel.registerMessage(
         nextId(), DroneAudioOneShotPacket.class, DroneAudioOneShotPacket::encode, DroneAudioOneShotPacket::decode, DroneAudioOneShotPacket::handle
      );
      channel.registerMessage(nextId(), DroneExplosionPacket.class, DroneExplosionPacket::encode, DroneExplosionPacket::decode, DroneExplosionPacket::handle);
      channel.registerMessage(nextId(), QmpManpadStatePacket.class, QmpManpadStatePacket::encode, QmpManpadStatePacket::decode, QmpManpadStatePacket::handle);
      channel.registerMessage(
         nextId(), CameraDroneControlPacket.class, CameraDroneControlPacket::encode, CameraDroneControlPacket::decode, CameraDroneControlPacket::handle
      );
      channel.registerMessage(nextId(), ShahedStrikePacket.class, ShahedStrikePacket::encode, ShahedStrikePacket::decode, ShahedStrikePacket::handle);
      channel.registerMessage(
         nextId(), ShahedStrikeOpenPacket.class, ShahedStrikeOpenPacket::encode, ShahedStrikeOpenPacket::decode, ShahedStrikeOpenPacket::handle
      );
   }

   private static int nextId() {
      return packetId++;
   }
}
