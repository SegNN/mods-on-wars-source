package com.flpv.server.combat;

import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.org.FLPVContracts;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcZones;
import com.flpv.server.FLPVAreas;
import com.flpv.server.FLPVTeams;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVFriendlyFire {
   private static final Map<UUID, Long> TOLD = new ConcurrentHashMap<>();

   private FLPVFriendlyFire() {
   }

   public static String factionOf(UUID var0) {
      if (var0 == null) {
         return "";
      } else {
         try {
            FLPVOrgs.Org var1 = FLPVOrgs.of(var0);
            if (var1 != null && var1.isPmc() && var1.id != null) {
               return "pmc:" + var1.id;
            }
         } catch (RuntimeException var2) {
         }

         FLPVTeam var3 = FLPVTeams.teamOf(var0);
         return var3.isPlayable() ? var3.name() : "";
      }
   }

   public static boolean sameFaction(ServerPlayer var0, ServerPlayer var1) {
      if (var0 != null && var1 != null) {
         String var2 = factionOf(var0.getUUID());
         return !var2.isEmpty() && var2.equals(factionOf(var1.getUUID()));
      } else {
         return false;
      }
   }

   public static boolean hostile(UUID var0, UUID var1) {
      String var2 = factionOf(var0);
      String var3 = factionOf(var1);
      return !var2.isEmpty() && !var3.isEmpty() && !var2.equals(var3) && !truce(var2, var3);
   }

   public static boolean truce(String var0, String var1) {
      boolean var2 = var0.startsWith("pmc:");
      boolean var3 = var1.startsWith("pmc:");
      if (var2 != var3 && !var0.isEmpty() && !var1.isEmpty()) {
         FLPVTeam var4 = FLPVContracts.truceSide((var2 ? var0 : var1).substring(4));
         return var4.isPlayable() && var4.name().equals(var2 ? var1 : var0);
      } else {
         return false;
      }
   }

   public static FLPVTeam contractSide(UUID var0) {
      String var1 = factionOf(var0);
      return var1.startsWith("pmc:") ? FLPVContracts.truceSide(var1.substring(4)) : FLPVTeam.NONE;
   }

   public static void tellRefused(ServerPlayer var0, String var1) {
      if (var0 != null) {
         long var2 = System.currentTimeMillis();
         Long var4 = TOLD.get(var0.getUUID());
         if (var4 == null || var2 - var4 >= 2000L) {
            if (TOLD.size() > 300) {
               TOLD.values().removeIf(var2x -> var2 - var2x > 2000L);
            }

            TOLD.put(var0.getUUID(), var2);
            var0.displayClientMessage(Component.literal("§e" + var1), true);
         }
      }
   }

   public static void tellTruce(ServerPlayer var0, ServerPlayer var1) {
      if (var1 != null && truce(factionOf(var0.getUUID()), factionOf(var1.getUUID()))) {
         tellRefused(var1, "Идёт контракт: ЧВК и заказчик не наносят урон друг другу");
      }
   }

   public static boolean mapSeparated(UUID var0, UUID var1) {
      String var2 = factionOf(var0);
      String var3 = factionOf(var1);
      return (var2.startsWith("pmc:") || var3.startsWith("pmc:")) && !var2.equals(var3);
   }

   public static boolean blocked(ServerPlayer var0, ServerPlayer var1) {
      if (var0 != null && var1 != null && var0 != var1) {
         String var2 = factionOf(var0.getUUID());
         String var3 = factionOf(var1.getUUID());
         if (truce(var2, var3)) {
            return true;
         } else {
            return !var2.isEmpty() && var2.equals(var3) ? !inOwnBase(var0, var2) || !inOwnBase(var1, var2) : false;
         }
      } else {
         return false;
      }
   }

   public static boolean inOwnBase(ServerPlayer var0, String var1) {
      if (var0 == null || var1 == null || var1.isEmpty()) {
         return false;
      } else if (!var1.startsWith("pmc:")) {
         try {
            return inOwnBase(var0, FLPVTeam.valueOf(var1));
         } catch (IllegalArgumentException var3) {
            return false;
         }
      } else {
         Zone var2 = FLPVPmcZones.get(FLPVPmcZones.Kind.BASE, var1.substring(4));
         return var2 != null && var2.contains(var0.level().dimension().location().toString(), var0.getX(), var0.getY(), var0.getZ());
      }
   }

   public static boolean blocked(ServerPlayer var0, UUID var1) {
      if (var0 != null && var1 != null && !var1.equals(var0.getUUID())) {
         ServerPlayer var2 = var0.server.getPlayerList().getPlayer(var1);
         if (var2 != null) {
            return blocked(var0, var2);
         } else {
            String var3 = factionOf(var0.getUUID());
            String var4 = factionOf(var1);
            return !var3.isEmpty() && (var3.equals(var4) || truce(var3, var4));
         }
      } else {
         return false;
      }
   }

   public static boolean inOwnBase(ServerPlayer var0, FLPVTeam var1) {
      String var2 = FLPVAreas.teamId(var1);
      if (var0 != null && !var2.isEmpty()) {
         String var3 = var0.level().dimension().location().toString();

         for (FLPVAreas.Area var5 : FLPVAreas.allAt(var3, var0.getX(), var0.getY(), var0.getZ())) {
            if (var2.equals(var5.team) && (var5.kind() == FLPVAreas.Kind.BASE || var5.kind() == FLPVAreas.Kind.CHECKPOINT)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static float allyCap(ServerPlayer var0, UUID var1, float var2) {
      if (var0 != null && var1 != null && !var1.equals(var0.getUUID())) {
         String var3 = factionOf(var0.getUUID());
         return !var3.isEmpty() && var3.equals(factionOf(var1)) ? Math.min(var2, Math.max(0.0F, var0.getHealth() + var0.getAbsorptionAmount() - 1.0F)) : var2;
      } else {
         return var2;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onHurt(LivingHurtEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         capAlly(var1, var0);
      }
   }

   public static void capAlly(ServerPlayer var0, LivingHurtEvent var1) {
      float var2 = allyCap(var0, FLPVVehicleTeamFire.attackerId(var1.getSource()), var1.getAmount());
      if (!(var2 >= var1.getAmount())) {
         var1.setAmount(var2);
         if (var2 <= 0.0F) {
            var1.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onGunHit(Pre var0) {
      if (var0.getHurtEntity() instanceof ServerPlayer var1 && var0.getAttacker() instanceof ServerPlayer var2) {
         tellTruce(var1, var2);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onAttack(LivingAttackEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         UUID var3 = FLPVVehicleTeamFire.attackerId(var0.getSource());
         if (blocked(var1, var3)) {
            var0.setCanceled(true);
            tellTruce(var1, var1.server.getPlayerList().getPlayer(var3));
         }
      }
   }
}
