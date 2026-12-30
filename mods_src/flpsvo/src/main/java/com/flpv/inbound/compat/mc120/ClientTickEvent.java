package com.flpv.inbound.compat.mc120;

import net.minecraftforge.eventbus.api.Event;

public abstract class ClientTickEvent extends Event {
   public static final class Post extends ClientTickEvent {
   }

   public static final class Pre extends ClientTickEvent {
   }
}
