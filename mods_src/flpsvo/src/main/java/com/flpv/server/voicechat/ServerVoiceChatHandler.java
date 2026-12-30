package com.flpv.server.voicechat;

import com.flpv.FLPVSoundEvents;
import com.flpv.WalkieTalkieUtil;
import com.flpv.WalkieTalkieVoiceChatPlugin;
import com.flpv.block.entity.SpeakerBlockEntity;
import com.flpv.compat.voicechat.RadioVoiceFx;
import com.flpv.config.WalkieTalkieConfig;
import com.flpv.config.WalkieTalkieFrequencyManager;
import com.flpv.data.FLPVTeam;
import com.flpv.item.WalkieTalkieItem;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVUpdateSenderDistancePacket;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVIgnore;
import com.flpv.server.FLPVTeams;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VolumeCategory;
import de.maxhenkel.voicechat.api.audiochannel.EntityAudioChannel;
import de.maxhenkel.voicechat.api.events.CreateGroupEvent;
import de.maxhenkel.voicechat.api.events.EntitySoundPacketEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.JoinGroupEvent;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.events.SoundPacketEvent;
import de.maxhenkel.voicechat.api.events.StaticSoundPacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import de.maxhenkel.voicechat.api.packets.StaticSoundPacket;
import de.maxhenkel.voicechat.api.packets.StaticSoundPacket.Builder;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class ServerVoiceChatHandler {
   public static final ConcurrentHashMap<UUID, Long> LAST_MIC_PACKET = new ConcurrentHashMap<>();
   public static final ConcurrentHashMap<UUID, Set<UUID>> ACTIVE_RECEIVERS = new ConcurrentHashMap<>();
   public static final ConcurrentHashMap<UUID, Set<GlobalPos>> ACTIVE_SPEAKERS = new ConcurrentHashMap<>();
   public static final ConcurrentHashMap<UUID, Long> LAST_DISTANCE_UPDATE_TIME = new ConcurrentHashMap<>();
   public static final ConcurrentHashMap<UUID, EntityAudioChannel> LEAK_CHANNELS = new ConcurrentHashMap<>();

   private ServerVoiceChatHandler() {
   }

   public static void registerEvents(EventRegistration var0, WalkieTalkieVoiceChatPlugin var1) {
      VoiceTunnelServer.registerEvents(var0);
      var0.registerEvent(MicrophonePacketEvent.class, ServerVoiceChatHandler::onMicPacket);
      var0.registerEvent(VoicechatServerStartedEvent.class, ServerVoiceChatHandler::onServerStarted);
      var0.registerEvent(CreateGroupEvent.class, ServerVoiceChatHandler::onCreateGroup);
      var0.registerEvent(JoinGroupEvent.class, ServerVoiceChatHandler::onJoinGroup);
      var0.registerEvent(PlayerDisconnectedEvent.class, ServerVoiceChatHandler::onPlayerDisconnected);
      var0.registerEvent(EntitySoundPacketEvent.class, ServerVoiceChatHandler::onVoiceNear);
      var0.registerEvent(StaticSoundPacketEvent.class, ServerVoiceChatHandler::onVoiceNear);
   }

   private static void onVoiceNear(SoundPacketEvent<?> var0) {
      VoicechatConnection var1 = var0.getSenderConnection();
      VoicechatConnection var2 = var0.getReceiverConnection();
      if (var1 != null && var2 != null && var1.getPlayer() != null && var2.getPlayer() != null) {
         if (FLPVIgnore.hides(var2.getPlayer().getUuid(), var1.getPlayer().getUuid())) {
            var0.cancel();
         }
      }
   }

   private static void onPlayerDisconnected(PlayerDisconnectedEvent var0) {
      LEAK_CHANNELS.remove(var0.getPlayerUuid());
   }

   private static void onCreateGroup(CreateGroupEvent var0) {
      var0.cancel();
   }

   private static void onJoinGroup(JoinGroupEvent var0) {
      var0.getConnection().setGroup(null);
   }

   private static void onServerStarted(VoicechatServerStartedEvent var0) {
      WalkieTalkieVoiceChatPlugin.api = var0.getVoicechat();
      VolumeCategory var1 = WalkieTalkieVoiceChatPlugin.api
         .volumeCategoryBuilder()
         .setId("speakers")
         .setName("Speakers")
         .setDescription("The volume of all speakers")
         .setIcon(getIcon("assets/flpv/textures/block/speaker.png"))
         .build();
      WalkieTalkieVoiceChatPlugin.api.registerVolumeCategory(var1);
   }

   @Nullable
   private static int[][] getIcon(String var0) {
      try {
         Enumeration var1 = ServerVoiceChatHandler.class.getClassLoader().getResources(var0);

         while (var1.hasMoreElements()) {
            BufferedImage var2 = ImageIO.read(((URL)var1.nextElement()).openStream());
            if (var2.getWidth() == 16 && var2.getHeight() == 16) {
               int[][] var3 = new int[16][16];

               for (int var4 = 0; var4 < var2.getWidth(); var4++) {
                  for (int var5 = 0; var5 < var2.getHeight(); var5++) {
                     var3[var4][var5] = var2.getRGB(var4, var5);
                  }
               }

               return var3;
            }
         }
      } catch (Exception var6) {
         var6.printStackTrace();
      }

      return null;
   }

   private static void onMicPacket(MicrophonePacketEvent var0) {
      if (WalkieTalkieVoiceChatPlugin.api != null && !var0.isCancelled()) {
         VoicechatConnection var1 = var0.getSenderConnection();
         if (var1 != null) {
            if (var1.getPlayer().getPlayer() instanceof Player var2) {
               ItemStack var27 = WalkieTalkieUtil.getWalkieTalkieInHand(var2);
               if (var27 != null) {
                  if (isWalkieTalkieActivate(var27)) {
                     if (!isWalkieTalkieMute(var27)) {
                        double var4 = getFrequency(var27, var2);
                        UUID var6 = var2.getUUID();
                        long var7 = System.currentTimeMillis();
                        Long var9 = LAST_MIC_PACKET.get(var6);
                        boolean var10 = var9 == null || var7 - var9 > 600L;
                        LAST_MIC_PACKET.put(var6, var7);
                        Long var11 = LAST_DISTANCE_UPDATE_TIME.get(var6);
                        boolean var12 = var11 == null || var7 - var11 > 500L;
                        if (var12) {
                           LAST_DISTANCE_UPDATE_TIME.put(var6, var7);
                        }

                        HashSet<UUID> var13 = new HashSet<>();
                        HashSet<GlobalPos> var14 = new HashSet<>();

                        for (SpeakerBlockEntity var17 : SpeakerBlockEntity.getSpeakersActivatedInRange(var4, var2.level(), var2.position(), getRange(var27))) {
                           var17.playSound(WalkieTalkieVoiceChatPlugin.api, var0);
                           if (var17.getLevel() != null) {
                              var14.add(GlobalPos.of(var17.getLevel().dimension(), var17.getBlockPos()));
                              if (var12) {
                                 double var18 = var2.position().distanceTo(Vec3.atCenterOf(var17.getBlockPos()));
                                 FLPVUpdateSenderDistancePacket var20 = new FLPVUpdateSenderDistancePacket(var17.getChannelId(), var18);

                                 for (Player var22 : var2.level().players()) {
                                    if (var22 instanceof ServerPlayer var23) {
                                       FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var23), var20);
                                    }
                                 }
                              }
                           }
                        }

                        if (var2.getServer() != null) {
                           for (ServerPlayer var30 : var2.getServer().getPlayerList().getPlayers()) {
                              if (!var30.getUUID().equals(var2.getUUID())
                                 && !FLPVIgnore.hides(var30.getUUID(), var6)
                                 && (WalkieTalkieConfig.crossDimensionsEnabled || var30.level().dimension().equals(var2.level().dimension()))) {
                                 ItemStack var32 = WalkieTalkieUtil.getWalkieTalkieActivated(var30);
                                 if (var32 != null) {
                                    int var19 = getRange(var32);
                                    double var36 = getFrequency(var32, var30);
                                    if (canBroadcastToReceiver(var2, var30, var19)
                                       && !(Math.abs(var36 - var4) > 1.0E-5)
                                       && (var30.level() != var2.level() || !(var30.distanceToSqr(var2) < proximitySq()))) {
                                       var13.add(var30.getUUID());
                                    }
                                 }
                              }
                           }

                           HashSet var29 = new HashSet(var13);
                           byte[] var31 = ((MicrophonePacket)var0.getPacket()).getOpusEncodedData();
                           byte[][] var33 = var31.length == 0 ? RadioVoiceFx.tail(var6) : RadioVoiceFx.process(WalkieTalkieVoiceChatPlugin.api, var6, var31);
                           if (var33 == null) {
                              var33 = new byte[][]{var31};
                           } else if (var31.length == 0) {
                              byte[][] var34 = Arrays.copyOf(var33, var33.length + 1);
                              var34[var33.length] = var31;
                              var33 = var34;
                           }

                           for (UUID var37 : var13) {
                              ServerPlayer var38 = var2.getServer().getPlayerList().getPlayer(var37);
                              if (var38 != null) {
                                 VoicechatConnection var39 = WalkieTalkieVoiceChatPlugin.api.getConnectionOf(var37);
                                 if (var39 != null) {
                                    for (byte[] var26 : var33) {
                                       WalkieTalkieVoiceChatPlugin.api
                                          .sendStaticSoundPacketTo(
                                             var39,
                                             var26 == var31
                                                ? (StaticSoundPacket)((MicrophonePacket)var0.getPacket()).staticSoundPacketBuilder().build()
                                                : (StaticSoundPacket)((Builder)((MicrophonePacket)var0.getPacket())
                                                      .staticSoundPacketBuilder()
                                                      .opusEncodedData(var26))
                                                   .build()
                                          );
                                    }

                                    if (var12) {
                                       double var41 = var2.position().distanceTo(var38.position());
                                       FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var38), new FLPVUpdateSenderDistancePacket(var6, var41));
                                    }

                                    EntityAudioChannel var42 = LEAK_CHANNELS.get(var37);
                                    if (var42 == null || var42.isClosed()) {
                                       var42 = WalkieTalkieVoiceChatPlugin.api.createEntityAudioChannel(UUID.randomUUID(), var39.getPlayer());
                                       if (var42 != null) {
                                          var42.setDistance(8.0F);
                                          LEAK_CHANNELS.put(var37, var42);
                                       }
                                    }

                                    if (var42 != null) {
                                       var42.setFilter(
                                          var3 -> !var3.getUuid().equals(var37)
                                             && !var3.getUuid().equals(var6)
                                             && !var29.contains(var3.getUuid())
                                             && !FLPVIgnore.hides(var3.getUuid(), var6)
                                       );
                                       var42.send(((MicrophonePacket)var0.getPacket()).getOpusEncodedData());
                                    }
                                 }
                              }
                           }

                           ACTIVE_RECEIVERS.put(var6, var13);
                           ACTIVE_SPEAKERS.put(var6, var14);
                           if (var10) {
                              var2.getServer()
                                 .execute(
                                    () -> {
                                       WalkieTalkieUtil.playLocalWalkieTalkieSound(
                                          var2.level(),
                                          var2.getX(),
                                          var2.getY(),
                                          var2.getZ(),
                                          (SoundEvent)FLPVSoundEvents.ON_SOUND_EVENT.get(),
                                          SoundSource.PLAYERS,
                                          0.5F,
                                          1.0F
                                       );

                                       for (UUID var4x : var13) {
                                          ServerPlayer var5 = var2.getServer().getPlayerList().getPlayer(var4x);
                                          if (var5 != null) {
                                             WalkieTalkieUtil.playWalkieTalkieSoundToPlayer(
                                                var5, (SoundEvent)FLPVSoundEvents.ON_SOUND_EVENT.get(), SoundSource.PLAYERS, 0.5F, 1.0F
                                             );
                                          }
                                       }

                                       for (GlobalPos var8 : var14) {
                                          ServerLevel var9x = var2.getServer().getLevel(var8.dimension());
                                          if (var9x != null) {
                                             BlockPos var6x = var8.pos();
                                             WalkieTalkieUtil.playLocalWalkieTalkieSound(
                                                var9x,
                                                var6x.getX() + 0.5,
                                                var6x.getY() + 0.5,
                                                var6x.getZ() + 0.5,
                                                (SoundEvent)FLPVSoundEvents.ON_SOUND_EVENT.get(),
                                                SoundSource.RECORDS,
                                                0.5F,
                                                1.0F
                                             );
                                          }
                                       }
                                    }
                                 );
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static double proximitySq() {
      double var0 = 48.0;

      try {
         if (WalkieTalkieVoiceChatPlugin.api != null) {
            var0 = WalkieTalkieVoiceChatPlugin.api.getVoiceChatDistance();
         }
      } catch (Throwable var3) {
      }

      return var0 * var0;
   }

   private static double getFrequency(ItemStack var0, Player var1) {
      if (var0.hasTag() && var0.getTag() != null) {
         double var2 = var0.getTag().getDouble("walkietalkie.frequency");
         if (var2 > 0.0) {
            return var2;
         }
      }

      FLPVOrgs.Org var4 = FLPVOrgs.of(var1.getUUID());
      if (var4 != null && var4.isPmc()) {
         return WalkieTalkieFrequencyManager.getPmcFrequency(var4.id);
      } else {
         FLPVTeam var3 = FLPVTeams.teamOf(var1.getUUID());
         return WalkieTalkieFrequencyManager.getTeamFrequency(var3);
      }
   }

   private static int getRange(ItemStack var0) {
      WalkieTalkieItem var1 = (WalkieTalkieItem)Objects.requireNonNull(var0.getItem());
      return var1.getRange();
   }

   private static boolean isWalkieTalkieActivate(ItemStack var0) {
      return Objects.requireNonNull(var0.getTag()).getBoolean("walkietalkie.activate");
   }

   private static boolean isWalkieTalkieMute(ItemStack var0) {
      return Objects.requireNonNull(var0.getTag()).getBoolean("walkietalkie.mute");
   }

   private static boolean canBroadcastToReceiver(Player var0, Player var1, int var2) {
      Level var3 = var0.level();
      Level var4 = var1.level();
      return WalkieTalkieUtil.canBroadcastToReceiver(var3, var4, var0.position(), var1.position(), var2);
   }

   public static boolean canReceiveTransmission(ServerPlayer var0, ServerPlayer var1) {
      ItemStack var2 = WalkieTalkieUtil.getWalkieTalkieInHand(var0);
      if (var2 != null && isWalkieTalkieActivate(var2) && !isWalkieTalkieMute(var2)) {
         if (!WalkieTalkieConfig.crossDimensionsEnabled && !var1.level().dimension().equals(var0.level().dimension())) {
            return false;
         } else {
            ItemStack var3 = WalkieTalkieUtil.getWalkieTalkieActivated(var1);
            if (var3 == null) {
               return false;
            } else {
               int var4 = getRange(var3);
               if (!canBroadcastToReceiver(var0, var1, var4)) {
                  return false;
               } else {
                  double var5 = getFrequency(var2, var0);
                  double var7 = getFrequency(var3, var1);
                  return Math.abs(var7 - var5) <= 1.0E-5;
               }
            }
         }
      } else {
         return false;
      }
   }
}
