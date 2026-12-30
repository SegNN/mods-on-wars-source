package com.flpv.weed;

import com.flpv.item.FLPVItems;
import com.flpv.kpz.FLPVKpz;
import com.flpv.kpz.FLPVKpzSafeZone;
import com.flpv.kpz.FLPVPrisoners;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVSpawnZone;
import com.flpv.server.combat.FLPVPvpMode;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class WeedGuard {
   private WeedGuard() {
   }

   public static String refusal(ServerPlayer var0) {
      if (var0 == null || !var0.isAlive()) {
         return "Ты мёртв";
      } else if (var0.isSpectator()) {
         return "Наблюдатель не работает";
      } else if (var0.hasPermissions(2) && var0.isCreative()) {
         return null;
      } else if (FLPVKpz.isCuffed(var0.getUUID()) || FLPVKpz.handsTied(var0)) {
         return "В наручниках не работают";
      } else if (FLPVKpz.isJailed(var0.getUUID())) {
         return "В КПЗ не работают";
      } else if (FLPVKpz.isEscorted(var0.getUUID()) || FLPVPrisoners.isPrisoner(var0.getUUID())) {
         return "Задержанный не работает";
      } else if (FLPVPvpMode.active(var0)) {
         return "Во время PvP battle не работают";
      } else if (FLPVSpawnZone.inZone(var0)) {
         return "В зоне спавна не работают";
      } else {
         return FLPVKpzSafeZone.inZone(var0) ? "У КПЗ не работают" : null;
      }
   }

   public static boolean mayTake(Player var0, Level var1, BlockPos var2) {
      if (FLPVServerEvents.canBypassProtection(var0)) {
         return true;
      } else {
         boolean var3 = FLPVServerEvents.isInAnyBase(var2.getX(), var2.getZ()) || FLPVSpawnZone.protectsBlock(var1, var2, var0);
         if (var3) {
            var0.displayClientMessage(Component.literal("§cЗдесь нельзя забирать: земля под защитой."), true);
         }

         return !var3;
      }
   }

   public static boolean allowed(ServerPlayer var0) {
      String var1 = refusal(var0);
      if (var1 == null) {
         return true;
      } else {
         if (var0 != null && var0.isAlive() && !var0.isSpectator()) {
            WeedNotes.bad(var0, (Item)FLPVItems.WEED_SEED.get(), "НЕЛЬЗЯ", var1, "");
         }

         return false;
      }
   }
}
