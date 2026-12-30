package com.flpv.client;

import com.flpv.blood.BodyPose;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.kpz.FLPVExecution;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.OpenReforgerInventoryPacket;
import com.raiiiden.ragdollified.api.RagdollHit;
import com.raiiiden.ragdollified.api.RagdollifiedApi;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.MouseButton.Pre;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class BodyAimClient {
   private static final double REACH = 4.0;
   private static int askedTick = -1;
   private static int fresh = -1;
   private static Vec3 freshAt = Vec3.ZERO;
   private static String freshName = "";

   private BodyAimClient() {
   }

   private static Vec3 end(Minecraft var0, Vec3 var1, Vec3 var2, double var3) {
      BlockHitResult var5 = var0.level.clip(new ClipContext(var1, var1.add(var2.scale(var3)), Block.COLLIDER, Fluid.NONE, var0.player));
      return var5.getType() == Type.BLOCK ? var5.getLocation().add(var2.scale(0.25)) : var1.add(var2.scale(var3));
   }

   public static int fresh(Minecraft var0) {
      LocalPlayer var1 = var0.player;
      if (var1 == null || var0.level == null) {
         return -1;
      } else if (askedTick == var1.tickCount) {
         return fresh;
      } else {
         askedTick = var1.tickCount;
         fresh = -1;
         if (RagdollifiedApi.getRagdollIds().isEmpty()) {
            return -1;
         } else {
            Vec3 var2 = var1.getEyePosition();
            Vec3 var3 = var1.getViewVector(1.0F);
            Optional var4 = RagdollifiedApi.raycast(var2, end(var0, var2, var3, 4.0), var1x -> dead(var0, var1x));
            if (var4.isPresent()) {
               fresh = ((RagdollHit)var4.get()).entityId();
            } else {
               double var5 = 0.93;

               for (int var8 : RagdollifiedApi.getRagdollIds()) {
                  if (dead(var0, var8)) {
                     Vec3 var9 = RagdollifiedApi.getState(var8).map(var0x -> var0x.torsoPosition()).orElse(null);
                     if (var9 != null && !(var9.distanceToSqr(var1.position()) > 6.25)) {
                        double var10 = var9.subtract(var2).normalize().dot(var3);
                        if (var10 > var5) {
                           var5 = var10;
                           fresh = var8;
                        }
                     }
                  }
               }
            }

            if (fresh >= 0) {
               freshAt = RagdollifiedApi.getState(fresh).map(var0x -> var0x.torsoPosition()).orElse(var1.position());
               UUID var12 = (UUID)RagdollifiedApi.getPlayerUUID(fresh).orElse(null);
               PlayerInfo var6 = var12 != null && var0.getConnection() != null ? var0.getConnection().getPlayerInfo(var12) : null;
               freshName = var6 == null ? "" : var6.getProfile().getName();
            }

            return fresh;
         }
      }
   }

   public static Vec3 freshAt() {
      return freshAt;
   }

   public static String freshName() {
      return freshName;
   }

   private static boolean dead(Minecraft var0, int var1) {
      return !ClientDownedState.isDowned(var1)
         && RagdollifiedApi.getPlayerUUID(var1).isPresent()
         && !(var0.level.getEntity(var1) instanceof LivingEntity var2 && var2.isAlive());
   }

   public static double aim(CorpseEntity var0, Vec3 var1, Vec3 var2) {
      BodyPose.Hit var3 = BodyPose.cast(var0, var1, var2, 2.5F);
      return var3 == null ? -1.0 : var3.dist();
   }

   public static boolean loot(Minecraft var0) {
      Entity var1 = FLPVClientForgeEvents.findTargetedCorpse(var0, 1.0F);
      if (var1 != null) {
         FLPVClientForgeEvents.lootCorpse(var1);
         return true;
      } else {
         int var2 = fresh(var0);
         if (var2 < 0) {
            return false;
         } else {
            FLPVNetwork.sendToServerSafe(new OpenReforgerInventoryPacket(-10 - var2));
            return true;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onKnife(Pre var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var0.getAction() == 1
         && var1.screen == null
         && var1.player != null
         && var1.level != null
         && var1.options.keyAttack.matchesMouse(var0.getButton())
         && !var1.player.isSpectator()
         && FLPVExecution.isKnife(var1.player.getMainHandItem())) {
         Vec3 var2 = var1.player.getEyePosition();
         Vec3 var3 = var1.player.getViewVector(1.0F);
         Vec3 var4 = end(var1, var2, var3, 3.2);
         int var5 = -1;
         double var6 = 1.0E9;

         for (Entity var9 : var1.level.getEntities(var1.player, var1.player.getBoundingBox().inflate(4.0), var0x -> var0x instanceof CorpseEntity)) {
            double var10 = aim((CorpseEntity)var9, var2, var4);
            if (var10 >= 0.0 && var10 < var6) {
               var6 = var10;
               var5 = var9.getId();
            }
         }

         if (var5 < 0) {
            var5 = RagdollifiedApi.raycast(var2, var4, ClientDownedState::isDowned).map(var0x -> var0x.entityId()).orElse(-1);
         }

         if (var5 >= 0) {
            int var12 = var5;
            AppsClient.send("body", 1, var1x -> var1x.writeVarInt(var12));
         }
      }
   }
}
