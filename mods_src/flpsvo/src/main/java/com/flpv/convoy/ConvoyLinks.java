package com.flpv.convoy;

import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.convoy.bot.ConvoyBots;
import com.flpv.convoy.drive.ConvoyColumn;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

final class ConvoyLinks {
   private ConvoyLinks() {
   }

   static ConvoyLinks.Drive newColumn(ServerLevel var0, UUID var1, List<Entity> var2, List<Vec3> var3, ConvoySide var4) {
      return new ConvoyLinks.Drive(new ConvoyColumn(var0, var1, var2, var3, var4));
   }

   static List<UUID> spawnBots(ServerLevel var0, Entity var1, ConvoySide var2, int var3, UUID var4, float var5) {
      List var6 = ConvoyBots.spawnAndSeat(var0, var1, var2, var3, var4, var5);
      return var6 == null ? List.of() : var6;
   }

   static boolean isBot(Entity var0) {
      return ConvoyBots.isConvoyBot(var0);
   }

   static ConvoySide botSide(Entity var0) {
      return ConvoyBots.sideOf(var0);
   }

   static void watchOrphans() {
      ConvoyBots.setAlivePredicate(ConvoyRuntime::hasConvoy);
   }

   static int killBotsIn(ServerLevel var0, List<UUID> var1, UUID var2) {
      return ConvoyBots.killInside(var0, var1, var2);
   }

   static float botHealth(ServerLevel var0, UUID var1) {
      Entity var2 = var0.getEntity(var1);
      if (var2 == null) {
         return -1.0F;
      } else {
         return var2 instanceof ConvoyBotEntity var3 && var3.isAlive() && !var3.isRemoved() ? var3.getHealth() : 0.0F;
      }
   }

   static void setBotHealth(ServerLevel var0, UUID var1, float var2) {
      if (var0.getEntity(var1) instanceof ConvoyBotEntity var3 && var2 > 0.0F) {
         var3.setHealth(Math.min(var2, var3.getMaxHealth()));
      }
   }

   static void discardBots(ServerLevel var0, UUID var1) {
      ConvoyBots.discardAll(var0, var1);
   }

   static final class Drive {
      private final ConvoyColumn column;

      Drive(ConvoyColumn var1) {
         this.column = var1;
      }

      ConvoyLinks.Step tick() {
         return switch (this.column.tick()) {
            case RUNNING -> ConvoyLinks.Step.RUNNING;
            case FINISHED -> ConvoyLinks.Step.FINISHED;
            default -> ConvoyLinks.Step.BROKEN;
         };
      }

      Vec3 headPos() {
         return this.column.headPos();
      }

      int blockedTicks() {
         return this.column.blockedTicks();
      }

      boolean halted() {
         return this.column.phase() != ConvoyColumn.Phase.DRIVING || this.column.escorting();
      }

      boolean escorting() {
         return this.column.escorting();
      }

      void addTail(Entity var1) {
         this.column.addTail(var1);
      }

      void rebind(UUID var1, Entity var2) {
         this.column.rebind(var1, var2);
      }

      boolean crippled() {
         return this.column.crippled();
      }

      boolean enemySeen() {
         return this.column.enemySeenThisStop();
      }

      Vec3 centre() {
         return this.column.centre();
      }

      void guard(Vec3 var1) {
         this.column.guard(var1);
      }

      boolean guarding() {
         return this.column.guarding();
      }

      String phaseName() {
         return this.column.phase().name();
      }
   }

   static enum Step {
      RUNNING,
      FINISHED,
      BROKEN;
   }
}
