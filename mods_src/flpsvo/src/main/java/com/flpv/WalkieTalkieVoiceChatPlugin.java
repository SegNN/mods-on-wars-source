package com.flpv;

import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.Nullable;

public class WalkieTalkieVoiceChatPlugin implements VoicechatPlugin {
   public static final String SPEAKER_CATEGORY = "speakers";
   @Nullable
   public static VoicechatServerApi api;

   public String getPluginId() {
      return "flpv";
   }

   public void registerEvents(EventRegistration var1) {
      if (FMLEnvironment.dist.isClient()) {
         try {
            Class var2 = Class.forName("com.flpv.client.voicechat.ClientVoiceChatHandler");
            var2.getMethod("registerEvents", EventRegistration.class).invoke(null, var1);
         } catch (Exception var5) {
            FLPV.LOGGER.error("Failed to register client voicechat events", var5);
         }
      }

      try {
         Class var6 = Class.forName("com.flpv.server.voicechat.ServerVoiceChatHandler");
         var6.getMethod("registerEvents", EventRegistration.class, WalkieTalkieVoiceChatPlugin.class).invoke(null, var1, this);
      } catch (ClassNotFoundException var3) {
         FLPV.LOGGER.info("Server voicechat handler not found. Running in CLIENT-ONLY voicechat mode.");
      } catch (Exception var4) {
         FLPV.LOGGER.error("Failed to register server voicechat events", var4);
      }
   }
}
