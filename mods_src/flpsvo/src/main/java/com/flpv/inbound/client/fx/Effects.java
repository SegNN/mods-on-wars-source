package com.flpv.inbound.client.fx;

import com.flpv.inbound.Inbound;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

public final class Effects {
   private static final List<Effects.Running> RUNNING = new ArrayList<>();

   private Effects() {
   }

   public static void add(Effects.Effect var0) {
      ClientLevel var1 = Minecraft.getInstance().level;
      if (var1 != null) {
         Effects.Running var2 = new Effects.Running(var0);
         if (run(var1, var2)) {
            RUNNING.add(var2);
         }
      }
   }

   public static void tick() {
      ClientLevel var0 = Minecraft.getInstance().level;
      if (var0 == null) {
         clear();
      } else {
         RUNNING.removeIf(var1 -> !run(var0, var1));
      }
   }

   private static boolean run(ClientLevel var0, Effects.Running var1) {
      try {
         return var1.effect.tick(var0, var1.t++);
      } catch (RuntimeException var3) {
         Inbound.LOG.error("Effect failed with an exception and was removed", var3);
         return false;
      }
   }

   public static void clear() {
      RUNNING.clear();
   }

   public interface Effect {
      boolean tick(ClientLevel var1, int var2);
   }

   private static final class Running {
      final Effects.Effect effect;
      int t;

      Running(Effects.Effect var1) {
         this.effect = var1;
      }
   }
}
