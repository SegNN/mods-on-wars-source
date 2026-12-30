package com.flpv.raid;

import com.flpv.FLPV;
import com.flpv.convoy.bot.BotLook;
import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.ragdoll.core.PhysicsWorld;
import com.flpv.ragdoll.entity.FLPVRagdollEntities;
import com.flpv.ragdoll.entity.RagdollEntity;
import com.flpv.ragdoll.server.PhysicsWorlds;
import com.flpv.ragdoll.server.RagdollManager;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class SquareRagdoll {
   private SquareRagdoll() {
   }

   public static RagdollEntity spawn(ConvoyBotEntity var0, Vec3 var1, DamageSource var2, List<ItemStack> var3) {
      if (var0.level() instanceof ServerLevel var4) {
         try {
            RagdollEntity var11 = new RagdollEntity((EntityType<? extends RagdollEntity>)FLPVRagdollEntities.RAGDOLL.get(), var4);
            var11.setPos(var1.x, var1.y, var1.z);
            PhysicsWorld var6 = PhysicsWorlds.of(var4, var1);
            long[] var7 = var6.spawnHumanoid(var1, new Quaternionf().rotateY(-var0.yBodyRot * (float) (Math.PI / 180.0)), Vec3.ZERO);
            var11.bindPhysics(var6, var7, var11.getId());
            var11.setOwnerProfile(BotLook.of(var0).profile());
            var11.markAsCorpse();
            var11.setDespawnTicks((int)Math.min(2147483647L, Math.round(Math.max(0.05, SquareBots.config().corpseMinutes) * 1200.0)));

            for (ItemStack var9 : var3) {
               if (!var9.isEmpty()) {
                  var11.getCorpseInventory().addItem(var9.copy());
               }
            }

            var11.applyPoseToEntity();
            if (!var4.addFreshEntity(var11)) {
               return null;
            } else {
               RagdollManager.applyDeathImpulse(var11, var2 == null ? null : var2.getSourcePosition());
               return var11;
            }
         } catch (Throwable var10) {
            FLPV.LOGGER.warn("SquareBots: no ragdoll for a bot ({}), it lies as a plain corpse", var10.toString());
            return null;
         }
      } else {
         return null;
      }
   }
}
