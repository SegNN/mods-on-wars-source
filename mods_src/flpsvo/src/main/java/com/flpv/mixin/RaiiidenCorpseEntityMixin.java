package com.flpv.mixin;

import com.flpv.client.gui.reforger.ReforgerInventoryMenu;
import com.flpv.server.FLPVCorpseDrag;
import com.flpv.server.FLPVCorpseSweep;
import com.raiiiden.ragdollified.RagdollTransform;
import com.tacz.guns.api.item.IGun;
import javax.vecmath.Quat4f;
import javax.vecmath.Vector3f;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.ragdollifiedpc.entity.CorpseEntity"},
   remap = false
)
public abstract class RaiiidenCorpseEntityMixin implements FLPVCorpseSweep.Body {
   private static final boolean FORCE_FLAT = Boolean.getBoolean("flpv.corpse.flatten");

   @Shadow
   public abstract SimpleContainer getInventory();

   @Shadow
   public abstract boolean isPosed();

   @Shadow
   public abstract void markPosedFlat();

   @Shadow(
      remap = false
   )
   private void markPersistentRemoved() {
   }

   @Shadow(
      remap = false
   )
   public abstract void applyPose(RagdollTransform[] var1);

   @Shadow(
      remap = false
   )
   public abstract RagdollTransform[] getCorpsePose();

   @ModifyVariable(
      method = {"applyPose"},
      at = @At("HEAD"),
      argsOnly = true,
      remap = false,
      require = 0
   )
   private RagdollTransform[] flpv$downToGround(RagdollTransform[] var1) {
      float var2 = flpv$hang(var1);
      if (var2 <= 0.0F) {
         return var1;
      } else {
         RagdollTransform[] var3 = new RagdollTransform[var1.length];

         for (int var4 = 0; var4 < var1.length; var4++) {
            RagdollTransform var5 = var1[var4];
            if (var5 != null) {
               var3[var4] = new RagdollTransform(var5.partId, new Vector3f(var5.position.x, var5.position.y - var2, var5.position.z), new Quat4f(var5.rotation));
            }
         }

         return var3;
      }
   }

   @Unique
   private static float flpv$hang(RagdollTransform[] var0) {
      if (var0 == null) {
         return 0.0F;
      } else {
         float var1 = Float.MAX_VALUE;

         for (RagdollTransform var5 : var0) {
            if (var5 != null) {
               var1 = Math.min(var1, var5.position.y);
            }
         }

         return var1 != Float.MAX_VALUE && !(var1 < 0.4F) ? var1 - 0.13F : 0.0F;
      }
   }

   @Inject(
      method = {"m_8119_"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void flpv$tickCorpse(CallbackInfo var1) {
      Entity var2 = (Entity)(Object)this;
      if (FORCE_FLAT) {
         if (!this.isPosed()) {
            if (var2.tickCount > 20 || var2.onGround() || var2.getDeltaMovement().lengthSqr() < 0.005) {
               this.markPosedFlat();
               var2.setDeltaMovement(Vec3.ZERO);
            }
         } else if (var2.getDeltaMovement().lengthSqr() > 1.0E-4) {
            var2.setDeltaMovement(Vec3.ZERO);
         }
      } else {
         boolean var3 = var2.onGround() || var2.isInWater() || var2.isInLava();
         if (var3 && var2.getDeltaMovement().lengthSqr() > 1.0E-4) {
            var2.setDeltaMovement(Vec3.ZERO);
         }
      }

      if (!var2.level().isClientSide && var2.tickCount == 2) {
         RagdollTransform[] var4 = this.getCorpsePose();
         if (flpv$hang(var4) > 0.0F) {
            this.applyPose(var4);
         }
      }
   }

   @Override
   public void flpv$forget() {
      this.markPersistentRemoved();
   }

   @Inject(
      method = {"m_6096_(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$onInteract(Player var1, InteractionHand var2, CallbackInfoReturnable<InteractionResult> var3) {
      if (var1 != null && var1.isShiftKeyDown() && var2 == InteractionHand.MAIN_HAND) {
         if (var1 instanceof ServerPlayer var10) {
            FLPVCorpseDrag.toggle(var10, (Entity)(Object)this);
         }

         var3.setReturnValue(InteractionResult.SUCCESS);
      } else {
         if (var1 != null) {
            ItemStack var4 = var1.getMainHandItem();
            if (!var4.isEmpty() && (var4.getItem() instanceof IGun || var4.getItem().getClass().getName().contains("Gun"))) {
               return;
            }
         }

         if (var1.level().isClientSide) {
            var3.setReturnValue(InteractionResult.SUCCESS);
         } else {
            if (var1 instanceof ServerPlayer var9) {
               SimpleContainer var5 = this.getInventory();
               Entity var6 = (Entity)(Object)this;
               String var7 = var6.getDisplayName().getString();
               String var8 = var7 != null && !var7.isBlank() ? var7 : "Труп";
               NetworkHooks.openScreen(
                  var9,
                  new SimpleMenuProvider((var2x, var3x, var4x) -> new ReforgerInventoryMenu(var2x, var3x, var5, var6), Component.literal(var8)),
                  var3x -> {
                     var3x.writeInt(var6.getId());
                     var3x.writeInt(var5 != null ? var5.getContainerSize() : 54);
                     var3x.writeUtf(var8);
                  }
               );
               var3.setReturnValue(InteractionResult.SUCCESS);
            }
         }
      }
   }
}
