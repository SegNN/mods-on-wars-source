package com.flpv.client.setup;

import com.flpv.FLPV;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;

public final class SvcBridge {
   private static Boolean present;
   private static Object test;
   private static volatile double level = -127.0;

   private SvcBridge() {
   }

   public static boolean present() {
      if (present == null) {
         try {
            Class.forName("de.maxhenkel.voicechat.VoicechatClient");
            present = config() != null;
         } catch (Throwable var1) {
            present = false;
         }
      }

      return present;
   }

   private static Object config() throws Exception {
      return Class.forName("de.maxhenkel.voicechat.VoicechatClient").getField("CLIENT_CONFIG").get(null);
   }

   private static Object entry(String var0) throws Exception {
      Object var1 = config();
      return var1.getClass().getField(var0).get(var1);
   }

   private static Method method(Object var0, String var1, int var2) {
      for (Class var3 = var0.getClass(); var3 != null; var3 = var3.getSuperclass()) {
         for (Class var7 : var3.getInterfaces()) {
            for (Method var11 : var7.getMethods()) {
               if (var11.getName().equals(var1) && var11.getParameterCount() == var2) {
                  return var11;
               }
            }
         }

         if (Modifier.isPublic(var3.getModifiers())) {
            for (Method var15 : var3.getMethods()) {
               if (var15.getName().equals(var1) && var15.getParameterCount() == var2) {
                  return var15;
               }
            }
         }
      }

      return null;
   }

   static Object get(String var0) {
      try {
         Object var1 = entry(var0);
         return method(var1, "get", 0).invoke(var1);
      } catch (Throwable var2) {
         return null;
      }
   }

   static void set(String var0, Object var1) {
      try {
         Object var2 = entry(var0);
         method(var2, "set", 1).invoke(var2, var1);
         method(var2, "save", 0).invoke(var2);
      } catch (Throwable var3) {
         FLPV.LOGGER.warn("[FLPV] voice chat setting {}: {}", var0, var3.toString());
      }
   }

   public static List<String> microphones() {
      try {
         return new ArrayList<>((List)Class.forName("de.maxhenkel.voicechat.voice.client.microphone.MicrophoneManager").getMethod("deviceNames").invoke(null));
      } catch (Throwable var1) {
         return new ArrayList<>();
      }
   }

   public static List<String> speakers() {
      try {
         return new ArrayList<>((List)Class.forName("de.maxhenkel.voicechat.voice.client.SoundManager").getMethod("getAllSpeakers").invoke(null));
      } catch (Throwable var1) {
         return new ArrayList<>();
      }
   }

