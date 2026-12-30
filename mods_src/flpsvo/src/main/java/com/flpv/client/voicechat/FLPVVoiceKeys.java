package com.flpv.client.voicechat;

import com.flpv.FLPV;
import com.flpv.client.setup.FirstSetup;
import com.flpv.client.setup.SvcBridge;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class FLPVVoiceKeys {
   private static final Set<String> TOGGLES = Set.of("key.disable_voice_chat", "key.mute_microphone", "key.hide_icons", "key.voice_chat_group");
   private static boolean keysFreed;
   private static boolean stateFixed;
   private static boolean talkChecked;
   private static boolean tellKey;

   private FLPVVoiceKeys() {
   }

   public static void tick(Minecraft var0) {
      if (var0 != null && var0.options != null) {
         if (!keysFreed) {
            keysFreed = true;
            freeKeys(var0);
         }

         if (var0.player == null) {
            talkChecked = false;
            stateFixed = false;
         } else {
            if (!talkChecked) {
               talkChecked = true;
               talkKey(var0);
            }

            if (tellKey && var0.screen == null && var0.player.tickCount > 100 && FirstSetup.done()) {
               tellKey = false;
               KeyMapping var1 = SvcBridge.pttKey();
               if (var1 != null && !var1.isUnbound()) {
                  var0.player
                     .displayClientMessage(
                        Component.literal(
                           "§eГолос рядом: держите §f" + var1.getTranslatedKeyMessage().getString() + "§e. Сменить клавишу: §fEsc › Настройки › Настройки FrontPole"
                        ),
                        false
                     );
               }
            }

            if (!stateFixed && var0.player.tickCount > 40) {
               stateFixed = true;
               switchOn();
            }
         }
      }
   }

   private static void talkKey(Minecraft var0) {
      if (SvcBridge.present() && SvcBridge.pushToTalk()) {
         KeyMapping var1 = SvcBridge.pttKey();
         if (var1 != null && var1.isUnbound()) {
            var0.options.setKey(var1, Type.KEYSYM.getOrCreate(280));
            KeyMapping.resetMapping();
            var0.options.save();
            tellKey = true;
            FLPV.LOGGER.info("Voice chat: the key to talk was not set, now {}", var1.getKey().getName());
         }
      }
   }

   private static void freeKeys(Minecraft var0) {
      HashSet var1 = new HashSet();

      for (KeyMapping var5 : var0.options.keyMappings) {
         if (var5 != null && var5.getName() != null && var5.getName().startsWith("key.flpv.") && !var5.isUnbound()) {
            var1.add(var5.getKey());
         }
      }

      boolean var7 = false;

      for (KeyMapping var6 : var0.options.keyMappings) {
         if (var6 != null
            && var6.getName() != null
            && TOGGLES.contains(var6.getName().toLowerCase(Locale.ROOT))
            && !var6.isUnbound()
            && var1.contains(var6.getKey())) {
            FLPV.LOGGER.info("Voice chat key {} sat on {} (a key of FLPV): unbound", var6.getName(), var6.getKey().getName());
            var6.setKey(InputConstants.UNKNOWN);
            var7 = true;
         }
      }

      if (var7) {
         KeyMapping.resetMapping();
         var0.options.save();
      }
   }

   private static void switchOn() {
      try {
         Class var0 = Class.forName("de.maxhenkel.voicechat.voice.client.ClientManager");
         Object var1 = var0.getMethod("getPlayerStateManager").invoke(null);
         if (var1 == null) {
            return;
         }

         Class var2 = var1.getClass();
         if ((Boolean)var2.getMethod("isDisabled").invoke(var1)) {
            var2.getMethod("setDisabled", boolean.class).invoke(var1, false);
            FLPV.LOGGER.info("Voice chat was switched off (deafened): switched on again");
         }

         if ((Boolean)var2.getMethod("isMuted").invoke(var1)) {
            var2.getMethod("setMuted", boolean.class).invoke(var1, false);
            FLPV.LOGGER.info("Voice chat microphone was muted: unmuted");
         }
      } catch (Throwable var3) {
      }
   }
}
