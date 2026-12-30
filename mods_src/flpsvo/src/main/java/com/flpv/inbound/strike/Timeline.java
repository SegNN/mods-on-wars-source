package com.flpv.inbound.strike;

import net.minecraft.server.level.ServerLevel;

public interface Timeline {
   boolean tick(ServerLevel var1);

   default void end(ServerLevel var1) {
   }
}