   public static String clean(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         try {
            return (String)Class.forName("de.maxhenkel.voicechat.voice.client.SoundManager").getMethod("cleanDeviceName", String.class).invoke(null, var0);
         } catch (Throwable var2) {
            return var0;
         }
      } else {
         return "Как в системе";
      }
   }

   public static String microphone() {
      Object var0 = get("microphone");
      return var0 == null ? "" : var0.toString();
   }

   public static String speaker() {
      Object var0 = get("speaker");
      return var0 == null ? "" : var0.toString();
   }

   public static void setMicrophone(String var0) {
      set("microphone", var0 == null ? "" : var0);
      reloadAudio();
   }

   public static void setSpeaker(String var0) {
      set("speaker", var0 == null ? "" : var0);
      reloadAudio();
   }

   private static void reloadAudio() {
      try {
         Object var0 = Class.forName("de.maxhenkel.voicechat.voice.client.ClientManager").getMethod("getClient").invoke(null);
         if (var0 != null) {
            var0.getClass().getMethod("reloadAudio").invoke(var0);
         }
      } catch (Throwable var1) {
         FLPV.LOGGER.debug("[FLPV] voice chat audio reload: {}", var1.toString());
      }
   }

   public static boolean pushToTalk() {
      Object var0 = get("microphoneActivationType");
      return var0 == null || "PTT".equals(((Enum)var0).name());
   }

   public static void setPushToTalk(boolean var0) {
      try {
         Class var1 = Class.forName("de.maxhenkel.voicechat.voice.client.MicrophoneActivationType");
         set("microphoneActivationType", Enum.valueOf(var1, var0 ? "PTT" : "VOICE"));
      } catch (Throwable var2) {
         FLPV.LOGGER.warn("[FLPV] voice chat activation: {}", var2.toString());
      }
   }

   public static double volume() {
      return get("voiceChatVolume") instanceof Number var1 ? var1.doubleValue() : 1.0;
   }

   public static double volumeMax() {
      try {
         Object var0 = entry("voiceChatVolume");
         return method(var0, "getMax", 0).invoke(var0) instanceof Number var2 ? var2.doubleValue() : 2.0;
      } catch (Throwable var3) {
         return 2.0;
      }
   }

   public static void setVolume(double var0) {
      set("voiceChatVolume", var0);
   }

   public static double threshold() {
      return get("voiceActivationThreshold") instanceof Number var1 ? var1.doubleValue() : -50.0;
   }

   public static void setThreshold(double var0) {
      set("voiceActivationThreshold", var0);
   }

   public static KeyMapping pttKey() {
      try {
         return (KeyMapping)Class.forName("de.maxhenkel.voicechat.voice.client.KeyEvents").getField("KEY_PTT").get(null);
      } catch (Throwable var1) {
         return null;
      }
   }

   public static void finish() {
      set("onboardingFinished", Boolean.TRUE);
      set("muted", Boolean.FALSE);
      set("disabled", Boolean.FALSE);
   }

   public static double dbToPerc(double var0) {
      try {
         return (Double)Class.forName("de.maxhenkel.voicechat.voice.common.AudioUtils").getMethod("dbToPerc", double.class).invoke(null, var0);
      } catch (Throwable var3) {
         return Math.max(0.0, Math.min(1.0, (var0 + 127.0) / 127.0));
      }
   }

   public static double level() {
      return level;
   }

   public static boolean testing() {
      try {
         return test != null && (Boolean)test.getClass().getMethod("isMicActive").invoke(test);
      } catch (Throwable var1) {
         return false;
      }
   }

   public static void toggleTest() {
      try {
         if (test == null) {
            Class var0 = Class.forName("de.maxhenkel.voicechat.gui.widgets.MicTestButton$MicListener");
            Object var1 = Proxy.newProxyInstance(var0.getClassLoader(), new Class[]{var0}, (var0x, var1x, var2x) -> {
               if (var1x.getName().equals("onMicValue") && var2x != null && var2x.length == 1) {
                  level = ((Number)var2x[0]).doubleValue();
               }

               if (var1x.getName().equals("onStop")) {
                  level = -127.0;
               }

               return null;
            });
            test = Class.forName("de.maxhenkel.voicechat.gui.widgets.MicTestButton")
               .getConstructor(int.class, int.class, boolean.class, var0)
               .newInstance(0, 0, false, var1);
         }

         Method var4;
         try {
            var4 = test.getClass().getMethod("m_5691_");
         } catch (NoSuchMethodException var2) {
            var4 = test.getClass().getMethod("onPress");
         }

         var4.invoke(test);
      } catch (Throwable var3) {
         FLPV.LOGGER.warn("[FLPV] voice chat mic test: {}", var3.toString());
      }
   }

   public static void keepTest() {
      if (test != null) {
         try {
            test.getClass().getMethod("updateLastRender").invoke(test);
         } catch (Throwable var1) {
         }
      }
   }

   public static void stopTest() {
      if (test != null) {
         try {
            if (testing()) {
               test.getClass().getMethod("stop").invoke(test);
            }
         } catch (Throwable var1) {
         }

         test = null;
         level = -127.0;
      }
   }
}
