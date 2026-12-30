package com.flpv.inbound.compat.mc120;

import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Event;

public abstract class LevelTickEvent extends Event {
   private final Level level;

   protected LevelTickEvent(Level var1) {
      this.level = var1;
   }

   public Level getLevel() {
      return this.level;
   }

   public static final class Post extends LevelTickEvent {
      public Post(Level var1) {
         super(var1);
      }
   }

   public static final class Pre extends LevelTickEvent {
      public Pre(Level var1) {
         super(var1);
      }
   }
}
