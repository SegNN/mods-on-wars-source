package com.flpv.inbound.compat.mc120;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.eventbus.api.Event;

public abstract class ServerTickEvent extends Event {
   private final MinecraftServer server;
   private final boolean hasTime;

   protected ServerTickEvent(MinecraftServer var1, boolean var2) {
      this.server = var1;
      this.hasTime = var2;
   }

   public MinecraftServer getServer() {
      return this.server;
   }

   public boolean hasTime() {
      return this.hasTime;
   }

   public static final class Post extends ServerTickEvent {
      public Post(MinecraftServer var1, boolean var2) {
         super(var1, var2);
      }
   }

   public static final class Pre extends ServerTickEvent {
      public Pre(MinecraftServer var1, boolean var2) {
         super(var1, var2);
      }
   }
}
