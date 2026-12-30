package com.flpv.blood;

import com.flpv.breach.BloodHitEffectHandler;
import com.flpv.knock.KnockLookup;
import com.flpv.kpz.FLPVExecution;
import com.flpv.kpz.FLPVKpz;
import com.flpv.server.FLPVCorpseFast;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.raiiiden.ragdollified.RagdollTransform;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.ModList;

public final class BodyShots {
   public static final String APP = "body";
   public static final int C_CUT = 1;
   private static final int MAX_PER_TICK = 12;
   private static final double KNIFE_REACH = 3.2;
   public static final boolean CORPSES = ModList.get().isLoaded("ragdollifiedpc");
   private static final Map<UUID, Integer> LAST_CUT = new HashMap<>();
   private static long budgetTick = Long.MIN_VALUE;
   private static int budgetLeft;

   private BodyShots() {
   }

   private static boolean budget(ServerLevel var0) {
      long var1 = var0.getServer().getTickCount();
      if (budgetTick != var1) {
         budgetTick = var1;
         budgetLeft = 12;
      }

      return budgetLeft-- > 0;
   }

   @SubscribeEvent
   public static void onBullet(Pre var0) {
      if (CORPSES && var0.getLogicalSide() == LogicalSide.SERVER && var0.getHurtEntity() instanceof CorpseEntity var1 && var0.getBullet() != null) {
         Entity var6 = var0.getBullet();
         Vec3 var3 = var6.getDeltaMovement();
         if (!(var3.lengthSqr() < 1.0E-6)) {
            Vec3 var4 = var3.normalize();
            Vec3 var5 = var6.position().subtract(var4.scale(2.0));
            shot(var1, var6, var0.getBaseAmount(), var5, var4, var3.length() + 4.0);
         }
      }
   }

   static boolean shot(CorpseEntity var0, Entity var1, float var2, Vec3 var3, Vec3 var4, double var5) {
      if (var0.level() instanceof ServerLevel var7) {
         BodyPose.Hit var11 = BodyPose.cast(var0, var3, var3.add(var4.scale(var5)), 0.6F);
         if (var11 != null && budget(var7)) {
            int var9 = BodyHoles.calibre(var1, var2);
            BodyHoles.mark(var0, true, var11, var9);
            BloodHitEffectHandler.body(var7, var0, var11.at(), var4, var9 == 2, var9 == 0 ? 4.0F : 8.0F);
            Vec3 var10 = new Vec3(var4.x, 0.0, var4.z).scale(var9 == 2 ? 0.16 : (var9 == 1 ? 0.08 : 0.04));
            var0.move(MoverType.SELF, var10);
            var0.hurtMarked = true;
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   static void downed(LivingEntity var0, Entity var1, float var2) {
      if (var0 instanceof ServerPlayer var3 && KnockLookup.knocked(var3)) {
         Object[] var4 = FLPVCorpseFast.retainedPose(var3.getId());
         Vec3 var5 = var1.getDeltaMovement();
         if (var4 != null && !(var5.lengthSqr() < 1.0E-6)) {
            Vec3 var6 = var5.normalize();
            Vec3 var7 = var1.position().subtract(var6.scale(var5.length() + 2.0));
            BodyPose.Hit var8 = BodyPose.cast((RagdollTransform[])var4[1], (Vec3)var4[0], var7, var7.add(var6.scale(var5.length() * 2.0 + 6.0)), 2.5F);
            if (var8 != null) {
               BodyHoles.mark(var3, false, var8, BodyHoles.calibre(var1, var2));
            }
         }
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         cut(var0, var2.readVarInt());
      }
   }

   public static boolean cut(ServerPlayer var0, int var1) {
      if (CORPSES
         && var0.isAlive()
         && !var0.isSpectator()
         && !var0.isPassenger()
         && FLPVExecution.isKnife(var0.getMainHandItem())
         && !KnockLookup.knocked(var0)
         && !FLPVKpz.isCuffed(var0.getUUID())) {
         int var2 = var0.server.getTickCount();
         Integer var3 = LAST_CUT.get(var0.getUUID());
         if (var3 != null && var2 - var3 < 6 && var2 >= var3) {
            return false;
         } else {
            LAST_CUT.put(var0.getUUID(), var2);
            if (LAST_CUT.size() > 200) {
               LAST_CUT.values().removeIf(var1x -> var2 - var1x > 200);
            }

            ServerLevel var4 = var0.serverLevel();
            Entity var5 = var4.getEntity(var1);
            if (var5 != null && !(var5.distanceToSqr(var0) > 25.0)) {
               Vec3 var6 = var0.getEyePosition();
               Vec3 var7 = var0.getLookAngle();
               Vec3 var8 = var6.add(var7.scale(3.2));
               BodyPose.Hit var9;
               if (var5 instanceof CorpseEntity var11) {
                  var9 = BodyPose.cast(var11, var6, var8, 2.0F);
               } else {
                  if (!(var5 instanceof ServerPlayer var10) || !KnockLookup.knocked(var10) || !FLPVFriendlyFire.hostile(var0.getUUID(), var10.getUUID())) {
                     return false;
                  }

                  Object[] var12 = FLPVCorpseFast.retainedPose(var10.getId());
                  var9 = var12 == null ? null : BodyPose.cast((RagdollTransform[])var12[1], (Vec3)var12[0], var6, var8, 2.0F);
               }

               if (var9 != null && budget(var4)) {
                  BodyHoles.cut(var5, var5 instanceof CorpseEntity, var9, var0.getRandom().nextInt(4), 30 + var0.getRandom().nextInt(22));
                  Vec3 var13 = new Vec3(-var7.z, 0.25, var7.x).scale(var0.getRandom().nextBoolean() ? 1.0 : -1.0);
                  BloodHitEffectHandler.body(var4, var5, var9.at(), var13, false, 3.0F);
                  var4.playSound(
                     null,
                     var9.at().x,
                     var9.at().y,
                     var9.at().z,
                     SoundEvents.HONEY_BLOCK_HIT,
                     SoundSource.PLAYERS,
                     0.45F,
                     0.75F + var0.getRandom().nextFloat() * 0.2F
                  );
                  return true;
               } else {
                  return false;
               }
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }
}
