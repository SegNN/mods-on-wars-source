package com.flpv.ragdoll.client;

import com.flpv.client.FLPVClientData;
import com.flpv.client.heads.ClientHeads;
import com.flpv.convoy.bot.BotLook;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

public final class RagdollSkinHelper {
   private static final Map<UUID, ResourceLocation> SKIN_CACHE = new ConcurrentHashMap<>();
   private static final Map<UUID, String> MODEL_CACHE = new ConcurrentHashMap<>();
   private static final Set<UUID> PENDING_SKINS = Collections.newSetFromMap(new ConcurrentHashMap<>());
   private static final Set<UUID> FAILED_SKINS = Collections.newSetFromMap(new ConcurrentHashMap<>());
   private static final Map<String, ResourceLocation> UNIFORM_SKINS = new ConcurrentHashMap<>();

   private static ResourceLocation uniformSkin(String var0) {
      return UNIFORM_SKINS.computeIfAbsent(var0, var0x -> new ResourceLocation("flpv", "textures/entity/" + var0x + ".png"));
   }

   private RagdollSkinHelper() {
   }

   public static ResourceLocation getSkin(UUID var0, String var1) {
      return ClientHeads.overlay(var0, ClientHeads.baseOf(skinWithoutHead(var0, var1)));
   }

   private static ResourceLocation skinWithoutHead(UUID var0, String var1) {
      if (var0 != null || var1 != null && !var1.isEmpty()) {
         BotLook var2 = var0 != null && var1 != null && var1.startsWith("fp_raider_") ? BotLook.of(new GameProfile(var0, var1)) : null;
         if (var2 != null) {
            return uniformSkin(var2.uniform());
         } else if (var1 != null && var1.startsWith("fp_raider_")) {
            return uniformSkin("chvk_" + var1.substring("fp_raider_".length()));
         } else {
            if (var0 != null) {
               String var3 = FLPVClientData.getUniform(var0);
               if (var3 != null && !var3.isEmpty()) {
                  return uniformSkin(var3);
               }
            }

            Minecraft var9 = Minecraft.getInstance();
            if (var9.player == null
               || (var0 == null || !var0.equals(var9.player.getUUID()))
                  && (var1 == null || var1.isEmpty() || !var1.equalsIgnoreCase(var9.player.getScoreboardName()))) {
               if (var0 != null) {
                  ResourceLocation var10 = SKIN_CACHE.get(var0);
                  if (var10 != null) {
                     return var10;
                  } else if (!PENDING_SKINS.contains(var0) && !FAILED_SKINS.contains(var0)) {
                     if (var9.getConnection() != null) {
                        PlayerInfo var11 = var9.getConnection().getPlayerInfo(var0);
                        if (var11 == null && var1 != null && !var1.isEmpty()) {
                           var11 = var9.getConnection().getPlayerInfo(var1);
                        }

                        if (var11 != null) {
                           ResourceLocation var16 = ClientHeads.baseOf(var11.getSkinLocation());
                           SKIN_CACHE.put(var0, var16);
                           MODEL_CACHE.put(var0, var11.getModelName());
                           return var16;
                        }
                     }

                     if (var9.level != null && var9.level.getPlayerByUUID(var0) instanceof AbstractClientPlayer var15) {
                        ResourceLocation var7 = ClientHeads.baseOf(var15.getSkinTextureLocation());
                        SKIN_CACHE.put(var0, var7);
                        MODEL_CACHE.put(var0, var15.getModelName());
                        return var7;
                     } else if (var0.version() == 4 && var1 != null && !var1.trim().isEmpty()) {
                        PENDING_SKINS.add(var0);
                        ResourceLocation var14 = DefaultPlayerSkin.getDefaultSkin(var0);
                        SKIN_CACHE.put(var0, var14);

                        try {
                           GameProfile var6 = new GameProfile(var0, var1);
                           var9.getSkinManager().registerSkins(var6, (var1x, var2x, var3x) -> {
                              PENDING_SKINS.remove(var0);
                              if (var1x == Type.SKIN && var2x != null) {
                                 SKIN_CACHE.put(var0, var2x);
                                 String var4x = var3x != null ? var3x.getMetadata("model") : "default";
                                 MODEL_CACHE.put(var0, var4x != null ? var4x : "default");
                              }
                           }, true);
                        } catch (Throwable var8) {
                           PENDING_SKINS.remove(var0);
                           FAILED_SKINS.add(var0);
                        }

                        return var14;
                     } else {
                        ResourceLocation var13 = DefaultPlayerSkin.getDefaultSkin(var0);
                        SKIN_CACHE.put(var0, var13);
                        return var13;
                     }
                  } else {
                     return DefaultPlayerSkin.getDefaultSkin(var0);
                  }
               } else {
                  return DefaultPlayerSkin.getDefaultSkin();
               }
            } else {
               String var4 = FLPVClientData.getUniform(var9.player.getUUID());
               if (var4 != null && !var4.isEmpty()) {
                  return uniformSkin(var4);
               } else {
                  ResourceLocation var5 = ClientHeads.baseOf(var9.player.getSkinTextureLocation());
                  if (var0 != null) {
                     SKIN_CACHE.put(var0, var5);
                     MODEL_CACHE.put(var0, var9.player.getModelName());
                  }

                  return var5;
               }
            }
         }
      } else {
         return DefaultPlayerSkin.getDefaultSkin();
      }
   }

   public static boolean isSlim(UUID var0, String var1) {
      if (var1 != null && var1.startsWith("fp_raider_")) {
         return false;
      } else if (var0 != null) {
         String var2 = FLPVClientData.getUniform(var0);
         if (var2 != null && !var2.isEmpty()) {
            return FLPVClientData.slimUniform(var2);
         } else {
            String var3 = MODEL_CACHE.get(var0);
            return var3 != null ? "slim".equalsIgnoreCase(var3) : "slim".equalsIgnoreCase(DefaultPlayerSkin.getSkinModelName(var0));
         }
      } else {
         return false;
      }
   }
}
