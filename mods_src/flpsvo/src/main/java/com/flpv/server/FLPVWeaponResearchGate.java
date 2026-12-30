package com.flpv.server;

import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVArsenal;
import com.flpv.economy.FLPVResearch;
import com.flpv.gunkeep.FLPVGunKeep;
import com.flpv.gunsmith.FLPVRangeGun;
import com.flpv.org.FLPVOrgResearch;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVWeaponResearchGate {
   public static final String TEXT = "Не изучено вашей стороной: %s. Вражеское трофейное оружие можно применять.";
   private static final long CACHE_MS = 2000L;
   private static final long TELL_MS = 2000L;
   public static boolean testIgnoreOp;
   private static final Map<UUID, FLPVWeaponResearchGate.Verdict> CACHE = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> TOLD = new ConcurrentHashMap<>();

   private FLPVWeaponResearchGate() {
   }

   public static void clearForTests() {
      CACHE.clear();
      TOLD.clear();
   }

   private static boolean bypass(ServerPlayer var0) {
      return var0 == null || var0 instanceof FakePlayer || var0.isCreative() || var0.isSpectator() || !testIgnoreOp && var0.hasPermissions(2);
   }

   public static String refusal(ServerPlayer var0, ItemStack var1) {
      if (var1 == null || var1.isEmpty() || bypass(var0) || FLPVRangeGun.is(var1)) {
         return null;
      } else if (FLPVGunKeep.isKeptBy(var1, var0.getUUID())) {
         return null;
      } else {
         CompoundTag var2 = var1.getTag();
         String var3 = var2 == null ? "" : var2.getString("GunId");
         Object var4 = var3.isEmpty() ? var1.getItem() : var3;
         FLPVTeam var5 = FLPVTeams.teamOf(var0);
         long var6 = System.currentTimeMillis();
         FLPVWeaponResearchGate.Verdict var8 = CACHE.get(var0.getUUID());
         if (var8 != null && var8.token.equals(var4) && var8.team == var5 && var8.epoch == FLPVResearch.gateEpoch && var6 < var8.until) {
            return var8.refused;
         } else {
            String var9 = decide(var0, var5, var1, var3);
            CACHE.put(var0.getUUID(), new FLPVWeaponResearchGate.Verdict(var4, var5, FLPVResearch.gateEpoch, var6 + 2000L, var9));
            return var9;
         }
      }
   }

   private static String decide(ServerPlayer var0, FLPVTeam var1, ItemStack var2, String var3) {
      if (var1.isPlayable() && FLPVResearch.enabled() && FLPVResearch.config().blockUnresearchedUse) {
         String var4 = var3.isEmpty() ? String.valueOf(BuiltInRegistries.ITEM.getKey(var2.getItem())) : var3;
         String var5 = "w:" + var4.toLowerCase(Locale.ROOT);
         FLPVArsenal.Gun var6 = FLPVRecruitPath.pistolOf(var1);
         if (var6 != null && var5.equals("w:" + var6.gunId().toLowerCase(Locale.ROOT))) {
            return null;
         } else {
            for (FLPVResearch.Node var8 : FLPVResearch.nodes(var1)) {
               if (var8.branch() == 1 && var8.key().equals(var5)) {
                  if (!FLPVResearch.nodeOpen(var1, var8) && !FLPVOrgResearch.weaponKeyOpen(var0.getUUID(), var5)) {
                     return var8.name() != null && !var8.name().isBlank() ? var8.name() : var4;
                  }

                  return null;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   public static void tell(ServerPlayer var0, String var1) {
      long var2 = System.currentTimeMillis();
      Long var4 = TOLD.get(var0.getUUID());
      if (var4 == null || var2 - var4 >= 2000L) {
         TOLD.put(var0.getUUID(), var2);
         var0.displayClientMessage(Component.literal("§c" + String.format("Не изучено вашей стороной: %s. Вражеское трофейное оружие можно применять.", var1)), true);
      }
   }

   public static boolean denyMainHand(ServerPlayer var0) {
      try {
         String var1 = refusal(var0, var0.getMainHandItem());
         if (var1 == null) {
            return false;
         } else {
            tell(var0, var1);
            return true;
         }
      } catch (Throwable var2) {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onShoot(GunShootEvent var0) {
      if (var0.getLogicalSide().isServer() && var0.getShooter() instanceof ServerPlayer var1) {
         String var3 = refusal(var1, var0.getGunItemStack());
         if (var3 != null) {
            var0.setCanceled(true);
            tell(var1, var3);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onReload(GunReloadEvent var0) {
      if (var0.getLogicalSide().isServer() && var0.getEntity() instanceof ServerPlayer var1) {
         String var3 = refusal(var1, var0.getGunItemStack());
         if (var3 != null) {
            var0.setCanceled(true);
            tell(var1, var3);
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      UUID var1 = var0.getEntity().getUUID();
      CACHE.remove(var1);
      TOLD.remove(var1);
   }

   private record Verdict(Object token, FLPVTeam team, int epoch, long until, String refused) {
   }
}
