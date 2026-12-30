package com.flpv.inbound.registry;

import net.minecraftforge.event.server.ServerStoppedEvent;

public final class Forge120AttachmentEvents {
   public static void stopped(ServerStoppedEvent var0) {
      ModAttachments.clear();
   }

   private Forge120AttachmentEvents() {
   }
}
