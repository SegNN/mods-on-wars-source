package com.fpsvo;

import com.fpsvo.campaign.SvoCampaign;
import com.fpsvo.client.SvoClient;
import com.fpsvo.net.SvoNet;
import com.fpsvo.weather.SvoWeatherServer;
import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod("fpsvo")
public final class FPSVO {
   public static final String MODID = "fpsvo";
   public static final Logger LOGGER = LogUtils.getLogger();

   public FPSVO() {
      SvoConfig.load();
      SvoNet.init();
      MinecraftForge.EVENT_BUS.register(SvoWeatherServer.class);
      MinecraftForge.EVENT_BUS.register(SvoCampaign.class);
      DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> SvoClient::init);
   }
}
