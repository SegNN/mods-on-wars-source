package com.fullfud.fullfud.core;

import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.mojang.authlib.GameProfile;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.scores.Team;

public final class DroneDamagePermissions {
   private DroneDamagePermissions() {
   }

   @Nullable
   public static UUID ownerId(Entity source, @Nullable LivingEntity attacker) {
      if (attacker instanceof ServerPlayer) {
         return attacker.getUUID();
      } else if (source instanceof FpvDroneEntity drone) {
         return drone.getOwnerUUID().orElse(null);
      } else if (source instanceof ShahedDroneEntity drone) {
         return drone.getOwnerUUID().orElse(null);
      } else {
         return source instanceof Fp5FlamingoEntity drone ? drone.getOwnerUUID().orElse(null) : null;
      }
   }

   @Nullable
   public static LivingEntity resolveAttacker(Entity source, @Nullable LivingEntity attacker) {
      if (attacker != null) {
         return attacker;
      } else {
         UUID id = ownerId(source, null);
         return id != null && source.getServer() != null ? source.getServer().getPlayerList().getPlayer(id) : null;
      }
   }

   public static boolean canDamage(Entity target, @Nullable UUID ownerId) {
      if (target instanceof ServerPlayer player) {
         if (player.getUUID().equals(ownerId)) {
            return true;
         } else {
            MinecraftServer server = player.getServer();
            if (server != null && server.isPvpAllowed()) {
               ServerPlayer owner = ownerId != null ? server.getPlayerList().getPlayer(ownerId) : null;
               if (owner != null) {
                  return player.canHarmPlayer(owner);
               } else {
                  GameProfileCache cache = server.getProfileCache();
                  Team team = player.getTeam();
                  if (ownerId != null && cache != null && team != null && !team.isAllowFriendlyFire()) {
                     Optional<GameProfile> profile = cache.get(ownerId);
                     if (profile.isPresent() && team.isAlliedTo(server.getScoreboard().getPlayersTeam(profile.get().getName()))) {
                        return false;
                     }
                  }

                  return true;
               }
            } else {
               return false;
            }
         }
      } else {
         return true;
      }
   }
}
