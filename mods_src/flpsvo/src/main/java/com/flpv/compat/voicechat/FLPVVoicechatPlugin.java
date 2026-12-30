package com.flpv.compat.voicechat;

import com.flpv.FLPV;
import com.flpv.WalkieTalkieVoiceChatPlugin;
import com.flpv.client.FLPVKeyMappings;
import com.flpv.server.FLPVRadio;
import com.flpv.server.moderation.FLPVModeration;
import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.ServerLevel;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatClientApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent.StaticSound;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLEnvironment;

@ForgeVoicechatPlugin
public class FLPVVoicechatPlugin implements VoicechatPlugin {
   public static final String PLUGIN_ID = "flpv";
   private static VoicechatServerApi serverApi;
   private static VoicechatClientApi clientApi;
   private static VoicechatApi anyApi;
   private static final Map<UUID, RadioMode> activeRadioModes = new ConcurrentHashMap<>();
   private static final Map<UUID, RadioMode> remoteTalkerModes = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> lastSpokeTimes = new ConcurrentHashMap<>();
   private static final Set<UUID> activeRemoteRadioTalkers = ConcurrentHashMap.newKeySet();
   private static final Map<String, StaticAudioChannel> RADIO_AUDIO_CHANNELS = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> HEARD_STATIC = new ConcurrentHashMap<>();

   public static VoicechatApi anyApi() {
      return anyApi;
   }

   public String getPluginId() {
      return "flpv";
   }

   public void initialize(VoicechatApi var1) {
      anyApi = var1;
      if (var1 instanceof VoicechatServerApi var2) {
         serverApi = var2;
         WalkieTalkieVoiceChatPlugin.api = var2;
      }

      if (var1 instanceof VoicechatClientApi var3) {
         clientApi = var3;
      }
   }

   public void registerEvents(EventRegistration var1) {
      var1.registerEvent(MicrophonePacketEvent.class, FLPVVoicechatPlugin::onMicrophoneMuted, 1000);
      var1.registerEvent(MicrophonePacketEvent.class, this::onMicrophone);
      var1.registerEvent(StaticSound.class, this::onClientReceiveSound);
      var1.registerEvent(PlayerDisconnectedEvent.class, var0 -> {
         clearSenderChannels(var0.getPlayerUuid());
         RadioVoiceFx.forget(var0.getPlayerUuid());
         activeRadioModes.remove(var0.getPlayerUuid());
         FLPVRadio.forget(var0.getPlayerUuid());
      });

      try {
         if (FMLEnvironment.dist.isClient()) {
            Class.forName("com.flpv.client.voicechat.VoiceTunnelClient").getMethod("registerEvents", EventRegistration.class).invoke(null, var1);
         }
      } catch (Throwable var5) {
         FLPV.LOGGER.error("Failed to register the voice socket of the client", var5);
      }

      try {
         try {
            Class.forName("com.flpv.server.ServerInit", false, FLPVVoicechatPlugin.class.getClassLoader());
         } catch (ClassNotFoundException var3) {
            return;
         }

         Class var2 = Class.forName("com.flpv.server.voicechat.ServerVoiceChatHandler");
         var2.getMethod("registerEvents", EventRegistration.class, WalkieTalkieVoiceChatPlugin.class).invoke(null, var1, null);
      } catch (Throwable var4) {
         FLPV.LOGGER.error("Failed to register ServerVoiceChatHandler events", var4);
      }
   }

   public static void clearSenderChannels(UUID var0) {
      if (var0 != null) {
         RADIO_AUDIO_CHANNELS.entrySet().removeIf(var1 -> var1.getKey().startsWith(var0.toString() + "_"));
      }
   }

   public static Set<UUID> getActiveRemoteTalkers() {
      return activeRemoteRadioTalkers;
   }

   public static void setRadioTalking(UUID var0, RadioMode var1, boolean var2) {
      if (var0 != null) {
         if (var2) {
            activeRemoteRadioTalkers.add(var0);
            remoteTalkerModes.put(var0, var1 != null ? var1 : RadioMode.SQUAD);
            lastSpokeTimes.put(var0, System.currentTimeMillis());
         } else {
            activeRemoteRadioTalkers.remove(var0);
            remoteTalkerModes.remove(var0);
            lastSpokeTimes.remove(var0);
         }
      }
   }

   public static void setRadioTalking(UUID var0, boolean var1) {
      setRadioTalking(var0, RadioMode.SQUAD, var1);
   }

   public static void clearRemoteTalkers(RadioMode var0) {
      for (Entry var2 : new ArrayList<>(remoteTalkerModes.entrySet())) {
         if (var2.getValue() == var0) {
            activeRemoteRadioTalkers.remove(var2.getKey());
            remoteTalkerModes.remove(var2.getKey());
            lastSpokeTimes.remove(var2.getKey());
         }
      }
   }

   public static RadioMode getRemoteRadioMode(UUID var0) {
      return remoteTalkerModes.getOrDefault(var0, RadioMode.SQUAD);
   }

