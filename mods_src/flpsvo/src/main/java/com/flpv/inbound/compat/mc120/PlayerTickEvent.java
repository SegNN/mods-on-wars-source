package com.flpv.inbound.compat.mc120;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Event;

public abstract class PlayerTickEvent extends Event {
   private final Player entity;

   protected PlayerTickEvent(Player var1) {
      this.entity = var1;
   }

   public Player getEntity() {
      return this.entity;
   }

   public static final class Post extends PlayerTickEvent {
      public Post(Player var1) {
         super(var1);
      }
   }

   public static final class Pre extends PlayerTickEvent {
      public Pre(Player var1) {
         super(var1);
      }
   }
}
