package com.fullfud.fullfud.core.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;

public final class FullfudServerConfig {
   public static final ForgeConfigSpec SPEC;
   public static final FullfudServerConfig.Server SERVER;

   private FullfudServerConfig() {
   }

   static {
      Builder builder = new Builder();
      SERVER = new FullfudServerConfig.Server(builder);
      SPEC = builder.build();
   }

   public static final class Server {
      public final BooleanValue disableExplosionBlockDamage;

      private Server(Builder builder) {
         builder.push("world");
         this.disableExplosionBlockDamage = builder.comment(
               "Globally disable block destruction from all explosions in every dimension, including TNT, creepers and mod explosions."
            )
            .define("disableExplosionBlockDamage", false);
         builder.pop();
      }
   }
}