   public static void setServerRadioState(UUID var0, RadioMode var1) {
      if (var1 == RadioMode.NONE) {
         activeRadioModes.remove(var0);
         clearSenderChannels(var0);
      } else {
         activeRadioModes.put(var0, var1);
      }
   }

   public static RadioMode getServerRadioState(UUID var0) {
      return activeRadioModes.getOrDefault(var0, RadioMode.NONE);
   }

   public static boolean isTalking(@Nullable UUID var0) {
      if (clientApi == null) {
         return false;
      } else {
         try {
            for (Method var4 : clientApi.getClass().getMethods()) {
               if (var4.getName().equals("isTalking")) {
                  if (var4.getParameterCount() == 1) {
                     return (Boolean)var4.invoke(clientApi, var0);
                  }

                  if (var4.getParameterCount() == 0 && var0 == null) {
                     return (Boolean)var4.invoke(clientApi);
                  }
               }
            }
         } catch (Throwable var5) {
         }

         return false;
      }
   }

   public static float getTalkingAlpha(@Nullable UUID var0) {
      if (var0 == null) {
         return 0.0F;
      } else {
         boolean var1 = false;

         try {
            Minecraft var2 = Minecraft.getInstance();
            if (var2.player != null
               && var2.player.getUUID().equals(var0)
               && (FLPVKeyMappings.isSquadRadioPressed() || FLPVKeyMappings.isCommanderRadioPressed())) {
               var1 = true;
            }
         } catch (Throwable var5) {
         }

         if (!var1 && !activeRemoteRadioTalkers.contains(var0) && !isTalking(var0)) {
            Long var6 = lastSpokeTimes.get(var0);
            if (var6 == null) {
               return 0.0F;
            } else {
               long var3 = System.currentTimeMillis() - var6;
               return var3 < 200L ? 1.0F - (float)var3 / 200.0F : 0.0F;
            }
         } else {
            lastSpokeTimes.put(var0, System.currentTimeMillis());
            return 1.0F;
         }
      }
   }

   private static void onMicrophoneMuted(MicrophonePacketEvent var0) {
      VoicechatConnection var1 = var0.getSenderConnection();
      if (var1 != null && var1.getPlayer() != null) {
         if (FLPVModeration.voiceMuted(var1.getPlayer().getUuid())) {
            var0.cancel();
            if (var1.getPlayer().getPlayer() instanceof ServerPlayer var2) {
               FLPVModeration.onVoiceBlocked(var2);
            }
         }
      }
   }

   private void onMicrophone(MicrophonePacketEvent var1) {
      if (serverApi != null && !var1.isCancelled()) {
         VoicechatConnection var2 = var1.getSenderConnection();
         if (var2 != null && var2.getPlayer() != null) {
            if (var2.getPlayer().getPlayer() instanceof ServerPlayer var4) {
               RadioMode var5 = getServerRadioState(var4.getUUID());
               if (var5 != RadioMode.NONE) {
                  var1.cancel();
                  byte[] var6 = ((MicrophonePacket)var1.getPacket()).getOpusEncodedData();
                  byte[][] var7 = var6.length == 0 ? RadioVoiceFx.tail(var4.getUUID()) : RadioVoiceFx.process(serverApi, var4.getUUID(), var6);
                  if (var7 == null) {
                     var7 = new byte[][]{var6};
                  } else if (var6.length == 0) {
                     byte[][] var8 = Arrays.copyOf(var7, var7.length + 1);
                     var8[var7.length] = var6;
                     var7 = var8;
                  }

                  if (FLPVRadio.canSpeak(var4, var5)) {
                     Set<UUID> var18 = FLPVRadio.receivers(var4, var5);
                     var18.remove(var4.getUUID());

                     for (UUID var10 : var18) {
                        VoicechatConnection var11 = serverApi.getConnectionOf(var10);
                        if (var11 != null) {
                           String var12 = var4.getUUID() + "_" + var10;
                           StaticAudioChannel var13 = RADIO_AUDIO_CHANNELS.get(var12);
                           if (var13 == null || var13.isClosed()) {
                              ServerLevel var14 = serverApi.fromServerLevel(var4.serverLevel());
                              var13 = serverApi.createStaticAudioChannel(UUID.randomUUID(), var14, var11);
                              if (var13 != null) {
                                 RADIO_AUDIO_CHANNELS.put(var12, var13);
                              }
                           }

                           if (var13 != null) {
                              for (byte[] var17 : var7) {
                                 var13.send(var17);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void onClientReceiveSound(StaticSound var1) {
      if (var1.getId() != null) {
         lastSpokeTimes.put(var1.getId(), System.currentTimeMillis());
         HEARD_STATIC.put(var1.getId(), System.currentTimeMillis());
      }
   }

   public static List<UUID> heardStaticWithin(long var0) {
      long var2 = System.currentTimeMillis();
      HEARD_STATIC.values().removeIf(var2x -> var2 - var2x > 5000L);
      ArrayList var4 = new ArrayList();

      for (Entry var6 : HEARD_STATIC.entrySet()) {
         if (var2 - (Long)var6.getValue() <= var0) {
            var4.add((UUID)var6.getKey());
         }
      }

      return var4;
   }
}
