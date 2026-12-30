package com.flpv.breach;

import com.flpv.FLPV;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig.Type;
import org.slf4j.Logger;

public final class FLPVBreach {
   public static final String MOD_ID = "flpv";
   public static final Logger LOGGER = FLPV.LOGGER;

   private FLPVBreach() {
   }

   public static void init() {
      BreachNetwork.register();
      ModLoadingContext.get().registerConfig(Type.COMMON, BallisticBlockConfig.SPEC, "flpv/breaching.toml");
   }
}
